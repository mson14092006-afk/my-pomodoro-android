package com.mypomodoro

import com.mypomodoro.reminder.ReminderForeground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderForegroundTest {
    @Test
    fun delayedOutsideEventResetsCadenceOnceWithoutReplacingNewerForeground() {
        val foreground = ReminderForeground()
        assertTrue(foreground.resume(10, "launcher", tracked = false))
        assertFalse(foreground.resume(30, "tracked", tracked = true))

        assertTrue(foreground.resume(20, "settings", tracked = false))
        assertEquals("tracked", foreground.packageName)
        assertFalse(foreground.resume(20, "settings", tracked = false))
        assertFalse(foreground.resume(10, "launcher", tracked = false))
    }

    @Test
    fun afterTrackingGapTheCurrentAppCanBeRecoveredFromExistingEvents() {
        val foreground = ReminderForeground()
        foreground.resume(10, "launcher", tracked = false)
        foreground.resume(20, "tracked", tracked = true)
        foreground.clear()

        assertNull(foreground.packageName)
        assertTrue(foreground.resume(10, "launcher", tracked = false))
        assertFalse(foreground.resume(20, "tracked", tracked = true))
        assertEquals("tracked", foreground.packageName)
    }
}
