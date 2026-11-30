package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainNavTab

@Composable
fun SandooqiTopHeader(
    currentYM: String,
    darkMode: Boolean,
    privacyMode: Boolean,
    themeStyle: String = "violet",
    onToggleDarkMode: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headerBrush = SandooqiPalettes.headerBrush(themeStyle, darkMode)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBrush)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Right (Start in RTL): "ص" emblem + Brand Title + Subtitle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_hisabati_emerald),
                        contentDescription = "شعار حساباتي الرسمي",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(9.dp, RoundedCornerShape(16.dp), clip = false)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "حساباتي",
                            color = Color.White,
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "خزينة ذكية • ${DateUtils.formatYM(currentYM)}",
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Left (End in RTL): Dark Mode, Privacy, Voice, Search
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HeaderActionButton(
                        icon = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (darkMode) "الوضع النهاري" else "الوضع الليلي",
                        testTag = "header_dark_mode_button",
                        isActive = darkMode,
                        onClick = onToggleDarkMode
                    )
                    HeaderActionButton(
                        icon = if (privacyMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "إخفاء المبالغ",
                        testTag = "header_privacy_button",
                        isActive = privacyMode,
                        onClick = onTogglePrivacy
                    )
                    HeaderActionButton(
                        icon = Icons.Rounded.Mic,
                        contentDescription = "إدخال صوتي سريع",
                        testTag = "header_voice_button",
                        isActive = false,
                        onClick = onOpenVoice
                    )
                    HeaderActionButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "بحث شامل",
                        testTag = "header_search_button",
                        isActive = false,
                        onClick = onOpenSearch
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.8.dp)
        }
    }
}

@Composable
private fun HeaderActionButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    if (isActive) listOf(GoldBadgeBg.copy(alpha = 0.42f), Color.White.copy(alpha = 0.18f))
                    else listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) GoldBadgeBg else Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun SandooqiBottomNav(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    familyEntryOnlyMode: Boolean,
    iconStyle: String = "dynamic",
    modifier: Modifier = Modifier
) {
    val allTabs = if (familyEntryOnlyMode) {
        listOf(MainNavTab.EXPENSES)
    } else {
        listOf(
            MainNavTab.HOME,
            MainNavTab.TREASURY,
            MainNavTab.SEWING,
            MainNavTab.REPORTS,
            MainNavTab.EXPENSES,
            MainNavTab.DEBTS,
            MainNavTab.BUDGET,
            MainNavTab.TOOLS
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.99f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        tonalElevation = 2.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            allTabs.chunked(4).forEach { rowTabs ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowTabs.forEach { tab ->
                        NavPrimaryItem(
                            tab = tab,
                            selected = selectedTab == tab,
                            modifier = Modifier.weight(1f),
                            compact = !familyEntryOnlyMode,
                            iconStyle = iconStyle,
                            onClick = { onSelectTab(tab) }
                        )
                    }
                    repeat((4 - rowTabs.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NavPrimaryItem(
    tab: MainNavTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    iconStyle: String = "dynamic",
    onClick: () -> Unit
) {
    val accentColor = navAccent(tab)
    val tintColor by animateColorAsState(
        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "nav_tint_${tab.route}"
    )
    val itemShape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .animateContentSize(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
            .height(if (compact) 56.dp else 64.dp)
            .shadow(if (selected) 5.dp else 0.dp, itemShape, clip = false)
            .clip(itemShape)
            .background(
                brush = if (selected) androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.20f),
                        accentColor.copy(alpha = 0.09f)
                    )
                ) else androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color.Transparent, Color.Transparent)
                ),
                shape = itemShape
            )
            .border(
                width = if (selected) 1.dp else 0.5.dp,
                color = if (selected) accentColor.copy(alpha = 0.48f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                shape = itemShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 1.dp, vertical = if (compact) 3.dp else 5.dp)
            .testTag("nav_tab_${tab.route}")
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 28.dp else 35.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accentColor.copy(alpha = if (selected) 0.19f else 0.075f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tabIcon(tab, selected, iconStyle),
                contentDescription = tab.label,
                tint = tintColor,
                modifier = Modifier.size(if (compact) 20.dp else 23.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = when (tab) {
                MainNavTab.TREASURY -> "الخزينة"
                MainNavTab.SEWING -> "الطلبيات"
                else -> tab.label
            },
            color = tintColor,
            style = MaterialTheme.typography.labelSmall,
            fontSize = if (compact) 10.5.sp else 11.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 16.dp else 4.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(tintColor.copy(alpha = if (selected) 0.95f else 0.24f))
        )
    }
}

private fun navAccent(tab: MainNavTab): Color = when (tab) {
    MainNavTab.HOME -> Color(0xFF087A5B)
    MainNavTab.TREASURY -> HotBlueBright
    MainNavTab.SEWING -> Color(0xFFF08A32)
    MainNavTab.REPORTS -> HotBlue
    MainNavTab.EXPENSES -> Color(0xFFE65B63)
    MainNavTab.DEBTS -> Color(0xFFE0A12E)
    MainNavTab.BUDGET -> Color(0xFF12A879)
    MainNavTab.TOOLS -> Color(0xFF647A70)
}

private fun tabIcon(tab: MainNavTab, selected: Boolean, iconStyle: String): ImageVector {
    if (iconStyle == "modern") {
        return when (tab) {
            MainNavTab.HOME -> Icons.Rounded.Dashboard
            MainNavTab.TREASURY -> Icons.Rounded.AccountBalance
            MainNavTab.SEWING -> Icons.Rounded.ContentCut
            MainNavTab.REPORTS -> Icons.Rounded.Insights
            MainNavTab.EXPENSES -> Icons.Rounded.ShoppingCart
            MainNavTab.DEBTS -> Icons.Rounded.RequestQuote
            MainNavTab.BUDGET -> Icons.Rounded.Savings
            MainNavTab.TOOLS -> Icons.Rounded.Tune
        }
    }
    val useRounded = when (iconStyle) {
        "rounded" -> true
        "outlined" -> false
        else -> selected
    }
    return when (tab) {
        MainNavTab.HOME -> if (useRounded) Icons.Rounded.Home else Icons.Outlined.Home
        MainNavTab.TREASURY -> if (useRounded) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
        MainNavTab.EXPENSES -> if (useRounded) Icons.Rounded.ShoppingBasket else Icons.Outlined.ShoppingBasket
        MainNavTab.DEBTS -> if (useRounded) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
        MainNavTab.BUDGET -> if (useRounded) Icons.Rounded.Savings else Icons.Outlined.Savings
        MainNavTab.SEWING -> if (useRounded) Icons.Rounded.ContentCut else Icons.Outlined.ContentCut
        MainNavTab.REPORTS -> if (useRounded) Icons.Rounded.BarChart else Icons.Outlined.BarChart
        MainNavTab.TOOLS -> if (useRounded) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
}


