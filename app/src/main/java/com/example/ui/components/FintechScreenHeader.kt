package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSandooqiThemeKey

@Composable
fun FintechScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val themeKey = LocalSandooqiThemeKey.current
    val lightSurface = scheme.background.luminance() > 0.5f
    val headerShape = when (themeKey) {
        "royal_silver" -> RoundedCornerShape(10.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 26.dp, topEnd = 5.dp, bottomEnd = 26.dp, bottomStart = 5.dp)
        "charcoal" -> RoundedCornerShape(14.dp)
        "teal" -> RoundedCornerShape(6.dp)
        "turquoise_coral" -> RoundedCornerShape(30.dp)
        else -> RoundedCornerShape(20.dp)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = headerShape,
        color = when (themeKey) {
            "royal_silver" -> scheme.surface
            "charcoal" -> scheme.surfaceVariant
            else -> scheme.surface
        },
        tonalElevation = if (themeKey == "royal_silver") 3.dp else 0.dp,
        shadowElevation = when (themeKey) {
            "plum_pink", "turquoise_coral" -> 5.dp
            "charcoal" -> 0.dp
            else -> if (lightSurface) 2.dp else 1.dp
        },
        border = BorderStroke(
            width = if (themeKey == "emerald" || themeKey == "teal") 1.5.dp else 1.dp,
            color = scheme.primary.copy(alpha = if (lightSurface) 0.30f else 0.42f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (themeKey == "charcoal") 42.dp else 48.dp)
                    .background(
                        scheme.primary.copy(alpha = if (lightSurface) 0.10f else 0.18f),
                        when (themeKey) {
                            "royal_silver" -> RoundedCornerShape(8.dp)
                            "plum_pink" -> RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 4.dp)
                            "teal" -> RoundedCornerShape(6.dp)
                            "turquoise_coral" -> CircleShape
                            else -> RoundedCornerShape(15.dp)
                        }
                    )
                    .border(
                        1.dp,
                        scheme.primary.copy(alpha = 0.30f),
                        when (themeKey) {
                            "turquoise_coral" -> CircleShape
                            "royal_silver" -> RoundedCornerShape(8.dp)
                            "teal" -> RoundedCornerShape(6.dp)
                            "plum_pink" -> RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 4.dp)
                            else -> RoundedCornerShape(15.dp)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                DimensionalGlyph(
                    icon = icon,
                    contentDescription = title,
                    tint = scheme.primary,
                    modifier = Modifier.size(29.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            if (action != null) action()
        }
    }
}
