package com.mypomodoro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.mypomodoro.MainActivity
import com.mypomodoro.reminder.SocialReminder
import com.mypomodoro.timer.Reward
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.mypomodoro.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import com.mypomodoro.settings.Appearance
import com.mypomodoro.settings.ReminderPermissions
import androidx.compose.ui.text.style.TextOverflow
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

private enum class FocusScreen { HOME, HISTORY, TITLES, SETTINGS, SOCIAL }

@Composable
fun FocusApp(
    model: FocusViewModel,
    requesting: Boolean,
    showSettings: Boolean,
    start: (Int, Boolean) -> Unit,
    closeSettings: () -> Unit,
    openSettings: () -> Unit,
    destination: Pair<String, Long>?,
    destinationHandled: () -> Unit,
    reminderPermissions: ReminderPermissions,
    grantUsage: () -> Unit,
    grantOverlay: () -> Unit,
    grantReminderNotification: () -> Unit,
    toggleReminder: (Boolean) -> Boolean,
    pinWidget: () -> Boolean,
    appearance: Appearance,
    dark: Boolean,
) {
    val session by model.session.collectAsStateWithLifecycle()
    val selected by model.selection.collectAsStateWithLifecycle()
    val days by model.days.collectAsStateWithLifecycle()
    val reward by model.timer.reward.collectAsStateWithLifecycle()
    val reminderRunning by SocialReminder.running.collectAsStateWithLifecycle()
    val reminderOptions by model.settings.reminder.collectAsStateWithLifecycle()
    val elapsed by model.timer.clock.collectAsStateWithLifecycle()
    val notice by model.timer.notice.collectAsStateWithLifecycle()
    val sounds by model.sounds.plan.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf(false) }
    var screen by rememberSaveable { mutableStateOf(FocusScreen.HOME) }
    val xp = days.values.sumOf(DayProgress::xp)
    val currentRank = rank(xp)
    var meditation by rememberSaveable { mutableStateOf(false) }
    var length by rememberSaveable { mutableIntStateOf(10) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var cancel by rememberSaveable(session?.id) { mutableStateOf(false) }
    var reset by rememberSaveable { mutableStateOf(false) }
    val today = remember(elapsed / 1000) { LocalDate.now() }
    val pageScroll = rememberScrollState()
    LaunchedEffect(destination) {
        if (destination != null) {
            picker = false
            confirm = false
            reset = false
            meditation = destination.first == MainActivity.OPEN_MEDITATION
            screen = if (destination.first == MainActivity.OPEN_STREAK) FocusScreen.HISTORY else FocusScreen.HOME
            pageScroll.scrollTo(0)
            destinationHandled()
        }
    }
    val active = session
    val goBack = {
        screen = if (screen == FocusScreen.SOCIAL) FocusScreen.SETTINGS else FocusScreen.HOME
    }
    BackHandler(screen != FocusScreen.HOME || active?.usesScreenPinning == true || active?.completedAt != null || requesting) {
        if (active == null && !requesting) goBack()
    }

    val zen = active?.meditation ?: (meditation && screen == FocusScreen.HOME)
    FocusTheme(zen, dark) {
        val accent = MaterialTheme.colorScheme.primary
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (picker && active == null) {
                SoundPicker(sounds, close = { picker = false }) {
                    model.sounds.save(it)
                    picker = false
                }
            } else if (active == null && screen in setOf(FocusScreen.SETTINGS, FocusScreen.SOCIAL, FocusScreen.TITLES)) {
                Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
                        when (screen) {
                            FocusScreen.SETTINGS -> SettingsScreen(
                                appearance, model.settings::setAppearance, { screen = FocusScreen.SOCIAL },
                                pinWidget, { reset = true }, goBack,
                            )
                            FocusScreen.SOCIAL -> SocialSettingsScreen(
                                reminderOptions, reminderRunning, reminderPermissions, toggleReminder,
                                model.settings::setReminderMinutes, model.settings::setReminderApps,
                                grantUsage, grantOverlay, grantReminderNotification, goBack,
                            )
                            FocusScreen.TITLES -> TitlesScreen(xp, goBack)
                            else -> Unit
                        }
                    }
                }
            } else BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                val ringSize = minOf(maxWidth * .76f, maxHeight * .36f, 320.dp)
                Column(
                    Modifier.widthIn(max = 460.dp).fillMaxWidth().verticalScroll(pageScroll)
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
                            val sessionDay = days[LocalDate.parse(requireNotNull(active.localDate))] ?: DayProgress()
                            val earned = sessionDay.add(active.minutes, active.meditation).xp - sessionDay.xp
                            PrimaryAction(if (earned > 0) "Lưu  +$earned XP" else "Lưu") { model.finish(true) }
                            TextButton(onClick = { model.finish(false) }) { Text("Bỏ qua", color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                        screen == FocusScreen.HISTORY -> History(today, days, goBack)
                        else -> {
                            val duration = if (meditation) length else selected
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (meditation) "Thiền" else "Tập trung", Modifier.weight(1f),
                                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { screen = FocusScreen.SETTINGS }, enabled = !requesting) {
                                    Icon(painterResource(R.drawable.ic_ui_settings), "Cài đặt", tint = accent)
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    onClick = { screen = FocusScreen.TITLES }, enabled = !requesting,
                                    modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        BadgeArt(currentRank, Modifier.size(46.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(currentRank.title, fontWeight = FontWeight.Bold, maxLines = 1,
                                                overflow = TextOverflow.Ellipsis)
                                            Text("Cấp ${level(xp)}", fontSize = 12.sp)
                                        }
                                        Text("›", fontSize = 20.sp)
                                    }
                                }
                                Surface(
                                    onClick = { screen = FocusScreen.HISTORY }, enabled = !requesting,
                                    modifier = Modifier.fillMaxHeight(), shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Column(Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Flame(Modifier.size(25.dp))
                                        Text("${completedStreak(days, today)} ngày", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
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
                            notice?.let { Text(it, Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) }
                            Row(
                                Modifier.fillMaxWidth().padding(top = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(false, true).forEach { mode ->
                                    Choice(if (mode) "Thiền" else "Tập trung", meditation == mode, !requesting,
                                        Modifier.weight(1f)) { meditation = mode }
                                }
                            }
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
        if (active == null) {
            reward?.let { RewardScene(it, model.timer::clearReward) }
        }
        if (reset && active == null) {
            AlertDialog(onDismissRequest = { reset = false },
                title = { Text("Đặt lại tiến độ?") },
                text = { Text("Xóa lịch sử, chuỗi, XP và danh hiệu. Bắt đầu lại ở Cấp 1. Âm thanh và cài đặt vẫn được giữ.") },
                confirmButton = { TextButton(onClick = { reset = false; model.resetProgress() }) { Text("Đặt lại") } },
                dismissButton = { TextButton(onClick = { reset = false }) { Text("Hủy") } })
        }
        if (showSettings) {
            AlertDialog(
                onDismissRequest = closeSettings,
                title = { Text("Bật Ghim ứng dụng") },
                text = { Text("Bật Ghim ứng dụng trong Cài đặt rồi thử lại.") },
                confirmButton = { TextButton(onClick = openSettings) { Text("Mở cài đặt", color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                dismissButton = { TextButton(onClick = closeSettings) { Text("Đóng", color = MaterialTheme.colorScheme.onSurfaceVariant) } },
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
    Text(text, color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Clock(seconds: Int, progress: Float, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Ring(progress, Modifier.fillMaxSize())
        Text(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60),
            fontSize = (size.value * .23f).coerceIn(32f, 65f).sp,
            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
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
private fun History(today: LocalDate, days: Map<LocalDate, DayProgress>, back: () -> Unit) {
    val current = YearMonth.from(today)
    var monthKey by rememberSaveable { mutableStateOf(current.toString()) }
    val month = YearMonth.parse(monthKey)
    var dayKey by rememberSaveable { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = back, modifier = Modifier.align(Alignment.CenterStart)
            .semantics { contentDescription = "Quay lại" }) { Text("‹", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 28.sp) }
        Title("Chuỗi")
    }
    Flame(Modifier.padding(top = 8.dp).size(110.dp, 128.dp), animated = true)
    val todayProgress = days[today] ?: DayProgress()
    Text("${completedStreak(days, today)} ngày", fontSize = 38.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { contentDescription = "Chuỗi: ${completedStreak(days, today)} ngày" })
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Hôm nay", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text(dayMinutes(todayProgress.focus + todayProgress.meditation), fontWeight = FontWeight.SemiBold)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Tổng thời gian", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Text(dayMinutes(days.values.sumOf { it.focus + it.meditation }), fontWeight = FontWeight.SemiBold)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { monthKey = month.minusMonths(1).toString(); dayKey = null },
            modifier = Modifier.semantics { contentDescription = "Tháng trước" }) { Text("‹", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 24.sp) }
        Text("Tháng ${month.monthValue}, ${month.year}", color = MaterialTheme.colorScheme.onSurface)
        TextButton(onClick = { monthKey = month.plusMonths(1).toString(); dayKey = null },
            enabled = month < current,
            modifier = Modifier.semantics { contentDescription = "Tháng sau" }) { Text("›", fontSize = 24.sp) }
    }
    Row(Modifier.fillMaxWidth()) {
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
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
                        val progress = days[date] ?: DayProgress()
                        val minutes = progress.focus + progress.meditation
                        val selected = date.toString() == dayKey
                        TextButton(
                            onClick = { dayKey = date.toString() },
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                                .background(
                                    when {
                                        selected -> MaterialTheme.colorScheme.surfaceVariant
                                        progress.complete -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.background
                                    }, RoundedCornerShape(12.dp))
                                .then(if (date == today) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                                .semantics { contentDescription = "Ngày $number, $minutes phút${if (progress.complete) ", đạt mục tiêu" else ""}" },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(number.toString(), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, lineHeight = 14.sp)
                                if (progress.complete) Flame(Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    dayKey?.let {
        val date = LocalDate.parse(it)
        val progress = days[date] ?: DayProgress()
        Text(dayMinutes(progress.focus + progress.meditation), color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp))
    }
    val total = monthTotal(days.mapValues { it.value.focus + it.value.meditation }, month)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Tổng tháng", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(dayMinutes(total), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RewardScene(reward: Reward, close: () -> Unit) {
    var showBadge by rememberSaveable(reward.level) { mutableStateOf(false) }
    val badge = reward.title.takeIf { showBadge }
    val reveal = remember(badge) { Animatable(0f) }
    val burst = remember(badge) { Animatable(.6f) }
    LaunchedEffect(badge) {
        reveal.animateTo(1f, tween(450))
        burst.animateTo(1.13f, tween(420))
        burst.animateTo(1f, tween(420))
    }
    val next = { if (reward.title != null && !showBadge) showBadge = true else close() }
    Dialog(onDismissRequest = next) {
        Surface(shape = RoundedCornerShape(32.dp), color = Color(0xFF192A21),
            contentColor = Color(0xFFF1F6EC)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (badge == null) "Lên cấp" else "Danh hiệu mới", fontSize = 15.sp, color = Color(0xFFCDDCCB))
                Box(Modifier.fillMaxWidth().height(218.dp), contentAlignment = Alignment.Center) {
                    val hero = Modifier.graphicsLayer { scaleX = burst.value; scaleY = burst.value; alpha = reveal.value }
                    if (badge == null) Flame(hero.size(200.dp, 210.dp), animated = true, blazing = true)
                    else BadgeArt(badge, hero.size(163.dp))
                }
                Text(badge?.title ?: "Cấp ${reward.level}", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(20.dp))
                PrimaryAction("Tiếp tục", action = next)
            }
        }
    }
}

@Composable
internal fun BadgeArt(tier: Rank, modifier: Modifier) {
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
