package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.82f),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(25.dp)
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    val edge = if (dark) Color(0xFF29464A) else Color(0xFFE4DED2)
    Surface(
        shape = cardShape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = if (dark) 15.dp else 11.dp,
        border = BorderStroke(1.dp, if (dark) Color(0xFF42665F) else borderColor.copy(alpha = 0.88f)),
        modifier = modifier.fillMaxWidth().padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (dark) listOf(
                            Color.White.copy(alpha = 0.09f), containerColor.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.12f)
                        ) else listOf(
                            Color.White.copy(alpha = 0.74f), containerColor.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.035f)
                        )
                    )
                )
        ) {
            // Fine bevels and restrained reflections create a tactile crafted finish.
            Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(if (dark) Color.White.copy(alpha = 0.22f) else Color.White)
            )
            Box(
                Modifier.align(Alignment.TopStart).width(3.dp).fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (dark) Color(0xFF62DDB4).copy(alpha = 0.72f) else Color(0xFF159C76).copy(alpha = 0.52f),
                                edge.copy(alpha = 0.08f)
                            )
                        )
                    )
            )
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 1.dp)
                    .width(76.dp).height(34.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = if (dark) 0.075f else 0.62f), Color.Transparent)
                        ),
                        RoundedCornerShape(topEnd = 24.dp, bottomStart = 28.dp)
                    )
            )
            Column(
                modifier = Modifier.fillMaxWidth().animateContentSize(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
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
    action: (@Composable () -> Unit)? = null
) {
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
                    modifier = Modifier.size(44.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AlexandriaDisplayFontFamily,
                        shadow = Shadow(
                            color = accent.copy(alpha = if (MaterialTheme.colorScheme.background.red < 0.08f) 0.42f else 0.28f),
                            offset = Offset(1.2f, 1.8f),
                            blurRadius = 2.2f
                        )
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    softWrap = true
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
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
    val bannerBrush = Brush.linearGradient(
        colors = if (dark) {
            listOf(Color(0xFF071B19), Color(0xFF0B3440), Color(0xFF142344))
        } else {
            listOf(Color(0xFF07513D), Color(0xFF0756A8), Color(0xFF18244A))
        }
    )
    Surface(
        shape = RoundedCornerShape(25.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 13.dp,
        border = BorderStroke(1.dp, if (dark) Color(0x6657D7B1) else Color(0x6653A98C)),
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
                                listOf(Color(0xFFFFD783).copy(alpha = 0.28f), Color.White.copy(alpha = 0.10f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(19.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = Color(0xFFFFD783), modifier = Modifier.size(30.dp))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        color = Color(0xFFC6E5DA),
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
    val shape = RoundedCornerShape(25.dp)
    Surface(
        shape = shape,
        color = if (dark) Color(0xFF102725) else Color(0xFF173B3A),
        shadowElevation = 15.dp,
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
    // Jewel-style emblem: deep lower edge, luminous face and a raised two-layer symbol.
    val shape = RoundedCornerShape(15.dp)
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    Box(
        modifier = modifier
            .shadow(if (dark) 6.dp else 5.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (dark) listOf(
                        tint.copy(alpha = 0.48f),
                        tint.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.surface
                    ) else listOf(
                        tint.copy(alpha = 0.34f),
                        tint.copy(alpha = 0.14f),
                        Color.White
                    )
                )
            )
            .border(
                width = 1.2.dp,
                color = if (dark) tint.copy(alpha = 0.62f) else tint.copy(alpha = 0.42f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.66f)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = if (dark) 0.56f else 0.78f))
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.Black.copy(alpha = if (dark) 0.34f else 0.20f),
            modifier = Modifier
                .offset(x = 1.dp, y = 2.dp)
                .size(30.dp)
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .offset(x = (-0.5).dp, y = (-0.5).dp)
                .size(29.dp)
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
    Text(
        text = MoneyFormat.formatDzd(cents, privacyMode),
        color = color,
        style = style.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.ExtraBold,
        maxLines = 2,
        softWrap = true,
        modifier = modifier
    )
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.82f)),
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
            } else {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(accentColor.copy(alpha = 0.72f), accentColor, accentColor.copy(alpha = 0.82f))
                            )
                        )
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
fun EmptyStateCard(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    SandooqiCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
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
