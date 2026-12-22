package com.vexboost.app.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val isDynamicallyProtected: Boolean = false
) {
    val risk: AppRisk
        get() = AppSafetyPolicy.classify(packageName, isSystemApp, isDynamicallyProtected)

    val category: String
        get() = when {
            risk == AppRisk.PROTECTED -> "PROTEGIDO"
            isUpdatedSystemApp -> "SISTEMA ATUALIZADO — REVISÃO"
            isSystemApp -> "PRÉ-INSTALADO — REVISÃO"
            else -> "APLICATIVO DO USUÁRIO"
        }

    val safetyNote: String
        get() = AppSafetyPolicy.explanation(risk)
}

object InstalledAppsRepository {
    @Suppress("DEPRECATION")
    fun load(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val dynamicProtection = AppSafetyPolicy.dynamicallyProtectedPackages(context)
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .map { info ->
                val system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val updatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                InstalledAppInfo(
                    label = runCatching { pm.getApplicationLabel(info).toString() }
                        .getOrDefault(info.packageName),
                    packageName = info.packageName,
                    isSystemApp = system,
                    isUpdatedSystemApp = updatedSystem,
                    isDynamicallyProtected = info.packageName in dynamicProtection
                )
            }
            .filterNot { it.packageName == context.packageName }
            .sortedWith(
                compareBy<InstalledAppInfo> { it.risk.ordinal }
                    .thenBy { it.label.lowercase() }
            )
    }
}