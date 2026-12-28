package com.mypomodoro

import com.mypomodoro.reminder.ReminderCadence
import com.mypomodoro.reminder.UsageXpPenalty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageXpPenaltyTest {
    @Test fun fiveMinuteReminderDoesNotDeductXp() {
        val penalty = UsageXpPenalty()
        val reminder = ReminderCadence(5 * 60_000L)
        assertFalse(reminder.tick(0))
        assertEquals(0, penalty.due(0))
        assertTrue(reminder.tick(5 * 60_000L))
        assertEquals(0, penalty.due(5 * 60_000L))
        assertEquals(0, penalty.due(30 * 60_000L - 1))
        assertEquals(2, penalty.due(30 * 60_000L))
    }

    @Test fun chargesEachThirtyMinuteMilestoneOnlyOnceAndRestartsAfterReset() {
        val penalty = UsageXpPenalty()
        penalty.due(0)
        listOf(2, 4, 6, 8).forEachIndexed { index, amount ->
            val milestone = (index + 1) * 30 * 60_000L
            assertEquals(0, penalty.due(milestone - 1))
            assertEquals(amount, penalty.due(milestone))
            penalty.account(amount)
            assertEquals(0, penalty.due(milestone))
        }
        assertEquals(0, penalty.due(150 * 60_000L))
        penalty.reset()
        assertEquals(0, penalty.due(160 * 60_000L))
        assertEquals(2, penalty.due(190 * 60_000L))
    }

    @Test fun resumesAfterAStallAndRetriesUnrecordedDeductions() {
        val penalty = UsageXpPenalty()
        penalty.due(0)
        assertEquals(6, penalty.due(63 * 60_000L))
        assertEquals(6, penalty.due(64 * 60_000L))
        penalty.account(6)
        assertEquals(0, penalty.due(65 * 60_000L))
    }
}
