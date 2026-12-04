package com.example.ui.components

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
    val headerBrush = if (darkMode) {
        Brush.linearGradient(listOf(Color(0xFF061B18), Color(0xFF0B2940), Color(0xFF101A32)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF07543F), Color(0xFF0759B8), Color(0xFF18234B)))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBrush)
    ) {
        // Soft luxury light streaks add depth without expensive blur effects.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 26.dp)
                .size(112.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(Color.White.copy(alpha = 0.035f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 11.dp, bottom = 13.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF43E6B4).copy(alpha = 0.30f), Color.White.copy(alpha = 0.13f))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(17.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ح",
                            color = Color.White,
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 29.sp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp)
                                .width(20.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFFC857))
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "حساباتي",
                            color = Color.White,
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "EMERALD  •  VISION",
                            color = Color(0xFFB7E9D8),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.sp,
                            letterSpacing = 1.4.sp,
                            maxLines = 1
                        )
                    }
                }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.085f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = headerLabel(language, "subtitle"),
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color(0xFFFFD27A), modifier = Modifier.size(14.dp))
                    Text(
                        text = DateUtils.formatYM(currentYM),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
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
                label = { Text(treasuryLabel, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, maxLines = 2, softWrap = true, textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("finance_area_treasury")
            )
            FilterChip(
                selected = selectedBudget,
                onClick = onSelectBudget,
                label = { Text(budgetLabel, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, maxLines = 2, softWrap = true, textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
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
    modifier: Modifier = Modifier,
    onQuickAdd: () -> Unit = {}
) {
    val visibleTabs = if (familyEntryOnlyMode) {
        listOf(MainNavTab.EXPENSES)
    } else {
        listOf(MainNavTab.TREASURY, MainNavTab.SEWING, MainNavTab.HOME, MainNavTab.EXPENSES, MainNavTab.TOOLS)
    }
    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    Surface(
        color = if (dark) Color(0xF20D1C24) else Color(0xF7FFFFFF),
        shape = RoundedCornerShape(27.dp),
        tonalElevation = 0.dp,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, if (dark) Color(0x6657D7B1) else Color(0xFFDDE8E5)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleTabs.forEach { tab ->
                val isSelected = selectedTab == tab ||
                    (tab == MainNavTab.TREASURY && selectedTab == MainNavTab.BUDGET) ||
                    (tab == MainNavTab.TOOLS && selectedTab == MainNavTab.REPORTS)
                NavPrimaryItem(
                    tab = tab,
                    selected = isSelected,
                    modifier = Modifier.weight(1f),
                    compact = tab == MainNavTab.HOME,
                    iconStyle = "modern",
                    language = language,
                    onClick = { onSelectTab(tab) }
                )
                if (tab == MainNavTab.HOME && !familyEntryOnlyMode) {
                    QuickAddNavItem(
                        language = language,
                        modifier = Modifier.weight(0.92f),
                        onClick = onQuickAdd
                    )
                }
            }
        }
    }
}


@Composable
private fun QuickAddNavItem(
    language: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.height(66.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(43.dp).testTag("quick_add_fab"),
            shape = RoundedCornerShape(15.dp),
            color = HotBlue,
            shadowElevation = 9.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = if (language == "en") "Quick add" else if (language == "fr") "Ajouter" else "إضافة سريعة",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = when (language) { "en" -> "Add"; "fr" -> "Ajouter"; else -> "إضافة" },
            color = HotBlue,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            maxLines = 1
        )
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
    val isHome = tab == MainNavTab.HOME
    val accent = navAccent(tab)
    val shape = RoundedCornerShape(if (isHome) 21.dp else 17.dp)
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(if (isHome) 66.dp else 59.dp)
            .testTag("nav_tab_${tab.route}"),
        shape = shape,
        color = when {
            selected -> accent
            isHome -> accent.copy(alpha = 0.10f)
            else -> Color.Transparent
        },
        tonalElevation = 0.dp,
        shadowElevation = if (selected) 8.dp else 0.dp,
        border = when {
            selected -> BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
            isHome -> BorderStroke(1.dp, accent.copy(alpha = 0.24f))
            else -> null
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (isHome) 31.dp else 27.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.17f) else accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tabIcon(tab, selected, iconStyle),
                    contentDescription = bottomNavLabel(tab, language),
                    tint = if (selected) Color.White else accent,
                    modifier = Modifier.size(if (isHome) 21.dp else 19.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = bottomNavLabel(tab, language),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected || isHome) FontWeight.Bold else FontWeight.Medium,
                fontSize = if (isHome) 10.sp else 9.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun navAccent(tab: MainNavTab): Color = when (tab) {
    MainNavTab.HOME -> EmeraldMain
    MainNavTab.TREASURY -> EmeraldBright
    MainNavTab.SEWING -> VividViolet
    MainNavTab.EXPENSES, MainNavTab.DEBTS -> HotBlue
    MainNavTab.BUDGET -> VividTeal
    MainNavTab.REPORTS -> VividGold
    MainNavTab.TOOLS -> Color(0xFF64748B)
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
        MainNavTab.EXPENSES, MainNavTab.DEBTS -> if (useRounded) Icons.Rounded.SwapHoriz else Icons.Outlined.SwapHoriz
        MainNavTab.BUDGET -> if (useRounded) Icons.Rounded.Savings else Icons.Outlined.Savings
        MainNavTab.SEWING -> if (useRounded) Icons.Rounded.ContentCut else Icons.Outlined.ContentCut
        MainNavTab.REPORTS -> if (useRounded) Icons.Rounded.BarChart else Icons.Outlined.BarChart
        MainNavTab.TOOLS -> if (useRounded) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
}




private fun bottomNavLabel(tab: MainNavTab, language: String): String {
    if (tab == MainNavTab.EXPENSES || tab == MainNavTab.DEBTS) {
        return when (language) {
            "en" -> "Transactions"
            "fr" -> "Opérations"
            else -> "المعاملات"
        }
    }
    return when (tab) {
        MainNavTab.HOME -> when (language) { "en" -> "Home"; "fr" -> "Accueil"; else -> "الرئيسية" }
        MainNavTab.TREASURY -> when (language) { "en" -> "Treasury"; "fr" -> "Trésorerie"; else -> "الخزينة" }
        MainNavTab.SEWING -> when (language) { "en" -> "Sewing"; "fr" -> "Couture"; else -> "الخياطة" }
        MainNavTab.TOOLS -> when (language) { "en" -> "Settings"; "fr" -> "Paramètres"; else -> "الإعدادات" }
        MainNavTab.BUDGET -> when (language) { "en" -> "Budget"; "fr" -> "Budget"; else -> "الميزانية" }
        MainNavTab.REPORTS -> when (language) { "en" -> "Reports"; "fr" -> "Rapports"; else -> "التقارير" }
        MainNavTab.EXPENSES, MainNavTab.DEBTS -> when (language) {
            "en" -> "Transactions"; "fr" -> "Opérations"; else -> "المعاملات"
        }
    }
}
