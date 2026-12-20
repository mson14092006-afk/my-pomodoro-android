package com.mypomodoro.timer

import android.app.*
import android.content.Intent
import com.mypomodoro.sound.LoopPlayer
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp
import com.mypomodoro.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class MeditationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var playback: Job? = null
    private val app get() = application as PomodoroApp
    private val player by lazy {
        LoopPlayer(this, preview = false) {
            app.timer.musicUnavailable()
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("music", "Nhạc thiền", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        startForeground(2, Notification.Builder(this, "music")
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("Đang thiền")
            .setContentText("Chạm để quay lại đồng hồ").setContentIntent(open).setOngoing(true).build())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        playback?.cancel()
        playback = scope.launch {
            val timer = app.timer
            timer.refreshIfRunning()
            val current = timer.session.first()
            if (current?.meditation == true && current.completedAt == null) {
                val plan = app.sounds.sessionPlan()
                player.play(plan)
                val ended = timer.session.first { it?.id != current.id || it.completedAt != null }
                if (ended?.id == current.id && plan.bell && plan.volume > 0f) {
                    player.finish(plan.volume)
                    delay(5100)
                }
            }
            stopSelf(startId)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        player.close()
        super.onDestroy()
    }
}
