package com.mypomodoro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mypomodoro.R
import com.mypomodoro.domain.usecase.Rank
import com.mypomodoro.domain.usecase.level
import com.mypomodoro.domain.usecase.levelThreshold
import com.mypomodoro.domain.usecase.rank

@Composable
internal fun TitlesScreen(xp: Int, back: () -> Unit) {
    val current = rank(xp)
    val level = level(xp)
    val intoLevel = xp - levelThreshold(level)
    val nextLevelCost = levelThreshold(level + 1) - levelThreshold(level)
    var selected by rememberSaveable { mutableStateOf<Rank?>(null) }
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        NavigationTop("Danh hiệu", back)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        onClick = { selected = current }, shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) { BadgeArt(current, Modifier.size(162.dp).padding(14.dp)) }
                    Spacer(Modifier.height(12.dp))
                    Text(current.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Cấp $level", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { intoLevel.toFloat() / nextLevelCost },
                        modifier = Modifier.fillMaxWidth(.76f),
                    )
                    Text("$intoLevel / $nextLevelCost XP", Modifier.padding(top = 6.dp), fontSize = 12.sp)
                }
            }
            items(Rank.entries.filter { it != current }, key = { it.name }) { tier ->
                val locked = tier.requiredXp > xp
                Surface(
                    onClick = { selected = tier }, shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 146.dp).padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(82.dp)) {
                            BadgeArt(tier, Modifier.fillMaxSize().graphicsLayer { alpha = if (locked) .55f else 1f })
                            if (locked) {
                                Box(
                                    Modifier.align(Alignment.BottomEnd).size(24.dp)
                                        .background(MaterialTheme.colorScheme.surface, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(painterResource(R.drawable.ic_ui_lock), "Chưa mở", Modifier.size(15.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(tier.title, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                        Text("Cấp ${tier.minLevel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    selected?.let { tier ->
        AlertDialog(
            onDismissRequest = { selected = null }, title = { Text(tier.title) },
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    BadgeArt(tier, Modifier.size(174.dp))
                    Text("Cấp ${tier.minLevel}")
                    if (tier.requiredXp > xp) Text("Còn ${tier.requiredXp - xp} XP")
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Đóng") } },
        )
    }
}
