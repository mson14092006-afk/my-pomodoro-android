package com.mypomodoro.reminder

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp
import com.mypomodoro.settings.ReminderOptions
import com.mypomodoro.settings.reminderAppLabel
import com.mypomodoro.settings.ReminderPermissions
import com.mypomodoro.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SocialReminder : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val usage by lazy { getSystemService(UsageStatsManager::class.java) }
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }
    private var currentPackage: String? = null
    private val settings get() = (application as PomodoroApp).settings
    private var options = ReminderOptions()
    private var cadence = ReminderCadence(options.minutes * 60_000L)
    private var screenGeneration = 0
    private var cursor = 0L
    private var monitor: Job? = null
    private var receiverRegistered = false
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            screenGeneration++
            clearUsage()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) settings.reminderEnabled = false
        if (!settings.reminderEnabled || settings.reminder.value.apps.isEmpty() || !permissions(this).granted) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (monitor != null) return START_STICKY
        updateOptions(settings.reminder.value)
        startForeground(710, statusNotification())
        _running.value = true
        cursor = System.currentTimeMillis()
        registerReceiver(screen, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
        monitor = scope.launch {
            while (isActive && settings.reminderEnabled && settings.reminder.value.apps.isNotEmpty() &&
                permissions(this@SocialReminder).granted) {
                poll()
                delay(1_000)
            }
            stopSelf()
        }
        return START_STICKY
    }

    private fun updateOptions(value: ReminderOptions) {
        options = value
        cadence = ReminderCadence(value.minutes * 60_000L)
    }

    private fun clearUsage() {
        currentPackage = null
        cadence.reset()
    }

    private suspend fun poll() {
        val now = System.currentTimeMillis()
        if (now < cursor || now - cursor > 10_000L ||
            !getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked) {
            cursor = now
            clearUsage()
            return
        }
        val screenAtQuery = screenGeneration
        val from = cursor
        cursor = now
        val updates = withContext(Dispatchers.IO) {
            runCatching {
                val events = usage.queryEvents(from, now)
                val event = UsageEvents.Event()
                buildList {
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        add(event.eventType to event.packageName)
                    }
                }
            }.getOrNull()
        }
        if (updates == null) {
            clearUsage()
            return
        }
        // The screen-off broadcast can arrive while reading usage events.
        if (screenAtQuery != screenGeneration || !getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked) {
            clearUsage()
            return
        }
        val currentOptions = settings.reminder.value
        if (options != currentOptions) updateOptions(currentOptions)
        for ((type, pkg) in updates) {
            if (type == UsageEvents.Event.ACTIVITY_RESUMED) {
                currentPackage = pkg
                if (!options.tracks(pkg)) {
                    cadence.reset()
                }
            }
        }
        val id = currentPackage ?: return
        if (options.tracks(id) && cadence.tick(SystemClock.elapsedRealtime())) {
            val label = reminderAppLabel(this, id)
            if (canNotify(this)) showNotification(label, options.minutes)
        }
    }

    private fun statusNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Nhắc tập trung", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, SocialReminder::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Nhắc tập trung")
            .setContentText("Nhắc ứng dụng đang bật")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Tắt", stop).build())
            .build()
    }

    private fun showNotification(app: String, minutes: Int) {
        notifications.createNotificationChannel(NotificationChannel(PROMPT_CHANNEL, "Lời nhắc mạng xã hội", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(this, 710,
            Intent(this, MainActivity::class.java).setAction(MainActivity.OPEN_FOCUS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val prompt = Notification.Builder(this, PROMPT_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Đến lúc tập trung")
            .setContentText("$app  $minutes phút")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { notifications.notify(PROMPT_ID, prompt) }
    }

    override fun onDestroy() {
        scope.cancel()
        if (receiverRegistered) unregisterReceiver(screen)
        clearUsage()
        notifications.cancel(PROMPT_ID)
        _running.value = false
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "social_reminder"
        private const val PROMPT_CHANNEL = "social_reminder_alerts"
        private const val PROMPT_ID = 711
        private const val STOP = "com.mypomodoro.STOP_REMINDER"
        private val _running = MutableStateFlow(false)
        val running = _running.asStateFlow()

        fun permissions(context: Context) = ReminderPermissions(
            usage = hasUsageAccess(context),
            notifications = canNotify(context),
        )

        fun notificationSettingsIntent(context: Context): Intent {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channelExists = manager.getNotificationChannel(PROMPT_CHANNEL) != null
            return if (channelExists && manager.areNotificationsEnabled()) {
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, PROMPT_CHANNEL)
            } else {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }

        private fun canNotify(context: Context): Boolean =
            context.getSystemService(NotificationManager::class.java).let { manager ->
                manager.areNotificationsEnabled() &&
                    manager.getNotificationChannel(PROMPT_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
            }

        private fun hasUsageAccess(context: Context): Boolean =
            context.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName
            ) == AppOpsManager.MODE_ALLOWED
    }
}
