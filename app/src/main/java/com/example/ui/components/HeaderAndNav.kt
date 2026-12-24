package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import coil.compose.AsyncImage
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
    modifier: Modifier = Modifier,
    currentYM: String = DateUtils.currentYM(),
    alertCount: Int = 0,
    onOpenSearch: (() -> Unit)? = null
) {
    val lightMode = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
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
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = DateUtils.formatYM(currentYM),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "حساباتي",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenSearch != null) {
                        HeaderPillAction(
                            icon = Icons.Outlined.Search,
                            contentDescription = "بحث شامل",
                            testTag = "header_search_button",
                            highlighted = false,
                            lightMode = lightMode,
                            onClick = onOpenSearch
                        )
                    }
                    HeaderPillAction(
                        icon = if (privacyMode) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (privacyMode) "إظهار المبالغ" else "إخفاء المبالغ",
                        testTag = "header_privacy_toggle_button",
                        highlighted = privacyMode,
                        lightMode = lightMode,
                        onClick = onTogglePrivacy
                    )
                    HeaderPillAction(
                        icon = if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (darkMode) "التبديل إلى الوضع النهاري" else "التبديل إلى الوضع الليلي",
                        testTag = "header_theme_toggle_button",
                        highlighted = false,
                        lightMode = lightMode,
                        onClick = onToggleDarkMode
                    )
                    Box {
                        HeaderPillAction(
                            icon = Icons.Outlined.NotificationsNone,
                            contentDescription = "الإشعارات",
                            testTag = "header_notifications_button",
                            highlighted = alertCount > 0,
                            lightMode = lightMode,
                            onClick = onOpenNotifications
                        )
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                        }
                    }
                    HeaderPillAction(
                        icon = Icons.Outlined.AccountCircle,
                        contentDescription = "الملف الشخصي والإعدادات",
                        testTag = "header_profile_button",
                        highlighted = false,
                        lightMode = lightMode,
                        onClick = onOpenProfile
                    )
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = if (lightMode) 0.55f else 0.45f),
                thickness = 0.8.dp
            )
        }
    }
}

@Composable
private fun HeaderPillAction(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    highlighted: Boolean,
    lightMode: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        highlighted -> MaterialTheme.colorScheme.primaryContainer
        lightMode -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val border = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)
    }
    val tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
        label = "header_action_press"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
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
    val treasuryLabel = when (language) {
        "fr" -> "Trésorerie"
        "en" -> "Treasury"
        else -> "الخزينة"
    }
    val budgetLabel = when (language) {
        "fr" -> "Budget & épargne"
        "en" -> "Budget & savings"
        else -> "الميزانية والادخار"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FinanceAreaPill(
                label = treasuryLabel,
                icon = Icons.Rounded.AccountBalanceWallet,
                selected = !selectedBudget,
                onClick = onSelectTreasury,
                modifier = Modifier.weight(1f).testTag("finance_area_treasury")
            )
            FinanceAreaPill(
                label = budgetLabel,
                icon = Icons.Rounded.Savings,
                selected = selectedBudget,
                onClick = onSelectBudget,
                modifier = Modifier.weight(1f).testTag("finance_area_budget")
            )
        }
    }
}

@Composable
private fun FinanceAreaPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "finance_area_icon_scale"
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 42.dp)
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing)),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(17.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
        listOf(MainNavTab.HOME, MainNavTab.EXPENSES, MainNavTab.SEWING, MainNavTab.REPORTS, MainNavTab.TOOLS)
    }
    val scheme = MaterialTheme.colorScheme
    val lightNav = scheme.background.luminance() > 0.5f
    val dockColor = scheme.surface.copy(alpha = 0.97f)
    val dockBorder = scheme.outlineVariant.copy(alpha = 0.8f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = dockColor,
        contentColor = scheme.onSurface,
        shape = RoundedCornerShape(30.dp),
        tonalElevation = 2.dp,
        shadowElevation = if (lightNav) 16.dp else 10.dp,
        border = BorderStroke(1.dp, dockBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (familyEntryOnlyMode) {
                NavPrimaryItem(
                    tab = MainNavTab.EXPENSES,
                    selected = true,
                    iconStyle = iconStyle,
                    language = language,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(MainNavTab.EXPENSES) }
                )
            } else {
                Row(
                    modifier = Modifier.weight(2f),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTabs.take(2).forEach { tab ->
                        val selected = selectedTab == tab ||
                            (tab == MainNavTab.EXPENSES && selectedTab in listOf(MainNavTab.TREASURY, MainNavTab.DEBTS, MainNavTab.BUDGET))
                        NavPrimaryItem(
                            tab = tab,
                            selected = selected,
                            iconStyle = iconStyle,
                            language = language,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectTab(tab) }
                        )
                    }
                }

                val quickAddInteraction = remember { MutableInteractionSource() }
                val quickAddPressed by quickAddInteraction.collectIsPressedAsState()
                val quickAddScale by animateFloatAsState(
                    targetValue = if (quickAddPressed) 0.90f else 1f,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                    label = "royal_quick_add_press"
                )
                Surface(
                    onClick = onQuickAdd,
                    interactionSource = quickAddInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .height(66.dp)
                        .testTag("nav_quick_add_button"),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier
                                .size(56.dp)
                                .offset(y = (-5).dp)
                                .graphicsLayer {
                                    scaleX = quickAddScale
                                    scaleY = quickAddScale
                                },
                            shape = CircleShape,
                            color = scheme.secondary,
                            contentColor = scheme.onSecondary,
                            shadowElevation = 9.dp,
                            border = BorderStroke(2.dp, scheme.tertiary)
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    Brush.linearGradient(
                                        listOf(scheme.secondary, scheme.primary, scheme.tertiary)
                                    )
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (language == "en") "Add" else if (language == "fr") "Ajouter" else "إضافة",
                                    modifier = Modifier.size(30.dp),
                                    tint = scheme.onSecondary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.weight(2f),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTabs.drop(2).forEach { tab ->
                        val selected = selectedTab == tab ||
                            (tab == MainNavTab.EXPENSES && selectedTab in listOf(MainNavTab.TREASURY, MainNavTab.DEBTS, MainNavTab.BUDGET))
                        NavPrimaryItem(
                            tab = tab,
                            selected = selected,
                            iconStyle = iconStyle,
                            language = language,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectTab(tab) }
                        )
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
    iconStyle: String,
    language: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val label = bottomNavLabel(tab, language)
    val accent = when (tab) {
        MainNavTab.HOME -> MaterialTheme.colorScheme.primary
        MainNavTab.TREASURY -> MaterialTheme.colorScheme.secondary
        MainNavTab.EXPENSES -> MaterialTheme.colorScheme.error
        MainNavTab.SEWING -> MaterialTheme.colorScheme.tertiary
        MainNavTab.REPORTS -> MaterialTheme.colorScheme.primary
        MainNavTab.TOOLS -> MaterialTheme.colorScheme.tertiary
        MainNavTab.DEBTS -> MaterialTheme.colorScheme.error
        MainNavTab.BUDGET -> MaterialTheme.colorScheme.secondary
    }
    val icon = tabIcon(tab, selected, iconStyle)
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "royal_nav_icon_scale"
    )
    val iconLift by animateDpAsState(
        targetValue = if (selected) (-2).dp else 0.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "royal_nav_icon_lift"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 16.dp else 4.dp,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "royal_nav_indicator_width"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0.28f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "royal_nav_indicator_alpha"
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
            .testTag("nav_tab_${tab.route}"),
        shape = RoundedCornerShape(19.dp),
        color = if (selected) accent.copy(alpha = 0.13f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.30f)) else null,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 1.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (selected) 31.dp else 29.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                        translationY = iconLift.toPx()
                    }
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) accent.copy(alpha = 0.18f) else accent.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(if (selected) 21.dp else 20.dp)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .width(indicatorWidth)
                    .height(3.dp)
                    .graphicsLayer { alpha = indicatorAlpha }
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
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
