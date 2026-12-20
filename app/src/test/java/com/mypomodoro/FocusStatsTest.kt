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

    @Test fun meditationBonusDoesNotDoubleStreakMinutes() {
        assertEquals(listOf(5, 10, 15, 30, 60), meditationDurations)
        assertEquals(90, sessionXp(30, false) + sessionXp(30, true))
        assertEquals(0, streak(mapOf(day to 30), day))
        assertEquals(1, streak(mapOf(day to 60), day))
    }

    @Test fun levelAndRankThresholds() {
        assertEquals(1, level(99))
        assertEquals(2, level(100))
        assertEquals(
            listOf(0, 300, 800, 1500, 2400, 3500, 4800, 6300, 8000, 9900,
                12000, 14300, 16800, 19500, 22400, 25500, 28800, 32300, 36000, 39900),
            Rank.entries.map { it.requiredXp }
        )
        Rank.entries.zipWithNext().forEach { (previous, next) ->
            assertEquals(previous, rank(next.requiredXp - 1))
            assertEquals(next, rank(next.requiredXp))
        }
        assertEquals(Rank.HUYEN_THOAI, rank(40000))
    }

    @Test fun existingXpKeepsLevelAndUsesNewRank() {
        assertEquals(100, level(9900))
        assertEquals(Rank.HO_PHAP, rank(9900))
        assertEquals(Rank.THIEN_SU, rank(16800))
    }

    @Test fun progressResetsOnlyWhenPromotedAndStaysFullAtTop() {
        assertEquals(0.5f, rank(150).progress(150), 0.001f)
        assertEquals(0f, rank(300).progress(300), 0.001f)
        assertEquals(0.6f, rank(600).progress(600), 0.001f)
        assertEquals(1f, rank(39900).progress(39900), 0.001f)
    }
}
