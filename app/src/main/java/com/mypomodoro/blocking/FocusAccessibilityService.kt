package com.mypomodoro.blocking

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.PowerManager
import android.os.SystemClock
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp

class FocusAccessibilityService : AccessibilityService() {
    private val timer get() = (application as PomodoroApp).timer
    private var lastRedirect = -REDIRECT_INTERVAL

    override fun onServiceConnected() {
        connected = true
        timer.requestRefresh()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val now = SystemClock.elapsedRealtime()
        if (!timer.canRedirect(now) || event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val power = getSystemService(PowerManager::class.java)
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!power.isInteractive || keyguard.isKeyguardLocked || now - lastRedirect < REDIRECT_INTERVAL) return
        val foreground = event.packageName?.toString() ?: return
        if (foreground == packageName || !runCatching { shouldRedirect(foreground) }.getOrDefault(false)) return
        lastRedirect = now
        runCatching {
            startActivity(Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }
    }

    private fun shouldRedirect(foreground: String): Boolean {
        val telecom = getSystemService(TelecomManager::class.java)
        if (foreground == telecom?.defaultDialerPackage || foreground == telecom?.systemDialerPackage) return false
        @Suppress("DEPRECATION")
        val info = runCatching { packageManager.getApplicationInfo(foreground, 0) }.getOrNull() ?: return false
        val system = info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return !system || foreground in preinstalledDistractions
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    private fun disconnect() {
        if (!connected) return
        connected = false
        timer.onServiceDisconnected()
    }

    companion object {
        private const val REDIRECT_INTERVAL = 1_500L
        private val preinstalledDistractions = setOf("com.google.android.youtube", "com.facebook.katana",
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        var connected = false
            private set
    }
}
