package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun FintechScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isAurora = MaterialTheme.colorScheme.primary == Color(0xFF7C3AED) ||
        MaterialTheme.colorScheme.primary == Color(0xFFD8B4FE)
    val accent = if (isAurora) when {
        title.contains("الخياطة") || title.contains("الورشة") -> Color(0xFFFF9A76)
        title.contains("الخزينة") -> Color(0xFFFFC857)
        title.contains("التقارير") || title.contains("تحليل") -> Color(0xFFE74778)
        title.contains("المصروف") || title.contains("الرئيسية") -> Color(0xFF9B6BFF)
        else -> MaterialTheme.colorScheme.primary
    } else when {
        title.contains("الخياطة") || title.contains("الورشة") -> Color(0xFF20C997)
        title.contains("الخزينة") -> Color(0xFFFFB547)
        title.contains("التقارير") || title.contains("تحليل") -> Color(0xFF536DCE)
        title.contains("المصروف") || title.contains("الرئيسية") -> Color(0xFF24B8F2)
        else -> MaterialTheme.colorScheme.primary
    }
    val accentEnd = if (isAurora) when {
        title.contains("الخياطة") || title.contains("الورشة") -> Color(0xFFE74778)
        title.contains("الخزينة") -> Color(0xFFFF8A3D)
        title.contains("التقارير") || title.contains("تحليل") -> Color(0xFFFF9AB8)
        else -> Color(0xFFFFC857)
    } else when {
        title.contains("الخياطة") || title.contains("الورشة") -> Color(0xFFB58AFF)
        title.contains("الخزينة") -> Color(0xFFDA8A24)
        title.contains("التقارير") || title.contains("تحليل") -> Color(0xFF94A3B8)
        else -> accent.copy(alpha = 0.58f)
    }
    val iconShape = MaterialTheme.shapes.large

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .shadow(2.dp, iconShape, clip = false)
                .clip(iconShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.30f),
                            accentEnd.copy(alpha = 0.20f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.55f),
                            accentEnd.copy(alpha = 0.42f)
                        )
                    ),
                    shape = iconShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 7.dp)
                    .size(width = 18.dp, height = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.58f))
            )
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                softWrap = true
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                softWrap = true
            )
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(width = 36.dp, height = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(accent, accentEnd)))
            )
        }
    }
}
