package com.arin.godmode.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B4BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E0FF),
    onPrimaryContainer = Color(0xFF16006B),
    secondary = Color(0xFF00897B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB8F2EA),
    onSecondaryContainer = Color(0xFF00201C),
    background = Color(0xFFFBFAFF),
    onBackground = Color(0xFF141322),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141322),
    surfaceVariant = Color(0xFFE9E6F6),
    onSurfaceVariant = Color(0xFF46455A),
    outline = Color(0xFF7B7990),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBBAAFF),
    onPrimary = Color(0xFF2A1B8C),
    primaryContainer = Color(0xFF41339C),
    onPrimaryContainer = Color(0xFFE4E0FF),
    secondary = Color(0xFF4FD1C5),
    onSecondary = Color(0xFF00312C),
    secondaryContainer = Color(0xFF005046),
    onSecondaryContainer = Color(0xFFB8F2EA),
    background = Color(0xFF101426),
    onBackground = Color(0xFFE7E5F3),
    surface = Color(0xFF161A2E),
    onSurface = Color(0xFFE7E5F3),
    surfaceVariant = Color(0xFF2A2F47),
    onSurfaceVariant = Color(0xFFC6C3DA),
    outline = Color(0xFF8F8CA6),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

@Composable
fun ArinTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
