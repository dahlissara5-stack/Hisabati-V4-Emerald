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
import com.example.ui.components.SandooqiActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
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
    val scheme = MaterialTheme.colorScheme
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
    // Sum paid amounts on payable debt records only; receivables collected are not debt repayments.
    val totalPaidDebtCents = state.debts.asSequence()
        .filter { it.kind in setOf("home_debt", "bill_debt", "rent_out", "sew_debt_out") }
        .sumOf { it.paidCents.coerceAtLeast(0L) }
    val pendingMonthlyObligation = remember { mutableStateOf<ObligationEntity?>(null) }
    var showDashboardDetails by remember { mutableStateOf(false) }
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

    // Same expense definition as the detailed home view: exclude internal transfers and debt settlements.
    val dashboardExpenseBreakdown = state.transactions
        .filter {
            it.ym == state.currentYM &&
                it.accountId in setOf("family", "personal", "sewing") &&
                it.type == "out" &&
                it.category != "debt_payment" &&
                !LedgerCalculator.isInternalTransfer(it)
        }
        .groupBy { it.expenseCategory.ifBlank { "غير مصنف" } }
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
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "مرحباً بك في حساباتي",
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        DateUtils.formatYM(state.currentYM),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = dashboardSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "ملخصك المالي",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        item {
            DashboardGlassCard(
                onClick = { viewModel.selectTab(MainNavTab.TREASURY) },
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 13.dp
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(dashboardGradient.first(), dashboardGradient.last(), dashboardIdentityAccents.last())))
                         .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إجمالي الثروة", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        BalanceEnergyOrb(modifier = Modifier.size(44.dp))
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
                            .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            Text("إجمالي المدخرات", color = scheme.tertiary, style = MaterialTheme.typography.labelMedium)
                            Text(
                                MoneyFormat.formatDzd(state.totalSavingsCents, false),
                                modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier,
                                color = scheme.tertiary,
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
                                .background(Color.White.copy(alpha = 0.11f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = scheme.tertiary, modifier = Modifier.size(18.dp))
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
                                .background(Color.White.copy(alpha = 0.11f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.ContentCut, contentDescription = null, tint = scheme.secondary, modifier = Modifier.size(18.dp))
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
                    label = "المصاريف",
                    amount = report.combinedRecordedExpenseCents,
                    icon = Icons.Outlined.TrendingDown,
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إجراءات سريعة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardAction("إضافة مصروف", Icons.Outlined.Add, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.setQuickAddSheet(true) }
                    DashboardAction("إضافة طلبية", Icons.Outlined.ContentCut, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.SEWING) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardAction("فواتير المحلات", Icons.Outlined.ReceiptLong, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.DEBTS) }
                    DashboardAction("تصدير تقرير", Icons.Outlined.FileDownload, Modifier.weight(1f), dashboardSurface, dashboardBorder, dashboardAccent) { viewModel.selectTab(MainNavTab.REPORTS) }
                }
            }
        }
        item {
            TextButton(
                onClick = { showDashboardDetails = !showDashboardDetails },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showDashboardDetails) "إخفاء التفاصيل المالية" else "عرض التفاصيل المالية والتحليلات")
            }
        }
        if (showDashboardDetails) {
        item {
            DashboardGlassCard(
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStat(label = "صافي الحركة", amount = report.combinedNetFlowCents, icon = Icons.Outlined.AccountBalance,
                    accent = if (report.combinedNetFlowCents >= 0L) com.example.ui.theme.FintechGreen else MaterialTheme.colorScheme.error,
                    surface = dashboardSurface, border = dashboardBorder, privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f), onClick = { viewModel.selectTab(MainNavTab.REPORTS) })
                DashboardStat(label = "ديون مستحقة", amount = state.openHomeAndBillDebtsCents + state.unpaidObligationsCents,
                    icon = Icons.Outlined.ReceiptLong, accent = MaterialTheme.colorScheme.error,
                    surface = dashboardSurface, border = dashboardBorder, privacy = state.settings.privacyMode,
                    modifier = Modifier.weight(1f), onClick = { viewModel.selectTab(MainNavTab.DEBTS) })
            }
        }
        item {
            DashboardStat(
                label = "إجمالي المبلغ المسدّد من الديون",
                amount = totalPaidDebtCents,
                icon = Icons.Outlined.Payments,
                accent = com.example.ui.theme.FintechGreen,
                surface = dashboardSurface,
                border = dashboardBorder,
                privacy = state.settings.privacyMode,
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.selectTab(MainNavTab.DEBTS) }
            )
        }
        item {
            DashboardExpenseDonut(
                breakdown = dashboardExpenseBreakdown,
                totalCents = report.combinedRecordedExpenseCents,
                privacy = state.settings.privacyMode,
                onClick = { viewModel.selectTab(MainNavTab.EXPENSES) }
            )
        }
        item {
            DashboardSmartAdvisor(insights = dashboardAdvisorInsights, privacy = state.settings.privacyMode)
        }
        item {
            val income = report.combinedIncomeCents.coerceAtLeast(0L)
            val expense = report.combinedRecordedExpenseCents.coerceAtLeast(0L)
            val total = (income + expense).coerceAtLeast(1L)
            val receivables = state.receivableGroups.sumOf { it.remainingCents } + state.openRentReceivablesCents
            DashboardGlassCard(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 0.dp
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    Icons.Outlined.Insights,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(9.dp).size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("ملخص الشهر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(state.currentYM, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            "الحركة المالية",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                                .background(com.example.ui.theme.FintechGreen.copy(alpha = 0.09f))
                                .padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = com.example.ui.theme.FintechGreen, modifier = Modifier.size(17.dp))
                                Text("الإيرادات", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                            }
                            MoneyText(
                                cents = income,
                                privacyMode = state.settings.privacyMode,
                                color = com.example.ui.theme.FintechGreen,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.fillMaxWidth()
                            )
                            LinearProgressIndicator(
                                progress = income.toFloat() / total.toFloat(),
                                modifier = Modifier.fillMaxWidth().height(5.dp),
                                color = com.example.ui.theme.FintechGreen,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                                .padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Outlined.TrendingDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                                Text("المصروفات", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                            }
                            MoneyText(
                                cents = expense,
                                privacyMode = state.settings.privacyMode,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.fillMaxWidth()
                            )
                            LinearProgressIndicator(
                                progress = expense.toFloat() / total.toFloat(),
                                modifier = Modifier.fillMaxWidth().height(5.dp),
                                color = MaterialTheme.colorScheme.error,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = dashboardBorder.copy(alpha = 0.75f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("الادخار المسجل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(
                                cents = state.totalSavingsCents,
                                privacyMode = state.settings.privacyMode,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("مستحقات لك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(
                                cents = receivables,
                                privacyMode = state.settings.privacyMode,
                                color = com.example.ui.theme.FintechGreen,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
        item {
            val familyExpenseTotal = familyExpensePeople.sumOf { familyExpensesByPerson[it] ?: 0L }
            val familyExpenseMax = familyExpensePeople.maxOfOrNull { familyExpensesByPerson[it] ?: 0L }?.coerceAtLeast(1L) ?: 1L
            DashboardGlassCard(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = RoundedCornerShape(22.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 0.dp
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = dashboardAccent.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    Icons.Outlined.Groups,
                                    contentDescription = null,
                                    tint = dashboardAccent,
                                    modifier = Modifier.padding(9.dp).size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("مصروف العائلة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(state.currentYM, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("الإجمالي المصنّف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(
                                cents = familyExpenseTotal,
                                privacyMode = state.settings.privacyMode,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                    if (familyExpensePeople.isEmpty()) {
                        Text(
                            "لا توجد مصروفات عائلية مصنّفة لهذا الشهر.",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        familyExpensePeople.forEachIndexed { index, person ->
                            val personAmount = (familyExpensesByPerson[person] ?: 0L).coerceAtLeast(0L)
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        person,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    MoneyText(
                                        cents = personAmount,
                                        privacyMode = state.settings.privacyMode,
                                        color = dashboardAccent,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = personAmount.toFloat() / familyExpenseMax.toFloat(),
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                    color = dashboardAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            if (index != familyExpensePeople.lastIndex) {
                                HorizontalDivider(color = dashboardBorder.copy(alpha = 0.55f))
                            }
                        }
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
                val obligationsTotal = state.monthlyObligationsDue.sumOf { it.amountCents }
                DashboardGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = dashboardSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                    tonalElevation = 0.dp
                ) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(9.dp).size(20.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("التزامات هذا الشهر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${state.monthlyObligationsDue.size} التزامات بانتظار التسجيل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("المجموع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(
                                    cents = obligationsTotal,
                                    privacyMode = state.settings.privacyMode,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }
                        Text(
                            "لن يُسجّل أي مبلغ قبل تأكيدك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        state.monthlyObligationsDue.forEach { obligation ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.13f)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Event,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.padding(9.dp).size(19.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(obligation.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            obligation.creditor.ifBlank { "دون جهة محددة" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        MoneyText(
                                            cents = obligation.amountCents,
                                            privacyMode = state.settings.privacyMode,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    SandooqiActionButton(
                                        onClick = { pendingMonthlyObligation.value = obligation },
                                        modifier = Modifier.widthIn(min = 112.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تسجيل")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val overdueDebtGroups = state.creditorGroups.count { it.hasOverdue && it.remainingCents > 0L }
            val debtAlerts = overdueDebtGroups + state.overdueCustomerCount
            val orderAlerts = overdueOrders + state.dueTodayOrdersCount
            val stockAlerts = state.lowStockMaterialsCount
            val alertsCount = orderAlerts + debtAlerts + stockAlerts
            DashboardGlassCard(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 0.dp
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("مركز المتابعة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("نظرة سريعة على ما يحتاج انتباهك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = (if (alertsCount > 0) MaterialTheme.colorScheme.error else com.example.ui.theme.FintechGreen).copy(alpha = 0.12f)
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$alertsCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = if (alertsCount > 0) MaterialTheme.colorScheme.error else com.example.ui.theme.FintechGreen)
                                Text("تنبيه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("الطلبيات", orderAlerts, MaterialTheme.colorScheme.tertiary),
                            Triple("الديون", debtAlerts, MaterialTheme.colorScheme.error),
                            Triple("المخزون", stockAlerts, MaterialTheme.colorScheme.secondary)
                        ).forEach { (label, count, tint) ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(15.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder.copy(alpha = 0.55f))
                            ) {
                                Column(Modifier.padding(vertical = 11.dp, horizontal = 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = tint)
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = dashboardBorder.copy(alpha = 0.65f))
                    if (alertsCount == 0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(17.dp),
                            color = com.example.ui.theme.FintechGreen.copy(alpha = 0.08f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.FintechGreen.copy(alpha = 0.20f))
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = com.example.ui.theme.FintechGreen, modifier = Modifier.size(22.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("كل شيء على ما يرام", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                    Text("لا توجد أمور عاجلة تحتاج إلى متابعة الآن.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    } else {
                        Text("العناصر التي تستدعي المتابعة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (overdueOrders > 0) DashboardAlertLine(Icons.Outlined.Schedule, "${overdueOrders} طلبية تجاوزت موعد التسليم", MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.SEWING) }
                        if (state.dueTodayOrdersCount > 0) DashboardAlertLine(Icons.Outlined.Today, "${state.dueTodayOrdersCount} طلبية موعدها اليوم", MaterialTheme.colorScheme.tertiary) { viewModel.selectTab(MainNavTab.SEWING) }
                        if (overdueDebtGroups > 0) DashboardAlertLine(Icons.Outlined.WarningAmber, "${overdueDebtGroups} جهة لديها ديون متأخرة", MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.DEBTS) }
                        if (state.overdueCustomerCount > 0) DashboardAlertLine(Icons.Outlined.PersonOff, "${state.overdueCustomerCount} زبائن لم يسددوا منذ شهر أو أكثر", MaterialTheme.colorScheme.error) { viewModel.selectTab(MainNavTab.DEBTS) }
                        if (state.overdueCustomerDetails.isNotEmpty()) {
                            Column(Modifier.fillMaxWidth().padding(start = 28.dp, top = 1.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                state.overdueCustomerDetails.take(5).forEach { customer ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(customer.customerName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                        Text(MoneyFormat.formatDzd(customer.outstandingCents, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (state.overdueCustomerDetails.size > 5) Text("و${state.overdueCustomerDetails.size - 5} زبائن آخرين", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (stockAlerts > 0) DashboardAlertLine(Icons.Outlined.Inventory2, "${stockAlerts} مواد وصلت إلى حد المخزون الأدنى", MaterialTheme.colorScheme.secondary) { viewModel.selectTab(MainNavTab.SEWING) }
                    }
                }
            }
        }
        item {
            val latestTransactions = state.transactions.sortedByDescending { it.dateISO }.take(5)
            DashboardGlassCard(modifier = Modifier.fillMaxWidth(), color = dashboardSurface, shape = RoundedCornerShape(16.dp),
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
            DashboardGlassCard(
                modifier = Modifier.fillMaxWidth(),
                color = dashboardSurface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, dashboardBorder),
                tonalElevation = 1.dp,
                shadowElevation = 3.dp
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = dashboardAccent.copy(alpha = 0.12f)
                            ) {
                                Icon(
                                    Icons.Outlined.ContentCut,
                                    contentDescription = null,
                                    tint = dashboardAccent,
                                    modifier = Modifier.padding(7.dp).size(18.dp)
                                )
                            }
                            Text("الملخص المالي للورشة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text("${workshop.totalOrdersCount} طلبية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    WorkshopMoneyLine("قيمة الطلبيات غير الملغاة", workshop.activeSalesCents, MaterialTheme.colorScheme.onSurface, state.settings.privacyMode)
                    WorkshopMoneyLine("المبالغ المحصلة بعد الاسترداد", workshop.collectedNetCents, com.example.ui.theme.FintechGreen, state.settings.privacyMode)
                    val collectionProgress = if (workshop.activeSalesCents > 0L) {
                        (workshop.collectedNetCents.toFloat() / workshop.activeSalesCents.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(
                            "نسبة التحصيل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = collectionProgress,
                            modifier = Modifier.weight(1f).height(5.dp),
                            color = com.example.ui.theme.FintechGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                        )
                        Text(
                            "${(collectionProgress * 100).toInt()}٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = com.example.ui.theme.FintechGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    WorkshopMoneyLine("المتبقي على الزبائن", workshop.clientReceivablesCents, dashboardAccent, state.settings.privacyMode)
                    WorkshopMoneyLine("تكلفة المواد المسجلة", workshop.activeCostsCents, MaterialTheme.colorScheme.error, state.settings.privacyMode)
                    HorizontalDivider(color = dashboardBorder)
                    WorkshopMoneyLine("الفارق التقديري بعد المواد", workshop.projectedActiveProfitCents, if (workshop.projectedActiveProfitCents >= 0L) com.example.ui.theme.FintechGreen else MaterialTheme.colorScheme.error, state.settings.privacyMode, emphasized = true)
                    Text("مؤشر تقديري وليس ربحاً صافياً؛ يخصم تكلفة المواد المسجلة فقط ولا يشمل أجور العمل أو التشغيل أو الصيانة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            DashboardGlassCard(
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
                        WorkshopMetric("جارية", activeOrders, Modifier.weight(1f))
                        WorkshopMetric("تسليم اليوم", state.dueTodayOrdersCount, Modifier.weight(1f))
                        WorkshopMetric("متأخرة", overdueOrders, Modifier.weight(1f))
                    }
                }
            }
        }
    }
    }
    if (pendingMonthlyObligation.value != null) {
        val obligation = pendingMonthlyObligation.value!!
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
                SandooqiActionButton(
                    onClick = {
                        viewModel.payObligationMonth(
                            obligation,
                            state.currentYM,
                            "home-monthly-${obligation.id}-${state.currentYM}"
                        )
                        pendingMonthlyObligation.value = null
                    }
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نعم، سجّل المصروف")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMonthlyObligation.value = null }) { Text("لاحقاً") }
            }
        )
    }
}

@Composable
private fun DashboardGlassCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(22.dp),
    border: androidx.compose.foundation.BorderStroke? = null,
    tonalElevation: androidx.compose.ui.unit.Dp = 0.dp,
    shadowElevation: androidx.compose.ui.unit.Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary
    )
    val edge = border ?: androidx.compose.foundation.BorderStroke(
        1.dp,
        Brush.linearGradient(palette.map { it.copy(alpha = 0.48f) })
    )
    val cardContent: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            palette.map { it.copy(alpha = 0.72f) }
                        )
                    )
            )
            Box(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                color.copy(alpha = 0.98f),
                                color.copy(alpha = 0.92f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
                            )
                        )
                    )
            ) { content() }
        }
    }
    if (onClick == null) {
        Surface(
            modifier = modifier,
            color = color,
            shape = shape,
            border = edge,
            tonalElevation = 0.dp,
            shadowElevation = shadowElevation,
            content = cardContent
        )
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier,
            color = color,
            shape = shape,
            border = edge,
            tonalElevation = 0.dp,
            shadowElevation = shadowElevation,
            content = cardContent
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
    Surface(
        onClick = onClick,
        modifier = modifier.height(66.dp),
        shape = RoundedCornerShape(17.dp),
        color = surface.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, border.copy(alpha = 0.72f)),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.22f))
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                softWrap = true
            )
        }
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
    DashboardGlassCard(
        onClick = onClick,
        modifier = modifier,
        color = surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, border.copy(alpha = 0.82f)),
        tonalElevation = 1.dp,
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.13f),
                border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.24f))
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(10.dp).size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
                MoneyText(
                    cents = amount,
                    privacyMode = privacy,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Icon(
                Icons.Outlined.ArrowBack,
                contentDescription = "فتح التفاصيل",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun WorkshopMetric(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                value.toString(),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                softWrap = true,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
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
private fun DashboardExpenseDonut(
    breakdown: List<Pair<String, Long>>,
    totalCents: Long,
    privacy: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val colors = listOf(
        scheme.primary,
        scheme.tertiary,
        scheme.secondary,
        scheme.error,
        scheme.primary.copy(alpha = 0.72f),
        scheme.secondary.copy(alpha = 0.72f)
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
    DashboardGlassCard(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f), MaterialTheme.colorScheme.primary.copy(alpha = 0.42f), MaterialTheme.colorScheme.outline))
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
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                ) {
                    Icon(
                        Icons.Outlined.PieChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(9.dp).size(21.dp)
                    )
                }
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
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("إجمالي المصروف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MoneyText(totalCents, privacy, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f)
                                )
                            ) {
                                Text(
                                    "${breakdown.size} تصنيفات",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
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
                                    LinearProgressIndicator(
                                        progress = percentage / 100f,
                                        modifier = Modifier.fillMaxWidth().height(3.dp),
                                        color = colors[index % colors.size],
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    )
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
    DashboardGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.48f)),
        tonalElevation = 2.dp,
        shadowElevation = 5.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "تتغير الرؤية تلقائياً وفق المؤشرات المسجلة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (insights.size > 1) {
                    Text(
                        "${insightIndex + 1} / ${insights.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            if (insights.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(insights.size) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (index == insightIndex) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceEnergyOrb(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.16f)),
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
