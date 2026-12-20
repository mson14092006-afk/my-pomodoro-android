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

val meditationDurations = listOf(5, 10, 15, 30, 60)
fun sessionXp(minutes: Int, meditation: Boolean) = minutes * if (meditation) 2 else 1

const val XP_PER_LEVEL = 100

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

    // Rank n unlocks at level n². The gap grows by two levels per promotion.
    val minLevel = (ordinal + 1) * (ordinal + 1)
    val requiredXp = (minLevel - 1) * XP_PER_LEVEL
    val next get() = entries.getOrNull(ordinal + 1)

    fun progress(xp: Int): Float {
        val target = next ?: return 1f
        return ((xp - requiredXp).toFloat() / (target.requiredXp - requiredXp)).coerceIn(0f, 1f)
    }
}

fun level(xp: Int) = 1 + xp / XP_PER_LEVEL
fun rank(xp: Int) = Rank.entries.last { it.requiredXp <= xp }
