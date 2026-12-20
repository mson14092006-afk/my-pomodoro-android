package com.mypomodoro.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Mist = Color(0xFFEFF5EF)
val Sage = Color(0xFF779D83)
val Ink = Color(0xFF334B40)
val Leaf = Color(0xFF527361)
val Pale = Color(0xFFDFE9DE)
val Track = Color(0xFFD3E2D5)
val DayGreen = Color(0xFFA2C6A8)

@Composable
fun FocusTheme(zen: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = if (zen) Color(0xFF594881) else Ink, onPrimary = Color.White, background = if (zen) Color(0xFFFFF6F2) else Mist, onBackground = Ink,
            surface = Mist, onSurface = Ink, secondaryContainer = if (zen) Color(0xFFECE2F6) else Pale, onSecondaryContainer = Ink,
        ),
        content = content,
    )
}
