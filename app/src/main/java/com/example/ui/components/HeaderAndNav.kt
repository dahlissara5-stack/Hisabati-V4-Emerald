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
import androidx.compose.foundation.shape.GenericShape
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
import androidx.compose.ui.platform.LocalDensity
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
                                    .background(VividCoral)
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
    themeStyle: String = "emerald",
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val design = when (themeStyle) {
        "sapphire_cyan" -> 1
        "royal_silver" -> 2
        "plum_pink" -> 3
        "charcoal" -> 4
        "teal" -> 5
        "turquoise_coral" -> 6
        else -> 0
    }
    val tabs = if (familyEntryOnlyMode) {
        listOf(MainNavTab.EXPENSES)
    } else {
        listOf(MainNavTab.HOME, MainNavTab.REPORTS, MainNavTab.SEWING, MainNavTab.EXPENSES, MainNavTab.TOOLS)
    }
    val selectedFinance = selectedTab in listOf(MainNavTab.TREASURY, MainNavTab.EXPENSES, MainNavTab.DEBTS, MainNavTab.BUDGET)
    val geometryUnit = with(LocalDensity.current) { 1.dp.toPx() }
    // Each identity has its own silhouette; the center dip reserves a visual
    // pocket for the raised workshop action instead of merely recoloring a pill.
    val shellShape = GenericShape { path, size ->
        val w = size.width
        val h = size.height
        // GenericShape coordinates are pixels; convert the authored dp dimensions using the actual device density.
        val unit = geometryUnit
        when (design) {
            0 -> { // Royal gold: deep, soft central cradle
                path.moveTo((0f * unit), (28f * unit)); path.quadraticTo((0f * unit), (0f * unit), (28f * unit), (0f * unit))
                path.lineTo(w * .34f, (0f * unit)); path.quadraticTo(w * .40f, (0f * unit), w * .43f, (13f * unit))
                path.quadraticTo(w * .50f, (31f * unit), w * .57f, (13f * unit))
                path.quadraticTo(w * .60f, (0f * unit), w * .66f, (0f * unit))
                path.lineTo(w - (28f * unit), (0f * unit)); path.quadraticTo(w, (0f * unit), w, (28f * unit))
                path.lineTo(w, h - (28f * unit)); path.quadraticTo(w, h, w - (28f * unit), h)
                path.lineTo((28f * unit), h); path.quadraticTo((0f * unit), h, (0f * unit), h - (28f * unit)); path.close()
            }
            1 -> { // Sapphire glass: continuous shallow wave
                path.moveTo((0f * unit), (30f * unit)); path.quadraticTo((0f * unit), (0f * unit), (30f * unit), (0f * unit))
                path.lineTo(w * .34f, (0f * unit)); path.cubicTo(w * .40f, (0f * unit), w * .40f, (19f * unit), w * .50f, (19f * unit))
                path.cubicTo(w * .60f, (19f * unit), w * .60f, (0f * unit), w * .66f, (0f * unit))
                path.lineTo(w - (30f * unit), (0f * unit)); path.quadraticTo(w, (0f * unit), w, (30f * unit))
                path.lineTo(w, h - (30f * unit)); path.quadraticTo(w, h, w - (30f * unit), h)
                path.lineTo((30f * unit), h); path.quadraticTo((0f * unit), h, (0f * unit), h - (30f * unit)); path.close()
            }
            2 -> { // Silver: precise chamfered frame
                path.moveTo((18f * unit), (0f * unit)); path.lineTo(w * .36f, (0f * unit))
                path.lineTo(w * .42f, (8f * unit)); path.quadraticTo(w * .50f, (17f * unit), w * .58f, (8f * unit))
                path.lineTo(w * .64f, (0f * unit)); path.lineTo(w - (18f * unit), (0f * unit))
                path.lineTo(w, (18f * unit)); path.lineTo(w, h - (18f * unit)); path.lineTo(w - (18f * unit), h)
                path.lineTo((18f * unit), h); path.lineTo((0f * unit), h - (18f * unit)); path.lineTo((0f * unit), (18f * unit)); path.close()
            }
            3 -> { // Neon: hard-cut cyber frame
                path.moveTo((0f * unit), (18f * unit)); path.lineTo((18f * unit), (0f * unit)); path.lineTo(w * .34f, (0f * unit))
                path.lineTo(w * .41f, (12f * unit)); path.lineTo(w * .50f, (20f * unit)); path.lineTo(w * .59f, (12f * unit))
                path.lineTo(w * .66f, (0f * unit)); path.lineTo(w - (18f * unit), (0f * unit)); path.lineTo(w, (18f * unit))
                path.lineTo(w, h - (18f * unit)); path.lineTo(w - (18f * unit), h); path.lineTo((18f * unit), h)
                path.lineTo((0f * unit), h - (18f * unit)); path.close()
            }
            4 -> { // Graphite: compact beveled deck
                path.moveTo((12f * unit), (0f * unit)); path.lineTo(w * .35f, (0f * unit))
                path.quadraticTo(w * .50f, (10f * unit), w * .65f, (0f * unit))
                path.lineTo(w - (12f * unit), (0f * unit)); path.lineTo(w, (12f * unit)); path.lineTo(w, h - (12f * unit))
                path.lineTo(w - (12f * unit), h); path.lineTo((12f * unit), h); path.lineTo((0f * unit), h - (12f * unit))
                path.lineTo((0f * unit), (12f * unit)); path.close()
            }
            5 -> { // Ivory: elongated floating capsule with a broad cradle
                path.moveTo((34f * unit), (0f * unit)); path.lineTo(w * .34f, (0f * unit))
                path.quadraticTo(w * .50f, (21f * unit), w * .66f, (0f * unit))
                path.lineTo(w - (34f * unit), (0f * unit)); path.quadraticTo(w, (0f * unit), w, (34f * unit))
                path.lineTo(w, h - (34f * unit)); path.quadraticTo(w, h, w - (34f * unit), h)
                path.lineTo((34f * unit), h); path.quadraticTo((0f * unit), h, (0f * unit), h - (34f * unit))
                path.lineTo((0f * unit), (34f * unit)); path.quadraticTo((0f * unit), (0f * unit), (34f * unit), (0f * unit)); path.close()
            }
            else -> { // Violet/cyan: asymmetric flowing wave
                path.moveTo((0f * unit), (26f * unit)); path.quadraticTo((5f * unit), (0f * unit), (32f * unit), (0f * unit))
                path.lineTo(w * .34f, (0f * unit)); path.cubicTo(w * .42f, (0f * unit), w * .42f, (23f * unit), w * .51f, (20f * unit))
                path.cubicTo(w * .61f, (17f * unit), w * .59f, (0f * unit), w * .68f, (0f * unit))
                path.lineTo(w - (12f * unit), (0f * unit)); path.quadraticTo(w, (0f * unit), w, (12f * unit))
                path.lineTo(w, h - (26f * unit)); path.quadraticTo(w - (4f * unit), h, w - (30f * unit), h)
                path.lineTo((30f * unit), h); path.quadraticTo((0f * unit), h, (0f * unit), h - (30f * unit)); path.close()
            }
        }
    }
    val shellColor = when (design) {
        0, 3, 4, 6 -> Color(0xFF080A12)
        1 -> Color(0xFF66758A).copy(alpha = 0.42f)
        2 -> Color(0xFFF7F8FC)
        5 -> Color(0xFFFFF5DF)
        else -> scheme.surface
    }
    val edge = when (design) {
        0, 5 -> Color(0xFFE8B94F)
        1 -> Color(0xFFB9E8FF)
        2 -> Color(0xFFD7DCE8)
        3, 6 -> Color(0xFF35D9F5)
        4 -> Color(0xFF315D9E)
        else -> scheme.outline
    }
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val itemHeight = if (design == 2 || design == 5) 66.dp else 62.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(if (design == 2 || design == 5) 12.dp else 8.dp, shellShape)
                .clip(shellShape)
                .background(
                    when (design) {
                        1 -> Brush.linearGradient(listOf(Color(0xFF9EACC0).copy(alpha = .75f), Color(0xFF34445D).copy(alpha = .9f), Color(0xFFB8C8D8).copy(alpha = .65f)))
                        3 -> Brush.linearGradient(listOf(Color(0xFF251039), Color(0xFF080A16), Color(0xFF073B4A)))
                        6 -> Brush.linearGradient(listOf(Color(0xFF260A3C), Color(0xFF090D1B), Color(0xFF064B58)))
                        else -> Brush.linearGradient(listOf(shellColor, shellColor))
                    }
                )
                .border(
                    width = when (design) { 0, 5 -> 3.dp; 1, 2 -> 2.4.dp; 3, 6 -> 2.8.dp; else -> 1.8.dp },
                    brush = when (design) {
                        3 -> Brush.linearGradient(listOf(Color(0xFFDE3BFF), Color(0xFF20DDF5), Color(0xFFDE3BFF)))
                        6 -> Brush.linearGradient(listOf(Color(0xFFB52BEB), Color(0xFF16D8E8), Color(0xFFB52BEB)))
                        else -> Brush.linearGradient(listOf(edge, edge.copy(alpha = .55f)))
                    },
                    shape = shellShape
                )
                .padding(horizontal = 7.dp, vertical = 6.dp)
        ) {
            // Decorative layers make each navigation identity more than a recolor.
            if (design == 0 || design == 5 || design == 6) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-22).dp, y = 17.dp)
                        .width(190.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.linearGradient(
                                if (design == 6) listOf(
                                    Color(0xFFB82CEB).copy(alpha = .42f),
                                    Color(0xFF111326).copy(alpha = .04f),
                                    Color(0xFF19D7E7).copy(alpha = .32f)
                                ) else listOf(
                                    Color(0xFFE8B94F).copy(alpha = .34f),
                                    Color.Transparent,
                                    Color(0xFFFFD978).copy(alpha = .12f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 22.dp, y = 18.dp)
                        .width(180.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.linearGradient(
                                listOf(edge.copy(alpha = .05f), edge.copy(alpha = .25f), Color.Transparent)
                            )
                        )
                )
            }
            if (design == 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(.92f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(Color.White.copy(alpha = .12f))
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = tab == selectedTab ||
                        (tab == MainNavTab.EXPENSES && selectedFinance)
                    val centralAction = tab == MainNavTab.SEWING && !familyEntryOnlyMode
                    if (centralAction) {
                        Box(modifier = Modifier.weight(1.18f), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier.size(if (design == 5) 58.dp else 52.dp)
                                    .testTag("nav_tab_${tab.route}"),
                                shape = when (design) {
                                    3 -> androidx.compose.foundation.shape.CutCornerShape(28)
                                    5 -> CircleShape
                                    else -> CircleShape
                                },
                                color = when (design) {
                                    0, 5 -> Color(0xFFF4C653)
                                    1, 3, 4, 6 -> Color(0xFF0757D9)
                                    2 -> Color(0xFFF8FAFF)
                                    else -> scheme.primary
                                },
                                border = BorderStroke(2.dp, when (design) {
                                    0, 5 -> Color(0xFFFFE7A1)
                                    1 -> Color(0xFF35BDF8)
                                    2 -> Color(0xFFD5DCE9)
                                    3, 6 -> Color(0xFF35DDF4)
                                    else -> Color(0xFF5D91FF)
                                }),
                                shadowElevation = 7.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(
                                            when (design) {
                                                3 -> androidx.compose.foundation.shape.CutCornerShape(28)
                                                else -> CircleShape
                                            }
                                        )
                                        .background(
                                            when (design) {
                                                0 -> Brush.verticalGradient(listOf(Color(0xFFFFF0A8), Color(0xFFF6C64E), Color(0xFFB87916)))
                                                1 -> Brush.verticalGradient(listOf(Color(0xFF75E6FF), Color(0xFF087CEB), Color(0xFF0737A8)))
                                                2 -> Brush.verticalGradient(listOf(Color.White, Color(0xFFE5EAF3), Color(0xFFB8C2D2)))
                                                3 -> Brush.linearGradient(listOf(Color(0xFF29113F), Color(0xFF0753B9), Color(0xFF11162B)))
                                                4 -> Brush.verticalGradient(listOf(Color(0xFF36A2FF), Color(0xFF0757D9), Color(0xFF062B86)))
                                                5 -> Brush.verticalGradient(listOf(Color(0xFFFFF0C4), Color(0xFFE7B64A), Color(0xFF9A651B)))
                                                6 -> Brush.linearGradient(listOf(Color(0xFF311047), Color(0xFF075B76), Color(0xFF10213C)))
                                                else -> Brush.verticalGradient(listOf(scheme.primary, scheme.primary))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth(.68f)
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                                            .background(Color.White.copy(alpha = .30f))
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "إضافة / فتح الورشة",
                                        tint = if (design == 0 || design == 5 || design == 2) Color(0xFF171717) else Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        val itemSelectedColor = when (design) {
                            0 -> Color(0xFFFFD45E)
                            1 -> Color(0xFF35C9F5)
                            2 -> Color(0xFF1769D2)
                            3 -> Color(0xFFE64CFF)
                            4 -> Color.White
                            5 -> Color(0xFF161616)
                            6 -> Color(0xFFDA55F5)
                            else -> scheme.primary
                        }
                        val labelColor = when (design) {
                            0, 3, 4, 6 -> Color.White
                            1 -> Color(0xFFF4F8FF)
                            2 -> Color(0xFF18243A)
                            5 -> Color(0xFF151515)
                            else -> scheme.onSurface
                        }
                        Surface(
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier.weight(1f).height(itemHeight)
                                .testTag("nav_tab_${tab.route}"),
                            shape = when (design) {
                                0 -> RoundedCornerShape(20.dp)
                                1 -> RoundedCornerShape(24.dp)
                                2 -> RoundedCornerShape(14.dp)
                                3 -> androidx.compose.foundation.shape.CutCornerShape(12)
                                4 -> RoundedCornerShape(26.dp)
                                5 -> CircleShape
                                6 -> RoundedCornerShape(topStart = 28.dp, bottomEnd = 28.dp, topEnd = 8.dp, bottomStart = 8.dp)
                                else -> RoundedCornerShape(20.dp)
                            },
                            color = when {
                                !selected -> when (design) {
                                    4 -> Color(0xFF17243D)
                                    5 -> Color.Transparent
                                    1 -> Color.White.copy(alpha = .08f)
                                    else -> Color.Transparent
                                }
                                design == 4 -> Color(0xFF176CE8)
                                design == 5 -> Color(0xFF171717)
                                design == 2 -> Color(0xFFE8F0FF)
                                design == 1 -> Color.White.copy(alpha = .18f)
                                else -> itemSelectedColor.copy(alpha = .13f)
                            },
                            border = if (selected && (design == 0 || design == 3 || design == 6))
                                BorderStroke(1.dp, itemSelectedColor.copy(alpha = .8f)) else null,
                            shadowElevation = if (selected && (design == 2 || design == 5)) 4.dp else 0.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tabIcon(tab, selected, iconStyle),
                                    contentDescription = bottomNavLabel(tab, language),
                                    tint = if (selected) itemSelectedColor else labelColor.copy(alpha = .88f),
                                    modifier = Modifier.size(if (design == 5) 23.dp else 22.dp)
                                )
                                Text(
                                    text = bottomNavLabel(tab, language),
                                    color = if (selected) itemSelectedColor else labelColor,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selected && (design == 0 || design == 2 || design == 3 || design == 6)) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        Modifier.width(32.dp).height(3.dp).clip(CircleShape)
                                            .background(itemSelectedColor)
                                    )
                                }
                            }
                        }
                    }
                }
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
