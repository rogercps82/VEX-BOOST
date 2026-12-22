package com.vexboost.app.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean
) {
    val category: String
        get() = when {
            isUpdatedSystemApp -> "Aplicativo do sistema atualizado"
            isSystemApp -> "Aplicativo pré-instalado"
            else -> "Aplicativo instalado pelo usuário"
        }

    val safetyNote: String
        get() = if (isSystemApp) {
            "Requer análise de dependências; não classificado como seguro para remoção."
        } else {
            "Aplicativo de usuário; remoção ainda depende de confirmação."
        }
}

object InstalledAppsRepository {
    @Suppress("DEPRECATION")
    fun load(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .map { info ->
                val system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val updatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                InstalledAppInfo(
                    label = runCatching { pm.getApplicationLabel(info).toString() }
                        .getOrDefault(info.packageName),
                    packageName = info.packageName,
                    isSystemApp = system,
                    isUpdatedSystemApp = updatedSystem
                )
            }
            .filterNot { it.packageName == context.packageName }
            .sortedWith(compareBy<InstalledAppInfo> { !it.isSystemApp }.thenBy { it.label.lowercase() })
    }
}
