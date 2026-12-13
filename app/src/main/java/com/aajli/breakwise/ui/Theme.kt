package com.aajli.breakwise.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCEFE9),
    onPrimaryContainer = Color(0xFF00201C),
    background = Color(0xFFF6F8F7),
    onBackground = Color(0xFF111917),
    surface = Color.White,
    onSurface = Color(0xFF111917),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0B4F48),
    onPrimaryContainer = Color(0xFFCCF5EE),
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFE2ECEA),
    surface = Color(0xFF16201F),
    onSurface = Color(0xFFE2ECEA),
    error = Color(0xFFFFB4AB)
)

@Composable
fun BreakwiseTheme(mode: Int = 0, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }) DarkColors else LightColors,
        content = content
    )
}
