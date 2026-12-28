package com.mypomodoro.domain.usecase

import java.time.LocalDate
import java.time.YearMonth

const val GOAL_MINUTES = 60
const val DAILY_XP_PENALTY_LIMIT = 20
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

val meditationDurations = listOf(5, 10, 15, 30, 60)

const val MEDITATION_GOAL = 5

data class DayProgress(val focus: Int = 0, val meditation: Int = 0, val xpLost: Int = 0) {
    val complete get() = focus >= GOAL_MINUTES || meditation >= MEDITATION_GOAL
    val xp get() = (if (focus >= GOAL_MINUTES) 20 else 0) + (if (meditation >= MEDITATION_GOAL) 40 else 0)

    fun add(minutes: Int, isMeditation: Boolean) =
        if (isMeditation) copy(meditation = meditation + minutes) else copy(focus = focus + minutes)
}

fun totalXp(days: Collection<DayProgress>): Int =
    days.sumOf { it.xp - it.xpLost }.coerceAtLeast(0)

fun completedStreak(days: Map<LocalDate, DayProgress>, today: LocalDate): Int {
    var date = if (days[today]?.complete == true) today else today.minusDays(1)
    var count = 0
    while (days[date]?.complete == true) {
        count++
        date = date.minusDays(1)
    }
    return count
}

fun levelThreshold(level: Int): Int {
    val steps = level - 1
    val ramp = steps.coerceAtMost(6)
    return 120 * ramp + 20 * ramp * (ramp - 1) + (steps - ramp) * 360
}

fun dayMinutes(minutes: Int) = if (minutes < 60) "$minutes phút" else "${minutes / 60} giờ ${minutes % 60} phút"


enum class Rank(val title: String) {
    TAN_THU("Tân Thủ"),
    TAP_SU("Tập Sự"),
    MON_SINH("Môn Sinh"),
    DE_TU("Đệ Tử"),
    THIEN_SINH("Thiền Sinh"),
    HANH_GIA("Hành Giả"),
    TU_SI("Tu Sĩ"),
    TU_SI_TINH_ANH("Tu Sĩ Tinh Anh"),
    HO_VE("Hộ Vệ"),
    HO_PHAP("Hộ Pháp"),
    DAI_HO_PHAP("Đại Hộ Pháp"),
    TRUONG_LAO("Trưởng Lão"),
    THIEN_SU("Thiền Sư"),
    DAI_THIEN_SU("Đại Thiền Sư"),
    TONG_SU("Tông Sư"),
    DAI_TONG_SU("Đại Tông Sư"),
    CHUONG_MON("Chưởng Môn"),
    TO_SU("Tổ Sư"),
    THIEN_THANH("Thiền Thánh"),
    HUYEN_THOAI("Huyền Thoại");

    val minLevel = when (ordinal) {
        0 -> 1
        1 -> 4
        2 -> 9
        3 -> 16
        else -> 25 + (ordinal - 4) * 5
    }
    val requiredXp = levelThreshold(minLevel)
    val next get() = entries.getOrNull(ordinal + 1)

    fun progress(xp: Int): Float {
        val target = next ?: return 1f
        return ((xp - requiredXp).toFloat() / (target.requiredXp - requiredXp)).coerceIn(0f, 1f)
    }
}

fun level(xp: Int): Int {
    if (xp >= levelThreshold(7)) return 7 + (xp - levelThreshold(7)) / 360
    return (1..6).last { xp >= levelThreshold(it) }
}
fun rank(xp: Int) = Rank.entries.last { it.requiredXp <= xp }
