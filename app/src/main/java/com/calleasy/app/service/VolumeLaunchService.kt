package com.calleasy.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.calleasy.app.MainActivity

/**
 * Abre la app al mantener presionado "subir volumen" (también con el teléfono bloqueado).
 * Un toque corto no se consume, así que el volumen sigue funcionando normal.
 */
class VolumeLaunchService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var holding = false

    private val launch = Runnable {
        holding = false
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_VOLUME_UP) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (!holding && event.repeatCount == 0) {
                holding = true
                handler.postDelayed(launch, HOLD_MS)
            }
            KeyEvent.ACTION_UP -> if (holding) {
                holding = false
                handler.removeCallbacks(launch)
            }
        }
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        holding = false
        handler.removeCallbacks(launch)
    }

    override fun onDestroy() {
        handler.removeCallbacks(launch)
        super.onDestroy()
    }

    companion object {
        /** Tiempo que hay que mantener el botón. */
        const val HOLD_MS = 1_500L

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val me = "${context.packageName}/${VolumeLaunchService::class.java.name}"
            return enabled.split(':').any { it.equals(me, ignoreCase = true) }
        }
    }
}
