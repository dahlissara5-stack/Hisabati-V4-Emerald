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
import com.example.ui.theme.LocalSandooqiVisualIdentity

/**
 * Lightweight Liquid Glass container.
 *
 * Uses translucent layered fills and a specular edge instead of a costly
 * backdrop blur, so it remains compatible with the app's minSdk 24 devices.
 */
@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(LocalSandooqiVisualIdentity.current.cardRadius.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassFill = if (isDark) {
        listOf(Color(0xC20B1730), Color(0xD9162947), Color(0xB80D1B32))
    } else {
        listOf(Color(0xD91C4772), Color(0xD91A3564), Color(0xCC382B68))
    }
    val edge = if (isDark) {
        listOf(Color(0x99FFFFFF), Color(0x6657D7FF), Color(0x8857D7B1))
    } else {
        listOf(Color(0xCCFFFFFF), Color(0x8860A5FA), Color(0x997C6BFA))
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
