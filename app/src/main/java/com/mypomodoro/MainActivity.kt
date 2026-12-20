package com.mypomodoro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.mypomodoro.screenpinning.ScreenPinning
import com.mypomodoro.ui.screens.FocusApp
import com.mypomodoro.viewmodel.FocusViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pinning by lazy { ScreenPinning(this) }
    private val unpin: () -> Unit = { if (pinning.active) runCatching { stopLockTask() } }
    private val model by viewModels<FocusViewModel>()
    private val requesting = mutableStateOf(false)
    private val showSettings = mutableStateOf(false)
    private var pendingMeditation = false
    private var pendingMinutes: Int? = null
    private val requestNotification = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        val minutes = pendingMinutes
        pendingMinutes = null
        if (minutes != null) requestFocus(minutes, pendingMeditation)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingMinutes = savedInstanceState?.getInt("pending_minutes")?.takeIf { it > 0 }
        pendingMeditation = savedInstanceState?.getBoolean("meditation") ?: false
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(0, 0))
        model.timer.attach(unpin)
        setContent {
            FocusApp(model, requesting.value, showSettings.value, ::requestFocus,
                { showSettings.value = false },
                { showSettings.value = false; startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) })
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("meditation", pendingMeditation)
        pendingMinutes?.let { outState.putInt("pending_minutes", it) }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        model.timer.requestRefresh()
    }

    override fun onDestroy() {
        model.timer.detach(unpin)
        super.onDestroy()
    }

    private fun requestFocus(minutes: Int, meditation: Boolean) {
        if (requesting.value) return
        val preferences = getPreferences(MODE_PRIVATE)
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !preferences.getBoolean("asked_notifications", false)) {
            preferences.edit().putBoolean("asked_notifications", true).apply()
            pendingMeditation = meditation
            pendingMinutes = minutes
            requestNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        model.timer.clearNotice()
        requesting.value = true
        lifecycleScope.launch {
            try {
                if (model.session.value != null) return@launch
                if (meditation) {
                    model.timer.start(minutes, true)
                    return@launch
                }
                if (runCatching { startLockTask() }.isFailure) {
                    showSettings.value = true
                    return@launch
                }
                val timeout = SystemClock.elapsedRealtime() + 20_000
                while (!pinning.active && (!hasWindowFocus() || SystemClock.elapsedRealtime() < timeout)) {
                    delay(150)
                }
                if (!pinning.active) {
                    showSettings.value = true
                } else if (!model.timer.start(minutes)) {
                    unpin()
                }
            } finally {
                requesting.value = false
            }
        }
    }
}
