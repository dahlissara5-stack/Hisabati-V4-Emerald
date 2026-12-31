package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BalanceSummaryCalculator
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.components.MoneyText
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.FintechGreen
import com.example.ui.theme.SandooqiPalettes
import com.example.ui.theme.VividCoral
import com.example.ui.theme.VividGold
import com.example.ui.theme.VividTeal
import com.example.ui.theme.VividViolet
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

/**
 * Unified palette-aware financial dashboard with a distinct operational workspace hierarchy.
 * Keeps all user-selectable palettes, financial metrics, and quick workflows accessible.
 */
@Composable
fun FullRedesignHomeScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val report = state.currentReport
    val wealth = BalanceSummaryCalculator.totalWealthCents(
        report.family.balanceCents,
        report.sewing.balanceCents,
        state.totalSavingsCents
    )
    val available = BalanceSummaryCalculator.availableMainBalanceCents(
        report.family.balanceCents,
        state.budgetEnvelopeBalances.values
    )
    val openOrders = state.orders.filter { !it.isCancelled }
    val activeOrders = openOrders.count { !it.isDone }
    val overdueOrders = openOrders.count {
        !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < DateUtils.todayISO()
    }
    val overdueDebtGroups = state.creditorGroups.count { it.hasOverdue && it.remainingCents > 0L }
    val alertsCount = overdueOrders + overdueDebtGroups + state.overdueCustomerCount + state.lowStockMaterialsCount + state.dueTodayOrdersCount
    val privacy = state.settings.privacyMode
    val darkMode = state.settings.darkMode
    val scheme = MaterialTheme.colorScheme
    val activePalette = SandooqiPalettes.resolve(state.settings.themeStyle)
    val themeKey = state.settings.themeStyle
    val heroColors = if (darkMode) {
        listOf(activePalette.darkHeaderStart, activePalette.darkHeaderEnd)
    } else {
        listOf(activePalette.headerStart, activePalette.headerEnd)
    }
    val heroShape = when (themeKey) {
        "emerald" -> RoundedCornerShape(topStart = 10.dp, topEnd = 38.dp, bottomEnd = 10.dp, bottomStart = 38.dp)
        "sapphire_cyan" -> RoundedCornerShape(32.dp)
        "royal_silver" -> RoundedCornerShape(12.dp)
        "plum_pink" -> RoundedCornerShape(topStart = 34.dp, topEnd = 8.dp, bottomEnd = 34.dp, bottomStart = 8.dp)
        "charcoal" -> RoundedCornerShape(18.dp)
        "teal" -> RoundedCornerShape(7.dp)
        "turquoise_coral" -> RoundedCornerShape(42.dp)
        else -> RoundedCornerShape(28.dp)
    }
    val lightSurface = scheme.background.luminance() > 0.5f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Identity is integrated into the wealth panel to create one unified dashboard masthead.

        // 1. Luxury Hero Wealth Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = heroShape,
                color = Color.Transparent,
                shadowElevation = if (darkMode) 4.dp else 10.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = if (darkMode) 0.14f else 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(heroColors))
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 34.dp, y = (-42).dp)
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.065f))
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-24).dp, y = 42.dp)
                            .size(130.dp)
                            .clip(CircleShape)
                            .background(scheme.tertiary.copy(alpha = 0.09f))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = when (themeKey) {
                                    "royal_silver" -> RoundedCornerShape(8.dp)
                                    "plum_pink" -> RoundedCornerShape(topStart = 17.dp, topEnd = 4.dp, bottomEnd = 17.dp, bottomStart = 4.dp)
                                    "teal" -> RoundedCornerShape(6.dp)
                                    "turquoise_coral" -> CircleShape
                                    else -> RoundedCornerShape(13.dp)
                                },
                                color = Color.White.copy(alpha = if (themeKey == "royal_silver") 0.28f else 0.15f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f))
                            ) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.padding(10.dp).size(23.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "مرحباً بك في حساباتي",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "صورتك المالية في مكان واحد",
                                    color = Color.White.copy(alpha = 0.76f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = if (themeKey == "royal_silver") 0.28f else 0.16f),
                                shape = when (themeKey) {
                                    "royal_silver" -> RoundedCornerShape(7.dp)
                                    "teal" -> RoundedCornerShape(5.dp)
                                    "turquoise_coral" -> RoundedCornerShape(18.dp)
                                    else -> RoundedCornerShape(12.dp)
                                },
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(
                                        DateUtils.formatYM(state.currentYM),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Savings, null, tint = scheme.tertiary, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "إجمالي الثروة",
                                color = Color.White.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        MoneyText(
                            cents = wealth,
                            privacyMode = privacy,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 31.sp,
                                lineHeight = 38.sp
                            )
                        )

                        // Distinct account split, separated from the headline wealth figure.
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.22f),
                            thickness = 1.dp
                        )
                        Text(
                            "توزيع الأرصدة",
                            color = Color.White.copy(alpha = 0.76f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroAccountChip(
                                title = "الراتب",
                                cents = report.family.balanceCents,
                                privacy = privacy,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = scheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            HeroAccountChip(
                                title = "الخياطة",
                                cents = report.sewing.balanceCents,
                                privacy = privacy,
                                icon = Icons.Rounded.ContentCut,
                                tint = scheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeHeroAction("إضافة سريعة", Icons.Rounded.Add, Modifier.weight(1f)) {
                                viewModel.setQuickAddSheet(true)
                            }
                            HomeHeroAction("صوت", Icons.Rounded.Mic, Modifier.weight(0.75f)) {
                                viewModel.setVoiceDialog(true)
                            }
                            HomeHeroAction("الخزينة", Icons.Rounded.AccountBalance, Modifier.weight(0.85f)) {
                                viewModel.selectTab(MainNavTab.TREASURY)
                            }
                        }
                    }
                }
            }
        }

        // 2. Financial overview grouped as one dashboard module
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp),
                color = scheme.surface.copy(alpha = if (darkMode) 0.78f else 0.96f),
                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.78f)),
                shadowElevation = if (lightSurface) 3.dp else 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "المؤشرات المالية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = scheme.onSurface
                            )
                            Text(
                                "نظرة سريعة على وضعك المالي",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.tertiary.copy(alpha = 0.12f)
                        ) {
                            Icon(
                                Icons.Rounded.Assessment,
                                contentDescription = null,
                                tint = scheme.tertiary,
                                modifier = Modifier.padding(9.dp).size(19.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeMiniMetric(
                            modifier = Modifier.width(164.dp),
                            label = "المتاح في الخزينة",
                            amount = available,
                            privacy = privacy,
                            accent = scheme.primary,
                            surface = scheme.surface,
                            border = scheme.outline,
                            lightSurface = lightSurface,
                            onClick = { viewModel.selectTab(MainNavTab.BUDGET) }
                        )
                        HomeMiniMetric(
                            modifier = Modifier.width(164.dp),
                            label = "المدخرات",
                            amount = state.totalSavingsCents,
                            privacy = privacy,
                            accent = scheme.tertiary,
                            surface = scheme.surface,
                            border = scheme.outline,
                            lightSurface = lightSurface,
                            onClick = { viewModel.selectTab(MainNavTab.BUDGET) }
                        )
                        HomeMiniMetric(
                            modifier = Modifier.width(164.dp),
                            label = "إيرادات الشهر",
                            amount = report.combinedIncomeCents,
                            privacy = privacy,
                            accent = FintechGreen,
                            surface = scheme.surface,
                            border = scheme.outline,
                            lightSurface = lightSurface,
                            onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
                        )
                        HomeMiniMetric(
                            modifier = Modifier.width(164.dp),
                            label = "مصروفات الشهر",
                            amount = report.combinedRecordedExpenseCents,
                            privacy = privacy,
                            accent = ExpenseRed,
                            surface = scheme.surface,
                            border = scheme.outline,
                            lightSurface = lightSurface,
                            onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                        )
                    }
                }
            }
        }

        // 3. Action center: split workshop and debt alerts into clear destinations
        if (alertsCount > 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("مركز المتابعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = scheme.onSurface)
                            Text("تنبيهات تحتاج إلى انتباهك", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.error.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.22f))
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.NotificationsActive, null, tint = scheme.error, modifier = Modifier.size(15.dp))
                                Text("$alertsCount", color = scheme.error, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                        val workshopAlerts = overdueOrders + state.dueTodayOrdersCount + state.lowStockMaterialsCount
                        if (workshopAlerts > 0) {
                            Surface(
                                onClick = { viewModel.selectTab(MainNavTab.SEWING) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(19.dp),
                                color = scheme.errorContainer.copy(alpha = if (darkMode) 0.48f else 0.66f),
                                border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.27f))
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Icon(Icons.Rounded.ContentCut, null, tint = scheme.error, modifier = Modifier.size(19.dp))
                                        Text("الورشة", color = scheme.onErrorContainer, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Text("$workshopAlerts", color = scheme.onErrorContainer, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        buildList {
                                            if (overdueOrders > 0) add("$overdueOrders طلبية متأخرة")
                                            if (state.dueTodayOrdersCount > 0) add("${state.dueTodayOrdersCount} تسليم اليوم")
                                            if (state.lowStockMaterialsCount > 0) add("${state.lowStockMaterialsCount} نقص مخزون")
                                        }.joinToString(" • "),
                                        color = scheme.onErrorContainer.copy(alpha = 0.86f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        val debtAlerts = overdueDebtGroups + state.overdueCustomerCount
                        if (debtAlerts > 0) {
                            Surface(
                                onClick = { viewModel.selectTab(MainNavTab.DEBTS) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(19.dp),
                                color = scheme.tertiaryContainer.copy(alpha = if (darkMode) 0.48f else 0.66f),
                                border = BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.27f))
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Icon(Icons.Rounded.RequestQuote, null, tint = scheme.tertiary, modifier = Modifier.size(19.dp))
                                        Text("الديون", color = scheme.onTertiaryContainer, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Text("$debtAlerts", color = scheme.onTertiaryContainer, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        buildList {
                                            if (overdueDebtGroups > 0) add("$overdueDebtGroups مجموعات مستحقة")
                                            if (state.overdueCustomerCount > 0) add("${state.overdueCustomerCount} مستحقات زبائن")
                                        }.joinToString(" • "),
                                        color = scheme.onTertiaryContainer.copy(alpha = 0.86f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Command center: a two-column destination grid replaces the long command list.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("مساحات العمل", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, fontWeight = FontWeight.ExtraBold)
                        Text("اختر القسم للانتقال مباشرة إلى أدواته", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                    Surface(shape = CircleShape, color = scheme.tertiary.copy(alpha = 0.13f)) {
                        Icon(Icons.Rounded.Tune, null, tint = scheme.tertiary, modifier = Modifier.padding(9.dp).size(18.dp))
                    }
                }
                // The workshop is the primary operational workspace, not another equal-sized shortcut.
                HomeFeaturedWorkspace(
                    title = "إدارة الورشة",
                    subtitle = "الطلبيات والإنتاج ومتابعة التسليم",
                    activeCount = activeOrders,
                    overdueCount = overdueOrders,
                    accent = scheme.primary,
                    surface = scheme.surface,
                    lightSurface = lightSurface,
                    onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeModuleTile(
                        title = "المصروفات", subtitle = "التسجيل والتصنيفات",
                        icon = Icons.Rounded.TrendingDown, accent = scheme.error,
                        surface = scheme.surface, lightSurface = lightSurface,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                    )
                    HomeModuleTile(
                        title = "الديون", subtitle = "الدفعات والاستحقاق",
                        icon = Icons.Rounded.RequestQuote, accent = scheme.tertiary,
                        surface = scheme.surface, lightSurface = lightSurface,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeModuleTile(
                        title = "الخزينة", subtitle = "الأموال والميزانية",
                        icon = Icons.Rounded.ReceiptLong, accent = scheme.primary,
                        surface = scheme.surface, lightSurface = lightSurface,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
                    )
                    HomeModuleTile(
                        title = "التقارير", subtitle = "النتائج والتحليلات",
                        icon = Icons.Rounded.Assessment, accent = scheme.secondary,
                        surface = scheme.surface, lightSurface = lightSurface,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(MainNavTab.REPORTS) }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeModuleTile(
                        title = "الأدوات", subtitle = "التحديث والإعدادات",
                        icon = Icons.Rounded.Tune, accent = scheme.tertiary,
                        surface = scheme.surface, lightSurface = lightSurface,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTab(MainNavTab.TOOLS) }
                    )
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // 6. Recent activity ledger
        item {
            val latest = state.transactions.sortedByDescending { it.dateISO }.take(4)
            val recentIncome = latest.filter { it.type == "in" }.sumOf { it.amountCents }
            val recentExpense = latest.filter { it.type == "out" }.sumOf { it.amountCents }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.8f)),
                shadowElevation = if (lightSurface) 3.dp else 0.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("سجل الحركة الأخير", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = scheme.onSurface)
                            Text("أحدث العمليات المسجلة في حساباتك", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { viewModel.selectTab(MainNavTab.REPORTS) }) {
                            Text("السجل الكامل")
                        }
                    }
                    if (latest.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(17.dp),
                            color = scheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                                Text("لا توجد عمليات مسجلة بعد", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                                Text("ستظهر هنا أحدث حركات الدخل والمصروفات.", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("دخل ضمن القائمة", recentIncome, FintechGreen),
                                Triple("مصروف ضمن القائمة", recentExpense, scheme.error)
                            ).forEach { (label, amount, tint) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(15.dp),
                                    color = tint.copy(alpha = 0.075f),
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.18f))
                                ) {
                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
                                        MoneyText(
                                            cents = amount,
                                            privacyMode = privacy,
                                            color = tint,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                    }
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            latest.forEachIndexed { idx, tx ->
                                val tint = when (tx.type) {
                                    "in" -> FintechGreen
                                    "out" -> scheme.error
                                    else -> scheme.primary
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (tx.type) {
                                                "in" -> Icons.Rounded.TrendingUp
                                                "out" -> Icons.Rounded.TrendingDown
                                                else -> Icons.Rounded.SwapHoriz
                                            },
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(tx.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tx.dateISO, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = (if (tx.type == "in") "+" else if (tx.type == "out") "−" else "") + MoneyFormat.formatDzd(tx.amountCents, false),
                                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = tint,
                                            maxLines = 1
                                        )
                                        Text(
                                            when (tx.type) { "in" -> "إيراد"; "out" -> "مصروف"; else -> "تحويل" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < latest.lastIndex) HorizontalDivider(color = scheme.outline.copy(alpha = 0.55f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroAccountChip(
    title: String,
    cents: Long,
    privacy: Boolean,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Text(title, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            text = MoneyFormat.formatDzd(cents, false),
            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeHeroAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = Color.White.copy(alpha = 0.16f),
        contentColor = Color.White,
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeMiniMetric(
    modifier: Modifier,
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color,
    surface: Color,
    border: Color,
    lightSurface: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 96.dp),
        shape = RoundedCornerShape(20.dp),
        color = surface,
        shadowElevation = if (lightSurface) 2.dp else 0.dp,
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MoneyText(
                cents = amount,
                privacyMode = privacy,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun HomeDestinationRow(
    number: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    surface: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 24.dp, bottomEnd = 10.dp, bottomStart = 24.dp),
        color = surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 16.dp, top = 13.dp, bottom = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 5.dp, height = 54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
            Box(
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(18.dp))
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = number,
                    color = accent,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.78f),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeFeaturedWorkspace(
    title: String,
    subtitle: String,
    activeCount: Int,
    overdueCount: Int,
    accent: Color,
    surface: Color,
    lightSurface: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 142.dp),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 14.dp, bottomEnd = 28.dp, bottomStart = 14.dp),
        color = surface,
        border = BorderStroke(1.dp, accent.copy(alpha = if (lightSurface) 0.34f else 0.48f)),
        shadowElevation = if (lightSurface) 3.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(accent.copy(alpha = if (lightSurface) 0.075f else 0.13f))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(22.dp))
                    .background(accent.copy(alpha = if (lightSurface) 0.16f else 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ContentCut, null, tint = accent, modifier = Modifier.size(34.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(9.dp), color = accent.copy(alpha = 0.14f)) {
                        Text("$activeCount نشطة", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    if (overdueCount > 0) {
                        Surface(shape = RoundedCornerShape(9.dp), color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)) {
                            Text("$overdueCount متأخرة", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = accent, modifier = Modifier.size(27.dp))
        }
    }
}

@Composable
private fun HomeModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    surface: Color,
    lightSurface: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(114.dp),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 12.dp, bottomEnd = 22.dp, bottomStart = 12.dp),
        color = surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = if (lightSurface) 2.dp else 0.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = if (lightSurface) 0.24f else 0.34f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(accent.copy(alpha = if (lightSurface) 0.055f else 0.09f))
                .padding(13.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accent.copy(alpha = if (lightSurface) 0.14f else 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
