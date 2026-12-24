package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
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
    var cardEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardEntered = true }
    val cardEntrance by animateFloatAsState(
        targetValue = if (cardEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "royal_card_entrance"
    )
    val cardShape = RoundedCornerShape(24.dp)
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val resolvedBorder = if (borderColor == MaterialTheme.colorScheme.outline) {
        MaterialTheme.colorScheme.outline.copy(alpha = if (lightSurface) 0.62f else 0.72f)
    } else {
        borderColor
    }
    val scheme = MaterialTheme.colorScheme
    val royalEdge = Brush.linearGradient(
        if (lightSurface) {
            listOf(
                scheme.primary.copy(alpha = 0.88f),
                scheme.secondary.copy(alpha = 0.82f),
                scheme.tertiary.copy(alpha = 0.88f),
                scheme.primary.copy(alpha = 0.88f)
            )
        } else {
            listOf(
                scheme.primary.copy(alpha = 0.72f),
                scheme.secondary.copy(alpha = 0.68f),
                scheme.tertiary.copy(alpha = 0.72f),
                scheme.primary.copy(alpha = 0.72f)
            )
        }
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = cardEntrance
                translationY = (1f - cardEntrance) * 18f
                scaleX = 0.985f + (0.015f * cardEntrance)
                scaleY = 0.985f + (0.015f * cardEntrance)
            }
            .shadow(if (lightSurface) 11.dp else 5.dp, cardShape)
            .background(royalEdge, cardShape)
            .padding(1.dp)
    ) {
        Surface(
            shape = cardShape,
            color = containerColor,
            tonalElevation = if (lightSurface) 2.dp else 1.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(0.7.dp, resolvedBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 17.dp, vertical = 16.dp)
                    .animateContentSize(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)),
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
    val scheme = MaterialTheme.colorScheme
    val accent = when {
        title.contains("مصروف") -> scheme.error
        title.contains("ديون") || title.contains("ديْن") -> scheme.tertiary
        title.contains("خياطة") || title.contains("الورشة") -> scheme.secondary
        title.contains("ميزانية") || title.contains("ادخار") -> scheme.primary
        title.contains("رصيد") || title.contains("حساب") || title.contains("صندوق") -> scheme.primary
        title.contains("تقرير") || title.contains("توزيع") -> scheme.tertiary
        title.contains("تنبيه") || title.contains("مستشار") -> scheme.error
        title.contains("عائلة") -> scheme.secondary
        else -> scheme.primary
    }
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ) { fullHeight -> fullHeight / 12 }
    ) {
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
}


@Composable
fun ScreenTitleBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    val motion = rememberInfiniteTransition(label = "screen_banner_motion")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "screen_banner_gradient_phase"
    )
    val iconScale by motion.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "screen_banner_icon_breathe"
    )
    val bannerScheme = MaterialTheme.colorScheme
    val bannerColors = listOf(
        bannerScheme.primary,
        bannerScheme.secondary,
        bannerScheme.tertiary
    )
    val bannerBrush = Brush.linearGradient(
        colors = bannerColors,
        start = Offset(x = -180f + phase * 420f, y = phase * 180f),
        end = Offset(x = 900f + phase * 420f, y = 620f + phase * 180f)
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerBrush)
                .padding(horizontal = 17.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(29.dp).graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
                )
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
                    color = Color(0xFFEAF4FF),
                    maxLines = 2
                )
                Box(
                    Modifier
                        .width(38.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFBFEBDD))
                )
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
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge
    Surface(
        shape = shape,
        color = scheme.primary,
        tonalElevation = 2.dp,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.72f)),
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
                    Icon(icon, contentDescription = title, tint = scheme.tertiary, modifier = Modifier.size(31.dp))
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
                            .background(scheme.tertiary)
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
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val glyphShape = RoundedCornerShape(14.dp)
    val glyphFill = Brush.linearGradient(
        colors = if (lightSurface) {
            listOf(
                tint.copy(alpha = 0.20f),
                tint.copy(alpha = 0.10f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            )
        } else {
            listOf(
                tint.copy(alpha = 0.30f),
                tint.copy(alpha = 0.18f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
            )
        }
    )
    Box(
        modifier = modifier
            .shadow(if (lightSurface) 5.dp else 2.dp, glyphShape)
            .clip(glyphShape)
            .background(glyphFill)
            .border(
                BorderStroke(1.dp, tint.copy(alpha = if (lightSurface) 0.30f else 0.42f)),
                glyphShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = if (lightSurface) 0.72f else 0.18f))
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .fillMaxSize(0.56f)
                .graphicsLayer {
                    shadowElevation = 2.dp.toPx()
                    shape = glyphShape
                    clip = false
                }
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
    val amountProgress = remember { Animatable(1f) }
    var previousCents by remember { mutableLongStateOf(cents) }
    LaunchedEffect(cents) {
        if (previousCents != cents) {
            amountProgress.snapTo(0f)
            amountProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            previousCents = cents
        }
    }
    val animatedCents = (
        previousCents.toDouble() +
            (cents.toDouble() - previousCents.toDouble()) * amountProgress.value
        ).toLong()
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
                text = MoneyFormat.formatDzd(animatedCents, privacyMode = false),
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
            tint = MaterialTheme.colorScheme.secondary,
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
    privacyMode: Boolean = false,
    compact: Boolean = false
) {
    var tileEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { tileEntered = true }
    val tileEntrance by animateFloatAsState(
        targetValue = if (tileEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "royal_stat_tile_entrance"
    )
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val tileContainer = if (containerColor == Color.Unspecified) {
        MaterialTheme.colorScheme.surface
    } else {
        containerColor
    }
    val tileFill = androidx.compose.ui.graphics.lerp(
        tileContainer,
        accentColor,
        if (lightSurface) 0.075f else 0.13f
    )
    Surface(
        shape = MaterialTheme.shapes.large,
        color = tileFill,
        tonalElevation = if (lightSurface) 2.dp else 1.dp,
        shadowElevation = if (lightSurface) 7.dp else 3.dp,
        border = BorderStroke(
            1.dp,
            accentColor.copy(alpha = if (lightSurface) 0.52f else 0.64f)
        ),
        modifier = modifier.graphicsLayer {
            alpha = tileEntrance
            translationY = (1f - tileEntrance) * 14f
            scaleX = 0.98f + 0.02f * tileEntrance
            scaleY = 0.98f + 0.02f * tileEntrance
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 10.dp),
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
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize(
                        animationSpec = tween(
                            durationMillis = 240,
                            easing = FastOutSlowInEasing
                        )
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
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
                            maxLines = if (compact) 2 else 3,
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
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f))
                    .testTag("month_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "الشهر السابق",
                    tint = MaterialTheme.colorScheme.primary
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
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f))
                    .testTag("month_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "الشهر التالي",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun AppContentSkeleton() {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val shimmerProgress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_shimmer_progress"
    )
    val surfaceTone = MaterialTheme.colorScheme.surfaceVariant
    val shimmerAccent = MaterialTheme.colorScheme.primary
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            surfaceTone.copy(alpha = 0.72f),
            shimmerAccent.copy(alpha = 0.16f),
            surfaceTone.copy(alpha = 0.82f)
        ),
        start = Offset(x = shimmerProgress * 900f, y = 0f),
        end = Offset(x = shimmerProgress * 900f + 520f, y = 520f)
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(22.dp)).background(shimmerBrush))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(82.dp).clip(RoundedCornerShape(16.dp)).background(shimmerBrush))
                    Box(Modifier.fillMaxWidth(0.62f).height(12.dp).clip(RoundedCornerShape(8.dp)).background(shimmerBrush))
                }
            }
        }
        Box(Modifier.fillMaxWidth(0.42f).height(18.dp).clip(RoundedCornerShape(8.dp)).background(shimmerBrush))
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(shimmerBrush))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(0.54f).height(13.dp).clip(RoundedCornerShape(7.dp)).background(shimmerBrush))
                    Box(Modifier.fillMaxWidth(0.82f).height(10.dp).clip(RoundedCornerShape(7.dp)).background(shimmerBrush))
                }
                Box(Modifier.width(62.dp).height(16.dp).clip(RoundedCornerShape(7.dp)).background(shimmerBrush))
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
    val emptyStateMotion = rememberInfiniteTransition(label = "empty_state_icon_motion")
    val emptyIconScale by emptyStateMotion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty_state_icon_breathe"
    )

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
                    .shadow(
                        8.dp,
                        iconShape,
                        clip = false,
                        ambientColor = accent.copy(alpha = 0.14f),
                        spotColor = accent.copy(alpha = 0.24f)
                    )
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
                    modifier = Modifier
                        .size(38.dp)
                        .graphicsLayer {
                            scaleX = emptyIconScale
                            scaleY = emptyIconScale
                        }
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

@Composable
fun RecordActionIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    destructive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tint = if (destructive) ExpenseRed else MaterialTheme.colorScheme.primary
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint
        )
    }
}


/**
 * Shared primary action treatment for important screen-level actions.
 * Keeps action labels and behavior owned by each feature screen.
 */
@Composable
fun SandooqiActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val actionColor = if (destructive) ExpenseRed else MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "action_button_press_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = actionColor,
            contentColor = Color.White,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
        content = content
    )
}
