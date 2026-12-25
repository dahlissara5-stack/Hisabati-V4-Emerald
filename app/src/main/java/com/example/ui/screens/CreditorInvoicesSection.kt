package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CreditorDebtEntity
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.CreditorInvoiceLineInput
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import com.example.domain.MoneyFormat
import com.example.domain.DateUtils
import com.example.domain.CatalogDefaults
import java.util.UUID

private data class InvoiceDraftLine(
    val name: String = "",
    val quantity: String = "1",
    val unitPrice: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreditorInvoicesSection(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    var showAdd by remember { mutableStateOf(false) }
    var editingInvoiceId by remember { mutableStateOf<Long?>(null) }
    var invoiceDate by remember { mutableStateOf(DateUtils.todayISO()) }
    var paymentDebt by remember { mutableStateOf<CreditorDebtEntity?>(null) }
    var paymentAmount by remember { mutableStateOf("") }
    var deleteInvoiceId by remember { mutableStateOf<Long?>(null) }
    var creditor by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf(CatalogDefaults.defaultDebtActivities.first()) }
    var activityExpanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val lines = remember { mutableStateListOf(InvoiceDraftLine()) }
    val privacy = state.settings.privacyMode

    SandooqiCard {
        SectionHeader(
            title = "فواتير المحلات",
            subtitle = "تسجيل الفاتورة كدين، ثم تسديد كل صنف على حدة",
            icon = Icons.Rounded.ReceiptLong,
            action = {
                IconButton(onClick = { editingInvoiceId = null; invoiceDate = DateUtils.todayISO(); showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة فاتورة")
                }
            }
        )
        if (state.creditorInvoices.isEmpty()) {
            Text(
                "لا توجد فواتير محلات مسجلة بعد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.creditorInvoices.sortedByDescending { it.invoiceDateISO }.forEach { invoice ->
                val items = state.creditorInvoiceItems.filter { it.invoiceId == invoice.id }
                val debts = items.mapNotNull { item -> state.debts.firstOrNull { it.id == item.debtId } }
                val paid = debts.sumOf { it.paidCents }
                val remaining = (invoice.totalCents - paid).coerceAtLeast(0L)
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(invoice.creditor, fontWeight = FontWeight.Bold)
                                Text(invoice.invoiceDateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column {
                                Text(MoneyFormat.formatDzd(invoice.totalCents, privacy), fontWeight = FontWeight.ExtraBold)
                                Text("المتبقي: ${MoneyFormat.formatDzd(remaining, privacy)}", style = MaterialTheme.typography.labelSmall, color = if (remaining > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            }
                        }
                        items.forEach { item ->
                            val debt = debts.firstOrNull { it.id == item.debtId }
                            if (debt != null) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.itemName, fontWeight = FontWeight.SemiBold)
                                        Text("${item.quantity} × ${MoneyFormat.formatDzd(item.unitPriceCents, privacy)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("مدفوع: ${MoneyFormat.formatDzd(debt.paidCents, privacy)} • متبقٍ: ${MoneyFormat.formatDzd((debt.amountCents-debt.paidCents).coerceAtLeast(0L), privacy)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (debt.amountCents > debt.paidCents) {
                                        TextButton(onClick = {
                                            paymentDebt = debt
                                            paymentAmount = MoneyFormat.formatNumberOnly((debt.amountCents-debt.paidCents).coerceAtLeast(0L))
                                        }) { Icon(Icons.Rounded.Payments, contentDescription = null); Text("تسديد") }
                                    }
                                }
                            }
                        }
                        if (items.isNotEmpty() && paid == 0L) {
                            Row {
                                TextButton(onClick = {
                                    editingInvoiceId = invoice.id
                                    creditor = invoice.creditor
                                    invoiceDate = invoice.invoiceDateISO
                                    activity = debts.firstOrNull()?.activity ?: CatalogDefaults.defaultDebtActivities.first()
                                    note = invoice.note
                                    lines.clear()
                                    lines.addAll(items.map { item ->
                                        InvoiceDraftLine(name = item.itemName, quantity = item.quantity.toString(), unitPrice = MoneyFormat.formatNumberOnly(item.unitPriceCents))
                                    })
                                    showAdd = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null)
                                    Text("تعديل الفاتورة")
                                }
                                TextButton(onClick = { deleteInvoiceId = invoice.id }, enabled = paid == 0L) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                                Text("حذف الفاتورة غير المسددة")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(if (editingInvoiceId == null) "تسجيل فاتورة محل" else "تعديل فاتورة محل") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(creditor, { creditor = it }, label = { Text("اسم المحل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(invoiceDate, { invoiceDate = it }, label = { Text("تاريخ الفاتورة (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(
                        expanded = activityExpanded,
                        onExpandedChange = { activityExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = activity,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("التصنيف") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = activityExpanded,
                            onDismissRequest = { activityExpanded = false }
                        ) {
                            (CatalogDefaults.defaultDebtActivities + state.settings.customDebtActivities).distinct().forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = { activity = option; activityExpanded = false }
                                )
                            }
                        }
                    }
                    if (editingInvoiceId == null) {
                        OutlinedTextField(note, { note = it }, label = { Text("ملاحظة (اختياري)") }, modifier = Modifier.fillMaxWidth())
                    }
                    lines.forEachIndexed { index, line ->
                        Text("الصنف ${index + 1}", fontWeight = FontWeight.Bold)
                        OutlinedTextField(line.name, { lines[index] = line.copy(name = it) }, label = { Text("اسم الصنف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(line.quantity, { lines[index] = line.copy(quantity = it) }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(line.unitPrice, { lines[index] = line.copy(unitPrice = it) }, label = { Text("سعر الوحدة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        }
                        if (lines.size > 1) TextButton(onClick = { lines.removeAt(index) }) { Text("حذف الصنف") }
                    }
                    OutlinedButton(onClick = { lines.add(InvoiceDraftLine()) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("إضافة صنف")
                    }
                }
            },
            confirmButton = {
                val parsed = lines.mapNotNull { line ->
                    val quantity = line.quantity.trim().replace(',', '.').toDoubleOrNull()
                    val unit = MoneyFormat.parseToCents(line.unitPrice) ?: 0L
                    if (line.name.isBlank() || quantity == null || !quantity.isFinite() || quantity <= 0.0 || unit <= 0L) null
                    else CreditorInvoiceLineInput(line.name.trim(), quantity, unit)
                }
                Button(
                    onClick = {
                        val invoiceId = editingInvoiceId
                        if (invoiceId == null) viewModel.addCreditorInvoice(creditor, invoiceDate, activity, note, parsed)
                        else viewModel.updateCreditorInvoice(invoiceId, creditor, invoiceDate, activity, parsed)
                        showAdd = false
                        editingInvoiceId = null
                        creditor = ""; note = ""; invoiceDate = DateUtils.todayISO()
                        lines.clear(); lines.add(InvoiceDraftLine())
                    },
                    enabled = creditor.isNotBlank() && parsed.isNotEmpty() && parsed.size == lines.size
                ) { Text(if (editingInvoiceId == null) "حفظ الفاتورة" else "حفظ التعديلات") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; editingInvoiceId = null }) { Text("إلغاء") } }
        )
    }

    paymentDebt?.let { debt ->
        val remaining = (debt.amountCents - debt.paidCents).coerceAtLeast(0L)
        AlertDialog(
            onDismissRequest = { paymentDebt = null; paymentAmount = "" },
            title = { Text("تسديد صنف الفاتورة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(debt.item, fontWeight = FontWeight.Bold)
                    Text("المتبقي: ${MoneyFormat.formatDzd(remaining, privacy)}")
                    OutlinedTextField(paymentAmount, { paymentAmount = it }, label = { Text("مبلغ التسديد") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                val amount = MoneyFormat.parseToCents(paymentAmount) ?: 0L
                Button(onClick = {
                    viewModel.payCreditorInvoiceItem(debt.id, amount, UUID.randomUUID().toString())
                    paymentDebt = null; paymentAmount = ""
                }, enabled = amount in 1L..remaining) { Text("تأكيد التسديد") }
            },
            dismissButton = { TextButton(onClick = { paymentDebt = null; paymentAmount = "" }) { Text("إلغاء") } }
        )
    }

    deleteInvoiceId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteInvoiceId = null },
            title = { Text("حذف الفاتورة") },
            text = { Text("سيتم حذف الفاتورة وأصنافها غير المسددة. لا يمكن حذف فاتورة لها تسديدات.") },
            confirmButton = {
                Button(onClick = { viewModel.deleteCreditorInvoice(id); deleteInvoiceId = null }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteInvoiceId = null }) { Text("إلغاء") } }
        )
    }
}
