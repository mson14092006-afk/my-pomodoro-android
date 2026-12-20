package com.mypomodoro.timer

import android.app.*
import android.content.Intent
import android.media.*
import android.os.PowerManager
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp
import com.mypomodoro.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class MeditationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: MediaPlayer? = null
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> player?.start()
                AudioManager.AUDIOFOCUS_LOSS -> {
                    (application as PomodoroApp).timer.musicUnavailable()
                    stopSelf()
                }
                else -> player?.pause()
            }
        }.build()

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
        scope.launch {
            val timer = (application as PomodoroApp).timer
            timer.refreshIfRunning()
            val current = timer.session.first()
            if (current?.meditation != true || current.completedAt != null) {
                stopSelf()
                return@launch
            }
            if (audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                player = MediaPlayer.create(this@MeditationService, R.raw.lotus)?.apply {
                    setWakeMode(this@MeditationService, PowerManager.PARTIAL_WAKE_LOCK)
                    isLooping = true
                    start()
                }
            }
            if (player == null) {
                timer.musicUnavailable()
                stopSelf()
                return@launch
            }
            timer.session.first { it?.id != current.id || it.completedAt != null }
            stopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        audio.abandonAudioFocusRequest(focus)
        player?.release()
        player = null
        super.onDestroy()
    }
}
