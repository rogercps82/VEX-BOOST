package com.vexboost.app.apps

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.telecom.TelecomManager

enum class AppRisk {
    PROTECTED,
    REVIEW,
    USER_APP
}

object AppSafetyPolicy {
    private val protectedPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.telephony",
        "com.android.providers.settings",
        "com.android.providers.media",
        "com.android.providers.downloads",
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

    fun dynamicallyProtectedPackages(context: Context): Set<String> {
        val result = mutableSetOf<String>()
        val pm = context.packageManager

        runCatching {
            val home = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME)
            pm.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName?.let(result::add)
        }

        runCatching {
            val dialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
            if (!dialer.isNullOrBlank()) result.add(dialer)
        }

        runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?.substringBefore('/')?.takeIf { it.isNotBlank() }?.let(result::add)
        }

        runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.split(':')
                ?.mapNotNull { it.substringBefore('/').takeIf(String::isNotBlank) }
                ?.let(result::addAll)
        }

        return result
    }

    fun classify(
        packageName: String,
        isSystemApp: Boolean,
        dynamicallyProtected: Boolean = false
    ): AppRisk {
        if (dynamicallyProtected || packageName in protectedPackages ||
            packageName.startsWith("com.android.providers.") ||
            packageName.startsWith("com.android.server.") ||
            packageName.startsWith("com.google.android.permissioncontroller")
        ) return AppRisk.PROTECTED

        return if (isSystemApp) AppRisk.REVIEW else AppRisk.USER_APP
    }

    fun explanation(risk: AppRisk): String = when (risk) {
        AppRisk.PROTECTED -> "Protegido: componente essencial, app padrão ou serviço crítico ativo."
        AppRisk.REVIEW -> "Atenção: pacote do sistema. Verificar dependências antes de qualquer ação."
        AppRisk.USER_APP -> "App do usuário. Ainda exige revisão e confirmação no Android."
    }
}