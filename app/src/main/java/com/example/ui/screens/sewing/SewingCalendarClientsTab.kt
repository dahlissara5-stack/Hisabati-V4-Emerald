package com.example.ui.screens.sewing

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CustomerMeasurementEntity
import com.example.data.local.SewingCustomerEntity
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.domain.LedgerCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FintechScreenHeader
import com.example.ui.components.SandooqiActionButton
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionPdfExportButton
import com.example.ui.components.RecordActionIconButton
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

fun LazyListScope.sewingCalendarItems(
    state: SandooqiUiState,
    weekOffset: Int,
    onChangeWeekOffset: (Int) -> Unit
) {
    val today = DateUtils.todayISO()
    val days = DateUtils.weekDatesISO(weekOffset)
    val rangeLabel = if (days.isNotEmpty()) "${days.first().first} — ${days.last().first}" else ""
    val dueAlerts = state.orders
        .filter { !it.isCancelled && !it.isDone && it.dueDateISO.isNotBlank() }
        .sortedBy { it.dueDateISO }
        .take(10)

    item {
        SandooqiCard {
            FintechScreenHeader(
                title = "مواعيد الخياطة الأسبوعية",
                subtitle = "متابعة التسليمات والبروفات • $rangeLabel",
                icon = Icons.Rounded.CalendarMonth
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onChangeWeekOffset(weekOffset - 1) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("السابق", fontWeight = FontWeight.SemiBold) }
                Button(
                    onClick = { onChangeWeekOffset(0) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("هذا الأسبوع", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onChangeWeekOffset(weekOffset + 1) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("التالي", fontWeight = FontWeight.SemiBold) }
            }
        }
    }

    items(days) { (iso, label) ->
        val dayOrders = state.orders.filter { !it.isCancelled && !it.isDone && (it.dueDateISO == iso || it.fittingDateISO == iso) }
        SandooqiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            iso.substringAfterLast("-").toIntOrNull()?.toString() ?: "--",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (iso == today) "$label (اليوم)" else label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            Spacer(Modifier.height(4.dp))
            if (dayOrders.isEmpty()) {
                Text("لا توجد مواعيد تسليم أو قياس", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                dayOrders.forEach { o ->
                    val kind = if (o.dueDateISO == iso && o.fittingDateISO == iso) "قياس + تسليم"
                    else if (o.fittingDateISO == iso) "موعد تجربة" else "تسليم"
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "[$kind] ${o.client}: ${o.item} (${o.stage})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        if (o.phone.isNotBlank()) {
                            Text(
                                "هاتف الزبون: ${o.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    item {
        SandooqiCard {
            SectionHeader(
                title = "متابعة مواعيد التسليم",
                subtitle = "الطلبيات المتأخرة والقادمة",
                icon = Icons.Rounded.NotificationsActive
            )
            Spacer(Modifier.height(6.dp))
            if (dueAlerts.isEmpty()) {
                Text("لا توجد مواعيد تسليم معلقة حالياً.", style = MaterialTheme.typography.bodySmall)
            } else {
                dueAlerts.forEach { o ->
                    val isLate = o.dueDateISO < today
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${o.client} — ${o.item}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = if (isLate) "متأخر (${o.dueDateISO})" else o.dueDateISO,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isLate) ExpenseRed else GoldAccent
                        )
                    }
                }
            }
        }
    }
}

fun LazyListScope.sewingClientsItems(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    onStartOrderForClient: (name: String, phone: String, measSummary: String) -> Unit
) {
    item {
        ClientsBookAndServiceSection(
            state = state,
            viewModel = viewModel,
            onStartOrderForClient = onStartOrderForClient
        )
    }
}

@Composable
private fun ClientsBookAndServiceSection(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel,
    onStartOrderForClient: (name: String, phone: String, measSummary: String) -> Unit
) {
    val privacy = state.settings.privacyMode
    val context = LocalContext.current
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var customerNotes by remember { mutableStateOf("") }
    var editingCustomerId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteCustomerId by remember { mutableStateOf<Long?>(null) }

    var mName by remember { mutableStateOf("") }
    var mPhone by remember { mutableStateOf("") }
    var mGarmentType by remember { mutableStateOf("لباس") }
    var mLen by remember { mutableStateOf("") }
    var mWidth by remember { mutableStateOf("") }
    var mSh by remember { mutableStateOf("") }
    var mChest by remember { mutableStateOf("") }
    var mWaist by remember { mutableStateOf("") }
    var mHip by remember { mutableStateOf("") }
    var mSleeve by remember { mutableStateOf("") }
    var mNote by remember { mutableStateOf("") }
    var mModelImages by remember { mutableStateOf<List<String>>(emptyList()) }
    val modelImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(8)
    ) { selectedUris ->
        selectedUris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        mModelImages = (mModelImages + selectedUris.map { it.toString() }).distinct().take(8)
    }
    var measSearch by remember { mutableStateOf("") }
    var editingMeasurementId by remember { mutableStateOf<Long?>(null) }
    var clientSuggestionsDismissed by remember { mutableStateOf(false) }
    var expandedProfiles by remember { mutableStateOf(setOf<String>()) }
    var expandedFinancialHistory by remember { mutableStateOf(setOf<Long>()) }

    var svcClient by remember { mutableStateOf("") }
    var svcItem by remember { mutableStateOf("") }
    var svcMeters by remember { mutableStateOf("") }
    var svcRate by remember { mutableStateOf(MoneyFormat.formatNumberOnly(state.settings.meterPriceCents)) }
    var svcThread by remember { mutableStateOf("") }
    var svcSupplies by remember { mutableStateOf("") }
    var svcPaid by remember { mutableStateOf("") }
    var svcCostsPaidFromSewingCash by remember { mutableStateOf(false) }
    var pendingCancelServiceId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteServiceId by remember { mutableStateOf<Long?>(null) }
    var pendingLinkCustomerId by remember { mutableStateOf<Long?>(null) }

    val metersVal = MoneyFormat.normalizeDigits(svcMeters).replace(",", ".").toDoubleOrNull() ?: 0.0
    val rateCents = MoneyFormat.parseToCents(svcRate) ?: 0L
    val svcPriceCents = Math.round(metersVal * rateCents)
    val svcCostsCents = (MoneyFormat.parseToCents(svcThread) ?: 0L) + (MoneyFormat.parseToCents(svcSupplies) ?: 0L)
    val svcExpectedProfit = svcPriceCents - svcCostsCents

    val knownClients = remember(state.orders, state.measurements) {
        (state.measurements.map { it.name.trim() to it.phone.trim() } +
            state.orders.map { it.client.trim() to it.phone.trim() })
            .filter { (name, _) -> name.isNotBlank() }
            .distinctBy { (name, phone) -> normalizeSewingClientName(name) to phone }
            .sortedBy { it.first.lowercase() }
    }
    val matchingClients = remember(knownClients, mName, mPhone, editingMeasurementId) {
        val nameQuery = normalizeSewingClientName(mName)
        val phoneQuery = mPhone.filter(Char::isDigit)
        if (editingMeasurementId != null || clientSuggestionsDismissed || (nameQuery.isBlank() && phoneQuery.isBlank())) emptyList()
        else knownClients.filter { (name, phone) ->
            (nameQuery.isNotBlank() && normalizeSewingClientName(name).contains(nameQuery)) ||
                (phoneQuery.isNotBlank() && phone.filter(Char::isDigit).contains(phoneQuery))
        }.take(6)
    }

    val filteredMeas = remember(state.measurements, measSearch) {
        val q = measSearch.trim().lowercase()
        state.measurements.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) }
    }

    val unifiedProfiles = remember(state.orders, state.measurements, state.sewServices) {
        val names = (state.orders.map { it.client.trim() } +
            state.measurements.map { it.name.trim() } +
            state.sewServices.map { it.client.trim() })
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSewingClientName(it) }
        names.map { name ->
            val key = normalizeSewingClientName(name)
            val matchingOrders = state.orders.filter { normalizeSewingClientName(it.client) == key }
            val matchingServices = state.sewServices.filter { normalizeSewingClientName(it.client) == key }
            val matchingMeasurements = state.measurements.filter { normalizeSewingClientName(it.name) == key }
            val ordCount = matchingOrders.count { !it.isCancelled }
            val svcCount = matchingServices.size
            val totalSpent = matchingOrders.filter { !it.isCancelled }.sumOf { it.totalCents } +
                matchingServices.sumOf { it.priceCents }
            Triple(name, "$ordCount طلبيات • $svcCount خدمات" + if (matchingMeasurements.isNotEmpty()) " • مقاسات محفوظة" else "", totalSpent)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FintechScreenHeader(
            title = "الزبائن والمقاسات",
            subtitle = "ملفات الزبونات والمقاسات والخدمات السابقة",
            icon = Icons.Rounded.PeopleAlt
        )
        // Durable customer directory. Legacy records are not auto-merged by name.
        SandooqiCard {
            SectionHeader(
                title = "ملفات الزبونات",
                subtitle = "سجل دائم لبيانات التواصل والملاحظات",
                icon = Icons.Rounded.PeopleAlt
            )
            OutlinedTextField(
                value = customerName, onValueChange = { customerName = it },
                label = { Text("اسم الزبونة") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = customerPhone, onValueChange = { customerPhone = it },
                label = { Text("رقم الهاتف") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = customerAddress, onValueChange = { customerAddress = it },
                label = { Text("العنوان (اختياري)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = customerNotes, onValueChange = { customerNotes = it },
                label = { Text("ملاحظات عن الزبونة") }, modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            SandooqiActionButton(
                onClick = {
                    val customer = SewingCustomerEntity(
                        id = editingCustomerId ?: 0L,
                        name = customerName, phone = customerPhone,
                        address = customerAddress, notes = customerNotes
                    )
                    if (editingCustomerId == null) viewModel.addSewingCustomer(customer)
                    else viewModel.updateSewingCustomer(customer)
                    editingCustomerId = null
                    customerName = ""; customerPhone = ""; customerAddress = ""; customerNotes = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (editingCustomerId == null) "إنشاء ملف زبونة" else "حفظ تعديلات الملف") }
            if (editingCustomerId != null) {
                TextButton(onClick = {
                    editingCustomerId = null
                    customerName = ""; customerPhone = ""; customerAddress = ""; customerNotes = ""
                }) { Text("إلغاء التعديل") }
            }
            if (state.sewingCustomers.isEmpty()) {
                Text("لم تُنشأ ملفات زبونات بعد.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                state.sewingCustomers.forEach { customer ->
                    Divider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(customer.name, fontWeight = FontWeight.Bold)
                            if (customer.phone.isNotBlank()) Text(customer.phone, style = MaterialTheme.typography.bodySmall)
                            if (customer.address.isNotBlank()) Text(customer.address, style = MaterialTheme.typography.bodySmall)
                            if (customer.notes.isNotBlank()) Text(customer.notes, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            val key = "customer:${customer.id}"
                            expandedProfiles = if (key in expandedProfiles) expandedProfiles - key else expandedProfiles + key
                        }) {
                            val key = "customer:${customer.id}"
                            Icon(
                                if (key in expandedProfiles) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "سجل الزبونة"
                            )
                        }
                        RecordActionIconButton(onClick = {
                            editingCustomerId = customer.id
                            customerName = customer.name; customerPhone = customer.phone
                            customerAddress = customer.address; customerNotes = customer.notes
                        }, icon = Icons.Rounded.Edit, contentDescription = "تعديل ملف الزبونة")
                        RecordActionIconButton(onClick = { pendingDeleteCustomerId = customer.id },
                            icon = Icons.Rounded.DeleteOutline, contentDescription = "حذف ملف الزبونة", destructive = true)
                    }
                    val customerKey = "customer:${customer.id}"
                    if (customerKey in expandedProfiles) {
                        val linkedOrders = state.orders.filter { it.customerId == customer.id }.sortedByDescending { it.dateISO }
                        val linkedServices = state.sewServices.filter { it.customerId == customer.id }.sortedByDescending { it.dateISO }
                        val linkedMeasurements = state.measurements.filter { it.customerId == customer.id }
                        val linkedDebts = state.sewDebts.filter { it.customerId == customer.id }
                        val linkedOrderIds = linkedOrders.map { it.id }.toSet()
                        val linkedServiceIds = linkedServices.map { it.id }.toSet()
                        val linkedFinancialMovements = state.transactions
                            .filter {
                                it.accountId == "sewing" &&
                                    ((it.orderId != null && it.orderId in linkedOrderIds) ||
                                        (it.sewServiceId != null && it.sewServiceId in linkedServiceIds))
                            }
                            .sortedByDescending { it.createdAt }
                        val activeCustomerOrders = linkedOrders.filter { !it.isCancelled }
                        val activeCustomerServices = linkedServices.filter { !it.isCancelled }
                        val ordersTotalCents = activeCustomerOrders.sumOf { it.totalCents.coerceAtLeast(0L) }
                        val ordersRemainingCents = activeCustomerOrders.sumOf { LedgerCalculator.orderRemainingCents(it).coerceAtLeast(0L) }
                        val servicesTotalCents = activeCustomerServices.sumOf { it.priceCents.coerceAtLeast(0L) }
                        val servicesRemainingCents = activeCustomerServices.sumOf {
                            (it.priceCents - it.paidCents).coerceAtLeast(0L)
                        }
                        val customerDebtRemainingCents = linkedDebts
                            .filter { it.kind == "sew_debt_in" }
                            .sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) }
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("السجل المرتبط بهذا الملف فقط", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                SectionPdfExportButton(
                                    title = "كشف حساب الزبونة: ${customer.name}",
                                    fileName = "كشف_حساب_زبونة_${customer.id}.pdf",
                                    iconOnly = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    details = buildList {
                                        add("اسم الزبونة: ${customer.name}")
                                        if (customer.phone.isNotBlank()) add("الهاتف: ${customer.phone}")
                                        if (customer.address.isNotBlank()) add("العنوان: ${customer.address}")
                                        if (customer.notes.isNotBlank()) add("ملاحظات: ${customer.notes}")
                                        add("")
                                        add("ملخص الحساب")
                                        add("عدد الطلبيات: ${linkedOrders.size}")
                                        add("قيمة الطلبيات النشطة: ${MoneyFormat.formatDzd(ordersTotalCents, privacy)}")
                                        add("المتبقي على الطلبيات: ${MoneyFormat.formatDzd(ordersRemainingCents, privacy)}")
                                        add("قيمة الخدمات النشطة: ${MoneyFormat.formatDzd(servicesTotalCents, privacy)}")
                                        add("المتبقي على الخدمات: ${MoneyFormat.formatDzd(servicesRemainingCents, privacy)}")
                                        add("الديون غير المسددة: ${MoneyFormat.formatDzd(customerDebtRemainingCents, privacy)}")
                                        add("")
                                        add("تفاصيل الطلبيات")
                                        linkedOrders.forEach { order ->
                                            add("طلبية #${order.id} | ${order.dateISO} | ${order.item} | المرحلة: ${order.stage} | الحالة: ${if (order.isCancelled) "ملغاة" else if (order.isDone) "مكتملة" else "جارية"} | الإجمالي: ${MoneyFormat.formatDzd(order.totalCents, privacy)} | المقبوض: ${MoneyFormat.formatDzd(order.paidCents, privacy)} | المسترد: ${MoneyFormat.formatDzd(order.refundedCents, privacy)} | المتبقي: ${MoneyFormat.formatDzd(LedgerCalculator.orderRemainingCents(order).coerceAtLeast(0L), privacy)}")
                                        }
                                        add("")
                                        add("تفاصيل الخدمات")
                                        linkedServices.forEach { service ->
                                            add("خدمة | ${service.dateISO} | ${service.item} | الأمتار: ${service.meters} | السعر: ${MoneyFormat.formatDzd(service.priceCents, privacy)} | المقبوض: ${MoneyFormat.formatDzd(service.paidCents, privacy)} | الخيط: ${MoneyFormat.formatDzd(service.threadCostCents, privacy)} | اللوازم: ${MoneyFormat.formatDzd(service.suppliesCostCents, privacy)} | الحالة: ${if (service.isCancelled) "ملغاة" else "نشطة"}")
                                        }
                                        add("")
                                        add("الديون")
                                        linkedDebts.forEach { debt ->
                                            add("دين | ${debt.item} | الأصل: ${MoneyFormat.formatDzd(debt.amountCents, privacy)} | المسدد: ${MoneyFormat.formatDzd(debt.paidCents, privacy)} | المتبقي: ${MoneyFormat.formatDzd((debt.amountCents - debt.paidCents).coerceAtLeast(0L), privacy)} | النوع: ${debt.kind}")
                                        }
                                        add("")
                                        add("المقاسات المحفوظة")
                                        linkedMeasurements.forEach { measurement ->
                                            add("مقاسات ${measurement.garmentType} | الطول: ${measurement.len} | العرض: ${measurement.width} | الكتف: ${measurement.shoulder} | الصدر: ${measurement.chest} | الخصر: ${measurement.waist} | الأرداف: ${measurement.hip} | الكم: ${measurement.sleeve}")
                                        }
                                        add("")
                                        add("الحركات المالية المرتبطة")
                                        linkedFinancialMovements.forEach { movement ->
                                            add("${movement.dateISO} | ${movement.name} | ${movement.type} | ${MoneyFormat.formatDzd(movement.amountCents, privacy)} | ${movement.note}")
                                        }
                                        add("")
                                        add("هذا الكشف يجمع السجلات المرتبطة صراحةً بملف الزبونة فقط، ولا يضم السجلات القديمة غير المرتبطة.")
                                    }
                                )
                                Text("الطلبيات: ${linkedOrders.size} • الخدمات: ${linkedServices.size} • مجموعات المقاسات: ${linkedMeasurements.size} • الديون: ${linkedDebts.size}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "قيمة الطلبيات النشطة: ${MoneyFormat.formatDzd(ordersTotalCents, privacy)} • المتبقي: ${MoneyFormat.formatDzd(ordersRemainingCents, privacy)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "قيمة الخدمات النشطة: ${MoneyFormat.formatDzd(servicesTotalCents, privacy)} • المتبقي: ${MoneyFormat.formatDzd(servicesRemainingCents, privacy)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "الديون غير المسددة المرتبطة: ${MoneyFormat.formatDzd(customerDebtRemainingCents, privacy)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (customerDebtRemainingCents > 0L) ExpenseRed else IncomeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = { pendingLinkCustomerId = customer.id },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("مراجعة وربط السجلات القديمة المطابقة") }
                                linkedOrders.forEach { order ->
                                    Text("طلبية #${order.id} — ${order.item} • ${order.stage}${if (order.isCancelled) " (ملغاة)" else ""}", style = MaterialTheme.typography.bodySmall)
                                }
                                linkedServices.forEach { service ->
                                    Text("خدمة — ${service.item} • ${service.dateISO}", style = MaterialTheme.typography.bodySmall)
                                }
                                linkedMeasurements.forEach { measurement ->
                                    Text("مقاسات — ${measurement.garmentType}", style = MaterialTheme.typography.bodySmall)
                                }
                                linkedDebts.forEach { debt ->
                                    val remaining = (debt.amountCents - debt.paidCents).coerceAtLeast(0L)
                                    Text("دين — ${debt.item}: متبقٍ ${MoneyFormat.formatDzd(remaining, privacy)}", style = MaterialTheme.typography.bodySmall, color = if (remaining > 0L) ExpenseRed else IncomeGreen)
                                }
                                if (linkedFinancialMovements.isNotEmpty()) {
                                    Divider()
                                    val showAllMovements = customer.id in expandedFinancialHistory
                                    Text(
                                        "الحركات المالية المرتبطة (${linkedFinancialMovements.size})",
                                        fontWeight = FontWeight.Bold
                                    )
                                    linkedFinancialMovements
                                        .let { if (showAllMovements) it else it.take(8) }
                                        .forEach { movement ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(movement.name, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                                    Text(
                                                        movement.dateISO,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    "${if (movement.type == "in") "+" else if (movement.type == "out") "−" else ""}${MoneyFormat.formatDzd(movement.amountCents, privacy)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (movement.type == "in") IncomeGreen else if (movement.type == "out") ExpenseRed else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    if (linkedFinancialMovements.size > 8) {
                                        TextButton(
                                            onClick = {
                                                expandedFinancialHistory = if (showAllMovements) {
                                                    expandedFinancialHistory - customer.id
                                                } else {
                                                    expandedFinancialHistory + customer.id
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                if (showAllMovements) "عرض آخر 8 حركات فقط"
                                                else "عرض جميع الحركات (${linkedFinancialMovements.size})"
                                            )
                                        }
                                    }
                                }
                                if (linkedOrders.isEmpty() && linkedServices.isEmpty() && linkedMeasurements.isEmpty() && linkedDebts.isEmpty()) {
                                    Text("لا توجد سجلات مرتبطة بعد. السجلات القديمة غير المرتبطة تبقى في سجلها ولا تُنسب لهذا الملف تلقائياً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Measurements Form
        SandooqiCard {
            SectionHeader(
                title = "دفتر مقاسات الزبونات",
                subtitle = "${state.measurements.size} مجموعة مقاسات محفوظة • يمكن حفظ أكثر من نوع لباس للزبونة",
                icon = Icons.Rounded.Straighten
            )
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = mName,
                    onValueChange = { mName = it; clientSuggestionsDismissed = false },
                    label = { Text("اسم الزبونة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(
                    expanded = matchingClients.isNotEmpty(),
                    onDismissRequest = { clientSuggestionsDismissed = true },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    matchingClients.forEach { (clientName, clientPhone) ->
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(clientName, fontWeight = FontWeight.SemiBold)
                                    if (clientPhone.isNotBlank()) {
                                        Text(clientPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            },
                            onClick = {
                                mName = clientName
                                if (clientPhone.isNotBlank()) mPhone = clientPhone
                                clientSuggestionsDismissed = true
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            OutlinedTextField(
                value = mPhone,
                onValueChange = { mPhone = it; clientSuggestionsDismissed = false },
                label = { Text("رقم الهاتف") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            var garmentTypeMenuExpanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = mGarmentType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("نوع اللباس") },
                    trailingIcon = {
                        IconButton(onClick = { garmentTypeMenuExpanded = true }) {
                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = "اختيار نوع اللباس")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().clickable { garmentTypeMenuExpanded = true }
                )
                DropdownMenu(
                    expanded = garmentTypeMenuExpanded,
                    onDismissRequest = { garmentTypeMenuExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    listOf("لباس", "كوزينة", "دراوات", "تروسات حمام", "سراويل").forEach { garment ->
                        DropdownMenuItem(
                            text = { Text(garment) },
                            onClick = {
                                mGarmentType = garment
                                garmentTypeMenuExpanded = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            if (mGarmentType == "كوزينة") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mLen, onValueChange = { mLen = it }, label = { Text("الطول") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mWidth, onValueChange = { mWidth = it }, label = { Text("العرض") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mLen, onValueChange = { mLen = it }, label = { Text("الطول") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mSh, onValueChange = { mSh = it }, label = { Text("الكتف") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mChest, onValueChange = { mChest = it }, label = { Text("الصدر") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mWaist, onValueChange = { mWaist = it }, label = { Text("الخصر") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mHip, onValueChange = { mHip = it }, label = { Text("الأرداف") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mSleeve, onValueChange = { mSleeve = it }, label = { Text("الكم") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = mNote, onValueChange = { mNote = it }, label = { Text("ملاحظات (رقبة، قماش...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    modelImagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إضافة صور للموديل (${mModelImages.size}/8)")
            }
            if (mModelImages.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    mModelImages.forEachIndexed { index, imageUri ->
                        Box(modifier = Modifier.size(92.dp)) {
                            AsyncImage(
                                model = imageUri,
                                contentDescription = "صورة موديل ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = { mModelImages = mModelImages.filterIndexed { i, _ -> i != index } },
                                modifier = Modifier.align(Alignment.TopEnd).size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "حذف الصورة")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            SandooqiActionButton(
                onClick = {
                    val measurement = CustomerMeasurementEntity(
                        id = editingMeasurementId ?: 0L,
                        name = mName.trim(), phone = mPhone, garmentType = mGarmentType.ifBlank { "عام" },
                        len = mLen, width = mWidth, shoulder = mSh, chest = mChest, waist = mWaist,
                        hip = mHip, sleeve = mSleeve, note = mNote,
                        modelImageUris = mModelImages.joinToString("\\n")
                    )
                    if (editingMeasurementId == null) viewModel.addMeasurement(measurement)
                    else viewModel.updateMeasurement(measurement)
                    if (mName.isNotBlank()) {
                        editingMeasurementId = null
                        mName = ""; mPhone = ""; mGarmentType = "لباس"; mLen = ""; mWidth = ""; mSh = ""; mChest = ""; mWaist = ""; mHip = ""; mSleeve = ""; mNote = ""; mModelImages = emptyList()
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text(if (editingMeasurementId == null) "حفظ مجموعة المقاسات" else "تحديث مجموعة المقاسات") }
            if (editingMeasurementId != null) {
                TextButton(onClick = {
                    editingMeasurementId = null; mName = ""; mPhone = ""; mGarmentType = "لباس"
                    mLen = ""; mWidth = ""; mSh = ""; mChest = ""; mWaist = ""; mHip = ""; mSleeve = ""; mNote = ""; mModelImages = emptyList()
                }) { Text("إلغاء التعديل") }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = measSearch,
                onValueChange = { measSearch = it },
                label = { Text("ابحثي عن اسم الزبونة...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            if (filteredMeas.isEmpty()) {
                Text("لا توجد مقاسات مسجلة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    "المقاسات المحفوظة (${filteredMeas.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                filteredMeas.forEach { m ->
                    val summary = "اللباس:${m.garmentType} • طول:${m.len}" + (if (m.garmentType == "كوزينة") " • عرض:${m.width}" else " كتف:${m.shoulder} صدر:${m.chest} خصر:${m.waist} أرداف:${m.hip} كم:${m.sleeve}")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    m.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "نوع اللباس: ${m.garmentType}" + if (m.phone.isNotBlank()) "  •  الهاتف: ${m.phone}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MeasurementValueCell("الطول", m.len, Modifier.weight(1f))
                                    MeasurementValueCell(if (m.garmentType == "كوزينة") "العرض" else "الكتف", if (m.garmentType == "كوزينة") m.width else m.shoulder, Modifier.weight(1f))
                                }
                                if (m.garmentType != "كوزينة") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MeasurementValueCell("الصدر", m.chest, Modifier.weight(1f))
                                        MeasurementValueCell("الخصر", m.waist, Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MeasurementValueCell("الأرداف", m.hip, Modifier.weight(1f))
                                        MeasurementValueCell("الكم", m.sleeve, Modifier.weight(1f))
                                    }
                                }
                            }
                            if (m.note.isNotBlank()) {
                                Text(
                                    "ملاحظة: ${m.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            val savedModelImages = m.modelImageUris.split("\\n").filter { it.isNotBlank() }
                            if (savedModelImages.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    savedModelImages.forEachIndexed { index, imageUri ->
                                        AsyncImage(
                                            model = imageUri,
                                            contentDescription = "صورة موديل ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { onStartOrderForClient(m.name, m.phone, summary) }) { Text("استخدام في طلبية") }
                                RecordActionIconButton(onClick = {
                                    editingMeasurementId = m.id; mName = m.name; mPhone = m.phone
                                    mGarmentType = m.garmentType; mLen = m.len; mWidth = m.width; mSh = m.shoulder
                                    mChest = m.chest; mWaist = m.waist; mHip = m.hip
                                    mSleeve = m.sleeve; mNote = m.note
                                    mModelImages = m.modelImageUris.split("\\n").filter { it.isNotBlank() }
                                }, icon = Icons.Rounded.Edit, contentDescription = "تعديل المقاسات")
                                RecordActionIconButton(onClick = { viewModel.deleteMeasurement(m.id) },
                                    icon = Icons.Rounded.DeleteOutline, contentDescription = "حذف المقاسات", destructive = true)
                            }
                        }
                    }
                }
            }
        }

        // Unified Customer Profiles
        if (unifiedProfiles.isNotEmpty()) {
            SandooqiCard {
                SectionHeader(title = "سجل الزبونات الموحد", subtitle = "تجميع حسب الاسم للعرض فقط؛ تحقق من الهاتف قبل اعتماد الهوية", icon = Icons.Rounded.Groups)
                Spacer(Modifier.height(6.dp))
                unifiedProfiles.take(50).forEach { (name, info, total) ->
                    val profileKey = normalizeSewingClientName(name)
                    val expanded = profileKey in expandedProfiles
                    val clientOrders = state.orders.filter { !it.isCancelled && normalizeSewingClientName(it.client) == profileKey }.sortedByDescending { it.dateISO }
                    val clientServices = state.sewServices.filter { normalizeSewingClientName(it.client) == profileKey }.sortedByDescending { it.dateISO }
                    val clientMeasurements = state.measurements.filter { normalizeSewingClientName(it.name) == profileKey }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall)
                            Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            MoneyFormat.formatDzd(total, privacy),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMain,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            maxLines = 2,
                            softWrap = true,
                            modifier = Modifier.weight(0.9f).then(if (privacy) Modifier.blur(7.dp) else Modifier)
                        )
                        IconButton(onClick = { expandedProfiles = if (expanded) expandedProfiles - profileKey else expandedProfiles + profileKey }) {
                            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "تفاصيل سجل الزبونة")
                        }
                    }
                    if (expanded) {
                        val registeredPhones = (clientOrders.map { it.phone } + clientMeasurements.map { it.phone })
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                when (registeredPhones.size) {
                                    0 -> Text("لا يوجد رقم هاتف مسجل لهذا الاسم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    1 -> Text("رقم الهاتف المسجل: ${registeredPhones.first()}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    else -> {
                                        Text("تنبيه: توجد أرقام متعددة لهذا الاسم؛ تحقق من هوية الزبون قبل اعتماد السجل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        registeredPhones.forEach { phone ->
                                            Text("• $phone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Text("سجل المقاسات (${clientMeasurements.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                clientMeasurements.forEach { m ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(m.garmentType, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text("الطول: ${m.len.ifBlank { "—" }}  •  ${if (m.garmentType == "كوزينة") "العرض: ${m.width.ifBlank { "—" }}" else "الكتف: ${m.shoulder.ifBlank { "—" }}"}", style = MaterialTheme.typography.bodySmall)
                                            if (m.garmentType != "كوزينة") {
                                                Text("الصدر: ${m.chest.ifBlank { "—" }}  •  الخصر: ${m.waist.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                                                Text("الأرداف: ${m.hip.ifBlank { "—" }}  •  الكم: ${m.sleeve.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                                Text("سجل الطلبيات (${clientOrders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                clientOrders.forEach { o ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(o.item, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text("التاريخ: ${o.dateISO}  •  المرحلة: ${o.stage}", style = MaterialTheme.typography.bodySmall)
                                            Text("القيمة: ${MoneyFormat.formatDzd(o.totalCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = EmeraldMain)
                                        }
                                    }
                                }
                                Text("سجل الخدمات (${clientServices.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                clientServices.forEach { svc ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(svc.item, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text("التاريخ: ${svc.dateISO}", style = MaterialTheme.typography.bodySmall)
                                            Text("القيمة: ${MoneyFormat.formatDzd(svc.priceCents, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = EmeraldMain)
                                        }
                                    }
                                }
                                if (clientOrders.isEmpty() && clientServices.isEmpty() && clientMeasurements.isEmpty()) {
                                    Text("لا توجد تفاصيل محفوظة بعد", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Customer Sewing Service (قماش الزبونة)
        SandooqiCard {
            SectionHeader(
                title = "تسجيل خدمة خياطة للزبونة",
                subtitle = "خياطة قماش الزبونة بالمتر وحساب الربح الصافي",
                icon = Icons.Rounded.DesignServices
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = svcClient, onValueChange = { svcClient = it }, label = { Text("اسم الزبونة") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = svcItem, onValueChange = { svcItem = it }, label = { Text("نوع الخياطة") }, singleLine = true, modifier = Modifier.weight(1.2f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = svcMeters, onValueChange = { svcMeters = it }, label = { Text("الأمتار") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = svcRate, onValueChange = { svcRate = it }, label = { Text("سعر المتر (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = svcThread, onValueChange = { svcThread = it }, label = { Text("تكلفة الخيط") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = svcSupplies, onValueChange = { svcSupplies = it }, label = { Text("لوازم أخرى") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = svcCostsPaidFromSewingCash,
                    onCheckedChange = { svcCostsPaidFromSewingCash = it }
                )
                Column(Modifier.weight(1f)) {
                    Text("دفعت تكلفة الخيط واللوازم الآن من صندوق الخياطة", style = MaterialTheme.typography.bodyMedium)
                    Text("اتركه غير محدد إذا كانت المواد مشتراة سابقاً أو لم تدفع ثمنها الآن؛ تبقى تكلفتها محسوبة ضمن ربح الخدمة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = svcPaid, onValueChange = { svcPaid = it }, label = { Text("المقبوض (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(
                "ثمن الخياطة: ${MoneyFormat.formatDzd(svcPriceCents, privacy)} • الربح المتوقع: ${MoneyFormat.formatDzd(svcExpectedProfit, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.labelMedium,
                color = if (svcExpectedProfit >= 0L) IncomeGreen else ExpenseRed
            )
            Spacer(Modifier.height(8.dp))
            SandooqiActionButton(
                onClick = {
                    val paidCents = MoneyFormat.parseToCents(svcPaid) ?: svcPriceCents
                    val thr = MoneyFormat.parseToCents(svcThread) ?: 0L
                    val sup = MoneyFormat.parseToCents(svcSupplies) ?: 0L
                    viewModel.addSewService(svcClient, svcItem, metersVal, rateCents, thr, sup, paidCents, svcCostsPaidFromSewingCash)
                    if (svcClient.isNotBlank() && svcItem.isNotBlank() && metersVal > 0) {
                        svcClient = ""; svcItem = ""; svcMeters = ""; svcThread = ""; svcSupplies = ""; svcPaid = ""; svcCostsPaidFromSewingCash = false
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("+ تسجيل خياطة الزبونة") }

            if (state.sewServices.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                state.sewServices.forEach { svc ->
                    val profit = svc.priceCents - svc.threadCostCents - svc.suppliesCostCents
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${svc.client} — ${svc.item} (${svc.meters}م)", style = MaterialTheme.typography.titleSmall)
                            if (svc.isCancelled) Text("ملغاة — محفوظة في السجل", style = MaterialTheme.typography.labelSmall, color = ExpenseRed)
                            Text("الثمن: ${MoneyFormat.formatDzd(svc.priceCents, privacy)} • الربح: ${MoneyFormat.formatDzd(profit, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.bodySmall, color = if (svc.isCancelled) MaterialTheme.colorScheme.onSurfaceVariant else IncomeGreen)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (svc.isCancelled) {
                                TextButton(onClick = { viewModel.restoreSewService(svc.id) }) { Text("استعادة") }
                            } else {
                                TextButton(onClick = { pendingCancelServiceId = svc.id }) { Text("إلغاء الخدمة", color = ExpenseRed) }
                            }
                            RecordActionIconButton(
                                onClick = { pendingDeleteServiceId = svc.id },
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف سجل الخدمة",
                                destructive = true
                            )
                        }
                    }
                }
            }
        }
    }
    val customerPendingLink = state.sewingCustomers.firstOrNull { it.id == pendingLinkCustomerId }
    if (customerPendingLink != null) {
        AlertDialog(
            onDismissRequest = { pendingLinkCustomerId = null },
            title = { Text("مراجعة ربط السجلات القديمة") },
            text = {
                Text("سيتم ربط الطلبيات ومجموعات المقاسات التي تطابق الاسم ورقم الهاتف المسجلين معاً. الخدمات القديمة تُربط فقط إذا كان الاسم فريداً بين ملفات الزبونات، والديون تُربط فقط إذا كانت مرتبطة بطلبية تم التحقق منها. لن تُربط السجلات الملتبسة.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.linkUnambiguousLegacySewingHistory(customerPendingLink.id)
                    pendingLinkCustomerId = null
                }) { Text("تأكيد الربط") }
            },
            dismissButton = {
                TextButton(onClick = { pendingLinkCustomerId = null }) { Text("إلغاء") }
            }
        )
    }

    val customerPendingDeletion = state.sewingCustomers.firstOrNull { it.id == pendingDeleteCustomerId }
    if (customerPendingDeletion != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteCustomerId = null },
            title = { Text("تأكيد حذف ملف الزبونة") },
            text = {
                Text("هل تريد حذف ملف ${customerPendingDeletion.name}؟ لن يُحذف أي سجل تاريخي، وسيُرفض الحذف تلقائياً إذا كان الملف مرتبطاً بطلبيات أو مقاسات أو خدمات أو ديون.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSewingCustomer(customerPendingDeletion.id)
                    pendingDeleteCustomerId = null
                }) { Text("حذف الملف", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteCustomerId = null }) { Text("إلغاء") } }
        )
    }
    val servicePendingDeletion = state.sewServices.firstOrNull { it.id == pendingDeleteServiceId }
    if (servicePendingDeletion != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteServiceId = null },
            title = { Text("تأكيد حذف سجل الخدمة") },
            text = {
                Text("هل تريد حذف خدمة ${servicePendingDeletion.client} — ${servicePendingDeletion.item}؟ سيُرفض الحذف تلقائياً إذا كانت لها دفعات أو حركات مالية مرتبطة، للحفاظ على السجل المالي.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSewService(servicePendingDeletion.id)
                    pendingDeleteServiceId = null
                }) { Text("حذف السجل", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteServiceId = null }) { Text("إلغاء") } }
        )
    }
    val servicePendingCancellation = state.sewServices.firstOrNull { it.id == pendingCancelServiceId }
    if (servicePendingCancellation != null) {
        AlertDialog(
            onDismissRequest = { pendingCancelServiceId = null },
            title = { Text("تأكيد إلغاء خدمة الخياطة") },
            text = { Text("هل تريد إلغاء خدمة ${servicePendingCancellation.client} — ${servicePendingCancellation.item}؟ سيبقى السجل محفوظاً، وسيُسترد من صندوق الخياطة المبلغ المقبوض فقط (${MoneyFormat.formatDzd(servicePendingCancellation.paidCents, privacy)})، دون خصم أي مبلغ لم تقبضه.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cancelSewService(servicePendingCancellation.id)
                    pendingCancelServiceId = null
                }) { Text("تأكيد الإلغاء", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { pendingCancelServiceId = null }) { Text("تراجع") } }
        )
    }
}


@Composable
private fun MeasurementValueCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value.ifBlank { "—" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun normalizeSewingClientName(value: String): String =
    value.trim().replace(Regex("\\s+"), " ").lowercase()
