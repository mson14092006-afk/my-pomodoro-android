package com.mypomodoro

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mypomodoro.settings.ReminderPermissions
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import com.mypomodoro.reminder.SocialReminder
import com.mypomodoro.widget.ProgressWidget
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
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
    companion object {
        const val OPEN_FOCUS = "com.mypomodoro.OPEN_FOCUS"
        const val OPEN_MEDITATION = "com.mypomodoro.OPEN_MEDITATION"
        const val OPEN_STREAK = "com.mypomodoro.OPEN_STREAK"
    }

    private val destination = mutableStateOf<Pair<String, Long>?>(null)
    private val reminderPermissions = mutableStateOf(ReminderPermissions())

    private val pinning by lazy { ScreenPinning(this) }
    private val unpin: () -> Unit = { if (pinning.active) runCatching { stopLockTask() } }
    private val model by viewModels<FocusViewModel>()
    private val requesting = mutableStateOf(false)
    private val showSettings = mutableStateOf(false)
    private var enableReminderWhenReady = false
    private var pendingMeditation = false
    private var pendingMinutes: Int? = null
    private val requestReminderUsage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshReminderPermissions()
        if (enableReminderWhenReady && reminderPermissions.value.usage && !reminderPermissions.value.notifications) {
            grantReminderNotification()
        }
    }
    private val requestReminderNotification = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshReminderPermissions()
    }
    private val requestNotification = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        val minutes = pendingMinutes
        pendingMinutes = null
        if (minutes != null) requestFocus(minutes, pendingMeditation)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableReminderWhenReady = savedInstanceState?.getBoolean("enable_reminder_when_ready") ?: false
        pendingMinutes = savedInstanceState?.getInt("pending_minutes")?.takeIf { it > 0 }
        pendingMeditation = savedInstanceState?.getBoolean("meditation") ?: false
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(0, 0))
        model.timer.attach(unpin)
        handleDestination(intent)
        setContent {
            val appearance by model.settings.appearance.collectAsStateWithLifecycle()
            val dark = appearance.isDark(isSystemInDarkTheme())
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(0, 0) { dark },
                    navigationBarStyle = SystemBarStyle.auto(0xE6FFFFFF.toInt(), 0x80111B16.toInt()) { dark },
                )
            }
            FocusApp(model, requesting.value, showSettings.value, ::requestFocus,
                { showSettings.value = false },
                { showSettings.value = false; startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                destination.value, { destination.value = null }, reminderPermissions.value,
                ::grantUsage, ::grantReminderNotification, ::toggleReminder, ::pinWidget, appearance, dark)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("enable_reminder_when_ready", enableReminderWhenReady)
        outState.putBoolean("meditation", pendingMeditation)
        pendingMinutes?.let { outState.putInt("pending_minutes", it) }
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDestination(intent)
    }

    private fun handleDestination(intent: Intent) {
        val action = intent.action
        if (action == OPEN_STREAK || action == OPEN_FOCUS || action == OPEN_MEDITATION) {
            destination.value = action to SystemClock.elapsedRealtime()
            intent.action = null
        }
    }

    private fun grantUsage() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        if (runCatching { requestReminderUsage.launch(intent) }.isFailure) openSystemSettings(intent)
    }

    private fun grantReminderNotification() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val prefs = getPreferences(MODE_PRIVATE)
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            (!prefs.getBoolean("asked_reminder_notification", false) || shouldShowRequestPermissionRationale(permission))) {
            prefs.edit().putBoolean("asked_reminder_notification", true).apply()
            requestReminderNotification.launch(permission)
        } else {
            openSystemSettings(SocialReminder.notificationSettingsIntent(this))
        }
    }

    private fun openSystemSettings(intent: Intent) {
        if (runCatching { startActivity(intent) }.isFailure) {
            Toast.makeText(this, "Mở Cài đặt Android và tìm My Pomodoro để cấp quyền.", Toast.LENGTH_LONG).show()
        }
    }

    private fun pinWidget(): Boolean {
        val manager = AppWidgetManager.getInstance(this)
        return runCatching {
            manager.isRequestPinAppWidgetSupported &&
                manager.requestPinAppWidget(ComponentName(this, ProgressWidget::class.java), null, null)
        }.getOrDefault(false)
    }

    private fun toggleReminder(enabled: Boolean): Boolean {
        val service = Intent(this, SocialReminder::class.java)
        if (enabled && model.settings.reminder.value.apps.isEmpty()) return false
        if (enabled && !reminderPermissions.value.granted) {
            enableReminderWhenReady = true
            if (!reminderPermissions.value.usage) grantUsage() else grantReminderNotification()
            return true
        }
        enableReminderWhenReady = false
        model.settings.reminderEnabled = enabled
        return runCatching {
            if (enabled) startForegroundService(service) else stopService(service)
        }.onFailure { model.settings.reminderEnabled = false }.isSuccess
    }

    override fun onResume() {
        super.onResume()
        model.timer.requestRefresh()
        refreshReminderPermissions()
        ProgressWidget.refresh(this)
    }

    private fun refreshReminderPermissions() {
        reminderPermissions.value = SocialReminder.permissions(this)
        val wantsReminder = enableReminderWhenReady || model.settings.reminderEnabled
        if (wantsReminder && !SocialReminder.running.value && reminderPermissions.value.granted &&
            model.settings.reminder.value.apps.isNotEmpty()) {
            if (!toggleReminder(true)) Toast.makeText(this, "Chưa bật được lời nhắc. Vui lòng thử lại.", Toast.LENGTH_LONG).show()
        }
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
