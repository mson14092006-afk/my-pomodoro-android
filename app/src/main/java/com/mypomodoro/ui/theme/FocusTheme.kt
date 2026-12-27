package com.mypomodoro.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val LocalDarkAppearance = staticCompositionLocalOf { false }

@Composable
fun FocusTheme(zen: Boolean, dark: Boolean, content: @Composable () -> Unit) {
    val ink = Color(0xFF334B40)
    val mist = Color(0xFFEFF5EF)
    val colors = if (dark) {
        darkColorScheme(
            primary = if (zen) Color(0xFFD8C4F4) else Color(0xFFB2D9B9),
            onPrimary = if (zen) Color(0xFF33244B) else Color(0xFF173428),
            background = if (zen) Color(0xFF17141F) else Color(0xFF111B16),
            surface = if (zen) Color(0xFF211B2C) else Color(0xFF1B2921),
            onBackground = Color(0xFFE4EFE2), onSurface = Color(0xFFE4EFE2),
            onSurfaceVariant = Color(0xFFB5C7B9),
            secondaryContainer = if (zen) Color(0xFF38304E) else Color(0xFF2A4134),
            onSecondaryContainer = Color(0xFFE4EFE2),
            surfaceVariant = Color(0xFF303D35),
        )
    } else {
        lightColorScheme(
            primary = if (zen) Color(0xFF594881) else ink,
            onPrimary = Color.White,
            background = if (zen) Color(0xFFFFF6F2) else mist,
            surface = if (zen) Color(0xFFFFF6F2) else mist,
            onBackground = ink, onSurface = ink, onSurfaceVariant = Color(0xFF527361),
            secondaryContainer = if (zen) Color(0xFFECE2F6) else Color(0xFFDFE9DE),
            onSecondaryContainer = ink, surfaceVariant = Color(0xFFD3E2D5),
        )
    }
    CompositionLocalProvider(LocalDarkAppearance provides dark) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
