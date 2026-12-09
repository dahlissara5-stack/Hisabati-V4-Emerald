package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import com.example.ui.components.MoneyText
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BalanceSummaryCalculator
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.domain.LedgerCalculator
import com.example.data.local.ObligationEntity
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import com.example.ui.theme.SandooqiPalettes

@Composable
fun FintechDashboardScreen(state: SandooqiUiState, viewModel: SandooqiViewModel) {
    val report = state.currentReport
    val mainAccountBalanceCents = report.family.balanceCents
    val reservedBudgetCents = state.budgetEnvelopeBalances.values.sumOf { it.coerceAtLeast(0L) }
    val availableMainBalanceCents = BalanceSummaryCalculator.availableMainBalanceCents(
        mainAccountBalanceCents, state.budgetEnvelopeBalances.values
    )
    // Goal deposits have already reduced account cash; add the savings asset exactly once.
    val totalWealthCents = BalanceSummaryCalculator.totalWealthCents(
        mainAccountBalanceCents, report.sewing.balanceCents, state.totalSavingsCents
    )
    val accountBalancesCents = mainAccountBalanceCents + report.sewing.balanceCents
    // Monthly dashboard breakdown uses actual cash-out transactions, not lifetime debt totals.
    val monthlyTransactions = state.transactions.filter { it.ym == state.currentYM && it.type == "out" }
    val totalPaidDebtCents = monthlyTransactions.asSequence()
        .filter {
            !LedgerCalculator.isInternalTransfer(it) &&
                (it.category == "debt_payment" || it.name.startsWith("تسديد "))
        }
        .sumOf { it.amountCents.coerceAtLeast(0L) }
    val monthlyServicesCents = monthlyTransactions.asSequence()
        .filter { it.category == "srv" && !LedgerCalculator.isInternalTransfer(it) }
        .sumOf { it.amountCents.coerceAtLeast(0L) }
    val monthlyFacilityCents = monthlyTransactions.asSequence()
        .filter { it.category == "fac" && !LedgerCalculator.isInternalTransfer(it) }
        .sumOf { it.amountCents.coerceAtLeast(0L) }
    val pendingMonthlyObligation = remember { mutableStateOf<ObligationEntity?>(null) }
    val isDarkDashboard = state.settings.darkMode
    val dashboardBackground = MaterialTheme.colorScheme.background
    val activePalette = SandooqiPalettes.resolve(state.settings.themeStyle)
    val dashboardGradient = if (activePalette.key == "emerald") {
        if (isDarkDashboard) {
            listOf(activePalette.darkHeaderStart, activePalette.darkHeaderEnd, activePalette.darkSecondary)
        } else {
            listOf(activePalette.headerStart, activePalette.headerEnd, activePalette.lightSecondary)
        }
    } else if (isDarkDashboard) {
        listOf(activePalette.darkHeaderStart, activePalette.darkHeaderEnd, activePalette.darkSecondary)
    } else {
        listOf(activePalette.headerStart, activePalette.headerEnd, activePalette.lightSecondary)
    }
    // Ordinary dashboard surfaces use the active Material palette in both themes.
    val dashboardSurface = MaterialTheme.colorScheme.surface
    val dashboardBorder = MaterialTheme.colorScheme.outline
    val dashboardAccent = MaterialTheme.colorScheme.secondary
    val dashboardIdentityAccents = if (isDarkDashboard) {
        listOf(
            activePalette.darkHeaderStart,
            activePalette.darkHeaderEnd,
            activePalette.darkSecondary
        )
    } else {
        listOf(
            activePalette.headerStart,
            activePalette.headerEnd,
            activePalette.lightSecondary
        )
    }
    val openOrders = state.orders.filter { !it.isCancelled }
    val activeOrders = openOrders.count { !it.isDone }
    val completedOrders = openOrders.count { it.isDone }
    val overdueOrders = openOrders.count {
        !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < DateUtils.todayISO()
    }
    val progress = if (openOrders.isEmpty()) 0f else completedOrders.toFloat() / openOrders.size.toFloat()
    val familyExpensePeople = listOf("إسلام", "محمد", "يوسف", "نعيمة")
    val familyExpensesByPerson = state.transactions
        .asSequence()
        .filter { it.ym == state.currentYM && it.accountId == "family" && it.type == "out" && it.personName in familyExpensePeople }
        .groupBy { it.personName }
        .mapValues { (_, entries) -> entries.sumOf { it.amountCents } }

    // Match TreasuryScreen expense-summary rules: current month, same account scope,
    // no internal transfers, include credit purchases, and use expenseCategory with category fallback.
    // Debt repayments, services and facility installments are displayed in separate rows below.
    val dashboardExpenseBreakdown = state.transactions
        .filter { tx ->
            tx.ym == state.currentYM &&
                tx.accountId in setOf("family", "personal", "sewing") &&
                !LedgerCalculator.isInternalTransfer(tx) &&
                tx.category !in setOf("debt_payment", "srv", "fac") &&
                !tx.name.startsWith("تسديد ") &&
                (tx.isCreditPurchase || tx.type == "out")
        }
        .groupBy { tx ->
            tx.expenseCategory.trim().ifBlank {
                tx.category.trim().takeIf { it != "debt_payment" }.orEmpty().ifBlank { "غير مصنف" }
            }
        }
        .map { (name, entries) -> name to entries.sumOf { it.amountCents } }
        .sortedByDescending { it.second }
    val dashboardAdvisorInsights = buildList {
        add(
            when {
                overdueOrders > 0 -> "لديك $overdueOrders طلبيات متأخرة؛ راجع مواعيد التسليم."
                dashboardExpenseBreakdown.isNotEmpty() -> "أعلى بند إنفاق هذا الشهر: ${dashboardExpenseBreakdown.first().first}."
                else -> "سجّل عملياتك بانتظام لتحصل على قراءة مالية أدق."
            }
        )
        if (state.billSpikes.isNotEmpty()) {
            val spike = state.billSpikes.first()
            add("فاتورة ${spike.name} أعلى بنسبة ${spike.increasePct}٪؛ تحقق من سبب الزيادة.")
        }
        if (state.lowStockMaterialsCount > 0) add("تنبيه للمخزون: ${state.lowStockMaterialsCount} مواد خياطة وصلت إلى الحد الأدنى.")
        if (activeOrders > 0) add("لديك $activeOrders طلبات قيد التنفيذ؛ تابع تقدمها ومواعيدها.")
        if (report.combinedNetFlowCents < 0L) add("صافي الحركة لهذا الشهر سالب؛ راجع المصروفات قبل الالتزامات الجديدة.")
    }.distinct()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(dashboardBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            dashboardGradient
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 17.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "حساباتي V4 Emerald",
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                "لوحة التحكم",
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        "كل أموالك وأعمالك في مكان واحد",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "نظرة سريعة على الحسابات والحركة اليومية",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        dashboardIdentityAccents.forEach { tint ->
                            Box(
                                Modifier
                                    .size(width = 28.dp, height = 5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(tint)
                            )
                        }
                    }
                }
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(76.dp)
                )
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(Color(0xFF13C98A).copy(alpha = 0.62f), Color(0xFF168BFF).copy(alpha = 0.42f), dashboardBorder))
                ),
                tonalElevation = 2.dp,
                shadowElevation = 7.dp,
                onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                dashboardGradient
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إجمالي الثروة", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        BalanceEnergyOrb(modifier = Modifier.size(54.dp))
                    }
                    MoneyText(
                        cents = totalWealthCents,
                        privacyMode = state.settings.privacyMode,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, lineHeight = 36.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("أرصدة الحسابات", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium)
                            Text(
                                MoneyFormat.formatDzd(accountBalancesCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("إجمالي المدخرات", color = Color(0xFF9FE8FF), style = MaterialTheme.typography.labelMedium)
                            Text(
                                MoneyFormat.formatDzd(state.totalSavingsCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = Color(0xFF9FE8FF),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("المحجوز لتنظيم الميزانية", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium)
                            Text(
                                MoneyFormat.formatDzd(reservedBudgetCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("المتاح فعلياً بعد التخصيص", color = Color(0xFF86EFAC), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(
                                MoneyFormat.formatDzd(availableMainBalanceCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = Color(0xFF86EFAC),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.13f))
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(18.dp))
                                Text("الراتب", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                MoneyFormat.formatDzd(report.family.balanceCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = Color.White,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text("الحساب الرئيسي", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.13f))
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.ContentCut, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(18.dp))
                                Text("الخياطة", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                MoneyFormat.formatDzd(report.sewing.balanceCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = Color.White,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text("حساب الورشة", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اضغط لفتح تفاصيل الخزينة", color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.labelSmall)
                        Icon(Icons.Outlined.ArrowBack, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 1.dp,
                shadowElevation = 3.dp
            ) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تفصيل الأرصدة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Text("الحسابات الفعلية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AccountBalanceLine(
                        title = report.family.title,
                        amount = report.family.balanceCents,
                        icon = Icons.Outlined.Home,
                        tint = dashboardAccent,
                        privacy = state.settings.privacyMode
                    )
                    HorizontalDivider(color = dashboardBorder.copy(alpha = 0.75f))
                    AccountBalanceLine(
                        title = report.sewing.title,
                        amount = report.sewing.balanceCents,
                        icon = Icons.Outlined.ContentCut,
                        tint = com.example.ui.theme.FintechGreen,
                        privacy = state.settings.privacyMode
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إجراءات سريعة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardAction("إضافة مصروف", Icons.Outlined.Add, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.setQuickAddSheet(true) }
                    DashboardAction("إضافة طلبية", Icons.Outlined.ContentCut, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.SEWING) }
                    DashboardAction("تصدير تقرير", Icons.Outlined.FileDownload, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.REPORTS) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStat(
                    label = "الإيرادات",
                    amount = report.combinedIncomeCents,
                    icon = Icons.Outlined.TrendingUp,
                    accent = com.example.ui.theme.FintechGreen,
                    surface = dashboardSurface,
                    border = dashboardBorder,
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.TREASURY) }
                )
                DashboardStat(
                    label = "مصروف العائلة",
                    amount = report.family.recordedExpenseCents,
                    icon = Icons.Outlined.Home,
                    accent = MaterialTheme.colorScheme.error,
                    surface = dashboardSurface,
                    border = dashboardBorder,
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStat(
                    label = "مصروف الخياطة",
                    amount = report.sewing.recordedExpenseCents,
                    icon = Icons.Outlined.ContentCut,
                    accent = MaterialTheme.colorScheme.tertiary,
                    surface = dashboardSurface,
                    border = dashboardBorder,
                    privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
                )
                DashboardStat(label = "صافي الحركة", amount = report.combinedNetFlowCents, icon = Icons.Outlined.AccountBalance,
                    accent = if (report.combinedNetFlowCents >= 0L) com.example.ui.theme.FintechGreen else MaterialTheme.colorScheme.error,
                    surface = dashboardSurface, border = dashboardBorder, privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f), onClick = { viewModel.selectTab(MainNavTab.REPORTS) })
            }
        }
        item {
            DashboardStat(
                label = "ديون مستحقة",
                amount = state.openHomeAndBillDebtsCents + state.unpaidObligationsCents,
                icon = Icons.Outlined.ReceiptLong,
                accent = MaterialTheme.colorScheme.error,
                surface = dashboardSurface,
                border = dashboardBorder,
                privacy = state.settings.privacyMode,
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
            )
        }
        item {
            DashboardExpenseDetails(
                purchasesCents = dashboardExpenseBreakdown.sumOf { it.second },
                debtPaymentsCents = totalPaidDebtCents,
                servicesCents = monthlyServicesCents,
                facilityCents = monthlyFacilityCents,
                privacy = state.settings.privacyMode,
                onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
            )
        }
        item {
            DashboardExpenseDonut(
                breakdown = dashboardExpenseBreakdown,
                totalCents = dashboardExpenseBreakdown.sumOf { it.second },
                privacy = state.settings.privacyMode,
                onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
            )
        }
        item {
            DashboardSmartAdvisor(insights = dashboardAdvisorInsights, privacy = state.settings.privacyMode)
        }
        item {
            Surface(modifier = Modifier.fillMaxWidth(), color = dashboardSurface, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder), tonalElevation = 0.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("ملخص الشهر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(state.currentYM, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val income = report.combinedIncomeCents.coerceAtLeast(0L)
                    val expense = report.combinedRecordedExpenseCents.coerceAtLeast(0L)
                    val total = (income + expense).coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الإيرادات", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormat.formatDzd(income, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.FintechGreen, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(progress = income.toFloat() / total.toFloat(), modifier = Modifier.fillMaxWidth().height(8.dp), color = com.example.ui.theme.FintechGreen, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المصروفات المسجلة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormat.formatDzd(expense, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(progress = expense.toFloat() / total.toFloat(), modifier = Modifier.fillMaxWidth().height(8.dp), color = MaterialTheme.colorScheme.error, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    }
                    HorizontalDivider(color = dashboardBorder)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("الادخار المسجل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormat.formatDzd(state.totalSavingsCents, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("مستحقات لك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val receivables = state.receivableGroups.sumOf { it.remainingCents } + state.openRentReceivablesCents
                            Text(MoneyFormat.formatDzd(receivables, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, fontWeight = FontWeight.Bold, color = com.example.ui.theme.FintechGreen)
                        }
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 0.dp
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "تقرير مصروف العائلة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(state.currentYM, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    familyExpensePeople.forEachIndexed { index, person ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(person, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                MoneyFormat.formatDzd(familyExpensesByPerson[person] ?: 0L, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = dashboardAccent
                            )
                        }
                        if (index != familyExpensePeople.lastIndex) HorizontalDivider(color = dashboardBorder.copy(alpha = 0.65f))
                    }
                    Text(
                        "تُحتسب المصروفات التي تم تحديد صاحبها عند التسجيل فقط؛ المصروفات العامة والسجلات القديمة غير المصنفة تبقى خارج هذا التفصيل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            if (state.monthlyObligationsDue.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = dashboardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                    tonalElevation = 0.dp
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("تذكير المصروفات الشهرية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("هل تريد تسجيل الالتزامات المستحقة لهذا الشهر؟ لن يُسجّل أي مبلغ قبل تأكيدك.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.monthlyObligationsDue.forEach { obligation ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(obligation.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${MoneyFormat.formatDzd(obligation.amountCents, false)} • ${obligation.creditor.ifBlank { "دون جهة محددة" }}",
                                        modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(onClick = { pendingMonthlyObligation.value = obligation }) {
                                    Text("تسجيل المصروف")
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val overdueDebtGroups = state.creditorGroups.count { it.hasOverdue && it.remainingCents > 0L }
            val alertsCount = overdueOrders + overdueDebtGroups + state.overdueCustomerCount + state.lowStockMaterialsCount + state.dueTodayOrdersCount
            Surface(modifier = Modifier.fillMaxWidth(), color = dashboardSurface, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder), tonalElevation = 0.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("التنبيهات والمتابعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Surface(color = dashboardAccent.copy(alpha = 0.13f), shape = RoundedCornerShape(50)) {
                            Text("$alertsCount تنبيه", modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), color = dashboardAccent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (alertsCount == 0) Text("لا توجد أمور عاجلة حالياً. وضعك محدث.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    else {
                        if (overdueOrders > 0) DashboardAlertLine(Icons.Outlined.Schedule, "$overdueOrders طلبية متأخرة", MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.SEWING) }
                        if (state.dueTodayOrdersCount > 0) DashboardAlertLine(Icons.Outlined.Today, "${state.dueTodayOrdersCount} طلبية موعدها اليوم", dashboardAccent) { viewModel.selectTab(MainNavTab.SEWING) }
                        if (overdueDebtGroups > 0) DashboardAlertLine(Icons.Outlined.WarningAmber, "$overdueDebtGroups جهة لديها ديون متأخرة", MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.DEBTS) }
                        if (state.overdueCustomerCount > 0) DashboardAlertLine(Icons.Outlined.PersonOff, "${state.overdueCustomerCount} زبائن لم يسددوا منذ شهر أو أكثر", MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.DEBTS) }
                        if (state.overdueCustomerDetails.isNotEmpty()) {
                            Column(
                                Modifier.fillMaxWidth().padding(start = 28.dp, top = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                state.overdueCustomerDetails.take(5).forEach { customer ->
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            customer.customerName,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            MoneyFormat.formatDzd(customer.outstandingCents, false),
                                            modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                if (state.overdueCustomerDetails.size > 5) {
                                    Text(
                                        "و${state.overdueCustomerDetails.size - 5} زبائن آخرين",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (state.lowStockMaterialsCount > 0) DashboardAlertLine(Icons.Outlined.Inventory2, "${state.lowStockMaterialsCount} مواد وصلت إلى حد المخزون الأدنى", dashboardAccent) { viewModel.selectTab(MainNavTab.SEWING) }
                    }
                }
            }
        }
        item {
            val latestTransactions = state.transactions.sortedByDescending { it.dateISO }.take(5)
            Surface(modifier = Modifier.fillMaxWidth(), color = dashboardSurface, shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder), tonalElevation = 0.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("آخر العمليات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        TextButton(onClick = { viewModel.selectTab(MainNavTab.REPORTS) }) { Text("عرض الكل") }
                    }
                    if (latestTransactions.isEmpty()) Text("لا توجد عمليات مسجلة بعد", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else latestTransactions.forEachIndexed { index, tx ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val txTint = if (tx.type == "in") com.example.ui.theme.FintechGreen else if (tx.type == "out") MaterialTheme.colorScheme.error else dashboardAccent
                            Surface(shape = CircleShape, color = txTint.copy(alpha = 0.12f), modifier = Modifier.size(36.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(if (tx.type == "in") Icons.Outlined.TrendingUp else if (tx.type == "out") Icons.Outlined.TrendingDown else Icons.Outlined.SwapHoriz, contentDescription = null, tint = txTint, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(tx.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                Text(tx.dateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text((if (tx.type == "in") "+" else if (tx.type == "out") "−" else "") + MoneyFormat.formatDzd(tx.amountCents, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = txTint, maxLines = 1)
                        }
                        if (index < latestTransactions.lastIndex) HorizontalDivider(color = dashboardBorder.copy(alpha = 0.7f))
                    }
                }
            }
        }
        item {
            val workshop = state.workshopSummary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 1.dp,
                shadowElevation = 3.dp
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("الملخص المالي للورشة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("${workshop.totalOrdersCount} طلبية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    WorkshopMoneyLine("قيمة الطلبيات غير الملغاة", workshop.activeSalesCents, MaterialTheme.colorScheme.onSurface, state.settings.privacyMode)
                    WorkshopMoneyLine("المبالغ المحصلة بعد الاسترداد", workshop.collectedNetCents, com.example.ui.theme.FintechGreen, state.settings.privacyMode)
                    WorkshopMoneyLine("المتبقي على الزبائن", workshop.clientReceivablesCents, dashboardAccent, state.settings.privacyMode)
                    WorkshopMoneyLine("تكلفة المواد المسجلة", workshop.activeCostsCents, MaterialTheme.colorScheme.error, state.settings.privacyMode)
                    HorizontalDivider(color = dashboardBorder)
                    WorkshopMoneyLine("الفارق التقديري بعد المواد", workshop.projectedActiveProfitCents, if (workshop.projectedActiveProfitCents >= 0L) com.example.ui.theme.FintechGreen else MaterialTheme.colorScheme.error, state.settings.privacyMode, emphasized = true)
                    Text("مؤشر تقديري وليس ربحاً صافياً؛ يخصم تكلفة المواد المسجلة فقط ولا يشمل أجور العمل أو التشغيل أو الصيانة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 1.dp,
                shadowElevation = 3.dp
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("حالة الطلبيات", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = dashboardAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = if (openOrders.isEmpty()) "لا توجد طلبيات غير ملغاة" else "اكتمل ${completedOrders * 100 / openOrders.size}% من الطلبيات غير الملغاة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WorkshopMetric("جارية", activeOrders)
                        WorkshopMetric("تسليم اليوم", state.dueTodayOrdersCount)
                        WorkshopMetric("متأخرة", overdueOrders)
                    }
                }
            }
        }
    }
    pendingMonthlyObligation.value?.let { obligation ->
        AlertDialog(
            onDismissRequest = { pendingMonthlyObligation.value = null },
            title = { Text("تأكيد تسجيل المصروف") },
            text = {
                Text(
                    "هل تريد تسجيل مصروف ${obligation.name} بمبلغ ${MoneyFormat.formatDzd(obligation.amountCents, false)} لشهر ${DateUtils.formatYM(state.currentYM)}؟",
                    modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.payObligationMonth(
                        obligation,
                        state.currentYM,
                        "home-monthly-${obligation.id}-${state.currentYM}"
                    )
                    pendingMonthlyObligation.value = null
                }) { Text("نعم، سجّل المصروف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingMonthlyObligation.value = null }) { Text("لاحقاً") }
            }
        )
    }
}

@Composable
private fun AccountBalanceLine(title: String, amount: Long, icon: ImageVector, tint: Color, privacy: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(10.dp), color = tint.copy(alpha = 0.12f), modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
        }
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, softWrap = true)
        Text(MoneyFormat.formatDzd(amount, false), modifier = (if (privacy) Modifier.blur(7.dp) else Modifier).weight(0.9f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
private fun DashboardAlertLine(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f), shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, softWrap = true)
            Spacer(Modifier.weight(0.1f))
            Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DashboardAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, surface: Color, border: Color, accent: Color, onClick: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(23.dp))
            }
        }
        Text(label, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall, maxLines = 2, softWrap = true, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun DashboardStat(
    label: String,
    amount: Long,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    surface: Color,
    border: Color,
    privacy: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), border, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)))
        ),
        tonalElevation = 2.dp,
        shadowElevation = 5.dp
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent, MaterialTheme.colorScheme.tertiary)))
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(7.dp, RoundedCornerShape(13.dp), ambientColor = accent.copy(alpha = 0.18f), spotColor = accent.copy(alpha = 0.28f))
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.12f), MaterialTheme.colorScheme.surface)))
                        .then(Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 2, softWrap = true)
            }
            Text(MoneyFormat.formatDzd(amount, false), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
    }
}

@Composable
private fun WorkshopMetric(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value.toString(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 2, softWrap = true, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun WorkshopMoneyLine(label: String, amount: Long, tint: Color, privacy: Boolean, emphasized: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = if (emphasized) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, softWrap = true)
        Text(MoneyFormat.formatDzd(amount, false), modifier = (if (privacy) Modifier.blur(7.dp) else Modifier).weight(0.9f), style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold, color = tint, maxLines = 1, softWrap = false, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}


 
@Composable
private fun DashboardExpenseDetails(
    purchasesCents: Long,
    debtPaymentsCents: Long,
    servicesCents: Long,
    facilityCents: Long,
    privacy: Boolean,
    onClick: () -> Unit
) {
    val total = (purchasesCents + debtPaymentsCents + servicesCents + facilityCents).coerceAtLeast(0L)
    val isAurora = MaterialTheme.colorScheme.primary == Color(0xFF7C3AED) ||
        MaterialTheme.colorScheme.primary == Color(0xFFD8B4FE)
    val auroraViolet = Color(0xFF8B5CF6)
    val auroraPink = Color(0xFFE74778)
    val auroraCoral = Color(0xFFFF8066)
    val auroraGold = Color(0xFFFFC857)
    val rows = listOf(
        Triple("الخضر والمشتريات وغيرها", purchasesCents, if (isAurora) auroraViolet else Color(0xFF24B8F2)) to Icons.Outlined.ShoppingBasket,
        Triple("الديون المسددة", debtPaymentsCents, if (isAurora) auroraPink else Color(0xFF20C997)) to Icons.Outlined.AccountBalanceWallet,
        Triple("الخدمات", servicesCents, if (isAurora) auroraCoral else Color(0xFFFFB547)) to Icons.Outlined.Handyman,
        Triple("الفاسيليتي", facilityCents, if (isAurora) auroraGold else Color(0xFFB58AFF)) to Icons.Outlined.CalendarMonth
    )
    val cardBorder = if (isAurora) {
        Brush.linearGradient(listOf(auroraViolet.copy(alpha = 0.68f), auroraPink.copy(alpha = 0.58f), auroraGold.copy(alpha = 0.62f)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF24B8F2).copy(alpha = 0.55f), Color(0xFF20C997).copy(alpha = 0.42f), MaterialTheme.colorScheme.outline))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(if (isAurora) 1.35.dp else 1.dp, cardBorder),
        tonalElevation = if (isAurora) 3.dp else 2.dp,
        shadowElevation = if (isAurora) 8.dp else 5.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .background(
                    if (isAurora) Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            auroraViolet.copy(alpha = 0.055f),
                            auroraPink.copy(alpha = 0.045f),
                            MaterialTheme.colorScheme.surface
                        )
                    ) else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)))
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("تفصيل المصاريف لهذا الشهر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("التوزيع حسب نوع المصروف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = (if (isAurora) auroraViolet else Color(0xFF24B8F2)).copy(alpha = 0.13f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        (if (isAurora) auroraPink else Color(0xFF24B8F2)).copy(alpha = 0.24f)
                    )
                ) {
                    Icon(
                        Icons.Outlined.AutoGraph,
                        contentDescription = null,
                        tint = if (isAurora) auroraPink else Color(0xFF24B8F2),
                        modifier = Modifier.padding(10.dp).size(22.dp)
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isAurora) Brush.linearGradient(listOf(Color(0xFF211331), Color(0xFF482044), Color(0xFF71305A), Color(0xFF302044)))
                        else Brush.linearGradient(listOf(Color(0xFF101A2D), Color(0xFF1D2B43)))
                    )
                    .border(
                        1.dp,
                        if (isAurora) Brush.linearGradient(listOf(auroraPink.copy(alpha = 0.48f), auroraGold.copy(alpha = 0.42f)))
                        else Brush.linearGradient(listOf(Color(0xFF52627A), Color(0xFF52627A))),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("إجمالي المصاريف", color = Color(0xFFE8D9F1), style = MaterialTheme.typography.labelMedium)
                Text(
                    if (privacy) "••••• دج" else MoneyFormat.formatDzd(total),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    rows.forEach { (row, _) ->
                        val amount = row.second.coerceAtLeast(0L)
                        val share = if (total > 0L) amount.toFloat() / total.toFloat() else 0f
                        if (share > 0f) Box(Modifier.weight(share).fillMaxHeight().background(row.third))
                    }
                    if (total == 0L) Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF52627A)))
                }
            }
            rows.forEach { (row, icon) ->
                val (label, amount, tint) = row
                val fraction = if (total > 0L) (amount.coerceAtLeast(0L).toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = tint.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.22f))
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(10.dp).size(20.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                            Box(
                                Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(RoundedCornerShape(50))
                                    .background(if (isAurora) Brush.horizontalGradient(listOf(tint.copy(alpha = 0.72f), tint)) else Brush.horizontalGradient(listOf(tint, tint)))
                            )
                        }
                    }
                    Text(
                        if (privacy) "•••••" else MoneyFormat.formatDzd(amount),
                        modifier = Modifier.widthIn(min = 76.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("عرض تفاصيل العمليات", style = MaterialTheme.typography.labelMedium, color = if (isAurora) auroraPink else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Icon(Icons.Outlined.ArrowBack, contentDescription = null, tint = if (isAurora) auroraPink else MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun DashboardExpenseDonut(
    breakdown: List<Pair<String, Long>>,
    totalCents: Long,
    privacy: Boolean,
    onClick: () -> Unit
) {
    val colors = listOf(
        Color(0xFF168BFF), Color(0xFFFFC857), Color(0xFF13C98A),
        Color(0xFFE85D75), Color(0xFF8B6CE8), Color(0xFF22B8B0)
    )
    val transition = rememberInfiniteTransition(label = "dashboard_expense_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "dashboard_expense_pulse_value"
    )
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "dashboard_expense_reveal"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(Color(0xFF13C98A).copy(alpha = 0.5f), Color(0xFF168BFF).copy(alpha = 0.42f), MaterialTheme.colorScheme.outline))
        ),
        tonalElevation = 2.dp,
        shadowElevation = 5.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("توزيع مصروفات الشهر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("تفصيل المصاريف حسب التصنيف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Outlined.PieChart, contentDescription = null, tint = Color(0xFF168BFF), modifier = Modifier.size(26.dp))
            }
            if (breakdown.isEmpty() || totalCents <= 0L) {
                Text("لا توجد مصروفات مسجلة لهذا الشهر", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            var angle = -90f
                            val strokeWidth = 16.dp.toPx() * pulse
                            breakdown.forEachIndexed { index, entry ->
                                val sweep = entry.second.toFloat() / totalCents.toFloat() * 360f
                                if (sweep > 0f) {
                                    drawArc(colors[index % colors.size].copy(alpha = 0.15f), angle, sweep, false, style = Stroke(strokeWidth + 8.dp.toPx()))
                                    drawArc(colors[index % colors.size], angle, sweep * reveal, false, style = Stroke(strokeWidth, cap = StrokeCap.Round))
                                }
                                angle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("إجمالي المصروف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(totalCents, privacy, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        breakdown.take(7).forEachIndexed { index, entry ->
                            val percentage = (entry.second * 100L / totalCents).coerceIn(0L, 100L)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(colors[index % colors.size]))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(entry.first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                    MoneyText(entry.second, privacy, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                }
                                Text("$percentage٪", style = MaterialTheme.typography.labelSmall, color = colors[index % colors.size], fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        if (breakdown.size > 7) Text("+ ${breakdown.size - 7} تصنيفات أخرى", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Text("عرض جميع المصاريف والعمليات")
                Icon(Icons.Outlined.ChevronLeft, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DashboardSmartAdvisor(insights: List<String>, privacy: Boolean) {
    var insightIndex by remember(insights) { mutableIntStateOf(0) }
    LaunchedEffect(insights) {
        if (insights.size > 1) {
            while (true) {
                delay(6500)
                insightIndex = (insightIndex + 1) % insights.size
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF168BFF).copy(alpha = 0.38f)),
        tonalElevation = 2.dp,
        shadowElevation = 5.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF168BFF), Color(0xFF13C98A)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("المستشار الذكي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("رؤى متجددة من بيانات حساباتك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Crossfade(
                targetState = insights.getOrElse(insightIndex) { "لا توجد تنبيهات جديدة حالياً." },
                animationSpec = tween(350, easing = FastOutSlowInEasing),
                label = "dashboard_advisor_crossfade"
            ) { insight ->
                Text(
                    insight,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = if (privacy) Modifier.blur(7.dp) else Modifier
                )
            }
            Text("تتغير التوصية تلقائياً كل بضع ثوانٍ وفق المؤشرات المسجلة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BalanceEnergyOrb(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "fintech_balance_orb")
    val pulse = transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "fintech_balance_orb_pulse"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF13C98A), Color(0xFF168BFF), Color(0xFF7657E8))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.76f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.17f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}
