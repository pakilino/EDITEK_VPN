package com.editek.vpn

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.editek.vpn.engine.WireGuardController
import com.editek.vpn.security.SecureConfigStore
import java.io.ByteArrayOutputStream

/**
 * Lightweight native UI for importing and controlling a WireGuard tunnel.
 *
 * A connected state is shown only after the WireGuard backend has completed
 * activation. No public server credentials are bundled with the application.
 */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var connectButton: Button
    private lateinit var importButton: Button
    private val configStore by lazy { SecureConfigStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        refreshControls()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshControls()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(Color.rgb(15, 23, 42))
        }

        val brand = TextView(this).apply {
            text = "EDITEK VPN"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Secure. Simple. Connected."
            textSize = 14f
            setTextColor(Color.rgb(180, 194, 214))
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "No configuration imported"
            textSize = 14f
            setTextColor(Color.rgb(250, 204, 21))
            gravity = Gravity.CENTER
            setPadding(0, dp(36), 0, dp(20))
        }

        importButton = Button(this).apply {
            text = "IMPORT WIREGUARD CONFIG"
            setOnClickListener { chooseWireGuardConfig() }
        }

        connectButton = Button(this).apply {
            text = "CONNECT"
            isEnabled = false
            setOnClickListener { toggleConnection() }
        }

        val privacyNote = TextView(this).apply {
            text = "Configuration files contain private keys. EDITEK VPN encrypts the " +
                "saved configuration with Android Keystore and does not send it to a server."
            textSize = 12f
            setTextColor(Color.rgb(203, 213, 225))
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, 0)
        }

        root.addView(brand, matchWidth())
        root.addView(subtitle, matchWidth())
        root.addView(status, matchWidth())
        root.addView(importButton, matchWidth())
        root.addView(connectButton, matchWidth())
        root.addView(privacyNote, matchWidth())
        setContentView(root)
    }

    private fun chooseWireGuardConfig() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, REQUEST_IMPORT_CONFIG)
    }

    private fun toggleConnection() {
        val controller = runCatching { VpnRuntime.wireGuard(applicationContext) }.getOrNull()
        if (controller?.isConnected() == true) {
            disconnect()
            return
        }

        val permissionIntent = VpnService.prepare(this)
        if (permissionIntent != null) {
            startActivityForResult(permissionIntent, REQUEST_VPN_PERMISSION)
        } else {
            connect()
        }
    }

    private fun connect() {
        val configuration = runCatching { configStore.read() }.getOrNull()
        if (configuration.isNullOrBlank()) {
            status.text = "Import a valid WireGuard configuration first."
            return
        }

        setBusy(true, "Connecting…")
        VpnRuntime.executor.execute {
            try {
                val controller = VpnRuntime.wireGuard(applicationContext)
                controller.connect(configuration)
                runOnUiThread {
                    val connected = controller.isConnected()
                    status.text = if (connected) "WIREGUARD CONNECTED" else "Connection not confirmed"
                    connectButton.text = if (connected) "DISCONNECT" else "CONNECT"
                    setBusy(false)
                }
            } catch (_: Exception) {
                runOnUiThread {
                    status.text = "Connection failed. Check the configuration and server."
                    connectButton.text = "CONNECT"
                    setBusy(false)
                }
            }
        }
    }

    private fun disconnect() {
        setBusy(true, "Disconnecting…")
        VpnRuntime.executor.execute {
            try {
                VpnRuntime.wireGuard(applicationContext).disconnect()
                runOnUiThread {
                    status.text = "DISCONNECTED"
                    connectButton.text = "CONNECT"
                    setBusy(false)
                }
            } catch (_: Exception) {
                runOnUiThread {
                    status.text = "Unable to confirm disconnection. Check Android VPN settings."
                    setBusy(false)
                }
            }
        }
    }

    @Deprecated("Uses the platform activity-result API to avoid an additional dependency.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_VPN_PERMISSION -> {
                if (resultCode == RESULT_OK) connect()
                else status.text = "VPN permission was not granted."
            }
            REQUEST_IMPORT_CONFIG -> {
                if (resultCode == RESULT_OK && data?.data != null) importConfiguration(data.data!!)
            }
        }
    }

    private fun importConfiguration(uri: android.net.Uri) {
        try {
            val input = contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Unable to open selected file.")
            val bytes = input.use { stream ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= MAX_CONFIG_BYTES) {
                        "Configuration file is too large."
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            val configuration = String(bytes, Charsets.UTF_8)
            WireGuardController.parseAndValidate(configuration)
            configStore.save(configuration)
            status.text = "Configuration imported and encrypted on this device."
            refreshControls()
        } catch (_: Exception) {
            status.text = "Import failed. Select a valid WireGuard configuration file."
        }
    }

    private fun refreshControls() {
        val hasConfig = runCatching { !configStore.read().isNullOrBlank() }.getOrDefault(false)
        val connected = runCatching {
            VpnRuntime.wireGuard(applicationContext).isConnected()
        }.getOrDefault(false)

        if (connected) status.text = "WIREGUARD CONNECTED"
        else if (hasConfig) status.text = "WireGuard configuration ready"
        else status.text = "No configuration imported"

        connectButton.isEnabled = hasConfig
        connectButton.text = if (connected) "DISCONNECT" else "CONNECT"

        // Replacing a saved profile while its previous version is active can
        // make the UI imply that the new profile is already in use.
        importButton.isEnabled = !connected
    }

    private fun setBusy(busy: Boolean, message: String? = null) {
        if (message != null) status.text = message
        connectButton.isEnabled = !busy
        importButton.isEnabled = !busy
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun matchWidth(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

    private companion object {
        const val REQUEST_IMPORT_CONFIG = 1001
        const val REQUEST_VPN_PERMISSION = 1002
        const val MAX_CONFIG_BYTES = 256 * 1024
    }
}
