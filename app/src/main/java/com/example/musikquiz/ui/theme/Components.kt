package com.example.musikquiz.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The app's backdrop: the dark stage with one faint lavender spotlight from above. Screens draw
 * on it with transparent Scaffolds.
 */
@Composable
fun StageBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier =
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Stage)
                // One faint lavender spotlight from above
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Lavender.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 1.2f
                    )
                )
            },
        content = content
    )
}

/**
 * The bar at the bottom of a screen that holds its main actions: a slightly raised panel with
 * rounded top corners and a hairline edge, above the navigation bar.
 */
@Composable
fun BottomDock(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            content = content
        )
    }
}
