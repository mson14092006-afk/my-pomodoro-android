package com.mypomodoro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.mypomodoro.blocking.FocusAccessibilityService
import com.mypomodoro.ui.screens.FocusApp
import com.mypomodoro.viewmodel.FocusViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model by viewModels<FocusViewModel>()
    private val requesting = mutableStateOf(false)
    private val showSettings = mutableStateOf(false)
    private var pendingMinutes: Int? = null
    private val requestNotification = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        val minutes = pendingMinutes
        pendingMinutes = null
        if (minutes != null) requestFocus(minutes)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingMinutes = savedInstanceState?.getInt("pending_minutes")?.takeIf { it > 0 }
        enableEdgeToEdge()
        lifecycleScope.launch {
            model.session.collect { session ->
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (session != null && session.completedAt == null && session.usesAccessibility) {
                    bars.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    bars.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
        setContent {
            FocusApp(model, requesting.value, showSettings.value, ::requestFocus,
                { showSettings.value = false },
                { showSettings.value = false; startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        pendingMinutes?.let { outState.putInt("pending_minutes", it) }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        model.timer.requestRefresh()
    }

    private fun requestFocus(minutes: Int) {
        if (requesting.value) return
        if (!FocusAccessibilityService.connected) {
            showSettings.value = true
            return
        }
        val preferences = getPreferences(MODE_PRIVATE)
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !preferences.getBoolean("asked_notifications", false)) {
            preferences.edit().putBoolean("asked_notifications", true).apply()
            pendingMinutes = minutes
            requestNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        model.timer.clearNotice()
        requesting.value = true
        lifecycleScope.launch {
            try {
                if (!model.timer.start(minutes) && !FocusAccessibilityService.connected) showSettings.value = true
            } finally {
                requesting.value = false
            }
        }
    }
}
