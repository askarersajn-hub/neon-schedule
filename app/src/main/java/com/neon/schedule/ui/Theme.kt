package com.neon.schedule.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Neon {
    val Bg = Color(0xFF090D18)
    val Card = Color(0xFF141D30)
    val Cyan = Color(0xFF00E5FF)
    val Violet = Color(0xFF9B5CFF)
    val Gray = Color(0xFF8A94A8)
    val Dim = Color(0xFF5A6478)
    val Danger = Color(0xFFFF5C7A)
}

@Composable
fun NeonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon.Cyan,
            onPrimary = Neon.Bg,
            secondary = Neon.Violet,
            background = Neon.Bg,
            onBackground = Color.White,
            surface = Neon.Card,
            onSurface = Color.White,
            surfaceVariant = Neon.Card,
            onSurfaceVariant = Neon.Gray
        ),
        content = content
    )
}
