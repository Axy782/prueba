package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun RadioJfvTheme(
    accentColor: Color = AccentAmber,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF1A1A1A),
        primaryContainer = accentColor.copy(alpha = 0.22f),
        onPrimaryContainer = accentColor,
        secondary = RadioCardElevated,
        onSecondary = RadioTextPrimary,
        background = RadioBg,
        onBackground = RadioTextPrimary,
        surface = RadioCard,
        onSurface = RadioTextPrimary,
        surfaceVariant = RadioCardElevated,
        onSurfaceVariant = RadioMuted,
        outline = RadioBorder,
        error = AccentCoral,
        onError = Color.White
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RadioTypography,
        content = content
    )
}
