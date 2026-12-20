package com.mypomodoro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.mypomodoro.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.semantics.selected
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
    start: (Int, Boolean) -> Unit,
    closeSettings: () -> Unit,
    openSettings: () -> Unit,
) {
    val session by model.session.collectAsStateWithLifecycle()
    val selected by model.selection.collectAsStateWithLifecycle()
    val totals by model.totals.collectAsStateWithLifecycle()
    val elapsed by model.timer.clock.collectAsStateWithLifecycle()
    val notice by model.timer.notice.collectAsStateWithLifecycle()
    val sounds by model.sounds.plan.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(false) }
    val xp by model.xp.collectAsStateWithLifecycle()
    val currentRank = rank(xp)
    var meditation by rememberSaveable { mutableStateOf(false) }
    var length by rememberSaveable { mutableIntStateOf(10) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var cancel by rememberSaveable(session?.id) { mutableStateOf(false) }
    var showRanks by rememberSaveable { mutableStateOf(false) }
    val today = remember(elapsed) { LocalDate.now() }
    val active = session
    BackHandler(history || active?.usesScreenPinning == true || active?.completedAt != null || requesting) {
        if (active == null && !requesting) history = false
    }

    val zen = active?.meditation ?: (meditation && !history)
    val accent = if (zen) androidx.compose.ui.graphics.Color(0xFF594881) else Ink
    FocusTheme(zen) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (picker && active == null) {
                SoundPicker(sounds, close = { picker = false }) {
                    model.sounds.save(it)
                    picker = false
                }
            } else BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                val ringSize = minOf(maxWidth * .76f, maxHeight * .36f, 320.dp)
                Column(
                    Modifier.widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when {
                        active?.completedAt != null -> {
                            Title(if (active.meditation) "Thiền" else "Tập trung")
                            Spacer(Modifier.height(48.dp))
                            Ring(1f, Modifier.size(ringSize), complete = true)
                            Text("${active.minutes} phút", fontSize = 38.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(38.dp))
                            PrimaryAction("Lưu  +${sessionXp(active.minutes, active.meditation)} XP") { model.finish(true) }
                            TextButton(onClick = { model.finish(false) }) { Text("Bỏ qua", color = Leaf) }
                        }
                        active != null -> {
                            Title(if (active.meditation) "Thiền" else "Tập trung")
                            Spacer(Modifier.height(14.dp))
                            Scene(active.meditation)
                            Spacer(Modifier.height(20.dp))
                            val seconds = remainingSeconds(active.deadline, elapsed)
                            Clock(seconds, (active.deadline - elapsed).toFloat()
                                .div(active.minutes * 60_000f).coerceIn(0f, 1f), ringSize)
                            Spacer(Modifier.height(24.dp))
                            if (active.meditation) {
                                Text(model.sounds.sessionPlan().label, color = accent)
                                notice?.let { Text(it, color = accent, fontSize = 13.sp) }
                                TextButton(onClick = { cancel = true }) { Text("Dừng thiền") }
                            } else {
                                LockMark()
                            }
                        }
                        history -> History(today, totals) { history = false }
                        else -> {
                            val minutes = totals.getOrDefault(today, 0)
                            val duration = if (meditation) length else selected
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { showRanks = true }, modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(0.dp)) {
                                    BadgeArt(currentRank, Modifier.size(50.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Danh hiệu", color = accent, fontSize = 12.sp)
                                        Text(currentRank.title, fontWeight = FontWeight.Bold, color = accent, fontSize = 16.sp)
                                    }
                                }
                                FilledTonalButton(onClick = { history = true }, enabled = !requesting,
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                                    Flame(Modifier.size(22.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text("Chuỗi", fontSize = 12.sp)
                                        Text("${streak(totals, today)} ngày", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(false, true).forEach { mode ->
                                    Choice(if (mode) "Thiền" else "Tập trung", meditation == mode, !requesting,
                                        Modifier.weight(1f)) { meditation = mode }
                                }
                            }
                            Scene(meditation)
                            Text(String.format(Locale.ROOT, "%02d:00", duration), color = accent,
                                fontSize = 46.sp, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.fillMaxWidth().padding(vertical = if (meditation) 4.dp else 16.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                (if (meditation) meditationDurations else durations).forEach { value ->
                                    Choice(if (value == 60) "1 giờ" else "${value}p", duration == value,
                                        !requesting, Modifier.weight(1f)) {
                                        if (meditation) length = value else model.choose(value)
                                    }
                                }
                            }
                            if (meditation) {
                                TextButton(onClick = { picker = true }, enabled = !requesting,
                                    modifier = Modifier.fillMaxWidth()) {
                                    Text("Âm thanh", Modifier.weight(1f), fontSize = 14.sp)
                                    Text(sounds.label, fontSize = 15.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("›", fontSize = 24.sp)
                                }
                            }
                            PrimaryAction(if (requesting) "Đang bắt đầu…" else "Bắt đầu", enabled = !requesting) {
                                if (meditation) start(length, true) else confirm = true
                            }
                            Spacer(Modifier.height(20.dp))
                            Text("$minutes / $GOAL_MINUTES phút", color = accent)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { (minutes.toFloat() / GOAL_MINUTES).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(.86f), color = accent, trackColor = Track)
                            notice?.let { Text(it, Modifier.padding(top = 12.dp), color = Leaf, fontSize = 13.sp) }
                        }
                    }
                }
            }
        }
        if (confirm && active == null) {
            AlertDialog(onDismissRequest = { confirm = false },
                title = { Text("Bạn có chắc muốn tập trung $selected phút?") },
                text = { Text("Ứng dụng sẽ được ghim. Bỏ ghim sớm sẽ hủy phiên.") },
                confirmButton = { TextButton(onClick = { confirm = false; start(selected, false) }) { Text("Ghim ứng dụng") } },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Quay lại") } })
        }
        if (cancel && active?.meditation == true && active.completedAt == null) {
            AlertDialog(onDismissRequest = { cancel = false }, title = { Text("Dừng thiền sớm?") },
                text = { Text("Bạn sẽ mất phút và XP của phiên này.") },
                confirmButton = { TextButton(onClick = { cancel = false; model.cancelMeditation() }) { Text("Dừng thiền") } },
                dismissButton = { TextButton(onClick = { cancel = false }) { Text("Thiền tiếp") } })
        }
        if (showRanks) {
            AlertDialog(onDismissRequest = { showRanks = false }, title = { Text("Danh hiệu") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cấp ${level(xp)}", fontWeight = FontWeight.Bold)
                            Text("$xp XP")
                        }
                        LinearProgressIndicator(
                            progress = { (xp % XP_PER_LEVEL).toFloat() / XP_PER_LEVEL },
                            modifier = Modifier.fillMaxWidth(), color = accent, trackColor = Track)
                        val next = Rank.entries.firstOrNull { it.requiredXp > xp }
                        Text(if (next == null) "Hạng cao nhất"
                            else "Còn ${next.requiredXp - xp} XP để đạt ${next.title}",
                            fontWeight = FontWeight.Bold, color = accent)
                        val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentRank.ordinal)
                        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false), state = listState) {
                            items(Rank.entries, key = { it.minLevel }) { tier ->
                                val current = tier == currentRank
                                Row(Modifier.fillMaxWidth()
                                    .background(if (current) MaterialTheme.colorScheme.secondaryContainer
                                        else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(16.dp))
                                    .padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    BadgeArt(tier, Modifier.size(58.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tier.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = accent)
                                        Text("${tier.requiredXp} XP", fontSize = 13.sp)
                                        if (current) Text("Hiện tại", color = accent, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }, confirmButton = { TextButton(onClick = { showRanks = false }) { Text("Đóng") } })
        }
        if (showSettings) {
            AlertDialog(
                onDismissRequest = closeSettings,
                title = { Text("Bật Ghim ứng dụng") },
                text = { Text("Bật Ghim ứng dụng trong Cài đặt rồi thử lại.") },
                confirmButton = { TextButton(onClick = openSettings) { Text("Mở cài đặt", color = Leaf) } },
                dismissButton = { TextButton(onClick = closeSettings) { Text("Đóng", color = Leaf) } },
            )
        }
    }
}

@Composable
internal fun Choice(label: String, selected: Boolean, enabled: Boolean, modifier: Modifier, choose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(onClick = choose, enabled = enabled, modifier = modifier.heightIn(min = 48.dp).semantics { this.selected = selected },
        contentPadding = PaddingValues(2.dp), shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) colors.primary else colors.secondaryContainer,
            contentColor = if (selected) colors.onPrimary else colors.onSecondaryContainer)) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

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
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold)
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

@Composable
private fun BadgeArt(tier: Rank, modifier: Modifier) {
    val drawable = when (tier) {
        Rank.TAN_THU -> R.drawable.rank_1
        Rank.TAP_SU -> R.drawable.rank_2
        Rank.MON_SINH -> R.drawable.rank_3
        Rank.DE_TU -> R.drawable.rank_5
        Rank.THIEN_SINH -> R.drawable.rank_7
        Rank.HANH_GIA -> R.drawable.rank_10
        Rank.TU_SI -> R.drawable.rank_13
        Rank.TU_SI_TINH_ANH -> R.drawable.rank_16
        Rank.HO_VE -> R.drawable.rank_20
        Rank.HO_PHAP -> R.drawable.rank_24
        Rank.DAI_HO_PHAP -> R.drawable.rank_29
        Rank.TRUONG_LAO -> R.drawable.rank_35
        Rank.THIEN_SU -> R.drawable.rank_42
        Rank.DAI_THIEN_SU -> R.drawable.rank_50
        Rank.TONG_SU -> R.drawable.rank_58
        Rank.DAI_TONG_SU -> R.drawable.rank_66
        Rank.CHUONG_MON -> R.drawable.rank_74
        Rank.TO_SU -> R.drawable.rank_82
        Rank.THIEN_THANH -> R.drawable.rank_91
        Rank.HUYEN_THOAI -> R.drawable.rank_100
    }
    Image(painterResource(drawable), contentDescription = null, modifier = modifier)
}
