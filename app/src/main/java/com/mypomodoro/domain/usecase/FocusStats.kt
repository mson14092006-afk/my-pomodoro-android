package com.mypomodoro.domain.usecase

import java.time.LocalDate
import java.time.YearMonth

const val GOAL_MINUTES = 60
val durations = listOf(10, 30, 60)

fun selectedDuration(value: Int?): Int = value?.takeIf(durations::contains) ?: 30

fun streak(totals: Map<LocalDate, Int>, today: LocalDate): Int {
    var day = if (totals.getOrDefault(today, 0) >= GOAL_MINUTES) today else today.minusDays(1)
    var count = 0
    while (totals.getOrDefault(day, 0) >= GOAL_MINUTES) {
        count++
        day = day.minusDays(1)
    }
    return count
}

fun monthTotal(totals: Map<LocalDate, Int>, month: YearMonth): Int =
    totals.entries.filter { YearMonth.from(it.key) == month }.sumOf { it.value }

fun remainingSeconds(deadline: Long, elapsed: Long): Int =
    ((deadline - elapsed).coerceAtLeast(0) + 999).div(1000).toInt()
