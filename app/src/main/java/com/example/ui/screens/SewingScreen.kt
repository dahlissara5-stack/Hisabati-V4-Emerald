package com.example.ui.screens

import com.example.ui.components.SectionPdfExportButton

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.TailoringOrderEntity
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewMaterialUsageCodec
import com.example.ui.components.LocalSandooqiThemeKey
import com.example.ui.components.SandooqiActionButton
import com.example.ui.components.SandooqiCard
import com.example.ui.components.FintechScreenHeader
import com.example.ui.components.PhotographicScreenBanner
import com.example.ui.components.StatTile as CompactStatTile
import com.example.ui.screens.sewing.sewingCalendarItems
import com.example.ui.screens.sewing.sewingClientsItems
import com.example.ui.screens.sewing.sewingFinanceItems
import com.example.ui.screens.sewing.sewingOrdersItems
import com.example.ui.screens.sewing.sewingWorkshopItems
import com.example.ui.screens.sewing.sewingMaintenanceItems
import com.example.ui.screens.sewing.sewingToolsItems
import com.example.ui.theme.ExpenseRed
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import kotlin.math.max

@Composable
fun SewingScreen(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
) {
    val privacy = state.settings.privacyMode
    val themeKey = LocalSandooqiThemeKey.current
    val workshopBackdrop = when (themeKey) {
        "emerald" -> listOf(Color(0xFF061B13), Color(0xFF0D3829), Color(0xFF1A1A10))
        "sapphire_cyan" -> listOf(Color(0xFF071A35), Color(0xFF0B4A78), Color(0xFF102D48))
        "royal_silver" -> listOf(Color(0xFFE6EDF7), Color(0xFFF9FBFE), Color(0xFFD4DFEF))
        "plum_pink" -> listOf(Color(0xFF190821), Color(0xFF4A145B), Color(0xFF121A32))
        "charcoal" -> listOf(Color(0xFF080F1C), Color(0xFF182B43), Color(0xFF0B1727))
        "teal" -> listOf(Color(0xFFFFF0C9), Color(0xFFFFF9E9), Color(0xFFE7D5A8))
        "turquoise_coral" -> listOf(Color(0xFF062B34), Color(0xFF08747A), Color(0xFF45212E))
        else -> listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), MaterialTheme.colorScheme.surface)
    }
    var subTab by remember { mutableIntStateOf(0) } // 0=الطلبيات, 1=المواعيد, 2=الزبائن, 3=الورشة, 4=المالية
    var weekOffset by remember { mutableIntStateOf(0) }
    var showOrderForm by remember { mutableStateOf(false) }

    var prefillClient by remember { mutableStateOf("") }
    var prefillPhone by remember { mutableStateOf("") }
    var prefillMeas by remember { mutableStateOf("") }

    var payOrder by remember { mutableStateOf<TailoringOrderEntity?>(null) }
    var payOrderAmt by remember { mutableStateOf("") }
    var payOrderRequestId by remember { mutableStateOf("") }
    var cancelOrderTarget by remember { mutableStateOf<TailoringOrderEntity?>(null) }
    var refundAmtText by remember { mutableStateOf("") }
    var stockReturnDrafts by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    val cancelStockUsage = remember(cancelOrderTarget?.id, cancelOrderTarget?.stockUsageData) {
        SewMaterialUsageCodec.decode(cancelOrderTarget?.stockUsageData.orEmpty())
    }

    var paySewDebtTarget by remember { mutableStateOf<CreditorDebtEntity?>(null) }
    var paySewDebtAmt by remember { mutableStateOf("") }
    var paySewDebtRequestId by remember { mutableStateOf("") }

    val today = DateUtils.todayISO()
    val lateCount = remember(state.orders, today) {
        state.orders.count { !it.isCancelled && !it.isDone && it.dueDateISO.isNotBlank() && it.dueDateISO < today }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Brush.linearGradient(
            colors = listOf(workshopBackdrop[0], workshopBackdrop[1], MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f), workshopBackdrop[2])
        )),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            FintechScreenHeader(
                title = "الخياطة والورشة",
                subtitle = "إدارة الطلبيات والزبائن والماكينات والمخزون",
                icon = Icons.Rounded.ContentCut
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SandooqiActionButton(onClick = { showOrderForm = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("طلبية جديدة")
                }
            }
        }


        item {
            SectionPdfExportButton(
                title = "الخياطة والورشة",
                fileName = "Hisabati_Sewing_${state.currentYM}.pdf",
                details = buildList {
                    add("الفترة: ${DateUtils.formatYM(state.currentYM)}")
                    val activeOrders = state.orders.filterNot { it.isCancelled }
                    add("إجمالي الطلبيات: ${state.orders.size} | النشطة: ${activeOrders.size} | الملغاة: ${state.orders.count { it.isCancelled }}")
                    add("قيمة الطلبيات النشطة: ${MoneyFormat.formatDzd(activeOrders.sumOf { it.totalCents }, false)}")
                    add("المقبوض الصافي: ${MoneyFormat.formatDzd(activeOrders.sumOf { (it.paidCents - it.refundedCents).coerceAtLeast(0L) }, false)}")
                    add("تكاليف الطلبيات: ${MoneyFormat.formatDzd(activeOrders.sumOf { it.materialCostCents }, false)}")
                    add("")
                    add("تفاصيل الطلبيات")
                    state.orders.sortedBy { it.dateISO }.forEach { order ->
                        add("#${order.id} | ${order.client} | ${order.item} | الحالة: ${if (order.isCancelled) "ملغاة" else order.stage} | الإجمالي: ${MoneyFormat.formatDzd(order.totalCents, false)} | المقبوض: ${MoneyFormat.formatDzd(order.paidCents, false)} | المسترد: ${MoneyFormat.formatDzd(order.refundedCents, false)} | تكلفة المواد: ${MoneyFormat.formatDzd(order.materialCostCents, false)} | أجرة الخدمة: ${MoneyFormat.formatDzd(order.laborCents, false)} | تاريخ الطلب: ${order.dateISO} | التسليم: ${order.dueDateISO} | ${order.note}")
                    }
                    add("")
                    add("خدمات الخياطة")
                    state.sewServices.forEach { service ->
                        add("${service.dateISO} | ${service.client} | ${service.item} | السعر: ${MoneyFormat.formatDzd(service.priceCents, false)} | المقبوض: ${MoneyFormat.formatDzd(service.paidCents, false)} | تكلفة الخيط واللوازم: ${MoneyFormat.formatDzd(service.threadCostCents + service.suppliesCostCents, false)}")
                    }
                    add("")
                    add("مشاريع الورشة")
                    state.sewProjects.forEach { project ->
                        add("${project.name} | الحالة: ${project.status} | القماش: ${MoneyFormat.formatDzd(project.fabricCostCents, false)} | اللوازم: ${MoneyFormat.formatDzd(project.suppliesCostCents, false)} | تكاليف أخرى: ${MoneyFormat.formatDzd(project.otherCostCents, false)} | سعر البيع: ${MoneyFormat.formatDzd(project.salePriceCents, false)} | المقبوض: ${MoneyFormat.formatDzd(project.paidCents, false)}")
                    }
                    add("")
                    add("مخزون مواد الخياطة")
                    state.sewMaterials.forEach { material ->
                        add("${material.name} | الكمية: ${material.qty} ${material.unit} | حد التنبيه: ${material.minQty} | تكلفة الوحدة: ${MoneyFormat.formatDzd(material.costPerUnitCents, false)}")
                    }
                    add("")
                    add("ماكينات الخياطة والصيانة")
                    state.settings.sewingMachines.forEach { machine ->
                        add("${machine.name} | الشركة: ${machine.brand} | الموديل: ${machine.model} | ساعات التشغيل: ${machine.operatingHours} | موعد الصيانة بالساعات: ${machine.nextMaintenanceHours} | موعد الصيانة بالتاريخ: ${machine.nextMaintenanceDateISO} | آخر صيانة: ${machine.lastMaintenanceDateISO}")
                        machine.maintenanceRecords.forEach { record ->
                            add("صيانة ${machine.name} | ${record.dateISO} | ${record.title} | التكلفة: ${MoneyFormat.formatDzd(record.costCents, false)} | ساعات التشغيل: ${record.operatingHoursAtService} | ${record.details}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Sandooqi Workshop Hero Summary Strip
        item {
            SandooqiCard(
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "ورشة الخياطة • حساباتي V4",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = com.example.ui.theme.AlexandriaDisplayFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                            )
                            Text(
                                "ملخص الورشة ومتابعة العمل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            tonalElevation = 1.dp,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text("رصيد الورشة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(
                                    MoneyFormat.formatDzd(state.currentReport.sewing.balanceCents, privacy), modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 82.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                        Text("طلبات جارية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(state.workshopSummary.openOrdersCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 82.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Today, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(17.dp))
                                        Text("تسليم اليوم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(state.dueTodayOrdersCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 82.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, (if (lateCount > 0) ExpenseRed else MaterialTheme.colorScheme.primary).copy(alpha = 0.22f))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = if (lateCount > 0) ExpenseRed else MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                        Text("طلبات متأخرة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(lateCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = if (lateCount > 0) ExpenseRed else MaterialTheme.colorScheme.primary)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 82.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(17.dp))
                                        Text("ذمم الزبائن", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(
                                        MoneyFormat.formatDzd(state.workshopSummary.clientReceivablesCents, privacy),
                                        modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 2,
                                        softWrap = true
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            tonalElevation = 1.dp,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "الربح المتوقع: ${MoneyFormat.formatDzd(state.workshopSummary.projectedActiveProfitCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (state.lowStockMaterialsCount > 0) ExpenseRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 1.dp,
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                "مخزون منخفض: ${state.lowStockMaterialsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.lowStockMaterialsCount > 0) ExpenseRed else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Two adjacent tabs per row for easier tapping and clearer labels.
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "الطلبيات",
                    1 to "المواعيد",
                    2 to "الزبائن",
                    3 to "الورشة",
                    4 to "المالية",
                    5 to "الصيانة",
                    6 to "أدوات التفصيل"
                ).chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (idx, label) ->
                            val tabIcon = when (idx) {
                                0 -> Icons.Rounded.ReceiptLong
                                1 -> Icons.Rounded.CalendarMonth
                                2 -> Icons.Rounded.PeopleAlt
                                3 -> Icons.Rounded.Inventory2
                                4 -> Icons.Rounded.Payments
                                5 -> Icons.Rounded.Build
                                else -> Icons.Rounded.Straighten
                            }
                            Surface(
                                onClick = { subTab = idx },
                                modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                                    .testTag("sewing_subtab_$idx"),
                                shape = RoundedCornerShape(18.dp),
                                color = if (subTab == idx) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface,
                                shadowElevation = if (subTab == idx) 7.dp else 1.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (subTab == idx) Color.White.copy(alpha = 0.42f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (subTab == idx) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        label,
                                        color = if (subTab == idx) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (subTab) {
            0 -> sewingOrdersItems(
                state = state,
                viewModel = viewModel,
                showOrderForm = showOrderForm,
                onToggleOrderForm = { showOrderForm = it },
                prefillClient = prefillClient,
                prefillPhone = prefillPhone,
                prefillMeasSummary = prefillMeas,
                onClearPrefill = {
                    prefillClient = ""; prefillPhone = ""; prefillMeas = ""
                },
                onPayOrder = { order ->
                    payOrder = order
                    payOrderAmt = MoneyFormat.formatNumberOnly(LedgerCalculator.orderRemainingCents(order))
                    payOrderRequestId = java.util.UUID.randomUUID().toString()
                    
                },
                onCancelOrder = { order ->
                    cancelOrderTarget = order
                    refundAmtText = MoneyFormat.formatNumberOnly((order.paidCents - order.refundedCents).coerceAtLeast(0L))
                    stockReturnDrafts = SewMaterialUsageCodec.decode(order.stockUsageData)
                        .associate { it.materialId to "0" }
                }
            )

            1 -> sewingCalendarItems(
                state = state,
                weekOffset = weekOffset,
                onChangeWeekOffset = { weekOffset = it }
            )

            2 -> sewingClientsItems(
                state = state,
                viewModel = viewModel,
                onStartOrderForClient = { name, phone, meas ->
                    prefillClient = name
                    prefillPhone = phone
                    prefillMeas = meas
                    showOrderForm = true
                    subTab = 0
                }
            )

            3 -> sewingWorkshopItems(state = state, viewModel = viewModel)

            5 -> sewingMaintenanceItems(state = state, viewModel = viewModel)
            6 -> sewingToolsItems(state = state, viewModel = viewModel)
            4 -> sewingFinanceItems(
                state = state,
                viewModel = viewModel,
                onPayOrder = { order ->
                    payOrder = order
                    payOrderAmt = MoneyFormat.formatNumberOnly(LedgerCalculator.orderRemainingCents(order))
                    payOrderRequestId = java.util.UUID.randomUUID().toString()
                    
                },
                onPaySewDebt = { debt ->
                    paySewDebtTarget = debt
                    paySewDebtAmt = MoneyFormat.formatNumberOnly(max(0L, debt.amountCents - debt.paidCents))
                    paySewDebtRequestId = java.util.UUID.randomUUID().toString()
                }
            )
        }
    }

    if (payOrder != null) {
        val o = payOrder!!
        AlertDialog(
            onDismissRequest = { payOrder = null; payOrderRequestId = "" },
            title = { Text("تسديد دفعة لطلبية ${o.client}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = payOrderAmt,
                        onValueChange = { payOrderAmt = it },
                        label = { Text("المبلغ (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text(
                        "بعد تسجيل الدفعة، استخدم زر تأكيد التسليم لاختيار تسديد المتبقي أو تسجيله ديناً على الزبون.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                val paymentCents = MoneyFormat.parseToCents(payOrderAmt) ?: 0L
                val remainingCents = LedgerCalculator.orderRemainingCents(o)
                Button(
                    enabled = paymentCents > 0L && paymentCents <= remainingCents,
                    onClick = {
                        viewModel.recordOrderPayment(o, paymentCents, payOrderRequestId)
                        payOrder = null
                        payOrderRequestId = ""
                    }
                ) { Text("تسجيل الدفعة") }
            },
            dismissButton = { TextButton(onClick = { payOrder = null; payOrderRequestId = "" }) { Text("إلغاء") } }
        )
    }

    if (cancelOrderTarget != null) {
        val o = cancelOrderTarget!!
        AlertDialog(
            onDismissRequest = { cancelOrderTarget = null },
            title = { Text("إلغاء طلبية ${o.client}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المدفوع الصافي: ${MoneyFormat.formatDzd(o.paidCents - o.refundedCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier)
                    OutlinedTextField(
                        value = refundAmtText,
                        onValueChange = { refundAmtText = it },
                        label = { Text("المبلغ المسترد للزبونة (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    if (cancelStockUsage.isNotEmpty()) {
                        Divider()
                        Text(
                            "المواد التي استُهلكت في هذه الطلبية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "أدخل الكمية التي عادت فعلاً إلى المخزون فقط. اترك المستهلك أو التالف صفراً. قيمة المرتجع تُخصم من تكلفة الطلبية ولا تُسجل كدخل نقدي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        cancelStockUsage.forEach { usage ->
                            val returnText = stockReturnDrafts[usage.materialId] ?: "0"
                            val returnQty = MoneyFormat.normalizeDigits(returnText)
                                .replace(",", ".").toDoubleOrNull()
                            val validReturn = returnQty != null && returnQty.isFinite() &&
                                returnQty >= 0.0 && returnQty <= usage.quantity + 1e-6
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "${usage.name}: استُهلك ${usage.quantity} ${usage.unit}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = returnText,
                                    onValueChange = { raw ->
                                        stockReturnDrafts = stockReturnDrafts +
                                            (usage.materialId to raw.filter { it.isDigit() || it == '.' || it == ',' })
                                    },
                                    label = { Text("الكمية المرتجعة (حد أقصى ${usage.quantity})") },
                                    singleLine = true,
                                    isError = !validReturn,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val ref = if (refundAmtText.isBlank()) 0L else MoneyFormat.parseToCents(refundAmtText) ?: -1L
                val parsedReturns = cancelStockUsage.associate { usage ->
                    val qty = MoneyFormat.normalizeDigits(stockReturnDrafts[usage.materialId] ?: "0")
                        .replace(",", ".").toDoubleOrNull() ?: Double.NaN
                    usage.materialId to qty
                }
                val validReturns = parsedReturns.all { (materialId, quantity) ->
                    val used = cancelStockUsage.firstOrNull { it.materialId == materialId }?.quantity ?: 0.0
                    quantity.isFinite() && quantity >= 0.0 && quantity <= used + 1e-6
                }
                val refundable = LedgerCalculator.orderRefundableCents(o)
                Button(
                    enabled = ref >= 0L && ref <= refundable && validReturns,
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    onClick = {
                        viewModel.cancelOrder(o, ref, parsedReturns.filterValues { it > 0.0 })
                        cancelOrderTarget = null
                        stockReturnDrafts = emptyMap()
                    }
                ) { Text("تأكيد الإلغاء") }
            },
            dismissButton = {
                TextButton(onClick = {
                    cancelOrderTarget = null
                    stockReturnDrafts = emptyMap()
                }) { Text("تراجع") }
            }
        )
    }

    if (paySewDebtTarget != null) {
        val d = paySewDebtTarget!!
        val rem = max(0L, d.amountCents - d.paidCents)
        AlertDialog(
            onDismissRequest = { paySewDebtTarget = null; paySewDebtRequestId = "" },
            title = { Text(if (d.kind == "sew_debt_in") "تحصيل دين من ${d.creditor}" else "تسديد دين إلى ${d.creditor}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المتبقي: ${MoneyFormat.formatDzd(rem, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier)
                    OutlinedTextField(
                        value = paySewDebtAmt,
                        onValueChange = { paySewDebtAmt = it },
                        label = { Text("المبلغ (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                val debtPaymentCents = MoneyFormat.parseToCents(paySewDebtAmt) ?: 0L
                Button(
                    enabled = debtPaymentCents > 0L && debtPaymentCents <= rem,
                    onClick = {
                        viewModel.paySewDebt(d, debtPaymentCents, paySewDebtRequestId)
                        paySewDebtTarget = null
                        paySewDebtRequestId = ""
                    }
                ) { Text("تأكيد الدفعة") }
            },
            dismissButton = { TextButton(onClick = { paySewDebtTarget = null; paySewDebtRequestId = "" }) { Text("إلغاء") } }
        )
    }
}
