package com.maniramesh.aichat.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Accent = Color(0xFF10A37F)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF4F4F4),
    surfaceContainer = Color(0xFFF7F7F8),
    onSurface = Color(0xFF0D0D0D),
    onSurfaceVariant = Color(0xFF5D5D5D),
    outline = Color(0xFFD9D9E3),
)

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = Color(0xFF212121),
    surface = Color(0xFF212121),
    surfaceVariant = Color(0xFF2F2F2F),
    surfaceContainer = Color(0xFF171717),
    onSurface = Color(0xFFECECEC),
    onSurfaceVariant = Color(0xFFB4B4B4),
    outline = Color(0xFF424242),
)

@Composable
fun AiChatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
