package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun FintechScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val lightSurface = scheme.background.luminance() > 0.5f
    val colors = when {
        title.contains("الورشة") || title.contains("الخياطة") ->
            listOf(Color(0xFF5632B8), Color(0xFF8B3FC7), Color(0xFF087F8C))
        title.contains("التقارير") || title.contains("التحليلات") ->
            listOf(Color(0xFF1746A2), Color(0xFF315FD0), Color(0xFF7046B8))
        title.contains("المصروفات") || title.contains("المشتريات") ->
            listOf(Color(0xFFB83252), Color(0xFFE15B43), Color(0xFFB97921))
        title.contains("الديون") || title.contains("الالتزامات") ->
            listOf(Color(0xFF9A4A18), Color(0xFFBE5B32), Color(0xFF8D3478))
        title.contains("الميزانية") || title.contains("الادخار") ->
            listOf(Color(0xFF087B59), Color(0xFF159B79), Color(0xFF2376A8))
        title.contains("الخزينة") || title.contains("الحسابات") ->
            listOf(Color(0xFF087C79), Color(0xFF167DA8), Color(0xFF3155A7))
        title.contains("الأدوات") || title.contains("الإعدادات") ->
            listOf(Color(0xFF344767), Color(0xFF315D91), Color(0xFF5946A4))
        else -> listOf(Color(0xFF087B59), Color(0xFF167DA8), Color(0xFF3155A7))
    }
    val gradient = if (lightSurface) colors else colors.map { color ->
        Color(
            red = (color.red * 0.82f).coerceIn(0f, 1f),
            green = (color.green * 0.82f).coerceIn(0f, 1f),
            blue = (color.blue * 0.82f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = if (lightSurface) 8.dp else 3.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradient))
                .padding(horizontal = 17.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            DimensionalGlyph(
                icon = icon,
                contentDescription = title,
                tint = Color(0xFFFFD166),
                modifier = Modifier.size(52.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2
                )
                Surface(
                    modifier = Modifier.padding(top = 3.dp).size(width = 38.dp, height = 3.dp),
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFD166)
                ) {}
            }
            if (action != null) action()
        }
    }
}
