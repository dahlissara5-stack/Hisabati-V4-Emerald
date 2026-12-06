package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel
import java.util.UUID

@Composable
fun BillsScreen(state: SandooqiUiState, viewModel: SandooqiViewModel) {
    val privacy = state.settings.privacyMode
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("1") }

    val unpaidTotal = state.obligations.sumOf { obligation ->
        obligation.amountCents * LedgerCalculator.obligationUnpaidMonths(obligation, state.currentYM).size
    }
    val monthlyTotal = state.obligations.filter { it.isRecurringBill }.sumOf { it.amountCents }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SandooqiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "الفواتير والاشتراكات", icon = Icons.Rounded.ReceiptLong)
                    Text("تابع التزاماتك الشهرية وسجّل دفعاتها في الحساب الرئيسي.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryTile("الالتزامات الشهرية", MoneyFormat.formatDzd(monthlyTotal, privacy), Modifier.weight(1f))
                        SummaryTile("المبالغ غير المسددة", MoneyFormat.formatDzd(unpaidTotal, privacy), Modifier.weight(1f), ExpenseRed)
                    }
                    Button(onClick = { showAdd = !showAdd }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (showAdd) "إغلاق نموذج الإضافة" else "إضافة فاتورة أو اشتراك")
                    }
                }
            }
        }
        if (showAdd) {
            item {
                SandooqiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("اشتراك أو فاتورة متكررة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الفاتورة (كهرباء، ماء، إنترنت...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("الجهة أو الشركة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ الشهري (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = dueDay, onValueChange = { dueDay = it.filter(Char::isDigit).take(2) }, label = { Text("يوم الاستحقاق من كل شهر (1 إلى 31)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        Text("يُسجّل الاشتراك ابتداءً من الشهر الحالي، ويمكن دفع كل شهر من سجله.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = {
                                val cents = MoneyFormat.parseToCents(amount) ?: 0L
                                val day = dueDay.toIntOrNull()
                                if (name.isNotBlank() && cents > 0L && day != null && day in 1..31) {
                                    viewModel.addBillOrObligation(name.trim(), cents, provider.trim(), DateUtils.todayISO(), false, true, 1, dueDayOfMonth = day)
                                    name = ""; provider = ""; amount = ""; dueDay = "1"; showAdd = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("حفظ الاشتراك") }
                    }
                }
            }
        }
        item {
            Text("اشتراكاتك المسجلة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (state.obligations.isEmpty()) {
            item {
                SandooqiCard {
                    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("لا توجد فواتير أو اشتراكات مسجلة")
                        Text("أضف أول اشتراك لمتابعة مواعيد دفعاته الشهرية.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        items(state.obligations, key = { it.id }) { obligation ->
            val unpaid = LedgerCalculator.obligationUnpaidMonths(obligation, state.currentYM)
            val currentDue = state.currentYM in unpaid
            SandooqiCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(obligation.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (obligation.creditor.isNotBlank()) Text(obligation.creditor, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(MoneyFormat.formatDzd(obligation.amountCents, privacy), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                    val dueDayLabel = obligation.dueDayOfMonth.coerceIn(1, DateUtils.daysInMonth(state.currentYM))
                    val isOverdue = currentDue && DateUtils.dayOfMonth() > dueDayLabel
                    Text("موعد الاستحقاق: يوم $dueDayLabel من كل شهر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isOverdue) "متأخرة عن موعدها" else if (currentDue) "دفعة الشهر الحالي مستحقة" else "مسدد حتى الشهر الحالي", color = if (isOverdue || currentDue) ExpenseRed else IncomeGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("أشهر غير مسددة: ${unpaid.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (unpaid.isNotEmpty()) Text("إجمالي المتأخرات: ${MoneyFormat.formatDzd(obligation.amountCents * unpaid.size, privacy)}", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                    if (currentDue) {
                        Button(onClick = { viewModel.payObligationCurrentMonth(obligation, UUID.randomUUID().toString()) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل دفع هذا الشهر")
                        }
                    } else {
                        Text("لا توجد دفعة مستحقة لهذا الشهر", color = IncomeGreen, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        item {
            SandooqiCard {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("سجل الدفعات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val billPayments = state.transactions.filter { it.category == "bill" }.sortedByDescending { it.dateISO }.take(12)
                    if (billPayments.isEmpty()) Text("ستظهر هنا آخر الفواتير التي تم دفعها.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    billPayments.forEach { tx ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tx.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(tx.dateISO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("− ${MoneyFormat.formatDzd(tx.amountCents, privacy)}", color = ExpenseRed, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier, tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = tint.copy(alpha = 0.09f)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, color = tint, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}
