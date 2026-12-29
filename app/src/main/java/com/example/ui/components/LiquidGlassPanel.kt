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
 * Lightweight theme-aware glass container.
 *
 * The glass body and specular edge are derived from the active Material palette,
 * so switching one of the seven app themes changes this shared surface as well.
 * No backdrop blur is used, keeping the component lightweight on older devices.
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
            scheme.surface.copy(alpha = 0.96f),
            scheme.surfaceVariant.copy(alpha = 0.94f),
            scheme.surface.copy(alpha = 0.98f)
        )
    } else {
        listOf(
            scheme.surface.copy(alpha = 0.98f),
            scheme.surfaceVariant.copy(alpha = 0.94f),
            scheme.surface.copy(alpha = 0.97f)
        )
    }
    val edge = listOf(
        scheme.primary.copy(alpha = if (isDark) 0.78f else 0.62f),
        scheme.secondary.copy(alpha = if (isDark) 0.72f else 0.56f),
        scheme.tertiary.copy(alpha = if (isDark) 0.68f else 0.52f)
    )

    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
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
