package com.mypomodoro

import com.mypomodoro.sound.Mode
import com.mypomodoro.sound.Sound
import com.mypomodoro.sound.SoundPlan
import org.junit.Assert.*
import org.junit.Test

class SoundPlanTest {
    @Test fun randomNeverRepeatsLastSession() {
        assertEquals(10, Sound.entries.size)
        Sound.entries.forEach { previous ->
            repeat(50) { assertNotEquals(previous, Sound.pick(previous)) }
        }
    }

    @Test fun silentSkipsPlaybackAndZeroLayersAreRemoved() {
        assertTrue(SoundPlan(mode = Mode.SILENT).levels().isEmpty())
        val plan = SoundPlan(mode = Mode.MIX, volume = .5f,
            mix = mapOf(Sound.RAIN to .8f, Sound.PIANO to .4f, Sound.FIRE to 0f))
        assertEquals(mapOf(Sound.RAIN to .4f, Sound.PIANO to .2f), plan.levels())
    }

    @Test fun mixRetainsBalanceAndLimitsCombinedPower() {
        val plan = SoundPlan(mode = Mode.MIX, volume = .8f,
            mix = mapOf(Sound.RAIN to 1f, Sound.FIRE to .5f, Sound.TEMPLE to 1f))
        val levels = plan.levels()
        assertEquals(2f, levels.getValue(Sound.RAIN) / levels.getValue(Sound.FIRE), .001f)
        assertEquals(.64f, levels.values.sumOf { (it * it).toDouble() }.toFloat(), .001f)
    }
}
