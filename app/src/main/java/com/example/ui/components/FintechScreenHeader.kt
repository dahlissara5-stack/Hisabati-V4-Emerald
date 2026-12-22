package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    val motion = rememberInfiniteTransition(label = "screen_header_motion")
    val iconScale by motion.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "screen_header_icon_breathe"
    )
    val colors = when {
        title.contains("مصروف") || title.contains("إنفاق") ->
            listOf(Color(0xFFB92E55), Color(0xFFEF6477))
        title.contains("ديون") || title.contains("التزامات") || title.contains("سلف") ->
            listOf(Color(0xFF9A5A0B), Color(0xFFE8A52B))
        title.contains("خياطة") || title.contains("الورشة") || title.contains("طلبات") ->
            listOf(Color(0xFF5126A8), Color(0xFF9361E8))
        title.contains("ميزانية") || title.contains("ادخار") ->
            listOf(Color(0xFF08745F), Color(0xFF17B88A))
        title.contains("تقرير") || title.contains("تحليل") ->
            listOf(Color(0xFF17469A), Color(0xFF2789E8))
        title.contains("أداة") || title.contains("إعداد") ->
            listOf(Color(0xFF31516B), Color(0xFF4C8C9D))
        else -> listOf(Color(0xFF263A78), Color(0xFF3978D5))
    }
    val accent = colors.first()
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 14.dp, bottomEnd = 30.dp, bottomStart = 14.dp)

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(320, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 16 }
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = accent,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(colors))
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 2.dp)
                        .size(90.dp).clip(RoundedCornerShape(28.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    Box(
                        modifier = Modifier.size(70.dp)
                            .shadow(7.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(35.dp).graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            maxLines = 2
                        )
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.91f),
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
