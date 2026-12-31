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
    val themeKey = LocalSandooqiThemeKey.current
    val cardShape = when (themeKey) {
        "royal_silver" -> RoundedCornerShape(14.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomEnd = 24.dp, bottomStart = 8.dp)
        "charcoal" -> RoundedCornerShape(18.dp)
        "teal" -> RoundedCornerShape(8.dp)
        "turquoise_coral" -> RoundedCornerShape(28.dp)
        else -> MaterialTheme.shapes.large
    }
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val resolvedBorder = if (borderColor == MaterialTheme.colorScheme.outline) {
        MaterialTheme.colorScheme.primary.copy(
            alpha = when (themeKey) {
                "emerald", "teal" -> 0.62f
                "plum_pink", "turquoise_coral" -> 0.52f
                else -> if (lightSurface) 0.72f else 0.48f
            }
        )
    } else borderColor
    val cardElevation = when (themeKey) {
        "royal_silver" -> if (lightSurface) 7.dp else 2.dp
        "plum_pink", "turquoise_coral" -> 5.dp
        "charcoal" -> 2.dp
        else -> if (lightSurface) 8.dp else 3.dp
    }
    Surface(
        shape = cardShape,
        color = containerColor,
        tonalElevation = if (themeKey == "royal_silver") 3.dp else 1.dp,
        shadowElevation = cardElevation,
        border = BorderStroke(
            width = if (themeKey == "emerald" || themeKey == "teal") 1.5.dp else 1.dp,
            color = resolvedBorder.copy(alpha = if (lightSurface) 0.96f else 0.88f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (themeKey == "charcoal") 13.dp else 16.dp,
                    vertical = if (themeKey == "royal_silver") 12.dp else 14.dp
                )
                .animateContentSize(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            content = content
        )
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
    val themeKey = LocalSandooqiThemeKey.current
    val accent = when {
        title.contains("مصروف") -> VividCoral
        title.contains("ديون") || title.contains("ديْن") -> VividGold
        title.contains("خياطة") || title.contains("الورشة") -> VividViolet
        title.contains("ميزانية") || title.contains("ادخار") -> VividTeal
        title.contains("رصيد") || title.contains("حساب") || title.contains("صندوق") -> EmeraldMain
        title.contains("تقرير") || title.contains("توزيع") -> VividGold
        title.contains("تنبيه") || title.contains("مستشار") -> Color(0xFFFF8B36)
        title.contains("عائلة") -> VividCoral
        else -> MaterialTheme.colorScheme.primary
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
                Box(
                    modifier = Modifier
                        .size(if (themeKey == "charcoal") 36.dp else 42.dp)
                        .clip(
                            when (themeKey) {
                                "royal_silver" -> RoundedCornerShape(9.dp)
                                "plum_pink" -> RoundedCornerShape(topStart = 15.dp, topEnd = 4.dp, bottomEnd = 15.dp, bottomStart = 4.dp)
                                "teal" -> RoundedCornerShape(8.dp)
                                "turquoise_coral" -> CircleShape
                                else -> RoundedCornerShape(14.dp)
                            }
                        )
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.07f))
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.38f), when (themeKey) {
                            "turquoise_coral" -> CircleShape
                            "royal_silver" -> RoundedCornerShape(9.dp)
                            "teal" -> RoundedCornerShape(8.dp)
                            "plum_pink" -> RoundedCornerShape(topStart = 15.dp, topEnd = 4.dp, bottomEnd = 15.dp, bottomStart = 4.dp)
                            else -> RoundedCornerShape(14.dp)
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(23.dp))
                }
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
    val themeKey = LocalSandooqiThemeKey.current
    val bannerShape = when (themeKey) {
        "royal_silver" -> RoundedCornerShape(12.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 30.dp, topEnd = 8.dp, bottomEnd = 30.dp, bottomStart = 8.dp)
        "charcoal" -> RoundedCornerShape(18.dp)
        "teal" -> RoundedCornerShape(8.dp)
        "turquoise_coral" -> RoundedCornerShape(32.dp)
        else -> MaterialTheme.shapes.extraLarge
    }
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
    val bannerColors = when (themeKey) {
        "emerald" -> if (dark) listOf(Color(0xFF071C17), Color(0xFF075B43), Color(0xFFB88728)) else listOf(Color(0xFF064B3B), Color(0xFF0B7958), Color(0xFFD7A83C))
        "sapphire_cyan" -> if (dark) listOf(Color(0xFF071B38), Color(0xFF075A91), Color(0xFF13C7E8)) else listOf(Color(0xFF174A91), Color(0xFF168BC6), Color(0xFF73DDF2))
        "royal_silver" -> if (dark) listOf(Color(0xFF111C34), Color(0xFF254A83), Color(0xFF7389A8)) else listOf(Color(0xFFEAF0F9), Color(0xFFD7E3F4), Color(0xFFB7C9E5))
        "plum_pink" -> listOf(Color(0xFF26083C), Color(0xFF7A1B91), Color(0xFFDA2CB7))
        "charcoal" -> listOf(Color(0xFF080F20), Color(0xFF142B4A), Color(0xFF1769B5))
        "teal" -> if (dark) listOf(Color(0xFF211A0C), Color(0xFF74501A), Color(0xFFD6A638)) else listOf(Color(0xFFFFF1CC), Color(0xFFE9C46A), Color(0xFF9A6B13))
        "turquoise_coral" -> listOf(Color(0xFF063A42), Color(0xFF087F86), Color(0xFFE56F61))
        else -> if (dark) listOf(Color(0xFF102B3A), Color(0xFF075B4A), Color(0xFF123B5A)) else listOf(Color(0xFF087BFF), Color(0xFF08B982), Color(0xFF34A6FF))
    }
    val bannerBrush = Brush.linearGradient(
        colors = bannerColors,
        start = Offset(x = -180f + phase * 420f, y = phase * 180f),
        end = Offset(x = 900f + phase * 420f, y = 620f + phase * 180f)
    )
    Surface(
        shape = bannerShape,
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
                    .clip(if (themeKey == "royal_silver") RoundedCornerShape(8.dp) else RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = if (themeKey == "royal_silver") 0.28f else 0.16f)),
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
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    val shape = MaterialTheme.shapes.extraLarge
    Surface(
        shape = shape,
        color = if (dark) Color(0xFF10264F) else Color(0xFF173B70),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, if (dark) Color(0x6675B2FF) else Color(0x661677FF)),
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
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val glyphShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(glyphShape)
            .background(tint.copy(alpha = if (lightSurface) 0.13f else 0.20f))
            .border(1.dp, tint.copy(alpha = if (lightSurface) 0.25f else 0.34f), glyphShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.fillMaxSize(0.56f)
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
    privacyMode: Boolean = false,
    compact: Boolean = false
) {
    val themeKey = LocalSandooqiThemeKey.current
    val tileShape = when (themeKey) {
        "royal_silver" -> RoundedCornerShape(12.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 20.dp, topEnd = 5.dp, bottomEnd = 20.dp, bottomStart = 5.dp)
        "charcoal" -> RoundedCornerShape(15.dp)
        "teal" -> RoundedCornerShape(7.dp)
        "turquoise_coral" -> RoundedCornerShape(26.dp)
        else -> MaterialTheme.shapes.large
    }
    Surface(
        shape = tileShape,
        color = when (themeKey) {
            "royal_silver" -> MaterialTheme.colorScheme.surface
            "charcoal" -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            else -> accentColor.copy(alpha = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) 0.10f else 0.18f)
        },
        tonalElevation = if (themeKey == "royal_silver") 3.dp else 1.dp,
        shadowElevation = when (themeKey) {
            "charcoal" -> 2.dp
            "plum_pink", "turquoise_coral" -> 5.dp
            else -> 6.dp
        },
        border = BorderStroke(
            width = if (themeKey == "emerald" || themeKey == "teal") 1.8.dp else 1.dp,
            color = accentColor.copy(alpha = if (themeKey == "royal_silver") 0.48f else 0.68f)
        ),
        modifier = modifier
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
                modifier = Modifier.weight(1f),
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
        shape = when (LocalSandooqiThemeKey.current) {
            "royal_silver" -> RoundedCornerShape(10.dp)
            "plum_pink" -> RoundedCornerShape(topStart = 20.dp, topEnd = 5.dp, bottomEnd = 20.dp, bottomStart = 5.dp)
            "charcoal" -> RoundedCornerShape(12.dp)
            "teal" -> RoundedCornerShape(7.dp)
            "turquoise_coral" -> RoundedCornerShape(24.dp)
            else -> RoundedCornerShape(16.dp)
        },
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
