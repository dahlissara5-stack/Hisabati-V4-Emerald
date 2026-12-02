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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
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
    themeStyle: String = "emerald",
    language: String = "ar",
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
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Right (Start in RTL): "ص" emblem + Brand Title + Subtitle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(15.dp))
                    ) {
                        Text(
                            text = "ح",
                            color = GoldAccent,
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 27.sp
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "حساباتي",
                            color = Color.White,
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${headerLabel(language, "subtitle")} • ${DateUtils.formatYM(currentYM)}",
                            color = Color.White.copy(alpha = 0.90f),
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
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HeaderActionButton(
                        icon = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = headerLabel(language, if (darkMode) "light_mode" else "dark_mode"),
                        testTag = "header_dark_mode_button",
                        isActive = darkMode,
                        onClick = onToggleDarkMode
                    )
                    HeaderActionButton(
                        icon = if (privacyMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = headerLabel(language, "privacy"),
                        testTag = "header_privacy_button",
                        isActive = privacyMode,
                        onClick = onTogglePrivacy
                    )
                    HeaderActionButton(
                        icon = Icons.Rounded.Mic,
                        contentDescription = headerLabel(language, "voice"),
                        testTag = "header_voice_button",
                        isActive = false,
                        onClick = onOpenVoice
                    )
                    HeaderActionButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = headerLabel(language, "search"),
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


private fun headerLabel(language: String, key: String): String {
    return when (language) {
        "fr" -> when (key) {
            "subtitle" -> "Gestion financière intelligente"
            "light_mode" -> "Mode clair"
            "dark_mode" -> "Mode sombre"
            "privacy" -> "Masquer ou afficher les soldes"
            "voice" -> "Saisie vocale rapide"
            "search" -> "Recherche globale"
            else -> key
        }
        "en" -> when (key) {
            "subtitle" -> "Smart financial management"
            "light_mode" -> "Light mode"
            "dark_mode" -> "Dark mode"
            "privacy" -> "Hide or show balances"
            "voice" -> "Quick voice entry"
            "search" -> "Global search"
            else -> key
        }
        else -> when (key) {
            "subtitle" -> "إدارة مالية ذكية"
            "light_mode" -> "الوضع النهاري"
            "dark_mode" -> "الوضع الليلي"
            "privacy" -> "إخفاء أو إظهار الأرصدة"
            "voice" -> "تسجيل سريع بالصوت"
            "search" -> "بحث شامل"
            else -> key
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
            .background(Color.White.copy(alpha = if (isActive) 0.24f else 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) GoldBadgeBg else Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}


@Composable
fun FinanceAreaSwitcher(
    selectedBudget: Boolean,
    onSelectTreasury: () -> Unit,
    onSelectBudget: () -> Unit,
    language: String = "ar"
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val treasuryLabel = when (language) {
                "fr" -> "Trésorerie"
                "en" -> "Treasury"
                else -> "الخزينة"
            }
            val budgetLabel = when (language) {
                "fr" -> "Budget & épargne"
                "en" -> "Budget & savings"
                else -> "تنظيم الميزانية والادخار"
            }
            FilterChip(
                selected = !selectedBudget,
                onClick = onSelectTreasury,
                label = { Text(treasuryLabel, maxLines = 1) },
                leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("finance_area_treasury")
            )
            FilterChip(
                selected = selectedBudget,
                onClick = onSelectBudget,
                label = { Text(budgetLabel, maxLines = 1) },
                leadingIcon = { Icon(Icons.Rounded.Savings, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("finance_area_budget")
            )
        }
    }
}

@Composable
fun SandooqiBottomNav(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    familyEntryOnlyMode: Boolean,
    iconStyle: String = "dynamic",
    language: String = "ar",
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
            MainNavTab.TOOLS
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(
            alpha = if (MaterialTheme.colorScheme.background.red < 0.08f) 0.90f else 0.94f
        ),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
        tonalElevation = 3.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.82f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            allTabs.forEach { tab ->
                NavPrimaryItem(
                    tab = tab,
                    selected = selectedTab == tab || (tab == MainNavTab.TREASURY && selectedTab == MainNavTab.BUDGET),
                    modifier = Modifier.width(84.dp),
                    compact = false,
                    iconStyle = iconStyle,
                    language = language,
                    onClick = { onSelectTab(tab) }
                )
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
    language: String = "ar",
    onClick: () -> Unit
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "nav_tint_${tab.route}"
    )
    val itemShape = RoundedCornerShape(16.dp)
    val itemModifier = modifier
        .height(if (compact) 42.dp else 64.dp)
        .animateContentSize(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
        .clip(itemShape)
        .background(
            if (selected) MaterialTheme.colorScheme.primary.copy(
                alpha = if (MaterialTheme.colorScheme.background.red < 0.08f) 0.24f else 0.11f
            ) else Color.Transparent
        )
        .clickable(onClick = onClick)
        .padding(horizontal = if (compact) 5.dp else 2.dp, vertical = 3.dp)
        .testTag("nav_tab_${tab.route}")
    if (compact) {
        Row(
            modifier = itemModifier,
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(27.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            ) {
                Icon(
                    imageVector = tabIcon(tab, selected, iconStyle),
                    contentDescription = tab.label,
                    tint = if (selected) Color.White else tintColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = navLabel(tab, language),
                color = tintColor,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Column(
            modifier = itemModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (selected) 34.dp else 29.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            ) {
                Icon(
                    imageVector = tabIcon(tab, selected, iconStyle),
                    contentDescription = tab.label,
                    tint = if (selected) Color.White else tintColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = navLabel(tab, language),
                color = tintColor,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


private fun navLabel(tab: MainNavTab, language: String): String {
    return when (language) {
        "fr" -> when (tab) {
            MainNavTab.HOME -> "Accueil"
            MainNavTab.TREASURY -> "Trésorerie & budget"
            MainNavTab.SEWING -> "Couture"
            MainNavTab.REPORTS -> "Rapports"
            MainNavTab.EXPENSES -> "Dépenses"
            MainNavTab.DEBTS -> "Dettes"
            MainNavTab.BUDGET -> "Budget"
            MainNavTab.TOOLS -> "Outils"
        }
        "en" -> when (tab) {
            MainNavTab.HOME -> "Home"
            MainNavTab.TREASURY -> "Treasury & budget"
            MainNavTab.SEWING -> "Sewing"
            MainNavTab.REPORTS -> "Reports"
            MainNavTab.EXPENSES -> "Expenses"
            MainNavTab.DEBTS -> "Debts"
            MainNavTab.BUDGET -> "Budget"
            MainNavTab.TOOLS -> "Tools"
        }
        else -> when (tab) {
            MainNavTab.HOME -> "الرئيسية"
            MainNavTab.TREASURY -> "الخزينة والميزانية"
            MainNavTab.SEWING -> "الخياطة"
            MainNavTab.REPORTS -> "التقارير"
            MainNavTab.EXPENSES -> "المصاريف"
            MainNavTab.DEBTS -> "الديون"
            MainNavTab.BUDGET -> "الميزانية"
            MainNavTab.TOOLS -> "الأدوات"
        }
    }
}

private fun navAccent(tab: MainNavTab): Color = EmeraldMain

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


