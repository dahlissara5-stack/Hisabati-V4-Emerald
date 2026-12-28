package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.DimensionalGlyph
import coil.compose.AsyncImage

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.domain.LedgerCalculator
import com.example.ui.components.MoneyText
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    if (state.settings.homeLayoutStyle == "circular") {
        HomeScreenCircular(state, viewModel)
    } else {
        FullRedesignHomeScreen(state = state, viewModel = viewModel)
    }
}

@Composable
private fun HomeScreenCircular(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val privacy = state.settings.privacyMode
    val visualIdentity = LocalSandooqiVisualIdentity.current
    val report = state.currentReport
    val total = report.family.balanceCents + report.sewing.balanceCents + state.totalSavingsCents
    val scheme = MaterialTheme.colorScheme
    val blue = scheme.primary
    val gold = scheme.tertiary
    // Presentation-only summary: match the modern dashboard's expense scope.
    val expenseBreakdown = state.transactions
        .filter {
            it.ym == state.currentYM &&
                it.accountId in setOf("family", "personal", "sewing") &&
                it.type == "out" &&
                it.category != "debt_payment" &&
                !LedgerCalculator.isInternalTransfer(it)
        }
        .groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }
        .map { (name, items) -> name to items.sumOf { it.amountCents } }
        .sortedByDescending { it.second }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                    MaterialTheme.colorScheme.background
                )
            )
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "مرحباً بك في حساباتي",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        DateUtils.formatYM(state.currentYM),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .background(
                            Brush.linearGradient(listOf(scheme.primary, scheme.secondary)),
                            CircleShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Dashboard,
                        contentDescription = "الرئيسية",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 178.dp)
                    .clickable { viewModel.selectTab(MainNavTab.TREASURY) },
                shape = RoundedCornerShape(visualIdentity.cardRadius.dp),
                color = blue,
                shadowElevation = visualIdentity.cardElevation.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f))
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(scheme.primary, scheme.secondary, scheme.tertiary),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 700f)
                        )
                    )
                ) {
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(x = 34.dp, y = (-38).dp)
                            .size(160.dp).background(Color.White.copy(alpha = 0.075f), CircleShape)
                    )
                    Box(
                        Modifier.align(Alignment.BottomEnd).offset(x = 22.dp, y = 54.dp)
                            .size(130.dp).background(Color.White.copy(alpha = 0.06f), CircleShape)
                    )
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("الثروة الإجمالية", color = Color.White.copy(alpha = 0.88f), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "ملخص مالي",
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            if (privacy) "••••••••" else MoneyFormat.formatDzd(total, false),
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        Text("رصيدك الإجمالي من الخزينة والخياطة والمدخرات", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("فتح تفاصيل الخزينة", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(5.dp))
                            Icon(Icons.Rounded.ArrowBack, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("الوصول السريع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("الأقسام والخدمات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                    HomeCircleAction("الحركة المالية", Icons.Rounded.SwapHoriz, blue) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeCircleAction("السندات", Icons.Rounded.ReceiptLong, gold) { viewModel.selectTab(MainNavTab.TREASURY) }
                    HomeCircleAction("الأرصدة الافتتاحية", Icons.Rounded.AccountBalance, MaterialTheme.colorScheme.primary) { viewModel.selectTab(MainNavTab.TREASURY) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                    HomeCircleAction("المشتريات", Icons.Rounded.ShoppingCart, MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(104.dp)
                    ) {
                        Surface(
                            onClick = { viewModel.setQuickAddSheet(true) },
                            modifier = Modifier.size(78.dp).shadow(10.dp, CircleShape),
                            shape = CircleShape,
                            color = blue,
                            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.78f))
                        ) {
                            Box(
                                Modifier.background(
                                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary))
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "إضافة سريعة", tint = Color.White, modifier = Modifier.size(35.dp))
                            }
                        }
                        Text("إضافة سريعة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = blue)
                    }
                    HomeCircleAction("الديون", Icons.Rounded.Groups, gold) { viewModel.selectTab(MainNavTab.DEBTS) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                    HomeCircleAction("المبيعات", Icons.Rounded.PointOfSale, MaterialTheme.colorScheme.secondary) { viewModel.selectTab(MainNavTab.SEWING) }
                    HomeCircleAction("التقارير", Icons.Rounded.BarChart, MaterialTheme.colorScheme.primary) { viewModel.selectTab(MainNavTab.REPORTS) }
                    HomeCircleAction("المزيد", Icons.Rounded.MoreHoriz, MaterialTheme.colorScheme.primary) { viewModel.selectTab(MainNavTab.TOOLS) }
                }
            }
        }
        item {
            ExpenseDonutCard(
                breakdown = expenseBreakdown,
                totalCents = report.combinedRecordedExpenseCents,
                privacy = privacy,
                onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
            )
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("نظرة مالية سريعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMetricCard("المصروفات", report.combinedRecordedExpenseCents, privacy, MaterialTheme.colorScheme.error, Icons.Rounded.TrendingDown, Modifier.weight(1f))
                    HomeMetricCard("تنظيم الميزانية", state.settings.monthlyFamilyBudgetCents, privacy, MaterialTheme.colorScheme.secondary, Icons.Rounded.Savings, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMetricCard("إيرادات العائلة", report.family.externalIncomeCents, privacy, MaterialTheme.colorScheme.secondary, Icons.Rounded.TrendingUp, Modifier.weight(1f))
                    HomeMetricCard("الديون والالتزامات", state.openHomeAndBillDebtsCents + state.unpaidObligationsCents, privacy, MaterialTheme.colorScheme.tertiary, Icons.Rounded.ReceiptLong, Modifier.weight(1f))
                }
            }
        }
    }
}
@Composable
private fun HomeCircleAction(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    val visualIdentity = LocalSandooqiVisualIdentity.current
    val glyphShape = SandooqiGlyphShape(visualIdentity)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.width(104.dp)
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(82.dp),
            shape = glyphShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 9.dp,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
        ) {
            Box(
                modifier = Modifier.padding(7.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.70f),
                                    accent.copy(alpha = 0.10f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(170f, 170f)
                            ),
                            glyphShape
                        )
                        .border(1.dp, accent.copy(alpha = 0.20f), glyphShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(53.dp)
                            .shadow(6.dp, glyphShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.96f),
                                        accent,
                                        accent.copy(alpha = 0.78f)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(120f, 130f)
                                ),
                                glyphShape
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.52f), glyphShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 10.dp, top = 8.dp)
                                .size(13.dp)
                                .background(Color.White.copy(alpha = 0.20f), CircleShape)
                        )
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = Color.White,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
            minLines = 2
        )
    }
}
@Composable
private fun HomeScreenModern(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val visualIdentity = LocalSandooqiVisualIdentity.current
    val privacy = state.settings.privacyMode
    val rep = state.currentReport
    val accountBalancesCents = rep.family.balanceCents + rep.sewing.balanceCents
    // Savings are assets held outside the account ledgers; family/sewing deposits already reduce those ledgers.
    val totalWealthCents = accountBalancesCents + state.totalSavingsCents
    val dayOfMonth = max(1, DateUtils.dayOfMonth())
    val daysInMonth = DateUtils.daysInMonth(state.currentYM)
    val remainingDays = max(1, daysInMonth - dayOfMonth + 1)
    val spentSoFar = rep.family.recordedExpenseCents
    val dailyAvg = spentSoFar / dayOfMonth
    val runwayDays = if (dailyAvg > 0L && rep.family.balanceCents > 0L) {
        (rep.family.balanceCents / dailyAvg).toInt()
    } else if (rep.family.balanceCents > 0L) 30 else 0

    val overdueCreditors = state.creditorGroups.count { it.hasOverdue }
    val todayISO = DateUtils.todayISO()
    val overdueOrders = state.orders.count { !it.isCancelled && !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < todayISO }
    val forecastAtRisk = state.familyForecast7Days.projectedBalanceCents < 0L || state.familyForecast30Days.projectedBalanceCents < 0L
    val daysUntilMonthEnd = (daysInMonth - dayOfMonth).coerceAtLeast(0)
    val monthEndForecast = LedgerCalculator.computeFamilyCashForecast(
        rep.family.balanceCents, state.debts, state.obligations, todayISO = DateUtils.todayISO(), days = daysUntilMonthEnd
    )
    val memberExpenses = state.settings.familyMembers.associateWith { member ->
        state.transactions
            .filter { it.ym == state.currentYM && it.category == "fam" && it.personName == member }
            .sumOf { it.amountCents }
    }

    // Match the dashboard's combined recorded-expense total: main/personal + sewing.
    // Internal transfers and debt settlements are excluded; credit purchases remain included.
    val expenseGroups = state.transactions
        .filter {
            it.ym == state.currentYM &&
                it.accountId in setOf("family", "personal", "sewing") &&
                it.type == "out" &&
                it.category != "debt_payment" &&
                !LedgerCalculator.isInternalTransfer(it)
        }
        .groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }
        .map { (name, items) -> name to items.sumOf { it.amountCents } }
        .sortedByDescending { it.second }
    val expenseBreakdown = expenseGroups
    val currentMonthParts = state.currentYM.split("-")
    val previousMonthKey = if (currentMonthParts.size == 2) {
        val year = currentMonthParts[0].toIntOrNull()
        val month = currentMonthParts[1].toIntOrNull()
        if (year != null && month != null && month in 1..12) {
            if (month == 1) "${year - 1}-12" else "${year}-${(month - 1).toString().padStart(2, '0')}"
        } else ""
    } else ""
    val currentPeriodExpenses = state.transactions.filter {
        it.ym == state.currentYM && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.sumOf { it.amountCents }
    val previousPeriodExpenses = state.transactions.filter {
        it.ym == previousMonthKey && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.sumOf { it.amountCents }
    val expenseChangePct = if (previousPeriodExpenses > 0L) {
        ((currentPeriodExpenses.toDouble() - previousPeriodExpenses.toDouble()) / previousPeriodExpenses.toDouble() * 100.0).toInt()
    } else null
    val currentCategorySpend = state.transactions.filter {
        it.ym == state.currentYM && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }.mapValues { (_, items) -> items.sumOf { it.amountCents } }
    val previousCategorySpend = state.transactions.filter {
        it.ym == previousMonthKey && it.accountId == "family" && it.type == "out" &&
            it.category != "debt_payment" && (it.dateISO.substringAfterLast("-", "").toIntOrNull() ?: 99) <= dayOfMonth
    }.groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }.mapValues { (_, items) -> items.sumOf { it.amountCents } }
    val unusualCategoryIncreases = currentCategorySpend.mapNotNull { (name, amount) ->
        val previous = previousCategorySpend[name] ?: 0L
        val increase = amount - previous
        if (increase > 0L && (previous == 0L || increase.toDouble() / previous.toDouble() >= 0.25)) {
            Triple(name, amount, previous)
        } else null
    }.sortedByDescending { it.second - it.third }.take(3)
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HomeDashboardBanner(monthLabel = DateUtils.formatYM(state.currentYM))
        }
        // Main balance receives a full-width hero tile; expenses and debts stay one tap away.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeAccountTile(
                    label = "الثروة الإجمالية",
                    amount = totalWealthCents,
                    accountBalance = accountBalancesCents,
                    savingsAmount = state.totalSavingsCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.secondary,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 174.dp)
                ) { viewModel.selectTab(MainNavTab.TREASURY) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeAccountTile(
                        label = "المصروفات",
                        amount = rep.combinedRecordedExpenseCents,
                        privacy = privacy,
                        accent = MaterialTheme.colorScheme.error,
                        icon = Icons.Rounded.TrendingDown,
                        modifier = Modifier.weight(1f).heightIn(min = 146.dp)
                    ) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeAccountTile(
                        label = "الديون",
                        amount = state.openHomeAndBillDebtsCents + state.unpaidObligationsCents,
                        privacy = privacy,
                        accent = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Rounded.ReceiptLong,
                        modifier = Modifier.weight(1f).heightIn(min = 146.dp)
                    ) { viewModel.selectTab(MainNavTab.DEBTS) }
                }
            }
        }

        item {
            ExpenseDonutCard(
                breakdown = expenseBreakdown,
                totalCents = rep.combinedRecordedExpenseCents,
                privacy = privacy,
                onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeader(
                    title = "الأقسام الرئيسية",
                    subtitle = "وصول سريع إلى أهم الأقسام",
                    icon = Icons.Rounded.Apps
                )
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeFeatureTile("الخياطة", Icons.Rounded.ContentCut, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth()) { viewModel.selectTab(MainNavTab.SEWING) }
                    HomeFeatureTile("الخزينة", Icons.Rounded.AccountBalanceWallet, MaterialTheme.colorScheme.secondary, Modifier.fillMaxWidth()) { viewModel.selectTab(MainNavTab.TREASURY) }
                    HomeFeatureTile("المعاملات", Icons.Rounded.SwapHoriz, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth()) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeFeatureTile("مصروف العائلة", Icons.Rounded.Groups, MaterialTheme.colorScheme.error, Modifier.fillMaxWidth()) { viewModel.selectTab(MainNavTab.EXPENSES) }
                    HomeFeatureTile("التقارير", Icons.Rounded.BarChart, MaterialTheme.colorScheme.tertiary, Modifier.fillMaxWidth()) { viewModel.selectTab(MainNavTab.REPORTS) }
                    HomeFeatureTile("تنظيم الميزانية", Icons.Rounded.Savings, MaterialTheme.colorScheme.tertiary, Modifier.fillMaxWidth()) { viewModel.selectTab(MainNavTab.BUDGET) }
                }
            }
        }

        item {
            SectionHeader(
                title = "حركة العائلة هذا الشهر",
                subtitle = "ملخص الإيرادات والمصروفات المسجلة",
                icon = Icons.Rounded.Insights
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                HomeMetricCard(
                    label = "إيرادات العائلة",
                    amount = rep.family.externalIncomeCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.secondary,
                    icon = Icons.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
                HomeMetricCard(
                    label = "مصروفات العائلة",
                    amount = rep.family.recordedExpenseCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.error,
                    icon = Icons.Rounded.TrendingDown,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // Premium monthly overview
        // Three compact dashboard actions replace the global bottom add button.
        item {
            SandooqiCard {
                SectionHeader(title = "إجراءات سريعة", icon = Icons.Outlined.Bolt)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    DashboardQuickAction("إضافة مصروف", Icons.Outlined.Add, Modifier.weight(1f)) { viewModel.setQuickAddSheet(true) }
                    DashboardQuickAction("إضافة طلبية", Icons.Outlined.ContentCut, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.SEWING) }
                    DashboardQuickAction("تصدير تقرير", Icons.Outlined.FileDownload, Modifier.weight(1f)) { viewModel.selectTab(MainNavTab.REPORTS) }
                }
                if (state.settings.quickExpenses.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "المصروف السريع بضغطة واحدة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.settings.quickExpenses.forEach { preset ->
                            AssistChip(
                                onClick = { viewModel.runQuickExpense(preset) },
                                label = {
                                    Text("${preset.icon} ${preset.name} (${MoneyFormat.formatNumberOnly(preset.amountCents)} دج)")
                                },
                                modifier = Modifier.testTag("home_quick_expense_${preset.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                            )
                        }
                    }
                }
            }
        }

        item {
            val budget = state.settings.monthlyFamilyBudgetCents
            val budgetProgress = if (budget > 0L) min(1f, spentSoFar.toFloat() / budget.toFloat()) else 0f
            val budgetDifference = budget - spentSoFar
            val budgetStatusColor = if (budgetDifference < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
            val animatedBudgetProgress by animateFloatAsState(
                targetValue = budgetProgress,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                label = "home_runway_progress"
            )
            SandooqiCard {
                SectionHeader(
                    title = "تنظيم الميزانية",
                    subtitle = "المتبقي من الشهر: $remainingDays يوم • تكفي السيولة قرابة $runwayDays يوم",
                    icon = Icons.Rounded.AccountBalanceWallet
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (budget > 0L) "استهلاك الميزانية" else "لم يتم تحديد سقف شهري",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (budgetDifference < 0L) MaterialTheme.colorScheme.error else if (budgetProgress >= 0.9f) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary).copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = when {
                                budget <= 0L -> "غير محدد"
                                budgetDifference < 0L -> "تجاوز السقف"
                                else -> "${(budgetProgress * 100).toInt()}%"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (budgetDifference < 0L) MaterialTheme.colorScheme.error else if (budgetProgress >= 0.9f) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                        )                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedBudgetProgress },
                    color = if (budgetProgress >= 0.9f || budgetDifference < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                        shape = RoundedCornerShape(visualIdentity.cardRadius.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.075f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.18f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "المصروف حتى الآن",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                cents = spentSoFar,
                                privacyMode = privacy,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = budgetStatusColor.copy(alpha = 0.075f),
                        border = BorderStroke(1.dp, budgetStatusColor.copy(alpha = 0.20f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    budget <= 0L -> "الميزانية الشهرية"
                                    budgetDifference < 0L -> "تجاوز الميزانية"
                                    else -> "المتبقي من الميزانية"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                cents = when {
                                    budget <= 0L -> budget
                                    else -> kotlin.math.abs(budgetDifference)
                                },
                                privacyMode = privacy,
                                style = MaterialTheme.typography.titleSmall,
                                color = budgetStatusColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "السقف الشهري: ${MoneyFormat.formatDzd(budget, privacy)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End).then(if (privacy) Modifier.blur(7.dp) else Modifier)
                )
            }
        }

        // Smart Advisor & Alerts
        item {
            SandooqiCard {
                SectionHeader(
                    title = "العقل المالي – Sandooqi AI",
                    subtitle = "قراءة ذكية لمؤشراتك المالية والورشة",
                    icon = Icons.Rounded.Lightbulb
                )
                Spacer(Modifier.height(10.dp))
                val leadingInsight = when {
                    forecastAtRisk -> "الأولوية الآن: حماية السيولة؛ التوقعات تشير إلى احتمال دخول الرصيد العائلي في المنطقة السالبة."
                    overdueCreditors > 0 -> "لديك التزامات متأخرة. راجع مواعيد السداد قبل اعتماد مصروفات إضافية."
                    expenseGroups.isNotEmpty() -> "أعلى بند إنفاق هذا الشهر هو ${expenseGroups.first().first} بقيمة ${MoneyFormat.formatDzd(expenseGroups.first().second, privacy)}."
                    else -> "ابدأ بتسجيل العمليات بانتظام حتى تصبح التوقعات والتوصيات أكثر دقة."
                }
                val advisorInsights = buildList {
                    add(leadingInsight)
                    if (unusualCategoryIncreases.isNotEmpty()) {
                        add("راجع بند ${unusualCategoryIncreases.first().first}؛ فقد ارتفع إنفاقه مقارنة بالفترة نفسها من الشهر الماضي.")
                    }
                    if (expenseChangePct != null && previousPeriodExpenses > 0L) {
                        add(
                            if (expenseChangePct > 0) "المصروفات أعلى بنسبة $expenseChangePct% من الفترة نفسها الشهر الماضي؛ راجع المشتريات القادمة."
                            else if (expenseChangePct < 0) "المصروفات أقل بنسبة ${kotlin.math.abs(expenseChangePct)}% من الفترة نفسها الشهر الماضي؛ حافظ على هذا التوازن."
                            else "المصروفات مساوية للفترة نفسها الشهر الماضي؛ واصل متابعة البنود الرئيسية."
                        )
                    }
                    if (state.billSpikes.isNotEmpty()) {
                        val spike = state.billSpikes.first()
                        add("فاتورة ${spike.name} أعلى بنسبة ${spike.increasePct}%؛ تحقق من سبب الزيادة.")
                    }
                    if (overdueOrders > 0) {
                        add("تابع $overdueOrders طلبيات متأخرة وحدّث مواعيد تسليمها.")
                    }
                    if (state.lowStockMaterialsCount > 0) {
                        add("راجع مخزون الخياطة؛ هناك ${state.lowStockMaterialsCount} مواد عند الحد الأدنى.")
                    }
                }.distinct()
                var insightIndex by remember(advisorInsights) { mutableIntStateOf(0) }
                LaunchedEffect(advisorInsights) {
                    if (advisorInsights.size > 1) {
                        while (true) {
                            delay(6500)
                            insightIndex = (insightIndex + 1) % advisorInsights.size
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(visualIdentity.cardRadius.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "التوصية الأهم الآن",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Crossfade(
                            targetState = advisorInsights[insightIndex.coerceIn(advisorInsights.indices)],
                            label = "advisor-insight-transition"
                        ) { insight ->
                            Text(
                                text = insight,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = if (privacy) Modifier.blur(7.dp) else Modifier
                            )
                        }
                        Text(
                            text = "توصية مبنية على البيانات المسجلة داخل التطبيق، وليست نصيحة مالية مضمونة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "مقارنة المصروفات مع الشهر الماضي",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "مقارنة أول $dayOfMonth أيام من الشهر الحالي بالفترة نفسها من الشهر السابق",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("هذا الشهر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(currentPeriodExpenses, privacy, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("الشهر السابق", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(previousPeriodExpenses, privacy, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Text(
                            text = when {
                                previousPeriodExpenses <= 0L -> "لا توجد بيانات كافية للمقارنة عن الفترة السابقة."
                                expenseChangePct != null && expenseChangePct > 0 -> "المصروفات أعلى بنسبة $expenseChangePct% من الفترة نفسها الشهر الماضي."
                                expenseChangePct != null && expenseChangePct < 0 -> "المصروفات أقل بنسبة ${kotlin.math.abs(expenseChangePct)}% من الفترة نفسها الشهر الماضي."
                                else -> "المصروفات مساوية للفترة نفسها الشهر الماضي."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                previousPeriodExpenses <= 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                                expenseChangePct != null && expenseChangePct > 0 -> MaterialTheme.colorScheme.error
                                expenseChangePct != null && expenseChangePct < 0 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                if (unusualCategoryIncreases.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.32f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f))
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.QueryStats, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "بنود تستحق الانتباه",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                "أعلى الزيادات مقارنة بالفترة نفسها من الشهر الماضي:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            unusualCategoryIncreases.forEach { (name, current, previous) ->
                                val pct = if (previous > 0L) ((current - previous).toDouble() / previous.toDouble() * 100).toInt() else null
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (pct == null) "إنفاق جديد خلال هذه الفترة" else "زيادة $pct% عن الفترة السابقة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Text(
                                        MoneyFormat.formatDzd(current, false),
                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Text(
                                "هذه مؤشرات للمراجعة وليست دليلاً على وجود خطأ في الإنفاق.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "توقع الخزينة العائلية بناءً على الديون والالتزامات ذات المواعيد المسجلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdvisorAlertRow(
                        text = "الرصيد المتوقع بعد 7 أيام: ${MoneyFormat.formatDzd(state.familyForecast7Days.projectedBalanceCents, privacy)}",
                        color = if (state.familyForecast7Days.projectedBalanceCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        onClick = { viewModel.selectTab(MainNavTab.DEBTS) },
                        privacy = privacy
                    )
                    AdvisorAlertRow(
                        text = "الرصيد المتوقع بعد 30 يوماً: ${MoneyFormat.formatDzd(state.familyForecast30Days.projectedBalanceCents, privacy)}",
                        color = if (state.familyForecast30Days.projectedBalanceCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        onClick = { viewModel.selectTab(MainNavTab.DEBTS) },
                        privacy = privacy
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("تقدير الرصيد حتى نهاية الشهر", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            MoneyText(monthEndForecast.projectedBalanceCents, privacy, style = MaterialTheme.typography.headlineSmall, color = if (monthEndForecast.projectedBalanceCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("التزامات وديون متوقعة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    MoneyText(monthEndForecast.scheduledOutflowsCents, privacy, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("تحصيلات مسجلة متوقعة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    MoneyText(monthEndForecast.scheduledInflowsCents, privacy, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Text("يشمل الديون ذات تاريخ الاستحقاق والالتزامات الشهرية غير المسددة حتى نهاية الشهر. لا يفترض مصروفات أو إيرادات مستقبلية غير مسجلة، لذلك قد يختلف الرصيد الفعلي.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (forecastAtRisk) {
                        AdvisorAlertRow(
                            text = "تنبيه: قد يصبح الرصيد العائلي سالباً خلال فترة التوقع؛ راجع الديون والالتزامات قبل إضافة مصروفات جديدة.",
                            color = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                        )
                    }
                    if (overdueCreditors > 0) {
                        AdvisorAlertRow(
                            text = "لديك $overdueCreditors ديون متأخرة السداد تستحق المراجعة.",
                            color = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                        )
                    }
                    state.billSpikes.take(2).forEach { spike ->
                        AdvisorAlertRow(
                            text = "ارتفاع غير معتاد في ${spike.name} بنسبة +${spike.increasePct}%.",
                            color = MaterialTheme.colorScheme.tertiary,
                            onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
                        )                    }
                    if (overdueOrders > 0) {
                        AdvisorAlertRow(
                            text = "هناك $overdueOrders طلبيات تجاوزت موعد التسليم؛ حدّث مواعيدها أو سجّل إنجازها.",
                            color = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                        )
                    }
                    if (state.dueTodayOrdersCount > 0) {
                        AdvisorAlertRow(
                            text = "يوجد ${state.dueTodayOrdersCount} طلبيات خياطة موعد تسليمها اليوم.",
                            color = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                        )
                    }
                    if (state.lowStockMaterialsCount > 0) {
                        AdvisorAlertRow(
                            text = "${state.lowStockMaterialsCount} مواد في مخزون الخياطة وصلت للحد الأدنى.",
                            color = MaterialTheme.colorScheme.tertiary,
                            onClick = { viewModel.selectTab(MainNavTab.SEWING) }
                        )
                    }
                    if (overdueCreditors == 0 && !forecastAtRisk && state.billSpikes.isEmpty() && overdueOrders == 0 && state.dueTodayOrdersCount == 0 && state.lowStockMaterialsCount == 0) {
                        AdvisorAlertRow(
                            text = "الوضع المالي مستقر! استمر في تخصيص نسبة من الفائض للادخار.",
                            color = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.selectTab(MainNavTab.BUDGET) }
                        )
                    }
                }
            }
        }

        // Three account balances with distinct, accessible visual identities.
        item {
            SandooqiCard {
                SectionHeader(
                    title = "تفصيل الأرصدة",
                    subtitle = "الحساب الرئيسي وحساب الخياطة",
                    icon = Icons.Rounded.AccountBalanceWallet
                )
                Spacer(Modifier.height(12.dp))
                // Legacy personal movements are already folded into the main account.
                HomeAccountTile(
                    label = "العائلي",
                    amount = rep.family.balanceCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.Groups,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp)
                ) { viewModel.selectTab(MainNavTab.TREASURY) }
                HomeAccountTile(
                    label = "الخياطة",
                    amount = rep.sewing.balanceCents,
                    privacy = privacy,
                    accent = MaterialTheme.colorScheme.error,
                    icon = Icons.Rounded.ContentCut,
                    modifier = Modifier.fillMaxWidth()
                ) { viewModel.selectTab(MainNavTab.SEWING) }
            }
        }

        // Latest activity: newest transactions first.
        item {
            val latestTransactions = state.transactions
                .sortedByDescending { it.createdAt }
                .take(5)
            SandooqiCard {
                SectionHeader(
                    title = "آخر العمليات",
                    subtitle = "أحدث خمس حركات مسجلة",
                    icon = Icons.Rounded.History
                )
                Spacer(Modifier.height(8.dp))
                if (latestTransactions.isEmpty()) {
                    Text(
                        text = "لا توجد عمليات مسجلة بعد",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        latestTransactions.forEachIndexed { index, transaction ->
                            val isIncome = transaction.type == "in"
                            val isTransfer = transaction.type == "transfer"
                            val accent = when {
                                isIncome -> MaterialTheme.colorScheme.secondary
                                isTransfer -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.error
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            listOf(
                                                accent.copy(alpha = 0.075f),
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = SandooqiGlyphShape(visualIdentity),
                                    color = accent.copy(alpha = 0.12f)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isIncome -> Icons.Rounded.TrendingUp
                                            isTransfer -> Icons.Rounded.SwapHoriz
                                            else -> Icons.Rounded.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.padding(9.dp).size(20.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = transaction.name.ifBlank { "عملية مالية" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                    Text(
                                        text = "${transaction.dateISO} • " + when {
                                            isIncome -> "إيراد"
                                            isTransfer -> "تحويل"
                                            else -> "مصروف"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = accent.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.16f))
                                ) {
                                    Text(
                                        text = (if (isIncome) "+" else if (isTransfer) "" else "−") +
                                            MoneyFormat.formatDzd(transaction.amountCents, privacy),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                                        color = accent,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                }
                            }
                            if (index < latestTransactions.lastIndex) {
                                Spacer(Modifier.height(1.dp))
                            }
                        }
                    }
                }
            }
        }

        // Family Members Summary
        item {
            SandooqiCard {
                SectionHeader(
                    title = "مصاريف أفراد العائلة",
                    subtitle = "مجموع مصاريف الشهر لكل فرد",
                    icon = Icons.Rounded.Groups
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    memberExpenses.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEachIndexed { index, (name, total) ->
                                val memberAccent = if (index == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                }
                                StatTile(
                                    label = name,
                                    value = MoneyFormat.formatDzd(total, privacy),
                                    accentColor = memberAccent,
                                    containerColor = memberAccent.copy(alpha = 0.12f),
                                    modifier = Modifier.weight(1f).clickable { viewModel.selectTab(MainNavTab.DEBTS) },
                                    privacyMode = privacy
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        item {
            SectionPdfExportButton(
                title = "الرئيسية",
                fileName = "Hisabati_Home_${state.currentYM}.pdf",
                details = buildList {
                    val report = state.currentReport
                    add("الثروة الإجمالية: ${MoneyFormat.formatDzd(report.combinedBalanceCents + state.totalSavingsCents, false)}")
                    add("إجمالي أرصدة الحسابات: ${MoneyFormat.formatDzd(report.combinedBalanceCents, false)}")
                    add("إجمالي المدخرات: ${MoneyFormat.formatDzd(state.totalSavingsCents, false)}")
                    add("الفترة: ${DateUtils.formatYM(state.currentYM)}")
                    add("إجمالي الرصيد: ${MoneyFormat.formatDzd(report.combinedBalanceCents, false)}")
                    add("إجمالي المداخيل: ${MoneyFormat.formatDzd(report.combinedIncomeCents, false)}")
                    add("المصروف النقدي: ${MoneyFormat.formatDzd(report.combinedOutCashCents, false)}")
                    add("المصروف المسجل: ${MoneyFormat.formatDzd(report.combinedRecordedExpenseCents, false)}")
                    add("صافي التدفق: ${MoneyFormat.formatDzd(report.combinedNetFlowCents, false)}")
                    listOf(report.family, report.sewing).forEach { account ->
                        add("")
                        add(account.title)
                        add("الرصيد الافتتاحي: ${MoneyFormat.formatDzd(account.openingCents, false)}")
                        add("المداخيل: ${MoneyFormat.formatDzd(account.externalIncomeCents, false)}")
                        add("المصروف النقدي: ${MoneyFormat.formatDzd(account.cashOutCents, false)}")
                        add("التحويلات الواردة: ${MoneyFormat.formatDzd(account.transferInCents, false)}")
                        add("التحويلات الصادرة: ${MoneyFormat.formatDzd(account.transferOutCents, false)}")
                        add("الرصيد النهائي: ${MoneyFormat.formatDzd(account.balanceCents, false)}")
                    }
                    add("")
                    add("تفاصيل الحركات المالية")
                    state.transactions.filter { it.ym == state.currentYM }.sortedBy { it.dateISO }.forEach { tx ->
                        add("${tx.dateISO} | ${tx.name} | ${tx.category} | ${if (tx.type == "in") "وارد" else if (tx.type == "out") "صادر" else "تحويل"} | ${MoneyFormat.formatDzd(tx.amountCents, false)}")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}



@Composable
fun FamilyBalanceAuditCard(
    report: com.example.domain.MonthlyCashReport,
    history: List<Pair<String, Long>>,
    privacy: Boolean
) {
    val family = report.family
    val salary = report.salary1Cents + report.salary2Cents
    val otherIncome = (family.externalIncomeCents - salary).coerceAtLeast(0L)
    SandooqiCard {
        SectionHeader(
            title = "كشف تكوين الرصيد العائلي",
            subtitle = "اعرف كيف تكوّن الرصيد الحالي ومن أين جاء المرحّل",
            icon = Icons.Rounded.AccountBalance
        )
        Spacer(Modifier.height(10.dp))
        FamilyAuditLine("الرصيد المرحّل من الفترات السابقة", family.openingCents, privacy)
        FamilyAuditLine("الراتب المسجل هذا الشهر", salary, privacy, MaterialTheme.colorScheme.secondary)
        FamilyAuditLine("مداخيل أخرى هذا الشهر", otherIncome, privacy, MaterialTheme.colorScheme.secondary)
        FamilyAuditLine("تحويلات واردة", family.transferInCents, privacy, MaterialTheme.colorScheme.secondary)
        FamilyAuditLine("المصروفات والسحوبات النقدية", family.cashOutCents, privacy, MaterialTheme.colorScheme.error)
        FamilyAuditLine("تحويلات صادرة", family.transferOutCents, privacy, MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(8.dp))
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الرصيد العائلي الحالي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            MoneyText(family.balanceCents, privacy, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "تطور الرصيد في الأشهر السابقة",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            history.forEach { (month, balance) ->
                FamilyAuditLine("نهاية ${DateUtils.formatYM(month)}", balance, privacy)
            }
        } else {            Spacer(Modifier.height(8.dp))
            Text(
                "لا توجد سجلات مالية عائلية قبل هذا الشهر.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FamilyAuditLine(
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            softWrap = true
        )
        MoneyText(
            cents = amount,
            privacyMode = privacy,
            modifier = Modifier.widthIn(max = 148.dp),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}

@Composable
private fun HomeAccountTile(
    label: String,
    amount: Long,
    accountBalance: Long? = null,
    savingsAmount: Long? = null,
    privacy: Boolean,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val hero = label == "الثروة الإجمالية"
    val formattedLength = if (privacy) 8 else MoneyFormat.formatDzd(amount, false).length
    val amountSize = when {
        formattedLength > 17 -> if (hero) 22.sp else 15.sp
        formattedLength > 14 -> if (hero) 25.sp else 17.sp
        formattedLength > 11 -> if (hero) 29.sp else 19.sp
        else -> if (hero) 34.sp else 22.sp
    }
    val shape = RoundedCornerShape(if (hero) 22.dp else 18.dp)
    Surface(
        modifier = modifier
            .heightIn(min = if (hero) 184.dp else 138.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (hero) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (hero) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else accent.copy(alpha = 0.55f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            Modifier.fillMaxWidth().padding(if (hero) 18.dp else 13.dp),
            verticalArrangement = Arrangement.spacedBy(if (hero) 12.dp else 9.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(if (hero) 42.dp else 36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hero) MaterialTheme.colorScheme.primary else accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = if (hero) MaterialTheme.colorScheme.onPrimary else accent, modifier = Modifier.size(if (hero) 24.dp else 21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(label, color = if (hero) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, fontFamily = AlexandriaDisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = if (hero) 16.sp else 13.sp)
                    if (hero) Text("أرصدة الحسابات والمدخرات", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
                }
                if (hero) Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            MoneyText(
                cents = amount,
                privacyMode = privacy,
                style = (if (hero) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge).copy(
                    fontFamily = AlexandriaDisplayFontFamily,
                    fontSize = amountSize,
                    lineHeight = amountSize * 1.2f,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (hero) MaterialTheme.colorScheme.onPrimaryContainer else accent
            )
            if (hero) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("أرصدة الحسابات", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
                        MoneyText(accountBalance ?: amount, privacy, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
                    }
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("إجمالي المدخرات", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                        MoneyText(savingsAmount ?: 0L, privacy, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceEnergyOrb(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "الثروة الإجمالية", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun HomeDashboardBanner(monthLabel: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(17.dp))
                    Text("حساباتي V4 Emerald", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Text("لوحة التحكم", color = MaterialTheme.colorScheme.onPrimaryContainer, fontFamily = AlexandriaDisplayFontFamily, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text("نظرة واضحة على أموالك وأعمالك", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                Surface(shape = RoundedCornerShape(9.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                        Text(monthLabel, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(34.dp))
            }
        }
    }
}

@Composable
private fun HomeFeatureTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val subtitle = when (label) {
        "الخياطة" -> "إدارة الورشة والطلبات"
        "الخزينة" -> "الأرصدة والحسابات"
        "المعاملات" -> "حركة الأموال اليومية"
        "مصروف العائلة" -> "النفقات والمشتريات"
        "التقارير" -> "تحليل الأداء المالي"
        "تنظيم الميزانية" -> "خططك وأهدافك المالية"
        else -> "إدارة ومتابعة"
    }
    Surface(
        modifier = modifier.heightIn(min = 76.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.62f))
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(accent), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, color = MaterialTheme.colorScheme.onSurface, fontFamily = AlexandriaDisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp)
            }
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = accent)
        }
    }
}

@Composable
private fun HomeMetricCard(
    label: String,
    amount: Long,
    privacy: Boolean,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val formattedLength = if (privacy) 8 else MoneyFormat.formatDzd(amount, false).length
    val amountFontSize = when {
        formattedLength > 17 -> 14.sp
        formattedLength > 14 -> 16.sp
        formattedLength > 11 -> 18.sp
        else -> 21.sp
    }
    Surface(
        modifier = modifier.heightIn(min = 132.dp),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.58f)),
        tonalElevation = 2.dp,
        shadowElevation = 7.dp
    ) {
        Column(
            Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(accent), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(21.dp))
                }
                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.copy(fontFamily = AlexandriaDisplayFontFamily), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
            }
            MoneyText(
                cents = amount,
                privacyMode = privacy,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = amountFontSize, lineHeight = amountFontSize * 1.2f, fontWeight = FontWeight.ExtraBold),
                color = accent
            )
        }
    }
}

@Composable
private fun HeroMiniPill(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(31.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    label,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Text(
                    value,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    softWrap = true
                )
            }
        }
    }
}

@Composable
private fun AdvisorAlertRow(text: String, color: Color, onClick: () -> Unit, privacy: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.075f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.34f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Icon(
                Icons.Rounded.ChevronLeft,
                contentDescription = "عرض التفاصيل",
                tint = color,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun ShortcutChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val tileShape = MaterialTheme.shapes.large
    Surface(
        shape = tileShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.34f)),
        modifier = modifier
            .heightIn(min = 86.dp)
            .clip(tileShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.19f),
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 700f)
                        )
                    )
            )
            // Soft top reflection gives the shortcut a raised, glass-like finish.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.White.copy(alpha = 0.58f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(7.dp, RoundedCornerShape(17.dp), clip = false)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.98f),
                                    accentColor.copy(alpha = 0.70f),
                                    accentColor.copy(alpha = 0.88f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(150f, 170f)
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.48f),
                            RoundedCornerShape(17.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )
                }
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpenseDonutCard(
    breakdown: List<Pair<String, Long>>,
    totalCents: Long,
    privacy: Boolean,
    onClick: () -> Unit
) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondary
    )
    val chartTransition = rememberInfiniteTransition(label = "expense-donut-energy")
    val pulse by chartTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "expense-donut-pulse"
    )
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "expense-donut-reveal"
    )
    SandooqiCard {
        SectionHeader(
            title = "توزيع مصروفات الشهر",
            subtitle = "تفصيل مصروفات الحساب الرئيسي والخياطة حسب التصنيف",
            icon = Icons.Rounded.PieChart
        )
        Spacer(Modifier.height(14.dp))
        if (breakdown.isEmpty() || totalCents <= 0L) {
            Text(
                "لا توجد مصروفات مسجلة لهذا الشهر",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(142.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        var angle = -90f
                        val strokeWidth = 17.dp.toPx() * pulse
                        breakdown.forEachIndexed { i, entry ->
                            val sweep = entry.second.toFloat() / totalCents.toFloat() * 360f
                            if (sweep > 0f) {
                                drawArc(
                                    color = colors[i % colors.size].copy(alpha = 0.16f),
                                    startAngle = angle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth + 9.dp.toPx())
                                )
                                drawArc(
                                    color = colors[i % colors.size],
                                    startAngle = angle,
                                    sweepAngle = sweep * reveal,
                                    useCenter = false,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                                    )
                                )
                            }
                            angle += sweep
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "إجمالي المصروف",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(
                            cents = totalCents,
                            privacyMode = privacy,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    breakdown.forEachIndexed { i, entry ->
                        val percentage = (entry.second * 100L / totalCents).coerceIn(0L, 100L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors[i % colors.size])
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    entry.first,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    softWrap = true
                                )
                                Text(
                                    MoneyFormat.formatDzd(entry.second, false),
                                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                            Text(
                                "$percentage%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors[i % colors.size],
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        TextButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("عرض جميع المصاريف والعمليات")
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
        }
    }
}
@Composable
private fun DashboardQuickAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}
