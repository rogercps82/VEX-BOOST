package com.vexboost.app.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit

/**
 * Runs inside Shizuku's user-service process (normally shell UID).
 * No operation is invoked automatically; callers must request each action.
 */
@Keep
class ShizukuAppManagerService : IAppManager.Stub {
    @Keep
    constructor()

    @Keep
    constructor(context: Context) {
        serviceContext = context
    }

    override fun inspectPackage(packageName: String): String {
        if (!isValidPackageName(packageName)) return "INVALID_PACKAGE"
        val appContext = serviceContext ?: return "SERVICE_CONTEXT_UNAVAILABLE"
        if (isDynamicallyProtected(appContext, packageName) || isProtected(packageName)) return "PROTECTED"
        return try {
            val info = appContext.packageManager.getApplicationInfo(packageName, 0)
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdated = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            when {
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
        val appContext = serviceContext ?: return "SERVICE_CONTEXT_UNAVAILABLE"
        if (isProtected(packageName) || isDynamicallyProtected(appContext, packageName)) {
            return "BLOCKED_PROTECTED_PACKAGE"
        }
        val info = try {
            appContext.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: Exception) {
            return "PACKAGE_NOT_INSTALLED"
        }
        if ((info.flags and ApplicationInfo.FLAG_SYSTEM) == 0) return "BLOCKED_NOT_SYSTEM_APP"
        return runPackageCommand("uninstall", "--user", "0", packageName)
    }

    override fun restoreSystemAppForUser(packageName: String): String {
        if (!isValidPackageName(packageName)) return "INVALID_PACKAGE"
        val appContext = serviceContext ?: return "SERVICE_CONTEXT_UNAVAILABLE"
        if (isProtected(packageName) || isDynamicallyProtected(appContext, packageName)) {
            return "BLOCKED_PROTECTED_PACKAGE"
        }
        // Android can restore only a package still present in the device image.
        return runPackageCommand("install-existing", "--user", "0", packageName)
    }

    private fun isDynamicallyProtected(context: Context, packageName: String): Boolean {
        val pm = context.packageManager
        val home = runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME)
            pm.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
        }.getOrNull()
        val dialer = runCatching {
            context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        }.getOrNull()
        val ime = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?.substringBefore('/')
        }.getOrNull()
        val accessibility = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.split(':')?.map { it.substringBefore('/') } ?: emptyList()
        }.getOrDefault(emptyList())
        val roleProtected = if (Build.VERSION.SDK_INT >= 29) runCatching {
            val roles = context.getSystemService(android.app.role.RoleManager::class.java)
            listOf(
                android.app.role.RoleManager.ROLE_HOME,
                android.app.role.RoleManager.ROLE_DIALER,
                android.app.role.RoleManager.ROLE_SMS
            ).flatMap { role -> roles?.getRoleHolders(role).orEmpty() }
        }.getOrDefault(emptyList()) else emptyList()

        return packageName == home || packageName == dialer || packageName == ime ||
            packageName in accessibility || packageName in roleProtected
    }

    private fun runPackageCommand(vararg args: String): String = try {
        val process = ProcessBuilder(listOf("cmd", "package") + args)
            .redirectErrorStream(true)
            .start()
        val finished = process.waitFor(20, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            "TIMEOUT"
        } else {
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            if (process.exitValue() == 0) "SUCCESS: $output" else "FAILED: $output"
        }
    } catch (error: Exception) {
        Log.e(TAG, "Package operation failed", error)
        "ERROR: ${error.javaClass.simpleName}"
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
            "android", "com.android.systemui", "com.android.settings",
            "com.android.phone", "com.android.server.telecom",
            "com.android.packageinstaller", "com.google.android.packageinstaller",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.google.android.gms", "com.google.android.gsf", "com.android.vending",
            "com.google.android.inputmethod.latin", "com.android.inputmethod.latin",
            "com.android.launcher3", "com.google.android.apps.nexuslauncher"
        )
    }
}