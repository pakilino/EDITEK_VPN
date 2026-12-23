package com.editek.vpn

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Lightweight native starter screen.
 *
 * The connect action is intentionally disabled until a real protocol engine,
 * configuration validation, and VPN service lifecycle are integrated.
 * Never display a connected/protected state before the engine confirms it.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        val status = TextView(this).apply {
            text = "SETUP IN PROGRESS"
            textSize = 13f
            setTextColor(Color.rgb(250, 204, 21))
            gravity = Gravity.CENTER
            setPadding(0, dp(36), 0, dp(20))
        }

        val connect = Button(this).apply {
            text = "CONNECT"
            isEnabled = false
            contentDescription = "Connect unavailable until VPN engines are integrated"
        }

        val explanation = TextView(this).apply {
            text = "VPN connection is not available in this build yet. " +
                "Protocol engines and verified server configuration are being integrated. " +
                "This app will never report protection when no tunnel is active."
            textSize = 14f
            setTextColor(Color.rgb(203, 213, 225))
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, 0)
        }

        root.addView(brand, matchWidth())
        root.addView(subtitle, matchWidth())
        root.addView(status, matchWidth())
        root.addView(connect, matchWidth())
        root.addView(explanation, matchWidth())

        setContentView(root)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun matchWidth(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
}
