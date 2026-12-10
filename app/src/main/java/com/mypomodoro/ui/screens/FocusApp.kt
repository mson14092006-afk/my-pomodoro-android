package com.mypomodoro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mypomodoro.domain.usecase.*
import com.mypomodoro.ui.components.*
import com.mypomodoro.ui.theme.*
import com.mypomodoro.viewmodel.FocusViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@Composable
fun FocusApp(
    model: FocusViewModel,
    requesting: Boolean,
    showSettings: Boolean,
    start: (Int) -> Unit,
    closeSettings: () -> Unit,
    openSettings: () -> Unit,
) {
    val session by model.session.collectAsStateWithLifecycle()
    val selected by model.selection.collectAsStateWithLifecycle()
    val totals by model.totals.collectAsStateWithLifecycle()
    val elapsed by model.timer.clock.collectAsStateWithLifecycle()
    val notice by model.timer.notice.collectAsStateWithLifecycle()
    var history by rememberSaveable { mutableStateOf(false) }
    val today = remember(elapsed) { LocalDate.now() }
    val active = session
    BackHandler(history || active != null || requesting) {
        if (active == null && !requesting) history = false
    }

    FocusTheme {
        Surface(Modifier.fillMaxSize(), color = Mist) {
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                val ringSize = minOf(maxWidth * .76f, maxHeight * .44f, 320.dp)
                Column(
                    Modifier.widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when {
                        active?.completedAt != null -> {
                            Title("My Pomodoro")
                            Spacer(Modifier.height(48.dp))
                            Ring(1f, Modifier.size(ringSize), complete = true)
                            Text("${active.minutes} phút", fontSize = 38.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(38.dp))
                            PrimaryAction("+", "Cộng thời gian") { model.finish(true) }
                            TextButton(onClick = { model.finish(false) }) { Text("Cancel", color = Leaf) }
                        }
                        active != null -> {
                            Title("My Pomodoro")
                            Spacer(Modifier.height(34.dp))
                            LockMark()
                            Spacer(Modifier.height(20.dp))
                            val seconds = remainingSeconds(active.deadline, elapsed)
                            Clock(seconds, (active.deadline - elapsed).toFloat()
                                .div(active.minutes * 60_000f).coerceIn(0f, 1f), ringSize)
                            Spacer(Modifier.height(24.dp))
                            Text("Đang tập trung", color = Leaf)
                        }
                        history -> History(today, totals) { history = false }
                        else -> {
                            Title("My Pomodoro")
                            FilledTonalButton(onClick = { history = true }, enabled = !requesting,
                                modifier = Modifier.padding(top = 8.dp)
                                    .semantics { contentDescription = "Xem chuỗi tập trung" }) {
                                Flame(Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(streak(totals, today).toString())
                            }
                            Spacer(Modifier.height(10.dp))
                            Clock(selected * 60, 1f, ringSize)
                            Spacer(Modifier.height(22.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                durations.forEach { value ->
                                    FilterChip(selected == value, { model.choose(value) },
                                        label = { Text("${value}p", maxLines = 1, fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f),
                                        enabled = !requesting, border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = Pale, labelColor = Ink,
                                            selectedContainerColor = Sage, selectedLabelColor = ColorWhite))
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            PrimaryAction(if (requesting) "Đang bắt đầu…" else "Bắt đầu khóa",
                                enabled = !requesting) { start(selected) }
                            Spacer(Modifier.height(20.dp))
                            val minutes = totals.getOrDefault(today, 0)
                            Text("$minutes phút", color = Leaf)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { (minutes.toFloat() / GOAL_MINUTES).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(.78f)
                                    .semantics { contentDescription = "Mục tiêu $GOAL_MINUTES phút tập trung" },
                                color = Sage, trackColor = Track)
                            notice?.let { Text(it, Modifier.padding(top = 12.dp), color = Leaf, fontSize = 13.sp) }
                        }
                    }
                }
            }
        }
        if (showSettings) {
            AlertDialog(
                onDismissRequest = closeSettings,
                title = { Text("Bật Ghim ứng dụng") },
                text = { Text("Tìm Ghim ứng dụng trong Cài đặt và bật tính năng. Quay lại, nhấn Bắt đầu khóa rồi xác nhận ghim.") },
                confirmButton = { TextButton(onClick = openSettings) { Text("Mở cài đặt", color = Leaf) } },
                dismissButton = { TextButton(onClick = closeSettings) { Text("Đóng", color = Leaf) } },
            )
        }
    }
}

private val ColorWhite = androidx.compose.ui.graphics.Color.White

@Composable
private fun Title(text: String) {
    Text(text, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Clock(seconds: Int, progress: Float, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Ring(progress, Modifier.fillMaxSize())
        Text(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60),
            fontSize = (size.value * .23f).coerceIn(32f, 65f).sp,
            fontWeight = FontWeight.SemiBold, color = Ink)
    }
}

@Composable
private fun PrimaryAction(label: String, description: String = label, enabled: Boolean = true, action: () -> Unit) {
    Button(onClick = action, enabled = enabled, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().height(56.dp).semantics { contentDescription = description }) {
        Text(label, fontSize = if (label == "+") 30.sp else 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun History(today: LocalDate, totals: Map<LocalDate, Int>, back: () -> Unit) {
    val current = YearMonth.from(today)
    var monthKey by rememberSaveable { mutableStateOf(current.toString()) }
    val month = YearMonth.parse(monthKey)
    var dayKey by rememberSaveable { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = back, modifier = Modifier.align(Alignment.CenterStart)
            .semantics { contentDescription = "Quay lại" }) { Text("‹", color = Leaf, fontSize = 28.sp) }
        Title("Chuỗi")
    }
    Flame(Modifier.padding(top = 8.dp).size(76.dp, 92.dp), animated = true)
    Text("${streak(totals, today)} ngày", fontSize = 38.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { contentDescription = "Chuỗi: ${streak(totals, today)} ngày" })
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { monthKey = month.minusMonths(1).toString(); dayKey = null },
            modifier = Modifier.semantics { contentDescription = "Tháng trước" }) { Text("‹", color = Leaf, fontSize = 24.sp) }
        Text("Tháng ${month.monthValue}, ${month.year}", color = Ink)
        TextButton(onClick = { monthKey = month.plusMonths(1).toString(); dayKey = null },
            enabled = month < current,
            modifier = Modifier.semantics { contentDescription = "Tháng sau" }) { Text("›", fontSize = 24.sp) }
    }
    Row(Modifier.fillMaxWidth()) {
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, color = Leaf, fontSize = 12.sp) }
        }
    }
    val offset = month.atDay(1).dayOfWeek.value - 1
    val weeks = (offset + month.lengthOfMonth() + 6) / 7
    repeat(weeks) { week ->
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { column ->
                val number = week * 7 + column - offset + 1
                Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                    if (number in 1..month.lengthOfMonth()) {
                        val date = month.atDay(number)
                        val minutes = totals.getOrDefault(date, 0)
                        val selected = date.toString() == dayKey
                        TextButton(
                            onClick = { dayKey = date.toString() },
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                                .background(
                                    when {
                                        selected -> Sage
                                        minutes >= GOAL_MINUTES -> DayGreen
                                        else -> Mist
                                    }, RoundedCornerShape(12.dp))
                                .semantics { contentDescription = "Ngày $number, $minutes phút" },
                            contentPadding = PaddingValues(0.dp),
                        ) { Text(number.toString(), color = Ink, fontSize = 13.sp) }
                    }
                }
            }
        }
    }
    dayKey?.let {
        val date = LocalDate.parse(it)
        Text("${totals.getOrDefault(date, 0)} phút", color = Leaf,
            modifier = Modifier.padding(top = 8.dp))
    }
    val total = monthTotal(totals, month)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Tổng tháng", color = Leaf)
        Text("${total / 60}h ${total % 60}m", color = Ink, fontWeight = FontWeight.Medium)
    }
}
