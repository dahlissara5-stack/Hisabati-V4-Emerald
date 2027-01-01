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
import com.example.ui.theme.LocalSandooqiThemeKey
import com.example.ui.theme.SandooqiDesignProfiles

@Composable
fun FintechScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val designProfile = SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current)
    val lightSurface = scheme.background.luminance() > 0.5f
    val colors = when {
        title.contains("الورشة") || title.contains("الخياطة") ->
            listOf(scheme.secondary, scheme.primary, scheme.tertiary)
        title.contains("التقارير") || title.contains("التحليلات") ->
            listOf(scheme.primary, scheme.secondary, scheme.tertiary)
        title.contains("المصروفات") || title.contains("المشتريات") ->
            listOf(scheme.error, scheme.tertiary, scheme.primary)
        title.contains("الديون") || title.contains("الالتزامات") ->
            listOf(scheme.tertiary, scheme.primary, scheme.secondary)
        title.contains("الميزانية") || title.contains("الادخار") ->
            listOf(scheme.primary, scheme.tertiary, scheme.secondary)
        title.contains("الخزينة") || title.contains("الحسابات") ->
            listOf(scheme.secondary, scheme.tertiary, scheme.primary)
        title.contains("الأدوات") || title.contains("الإعدادات") ->
            listOf(scheme.secondary, scheme.primary, scheme.tertiary)
        else -> listOf(scheme.primary, scheme.secondary, scheme.tertiary)
    }
    val gradient = if (lightSurface) colors else colors.map { color ->
        Color(
            red = (color.red * 0.82f).coerceIn(0f, 1f),
            green = (color.green * 0.82f).coerceIn(0f, 1f),
            blue = (color.blue * 0.82f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val shape = designProfile.cardShape
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = if (lightSurface) designProfile.cardElevation else designProfile.cardElevation * 0.45f,
        border = BorderStroke(designProfile.borderWidth, Color.White.copy(alpha = 0.30f))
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
                tint = scheme.tertiary,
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
                    color = scheme.tertiary
                ) {}
            }
            if (action != null) action()
        }
    }
}
