package com.vexboost.app.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Process
import android.util.Log
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit

/**
 * Runs inside Shizuku's user-service process (normally shell UID).
 * No operation is invoked automatically; callers must request each action.
 */
class ShizukuAppManagerService : IAppManager.Stub {
    private val context: Context? = null

    @Keep
    constructor()

    @Keep
    constructor(context: Context) {
        // Kept only for Shizuku v13 constructor compatibility.
        serviceContext = context
    }

    override fun inspectPackage(packageName: String): String {
        if (!isValidPackageName(packageName)) return "INVALID_PACKAGE"
        val appContext = serviceContext ?: return "SERVICE_CONTEXT_UNAVAILABLE"
        return try {
            val info = appContext.packageManager.getApplicationInfo(packageName, 0)
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdated = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            when {
                isProtected(packageName) -> "PROTECTED"
                isSystem && isUpdated -> "UPDATED_SYSTEM_REVIEW"
                isSystem -> "SYSTEM_REVIEW"
                else -> "USER_APP"
            }
        } catch (_: Exception) {
            "NOT_INSTALLED_FOR_USER"
        }
    }

    override fun uninstallSystemAppForUser(packageName: String): String {
        if (!isValidPackageName(packageName)) return "INVALID_PACKAGE"
        if (isProtected(packageName)) return "BLOCKED_PROTECTED_PACKAGE"
        val appContext = serviceContext ?: return "SERVICE_CONTEXT_UNAVAILABLE"
        val info = try {
            appContext.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: Exception) {
            return "PACKAGE_NOT_INSTALLED"
        }
        if ((info.flags and ApplicationInfo.FLAG_SYSTEM) == 0) {
            return "BLOCKED_NOT_SYSTEM_APP"
        }
        return runPackageCommand("uninstall", "--user", "0", packageName)
    }

    override fun restoreSystemAppForUser(packageName: String): String {
        if (!isValidPackageName(packageName)) return "INVALID_PACKAGE"
        if (isProtected(packageName)) return "BLOCKED_PROTECTED_PACKAGE"
        // Android restores only a package that still exists in the device image.
        return runPackageCommand("install-existing", "--user", "0", packageName)
    }

    private fun runPackageCommand(vararg args: String): String {
        return try {
            val process = ProcessBuilder(listOf("cmd", "package") + args)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "TIMEOUT"
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            if (process.exitValue() == 0) "SUCCESS: $output" else "FAILED: $output"
        } catch (error: Exception) {
            Log.e(TAG, "Package operation failed", error)
            "ERROR: ${error.javaClass.simpleName}"
        }
    }

    override fun destroy() {
        System.exit(0)
    }

    private fun isValidPackageName(value: String): Boolean =
        value.length in 3..255 &&
            value.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))

    private fun isProtected(packageName: String): Boolean =
        packageName in protectedPackages ||
            packageName.startsWith("com.android.providers.") ||
            packageName.startsWith("com.android.server.") ||
            packageName.startsWith("com.google.android.permissioncontroller")

    companion object {
        private const val TAG = "VexBoostShizuku"
        @Volatile private var serviceContext: Context? = null

        private val protectedPackages = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.vending",
            "com.google.android.inputmethod.latin",
            "com.android.inputmethod.latin",
            "com.android.launcher3",
            "com.google.android.apps.nexuslauncher"
        )
    }
}