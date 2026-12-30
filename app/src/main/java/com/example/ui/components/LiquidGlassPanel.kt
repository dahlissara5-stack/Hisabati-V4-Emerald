package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Lightweight, palette-aware glass surface.
 *
 * Layered translucent fills and a fine specular edge create a glass-like finish
 * without an expensive backdrop blur, keeping the component suitable for minSdk 24.
 * The active palette supplies both the tint and the highlight so this surface
 * never introduces unrelated blue or violet colors into another theme.
 */
@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val glassFill = if (isDark) {
        listOf(
            scheme.surface.copy(alpha = 0.94f),
            scheme.primary.copy(alpha = 0.16f),
            scheme.surface.copy(alpha = 0.88f)
        )
    } else {
        listOf(
            scheme.surface.copy(alpha = 0.97f),
            scheme.primary.copy(alpha = 0.075f),
            scheme.secondary.copy(alpha = 0.055f)
        )
    }
    val edge = if (isDark) {
        listOf(
            Color.White.copy(alpha = 0.42f),
            scheme.primary.copy(alpha = 0.78f),
            scheme.secondary.copy(alpha = 0.72f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.96f),
            scheme.primary.copy(alpha = 0.48f),
            scheme.secondary.copy(alpha = 0.42f)
        )
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 4.dp else 10.dp,
        border = BorderStroke(1.dp, Brush.linearGradient(edge))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.linearGradient(glassFill))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(edge))
            )
            content()
        }
    }
}
