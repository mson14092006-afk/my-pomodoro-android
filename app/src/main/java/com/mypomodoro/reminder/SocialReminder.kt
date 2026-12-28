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
import android.database.sqlite.SQLiteException
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp
import com.mypomodoro.settings.ReminderOptions
import com.mypomodoro.settings.reminderAppLabel
import com.mypomodoro.settings.ReminderPermissions
import com.mypomodoro.R
import com.mypomodoro.widget.ProgressWidget
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SocialReminder : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val usage by lazy { getSystemService(UsageStatsManager::class.java) }
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }
    private val foreground = ReminderForeground()
    private val app get() = application as PomodoroApp
    private val settings get() = app.settings
    private val penalty = UsageXpPenalty()
    private var options = ReminderOptions()
    private var cadence = ReminderCadence(options.minutes * 60_000L)
    private var screenGeneration = 0
    private var lastQueryAt: Long? = null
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
        if (options.apps != value.apps) penalty.reset()
        options = value
        cadence = ReminderCadence(value.minutes * 60_000L)
    }

    private fun clearUsage() {
        foreground.clear()
        lastQueryAt = null
        resetCadences()
    }

    private fun resetCadences() {
        cadence.reset()
        penalty.reset()
    }

    private fun isScreenAvailable() =
        getSystemService(PowerManager::class.java).isInteractive &&
            !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private suspend fun poll() {
        if (!isScreenAvailable()) {
            clearUsage()
            return
        }
        val now = System.currentTimeMillis()
        lastQueryAt?.let { previous ->
            if (now < previous || now - previous > FOREGROUND_HISTORY_MS) clearUsage()
        }
        val screenAtQuery = screenGeneration
        // Usage events are delivered asynchronously. Re-read recent events and recover the
        // foreground package from history after starting or losing the tracking session.
        val lookbackStart = lastQueryAt?.minus(EVENT_OVERLAP_MS) ?: (now - FOREGROUND_HISTORY_MS)
        val updates = withContext(Dispatchers.IO) {
            runCatching {
                val events = usage.queryEvents(lookbackStart.coerceAtLeast(0L), now)
                val event = UsageEvents.Event()
                buildList {
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                            add(event.timeStamp to event.packageName)
                        }
                    }
                }
            }.getOrNull()
        }
        // The screen-off broadcast can arrive while reading usage events.
        if (updates == null || screenAtQuery != screenGeneration || !isScreenAvailable()) {
            clearUsage()
            return
        }
        lastQueryAt = now
        val currentOptions = settings.reminder.value
        if (options != currentOptions) updateOptions(currentOptions)
        for ((time, pkg) in updates) {
            if (foreground.resume(time, pkg, options.tracks(pkg))) resetCadences()
        }
        val id = foreground.packageName ?: return
        if (!options.tracks(id)) return
        val elapsed = SystemClock.elapsedRealtime()
        val reminderDue = cadence.tick(elapsed)
        val deducted = deductDueXp(elapsed, screenAtQuery)
        if ((reminderDue || deducted > 0) && canNotify(this)) {
            if (deducted > 0) cadence.restart(elapsed)
            showNotification(reminderAppLabel(this, id), options.minutes, deducted)
        }
    }

    private suspend fun deductDueXp(elapsed: Long, screenAtQuery: Int): Int {
        val due = penalty.due(elapsed)
        if (due == 0) return 0
        val deducted = try {
            app.repository.deductUsageXp(LocalDate.now(), due)
        } catch (failure: SQLiteException) {
            Log.w("SocialReminder", "Could not save usage XP deduction", failure)
            return 0
        }
        if (screenAtQuery == screenGeneration) penalty.account(due)
        if (deducted > 0) ProgressWidget.refresh(this)
        return deducted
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

    private fun showNotification(app: String, minutes: Int, deducted: Int) {
        notifications.createNotificationChannel(NotificationChannel(PROMPT_CHANNEL, "Lời nhắc ứng dụng", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(this, 710,
            Intent(this, MainActivity::class.java).setAction(MainActivity.OPEN_FOCUS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val prompt = Notification.Builder(this, PROMPT_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Đến lúc tập trung")
            .setContentText(if (deducted > 0) "$app · −$deducted XP" else "$app · $minutes phút")
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "Về tập trung", open).build())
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
        private const val EVENT_OVERLAP_MS = 15_000L
        private const val FOREGROUND_HISTORY_MS = 30 * 60_000L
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
