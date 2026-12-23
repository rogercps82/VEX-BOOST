package com.vexboost.app.apps

import android.content.Context
import android.content.pm.ApplicationInfo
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

    /** Reads the exact current AppOps mode. "default" means no explicit override. */
    override fun readBackgroundMode(packageName: String): String {
        if (!isValidPackageName(packageName)) return "ERROR:INVALID_PACKAGE"
        val appContext = serviceContext ?: return "ERROR:SERVICE_CONTEXT_UNAVAILABLE"
        if (isProtected(packageName) || isDynamicallyProtected(appContext, packageName)) return "ERROR:BLOCKED_PROTECTED_PACKAGE"
        val info = try {
            appContext.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: Exception) {
            return "ERROR:PACKAGE_NOT_INSTALLED"
        }
        if ((info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return "ERROR:BLOCKED_SYSTEM_APP"
        return readAppOpsMode(packageName)
    }

    /** Applies only an explicit, allow-listed AppOps mode and verifies it by reading back. */
    override fun setBackgroundMode(packageName: String, mode: String): String {
        if (!isValidPackageName(packageName)) return "ERROR:INVALID_PACKAGE"
        if (mode !in setOf("allow", "ignore", "default", "foreground", "deny")) return "ERROR:INVALID_MODE"
        val appContext = serviceContext ?: return "ERROR:SERVICE_CONTEXT_UNAVAILABLE"
        if (isProtected(packageName) || isDynamicallyProtected(appContext, packageName)) return "ERROR:BLOCKED_PROTECTED_PACKAGE"
        val info = try {
            appContext.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: Exception) {
            return "ERROR:PACKAGE_NOT_INSTALLED"
        }
        if ((info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return "ERROR:BLOCKED_SYSTEM_APP"
        val write = runAppOpsCommand("set", packageName, "RUN_IN_BACKGROUND", mode)
        if (!write.startsWith("SUCCESS")) return write
        val actual = readAppOpsMode(packageName)
        return if (actual == "MODE:$mode") "SUCCESS_VERIFIED:$actual" else "FAILED:VERIFY expected=$mode actual=$actual"
    }

    private fun readAppOpsMode(packageName: String): String = try {
        val process = ProcessBuilder("cmd", "appops", "get", packageName, "RUN_IN_BACKGROUND")
            .redirectErrorStream(true).start()
        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            "ERROR:TIMEOUT"
        } else {
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            if (process.exitValue() != 0) "ERROR:$output"
            else if (output.isBlank() || output.contains("No operations", ignoreCase = true)) "MODE:default"
            else {
                val match = Regex("RUN_IN_BACKGROUND\\s*:\\s*(allow|ignore|default|foreground|deny)", RegexOption.IGNORE_CASE).find(output)
                match?.groupValues?.get(1)?.lowercase()?.let { "MODE:$it" } ?: "ERROR:UNRECOGNIZED_APP_OPS:$output"
            }
        }
    } catch (error: Exception) {
        "ERROR:${error.javaClass.simpleName}"
    }

    /** Restricts background execution only for explicitly selected non-system apps. */
    override fun setBackgroundRestriction(packageName: String, restricted: Boolean): String {
        if (!isValidPackageName(packageName)) return "INVALID_PACKAGE"
        val appContext = serviceContext ?: return "SERVICE_CONTEXT_UNAVAILABLE"
        if (isProtected(packageName) || isDynamicallyProtected(appContext, packageName)) return "BLOCKED_PROTECTED_PACKAGE"
        val info = try {
            appContext.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: Exception) {
            return "PACKAGE_NOT_INSTALLED"
        }
        if ((info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return "BLOCKED_SYSTEM_APP"
        val mode = if (restricted) "ignore" else "default"
        return runAppOpsCommand("set", packageName, "RUN_IN_BACKGROUND", mode)
    }

    override fun readAnimationScales(): String {
        val keys = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
        val values = keys.map { key ->
            val value = runSettingCommand("get", "global", key)
            val parsed = value.toFloatOrNull()
            if (parsed == null || !parsed.isFinite() || parsed < 0f || parsed > 10f) {
                return "ERROR: não foi possível ler a escala $key (resposta: $value)"
            }
            parsed
        }
        return values.joinToString(",")
    }

    override fun writeAnimationScales(values: String): String {
        val parts = values.split(",")
        if (parts.size != 3) return "INVALID_SCALE_SET"
        val parsed = parts.map { it.toFloatOrNull() ?: return "INVALID_SCALE_VALUE" }
        if (parsed.any { !it.isFinite() || it < 0f || it > 10f }) return "SCALE_OUT_OF_RANGE"
        val keys = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
        val results = keys.zip(parsed).map { (key, value) ->
            runSettingCommand("put", "global", key, value.toString())
        }
        if (results.any { it != "OK" }) return "FAILED: gravação não confirmada: ${results.joinToString(";")}"
        val readBack = readAnimationScales()
        if (readBack.startsWith("ERROR:")) return "FAILED: gravado, mas leitura de confirmação falhou: $readBack"
        val actual = readBack.split(",").mapNotNull { it.toFloatOrNull() }
        if (actual.size != 3 || actual.zip(parsed).any { (got, expected) -> kotlin.math.abs(got - expected) > 0.01f }) {
            return "FAILED: valores lidos após gravação diferem do solicitado (lido: $readBack)"
        }
        return "SUCCESS_VERIFIED: $readBack"
    }

    private fun runSettingCommand(vararg args: String): String = try {
        val process = ProcessBuilder(listOf("settings") + args)
            .redirectErrorStream(true)
            .start()
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            "TIMEOUT"
        } else {
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            if (process.exitValue() == 0) output.ifBlank { "OK" } else "ERROR"
        }
    } catch (_: Exception) {
        "ERROR"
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
        // RoleManager.getRoleHolders() is hidden from the public Android SDK.
        // Protect the default SMS app through the public Telephony API instead.
        val defaultSms = runCatching {
            android.provider.Telephony.Sms.getDefaultSmsPackage(context)
        }.getOrNull()

        return packageName == home || packageName == dialer || packageName == ime ||
            packageName == defaultSms || packageName in accessibility
    }

    private fun runAppOpsCommand(vararg args: String): String = try {
        val process = ProcessBuilder(listOf("cmd", "appops") + args)
            .redirectErrorStream(true)
            .start()
        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            "TIMEOUT"
        } else {
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            if (process.exitValue() == 0) "SUCCESS: ${output.ifBlank { "appop atualizado" }}" else "FAILED: $output"
        }
    } catch (error: Exception) {
        Log.e(TAG, "Background restriction failed", error)
        "ERROR: ${error.javaClass.simpleName}"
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