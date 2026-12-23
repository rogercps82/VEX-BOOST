package com.vexboost.app.apps

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import rikka.shizuku.Shizuku

/**
 * Connection wrapper for the dedicated Shizuku user service.
 * The service is non-daemon and is stopped when the app process dies.
 */
class ShizukuAppManagerConnection(private val context: Context) {
    @Volatile
    private var remote: IAppManager? = null
    @Volatile
    private var isBound: Boolean = false

    private val args = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ShizukuAppManagerService::class.java.name)
    )
        .processNameSuffix("vexboost_manager")
        .tag("vexboost-app-manager")
        .daemon(false)
        .debuggable(false)
        .version(4)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = IAppManager.Stub.asInterface(service)
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
            isBound = false
        }
    }

    @Synchronized fun bind() {
        check(Shizuku.pingBinder()) { "Shizuku não está conectado" }
        check(Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            "VEX BOOST ainda não recebeu autorização do Shizuku"
        }
        if (!isBound) Shizuku.bindUserService(args, connection)
    }

    private fun connectedManager(): IAppManager {
        remote?.let { return it }
        bind()
        repeat(80) {
            remote?.let { return it }
            Thread.sleep(100)
        }
        throw IllegalStateException("O serviço Shizuku não respondeu em 8 segundos")
    }

    fun readAnimationScales(): String = connectedManager().readAnimationScales()

    fun writeAnimationScales(values: String): String {
        val result = connectedManager().writeAnimationScales(values)
        AppOperationAudit.record(context, "ANDROID_ANIMATION_SCALES", "global", result)
        return result
    }

    fun inspect(packageName: String): String =
        requireNotNull(remote) { "Serviço ainda está conectando" }.inspectPackage(packageName)

    fun uninstallSystemAppForUser(packageName: String): String {
        val result = requireNotNull(remote) { "Serviço ainda está conectando" }
            .uninstallSystemAppForUser(packageName)
        AppOperationAudit.record(context, "UNINSTALL_USER_0", packageName, result)
        return result
    }

    fun readBackgroundMode(packageName: String): String =
        connectedManager().readBackgroundMode(packageName)

    fun setBackgroundMode(packageName: String, mode: String): String {
        val result = connectedManager().setBackgroundMode(packageName, mode)
        AppOperationAudit.record(context, "BACKGROUND_MODE_SET:$mode", packageName, result)
        return result
    }

    fun setBackgroundRestriction(packageName: String, restricted: Boolean): String {
        val result = connectedManager().setBackgroundRestriction(packageName, restricted)
        AppOperationAudit.record(context, if (restricted) "BACKGROUND_RESTRICT" else "BACKGROUND_RESTORE", packageName, result)
        return result
    }

    fun restoreSystemAppForUser(packageName: String): String {
        val result = requireNotNull(remote) { "Serviço ainda está conectando" }
            .restoreSystemAppForUser(packageName)
        AppOperationAudit.record(context, "RESTORE_USER_0", packageName, result)
        return result
    }

    fun unbind() {
        remote = null
        isBound = false
        runCatching { Shizuku.unbindUserService(args, connection, true) }
    }
}