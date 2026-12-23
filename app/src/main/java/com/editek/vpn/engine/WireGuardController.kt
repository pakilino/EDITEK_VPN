package com.editek.vpn.engine

import android.content.Context
import androidx.annotation.WorkerThread
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.ByteArrayInputStream

/**
 * Thin adapter around the official WireGuard userspace backend.
 *
 * Call connect/disconnect from a worker thread: backend setup may perform DNS
 * resolution and wait for Android's VPN service to start.
 *
 * Configuration text contains private key material. Never log it or include it
 * in exceptions, analytics, crash reports, or server-directory records.
 */
class WireGuardController(context: Context) {

    private val backend = GoBackend(context.applicationContext)

    @Volatile
    private var lastState: Tunnel.State = Tunnel.State.DOWN

    private val tunnel = object : Tunnel {
        override fun getName(): String = TUNNEL_NAME

        override fun onStateChange(newState: Tunnel.State) {
            lastState = newState
        }
    }

    @WorkerThread
    @Throws(Exception::class)
    fun connect(configuration: String) {
        val parsed = parseAndValidate(configuration)
        backend.setState(tunnel, Tunnel.State.UP, parsed)
    }

    @WorkerThread
    @Throws(Exception::class)
    fun disconnect() {
        backend.setState(tunnel, Tunnel.State.DOWN, null)
    }

    fun isConnected(): Boolean = lastState == Tunnel.State.UP

    companion object {
        private const val TUNNEL_NAME = "editek"

        @JvmStatic
        fun parseAndValidate(configuration: String): Config {
            require(configuration.isNotBlank()) { "WireGuard configuration is empty." }

            val parsed = Config.parse(
                ByteArrayInputStream(configuration.toByteArray(Charsets.UTF_8))
            )

            require(parsed.getPeers().isNotEmpty()) {
                "WireGuard configuration must contain at least one peer."
            }
            require(parsed.getInterface().getAddresses().isNotEmpty()) {
                "WireGuard interface must define at least one address."
            }
            require(parsed.getPeers().any { it.getEndpoint().isPresent }) {
                "At least one WireGuard peer must define an endpoint."
            }
            require(parsed.getPeers().any { it.getAllowedIps().isNotEmpty() }) {
                "At least one WireGuard peer must define allowed IP ranges."
            }
            return parsed
        }
    }
}
