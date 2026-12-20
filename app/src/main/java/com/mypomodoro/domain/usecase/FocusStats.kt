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

enum class Rank(val minLevel: Int, val title: String) {
    TAN_THU(1, "Tân Thủ"),
    TAP_SU(2, "Tập Sự"),
    MON_SINH(3, "Môn Sinh"),
    DE_TU(5, "Đệ Tử"),
    THIEN_SINH(7, "Thiền Sinh"),
    HANH_GIA(10, "Hành Giả"),
    TU_SI(13, "Tu Sĩ"),
    TU_SI_TINH_ANH(16, "Tu Sĩ Tinh Anh"),
    HO_VE(20, "Hộ Vệ"),
    HO_PHAP(24, "Hộ Pháp"),
    DAI_HO_PHAP(29, "Đại Hộ Pháp"),
    TRUONG_LAO(35, "Trưởng Lão"),
    THIEN_SU(42, "Thiền Sư"),
    DAI_THIEN_SU(50, "Đại Thiền Sư"),
    TONG_SU(58, "Tông Sư"),
    DAI_TONG_SU(66, "Đại Tông Sư"),
    CHUONG_MON(74, "Chưởng Môn"),
    TO_SU(82, "Tổ Sư"),
    THIEN_THANH(91, "Thiền Thánh"),
    HUYEN_THOAI(100, "Huyền Thoại");

    val requiredXp get() = (minLevel - 1) * XP_PER_LEVEL
}

fun level(xp: Int) = 1 + xp / XP_PER_LEVEL
fun rank(xp: Int) = Rank.entries.last { it.requiredXp <= xp }
