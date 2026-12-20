package com.mypomodoro.sound

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.PowerManager
import com.mypomodoro.R

/** One owner per preview or session. All calls run on the main thread. */
class LoopPlayer(context: Context, private val preview: Boolean, private val unavailable: () -> Unit) {
    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)
    private val players = mutableMapOf<Int, MediaPlayer>()
    private var acquired = false
    private var paused = false
    private val request = AudioFocusRequest.Builder(
        if (preview) AudioManager.AUDIOFOCUS_GAIN_TRANSIENT else AudioManager.AUDIOFOCUS_GAIN
    ).setOnAudioFocusChangeListener { change ->
        if (acquired) {
            if (change == AudioManager.AUDIOFOCUS_LOSS) fail()
            else {
                paused = change != AudioManager.AUDIOFOCUS_GAIN
                runCatching {
                    players.values.forEach { if (paused) it.pause() else it.start() }
                }.onFailure { fail() }
            }
        }
    }.build()

    private fun fail() {
        close()
        unavailable()
    }

    fun play(plan: SoundPlan) = update(plan.levels().mapKeys { it.key.file }, true)

    fun finish(volume: Float) {
        if (paused) close() else update(mapOf(R.raw.ending to volume), false)
    }

    private fun update(tracks: Map<Int, Float>, repeat: Boolean) {
        if (tracks.isEmpty()) return close()
        runCatching {
            if (!acquired) {
                check(audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                acquired = true
            }
            (players.keys - tracks.keys).forEach { players.remove(it)?.release() }
            tracks.forEach { (file, gain) ->
                val current = players[file]
                if (current != null) current.setVolume(gain, gain)
                else {
                    val player = checkNotNull(MediaPlayer.create(app, file))
                    players[file] = player
                    player.setOnErrorListener { _, _, _ -> fail(); true }
                    if (!preview) player.setWakeMode(app, PowerManager.PARTIAL_WAKE_LOCK)
                    player.isLooping = repeat
                    player.setVolume(gain, gain)
                    if (!paused) player.start()
                }
            }
        }.onFailure { fail() }
    }

    fun close() {
        players.values.forEach { it.release() }
        players.clear()
        if (acquired) audio.abandonAudioFocusRequest(request)
        acquired = false
        paused = false
    }
}
