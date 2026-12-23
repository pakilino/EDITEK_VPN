package com.editek.vpn

import android.content.Context
import com.editek.vpn.engine.WireGuardController
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Process-scoped runtime so an Activity recreation does not discard the backend object.
 * The VPN service and backend are still terminated by Android when the process is killed.
 */
object VpnRuntime {
    val executor: ExecutorService = Executors.newSingleThreadExecutor()

    @Volatile
    private var wireGuardController: WireGuardController? = null

    fun wireGuard(context: Context): WireGuardController =
        wireGuardController ?: synchronized(this) {
            wireGuardController ?: WireGuardController(context.applicationContext)
                .also { wireGuardController = it }
        }
}
