package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Right (Start in RTL): "ص" emblem + Brand Title + Subtitle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(9.dp, RoundedCornerShape(16.dp), clip = false)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(Color(0xFFFFE7A3), Color(0xFFD7A7FF), Color(0xFF8CB8FF))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                    ) {
                        DimensionalGlyph(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "حساباتي",
                            tint = Color(0xFF35105F),
                            modifier = Modifier.size(29.dp)
                        )
                    }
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
            .size(40.dp)
            .shadow(5.dp, RoundedCornerShape(13.dp), clip = false)
            .clip(RoundedCornerShape(13.dp))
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
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SandooqiBottomNav(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    familyEntryOnlyMode: Boolean,
    modifier: Modifier = Modifier
) {
    var moreExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val moreTabs = listOf(MainNavTab.EXPENSES, MainNavTab.DEBTS, MainNavTab.BUDGET, MainNavTab.TOOLS)
    val primaryTabs = if (familyEntryOnlyMode) {
        listOf(MainNavTab.EXPENSES)
    } else {
        listOf(MainNavTab.HOME, MainNavTab.TREASURY, MainNavTab.SEWING, MainNavTab.REPORTS)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 4.dp,
        shadowElevation = 11.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 9.dp, vertical = 9.dp),
            horizontalArrangement = if (familyEntryOnlyMode) Arrangement.Center else Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            primaryTabs.forEach { tab ->
                NavPrimaryItem(
                    tab = tab,
                    selected = selectedTab == tab,
                    modifier = if (familyEntryOnlyMode) Modifier.width(112.dp) else Modifier.weight(1f),
                    onClick = { onSelectTab(tab) }
                )
            }

            if (!familyEntryOnlyMode) {
                Box(modifier = Modifier.weight(1f)) {
                    NavMoreItem(
                        selected = selectedTab in moreTabs,
                        expanded = moreExpanded,
                        onClick = { moreExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = moreExpanded,
                        onDismissRequest = { moreExpanded = false }
                    ) {
                        moreTabs.forEach { tab ->
                            DropdownMenuItem(
                                text = { Text(tab.label) },
                                leadingIcon = {
                                    Icon(imageVector = tabIcon(tab, true), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                onClick = {
                                    moreExpanded = false
                                    onSelectTab(tab)
                                }
                            )
                        }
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
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "nav_bg_${tab.route}"
    )
    val tintColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "nav_tint_${tab.route}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 68.dp)
            .shadow(
                elevation = if (selected) 4.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                clip = false
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF7028D9), Color(0xFF1264FF))
                ) else androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(bgColor, bgColor.copy(alpha = 0.86f))
                )
            )
            .border(
                width = if (selected) 1.dp else 0.6.dp,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 3.dp)
            .testTag("nav_tab_${tab.route}")
    ) {
        Box(
            modifier = Modifier
                .size(if (selected) 36.dp else 32.dp)
                .shadow(if (selected) 7.dp else 2.dp, RoundedCornerShape(12.dp), clip = false)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        if (selected) listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.76f))
                        else listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            DimensionalGlyph(
                icon = tabIcon(tab, selected),
                contentDescription = tab.label,
                tint = if (selected) Color.White else tintColor,
                modifier = Modifier.size(if (selected) 22.dp else 20.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = when (tab) {
                MainNavTab.TREASURY -> "الصندوق"
                MainNavTab.SEWING -> "الطلبيات"
                else -> tab.label
            },
            color = if (selected) Color.White else tintColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NavMoreItem(
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected || expanded) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "nav_bg_more"
    )
    val tintColor by animateColorAsState(
        targetValue = if (selected || expanded) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "nav_tint_more"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 64.dp)
            .shadow(
                elevation = if (selected || expanded) 7.dp else 2.dp,
                shape = RoundedCornerShape(18.dp),
                clip = false
            )
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(
                width = if (selected || expanded) 1.dp else 0.6.dp,
                color = if (selected || expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 3.dp)
            .testTag("nav_more_button")
    ) {
        Box(
            modifier = Modifier.size(34.dp).shadow(5.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(VividViolet, VividBlue))),
            contentAlignment = Alignment.Center
        ) {
            DimensionalGlyph(Icons.Rounded.GridView, "المزيد", Color.White, Modifier.size(22.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "المزيد",
            color = tintColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected || expanded) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

private fun tabIcon(tab: MainNavTab, selected: Boolean): ImageVector = when (tab) {
    MainNavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    MainNavTab.TREASURY -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    MainNavTab.EXPENSES -> if (selected) Icons.Rounded.ShoppingBasket else Icons.Outlined.ShoppingBasket
    MainNavTab.DEBTS -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
    MainNavTab.BUDGET -> if (selected) Icons.Rounded.Savings else Icons.Outlined.Savings
    MainNavTab.SEWING -> if (selected) Icons.Rounded.ContentCut else Icons.Outlined.ContentCut
    MainNavTab.REPORTS -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
    MainNavTab.TOOLS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}


