package com.example.ui.screens

import com.example.ui.components.SandooqiActionButton

import com.example.ui.components.SectionPdfExportButton

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupManager
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewingMonthlyReportCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonthPickerRow
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile as CompactStatTile
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max
import kotlin.math.min

@Composable
fun ReportsScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val context = LocalContext.current
    val privacy = state.settings.privacyMode
    val rep = state.selectedReport
    var txQuery by remember { mutableStateOf("") }
    var txTypeFilter by remember { mutableStateOf("all") }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                val csv = BackupManager.buildMonthlyCsv(rep.ym, state.transactions, state.orders)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                viewModel.showToast("تم تصدير تقرير ${DateUtils.formatYM(rep.ym)} بنجاح")
            } catch (_: Exception) {
                viewModel.showToast("تعذر حفظ ملف CSV")
            }
        }
    }

    val last6Months = remember(rep.ym, state.transactions, state.monthRecords, state.settings) {
        (5 downTo 0).map { offset ->
            val ym = DateUtils.shiftYM(rep.ym, -offset)
            LedgerCalculator.computeMonthlyReport(ym, state.transactions, state.monthRecords, state.settings)
        }
    }

    val monthTx = remember(state.transactions, rep.ym, txQuery) {
        val q = txQuery.trim().lowercase()
        state.transactions.filter {
            it.ym == rep.ym && (q.isEmpty() || it.name.lowercase().contains(q) || it.creditor.lowercase().contains(q))
        }
    }

    val visibleMonthTx = remember(monthTx, txTypeFilter) {
        monthTx.filter { tx ->
            txTypeFilter == "all" || tx.type == txTypeFilter
        }
    }

    val categoryTotals = remember(state.transactions, rep.ym) {
        state.transactions.filter {
            it.ym == rep.ym && it.type == "out" && it.category != "order_refund" &&
                !LedgerCalculator.isDebtRepayment(it) && !LedgerCalculator.isInternalTransfer(it)
        }.groupBy { it.expenseCategory.ifBlank { it.category } }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }
            .entries.sortedByDescending { it.value }
    }

    // Monthly sewing workshop report: orders + customer sewing services.
    val monthlySewingOrders = remember(state.orders, rep.ym) {
        state.orders.filter { it.dateISO.startsWith(rep.ym) }
    }
    val monthlyActiveSewingOrders = remember(monthlySewingOrders) {
        monthlySewingOrders.filter { !it.isCancelled }
    }
    val monthlyCancelledSewingOrders = remember(monthlySewingOrders) {
        monthlySewingOrders.filter { it.isCancelled }
    }
    val monthlySewingServices = remember(state.sewServices, rep.ym) {
        state.sewServices.filter { it.ym == rep.ym && !it.isCancelled }
    }
    val monthlyCancelledSewingServices = remember(state.sewServices, rep.ym) {
        state.sewServices.filter { it.ym == rep.ym && it.isCancelled }
    }
    val monthlySewingSummary = remember(state.orders, state.sewServices, rep.ym) {
        SewingMonthlyReportCalculator.calculate(rep.ym, state.orders, state.sewServices)
    }
    val sewingSalesCents = monthlySewingSummary.salesCents
    val sewingCostsCents = monthlySewingSummary.costsCents
    val sewingCollectedCents = monthlySewingSummary.collectedCents
    val sewingReceivablesCents = monthlySewingSummary.receivablesCents
    val sewingRealizedNetCents = monthlySewingSummary.realizedNetCents
    val sewingExpectedNetCents = monthlySewingSummary.expectedNetCents

    // Daily and weekly workshop snapshots use order/service creation dates and exclude cancellations.
    val todaySewingISO = DateUtils.todayISO()
    val currentWeekSewingDates = remember(todaySewingISO) { DateUtils.weekDatesISO(0).map { it.first }.toSet() }
    val dailySewingOrders = remember(state.orders, todaySewingISO) {
        state.orders.filter { it.dateISO == todaySewingISO && !it.isCancelled }
    }
    val weeklySewingOrders = remember(state.orders, currentWeekSewingDates) {
        state.orders.filter { it.dateISO in currentWeekSewingDates && !it.isCancelled }
    }
    val dailySewingServices = remember(state.sewServices, todaySewingISO) {
        state.sewServices.filter { it.dateISO == todaySewingISO && !it.isCancelled }
    }
    val weeklySewingServices = remember(state.sewServices, currentWeekSewingDates) {
        state.sewServices.filter { it.dateISO in currentWeekSewingDates && !it.isCancelled }
    }

    // Family debt repayments are separated from ordinary expenses using the same
    // classifier as the ledger. Sewing-account repayments remain outside this family total.
    val debtPaymentsCents = remember(state.transactions, rep.ym) {
        state.transactions.filter { tx ->
            tx.ym == rep.ym &&
                tx.accountId in setOf("family", "personal") &&
                LedgerCalculator.isDebtRepayment(tx)
        }.sumOf { it.amountCents }
    }
    val combinedOpeningCents = rep.family.openingCents + rep.sewing.openingCents
    // Read-only provenance details for the opening balance. This intentionally does not
    // alter ledger calculations or any stored financial data.
    val familyBaseOpeningCents = rep.family.openingCents - rep.personal.openingCents
    val explicitCarryoverCents = state.monthRecords[rep.ym]?.carryoverInCents
    val previousYm = DateUtils.shiftYM(rep.ym, -1)
    val previousMonthRecord = state.monthRecords[previousYm]
    val priorFamilyMonths = remember(state.transactions, state.monthRecords, rep.ym) {
        (state.transactions.filter { it.ym < rep.ym && it.accountId == "family" }.map { it.ym } +
            state.monthRecords.keys.filter { it < rep.ym }).distinct().sorted()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            SectionPdfExportButton(
                title = "التقارير والتحليلات",
                fileName = "Hisabati_Report_${state.currentYM}.pdf",
                details = buildList {
                    add("الفترة: ${DateUtils.formatYM(rep.ym)}")
                    add("الرصيد المرحّل / الافتتاحي: ${MoneyFormat.formatDzd(combinedOpeningCents, false)}")
                    add("إيرادات الشهر: ${MoneyFormat.formatDzd(rep.combinedIncomeCents, false)}")
                    add("المصاريف العادية المسجلة: ${MoneyFormat.formatDzd(rep.combinedRecordedExpenseCents, false)}")
                    add("المبالغ المستردة للزبائن: ${MoneyFormat.formatDzd(rep.combinedRefundOutCents, false)}")
                    add("تسديد الديون: ${MoneyFormat.formatDzd(debtPaymentsCents, false)}")
                    add("صافي حركة الشهر النقدية: ${MoneyFormat.formatDzd(rep.combinedNetFlowCents, false)}")
                    add("الرصيد الختامي الفعلي: ${MoneyFormat.formatDzd(rep.combinedBalanceCents, false)}")
                    add("")
                    add("توزيع المصاريف حسب الفئة")
                    categoryTotals.forEach { (category, amount) ->
                        add("$category: ${MoneyFormat.formatDzd(amount, false)}")
                    }
                    add("")
                    add("تفاصيل الحركات الشهرية")
                    monthTx.sortedBy { it.dateISO }.forEach { tx ->
                        add("${tx.dateISO} | ${tx.name} | ${tx.expenseCategory.ifBlank { tx.category }} | ${tx.accountId} | ${tx.type} | ${MoneyFormat.formatDzd(tx.amountCents, false)} | ${tx.creditor} | ${tx.note}")
                    }
                    add("")
                    add("تقرير الخياطة")
                    add("عدد الطلبيات النشطة: ${monthlyActiveSewingOrders.size}")
                    add("عدد الطلبيات الملغاة المستبعدة من المؤشرات المالية: ${monthlyCancelledSewingOrders.size}")
                    add("المبيعات: ${MoneyFormat.formatDzd(sewingSalesCents, false)}")
                    add("المقبوضات بعد الاسترداد: ${MoneyFormat.formatDzd(sewingCollectedCents, false)}")
                    add("المواد واللوازم المسجلة: ${MoneyFormat.formatDzd(sewingCostsCents, false)}")
                    add("المتبقي عند الزبائن: ${MoneyFormat.formatDzd(sewingReceivablesCents, false)}")
                    add("المحصّل بعد التكاليف المسجلة: ${MoneyFormat.formatDzd(sewingRealizedNetCents, false)}")
                    add("المبيعات بعد التكاليف المسجلة: ${MoneyFormat.formatDzd(sewingExpectedNetCents, false)}")
                    monthlyActiveSewingOrders.forEach { order ->
                        add("طلبية #${order.id} | ${order.client} | ${order.item} | ${order.stage} | الإجمالي: ${MoneyFormat.formatDzd(order.totalCents, false)} | المقبوض: ${MoneyFormat.formatDzd(order.paidCents, false)} | المسترد: ${MoneyFormat.formatDzd(order.refundedCents, false)}")
                    }
                    if (monthlyCancelledSewingOrders.isNotEmpty()) {
                        add("")
                        add("الطلبيات الملغاة — محفوظة للتوثيق ومستبعدة من المبيعات والتكاليف")
                        monthlyCancelledSewingOrders.forEach { order ->
                            add("طلبية #${order.id} | ${order.client} | ${order.item} | الإجمالي الأصلي: ${MoneyFormat.formatDzd(order.totalCents, false)} | المقبوض: ${MoneyFormat.formatDzd(order.paidCents, false)} | المسترد: ${MoneyFormat.formatDzd(order.refundedCents, false)}")
                        }
                    }
                    monthlySewingServices.forEach { service ->
                        add("خدمة نشطة | ${service.dateISO} | ${service.client} | ${service.item} | السعر: ${MoneyFormat.formatDzd(service.priceCents, false)} | المقبوض: ${MoneyFormat.formatDzd(service.paidCents, false)}")
                    }
                    if (monthlyCancelledSewingServices.isNotEmpty()) {
                        add("")
                        add("خدمات الخياطة الملغاة — مستبعدة من المبيعات والمقبوضات المستحقة؛ تبقى تكاليفها المسجلة ضمن المصاريف، والحركات النقدية الأصلية محفوظة دون استرداد تلقائي")
                        monthlyCancelledSewingServices.forEach { service ->
                            add("خدمة ملغاة | ${service.dateISO} | ${service.client} | ${service.item} | السعر الأصلي: ${MoneyFormat.formatDzd(service.priceCents, false)} | المقبوض المسجل: ${MoneyFormat.formatDzd(service.paidCents, false)}")
                        }
                    }
                    add("")
                    add("مقارنة آخر ستة أشهر")
                    last6Months.forEach { month ->
                        add("${DateUtils.formatYM(month.ym)} | المداخيل: ${MoneyFormat.formatDzd(month.combinedIncomeCents, false)} | المصروف النقدي: ${MoneyFormat.formatDzd(month.combinedOutCashCents, false)} | صافي التدفق: ${MoneyFormat.formatDzd(month.combinedNetFlowCents, false)}")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            com.example.ui.components.FintechScreenHeader(
                title = "التقارير والتحليلات",
                subtitle = "صورة واضحة لأدائك المالي والورشة",
                icon = Icons.Rounded.InsertChart
            )
        }

        item {
            MonthPickerRow(
                ym = rep.ym,
                onPreviousMonth = { viewModel.selectReportMonth(DateUtils.shiftYM(rep.ym, -1)) },
                onNextMonth = { viewModel.selectReportMonth(DateUtils.shiftYM(rep.ym, 1)) }
            )
        }

        item {
            var showCarryoverDetails by remember(rep.ym) { mutableStateOf(false) }
            SandooqiCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(
                        title = "مصدر الرصيد المرحّل",
                        subtitle = "فحص تشخيصي للقراءة فقط — لا يغيّر أي بيانات",
                        icon = Icons.Rounded.ManageSearch
                    )
                    IconButton(onClick = { showCarryoverDetails = !showCarryoverDetails }) {
                        Icon(
                            if (showCarryoverDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showCarryoverDetails) "إخفاء التفاصيل" else "عرض التفاصيل"
                        )
                    }
                }
                Text(
                    "إجمالي الرصيد الافتتاحي: ${MoneyFormat.formatDzd(combinedOpeningCents, privacy)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "رصيد العائلة: ${MoneyFormat.formatDzd(familyBaseOpeningCents, privacy)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "الرصيد الشخصي القديم المدمج: ${MoneyFormat.formatDzd(rep.personal.openingCents, privacy)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "رصيد الخياطة الافتتاحي: ${MoneyFormat.formatDzd(rep.sewing.openingCents, privacy)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (showCarryoverDetails) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    if (explicitCarryoverCents != null) {
                        Text(
                            "طريقة رصيد العائلة: قيمة محفوظة مباشرة في سجل ${DateUtils.formatYM(rep.ym)}.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "القيمة المحفوظة: ${MoneyFormat.formatDzd(explicitCarryoverCents, privacy)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val previousClosed = previousMonthRecord?.isClosed == true
                        val previousMatches = previousClosed &&
                            previousMonthRecord?.carriedForwardCents == explicitCarryoverCents
                        Text(
                            when {
                                previousMatches -> "تطابق مع رصيد الإغلاق المحفوظ لشهر ${DateUtils.formatYM(previousYm)}."
                                previousClosed -> "سجل الشهر السابق مغلق، لكن رصيد إغلاقه لا يطابق القيمة الحالية."
                                else -> "لا يوجد سجل إغلاق مطابق للشهر السابق؛ قد تكون القيمة محفوظة من استيراد نسخة أو سجل سابق."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "طريقة رصيد العائلة: محسوب آلياً من السجلات السابقة، ولا توجد قيمة مرحّلة صريحة في سجل هذا الشهر.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "سجل الأشهر السابقة للعائلة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (priorFamilyMonths.isEmpty()) {
                        Text("لا توجد معاملات أو سجلات عائلية أقدم من هذا الشهر.")
                    } else {
                        priorFamilyMonths.forEach { month ->
                            val record = state.monthRecords[month]
                            val monthTransactions = state.transactions.filter {
                                it.ym == month && it.accountId == "family"
                            }
                            val cashIn = monthTransactions.filter {
                                it.type == "in" && !LedgerCalculator.isInternalTransfer(it) && !it.isCreditPurchase
                            }.sumOf { it.amountCents }
                            val cashOut = monthTransactions.filter {
                                it.type == "out" && !LedgerCalculator.isInternalTransfer(it) && !it.isCreditPurchase
                            }.sumOf { it.amountCents }
                            val transferIn = monthTransactions.filter {
                                LedgerCalculator.transferDirectionFor(it, "family") == "in"
                            }.sumOf { it.amountCents }
                            val transferOut = monthTransactions.filter {
                                LedgerCalculator.transferDirectionFor(it, "family") == "out"
                            }.sumOf { it.amountCents }
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            ) {
                                Text(
                                    DateUtils.formatYM(month),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "رواتب: ${MoneyFormat.formatDzd((record?.salary1Cents ?: 0L) + (record?.salary2Cents ?: 0L), privacy)} | وارد: ${MoneyFormat.formatDzd(cashIn, privacy)} | صادر: ${MoneyFormat.formatDzd(cashOut, privacy)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "تحويلات داخلة: ${MoneyFormat.formatDzd(transferIn, privacy)} | خارجة: ${MoneyFormat.formatDzd(transferOut, privacy)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "ترحيل محفوظ: ${record?.carryoverInCents?.let { MoneyFormat.formatDzd(it, privacy) } ?: "غير موجود"} | مغلق: ${if (record?.isClosed == true) "نعم" else "لا"} | رصيد الإغلاق: ${record?.carriedForwardCents?.let { MoneyFormat.formatDzd(it, privacy) } ?: "—"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                    Text(
                        "ملاحظة: هذه التفاصيل تعرض ما هو محفوظ حالياً فقط. لا يمكنها إثبات ما إذا كانت القيمة قد أُدخلت يدوياً أو وصلت عبر نسخة احتياطية إذا لم يحتفظ التطبيق بمصدر الإنشاء.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Surplus / Deficit Banner + Export CSV
        item {
            val net = rep.combinedNetFlowCents
            SandooqiCard(
                containerColor = if (net >= 0L) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "ملخص الأداء",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        DateUtils.formatYM(rep.ym),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                SectionHeader(
                    title = if (net >= 0L) "فائض تدفق الشهر" else "عجز تدفق الشهر",
                    subtitle = "المداخيل مقابل الصرف النقدي الفعلي",
                    icon = Icons.Rounded.BarChart
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = MoneyFormat.formatDzd(net, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(
                            color = (if (net >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error).copy(alpha = 0.20f),
                            offset = Offset(1.2f, 2f),
                            blurRadius = 2f
                        )
                    ),
                    color = if (net >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    softWrap = true
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactStatTile("الرصيد المرحّل", MoneyFormat.formatDzd(combinedOpeningCents, privacy), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.AccountBalanceWallet, privacyMode = privacy)
                    CompactStatTile("إيرادات الشهر", MoneyFormat.formatDzd(rep.combinedIncomeCents, privacy), MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.TrendingUp, privacyMode = privacy)
                    CompactStatTile("المصاريف العادية", MoneyFormat.formatDzd(rep.combinedRecordedExpenseCents, privacy), MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.ReceiptLong, privacyMode = privacy)
                    CompactStatTile("تسديد الديون", MoneyFormat.formatDzd(debtPaymentsCents, privacy), MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.Handshake, privacyMode = privacy)
                    CompactStatTile("المبالغ المستردة", MoneyFormat.formatDzd(rep.combinedRefundOutCents, privacy), MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.Refresh, privacyMode = privacy)
                    CompactStatTile("الصرف النقدي", MoneyFormat.formatDzd(rep.combinedOutCashCents, privacy), MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.ArrowDownward, privacyMode = privacy)
                    CompactStatTile("الرصيد الختامي", MoneyFormat.formatDzd(rep.combinedBalanceCents, privacy), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.AccountBalance, privacyMode = privacy)
                    CompactStatTile("صافي حركة الشهر", MoneyFormat.formatDzd(rep.combinedNetFlowCents, privacy), if (net >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.surface, Modifier.fillMaxWidth(), icon = Icons.Rounded.AutoGraph, privacyMode = privacy)
                }
                Spacer(Modifier.height(10.dp))
                SandooqiActionButton(
                    onClick = { csvLauncher.launch("Sandooqi_Report_${rep.ym}.csv") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير التقرير الشهري (Excel CSV)")
                }
            }
        }

        // Sewing workshop monthly profitability and loss report.
        item {
            SandooqiCard {
                SectionHeader(
                    title = "تقرير الخياطة: المبيعات والتكاليف والأرباح",
                    subtitle = "طلبيات الورشة وخدمات خياطة الزبائن لشهر ${DateUtils.formatYM(rep.ym)}",
                    icon = Icons.Rounded.ContentCut
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactStatTile(
                        "عدد الطلبيات غير الملغاة",
                        monthlyActiveSewingOrders.size.toString(),
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.surface,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.ContentCut
                    )
                    CompactStatTile(
                        "المبيعات",
                        MoneyFormat.formatDzd(sewingSalesCents, privacy),
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.surface,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.ShoppingBag,
                        privacyMode = privacy
                    )
                    CompactStatTile(
                        "المبالغ المقبوضة",
                        MoneyFormat.formatDzd(sewingCollectedCents, privacy),
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.surface,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.Payments,
                        privacyMode = privacy
                    )
                    CompactStatTile(
                        "المواد واللوازم المسجلة",
                        MoneyFormat.formatDzd(sewingCostsCents, privacy),
                        MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.surface,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.Inventory2,
                        privacyMode = privacy
                    )
                    CompactStatTile(
                        "المحصّل بعد التكاليف المسجلة",
                        MoneyFormat.formatDzd(sewingRealizedNetCents, privacy),
                        if (sewingRealizedNetCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.surface,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.CheckCircle,
                        privacyMode = privacy
                    )
                    CompactStatTile(
                        "المبيعات بعد التكاليف المسجلة",
                        MoneyFormat.formatDzd(sewingExpectedNetCents, privacy),
                        if (sewingExpectedNetCents >= 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.surface,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.ShowChart,
                        privacyMode = privacy
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("المبالغ المتبقية عند الزبائن", style = MaterialTheme.typography.bodySmall)
                    Text(
                        MoneyFormat.formatDzd(sewingReceivablesCents, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (monthlySewingOrders.isEmpty() && monthlySewingServices.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "لا توجد عمليات خياطة مسجلة في هذا الشهر.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "المحصّل بعد التكاليف المسجلة = المقبوضات بعد الاسترداد − المواد واللوازم المسجلة، والمبيعات بعد التكاليف المسجلة = المبيعات − المواد واللوازم. لا تُطرح أجرة الخياطة المسجلة في الطلبية لأنها سعر خدمة للزبون وليست تكلفة ورشة. هذه المؤشرات لا تمثل صافي الربح قبل تسجيل أجور العمل والكهرباء واستهلاك الماكينات والصيانة. تُستبعد الطلبيات الملغاة من ملخص الورشة؛ أما التقرير العام فيعرض القبض والاسترداد في الشهر الذي سُجلت فيه كل حركة، لذلك قد تختلف أرقام الشهرين عند إلغاء طلبية أو رد دفعة لاحقاً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (monthlyActiveSewingOrders.isNotEmpty()) {
                    val orderedSewingOrders = monthlyActiveSewingOrders.sortedByDescending { it.dateISO }
                    Spacer(Modifier.height(10.dp))
                    SectionHeader(
                        title = "تفصيل طلبيات الشهر",
                        subtitle = "قيمة كل طلبية وتكلفة المواد والمبلغ المتبقي",
                        icon = Icons.Rounded.ReceiptLong
                    )
                    orderedSewingOrders.forEachIndexed { orderIndex, order ->
                        val orderNetPaid = (order.paidCents - order.refundedCents).coerceAtLeast(0L)
                        val orderRemaining = LedgerCalculator.orderRemainingCents(order)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "#${order.id} • ${order.client} — ${order.item}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "التاريخ: ${order.dateISO} • الحالة: ${order.stage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("السعر: ${MoneyFormat.formatDzd(order.totalCents, privacy)}", style = MaterialTheme.typography.labelSmall)
                                Text("المواد: ${MoneyFormat.formatDzd(order.materialCostCents, privacy)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("المقبوض الصافي: ${MoneyFormat.formatDzd(orderNetPaid, privacy)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text("المتبقي: ${MoneyFormat.formatDzd(orderRemaining, privacy)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (orderIndex < orderedSewingOrders.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        item {
            SandooqiCard {
                SectionHeader(
                    title = "ملخص الخياطة اليومي والأسبوعي",
                    subtitle = "الطلبيات والخدمات المسجلة حسب تاريخ إنشائها، مع استبعاد الملغى",
                    icon = Icons.Rounded.Today
                )
                val dailyOrderSales = dailySewingOrders.sumOf { it.totalCents }
                val dailyOrderCollected = dailySewingOrders.sumOf { (it.paidCents - it.refundedCents).coerceAtLeast(0L) }
                val dailyOrderMaterials = dailySewingOrders.sumOf { it.materialCostCents }
                val weeklyOrderSales = weeklySewingOrders.sumOf { it.totalCents }
                val weeklyOrderCollected = weeklySewingOrders.sumOf { (it.paidCents - it.refundedCents).coerceAtLeast(0L) }
                val weeklyOrderMaterials = weeklySewingOrders.sumOf { it.materialCostCents }
                val dailyServiceSales = dailySewingServices.sumOf { it.priceCents }
                val dailyServiceCollected = dailySewingServices.sumOf { it.paidCents }
                val weeklyServiceSales = weeklySewingServices.sumOf { it.priceCents }
                val weeklyServiceCollected = weeklySewingServices.sumOf { it.paidCents }

                Text("اليوم • ${todaySewingISO}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("${dailySewingOrders.size} طلبيات • ${dailySewingServices.size} خدمات", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المبيعات: ${MoneyFormat.formatDzd(dailyOrderSales + dailyServiceSales, privacy)}", style = MaterialTheme.typography.bodySmall)
                    Text("المقبوض: ${MoneyFormat.formatDzd(dailyOrderCollected + dailyServiceCollected, privacy)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                Text("تكلفة مواد الطلبيات: ${MoneyFormat.formatDzd(dailyOrderMaterials, privacy)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                HorizontalDivider(Modifier.padding(vertical = 9.dp))
                val weekRangeLabel = DateUtils.weekDatesISO(0).let { "${it.first().first} — ${it.last().first}" }
                Text("هذا الأسبوع • ${weekRangeLabel}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("${weeklySewingOrders.size} طلبيات • ${weeklySewingServices.size} خدمات", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المبيعات: ${MoneyFormat.formatDzd(weeklyOrderSales + weeklyServiceSales, privacy)}", style = MaterialTheme.typography.bodySmall)
                    Text("المقبوض: ${MoneyFormat.formatDzd(weeklyOrderCollected + weeklyServiceCollected, privacy)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                Text("تكلفة مواد الطلبيات: ${MoneyFormat.formatDzd(weeklyOrderMaterials, privacy)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                Text(
                    "الأرقام مبنية على تاريخ تسجيل الطلبية أو الخدمة، ولا تعني بالضرورة تاريخ قبض الدفعات. راجع تقرير الحركات لمعرفة التدفقات النقدية حسب يوم تسجيلها.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 6-Month Bar Chart via Compose Canvas
        item {
            SandooqiCard {
                SectionHeader(
                    title = "مقارنة آخر 6 أشهر",
                    subtitle = "تطور الحركة المالية شهراً بعد شهر",
                    icon = Icons.Rounded.ShowChart
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(9.dp),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondary
                        ) {}
                        Text(
                            "المداخيل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(9.dp),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.error
                        ) {}
                        Text(
                            "المصاريف",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "6 أشهر",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                val maxVal = max(
                    1L,
                    last6Months.maxOf { max(it.combinedIncomeCents, it.combinedOutCashCents) }
                ).toFloat()
                val chartGridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                val incomeChartColor = MaterialTheme.colorScheme.secondary
                val expenseChartColor = MaterialTheme.colorScheme.error
                val selectedMonthGuideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                ) {
                    // Subtle guide lines make month-to-month comparisons easier to scan.
                    for (line in 1..3) {
                        val y = size.height * line / 4f
                        drawLine(
                            color = chartGridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }
                    if (last6Months.isNotEmpty()) {
                        val denominator = (last6Months.size - 1).coerceAtLeast(1).toFloat()
                        val incomePoints = last6Months.mapIndexed { index, month ->
                            Offset(
                                x = size.width * index / denominator,
                                y = size.height - (month.combinedIncomeCents.toFloat() / maxVal) * (size.height - 18f) - 9f
                            )
                        }
                        val expensePoints = last6Months.mapIndexed { index, month ->
                            Offset(
                                x = size.width * index / denominator,
                                y = size.height - (month.combinedOutCashCents.toFloat() / maxVal) * (size.height - 18f) - 9f
                            )
                        }
                        // Keep the selected reporting month visually anchored in the six-month trend.
                        val selectedIndex = last6Months.indexOfFirst { it.ym == rep.ym }
                        if (selectedIndex >= 0) {
                            val selectedX = size.width * selectedIndex / denominator
                            drawLine(
                                color = selectedMonthGuideColor,
                                start = Offset(selectedX, 0f),
                                end = Offset(selectedX, size.height),
                                strokeWidth = 1.5.dp.toPx()
                            )
                        }

                        fun smoothCurve(points: List<Offset>): Path {
                            return Path().apply {
                                if (points.isNotEmpty()) {
                                    moveTo(points.first().x, points.first().y)
                                    for (index in 0 until points.lastIndex) {
                                        val start = points[index]
                                        val end = points[index + 1]
                                        val middleX = (start.x + end.x) / 2f
                                        cubicTo(middleX, start.y, middleX, end.y, end.x, end.y)
                                    }
                                }
                            }
                        }

                        drawPath(
                            path = smoothCurve(incomePoints),
                            color = incomeChartColor,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = smoothCurve(expensePoints),
                            color = expenseChartColor,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        incomePoints.forEachIndexed { index, point ->
                            val selected = index == selectedIndex
                            if (selected) drawCircle(
                                color = incomeChartColor.copy(alpha = 0.16f),
                                radius = 9.dp.toPx(),
                                center = point
                            )
                            drawCircle(incomeChartColor, radius = if (selected) 5.dp.toPx() else 3.5.dp.toPx(), center = point)
                        }
                        expensePoints.forEachIndexed { index, point ->
                            val selected = index == selectedIndex
                            if (selected) drawCircle(
                                color = expenseChartColor.copy(alpha = 0.16f),
                                radius = 9.dp.toPx(),
                                center = point
                            )
                            drawCircle(expenseChartColor, radius = if (selected) 5.dp.toPx() else 3.5.dp.toPx(), center = point)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    last6Months.forEach { m ->
                        val isSelectedMonth = m.ym == rep.ym
                        Text(
                            DateUtils.formatShortMonth(m.ym),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelectedMonth) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelectedMonth) FontWeight.ExtraBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Category Breakdown
        if (categoryTotals.isNotEmpty()) {
            val totalOut = max(1L, categoryTotals.sumOf { it.value })
            item {
                SandooqiCard {
                    SectionHeader(title = "توزيع المصاريف حسب الفئة", icon = Icons.Rounded.DonutLarge)
                    Spacer(Modifier.height(12.dp))
                    val categoryColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.inversePrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
                            Canvas(modifier = Modifier.size(132.dp)) {
                                var startAngle = -90f
                                val strokeWidth = 20.dp.toPx()
                                categoryTotals.forEachIndexed { index, entry ->
                                    val sweep = entry.value.toFloat() / totalOut.toFloat() * 360f
                                    drawArc(
                                        color = categoryColors[index % categoryColors.size],
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 2.5f).coerceAtLeast(0f),
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "إجمالي المصاريف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyFormat.formatDzd(totalOut, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    categoryTotals.forEachIndexed { index, (cat, cents) ->
                        val ratio = min(1f, cents.toFloat() / totalOut.toFloat())
                        val animatedRatio by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = 650,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            label = "rep_cat_$cat"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(9.dp),
                                    shape = RoundedCornerShape(50),
                                    color = categoryColors[index % categoryColors.size]
                                ) {}
                                Text(cat, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                "${MoneyFormat.formatDzd(cents, privacy)} (${(ratio * 100).toInt()}%)", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedRatio },
                            color = categoryColors[index % categoryColors.size],
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(5.dp))
                        )
                    }
                }
            }
        }

        // Full Searchable Transaction Log
        item {
            OutlinedTextField(
                value = txQuery,
                onValueChange = { txQuery = it },
                label = { Text("تصفية حركات ${DateUtils.formatYM(rep.ym)}...") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (txQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { txQuery = "" },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "مسح البحث",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf("all" to "الكل", "in" to "المداخيل", "out" to "المصاريف").forEach { (key, label) ->
                    FilterChip(
                        selected = txTypeFilter == key,
                        onClick = { txTypeFilter = key },
                        label = {
                            Text(label, fontWeight = if (txTypeFilter == key) FontWeight.Bold else FontWeight.Medium)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (txTypeFilter == key) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)) else null,
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        if (visibleMonthTx.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "لا توجد حركات مطابقة في هذا الشهر",
                    description = "جرّب تغيير نوع الحركة أو إزالة نص البحث.",
                    icon = Icons.Rounded.SearchOff
                )
            }
        } else {
            items(visibleMonthTx, key = { it.id }) { tx ->
                val isTransfer = LedgerCalculator.isInternalTransfer(tx)
                val isCredit = tx.isCreditPurchase
                val isIn = tx.type == "in" || (isTransfer && LedgerCalculator.transferDirectionFor(tx, tx.accountId) == "in")
                val movementColor = when {
                    isTransfer -> MaterialTheme.colorScheme.primary
                    isCredit -> MaterialTheme.colorScheme.tertiary
                    isIn -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                }
                val amountPrefix = if (isIn) "+" else "-"
                SandooqiCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = movementColor.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, movementColor.copy(alpha = 0.22f))
                        ) {
                            Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when {
                                        isTransfer -> Icons.Rounded.SwapHoriz
                                        isCredit -> Icons.Rounded.CreditCard
                                        isIn -> Icons.Rounded.ArrowDownward
                                        else -> Icons.Rounded.ArrowUpward
                                    },
                                    contentDescription = null,
                                    tint = movementColor
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${tx.dateISO} • ${tx.expenseCategory.ifBlank { tx.category }}" + if (isCredit) " • دين" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$amountPrefix${MoneyFormat.formatDzd(tx.amountCents, privacy)}",
                            color = movementColor,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            maxLines = 2,
                            softWrap = true,
                            modifier = Modifier.widthIn(max = 132.dp).then(if (privacy) Modifier.blur(7.dp) else Modifier)
                        )
                    }
                }
            }
        }
    }
}
