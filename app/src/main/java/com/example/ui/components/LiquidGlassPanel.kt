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
 * Lightweight Liquid Glass container.
 *
 * Uses translucent layered fills and a specular edge instead of a costly
 * backdrop blur, so it remains compatible with the app's minSdk 24 devices.
 */
@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassFill = if (isDark) {
        listOf(Color(0xE0090909), Color(0xE61D170B), Color(0xD9120E08))
    } else {
        listOf(Color(0xF7FFF9EA), Color(0xF7F8EBCB), Color(0xE6F4E7C0))
    }
    val edge = if (isDark) {
        listOf(Color(0x99FFE6A0), Color(0x99D6A53A), Color(0x88FFF0C2))
    } else {
        listOf(Color(0xCCFFFFFF), Color(0x88C99B36), Color(0x99E8C66A))
    }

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
