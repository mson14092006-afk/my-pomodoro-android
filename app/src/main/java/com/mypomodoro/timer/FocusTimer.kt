package com.mypomodoro.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.provider.Settings
import com.mypomodoro.PomodoroApp
import com.mypomodoro.data.repository.FocusRepository
import com.mypomodoro.domain.model.Session
import com.mypomodoro.screenpinning.ScreenPinning
import com.mypomodoro.domain.usecase.DayProgress
import com.mypomodoro.domain.usecase.completedStreak
import com.mypomodoro.domain.usecase.level
import com.mypomodoro.domain.usecase.rank
import com.mypomodoro.domain.usecase.Rank
import com.mypomodoro.domain.usecase.durations
import com.mypomodoro.domain.usecase.meditationDurations
import com.mypomodoro.widget.ProgressWidget
import com.mypomodoro.notifications.FocusNotifications
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

data class Reward(val level: Int, val title: Rank?)

class FocusTimer(private val context: Context, private val repository: FocusRepository) {
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notifications = FocusNotifications(context)
    private val pinning = ScreenPinning(context)
    private var unpin: (() -> Unit)? = null
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val pending = PendingIntent.getBroadcast(context, 0, Intent(context, DeadlineReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private val boot get() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private val _notice = MutableStateFlow<String?>(null)
    val notice = _notice.asStateFlow()
    private val _reward = MutableStateFlow<Reward?>(null)
    val reward = _reward.asStateFlow()

    fun clearReward() { _reward.value = null }

    suspend fun resetProgress() = mutex.withLock {
        if (session.first() == null) {
            repository.resetProgress()
            clearReward()
            ProgressWidget.refresh(context)
        }
    }
    val session = repository.session
    val clock = MutableStateFlow(SystemClock.elapsedRealtime())

    init {
        scope.launch {
            while (isActive) {
                refreshIfRunning()
                delay(500)
            }
        }
    }

    fun attach(callback: () -> Unit) {
        unpin = callback
        scope.launch {
            refreshIfRunning()
            val completed = session.first()
            if (completed?.completedAt != null && completed.usesScreenPinning) unpin?.invoke()
        }
    }

    fun detach(callback: () -> Unit) {
        if (unpin === callback) unpin = null
    }

    fun musicUnavailable() { _notice.value = "Nhạc đã dừng. Đồng hồ thiền vẫn chạy." }
    fun clearNotice() { _notice.value = null }
    fun requestRefresh() { scope.launch { refreshIfRunning() } }

    suspend fun start(minutes: Int, meditation: Boolean = false): Boolean = mutex.withLock {
        val allowed = if (meditation) meditationDurations else durations
        if (minutes !in allowed || (!meditation && !pinning.active) || session.first() != null || boot < 0) return@withLock false
        val elapsed = SystemClock.elapsedRealtime()
        val value = Session(UUID.randomUUID().toString(), minutes, System.currentTimeMillis(),
            elapsed + minutes * 60_000L, boot, usesScreenPinning = !meditation, meditation = meditation)
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, value.deadline, pending)
        repository.save(value)
        if (meditation) {
            val sounds = (context.applicationContext as PomodoroApp).sounds
            sounds.prepareSession()
            if (sounds.sessionPlan().levels().isNotEmpty()) {
                runCatching { context.startForegroundService(Intent(context, MeditationService::class.java)) }
                    .onFailure { _notice.value = "Không thể khởi động nhạc thiền." }
            }
        }
        clock.value = elapsed
        true
    }

    suspend fun cancelMeditation() = mutex.withLock {
        val value = session.first() ?: return@withLock
        if (value.meditation && value.completedAt == null && SystemClock.elapsedRealtime() < value.deadline) {
            alarms.cancel(pending)
            repository.save(null)
        }
    }

    suspend fun refreshIfRunning() = mutex.withLock {
        val elapsed = SystemClock.elapsedRealtime()
        clock.value = elapsed
        val value = session.first() ?: return@withLock
        if (value.completedAt != null) return@withLock
        if (value.boot != boot || (!value.meditation && (!value.usesScreenPinning || !pinning.active))) {
            alarms.cancel(pending)
            repository.save(null)
            _notice.value = if (value.meditation) "Phiên thiền đã hủy do khởi động lại máy."
                else "Phiên đã hủy vì ghim màn hình không còn hiệu lực."
            return@withLock
        }
        if (elapsed < value.deadline) return@withLock
        val finished = System.currentTimeMillis() - (elapsed - value.deadline)
        val day = Instant.ofEpochMilli(finished).atZone(ZoneId.systemDefault()).toLocalDate()
        repository.save(value.copy(completedAt = finished, localDate = day.toString()))
        alarms.cancel(pending)
        if (value.usesScreenPinning) unpin?.invoke()
        if (notifications.completion(value.id, value.minutes, value.meditation) || value.meditation) return@withLock
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 35) }.getOrNull()
        if (tone != null) {
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 250)
            scope.launch {
                delay(350)
                tone.release()
            }
        }
    }

    suspend fun dismiss(credit: Boolean) = mutex.withLock {
        val value = session.first() ?: return@withLock
        if (value.completedAt == null) return@withLock
        if (credit) {
            val before = repository.days.first()
            if (repository.credit(value)) {
                val after = repository.days.first()
                val previousXp = before.values.sumOf(DayProgress::xp)
                val xp = after.values.sumOf(DayProgress::xp)
                if (level(xp) > level(previousXp)) {
                    _reward.value = Reward(level(xp), rank(xp).takeIf { it != rank(previousXp) })
                }
                val date = LocalDate.parse(requireNotNull(value.localDate))
                if (after[date]?.complete == true && before[date]?.complete != true) {
                    val today = LocalDate.now()
                    val chain = completedStreak(after, today)
                    notifications.goal(date.toString(), chain.takeIf { it > completedStreak(before, today) } ?: 0)
                }
                ProgressWidget.refresh(context)
            }
        }
        if (value.usesScreenPinning) unpin?.invoke()
        repository.save(null)
    }
}

class DeadlineReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val timer = (context.applicationContext as PomodoroApp).timer
        CoroutineScope(Dispatchers.Main).launch {
            try {
                timer.refreshIfRunning()
            } finally {
                result.finish()
            }
        }
    }
}
