package com.mypomodoro

import android.content.Context
import android.media.MediaPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mypomodoro.sound.Sound
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SoundPlaybackTest {
    @Test fun everyBundledTrackDecodes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val files = Sound.entries.map { it.file } + R.raw.ending
        for (id in files) {
            val player = checkNotNull(MediaPlayer.create(context, id))
            try {
                val expected = if (id == R.raw.ending) 5000 else 48000
                assertTrue(context.resources.getResourceName(id), player.duration in expected-100..expected+100)
                player.setVolume(0f, 0f)
                player.start()
                assertTrue(player.isPlaying)
            } finally {
                player.release()
            }
        }
    }
}
