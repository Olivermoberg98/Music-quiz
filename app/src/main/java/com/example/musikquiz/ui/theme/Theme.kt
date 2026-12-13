package com.example.musikquiz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// The app has a dark brand look, so it always uses this scheme (no light theme or wallpaper colors).
private val MusikQuizColorScheme =
    darkColorScheme(
        primary = Lavender,
        onPrimary = Ink,
        primaryContainer = Color(0xFF3C3A5A),
        onPrimaryContainer = Lavender,
        secondary = LavenderBlue,
        onSecondary = Ink,
        secondaryContainer = Color(0xFF2E2D45),
        onSecondaryContainer = Lavender,
        tertiary = Gold,
        onTertiary = Color(0xFF2B2300),
        tertiaryContainer = Color(0xFF4A3F00),
        onTertiaryContainer = Color(0xFFFFE97A),
        background = Background,
        onBackground = OnSurface,
        surface = Background,
        onSurface = OnSurface,
        surfaceVariant = SurfaceHigh,
        onSurfaceVariant = OnSurfaceMuted,
        surfaceContainerLowest = SurfaceLowest,
        surfaceContainerLow = SurfaceLow,
        surfaceContainer = SurfaceMid,
        surfaceContainerHigh = SurfaceHigh,
        surfaceContainerHighest = SurfaceHighest,
        outline = Outline,
        outlineVariant = OutlineMuted
    )

@Composable
fun MusikQuizTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MusikQuizColorScheme,
        typography = Typography,
        content = content
    )
}
