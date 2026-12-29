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
import androidx.compose.animation.animateContentSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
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
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(36.dp)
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
            tint = if (isActive) MaterialTheme.colorScheme.tertiary else Color.White,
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
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 42.dp),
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
                modifier = Modifier.size(17.dp)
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
    val themeKey = LocalSandooqiThemeKey.current
    val scheme = MaterialTheme.colorScheme
    val navShape = when (themeKey) {
        "sapphire_cyan" -> RoundedCornerShape(24.dp)
        "royal_silver" -> RoundedCornerShape(18.dp)
        "plum_pink" -> RoundedCornerShape(28.dp)
        "charcoal" -> RoundedCornerShape(12.dp)
        "teal" -> RoundedCornerShape(22.dp)
        "turquoise_coral" -> RoundedCornerShape(30.dp)
        else -> RoundedCornerShape(30.dp)
    }
    val lightNav = scheme.background.luminance() > 0.5f
    val dockColor = when (themeKey) {
        "sapphire_cyan" -> scheme.surface.copy(alpha = 0.96f)
        "royal_silver" -> scheme.surfaceVariant.copy(alpha = 0.88f)
        "plum_pink" -> scheme.surface.copy(alpha = 0.94f)
        "charcoal" -> scheme.surfaceVariant.copy(alpha = 0.96f)
        "teal" -> scheme.surface.copy(alpha = 0.98f)
        "turquoise_coral" -> scheme.surface.copy(alpha = 0.93f)
        else -> scheme.surface.copy(alpha = 0.97f)
    }
    val dockHeight = when (themeKey) {
        "sapphire_cyan" -> 74.dp
        "royal_silver" -> 72.dp
        "plum_pink" -> 78.dp
        "charcoal" -> 70.dp
        "teal" -> 74.dp
        "turquoise_coral" -> 78.dp
        else -> 76.dp
    }
    val dockBorder = when (themeKey) {
        "sapphire_cyan" -> scheme.secondary.copy(alpha = 0.72f)
        "royal_silver" -> scheme.outline.copy(alpha = 0.82f)
        "plum_pink" -> scheme.tertiary.copy(alpha = 0.82f)
        "charcoal" -> scheme.primary.copy(alpha = 0.48f)
        "teal" -> scheme.tertiary.copy(alpha = 0.82f)
        "turquoise_coral" -> scheme.secondary.copy(alpha = 0.76f)
        else -> scheme.tertiary.copy(alpha = 0.82f)
    }
    val quickAddShape = when (themeKey) {
        "sapphire_cyan" -> RoundedCornerShape(18.dp)
        "royal_silver" -> RoundedCornerShape(14.dp)
        "plum_pink" -> RoundedCornerShape(20.dp)
        "charcoal" -> RoundedCornerShape(10.dp)
        "teal" -> RoundedCornerShape(16.dp)
        "turquoise_coral" -> CircleShape
        else -> CircleShape
    }
    val quickAddBrush = when (themeKey) {
        "sapphire_cyan" -> Brush.linearGradient(listOf(scheme.primary, scheme.secondary, scheme.tertiary))
        "royal_silver" -> Brush.linearGradient(listOf(scheme.primary, scheme.secondary, scheme.surfaceVariant))
        "plum_pink" -> Brush.linearGradient(listOf(scheme.primary, scheme.tertiary, scheme.secondary))
        "charcoal" -> Brush.linearGradient(listOf(scheme.surfaceVariant, scheme.primary, scheme.secondary))
        "teal" -> Brush.linearGradient(listOf(scheme.primary, scheme.tertiary, scheme.secondary))
        "turquoise_coral" -> Brush.linearGradient(listOf(scheme.primary, scheme.secondary, scheme.tertiary))
        else -> Brush.linearGradient(listOf(scheme.secondary, scheme.primary, scheme.tertiary))
    }

    Surface(
        modifier = modifier.fillMaxWidth().testTag("nav_bottom_dock"),
        color = dockColor,
        contentColor = scheme.onSurface,
        shape = navShape,
        tonalElevation = if (themeKey == "charcoal") 0.dp else 2.dp,
        shadowElevation = if (lightNav) 16.dp else 10.dp,
        border = BorderStroke(1.dp, dockBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight)
                // Keep the 64dp tab items and 66dp quick-add control inside
                // the compact charcoal dock without vertical overflow.
                .padding(horizontal = 5.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (familyEntryOnlyMode) {
                NavPrimaryItem(
                    tab = MainNavTab.EXPENSES,
                    selected = true,
                    iconStyle = iconStyle,
                    themeKey = themeKey,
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
                            themeKey = themeKey,
                            language = language,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectTab(tab) }
                        )
                    }
                }

                Surface(
                    onClick = onQuickAdd,
                    modifier = Modifier
                        .weight(1f)
                        .height(66.dp)
                        .semantics {
                            contentDescription = if (language == "en") "Add" else if (language == "fr") "Ajouter" else "إضافة"
                            role = Role.Button
                        }
                        .testTag("nav_quick_add_button"),
                    shape = quickAddShape,
                    color = Color.Transparent,
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier
                                .size(56.dp)
                                .offset(y = (-5).dp),
                            shape = quickAddShape,
                            color = scheme.secondary,
                            contentColor = scheme.onSecondary,
                            shadowElevation = 9.dp,
                            border = BorderStroke(2.dp, scheme.tertiary)
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    quickAddBrush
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
                    modifier = Modifier.weight(3f),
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
                            themeKey = themeKey,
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
    themeKey: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val label = bottomNavLabel(tab, language)
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.tertiary
    val icon = tabIcon(tab, selected, iconStyle)
    val itemShape = when (themeKey) {
        "sapphire_cyan" -> RoundedCornerShape(50)
        "royal_silver" -> RoundedCornerShape(12.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        "charcoal" -> RoundedCornerShape(8.dp)
        "teal" -> RoundedCornerShape(16.dp)
        "turquoise_coral" -> CircleShape
        else -> RoundedCornerShape(19.dp)
    }
    val iconShape = when (themeKey) {
        "sapphire_cyan" -> CircleShape
        "royal_silver" -> RoundedCornerShape(8.dp)
        "plum_pink" -> RoundedCornerShape(50)
        "charcoal" -> RoundedCornerShape(6.dp)
        "teal" -> RoundedCornerShape(12.dp)
        "turquoise_coral" -> CircleShape
        else -> RoundedCornerShape(11.dp)
    }
    val selectedFill = when (themeKey) {
        "sapphire_cyan" -> scheme.primary.copy(alpha = 0.15f)
        "royal_silver" -> scheme.surfaceVariant.copy(alpha = 0.92f)
        "plum_pink" -> scheme.tertiary.copy(alpha = 0.13f)
        "charcoal" -> scheme.primary.copy(alpha = 0.12f)
        "teal" -> scheme.tertiary.copy(alpha = 0.16f)
        "turquoise_coral" -> scheme.secondary.copy(alpha = 0.14f)
        else -> accent.copy(alpha = 0.13f)
    }
    val iconFill = when (themeKey) {
        "sapphire_cyan" -> if (selected) scheme.primary else scheme.primary.copy(alpha = 0.10f)
        "royal_silver" -> if (selected) scheme.primary.copy(alpha = 0.16f) else scheme.surfaceVariant
        "plum_pink" -> if (selected) scheme.primary.copy(alpha = 0.22f) else scheme.tertiary.copy(alpha = 0.09f)
        "charcoal" -> if (selected) scheme.primary.copy(alpha = 0.20f) else scheme.surfaceVariant.copy(alpha = 0.72f)
        "teal" -> if (selected) scheme.tertiary.copy(alpha = 0.24f) else scheme.tertiary.copy(alpha = 0.08f)
        "turquoise_coral" -> if (selected) scheme.secondary.copy(alpha = 0.22f) else scheme.secondary.copy(alpha = 0.09f)
        else -> if (selected) accent.copy(alpha = 0.18f) else accent.copy(alpha = 0.09f)
    }
    val iconTint = when (themeKey) {
        "sapphire_cyan" -> if (selected) scheme.onPrimary else scheme.primary
        "royal_silver" -> if (selected) scheme.primary else scheme.onSurfaceVariant
        "plum_pink" -> if (selected) scheme.primary else scheme.tertiary
        "charcoal" -> if (selected) scheme.primary else scheme.onSurfaceVariant
        "teal" -> if (selected) scheme.primary else scheme.tertiary
        "turquoise_coral" -> if (selected) scheme.secondary else scheme.secondary.copy(alpha = 0.88f)
        else -> accent
    }
    val labelTint = if (selected) {
        when (themeKey) {
            "sapphire_cyan" -> scheme.primary
            "royal_silver" -> scheme.primary
            "plum_pink" -> scheme.primary
            "charcoal" -> scheme.primary
            "teal" -> scheme.primary
            "turquoise_coral" -> scheme.secondary
            else -> accent
        }
    } else scheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .semantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
            }
            .testTag("nav_tab_${tab.route}"),
        shape = itemShape,
        color = if (selected) selectedFill else Color.Transparent,
        border = when {
            selected && themeKey == "royal_silver" -> BorderStroke(1.dp, scheme.primary.copy(alpha = 0.42f))
            selected && themeKey == "turquoise_coral" -> BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.45f))
            selected && themeKey == "sapphire_cyan" -> BorderStroke(1.dp, scheme.primary.copy(alpha = 0.24f))
            else -> null
        },
        tonalElevation = 0.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            if (selected && themeKey == "plum_pink") {
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                        .width(22.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(scheme.tertiary)
                )
            }
            if (selected && themeKey == "charcoal") {
                Box(
                    Modifier.align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                        .width(3.dp)
                        .height(25.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                )
            }
            if (selected && themeKey == "teal") {
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(24.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(scheme.tertiary)
                )
            }
            if (selected && themeKey == "royal_gold") {
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(18.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(scheme.tertiary)
                )
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 1.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 31.dp else 29.dp)
                        .clip(iconShape)
                        .background(iconFill)
                        .then(
                            if (selected && themeKey == "royal_silver")
                                Modifier.border(1.dp, scheme.primary.copy(alpha = 0.42f), iconShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(if (selected) 21.dp else 20.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    color = labelTint,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                    fontSize = if (themeKey == "charcoal") 9.sp else 9.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
