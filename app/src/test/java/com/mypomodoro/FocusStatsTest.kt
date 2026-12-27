package com.mypomodoro

import com.mypomodoro.domain.usecase.*
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusStatsTest {
    private val day = LocalDate.of(2026, 12, 4)
    private val totals = mapOf(day.minusDays(3) to 75, day.minusDays(2) to 60,
        day.minusDays(1) to 90, day to 30)

    @Test fun existingUnsupportedPresetFallsBackToThirty() {
        assertEquals(listOf(10, 30, 60), durations)
        assertEquals(10, selectedDuration(10))
        assertEquals(60, selectedDuration(60))
        assertEquals(30, selectedDuration(15))
        assertEquals(30, selectedDuration(45))
        assertEquals(30, selectedDuration(null))
    }

    @Test fun incompleteTodayKeepsYesterdayStreak() {
        assertEquals(3, streak(totals, day))
    }

    @Test fun missedDayBreaksStreakAtMidnight() {
        assertEquals(0, streak(totals, day.plusDays(1)))
    }

    @Test fun completedTodayExtendsStreakAndCountsOnce() {
        assertEquals(4, streak(totals + (day to 120), day))
    }

    @Test fun streakCanCrossMonthBoundaryAndMonthTotalIsScoped() {
        val first = LocalDate.of(2026, 12, 1)
        val history = mapOf(first.minusDays(1) to 60, first to 75)
        assertEquals(2, streak(history, first))
        assertEquals(60, monthTotal(history, YearMonth.of(2026, 11)))
        assertEquals(75, monthTotal(history, YearMonth.of(2026, 12)))
    }

    @Test fun thirtyMinuteCountdownUsesElapsedDeadline() {
        val start = 100_000L
        val deadline = start + 30 * 60_000
        assertEquals(1800, remainingSeconds(deadline, start))
        assertEquals(1368, remainingSeconds(deadline, start + 432_001))
        assertEquals(1, remainingSeconds(deadline, deadline - 1))
        assertEquals(0, remainingSeconds(deadline, deadline + 10_000))
    }

    @Test fun dailyGoalsAreIndependentAndOnlyCreditOnce() {
        assertEquals(0, DayProgress(59, 4).xp)
        assertEquals(20, DayProgress(60, 0).xp)
        assertEquals(40, DayProgress(0, 5).xp)
        assertEquals(60, DayProgress(180, 60).xp)
        assertEquals(2, completedStreak(mapOf(day.minusDays(1) to DayProgress(60), day to DayProgress(0, 5)), day))
    }

    @Test fun levelAndRankThresholds() {
        assertEquals(1, level(119))
        assertEquals(2, level(120))
        assertEquals(3, level(479))
        assertEquals(4, level(480))
        assertEquals(Rank.TAN_THU, rank(479))
        assertEquals(Rank.TAP_SU, rank(480))
        Rank.entries.zipWithNext().forEach { (previous, next) ->
            assertEquals(previous, rank(next.requiredXp - 1))
            assertEquals(next, rank(next.requiredXp))
        }
        assertEquals(Rank.HUYEN_THOAI, rank(Rank.HUYEN_THOAI.requiredXp))
    }

    @Test fun reminderRepeatsUnlessTheCurrentRunEnds() {
        val cadence = com.mypomodoro.reminder.ReminderCadence(intervalMillis = 900)
        assertEquals(false, cadence.tick(0))
        assertEquals(false, cadence.tick(899))
        assertEquals(true, cadence.tick(900))
        assertEquals(true, cadence.tick(1800))
        cadence.reset()
        assertEquals(false, cadence.tick(1801))
        assertEquals(false, cadence.tick(2700))
        assertEquals(true, cadence.tick(2701))
    }

    @Test fun progressResetsOnlyWhenPromotedAndStaysFullAtTop() {
        assertEquals(0.5f, rank(240).progress(240), 0.001f)
        assertEquals(0f, rank(480).progress(480), 0.001f)
        val top = Rank.HUYEN_THOAI.requiredXp
        assertEquals(1f, rank(top).progress(top), 0.001f)
    }
}
