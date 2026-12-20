package com.mypomodoro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.mypomodoro.sound.*
import kotlin.math.roundToInt

@Composable
internal fun SoundPicker(initial: SoundPlan, close: () -> Unit, save: (SoundPlan) -> Unit) {
    val context = LocalContext.current
    var plan by remember { mutableStateOf(initial) }
    var tab by remember { mutableIntStateOf(if (initial.mode == Mode.MIX) 2 else 0) }
    var playing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val player = remember { LoopPlayer(context, true) { playing = false; error = true } }
    LifecycleStartEffect(player) {
        onStopOrDispose { player.close(); playing = false }
    }
    BackHandler(onBack = close)
    fun listen(value: SoundPlan) {
        error = false
        plan = value
        playing = value.levels().isNotEmpty()
        player.play(value)
    }
    val colors = MaterialTheme.colorScheme
    val silent = plan.mode == Mode.SILENT
    val valid = silent || plan.levels().isNotEmpty()
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Âm thanh", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = close) { Text("Hủy") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Tất cả", "Yêu thích", "Phối âm").forEachIndexed { index, title ->
                Choice(title, tab == index, true, Modifier.weight(1f)) {
                    tab = index
                    if (index == 2) listen(plan.copy(mode = Mode.MIX))
                }
            }
        }
        key(tab) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (tab == 2) {
                    Sound.entries.forEach { sound ->
                        val amount = plan.mix[sound] ?: 0f
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(sound.icon, fontSize = 20.sp)
                            Text(sound.title, Modifier.padding(start = 6.dp).width(80.dp), fontSize = 13.sp)
                            Slider(value = amount, modifier = Modifier.weight(1f), onValueChange = {
                                listen(plan.copy(mode = Mode.MIX, mix = plan.mix + (sound to it)))
                            })
                            Text("${(amount * 100).roundToInt()}%", Modifier.width(40.dp), fontSize = 12.sp)
                        }
                    }
                } else {
                    if (tab == 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Choice("🎲 Ngẫu nhiên", plan.mode == Mode.RANDOM, true, Modifier.weight(1f)) {
                                listen(plan.copy(mode = Mode.RANDOM, single = Sound.pick(plan.single)))
                            }
                            Choice("Im lặng", silent, true, Modifier.weight(1f)) {
                                listen(plan.copy(mode = Mode.SILENT))
                            }
                        }
                    }
                    val sounds = Sound.entries.filter { tab == 0 || it in plan.favorites }
                    if (sounds.isEmpty()) Text("Chạm ♡ để thêm âm thanh yêu thích.", Modifier.padding(12.dp))
                    sounds.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { track ->
                                val chosen = plan.mode == Mode.SINGLE && plan.single == track
                                val liked = track in plan.favorites
                                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                                    color = if (chosen) colors.primary else colors.secondaryContainer) {
                                    Row(Modifier.clickable { listen(plan.copy(mode = Mode.SINGLE, single = track)) }
                                        .padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                            Text(track.icon, fontSize = 23.sp)
                                            Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        }
                                        IconToggleButton(checked = liked, onCheckedChange = { add ->
                                            plan = plan.copy(favorites = if (add) plan.favorites + track else plan.favorites - track)
                                        }, modifier = Modifier.semantics { contentDescription = "Yêu thích ${track.title}" }) {
                                            Text(if (liked) "♥" else "♡", fontSize = 22.sp,
                                                color = if (chosen) colors.onPrimary else colors.primary)
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        if (error) Text("Không thể phát âm thanh.", color = colors.error)
        if (!valid) Text("Tăng âm lượng một âm thanh để phối.", fontSize = 13.sp)
        if (!silent) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Âm lượng", fontSize = 14.sp)
                Slider(value = plan.volume, modifier = Modifier.weight(1f), onValueChange = {
                    plan = plan.copy(volume = it)
                    if (playing) player.play(plan)
                })
                Text("${(plan.volume * 100).roundToInt()}%", fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Chuông kết thúc", Modifier.weight(1f), fontSize = 14.sp)
                Switch(checked = plan.bell, onCheckedChange = { plan = plan.copy(bell = it) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!silent) OutlinedButton(onClick = {
                if (playing) { player.close(); playing = false } else listen(plan)
            }, enabled = valid, modifier = Modifier.weight(1f)) { Text(if (playing) "Dừng thử" else "Nghe thử") }
            Button(onClick = { save(plan) }, enabled = valid, modifier = Modifier.weight(1f)) { Text("Lưu") }
        }
    }
}
