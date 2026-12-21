package com.androdive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AndrodiveDarkColors = darkColorScheme(
    primary = Color(0xFF6EA8FE),
    onPrimary = Color(0xFF0A192F),
    secondary = Color(0xFF5CE0A0),
    onSecondary = Color(0xFF062618),
    background = Color(0xFF0D111A),
    surface = Color(0xFF161C2A),
    surfaceVariant = Color(0xFF1F273B),
    onBackground = Color(0xFFEAF0FA),
    onSurface = Color(0xFFEAF0FA),
    error = Color(0xFFFF6B7A)
)

@Composable
fun AndrodiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AndrodiveDarkColors,
        content = content
    )
}
