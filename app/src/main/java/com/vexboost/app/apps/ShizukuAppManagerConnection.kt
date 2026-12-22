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

    private val args = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ShizukuAppManagerService::class.java.name)
    )
        .processNameSuffix("vexboost_manager")
        .tag("vexboost-app-manager")
        .daemon(false)
        .debuggable(false)
        .version(1)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = IAppManager.Stub.asInterface(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
        }
    }

    fun bind() {
        check(Shizuku.pingBinder()) { "Shizuku não está conectado" }
        check(Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            "VEX BOOST ainda não recebeu autorização do Shizuku"
        }
        Shizuku.bindUserService(args, connection)
    }

    fun inspect(packageName: String): String =
        requireNotNull(remote) { "Serviço ainda está conectando" }.inspectPackage(packageName)

    fun uninstallSystemAppForUser(packageName: String): String =
        requireNotNull(remote) { "Serviço ainda está conectando" }.uninstallSystemAppForUser(packageName)

    fun restoreSystemAppForUser(packageName: String): String =
        requireNotNull(remote) { "Serviço ainda está conectando" }.restoreSystemAppForUser(packageName)

    fun unbind() {
        remote = null
        runCatching { Shizuku.unbindUserService(args, connection, true) }
    }
}