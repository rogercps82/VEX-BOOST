package com.vexboost.app.apps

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

    fun classify(packageName: String, isSystemApp: Boolean): AppRisk {
        if (packageName in protectedPackages ||
            packageName.startsWith("com.android.providers.") ||
            packageName.startsWith("com.android.server.") ||
            packageName.startsWith("com.google.android.permissioncontroller")
        ) return AppRisk.PROTECTED

        return if (isSystemApp) AppRisk.REVIEW else AppRisk.USER_APP
    }

    fun explanation(risk: AppRisk): String = when (risk) {
        AppRisk.PROTECTED -> "Protegido: componente essencial ou serviço crítico conhecido."
        AppRisk.REVIEW -> "Atenção: pacote do sistema. Verificar dependências antes de qualquer ação."
        AppRisk.USER_APP -> "App do usuário. Ainda exige revisão e confirmação no Android."
    }
}
