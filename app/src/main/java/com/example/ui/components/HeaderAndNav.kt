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
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.28f),
                                        GoldAccent.copy(alpha = 0.22f),
                                        Color.White.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .border(1.2.dp, Color.White.copy(alpha = 0.62f), RoundedCornerShape(15.dp))
                    ) {
                        Text(
                            text = "ح",
                            color = Color.White,
                            fontFamily = AlexandriaDisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 27.sp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 5.dp)
                                .width(17.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(GoldAccent)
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
    modifier: Modifier = Modifier
) {
    if (familyEntryOnlyMode) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            tonalElevation = 2.dp,
            shadowElevation = 7.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                NavPrimaryItem(
                    tab = MainNavTab.EXPENSES,
                    selected = selectedTab == MainNavTab.EXPENSES,
                    modifier = Modifier.weight(1f),
                    iconStyle = iconStyle,
                    language = language,
                    onClick = { onSelectTab(MainNavTab.EXPENSES) }
                )
            }
        }
        return
    }

    // خمسة أزرار: الخزينة، الخياطة، الرئيسية، المعاملات، الإعدادات.
    // التقارير داخل الإعدادات، والمصاريف والديون داخل المعاملات.
    val visibleTabs = listOf(
        MainNavTab.TREASURY,
        MainNavTab.SEWING,
        MainNavTab.HOME,
        MainNavTab.EXPENSES,
        MainNavTab.TOOLS
    )

    val dark = MaterialTheme.colorScheme.background.red < 0.08f
    Surface(
        color = if (dark) GlassSurfaceDark else GlassSurfaceLight,
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, if (dark) GlassBorderDark else GlassBorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleTabs.forEach { tab ->
                val isSelected = selectedTab == tab ||
                    (tab == MainNavTab.TREASURY && selectedTab == MainNavTab.BUDGET) ||
                    (tab == MainNavTab.TOOLS && selectedTab == MainNavTab.REPORTS)
                NavPrimaryItem(
                    tab = tab,
                    selected = isSelected,
                    modifier = Modifier.weight(if (tab == MainNavTab.HOME) 1.12f else 1f),
                    compact = tab == MainNavTab.HOME,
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
    val isHome = tab == MainNavTab.HOME
    val shape = RoundedCornerShape(if (isHome) 20.dp else 16.dp)
    val accent = navAccent(tab)
    val itemColor = when {
        selected -> accent
        isHome -> accent.copy(alpha = 0.09f)
        else -> Color.Transparent
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(if (isHome) 68.dp else 60.dp).testTag("nav_tab_${tab.route}"),
        shape = shape,
        color = itemColor,
        tonalElevation = if (selected) 2.dp else 0.dp,
        shadowElevation = if (selected) 5.dp else 0.dp,
        border = if (selected || isHome) BorderStroke(
            1.dp,
            accent.copy(alpha = if (selected) 0.52f else 0.28f)
        ) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tabIcon(tab, selected, iconStyle),
                contentDescription = bottomNavLabel(tab, language),
                tint = if (selected) Color.White else accent.copy(alpha = 0.88f),
                modifier = Modifier.size(if (isHome) 27.dp else 22.dp)
            )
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
