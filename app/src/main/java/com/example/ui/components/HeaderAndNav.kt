package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import coil.compose.AsyncImage
import java.io.File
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
    privacyMode: Boolean,
    onTogglePrivacy: () -> Unit,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    profilePhotoPath: String? = null,
    onPickProfilePhoto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("مرحباً، إدارة الأعمال", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text("ملخص اليوم", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(
                            BorderStroke(
                                2.dp,
                                Brush.linearGradient(listOf(EmeraldMain, HotBlue, VividTeal))
                            ),
                            CircleShape
                        )
                        .clickable(onClick = onPickProfilePhoto)
                        .testTag("header_profile_photo_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profilePhotoPath.isNullOrBlank() && File(profilePhotoPath).exists()) {
                        AsyncImage(
                            model = File(profilePhotoPath),
                            contentDescription = "الصورة الشخصية",
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AddAPhoto,
                            contentDescription = "اختيار صورة شخصية",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onTogglePrivacy,
                    modifier = Modifier.testTag("header_privacy_toggle_button")
                ) {
                    Icon(
                        imageVector = if (privacyMode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (privacyMode) "إظهار المبالغ" else "إخفاء المبالغ",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("header_theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (darkMode) "التبديل إلى الوضع النهاري" else "التبديل إلى الوضع الليلي",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("header_notifications_button")) {
                    Icon(Icons.Outlined.NotificationsNone, contentDescription = "الإشعارات", tint = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = onOpenProfile, modifier = Modifier.testTag("header_profile_button")) {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = "الملف الشخصي والإعدادات", tint = MaterialTheme.colorScheme.onSurface)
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
            modifier = Modifier.size(15.dp)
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
) {
    val visibleTabs = if (familyEntryOnlyMode) {
        listOf(MainNavTab.EXPENSES)
    } else {
        listOf(MainNavTab.HOME, MainNavTab.EXPENSES, MainNavTab.SEWING, MainNavTab.REPORTS, MainNavTab.TOOLS)
    }
    val lightNavigation = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val navAccent = MaterialTheme.colorScheme.primary
    Surface(
        color = if (lightNavigation) Color.White.copy(alpha = 0.98f) else DarkSurface.copy(alpha = 0.98f),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = if (lightNavigation) 1.dp else 2.dp,
        shadowElevation = if (lightNavigation) 5.dp else 4.dp,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    navAccent.copy(alpha = if (lightNavigation) 0.30f else 0.48f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f)
                )
            )
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                 .padding(horizontal = 5.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleTabs.forEach { tab ->
                val isSelected = selectedTab == tab ||
                    (tab == MainNavTab.EXPENSES && selectedTab in listOf(MainNavTab.TREASURY, MainNavTab.DEBTS, MainNavTab.BUDGET))
                NavPrimaryItem(
                    tab = tab,
                    selected = isSelected,
                    modifier = Modifier.weight(1f),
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
    val accent = navAccent(tab)
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant
    val shape = RoundedCornerShape(if (isHome) 17.dp else 14.dp)
    val glowElevation by animateDpAsState(
        targetValue = if (selected) 4.dp else 0.dp,
        animationSpec = tween(durationMillis = 260),
        label = "nav_selected_glow"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 16.dp else 0.dp,
        animationSpec = tween(durationMillis = 280),
        label = "nav_selected_indicator"
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .shadow(
                elevation = glowElevation,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.22f),
                spotColor = accent.copy(alpha = 0.28f)
            )
            .height(40.dp)
            .testTag("nav_tab_${tab.route}"),
        shape = shape,
        color = when {
            selected -> accent.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = when {
            selected -> BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            else -> null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    if (selected) Brush.linearGradient(
                        listOf(accent, accent.copy(red = (accent.red * 0.72f).coerceIn(0f, 1f), green = (accent.green * 0.72f).coerceIn(0f, 1f), blue = (accent.blue * 0.82f).coerceIn(0f, 1f)))
                    ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                )
                .padding(horizontal = 2.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (isHome) 22.dp else 20.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .shadow(
                        elevation = if (selected) 5.dp else 0.dp,
                        shape = androidx.compose.foundation.shape.CircleShape,
                        ambientColor = accent.copy(alpha = 0.26f),
                        spotColor = accent.copy(alpha = 0.34f)
                    )
                    .background(
                        if (selected) Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.12f))
                        ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .border(if (selected) 1.dp else 0.dp, if (selected) Color.White.copy(alpha = 0.42f) else Color.Transparent, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tabIcon(tab, selected, iconStyle),
                    contentDescription = bottomNavLabel(tab, language),
                    tint = if (selected) Color.White else inactiveTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = bottomNavLabel(tab, language),
                color = if (selected) Color.White else inactiveTint,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 8.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Box(
                Modifier
                    .width(indicatorWidth)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = if (selected) 0.96f else 0f))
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
    MainNavTab.TOOLS -> VividCoral
}

private fun tabIcon(tab: MainNavTab, selected: Boolean, iconStyle: String): ImageVector {
    if (iconStyle == "modern") {
        return when (tab) {
            MainNavTab.HOME -> Icons.Rounded.Dashboard
            MainNavTab.TREASURY -> Icons.Rounded.AccountBalance
            MainNavTab.SEWING -> Icons.Rounded.ContentCut
            MainNavTab.REPORTS -> Icons.Rounded.Insights
            MainNavTab.EXPENSES -> Icons.Rounded.CreditCard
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
        MainNavTab.EXPENSES, MainNavTab.DEBTS -> if (useRounded) Icons.Rounded.CreditCard else Icons.Outlined.CreditCard
        MainNavTab.BUDGET -> if (useRounded) Icons.Rounded.Savings else Icons.Outlined.Savings
        MainNavTab.SEWING -> if (useRounded) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
        MainNavTab.REPORTS -> if (useRounded) Icons.Rounded.BarChart else Icons.Outlined.BarChart
        MainNavTab.TOOLS -> if (useRounded) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
}




private fun bottomNavLabel(tab: MainNavTab, language: String): String {
    if (tab == MainNavTab.EXPENSES) {
        return when (language) {
            "en" -> "Finance"
            "fr" -> "Finance"
            else -> "المالية"
        }
    }
    return when (tab) {
        MainNavTab.HOME -> when (language) { "en" -> "Home"; "fr" -> "Accueil"; else -> "الرئيسية" }
        MainNavTab.TREASURY -> when (language) { "en" -> "Finance"; "fr" -> "Finance"; else -> "المالية" }
        MainNavTab.SEWING -> when (language) { "en" -> "Orders"; "fr" -> "Commandes"; else -> "الطلبات" }
        MainNavTab.TOOLS -> when (language) { "en" -> "Settings"; "fr" -> "Paramètres"; else -> "الإعدادات" }
        MainNavTab.BUDGET -> when (language) { "en" -> "Budget"; "fr" -> "Budget"; else -> "الميزانية" }
        MainNavTab.REPORTS -> when (language) { "en" -> "Reports"; "fr" -> "Rapports"; else -> "التقارير" }
        MainNavTab.EXPENSES, MainNavTab.DEBTS -> when (language) {
            "en" -> "Transactions"; "fr" -> "Opérations"; else -> "المعاملات"
        }
    }
}
