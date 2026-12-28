package com.example.ui.screens.sewing

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.TailoringOrderEntity
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewingMonthlyReportCalculator
import com.example.ui.components.SandooqiActionButton
import com.example.ui.components.SandooqiCard
import com.example.ui.components.FintechScreenHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile as CompactStatTile
import com.example.ui.theme.AlexandriaDisplayFontFamily
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalSandooqiVisualIdentity
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max

fun LazyListScope.sewingFinanceItems(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    onPayOrder: (TailoringOrderEntity) -> Unit,
    onPaySewDebt: (CreditorDebtEntity) -> Unit
) {
    item {
        SewingFinanceDashboardAndCashbox(
            state = state,
            viewModel = viewModel,
            onPayOrder = onPayOrder,
            onPaySewDebt = onPaySewDebt
        )
    }
}

@Composable
private fun SewingFinanceDashboardAndCashbox(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    onPayOrder: (TailoringOrderEntity) -> Unit,
    onPaySewDebt: (CreditorDebtEntity) -> Unit
) {
    val visualIdentity = LocalSandooqiVisualIdentity.current
    val context = LocalContext.current
    val privacy = state.settings.privacyMode
    val ws = state.workshopSummary
    val today = DateUtils.todayISO()

    // Receivables state
    var showReceivables by remember { mutableStateOf(false) }
    var recSearch by remember { mutableStateOf("") }
    var recFilter by remember { mutableStateOf("all") } // delivered, open, all

    // Monthly sewing report
    var reportYm by remember { mutableStateOf(state.currentYM) }

    // Cashbox forms
    var meterCount by remember { mutableStateOf("1") }
    var meterRate by remember(state.settings.meterPriceCents) { mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.meterPriceCents)) }
    var meterNote by remember { mutableStateOf("") }

    var threadQty by remember { mutableStateOf("1") }
    var threadPrice by remember(state.settings.threadPriceCents) { mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.threadPriceCents)) }

    var manualName by remember { mutableStateOf("") }
    var manualAmt by remember { mutableStateOf("") }

    var transferAmt by remember { mutableStateOf("") }

    // Sewing debts
    var dIsReceivable by remember { mutableStateOf(true) }
    var dName by remember { mutableStateOf("") }
    var dAmt by remember { mutableStateOf("") }
    var dDue by remember { mutableStateOf("") }
    var dSearch by remember { mutableStateOf("") }
    var dFilter by remember { mutableStateOf("all") } // all, open, paid, late

    val receivablesList = remember(state.orders, recSearch, recFilter) {
        val q = recSearch.trim().lowercase()
        state.orders.filter { o ->
            val rem = LedgerCalculator.orderRemainingCents(o)
            val matchFilter = when (recFilter) {
                "delivered" -> o.isDone
                "open" -> !o.isDone
                else -> true
            }
            val matchQ = q.isEmpty() || o.client.lowercase().contains(q) || o.item.lowercase().contains(q)
            !o.isCancelled && rem > 0L && matchFilter && matchQ
        }
    }

    val vipClients = remember(state.orders) {
        state.orders
            .filter { !it.isCancelled }
            .groupBy { it.client.trim() }
            .mapValues { (_, list) -> list.size to list.sumOf { it.totalCents } }
            .entries.sortedByDescending { it.value.second }
            .take(5)
    }

    val svcProfitTotal = remember(state.sewServices) {
        state.sewServices.sumOf { (if (it.isCancelled) 0L else it.priceCents) - it.threadCostCents - it.suppliesCostCents }
    }
    val prjProfitTotal = remember(state.sewProjects) {
        state.sewProjects.sumOf { it.salePriceCents - (it.fabricCostCents + it.suppliesCostCents + it.otherCostCents) }
    }
    val prjRealizedProfit = remember(state.sewProjects) {
        state.sewProjects.sumOf { it.paidCents - (it.fabricCostCents + it.suppliesCostCents + it.otherCostCents) }
    }

    val monthOrders = remember(state.orders, reportYm) {
        state.orders.filter { !it.isCancelled && it.dateISO.startsWith(reportYm) }
    }
    val monthServices = remember(state.sewServices, reportYm) {
        state.sewServices.filter { it.ym == reportYm && !it.isCancelled }
    }
    val monthSummary = remember(state.orders, state.sewServices, reportYm) {
        SewingMonthlyReportCalculator.calculate(reportYm, state.orders, state.sewServices)
    }
    val monthOrderSales = remember(monthOrders) { monthOrders.sumOf { it.totalCents } }
    val monthOrderCosts = remember(monthOrders) { monthOrders.sumOf { it.materialCostCents } }
    val monthServiceSales = remember(monthServices) { monthServices.sumOf { it.priceCents } }
    val monthServiceCosts = remember(monthServices) {
        monthServices.sumOf { it.threadCostCents + it.suppliesCostCents }
    }
    val monthServiceCollected = remember(monthServices) {
        monthServices.sumOf { it.paidCents.coerceAtLeast(0L) }
    }
    val monthWorkshopSales = monthSummary.salesCents
    val monthWorkshopCosts = monthSummary.costsCents
    val monthWorkshopProfit = monthSummary.expectedNetCents
    val monthWorkshopCollected = monthSummary.collectedCents
    val monthUniqueClients = monthSummary.uniqueClients
    val monthSewTxs = remember(state.transactions, reportYm) {
        state.transactions.filter { it.ym == reportYm && it.accountId == "sewing" }
    }
    val monthSewIn = monthSewTxs.filter { it.type == "in" }.sumOf { it.amountCents }
    val monthSewOut = monthSewTxs.filter { it.type == "out" }.sumOf { it.amountCents }

    // Annual workshop summary: estimates are calculated separately from cashbox movement.
    val reportYear = today.take(4)
    val yearOrders = remember(state.orders, reportYear) {
        state.orders.filter { !it.isCancelled && it.dateISO.startsWith(reportYear) }
    }
    val yearOrderSales = yearOrders.sumOf { it.totalCents }
    val yearOrderCosts = yearOrders.sumOf { it.materialCostCents }
    val yearServiceProfit = state.sewServices.filter { it.dateISO.startsWith(reportYear) }
        .sumOf { (if (it.isCancelled) 0L else it.priceCents) - it.threadCostCents - it.suppliesCostCents }
    val yearProjectProfit = state.sewProjects.filter { it.dateISO.startsWith(reportYear) }
        .sumOf { it.salePriceCents - it.fabricCostCents - it.suppliesCostCents - it.otherCostCents }
    val yearTransactions = state.transactions.filter { it.ym.startsWith(reportYear) && it.accountId == "sewing" }
    val yearCashIn = yearTransactions.filter { it.type == "in" }.sumOf { it.amountCents }
    val yearCashOut = yearTransactions.filter { it.type == "out" }.sumOf { it.amountCents }

    // Outstanding balances from standalone sewing debts, kept separate from order receivables.
    val sewingDebtReceivableCents = remember(state.sewDebts) {
        state.sewDebts.filter { it.kind == "sew_debt_in" }
            .sumOf { max(0L, it.amountCents - it.paidCents) }
    }
    val sewingDebtPayableCents = remember(state.sewDebts) {
        state.sewDebts.filter { it.kind == "sew_debt_out" }
            .sumOf { max(0L, it.amountCents - it.paidCents) }
    }

    val filteredSewDebts = remember(state.sewDebts, dSearch, dFilter, today) {
        val q = dSearch.trim().lowercase()
        state.sewDebts.filter { d ->
            val rem = max(0L, d.amountCents - d.paidCents)
            val isLate = rem > 0L && d.dueDateISO.isNotBlank() && d.dueDateISO < today
            val matchFilter = when (dFilter) {
                "open" -> rem > 0L
                "paid" -> rem == 0L
                "late" -> isLate
                else -> true
            }
            val matchQ = q.isEmpty() || d.creditor.lowercase().contains(q)
            matchFilter && matchQ
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FintechScreenHeader(
            title = "مالية الورشة والخزينة",
            subtitle = "المقبوضات والمستحقات والأرباح وحركة صندوق الخياطة",
            icon = Icons.Rounded.AccountBalanceWallet
        )

        // Receivables Entry & Panel
        SandooqiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "مستحقات الزبائن",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = AlexandriaDisplayFontFamily,
                            shadow = Shadow(
                                color = GoldAccent.copy(alpha = 0.28f),
                                offset = Offset(1.0f, 1.5f),
                                blurRadius = 2.0f
                            )
                        ),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("إجمالي الذمم: ${MoneyFormat.formatDzd(ws.clientReceivablesCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = GoldAccent)
                }
                Button(onClick = { showReceivables = !showReceivables }) {
                    Text(if (showReceivables) "إخفاء" else "عرض المستحقات")
                }
            }
            if (showReceivables) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = recSearch, onValueChange = { recSearch = it }, label = { Text("اسم الزبونة أو الموديل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "الكل", "delivered" to "المسلّمة", "open" to "الجارية").forEach { (k, lbl) ->
                        FilterChip(
                            selected = recFilter == k,
                            onClick = { recFilter = k },
                            label = { Text(lbl, fontWeight = if (recFilter == k) FontWeight.Bold else FontWeight.Medium) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (recFilter == k) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (receivablesList.isEmpty()) {
                    Text("لا توجد مستحقات مطابقة", style = MaterialTheme.typography.bodySmall)
                } else {
                    receivablesList.forEach { o ->
                        val rem = LedgerCalculator.orderRemainingCents(o)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${o.client} — ${o.item}", style = MaterialTheme.typography.titleSmall)
                                Text("المتبقي: ${MoneyFormat.formatDzd(rem, privacy)} (${o.stage})", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = GoldAccent)
                            }
                            FilledTonalButton(onClick = { onPayOrder(o) }) { Text("تحصيل") }
                        }
                    }
                }
            }
        }

        // Visual sewing summary dashboard
        SandooqiCard {
            SectionHeader(
                title = "ملخص الخياطة",
                subtitle = "${ws.totalOrdersCount} طلب إجمالاً • ${ws.openOrdersCount} قيد الإنجاز",
                icon = Icons.Rounded.Analytics
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SewingSummaryMetric(
                    title = "قيمة الطلبيات",
                    value = MoneyFormat.formatDzd(ws.activeSalesCents, privacy),
                    icon = Icons.Rounded.ReceiptLong,
                    accent = EmeraldMain,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
                SewingSummaryMetric(
                    title = "المقبوض",
                    value = MoneyFormat.formatDzd(ws.collectedNetCents, privacy),
                    icon = Icons.Rounded.Payments,
                    accent = IncomeGreen,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SewingSummaryMetric(
                    title = "المتبقي",
                    value = MoneyFormat.formatDzd(ws.clientReceivablesCents, privacy),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accent = GoldAccent,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
                SewingSummaryMetric(
                    title = "التكاليف",
                    value = MoneyFormat.formatDzd(ws.activeCostsCents, privacy),
                    icon = Icons.Rounded.Payments,
                    accent = ExpenseRed,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SewingSummaryMetric(
                    title = "المبيعات بعد المواد",
                    value = MoneyFormat.formatDzd(ws.projectedActiveProfitCents, privacy),
                    icon = Icons.Rounded.TrendingUp,
                    accent = EmeraldMain,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
                SewingSummaryMetric(
                    title = "المحصّل بعد المواد",
                    value = MoneyFormat.formatDzd(ws.realizedProfitCents, privacy),
                    icon = Icons.Rounded.Insights,
                    accent = if (ws.realizedProfitCents >= 0L) IncomeGreen else ExpenseRed,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SewingSummaryMetric(
                    title = "ديون مستحقة لك",
                    value = MoneyFormat.formatDzd(sewingDebtReceivableCents, privacy),
                    icon = Icons.Rounded.CallReceived,
                    accent = IncomeGreen,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
                SewingSummaryMetric(
                    title = "ديون مستحقة عليك",
                    value = MoneyFormat.formatDzd(sewingDebtPayableCents, privacy),
                    icon = Icons.Rounded.CallMade,
                    accent = ExpenseRed,
                    modifier = Modifier.weight(1f)
                , privacyMode = privacy)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "ديون الخياطة المستقلة تُعرض منفصلة عن المتبقي من الطلبيات، وتُحسب بالأرصدة غير المسددة فقط.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "هذه مؤشرات بعد خصم تكلفة المواد المسجلة فقط؛ لا تشمل أجور العمل أو الكهرباء أو استهلاك الماكينات والصيانة والمصاريف التشغيلية غير المسجلة ضمن تكلفة الطلبية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // VIP Clients
        if (vipClients.isNotEmpty()) {
            SandooqiCard {
                SectionHeader(title = "أفضل زبونات الورشة (VIP)", icon = Icons.Rounded.Star)
                Spacer(Modifier.height(6.dp))
                vipClients.forEach { (cName, stats) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$cName (${stats.first} طلبيات)", style = MaterialTheme.typography.bodySmall)
                        Text(MoneyFormat.formatDzd(stats.second, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelMedium, color = EmeraldMain)
                    }
                }
            }
        }

        // Services & Projects Summary
        SandooqiCard {
            SectionHeader(title = "ملخص الخدمات والمشاريع", icon = Icons.Rounded.Assessment)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactStatTile("هامش الخدمات المسجل", MoneyFormat.formatDzd(svcProfitTotal, privacy), EmeraldMain, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
                CompactStatTile("هامش المشاريع المسجل", MoneyFormat.formatDzd(prjProfitTotal, privacy), IncomeGreen, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactStatTile("الخدمات + المحقق", MoneyFormat.formatDzd(svcProfitTotal + prjRealizedProfit, privacy), EmeraldMain, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), Modifier.weight(1f), privacyMode = privacy, compact = true)
                CompactStatTile("المشاريع الخاصة", "${state.sewProjects.size}", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), compact = true)
            }
        }

        // Monthly Sewing Report
        SandooqiCard {
            SectionHeader(title = "تقرير الخياطة الشهري", subtitle = DateUtils.formatYM(reportYm), icon = Icons.Rounded.Summarize)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { reportYm = DateUtils.shiftYM(reportYm, -1) }) { Text("السابق") }
                Text(DateUtils.formatYM(reportYm), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { reportYm = DateUtils.shiftYM(reportYm, 1) }) { Text("التالي") }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "الطلبيات: ${monthOrders.size} • الخدمات: ${monthServices.size} • الزبائن: $monthUniqueClients",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactStatTile("مبيعات الورشة", MoneyFormat.formatDzd(monthWorkshopSales, privacy), EmeraldMain, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
                CompactStatTile("التكاليف المسجلة", MoneyFormat.formatDzd(monthWorkshopCosts, privacy), ExpenseRed, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
            }
            Spacer(Modifier.height(6.dp))
            CompactStatTile(
                "الفارق بعد التكاليف المسجلة",
                MoneyFormat.formatDzd(monthWorkshopProfit, privacy),
                if (monthWorkshopProfit >= 0L) IncomeGreen else ExpenseRed,
                MaterialTheme.colorScheme.surfaceVariant,
                Modifier.fillMaxWidth()
            , privacyMode = privacy, compact = true)
            Spacer(Modifier.height(4.dp))
            Text(
                "يشمل مبيعات وتكاليف الطلبيات وخدمات الخياطة. المقبوض الصافي المسجل: ${MoneyFormat.formatDzd(monthWorkshopCollected, privacy)}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "الفارق محسوب بعد التكاليف المسجلة فقط، وليس ربحاً صافياً شاملاً لأجور العمل والتشغيل.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "حركة الصندوق: المداخيل ${MoneyFormat.formatDzd(monthSewIn, privacy)} • المصاريف ${MoneyFormat.formatDzd(monthSewOut, privacy)} • الصافي ${MoneyFormat.formatDzd(monthSewIn - monthSewOut, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    val text = "تقرير الخياطة — ${DateUtils.formatYM(reportYm)}\nالطلبيات: ${monthOrders.size}\nالخدمات: ${monthServices.size}\nعدد الزبائن: $monthUniqueClients\nمبيعات الطلبيات: ${MoneyFormat.formatDzd(monthOrderSales)}\nمبيعات الخدمات: ${MoneyFormat.formatDzd(monthServiceSales)}\nإجمالي مبيعات الورشة: ${MoneyFormat.formatDzd(monthWorkshopSales)}\nتكاليف مواد الطلبيات: ${MoneyFormat.formatDzd(monthOrderCosts)}\nتكاليف الخدمات: ${MoneyFormat.formatDzd(monthServiceCosts)}\nإجمالي التكاليف المسجلة: ${MoneyFormat.formatDzd(monthWorkshopCosts)}\nالفارق بعد التكاليف المسجلة: ${MoneyFormat.formatDzd(monthWorkshopProfit)}\nالمقبوض الصافي: ${MoneyFormat.formatDzd(monthWorkshopCollected)}\nمداخيل الصندوق: ${MoneyFormat.formatDzd(monthSewIn)}\nمصاريف الصندوق: ${MoneyFormat.formatDzd(monthSewOut)}\nصافي حركة الصندوق: ${MoneyFormat.formatDzd(monthSewIn - monthSewOut)}"
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                    }, "مشاركة تقرير الخياطة"))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("مشاركة / طباعة التقرير الشهري") }
        }

        // Annual Sewing Report
        SandooqiCard {
            SectionHeader(
                title = "الحصيلة السنوية للخياطة",
                subtitle = "السنة $reportYear • لا تشمل الطلبيات الملغاة",
                icon = Icons.Rounded.CalendarMonth
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactStatTile("مبيعات الطلبيات", MoneyFormat.formatDzd(yearOrderSales, privacy), EmeraldMain, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
                CompactStatTile("تكلفة مواد الطلبيات", MoneyFormat.formatDzd(yearOrderCosts, privacy), ExpenseRed, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactStatTile("فرق الخدمات المسجل", MoneyFormat.formatDzd(yearServiceProfit, privacy), EmeraldMain, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
                CompactStatTile("فرق المشاريع المسجل", MoneyFormat.formatDzd(yearProjectProfit, privacy), IncomeGreen, MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f), privacyMode = privacy, compact = true)
            }
            Spacer(Modifier.height(6.dp))
            val yearCombinedProfit = yearOrderSales - yearOrderCosts + yearServiceProfit + yearProjectProfit
            CompactStatTile(
                "الفارق بعد التكاليف المسجلة",
                MoneyFormat.formatDzd(yearCombinedProfit, privacy),
                if (yearCombinedProfit >= 0L) IncomeGreen else ExpenseRed,
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                Modifier.fillMaxWidth()
            , privacyMode = privacy, compact = true)
            Spacer(Modifier.height(6.dp))
            Text(
                "حركة الصندوق خلال السنة: وارد ${MoneyFormat.formatDzd(yearCashIn, privacy)} • صادر ${MoneyFormat.formatDzd(yearCashOut, privacy)} • الصافي ${MoneyFormat.formatDzd(yearCashIn - yearCashOut, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                softWrap = true
            )
            Text(
                "تنبيه: الفارق محسوب من التكاليف المسجلة فقط، ولا يمثل صافي الربح قبل تسجيل أجور العمل والكهرباء واستهلاك الماكينات والصيانة؛ وحركة الصندوق تعرض المقبوضات والمصروفات الفعلية.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Sewing Cashbox Tools (حركات صندوق الخياطة)
        SandooqiCard {
            SectionHeader(
                title = "حركات صندوق الخياطة",
                subtitle = "رصيد صندوق الخياطة: ${MoneyFormat.formatDzd(state.currentReport.sewing.balanceCents, privacy)}",
                icon = Icons.Rounded.PointOfSale,
                subtitleModifier = if (privacy) Modifier.blur(7.dp) else Modifier
            )
            Spacer(Modifier.height(10.dp))

            // 1) Meter Income
            Text("1. تسجيل مدخول بالمتر", style = MaterialTheme.typography.labelLarge, color = EmeraldMain)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = meterCount, onValueChange = { meterCount = it }, label = { Text("الأمتار") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = meterRate, onValueChange = { meterRate = it }, label = { Text("سعر المتر") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = meterNote, onValueChange = { meterNote = it }, label = { Text("الوصف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            SandooqiActionButton(
                onClick = {
                    val m = MoneyFormat.normalizeDigits(meterCount).replace(",", ".").toDoubleOrNull() ?: 0.0
                    val r = MoneyFormat.parseToCents(meterRate) ?: 0L
                    viewModel.addSewingMeterIncome(m, r, meterNote)
                    meterNote = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("إضافة لمدخول الخياطة") }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(Modifier.height(8.dp))

            // 2) Thread Consumption
            Text("2. تسجيل استهلاك الخيط", style = MaterialTheme.typography.labelLarge, color = ExpenseRed)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = threadQty, onValueChange = { threadQty = it }, label = { Text("العدد") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(value = threadPrice, onValueChange = { threadPrice = it }, label = { Text("السعر/بكرة") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            FilledTonalButton(onClick = {
                val q = MoneyFormat.normalizeDigits(threadQty).toIntOrNull() ?: 1
                val p = MoneyFormat.parseToCents(threadPrice) ?: 0L
                viewModel.addSewingThreadExpense(q, p)
            }, modifier = Modifier.fillMaxWidth()) { Text("خصم الخيط") }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(Modifier.height(8.dp))

            // 3) Manual Sewing Expense
            Text("3. تسجيل مصروف يدوي للورشة", style = MaterialTheme.typography.labelLarge, color = ExpenseRed)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = manualName, onValueChange = { manualName = it }, label = { Text("اسم الاستهلاك") }, singleLine = true, modifier = Modifier.weight(1.2f))
                OutlinedTextField(value = manualAmt, onValueChange = { manualAmt = it }, label = { Text("المبلغ") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.9f))
            }
            Spacer(Modifier.height(6.dp))
            FilledTonalButton(onClick = {
                val c = MoneyFormat.parseToCents(manualAmt) ?: 0L
                viewModel.addManualTransaction("sewing", "out", "استهلاك خياطة: $manualName", c, "sew_out")
                if (manualName.isNotBlank() && c > 0L) { manualName = ""; manualAmt = "" }
            }, modifier = Modifier.fillMaxWidth()) { Text("خصم المصروف") }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(Modifier.height(8.dp))

            // 4) Transfer to Family
            Text("4. تحويل إلى الحساب العائلي", style = MaterialTheme.typography.labelLarge, color = EmeraldMain)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = transferAmt, onValueChange = { transferAmt = it }, label = { Text("المبلغ المحوّل للبيت (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                Button(onClick = {
                    val c = MoneyFormat.parseToCents(transferAmt) ?: 0L
                    viewModel.transferBetweenAccounts("sewing", "family", c, "تحويل من صندوق الخياطة إلى العائلي")
                    if (c > 0L) transferAmt = ""
                }) { Text("تحويل للبيت") }
            }
        }

        // 5) Sewing Debts (ديون الخياطة)
        SandooqiCard {
            SectionHeader(title = "ديون الخياطة", subtitle = "مستحقات لكِ عند زبائن أو ديون لوازم عليكِ", icon = Icons.Rounded.ReceiptLong)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = dIsReceivable,
                    onClick = { dIsReceivable = true },
                    label = { Text("دين لكِ عند زبون (+)", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = IncomeGreen,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = BorderStroke(1.dp, if (dIsReceivable) IncomeGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = !dIsReceivable,
                    onClick = { dIsReceivable = false },
                    label = { Text("دين عليكِ لمحل (-)", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = ExpenseRed,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = BorderStroke(1.dp, if (!dIsReceivable) ExpenseRed else MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dName, onValueChange = { dName = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.weight(1.2f))
                OutlinedTextField(value = dAmt, onValueChange = { dAmt = it }, label = { Text("المبلغ") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.8f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = dDue, onValueChange = { dDue = it }, label = { Text("الاستحقاق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            SandooqiActionButton(
                onClick = {
                    val c = MoneyFormat.parseToCents(dAmt) ?: 0L
                    viewModel.addSewDebt(dIsReceivable, dName, c, dDue)
                    if (dName.isNotBlank() && c > 0L) { dName = ""; dAmt = ""; dDue = "" }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("تسجيل دين الخياطة") }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = dSearch, onValueChange = { dSearch = it }, label = { Text("بحث في ديون الخياطة...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("all" to "الكل", "open" to "غير مسددة", "paid" to "مسددة", "late" to "متأخرة").forEach { (k, lbl) ->
                    FilterChip(
                        selected = dFilter == k,
                        onClick = { dFilter = k },
                        label = { Text(lbl, maxLines = 1, fontWeight = if (dFilter == k) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (dFilter == k) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            filteredSewDebts.forEach { d ->
                val rem = max(0L, d.amountCents - d.paidCents)
                val isIn = d.kind == "sew_debt_in"
                Surface(
                    shape = RoundedCornerShape(visualIdentity.glyphRadius.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${d.creditor} (${if (isIn) "لكِ" else "عليكِ"})", style = MaterialTheme.typography.titleSmall)
                            Text("المتبقي: ${MoneyFormat.formatDzd(rem, privacy)} من ${MoneyFormat.formatDzd(d.amountCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = if (rem == 0L) IncomeGreen else if (isIn) EmeraldMain else ExpenseRed)
                        }
                        Row {
                            if (rem > 0L) {
                                TextButton(onClick = { onPaySewDebt(d) }) { Text(if (isIn) "تحصيل" else "تسديد") }
                            }
                            IconButton(onClick = { viewModel.deleteDebt(d.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SewingSummaryMetric(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    privacyMode: Boolean = false
) {
    val visualIdentity = LocalSandooqiVisualIdentity.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(visualIdentity.cardRadius.dp),
        color = accent.copy(alpha = 0.075f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, accent.copy(alpha = 0.22f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(visualIdentity.glyphRadius.dp),
                    color = accent.copy(alpha = 0.15f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(7.dp).size(19.dp)
                    )
                }
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    softWrap = true
                )
            }
            Text(
                value,
                modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 3,
                softWrap = true
            )
        }
    }
}
