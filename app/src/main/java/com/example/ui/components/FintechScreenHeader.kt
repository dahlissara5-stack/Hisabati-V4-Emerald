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
    val themeKey = com.example.ui.theme.LocalSandooqiThemeKey.current
    val lightSurface = scheme.background.luminance() > 0.5f
    // Keep the complete gradient within the contrast range implied by onPrimary.
    // This preserves each theme's hue while preventing its secondary/tertiary stops
    // from becoming too bright or too dark for the header text and glyph.
    val needsDarkBackground = scheme.onPrimary.luminance() > 0.5f
    val gradient = listOf(scheme.primary, scheme.secondary, scheme.tertiary).map { color ->
        val factor = if (needsDarkBackground) 0.76f else 0.14f
        if (needsDarkBackground) {
            Color(
                red = (color.red * (1f - factor)).coerceIn(0f, 1f),
                green = (color.green * (1f - factor)).coerceIn(0f, 1f),
                blue = (color.blue * (1f - factor)).coerceIn(0f, 1f),
                alpha = 1f
            )
        } else {
            Color(
                red = (color.red + (1f - color.red) * factor).coerceIn(0f, 1f),
                green = (color.green + (1f - color.green) * factor).coerceIn(0f, 1f),
                blue = (color.blue + (1f - color.blue) * factor).coerceIn(0f, 1f),
                alpha = 1f
            )
        }
    }
    val shape = when (themeKey) {
        "sapphire_cyan" -> RoundedCornerShape(topStart = 30.dp, topEnd = 14.dp, bottomEnd = 30.dp, bottomStart = 14.dp)
        "royal_silver" -> RoundedCornerShape(14.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomEnd = 12.dp, bottomStart = 30.dp)
        "charcoal" -> RoundedCornerShape(12.dp)
        "teal" -> RoundedCornerShape(20.dp)
        "turquoise_coral" -> RoundedCornerShape(topStart = 30.dp, topEnd = 12.dp, bottomEnd = 30.dp, bottomStart = 12.dp)
        else -> RoundedCornerShape(24.dp)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = if (lightSurface) 8.dp else 3.dp,
        border = BorderStroke(1.dp, scheme.onPrimary.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradient))
                .padding(
                    horizontal = if (themeKey == "charcoal") 15.dp else 17.dp,
                    vertical = when (themeKey) {
                        "sapphire_cyan", "plum_pink" -> 20.dp
                        "royal_silver", "charcoal" -> 14.dp
                        else -> 17.dp
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            DimensionalGlyph(
                icon = icon,
                contentDescription = title,
                tint = scheme.onPrimary,
                modifier = Modifier.size(52.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onPrimary.copy(alpha = 0.88f),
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
