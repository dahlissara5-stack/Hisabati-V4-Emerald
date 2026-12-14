package com.example.ui.screens.sewing

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CustomerMeasurementEntity
import com.example.data.local.TailoringOrderEntity
import com.example.domain.CatalogDefaults
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewingPieceLine
import com.example.domain.SewingPiecePricing
import com.example.domain.SewMaterialUsageCodec
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FintechScreenHeader
import com.example.ui.components.SandooqiActionButton
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.RecordActionIconButton
import com.example.ui.theme.*
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

data class DraftFabricLine(
    val source: String, // "customer" or "workshop"
    val name: String,
    val meters: Double,
    val rateCents: Long,
    val laborRateCents: Long,
    val buyRateCents: Long
) {
    val lineLaborCents: Long get() = Math.round(meters * laborRateCents)
    val customerFabricPriceCents: Long get() = if (source == "workshop") Math.round(meters * rateCents) else 0L
    val workshopBuyCostCents: Long get() = if (source == "workshop") Math.round(meters * buyRateCents) else 0L
}

data class DraftSupplyLine(
    val name: String,
    val costCents: Long,
    val stockId: Long? = null,
    val stockQty: Double = 0.0
)

data class DraftFabricStockUse(
    val stockId: Long,
    val name: String,
    val usedMeters: Double,
    val wasteMeters: Double
) {
    val totalMeters: Double get() = usedMeters + wasteMeters
}

fun LazyListScope.sewingOrdersItems(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    showOrderForm: Boolean,
    onToggleOrderForm: (Boolean) -> Unit,
    prefillClient: String,
    prefillPhone: String,
    prefillMeasSummary: String,
    onClearPrefill: () -> Unit,
    onPayOrder: (TailoringOrderEntity) -> Unit,
    onCancelOrder: (TailoringOrderEntity) -> Unit
) {
    item {
        SandooqiCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintechScreenHeader(
                    title = "إدارة الطلبات",
                    subtitle = "${state.workshopSummary.openOrdersCount} جارية من أصل ${state.workshopSummary.totalOrdersCount}",
                    icon = Icons.Rounded.ReceiptLong,
                    modifier = Modifier.weight(1f)
                )
                SandooqiActionButton(
                    onClick = { onToggleOrderForm(!showOrderForm) },
                    modifier = Modifier.testTag("sew_new_order_toggle")
                ) {
                    Icon(if (showOrderForm) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (showOrderForm) "عرض الدفتر" else "+ طلبية جديدة")
                }
            }
        }
    }

    if (showOrderForm) {
        item {
            NewOrderBuilderCard(
                state = state,
                viewModel = viewModel,
                prefillClient = prefillClient,
                prefillPhone = prefillPhone,
                prefillMeasSummary = prefillMeasSummary,
                onSaved = {
                    onClearPrefill()
                    onToggleOrderForm(false)
                }
            )
        }
        return
    }

    item {
        OrderFinancialSummary(state = state)
    }

    item {
        WorkerLoadSummary(state = state)
    }

    item {
        FabricConsumptionAuditCard(orders = state.orders, privacy = state.settings.privacyMode)
    }

    item {
        OrderListControls(state = state, viewModel = viewModel, onPayOrder = onPayOrder, onCancelOrder = onCancelOrder)
    }
}

@Composable
private fun OrderFinancialSummary(state: SandooqiUiState) {
    val summary = state.workshopSummary
    val privacy = state.settings.privacyMode
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OrderSummaryTile(
                label = "إجمالي الطلبات",
                value = MoneyFormat.formatDzd(summary.activeSalesCents, privacy),
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                privacy = privacy
            )
            OrderSummaryTile(
                label = "المحصّل نقداً",
                value = MoneyFormat.formatDzd(summary.collectedNetCents, privacy),
                accent = IncomeGreen,
                modifier = Modifier.weight(1f),
                privacy = privacy
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OrderSummaryTile(
                label = "المحصّل بعد المواد",
                value = MoneyFormat.formatDzd(summary.realizedProfitCents, privacy),
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                privacy = privacy
            )
            OrderSummaryTile(
                label = "المتبقي عند الزبائن",
                value = MoneyFormat.formatDzd(summary.clientReceivablesCents, privacy),
                accent = if (summary.clientReceivablesCents > 0L) GoldAccent else IncomeGreen,
                modifier = Modifier.weight(1f),
                privacy = privacy
            )
        }
    }
}

@Composable
private fun OrderSummaryTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    privacy: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, softWrap = true)
            Text(
                value,
                modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = AlexandriaDisplayFontFamily,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(
                        color = accent.copy(alpha = 0.22f),
                        offset = Offset(0.8f, 1.2f),
                        blurRadius = 1.8f
                    )
                ),
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 2,
                softWrap = true
            )
        }
    }
}

@Composable
private fun OrderListControls(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    onPayOrder: (TailoringOrderEntity) -> Unit,
    onCancelOrder: (TailoringOrderEntity) -> Unit
) {
    val context = LocalContext.current
    val privacy = state.settings.privacyMode
    val today = DateUtils.todayISO()
    val prepSteps = listOf("قص", "سرفلة", "خياطة", "كيّ وتغليف")

    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") } // all, open, today, done, cancelled, late
    var sortBy by remember { mutableStateOf("due") } // due, new, old
    var pendingDeleteOrder by remember { mutableStateOf<TailoringOrderEntity?>(null) }
    var pendingEditOrder by remember { mutableStateOf<TailoringOrderEntity?>(null) }

    val filteredOrders = remember(state.orders, search, statusFilter, sortBy, today) {
        val q = search.trim().lowercase()
        val numericQuery = q.filter(Char::isDigit)
        state.orders.filter { o ->
            val phoneDigits = o.phone.filter(Char::isDigit)
            val matchQ = q.isEmpty() ||
                o.client.lowercase().contains(q) ||
                o.item.lowercase().contains(q) ||
                o.phone.contains(q) ||
                (numericQuery.isNotEmpty() && (
                    phoneDigits.contains(numericQuery) ||
                    o.id.toString().contains(numericQuery)
                ))
            val matchStatus = when (statusFilter) {
                "open" -> !o.isCancelled && !o.isDone
                "today" -> !o.isCancelled && !o.isDone && o.dueDateISO == today
                "done" -> !o.isCancelled && o.isDone
                "cancelled" -> o.isCancelled
                "late" -> !o.isCancelled && !o.isDone && o.dueDateISO.isNotBlank() && o.dueDateISO < today
                else -> true
            }
            matchQ && matchStatus
        }.let { list ->
            when (sortBy) {
                "new" -> list.sortedByDescending { it.id }
                "old" -> list.sortedBy { it.id }
                else -> list.sortedWith(compareBy<TailoringOrderEntity> { it.isCancelled }.thenBy { it.isDone }.thenBy { it.dueDateISO.ifBlank { "9999-99-99" } })
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SandooqiCard {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث باسم الزبون، رقم الطلب، أو الهاتف...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                trailingIcon = {
                    if (search.isNotBlank()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("sew_order_search_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "all" to "الكل",
                    "open" to "الجارية",
                    "today" to "تسليم اليوم",
                    "late" to "المتأخرة",
                    "done" to "الأرشيف",
                    "cancelled" to "الملغاة"
                ).forEach { (k, lbl) ->
                    FilterChip(
                        selected = statusFilter == k,
                        onClick = { statusFilter = k },
                        label = { Text(lbl, fontWeight = if (statusFilter == k) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (statusFilter == k) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("due" to "الأقرب تسليماً", "new" to "الأحدث", "old" to "الأقدم").forEach { (k, lbl) ->
                    FilterChip(
                        selected = sortBy == k,
                        onClick = { sortBy = k },
                        label = { Text(lbl, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (sortBy == k) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            val hasNoOrdersAtAll = state.orders.isEmpty()
            EmptyStateCard(
                title = if (hasNoOrdersAtAll) "ورشة هادئة اليوم!" else "لا توجد طلبيات مطابقة",
                description = if (hasNoOrdersAtAll) {
                    "لا توجد طلبات حالياً. ابدأ يومك بإضافة أول طلبية وسجّل تفاصيل القماش والمقاسات."
                } else {
                    "لم نعثر على طلبية بهذه المواصفات. جرّب تغيير البحث أو حالة الطلب."
                },
                icon = Icons.Rounded.ContentCut
            )
        } else {
            filteredOrders.forEach { order ->
                val rem = LedgerCalculator.orderRemainingCents(order)
                val isLate = !order.isCancelled && !order.isDone && order.dueDateISO.isNotBlank() && order.dueDateISO < today
                Column(Modifier.fillMaxWidth()) {
                    var expanded by remember(order.id) { mutableStateOf(false) }
                    var workerDialogOpen by remember(order.id) { mutableStateOf(false) }
                    var workerDraft by remember(order.id) { mutableStateOf(order.assignedWorker) }
                    var markDeliveredDialogOpen by remember(order.id) { mutableStateOf(false) }
                    var collectRemainingAtDelivery by remember(order.id) { mutableStateOf(true) }
                    var restoreOrderDialogOpen by remember(order.id) { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(order.client, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            Text(order.item, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text("#${order.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    order.isCancelled -> MaterialTheme.colorScheme.errorContainer
                                    order.isDone -> IncomeGreen.copy(alpha = 0.12f)
                                    isLate -> ExpenseRed.copy(alpha = 0.12f)
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                }
                            ) {
                                Text(
                                    text = if (order.isCancelled) "ملغاة" else if (order.isDone) "مكتملة" else if (isLate) "متأخرة" else order.stage,
                                    color = when {
                                        order.isCancelled -> MaterialTheme.colorScheme.onErrorContainer
                                        order.isDone -> IncomeGreen
                                        isLate -> ExpenseRed
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1
                                )
                            }
                            Text(
                                order.dueDateISO.ifBlank { "دون موعد" },
                                color = if (isLate) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.85f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(MoneyFormat.formatDzd(order.totalCents, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "تفاصيل الطلبية", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (expanded) {


                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (order.assignedWorker.isBlank()) "لم يُعيّن خياط بعد" else "الخياط المسؤول: ${order.assignedWorker}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (order.assignedWorker.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(onClick = { workerDraft = order.assignedWorker; workerDialogOpen = true }) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (order.assignedWorker.isBlank()) "تعيين خياط" else "تغيير")
                        }
                    }
                    if (workerDialogOpen) {
                        AlertDialog(
                            onDismissRequest = { workerDialogOpen = false },
                            title = { Text("تعيين الخياط للطلبية") },
                            text = {
                                OutlinedTextField(
                                    value = workerDraft,
                                    onValueChange = { workerDraft = it },
                                    label = { Text("اسم الخياط / الخياطة") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.assignOrderWorker(order, workerDraft)
                                    workerDialogOpen = false
                                }) { Text("حفظ التعيين") }
                            },
                            dismissButton = {
                                TextButton(onClick = { workerDialogOpen = false }) { Text("إلغاء") }
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(
                            Triple("قيمة الطلبية", MoneyFormat.formatDzd(order.totalCents, privacy), MaterialTheme.colorScheme.primary),
                            Triple("المسدّد", MoneyFormat.formatDzd(order.paidCents - order.refundedCents, privacy), IncomeGreen),
                            Triple("الرصيد المتبقي", MoneyFormat.formatDzd(rem, privacy), if (rem > 0L && !order.isCancelled) GoldAccent else IncomeGreen)
                        ).forEach { (label, value, accent) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    Text(value, modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
                                }
                            }
                        }
                    }
                    if (order.adjustmentCents != 0L) {
                        Text(
                            text = if (order.adjustmentCents < 0L) "قيمة الخصم: ${MoneyFormat.formatDzd(-order.adjustmentCents, privacy)}"
                            else "قيمة الزيادة: ${MoneyFormat.formatDzd(order.adjustmentCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (order.adjustmentCents < 0L) IncomeGreen else GoldAccent
                        )
                    }
                    val estimatedMaterialCost = order.materialCostCents
                    val estimatedProfit = order.totalCents - estimatedMaterialCost
                    Text(
                        text = "المواد واللوازم المسجّلة: ${MoneyFormat.formatDzd(estimatedMaterialCost, privacy)} • الفارق بعد تكلفتها: ${MoneyFormat.formatDzd(estimatedProfit, privacy)}",
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).then(if (privacy) Modifier.blur(7.dp) else Modifier),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (estimatedProfit >= 0L) IncomeGreen else ExpenseRed,
                        maxLines = 3,
                        softWrap = true,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Start
                    )
                    val savedPieceLines = remember(order.id, order.pieceLinesJson) { SewingPiecePricing.decode(order.pieceLinesJson) }
                    if (savedPieceLines.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("تفاصيل الأعمال بالقطعة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            savedPieceLines.forEach { line ->
                                Text("${line.name}: ${line.quantity} × ${MoneyFormat.formatDzd(line.unitPriceCents, privacy)} = ${MoneyFormat.formatDzd(SewingPiecePricing.lineTotalCents(line) ?: 0L, privacy)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (order.fabricsSummary.isNotBlank()) {
                        Text("تفاصيل الأقمشة: ${order.fabricsSummary}", modifier = Modifier.fillMaxWidth().padding(top = 3.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, softWrap = true)
                    }
                    if (order.suppliesSummary.isNotBlank()) {
                        Text("تفاصيل اللوازم: ${order.suppliesSummary}", modifier = Modifier.fillMaxWidth().padding(top = 3.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, softWrap = true)
                    }
                    if (order.isCancelled && order.stockUsageData.isNotBlank()) {
                        val usageById = remember(order.id, order.stockUsageData) {
                            SewMaterialUsageCodec.decode(order.stockUsageData).associateBy { it.materialId }
                        }
                        val returnedStock = remember(order.id, order.stockReturnData) {
                            SewMaterialUsageCodec.decodeReturns(order.stockReturnData)
                        }
                        val returnSummary = if (returnedStock.isEmpty()) {
                            "لم تُسجل مواد مرتجعة"
                        } else {
                            returnedStock.entries.joinToString(" • ") { (id, quantity) ->
                                val snapshot = usageById[id]
                                "${snapshot?.name ?: "مادة"}: ${formatSewStockQuantity(quantity)} ${snapshot?.unit.orEmpty()}"
                            }
                        }
                        Text(
                            "إرجاع المخزون: $returnSummary",
                            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            softWrap = true
                        )
                    }
                    if (order.measurementsSummary.isNotBlank()) {
                        Text("مقاسات التفصيل: ${order.measurementsSummary}", modifier = Modifier.fillMaxWidth().padding(top = 3.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, softWrap = true)
                    }

                    if (!order.isCancelled && !order.isDone) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CatalogDefaults.sewingStages.filter { it != "تم التسليم" }.forEach { st ->
                                FilterChip(
                                    selected = order.stage == st,
                                    onClick = { viewModel.updateOrderStage(order, st) },
                                    label = { Text(st, maxLines = 1, fontWeight = if (order.stage == st) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    border = if (order.stage == st) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                                )
                            }
                        }
                        val productionStageIndex = CatalogDefaults.sewingStages.indexOf(order.stage).coerceAtLeast(0)
                        val productionProgress = if (CatalogDefaults.sewingStages.size <= 1) 1f else
                            productionStageIndex.toFloat() / (CatalogDefaults.sewingStages.size - 1).toFloat()
                        val productionHistory = parseProductionStageHistory(order.stageHistory)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("تقدم الإنتاج", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${(productionProgress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = productionProgress,
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                "سجل مراحل التنفيذ",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (productionHistory.isEmpty()) {
                                Text(
                                    "سيبدأ تسجيل أوقات المراحل من أول تغيير قادم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                productionHistory.takeLast(5).asReversed().forEach { event ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(event.second, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.getDefault()).format(Date(event.first)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (!order.isDone && !order.isCancelled) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { markDeliveredDialogOpen = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("تأكيد التسليم ونقلها للأرشيف", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (markDeliveredDialogOpen) {
                            AlertDialog(
                                onDismissRequest = { markDeliveredDialogOpen = false },
                                title = { Text("تأكيد تسليم الطلبية") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("هل استلم الزبون طلبيته؟")
                                        Text("المتبقي على الزبون: ${MoneyFormat.formatDzd(rem, state.settings.privacyMode)}", fontWeight = FontWeight.Bold)
                                        if (rem > 0L) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clickable { collectRemainingAtDelivery = true },
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = collectRemainingAtDelivery,
                                                    onClick = { collectRemainingAtDelivery = true }
                                                )
                                                Text("تسديد المبلغ المتبقي الآن")
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clickable { collectRemainingAtDelivery = false },
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = !collectRemainingAtDelivery,
                                                    onClick = { collectRemainingAtDelivery = false }
                                                )
                                                Text("تسجيل المبلغ المتبقي ديناً على الزبون")
                                            }
                                        } else {
                                            Text("الطلبية مسددة بالكامل؛ سيتم نقلها إلى الأرشيف.")
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        viewModel.completeOrderDelivery(
                                            order = order,
                                            collectRemaining = collectRemainingAtDelivery,
                                            requestId = UUID.randomUUID().toString()
                                        )
                                        markDeliveredDialogOpen = false
                                    }) {
                                        Text(
                                            when {
                                                rem <= 0L -> "تأكيد التسليم"
                                                collectRemainingAtDelivery -> "تسديد وتسليم"
                                                else -> "تسجيل الدين والتسليم"
                                            }
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { markDeliveredDialogOpen = false }) { Text("رجوع") }
                                }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prepSteps.forEachIndexed { idx, stepLabel ->
                                val checked = (order.checklistMask and (1 shl idx)) != 0
                                FilterChip(
                                    selected = checked,
                                    onClick = { viewModel.toggleOrderChecklist(order, idx) },
                                    label = { Text(stepLabel, maxLines = 1, fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    border = if (checked) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (rem > 0L) {
                                Button(
                                    onClick = { onPayOrder(order) },
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) { Text("دفعة", fontWeight = FontWeight.Bold) }
                            }
                            OutlinedButton(
                                onClick = {
                                    val msg = "السلام عليكم ${order.client}، طلبيتك (${order.item}) جاهزة للتسليم. المتبقي: ${MoneyFormat.formatDzd(rem)}."
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "إشعار جاهزية الطلبية"))
                                },
                                modifier = Modifier.heightIn(min = 46.dp)
                            ) { Text("جاهزة", fontWeight = FontWeight.SemiBold) }
                            OutlinedButton(
                                onClick = {
                                    val receipt = buildString {
                                        appendLine("وصل طلبية خياطة #${order.id} — صندوقي")
                                        appendLine("الزبونة: ${order.client}")
                                        appendLine("الموديل: ${order.item}")
                                        appendLine("الحالة: ${order.stage}")
                                        appendLine("الإجمالي: ${MoneyFormat.formatDzd(order.totalCents)}")
                                        appendLine("المدفوع: ${MoneyFormat.formatDzd(order.paidCents - order.refundedCents)}")
                                        appendLine("المتبقي: ${MoneyFormat.formatDzd(rem)}")
                                        if (order.dueDateISO.isNotBlank()) appendLine("موعد التسليم: ${order.dueDateISO}")
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, receipt)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "مشاركة وصل الطلبية"))
                                },
                                modifier = Modifier
                            ) { Text("وصل") }
                            RecordActionIconButton(onClick = { pendingEditOrder = order }, icon = Icons.Rounded.Edit, contentDescription = "تعديل الطلبية")
                            RecordActionIconButton(onClick = { onCancelOrder(order) }, icon = Icons.Rounded.Cancel, contentDescription = "إلغاء الطلبية", destructive = true)
                            RecordActionIconButton(onClick = { pendingDeleteOrder = order }, icon = Icons.Rounded.DeleteOutline, contentDescription = "حذف الطلبية", destructive = true)
                        }
                    } else {
                        if (order.isDone && !order.isCancelled) {
                            val archivedHistory = parseProductionStageHistory(order.stageHistory)
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    "سجل مراحل الطلبية المؤرشفة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (archivedHistory.isEmpty()) {
                                    Text(
                                        "لا يوجد سجل مراحل سابق محفوظ لهذه الطلبية.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    archivedHistory.takeLast(8).asReversed().forEach { event ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                event.second,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.getDefault()).format(Date(event.first)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = { restoreOrderDialogOpen = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("إعادة الطلبية إلى الجاري", fontWeight = FontWeight.Bold)
                            }
                            if (restoreOrderDialogOpen) {
                                AlertDialog(
                                    onDismissRequest = { restoreOrderDialogOpen = false },
                                    title = { Text("استرجاع الطلبية من الأرشيف") },
                                    text = { Text("ستعود الطلبية إلى قائمة الطلبيات الجارية مع الاحتفاظ بسجل المراحل والدفعات السابق.") },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            viewModel.updateOrderStage(order, CatalogDefaults.sewingStages.firstOrNull() ?: "قيد التنفيذ")
                                            restoreOrderDialogOpen = false
                                        }) { Text("إعادة إلى الجاري") }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { restoreOrderDialogOpen = false }) { Text("إلغاء") }
                                    }
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { pendingEditOrder = order }) { Text("تعديل البيانات") }
                            TextButton(onClick = { pendingDeleteOrder = order }) { Text("حذف من الدفتر") }
                        }
                    }
                
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.72f))
                }
            }
        }
        pendingEditOrder?.let { orderToEdit ->
            EditTailoringOrderDialog(
                order = orderToEdit,
                onDismiss = { pendingEditOrder = null },
                onSave = { updated ->
                    viewModel.updateTailoringOrder(updated)
                    pendingEditOrder = null
                }
            )
        }
        pendingDeleteOrder?.let { orderToDelete ->
            AlertDialog(
                onDismissRequest = { pendingDeleteOrder = null },
                title = { Text("تأكيد حذف الطلبية") },
                text = {
                    Text(
                        "هل تريد حذف طلبية «${orderToDelete.item}» للزبون «${orderToDelete.client}»؟ سيتم حذف سجل الطلبية نهائياً."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteTailoringOrder(orderToDelete)
                            pendingDeleteOrder = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("confirm_delete_sewing_order_button")
                    ) { Text("حذف الطلبية") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteOrder = null }) { Text("إلغاء") }
                }
            )
        }
    }
}


@Composable
private fun EditTailoringOrderDialog(
    order: TailoringOrderEntity,
    onDismiss: () -> Unit,
    onSave: (TailoringOrderEntity) -> Unit
) {
    var client by remember(order.id) { mutableStateOf(order.client) }
    var phone by remember(order.id) { mutableStateOf(order.phone) }
    var item by remember(order.id) { mutableStateOf(order.item) }
    var totalText by remember(order.id) { mutableStateOf(MoneyFormat.formatNumberOnly(order.totalCents)) }
    var dueDate by remember(order.id) { mutableStateOf(order.dueDateISO) }
    var fittingDate by remember(order.id) { mutableStateOf(order.fittingDateISO) }
    var note by remember(order.id) { mutableStateOf(order.note) }
    val totalCents = MoneyFormat.parseToCents(totalText)
    val netCollected = (order.paidCents - order.refundedCents).coerceAtLeast(0L)
    val valid = client.isNotBlank() && item.isNotBlank() &&
        totalCents != null && totalCents > 0L && totalCents >= netCollected

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الطلبية #${order.id}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(client, { client = it }, label = { Text("اسم الزبونة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                OutlinedTextField(item, { item = it }, label = { Text("الموديل / نوع الطلبية") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(totalText, { totalText = it }, label = { Text("السعر الإجمالي (دج)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(dueDate, { dueDate = it }, label = { Text("موعد التسليم (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fittingDate, { fittingDate = it }, label = { Text("موعد البروفة (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Text(
                    "سيتم الحفاظ على الدفعات والاستردادات والمخزون ومرحلة التنفيذ. لا يمكن خفض السعر عن صافي المبلغ المحصّل.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (totalCents != null && totalCents < netCollected) {
                    Text("السعر الجديد أقل من صافي المبلغ المحصّل: ${MoneyFormat.formatDzd(netCollected)}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    onSave(order.copy(
                        client = client.trim(),
                        phone = phone.trim(),
                        item = item.trim(),
                        totalCents = totalCents ?: order.totalCents,
                        dueDateISO = dueDate.trim(),
                        fittingDateISO = fittingDate.trim(),
                        note = note.trim()
                    ))
                },
                modifier = Modifier.testTag("save_sewing_order_edit_button")
            ) { Text("حفظ التعديلات") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun FabricConsumptionAuditCard(
    orders: List<TailoringOrderEntity>,
    privacy: Boolean
) {
    val entries = remember(orders) {
        orders.filter { it.fabricsSummary.contains("إجمالي مخصوم") }
            .sortedByDescending { it.id }
    }
    var expanded by remember { mutableStateOf(false) }

    SandooqiCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("سجل مراجعة استهلاك القماش", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${entries.size} طلبية تحتوي على تفاصيل الاستهلاك والهدر",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "إخفاء" else "مراجعة")
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }
        }
        if (expanded) {
            if (entries.isEmpty()) {
                Text(
                    "لا توجد سجلات استهلاك قماش محفوظة بعد. ستظهر هنا تفاصيل الأمتار المستخدمة والهدر بعد حفظ الطلبيات الجديدة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                entries.forEach { order ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "طلبية #${order.id} • ${order.client} • ${order.item}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val status = when {
                            order.isCancelled -> "ملغاة"
                            order.isDone -> "تم التسليم • في الأرشيف"
                            else -> order.stage
                        }
                        Text("الحالة: $status", style = MaterialTheme.typography.bodySmall, color = if (order.isDone) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                        if (order.phone.isNotBlank()) Text("الهاتف: ${order.phone}", style = MaterialTheme.typography.bodySmall)
                        Text("تاريخ الطلب: ${order.dateISO}  •  موعد التسليم: ${order.dueDateISO.ifBlank { "غير محدد" }}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("قيمة الطلب: ${MoneyFormat.formatDzd(order.totalCents, privacy)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).then(if (privacy) Modifier.blur(7.dp) else Modifier))
                            Text("المدفوع: ${MoneyFormat.formatDzd(order.paidCents, privacy)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).then(if (privacy) Modifier.blur(7.dp) else Modifier))
                        }
                        Text("المتبقي: ${MoneyFormat.formatDzd(LedgerCalculator.orderRemainingCents(order), privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "تفاصيل استهلاك القماش:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            order.fabricsSummary.split(" | ")
                                .filter { it.contains("إجمالي مخصوم") }
                                .joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (order.note.isNotBlank()) {
                            Text("ملاحظات الطلبية: ${order.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Text(
                "سجل للمراجعة فقط؛ لا يغيّر الكميات أو القيود المالية.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
@Composable
private fun NewOrderBuilderCard(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    prefillClient: String,
    prefillPhone: String,
    prefillMeasSummary: String,
    onSaved: () -> Unit
) {
    val privacy = state.settings.privacyMode
    var client by remember(prefillClient) { mutableStateOf(prefillClient) }
    var phone by remember(prefillPhone) { mutableStateOf(prefillPhone) }
    var item by remember { mutableStateOf("") }
    var fittingISO by remember { mutableStateOf("") }
    var dueISO by remember { mutableStateOf(DateUtils.todayISO()) }
    var photoUri by remember { mutableStateOf("") }

    var orderMeterRateText by remember { mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.meterPriceCents)) }
    var flatLaborText by remember { mutableStateOf("0") }
    var alkafText by remember { mutableStateOf("0") }
    var adjustmentText by remember { mutableStateOf("0") }
    var depositText by remember { mutableStateOf("0") }
    var registerRemainingAsDebt by remember { mutableStateOf(false) }

    // Fabrics editor
    var showFabrics by remember { mutableStateOf(false) }
    var fabSource by remember { mutableStateOf("customer") }
    var fabName by remember { mutableStateOf("") }
    var fabMetersText by remember { mutableStateOf("") }
    var fabRateText by remember { mutableStateOf("") }
    var fabLaborRateText by remember { mutableStateOf("") }
    var fabBuyRateText by remember { mutableStateOf("") }
    val fabricLines = remember { mutableStateListOf<DraftFabricLine>() }

    // Piece-priced work lines are independent from meter-priced fabric/labor lines.
    var showPieceWork by remember { mutableStateOf(false) }
    var pieceName by remember { mutableStateOf("") }
    var pieceQuantityText by remember { mutableStateOf("1") }
    var pieceUnitPriceText by remember { mutableStateOf("") }
    val pieceLines = remember { mutableStateListOf<SewingPieceLine>() }

    // Fabric consumption from workshop meter stock (separate from customer-owned fabric).
    var selectedFabricStockId by remember { mutableStateOf<Long?>(null) }
    var fabricUsedMetersText by remember { mutableStateOf("") }
    var fabricWasteMetersText by remember { mutableStateOf("0") }
    val fabricStockUses = remember { mutableStateListOf<DraftFabricStockUse>() }

    // Supplies & stock
    var showSupplies by remember { mutableStateOf(false) }
    var supName by remember { mutableStateOf("خيط") }
    var supCostText by remember { mutableStateOf("") }
    val supplyLines = remember { mutableStateListOf<DraftSupplyLine>() }
    val stockCostDrafts = remember { mutableStateMapOf<Long, String>() }

    // Measurements
    var showMeasurements by remember { mutableStateOf(prefillMeasSummary.isNotBlank()) }
    var mLen by remember { mutableStateOf("") }
    var mWidth by remember { mutableStateOf("") }
    var mSh by remember { mutableStateOf("") }
    var mChest by remember { mutableStateOf("") }
    var mWaist by remember { mutableStateOf("") }
    var mHip by remember { mutableStateOf("") }
    var mSleeve by remember { mutableStateOf("") }
    var mNote by remember { mutableStateOf(prefillMeasSummary) }

    // Pricing Estimator
    var showEstimator by remember { mutableStateOf(false) }
    var estHoursText by remember { mutableStateOf("0") }
    var estLaborHourText by remember { mutableStateOf("250") }
    var estUtilitiesText by remember { mutableStateOf("0") }
    var estMachineText by remember { mutableStateOf("0") }
    var estWastagePctText by remember { mutableStateOf("0") }
    var estExtraText by remember { mutableStateOf("0") }
    var estProfitPctText by remember { mutableStateOf("15") }

    val orderPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri.toString() }

    val totalMeters = fabricLines.sumOf { it.meters }
    val fabricLaborCents = fabricLines.sumOf { it.lineLaborCents }
    val pieceLaborCents = SewingPiecePricing.totalCents(pieceLines)
    val safePieceLaborCents = pieceLaborCents ?: 0L
    val piecePricingValid = pieceLaborCents != null
    val workshopFabricsPriceCents = fabricLines.sumOf { it.customerFabricPriceCents }
    val workshopFabricsBuyCostCents = fabricLines.sumOf { it.workshopBuyCostCents }
    val suppliesCostCents = supplyLines.sumOf { it.costCents }
    val threadSupplyCostCents = supplyLines.filter { isThreadSupplyName(it.name) }.sumOf { it.costCents }
    val customerChargeSuppliesCostCents = suppliesCostCents - threadSupplyCostCents
    val flatLaborCents = MoneyFormat.parseToCents(flatLaborText) ?: 0L
    val alkafCents = MoneyFormat.parseToCents(alkafText) ?: 0L
    val adjustmentCents = MoneyFormat.parseToCents(adjustmentText) ?: 0L
    val preAdjustmentCents = fabricLaborCents + safePieceLaborCents + flatLaborCents + alkafCents + workshopFabricsPriceCents + customerChargeSuppliesCostCents
    val pricingInputsValid = listOf(
        fabricLaborCents, safePieceLaborCents, flatLaborCents, alkafCents, workshopFabricsPriceCents, customerChargeSuppliesCostCents
    ).all { it >= 0L } && piecePricingValid
    // A negative adjustment is a discount; it may never exceed the pre-discount subtotal.
    val calculatedOrderTotal = if (pricingInputsValid) {
        LedgerCalculator.orderTotalAfterAdjustment(preAdjustmentCents, adjustmentCents)
    } else null
    val adjustmentValid = calculatedOrderTotal != null
    val grandTotalCents = calculatedOrderTotal ?: 0L
    val enteredDepositCents = MoneyFormat.parseToCents(depositText) ?: 0L
    val depositValid = enteredDepositCents >= 0L && enteredDepositCents <= grandTotalCents

    // Customer-owned fabric is never charged to workshop costs.
    val estWastagePct = MoneyFormat.normalizeDigits(estWastagePctText).replace(",", ".").toDoubleOrNull() ?: 0.0
    val estWorkshopFabricCost = if (fabSource == "workshop") workshopFabricsBuyCostCents else 0L
    val estWastageCost = if (fabSource == "workshop") Math.round(estWorkshopFabricCost * (estWastagePct / 100.0)) else 0L
    val estFabricAndSupplyCost = estWorkshopFabricCost + estWastageCost + suppliesCostCents
    val estHours = MoneyFormat.normalizeDigits(estHoursText).replace(",", ".").toDoubleOrNull() ?: 0.0
    val estHourRate = MoneyFormat.parseToCents(estLaborHourText) ?: 0L
    val estUtilities = MoneyFormat.parseToCents(estUtilitiesText) ?: 0L
    val estMachineWear = MoneyFormat.parseToCents(estMachineText) ?: 0L
    val estExtra = MoneyFormat.parseToCents(estExtraText) ?: 0L
    val estProfitPct = MoneyFormat.normalizeDigits(estProfitPctText).replace(",", ".").toDoubleOrNull() ?: 0.0
    val estLaborCost = Math.round(estHours * estHourRate)
    val estBaseCost = estFabricAndSupplyCost + estLaborCost + estUtilities + estMachineWear + estExtra
    val estimatorInputsValid = estHours.isFinite() && estHours >= 0.0 && estHourRate >= 0L &&
        estUtilities >= 0L && estMachineWear >= 0L && estExtra >= 0L &&
        estWastagePct.isFinite() && estWastagePct >= 0.0 &&
        estProfitPct.isFinite() && estProfitPct >= 0.0 &&
        fabricLines.all { it.source == fabSource } && piecePricingValid
    // Thread remains part of workshop cost, but is intentionally excluded from the suggested customer price.
    val estBillableBaseCost = (estBaseCost - threadSupplyCostCents).coerceAtLeast(0L)
    val estSuggestedCents = if (estimatorInputsValid) Math.round(estBillableBaseCost * (1.0 + estProfitPct / 100.0)) else 0L

    val knownClients = remember(state.orders, state.measurements, state.sewServices) {
        (state.orders.map { it.client to it.phone } +
            state.measurements.map { it.name to it.phone } +
            state.sewServices.map { it.client to "" })
            .filter { it.first.isNotBlank() }
            .distinctBy { it.first.trim().replace(Regex("\\s+"), " ").lowercase() }
    }

    // When a client name is entered, show only that client's saved measurement profiles.
    // Leaving the name blank keeps the full archive available for manual selection.
    val matchingMeasurements = remember(state.measurements, client) {
        val normalizedClient = client.trim().replace(Regex("\\s+"), " ").lowercase()
        if (normalizedClient.isBlank()) state.measurements
        else state.measurements.filter {
            it.name.trim().replace(Regex("\\s+"), " ").lowercase() == normalizedClient
        }
    }

    SandooqiCard {
        SectionHeader(title = "طلبية تفصيل جديدة", subtitle = "بيانات العميل، تفاصيل الموديل، الأقمشة والمقاسات والتكلفة", icon = Icons.Rounded.ContentCut)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = client,
                onValueChange = { client = it },
                label = { Text("اسم العميل") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("sewing_client_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الهاتف") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.weight(1f)
            )
        }
        if (knownClients.isNotEmpty()) {
            Text("اختيار عميل مسجّل مسبقاً:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                knownClients.take(12).forEach { (knownName, knownPhone) ->
                    AssistChip(
                        onClick = { client = knownName; if (knownPhone.isNotBlank()) phone = knownPhone },
                        label = { Text(knownName, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) }
                    )
                }
            }
        }
        if (state.sewingCustomers.isNotEmpty()) {
            Text("اختيار من ملفات الزبونات:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.sewingCustomers.take(20).forEach { customer ->
                    AssistChip(
                        onClick = {
                            client = customer.name
                            phone = customer.phone
                        },
                        label = { Text(customer.name, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) }
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = item, onValueChange = { item = it }, label = { Text("نوع اللباس / الموديل (قندورة، قفطان...)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("sewing_item_input"))
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = fittingISO,
                onValueChange = { fittingISO = it },
                label = { Text("موعد التجربة") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dueISO,
                onValueChange = { dueISO = it },
                label = { Text("موعد التسليم") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { orderPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (photoUri.isBlank()) "صورة الموديل" else "تغيير الصورة")
            }
            if (photoUri.isNotBlank()) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "صورة الموديل",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                )
            }
        }

        // Collapsible Section 1: Fabrics
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(onClick = { showFabrics = !showFabrics }, modifier = Modifier.fillMaxWidth()) {
            Text("أقمشة الطلبية (${fabricLines.size}) — مجموع الأمتار: $totalMeters م")
        }
        if (showFabrics) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = fabSource == "customer",
                    onClick = { fabSource = "customer" },
                    label = { Text("من الزبونة (معلومة)", fontWeight = if (fabSource == "customer") FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                    border = if (fabSource == "customer") androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                )
                FilterChip(
                    selected = fabSource == "workshop",
                    onClick = { fabSource = "workshop" },
                    label = { Text("من الخياط (يُحتسب)", fontWeight = if (fabSource == "workshop") FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                    border = if (fabSource == "workshop") androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fabName, onValueChange = { fabName = it }, label = { Text("نوع القماش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fabMetersText, onValueChange = { fabMetersText = it }, label = { Text("الأمتار") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fabRateText, onValueChange = { fabRateText = it }, label = { Text(if (fabSource == "workshop") "سعر البيع/م" else "قيمة/م (معلومة)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fabLaborRateText, onValueChange = { fabLaborRateText = it }, label = { Text("أجرة الخياطة/م") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                if (fabSource == "workshop") {
                    OutlinedTextField(value = fabBuyRateText, onValueChange = { fabBuyRateText = it }, label = { Text("سعر الشراء/م") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    val m = MoneyFormat.normalizeDigits(fabMetersText).replace(",", ".").toDoubleOrNull() ?: 0.0
                    val defaultLabor = MoneyFormat.parseToCents(orderMeterRateText) ?: state.settings.meterPriceCents
                    val labor = MoneyFormat.parseToCents(fabLaborRateText) ?: defaultLabor
                    val rate = MoneyFormat.parseToCents(fabRateText) ?: 0L
                    val buy = MoneyFormat.parseToCents(fabBuyRateText) ?: 0L
                    if (fabName.isNotBlank() && m > 0.0) {
                        fabricLines.add(DraftFabricLine(fabSource, fabName.trim(), m, rate, labor, buy))
                        fabName = ""; fabMetersText = ""; fabRateText = ""; fabLaborRateText = ""; fabBuyRateText = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("+ إضافة القماش للطلبية") }
            fabricLines.forEachIndexed { idx, f ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${f.name} (${f.meters} م) — ${if (f.source == "workshop") "الورشة" else "الزبونة"}", style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { fabricLines.removeAt(idx) }) { Icon(Icons.Rounded.Close, contentDescription = "إزالة") }
                }
            }
        }

        // Piece-priced work, such as items made and charged per piece.
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(onClick = { showPieceWork = !showPieceWork }, modifier = Modifier.fillMaxWidth()) {
            Text("أعمال تُحسب بالقطعة (${pieceLines.size}) — ${MoneyFormat.formatDzd(safePieceLaborCents)}")
        }
        if (showPieceWork) {
            Spacer(Modifier.height(6.dp))
            Text("أضف كل عمل يُحاسب بعدد القطع، حتى لو احتوت الطلبية نفسها على أعمال بالمتر.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = pieceName, onValueChange = { pieceName = it }, label = { Text("اسم العمل / القطعة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = pieceQuantityText, onValueChange = { pieceQuantityText = it }, label = { Text("عدد القطع") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(value = pieceUnitPriceText, onValueChange = { pieceUnitPriceText = it }, label = { Text("سعر القطعة (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            val draftPieceQuantity = MoneyFormat.normalizeDigits(pieceQuantityText).toIntOrNull() ?: 0
            val draftPiecePrice = MoneyFormat.parseToCents(pieceUnitPriceText) ?: 0L
            val draftPieceLine = SewingPieceLine(pieceName.trim(), draftPieceQuantity, draftPiecePrice)
            val draftPieceTotal = SewingPiecePricing.lineTotalCents(draftPieceLine)
            SandooqiActionButton(
                onClick = {
                    if (draftPieceTotal != null) {
                        pieceLines.add(draftPieceLine)
                        pieceName = ""
                        pieceQuantityText = "1"
                        pieceUnitPriceText = ""
                    }
                },
                enabled = draftPieceTotal != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("+ إضافة العمل بالقطعة") }
            pieceLines.forEachIndexed { index, line ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${line.name}: ${line.quantity} × ${MoneyFormat.formatDzd(line.unitPriceCents)} = ${MoneyFormat.formatDzd(SewingPiecePricing.lineTotalCents(line) ?: 0L)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { pieceLines.removeAt(index) }) { Icon(Icons.Rounded.Close, contentDescription = "إزالة العمل") }
                }
            }
        }

        // Actual fabric consumption and waste from the workshop meter stock.
        Spacer(Modifier.height(8.dp))
        SandooqiCard {
            SectionHeader(
                title = "استهلاك القماش والهدر",
                subtitle = "يسجل الاستهلاك الفعلي ويخصم الكمية مرة واحدة عند حفظ الطلبية",
                icon = Icons.Rounded.ContentCut
            )
            val meterFabrics = state.sewMaterials.filter { it.unit == "متر" }
            var fabricStockMenuExpanded by remember { mutableStateOf(false) }
            val selectedFabricStock = meterFabrics.firstOrNull { it.id == selectedFabricStockId }
            TextButton(
                onClick = { fabricStockMenuExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = meterFabrics.isNotEmpty()
            ) {
                Text(selectedFabricStock?.let { "${it.name} • المتوفر ${it.qty} م" } ?: "اختيار قماش من مخزون الأمتار")
            }
            DropdownMenu(
                expanded = fabricStockMenuExpanded,
                onDismissRequest = { fabricStockMenuExpanded = false }
            ) {
                meterFabrics.forEach { fabric ->
                    DropdownMenuItem(
                        text = { Text("${fabric.name} • ${fabric.qty} م") },
                        onClick = {
                            selectedFabricStockId = fabric.id
                            fabricStockMenuExpanded = false
                        }
                    )
                }
            }
            if (meterFabrics.isEmpty()) {
                Text("أضف القماش أولاً إلى مخزون الورشة بوحدة «متر» من تبويب الورشة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fabricUsedMetersText,
                        onValueChange = { fabricUsedMetersText = it },
                        label = { Text("المستخدم (م)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fabricWasteMetersText,
                        onValueChange = { fabricWasteMetersText = it },
                        label = { Text("الهدر (م)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        val used = MoneyFormat.normalizeDigits(fabricUsedMetersText).replace(",", ".").toDoubleOrNull() ?: 0.0
                        val waste = MoneyFormat.normalizeDigits(fabricWasteMetersText).replace(",", ".").toDoubleOrNull() ?: 0.0
                        val stock = selectedFabricStock
                        if (stock != null && used > 0.0 && used.isFinite() && waste >= 0.0 && waste.isFinite()) {
                            val existingIndex = fabricStockUses.indexOfFirst { it.stockId == stock.id }
                            if (existingIndex >= 0) {
                                val old = fabricStockUses[existingIndex]
                                fabricStockUses[existingIndex] = old.copy(usedMeters = old.usedMeters + used, wasteMeters = old.wasteMeters + waste)
                            } else {
                                fabricStockUses.add(DraftFabricStockUse(stock.id, stock.name, used, waste))
                            }
                            fabricUsedMetersText = ""
                            fabricWasteMetersText = "0"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ تسجيل استهلاك القماش") }
                fabricStockUses.forEachIndexed { index, use ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${use.name}: مستخدم ${use.usedMeters} م + هدر ${use.wasteMeters} م = خصم ${use.totalMeters} م", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { fabricStockUses.removeAt(index) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "إزالة استهلاك القماش")
                        }
                    }
                }
            }
        }

        // Collapsible Section 2: Supplies & Stock
        Spacer(Modifier.height(6.dp))
        FilledTonalButton(onClick = { showSupplies = !showSupplies }, modifier = Modifier.fillMaxWidth()) {
            Text("اللوازم ومخزون الورشة (${supplyLines.size})")
        }
        if (showSupplies) {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("خيط", "سحاب", "أزرار", "دانتيل", "طرز", "بطانة", "مطاط").forEach { s ->
                    FilterChip(
                        selected = supName == s,
                        onClick = { supName = s },
                        label = { Text(s, fontWeight = if (supName == s) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (supName == s) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = supName, onValueChange = { supName = it }, label = { Text("المادة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = supCostText, onValueChange = { supCostText = it }, label = { Text("التكلفة (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                FilledTonalButton(onClick = {
                    val c = MoneyFormat.parseToCents(supCostText) ?: 0L
                    if (supName.isNotBlank() && c >= 0L) {
                        supplyLines.add(DraftSupplyLine(supName.trim(), c))
                        supCostText = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("إضافة المادة") }
            }
            if (state.sewMaterials.isNotEmpty()) {
                Text(
                    "استهلاك من المخزون: أدخل قيمة ما استُهلك من المادة، وسيُحسب مقدارها ويُخصم من الكمية عند حفظ الطلبية.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                state.sewMaterials.forEach { mat ->
                    var draftCost by remember(mat.id) {
                        mutableStateOf(stockCostDrafts[mat.id] ?: "")
                    }
                    val draftCostCents = MoneyFormat.parseToCents(draftCost) ?: 0L
                    val draftQty = if (mat.costPerUnitCents > 0L) {
                        draftCostCents.toDouble() / mat.costPerUnitCents.toDouble()
                    } else 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${mat.name} • المتبقي ${formatSewStockQuantity(mat.qty)} ${mat.unit}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "سعر الوحدة ${MoneyFormat.formatDzd(mat.costPerUnitCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = draftCost,
                            onValueChange = {
                                draftCost = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                                stockCostDrafts[mat.id] = draftCost
                            },
                            label = { Text("التكلفة دج") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(112.dp)
                        )
                        FilledTonalButton(
                            enabled = draftCostCents > 0L && draftQty.isFinite() &&
                                draftQty > 0.0 && draftQty <= mat.qty + 1e-6,
                            onClick = {
                                supplyLines.add(
                                    DraftSupplyLine(
                                        "${mat.name} (${draftQty} ${mat.unit} من المخزون)",
                                        draftCostCents,
                                        mat.id,
                                        draftQty
                                    )
                                )
                                draftCost = ""
                                stockCostDrafts[mat.id] = ""
                            }
                        ) { Text("إضافة") }
                    }
                    if (draftCostCents > 0L && draftQty.isFinite()) {
                        val enoughStock = draftQty > 0.0 && draftQty <= mat.qty + 1e-6
                        Text(
                            text = if (enoughStock) {
                                "سيُخصم ${formatSewStockQuantity(draftQty)} ${mat.unit} من المخزون مقابل ${MoneyFormat.formatDzd(draftCostCents)}"
                            } else {
                                "الكمية المطلوبة أكبر من المتوفر في المخزون"
                            },
                            modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (enoughStock) MaterialTheme.colorScheme.primary else ExpenseRed
                        )
                    }
                }
            }
            supplyLines.forEachIndexed { idx, s ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${s.name} — ${MoneyFormat.formatDzd(s.costCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { supplyLines.removeAt(idx) }) { Icon(Icons.Rounded.Close, contentDescription = "إزالة") }
                }
            }
        }

        // Collapsible Section 3: Measurements
        Spacer(Modifier.height(6.dp))
        FilledTonalButton(onClick = { showMeasurements = !showMeasurements }, modifier = Modifier.fillMaxWidth()) {
            Text("مقاسات الطلبية (اختياري)")
        }
        if (showMeasurements) {
            Spacer(Modifier.height(6.dp))
            if (matchingMeasurements.isNotEmpty()) {
                Text(
                    if (client.isBlank()) "اختاري ملف المقاسات المطلوب نسخه:"
                    else "ملفات المقاسات المطابقة للزبون: $client",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingMeasurements.forEach { m ->
                        AssistChip(
                            onClick = {
                                mLen = m.len; mWidth = m.width; mSh = m.shoulder; mChest = m.chest
                                mWaist = m.waist; mHip = m.hip; mSleeve = m.sleeve; mNote = m.note
                            },
                            label = { Text("نسخ: ${m.garmentType}") }
                        )
                    }
                }
            } else if (client.isNotBlank()) {
                Text(
                    "لا يوجد ملف مقاسات محفوظ بهذا الاسم. يمكنك إدخال المقاسات يدوياً أو حفظ ملفه أولاً في أرشيف المقاسات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = mLen, onValueChange = { mLen = it }, label = { Text("الطول") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mWidth, onValueChange = { mWidth = it }, label = { Text("العرض") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mSh, onValueChange = { mSh = it }, label = { Text("الكتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mChest, onValueChange = { mChest = it }, label = { Text("الصدر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mWaist, onValueChange = { mWaist = it }, label = { Text("الخصر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mHip, onValueChange = { mHip = it }, label = { Text("الأرداف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mSleeve, onValueChange = { mSleeve = it }, label = { Text("الكم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            OutlinedTextField(value = mNote, onValueChange = { mNote = it }, label = { Text("ملاحظات المقاسات") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }

        // Collapsible Section 4: Pricing Estimator
        Spacer(Modifier.height(6.dp))
        FilledTonalButton(onClick = { showEstimator = !showEstimator }, modifier = Modifier.fillMaxWidth()) {
            Text("حاسبة التسعير المقترح")
        }
        if (showEstimator) {
            Spacer(Modifier.height(6.dp))
            Text("مصدر القماش لهذه الطلبية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = fabSource == "customer", onClick = { if (fabricLines.isEmpty() || fabricLines.all { it.source == "customer" }) fabSource = "customer" }, label = { Text("من عند الزبونة") }, modifier = Modifier.weight(1f))
                FilterChip(selected = fabSource == "workshop", onClick = { if (fabricLines.isEmpty() || fabricLines.all { it.source == "workshop" }) fabSource = "workshop" }, label = { Text("من عند الخياط") }, modifier = Modifier.weight(1f))
            }
            Text(
                if (fabSource == "customer") "القماش مقدّم من الزبونة ولا يدخل في تكلفة الخياط. تُحسب الخدمة واللوازم والوقت والكهرباء والصيانة والمصاريف والربح."
                else "القماش على حساب الخياط. أدخل الكمية وسعر الشراء في قسم الأقمشة، وتُحسب نسبة الهدر والبطانة والفازلين واللوازم.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (fabricLines.any { it.source != fabSource }) Text("أزيلي أسطر القماش من النوع الآخر قبل تغيير مصدر القماش حتى لا تختلط الحسابات.", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = estHoursText, onValueChange = { estHoursText = it }, label = { Text("ساعات العمل") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = estLaborHourText, onValueChange = { estLaborHourText = it }, label = { Text("أجرة الساعة") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
            Text("يشمل الوقت: القياسات والباترون والقص والخياطة والكيّ والتشطيب.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = estUtilitiesText, onValueChange = { estUtilitiesText = it }, label = { Text("كهرباء") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = estMachineText, onValueChange = { estMachineText = it }, label = { Text("استهلاك وصيانة") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (fabSource == "workshop") OutlinedTextField(value = estWastagePctText, onValueChange = { estWastagePctText = it }, label = { Text("هدر القماش %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = estExtraText, onValueChange = { estExtraText = it }, label = { Text("مصاريف إضافية") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = estProfitPctText, onValueChange = { estProfitPctText = it }, label = { Text("هامش الربح %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("القماش: ${MoneyFormat.formatDzd(estWorkshopFabricCost)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    if (fabSource == "workshop") Text("الهدر المضاف: ${MoneyFormat.formatDzd(estWastageCost)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    Text("اللوازم والبطانة والفازلين: ${MoneyFormat.formatDzd(suppliesCostCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    Text("أجرة وقت العمل: ${MoneyFormat.formatDzd(estLaborCost)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    Text("الكهرباء والصيانة واستهلاك الماكينات: ${MoneyFormat.formatDzd(estUtilities + estMachineWear)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    Text("المصاريف الإضافية: ${MoneyFormat.formatDzd(estExtra)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                    Text("إجمالي تكلفة الخياط: ${MoneyFormat.formatDzd(estBaseCost)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("سعر البيع المقترح بهامش ${estProfitPct.toInt()}%: ${MoneyFormat.formatDzd(estSuggestedCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.titleSmall, color = EmeraldMain, fontWeight = FontWeight.Bold)
                    Text(
                        "الربح الصافي التقديري: ${MoneyFormat.formatDzd(estSuggestedCents - estBaseCost)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = IncomeGreen
                    )
                }
            }
            if (!estimatorInputsValid) {
                Text("تحققي من الساعات والمصاريف ونسبة الربح؛ يجب ألا تكون سالبة.", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    enabled = estimatorInputsValid && estSuggestedCents > 0L,
                    onClick = {
                        val alreadyCharged = fabricLaborCents + safePieceLaborCents + workshopFabricsPriceCents + customerChargeSuppliesCostCents + alkafCents + adjustmentCents
                        val remainingSuggestedPrice = (estSuggestedCents - alreadyCharged).coerceAtLeast(0L)
                        flatLaborText = MoneyFormat.formatNumberOnly(remainingSuggestedPrice)
                    }
                ) { Text("اعتماد السعر المقترح") }
            }
        }

        // Grand Total, Flat Labor, Adjustment & Deposit
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Spacer(Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = orderMeterRateText, onValueChange = { orderMeterRateText = it }, label = { Text("أجرة المتر (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = flatLaborText, onValueChange = { flatLaborText = it }, label = { Text("أتعاب بدون أمتار") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().testTag("sewing_total_input"))
            OutlinedTextField(value = alkafText, onValueChange = { alkafText = it }, label = { Text("الكف (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = adjustmentText, onValueChange = { adjustmentText = it }, label = { Text("خصم / زيادة (+/- دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = depositText, onValueChange = { depositText = it }, label = { Text("الدفعة / العربون (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(checked = registerRemainingAsDebt, onCheckedChange = { registerRemainingAsDebt = it })
                Column(modifier = Modifier.weight(1f)) {
                    Text("تسجيل المبلغ المتبقي ديناً", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "المتبقي: ${MoneyFormat.formatDzd((grandTotalCents - enteredDepositCents).coerceAtLeast(0L))} — يمكنك ترك الدفعة صفراً وتسجيل كامل السعر ديناً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("الخصم يُكتب بالسالب، والزيادة بالموجب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("المجموع قبل الخصم: ${MoneyFormat.formatDzd(preAdjustmentCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall)
                if (adjustmentCents != 0L) {
                    Text(
                        if (adjustmentCents < 0L) "الخصم: ${MoneyFormat.formatDzd(-adjustmentCents)}"
                        else "زيادة السعر: ${MoneyFormat.formatDzd(adjustmentCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (adjustmentCents < 0L) IncomeGreen else GoldAccent
                    )
                }
                Text("المجموع النهائي للطلبية: ${MoneyFormat.formatDzd(grandTotalCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.titleMedium, color = EmeraldMain)
                Text(
                    "أجرة الخياطة بالمتر: ${MoneyFormat.formatDzd(fabricLaborCents)} • أجرة الأعمال بالقطعة: ${MoneyFormat.formatDzd(safePieceLaborCents)} • الأتعاب الأخرى: ${MoneyFormat.formatDzd(flatLaborCents + alkafCents)} • قماش الورشة: ${MoneyFormat.formatDzd(workshopFabricsPriceCents)} • لوازم على الزبونة: ${MoneyFormat.formatDzd(customerChargeSuppliesCostCents)} • خيط (تكلفة الورشة): ${MoneyFormat.formatDzd(threadSupplyCostCents)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                    style = MaterialTheme.typography.bodySmall
                )
                if (!adjustmentValid) Text("الخصم أكبر من المجموع أو توجد قيمة سالبة غير صالحة", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                if (!depositValid) Text("العربون يجب ألا يتجاوز المجموع النهائي", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        SandooqiActionButton(
            enabled = adjustmentValid && depositValid && client.isNotBlank() && item.isNotBlank() && grandTotalCents > 0L,
            onClick = {
                val dep = enteredDepositCents
                val fabricUsageText = fabricStockUses.joinToString(" | ") { use ->
                    val unitCost = state.sewMaterials.firstOrNull { it.id == use.stockId }?.costPerUnitCents ?: 0L
                    val usageCost = Math.round(use.totalMeters * unitCost.toDouble()).coerceAtLeast(0L)
                    "${use.name}: مستخدم ${use.usedMeters}م، هدر ${use.wasteMeters}م، إجمالي مخصوم ${use.totalMeters}م، تكلفة ${MoneyFormat.formatNumberOnly(usageCost)} دج"
                }
                val fabText = (fabricLines.map { "${it.name} (${it.meters}م)" } + fabricUsageText.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" | ")
                val supText = supplyLines.joinToString(" | ") { "${it.name} (${MoneyFormat.formatNumberOnly(sOrZero(it.costCents))} دج)" }
                val measText = listOfNotNull(
                    mLen.takeIf { it.isNotBlank() }?.let { "طول:$it" },
                    mWidth.takeIf { it.isNotBlank() }?.let { "عرض:$it" },
                    mSh.takeIf { it.isNotBlank() }?.let { "كتف:$it" },
                    mChest.takeIf { it.isNotBlank() }?.let { "صدر:$it" },
                    mWaist.takeIf { it.isNotBlank() }?.let { "خصر:$it" },
                    mHip.takeIf { it.isNotBlank() }?.let { "أرداف:$it" },
                    mSleeve.takeIf { it.isNotBlank() }?.let { "كم:$it" },
                    mNote.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                val stockDeductions = supplyLines.mapNotNull { line ->
                    line.stockId?.let { id -> id to line.stockQty }
                } + fabricStockUses.map { use -> use.stockId to use.totalMeters }
                viewModel.addTailoringOrder(
                    client = client,
                    phone = phone,
                    item = item,
                    totalCents = grandTotalCents,
                    depositCents = dep,
                    registerRemainingAsDebt = registerRemainingAsDebt,
                    // Stock-backed supplies are costed from the persisted unit cost in the
                    // ViewModel transaction; exclude them here to avoid counting them twice.
                    materialCostCents = workshopFabricsBuyCostCents +
                        supplyLines.filter { it.stockId == null }.sumOf { it.costCents },
                    laborCents = fabricLaborCents + safePieceLaborCents + flatLaborCents + alkafCents,
                    dueISO = dueISO,
                    fittingISO = fittingISO,
                    fabricsSummary = fabText,
                    measurementsSummary = measText,
                    photoUri = photoUri,
                    adjustmentCents = adjustmentCents,
                    suppliesSummary = supText,
                    workshopFabricBuyCents = workshopFabricsBuyCostCents,
                    stockDeductions = stockDeductions,
                    pieceLinesJson = SewingPiecePricing.encode(pieceLines),
                    onSaved = onSaved
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_sewing_order_button")
        ) {
            Text("حفظ الطلبية وعرض ملخص الحساب")
        }
    }
}

private fun isThreadSupplyName(name: String): Boolean {
    val normalized = name.trim().lowercase()
    return normalized.contains("خيط") || normalized.contains("خيوط") || normalized.contains("thread")
}

private fun sOrZero(cents: Long): Long = max(0L, cents)


private fun parseProductionStageHistory(raw: String): List<Pair<Long, String>> =
    raw.lineSequence().mapNotNull { line ->
        val separator = line.indexOf('|')
        if (separator <= 0 || separator == line.lastIndex) null
        else {
            val timestamp = line.substring(0, separator).toLongOrNull()
            val stage = line.substring(separator + 1).trim()
            if (timestamp == null || stage.isBlank()) null else timestamp to stage
        }
    }.toList()

@Composable
private fun WorkerLoadSummary(state: SandooqiUiState) {
    val workers = state.orders
        .filter { !it.isCancelled && it.assignedWorker.isNotBlank() }
        .groupBy { it.assignedWorker.trim() }
        .map { (name, orders) ->
            Triple(name, orders.count { !it.isDone }, orders.count { it.isDone })
        }
        .sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenBy { it.first })

    SandooqiCard {
        SectionHeader(
            title = "توزيع العمل على الخياطين",
            subtitle = "متابعة الطلبيات الجارية والمنجزة لكل خياط",
            icon = Icons.Rounded.Person
        )
        if (workers.isEmpty()) {
            Text(
                "لم يتم تعيين خياطين بعد. عيّن مسؤولاً لكل طلبية ليظهر توزيع العمل هنا.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            workers.forEach { (name, active, completed) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent.copy(alpha = 0.14f)) {
                            Text("$active جارية", modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = IncomeGreen.copy(alpha = 0.14f)) {
                            Text("$completed منجزة", modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}


private fun formatSewStockQuantity(value: Double): String {
    if (!value.isFinite()) return "0"
    return java.math.BigDecimal.valueOf(value)
        .setScale(4, java.math.RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}
