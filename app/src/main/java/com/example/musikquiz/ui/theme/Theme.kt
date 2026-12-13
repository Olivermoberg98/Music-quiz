package com.example.musikquiz.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// The app has a dark "stage" look, so it always uses this scheme (no light theme or wallpaper colors).
private val MusikQuizColorScheme =
    darkColorScheme(
        primary = Lavender,
        onPrimary = Ink,
        primaryContainer = Color(0xFF3A3460),
        onPrimaryContainer = Color(0xFFEDE9FF),
        secondary = DustyLavender,
        onSecondary = Ink,
        secondaryContainer = Color(0xFF2E2B45),
        onSecondaryContainer = Color(0xFFE6E2F7),
        tertiary = Gold,
        onTertiary = Color(0xFF3A2A00),
        tertiaryContainer = Color(0xFF4F3B00),
        onTertiaryContainer = Color(0xFFFFE7A6),
        error = Color(0xFFFF8A8A),
        onError = Color(0xFF4A0010),
        errorContainer = Color(0xFF6B1A24),
        onErrorContainer = Color(0xFFFFDADB),
        background = Stage,
        onBackground = OnSurface,
        surface = Stage,
        onSurface = OnSurface,
        surfaceVariant = SurfaceHigh,
        onSurfaceVariant = OnSurfaceMuted,
        surfaceContainerLowest = SurfaceLowest,
        surfaceContainerLow = SurfaceLow,
        surfaceContainer = SurfaceMid,
        surfaceContainerHigh = SurfaceHigh,
        surfaceContainerHighest = SurfaceHighest,
        inverseSurface = OnSurface,
        inverseOnSurface = Ink,
        inversePrimary = Color(0xFF5B5390),
        outline = Outline,
        outlineVariant = OutlineMuted,
        scrim = Color.Black
    )

// Generous, soft corners: friendly and easy to aim for
private val MusikQuizShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )

@Composable
fun MusikQuizTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MusikQuizColorScheme,
        typography = Typography,
        shapes = MusikQuizShapes,
        content = content
    )
}
