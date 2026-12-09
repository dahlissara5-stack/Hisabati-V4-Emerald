package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.theme.*

@Composable
fun SandooqiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    // Palette-aware glass treatment: card depth and highlights follow the
    // active Material color scheme without changing any stored theme settings.
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val cardShape = MaterialTheme.shapes.large
    val palettePrimary = MaterialTheme.colorScheme.primary
    val paletteSecondary = MaterialTheme.colorScheme.secondary
    val paletteTertiary = MaterialTheme.colorScheme.tertiary
    // Aurora treatment is enabled only by the dedicated Vivid Mix palette.
    val isAurora = palettePrimary == Color(0xFF7C3AED) || palettePrimary == Color(0xFFD8B4FE)
    val auroraPink = Color(0xFFE74778)
    val auroraGold = Color(0xFFFFC857)
    val cardBrush = if (isAurora && lightSurface) {
        Brush.linearGradient(
            listOf(containerColor, Color(0xFFFFF7FC), Color(0xFFFFF4E9), containerColor)
        )
    } else if (isAurora) {
        Brush.linearGradient(
            listOf(containerColor, Color(0xFF21152F), Color(0xFF302033), containerColor)
        )
    } else if (lightSurface) {
        Brush.linearGradient(
            listOf(containerColor, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f), containerColor)
        )
    } else {
        Brush.linearGradient(
            listOf(containerColor, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f), containerColor)
        )
    }
    val cardBorder = if (isAurora) {
        palettePrimary.copy(alpha = if (lightSurface) 0.34f else 0.48f)
    } else if (lightSurface) {
        palettePrimary.copy(alpha = 0.24f)
    } else {
        paletteSecondary.copy(alpha = 0.34f)
    }
    val cardHighlight = if (isAurora) auroraPink else if (lightSurface) paletteSecondary else paletteTertiary
    val auroraBorder = if (isAurora) {
        Brush.linearGradient(listOf(palettePrimary.copy(alpha = 0.72f), auroraPink.copy(alpha = 0.66f), auroraGold.copy(alpha = 0.56f)))
    } else {
        Brush.linearGradient(listOf(cardBorder, paletteSecondary.copy(alpha = 0.30f), cardHighlight.copy(alpha = 0.48f)))
    }
    Surface(
        shape = cardShape,
        color = containerColor,
        tonalElevation = 1.dp,
        shadowElevation = if (isAurora) 4.dp else if (lightSurface) 2.dp else 1.dp,
        border = BorderStroke(if (isAurora) 1.2.dp else 1.dp, auroraBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
        ) {
            if (isAurora) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-18).dp)
                        .size(94.dp).clip(RoundedCornerShape(50))
                        .background(paletteSecondary.copy(alpha = if (lightSurface) 0.16f else 0.20f))
                        .blur(28.dp)
                )
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (-22).dp, y = 18.dp)
                        .size(78.dp).clip(RoundedCornerShape(50))
                        .background(paletteTertiary.copy(alpha = if (lightSurface) 0.13f else 0.17f))
                        .blur(26.dp)
                )
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 0.dp)
                    .fillMaxWidth(0.28f).height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, cardHighlight.copy(alpha = 0.62f))))
            )
            Column(
                modifier = Modifier.fillMaxWidth().animateContentSize(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ),
                content = content
            )
        }
    }
}
@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    subtitleModifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    // Section identity accents: home/everyday spending = hot blue,
    // sewing = emerald/violet, treasury = gold, reports = royal blue/silver.
    val accent = when {
        title.contains("الخزينة") -> GoldAccent
        title.contains("تقرير") || title.contains("تحليل") || title.contains("توزيع") -> Color(0xFF536DCE)
        title.contains("خياطة") || title.contains("الورشة") -> EmeraldBright
        title.contains("ميزانية") || title.contains("ادخار") -> VividTeal
        title.contains("مصروف") || title.contains("عائلة") -> HotBlue
        title.contains("ديون") || title.contains("ديْن") -> VividGold
        title.contains("رصيد") || title.contains("حساب") || title.contains("صندوق") -> EmeraldMain
        title.contains("تنبيه") || title.contains("مستشار") -> Color(0xFFFF8B36)
        else -> MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                DimensionalGlyph(
                    icon = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(40.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    softWrap = true
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        modifier = subtitleModifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true
                    )
                }
            }
        }
        if (action != null) action()
    }
}


@Composable
fun ScreenTitleBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    val isAurora = MaterialTheme.colorScheme.primary == Color(0xFF7C3AED) ||
        MaterialTheme.colorScheme.primary == Color(0xFFD8B4FE)
    val bannerBrush = Brush.linearGradient(
        colors = if (isAurora && dark) {
            listOf(Color(0xFF211331), Color(0xFF482044), Color(0xFF71305A), Color(0xFF3A245F))
        } else if (isAurora) {
            listOf(Color(0xFF6D28D9), Color(0xFFE74778), Color(0xFFF97316))
        } else if (dark) {
            listOf(Color(0xFF071B19), Color(0xFF0B3440), Color(0xFF24134A))
        } else {
            listOf(Color(0xFF07513D), Color(0xFF0756A8), Color(0xFF51218A))
        }
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, if (isAurora) Color(0x88F5B6D2) else if (dark) Color(0x6657D7B1) else Color(0x6653A98C)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerBrush)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 22.dp, y = (-28).dp)
                    .size(120.dp)
                    .clip(RoundedCornerShape(60.dp))
                    .background(Color.White.copy(alpha = 0.055f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 17.dp, vertical = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(57.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(
                            Brush.linearGradient(
                                listOf((if (isAurora) Color(0xFFFFC857) else Color(0xFFFFD783)).copy(alpha = 0.28f), Color.White.copy(alpha = 0.10f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(19.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = if (isAurora) Color(0xFFFFD166) else Color(0xFFFFD783), modifier = Modifier.size(30.dp))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAurora) Color(0xFFFFE5F0) else Color(0xFFC6E5DA),
                        maxLines = 2
                    )
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFC857))
                    )
                }
            }
        }
    }
}

@Composable
fun PhotographicScreenBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    val shape = MaterialTheme.shapes.extraLarge
    Surface(
        shape = shape,
        color = if (dark) Color(0xFF102725) else Color(0xFF173B3A),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, if (dark) Color(0x6657D7B1) else Color(0x6653A98C)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(shape)
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x990F172A),
                                Color(0x990F172A),
                                Color(0x800F172A)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 20.dp, y = (-34).dp)
                    .size(132.dp)
                    .clip(RoundedCornerShape(66.dp))
                    .background(Color.White.copy(alpha = 0.07f))
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFD783).copy(alpha = 0.30f), Color.White.copy(alpha = 0.12f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(19.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = Color(0xFFFFD783), modifier = Modifier.size(31.dp))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AlexandriaDisplayFontFamily),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE0F1E9),
                        maxLines = 2
                    )
                    Box(
                        Modifier
                            .width(42.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFC857))
                    )
                }
            }
        }
    }
}

@Composable
fun DimensionalGlyph(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val glyphShape = RoundedCornerShape(17.dp)
    Box(
        modifier = modifier
            .shadow(10.dp, glyphShape, ambientColor = tint.copy(alpha = 0.16f), spotColor = tint.copy(alpha = 0.28f))
            .clip(glyphShape)
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.92f), tint.copy(alpha = 0.24f), tint.copy(alpha = 0.10f))
                )
            )
            .border(1.dp, tint.copy(alpha = 0.48f), glyphShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 6.dp, top = 5.dp)
                .fillMaxWidth(0.42f)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.52f))
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.fillMaxSize(0.62f)
        )
    }
}

@Composable
fun MoneyText(
    cents: Long,
    privacyMode: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.headlineSmall
) {
    Crossfade(
        targetState = privacyMode,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "money_privacy_transition",
        modifier = modifier
    ) { hidden ->
        if (hidden) {
            PrivacyDiamondMask(color = color, style = style)
        } else {
            Text(
                text = MoneyFormat.formatDzd(cents, privacyMode = false),
                color = color,
                style = style.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                softWrap = true
            )
        }
    }
}

@Composable
private fun PrivacyDiamondMask(
    color: Color,
    style: androidx.compose.ui.text.TextStyle
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = "◆ ◆ ◆ ◆ ◆",
            color = color.copy(alpha = 0.88f),
            style = style,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = "المبالغ مخفية",
            tint = Color(0xFF35D6A0),
            modifier = Modifier.size((style.fontSize.value * 1.05f).dp)
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    privacyMode: Boolean = false
) {
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        tonalElevation = if (lightSurface) 1.dp else 2.dp,
        shadowElevation = if (lightSurface) 2.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            accentColor.copy(alpha = if (lightSurface) 0.20f else 0.30f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                DimensionalGlyph(
                    icon = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true
                )
                Crossfade(
                    targetState = privacyMode,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "stat_privacy_transition"
                ) { hidden ->
                    if (hidden) {
                        PrivacyDiamondMask(
                            color = accentColor,
                            style = MaterialTheme.typography.titleSmall
                        )
                    } else {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            maxLines = 3,
                            softWrap = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthPickerRow(
    ym: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    SandooqiCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier.testTag("month_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "الشهر السابق"
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = DateUtils.formatYM(ym),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = ym,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.testTag("month_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "الشهر التالي"
                )
            }
        }
    }
}

@Composable
fun AppContentSkeleton() {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val blockColor = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha * 0.12f)
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(22.dp)).background(blockColor))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(82.dp).clip(RoundedCornerShape(16.dp)).background(blockColor))
                    Box(Modifier.fillMaxWidth(0.62f).height(12.dp).clip(RoundedCornerShape(8.dp)).background(blockColor))
                }
            }
        }
        Box(Modifier.fillMaxWidth(0.42f).height(18.dp).clip(RoundedCornerShape(8.dp)).background(blockColor))
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(blockColor))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(0.54f).height(13.dp).clip(RoundedCornerShape(7.dp)).background(blockColor))
                    Box(Modifier.fillMaxWidth(0.82f).height(10.dp).clip(RoundedCornerShape(7.dp)).background(blockColor))
                }
                Box(Modifier.width(62.dp).height(16.dp).clip(RoundedCornerShape(7.dp)).background(blockColor))
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isDebtCleared = title.contains("ديون") || title.contains("مستحقات")
    val accent = if (isDebtCleared) FintechGreen else MaterialTheme.colorScheme.primary
    val iconContainer = if (isDebtCleared) {
        FintechGreen.copy(alpha = 0.13f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
    }

    SandooqiCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        borderColor = accent.copy(alpha = 0.22f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            val iconShape = MaterialTheme.shapes.large
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .shadow(6.dp, iconShape, clip = false)
                    .clip(iconShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.22f),
                                iconContainer,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                            )
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.28f), iconShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 8.dp)
                        .width(22.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.60f))
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(38.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PinLockOverlay(
    onUnlock: (String) -> Boolean,
    onBiometricUnlock: (() -> Unit)? = null
) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        SandooqiCard(modifier = Modifier.widthIn(max = 420.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DimensionalGlyph(
                    icon = Icons.Rounded.Lock,
                    contentDescription = "قفل صندوقي",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = "حساباتي مقفل",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "أدخل الرمز السري للوصول إلى خزينتك",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        wrong = false
                        if (it.length <= 8 && it.all { char -> char.isDigit() }) pin = it
                    },
                    label = { Text("الرمز السري") },
                    singleLine = true,
                    isError = wrong,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_lock_input")
                )
                if (wrong) {
                    Text(
                        text = "الرمز السري غير صحيح",
                        color = ExpenseRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = {
                        if (!onUnlock(pin)) {
                            wrong = true
                        }
                    },
                    enabled = pin.length in 4..8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("pin_unlock_button")
                ) {
                    Text("فتح بالرمز السري", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                if (onBiometricUnlock != null) {
                    OutlinedButton(
                        onClick = onBiometricUnlock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("fingerprint_unlock_button")
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("فتح بالبصمة", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
