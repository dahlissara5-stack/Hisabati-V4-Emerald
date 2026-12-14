package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.TransactionEntity
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.components.SandooqiCard
import com.example.ui.viewmodel.SandooqiUiState
import kotlin.math.ceil

@Composable
internal fun DebtManagementCenter(state: SandooqiUiState, privacyMode: Boolean) {
    var monthlyPaymentText by remember { mutableStateOf("") }
    val payableKinds = remember { setOf("home_debt", "bill_debt", "rent_out", "sew_debt_out") }
    val receivableKinds = remember { setOf("home_debt_in", "rent_in", "sew_debt_in") }
    val payable = remember(state.debts) { state.debts.filter { it.kind in payableKinds }.sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) } }
    val receivable = remember(state.debts) { state.debts.filter { it.kind in receivableKinds }.sumOf { (it.amountCents - it.paidCents).coerceAtLeast(0L) } }
    val today = remember { DateUtils.todayISO() }
    val dueSoon = remember(state.debts, today) {
        state.debts.asSequence().filter { it.kind in payableKinds && it.amountCents > it.paidCents && it.dueDateISO.isNotBlank() }
            .mapNotNull { debt ->
                val days = DateUtils.daysBetweenISO(today, debt.dueDateISO) ?: return@mapNotNull null
                if (days <= 30) debt to days else null
            }.sortedBy { it.second }.take(4).toList()
    }
    val debtIds = remember(state.debts) { state.debts.map { it.id }.toSet() }
    // Only include explicit payment operations; initial debt creation and loan disbursement
    // movements are intentionally excluded from this history.
    val latestPaymentOperations = remember(state.debts, state.transactions) {
        state.transactions.asSequence()
            .filter { tx ->
                tx.homeDebtId != null && tx.homeDebtId in debtIds &&
                    (tx.idempotencyKey.orEmpty().startsWith("creditor-payment:") ||
                     tx.idempotencyKey.orEmpty().startsWith("single-debt-payment:") ||
                     tx.idempotencyKey.orEmpty().startsWith("invoice-item-payment:"))
            }
            .groupBy { tx ->
                val key = tx.idempotencyKey.orEmpty()
                when {
                    key.startsWith("creditor-payment:") -> key.split(":").take(2).joinToString(":")
                    key.startsWith("single-debt-payment:") -> key
                    key.startsWith("invoice-item-payment:") -> key
                    else -> "transaction:${tx.id}"
                }
            }
            .values
            .map { it.sortedBy { tx -> tx.id } }
            .sortedByDescending { operation -> operation.maxOfOrNull { it.createdAt } ?: 0L }
            .take(4)
            .toList()
    }
    val trackedDebts = remember(state.debts) {
        state.debts.filter { it.amountCents > it.paidCents && it.amountCents > 0L }
            .sortedWith(compareBy<CreditorDebtEntity> { if (it.dueDateISO.isBlank()) "9999-99-99" else it.dueDateISO }
                .thenByDescending { it.amountCents - it.paidCents })
            .take(6)
    }
    val monthlyPayment = MoneyFormat.parseToCents(monthlyPaymentText) ?: 0L
    val months = if (monthlyPayment > 0L && payable > 0L) ceil(payable.toDouble() / monthlyPayment).toInt() else 0

    SandooqiCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Savings, null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("مركز إدارة الديون الذكي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("ملخص ومواعيد وخطة تسديد وسجل الحركات", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("المتبقي عليك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.formatDzd(payable, privacyMode), modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text("المتبقي لك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormat.formatDzd(receivable, privacyMode), modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Payments, null, tint = MaterialTheme.colorScheme.primary)
                Text("خطة التسديد الشهرية", fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = monthlyPaymentText,
                onValueChange = { monthlyPaymentText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("المبلغ الذي تستطيع دفعه شهرياً (دج)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp)
            )
            if (months > 0) {
                Text("المدة التقديرية لسداد الديون الحالية: نحو $months شهر.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
            }
            Text("هذا تقدير فقط؛ لا ينفّذ دفعات ولا يغيّر الأرصدة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (dueSoon.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.error)
                    Text("الاستحقاقات القريبة والمتأخرة", fontWeight = FontWeight.Bold)
                }
                dueSoon.forEach { (debt, days) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(debt.creditor, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text(debt.item, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (days < 0) "متأخر " + (-days) + " يوم" else if (days == 0) "اليوم" else "بعد $days يوم", color = if (days <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(MoneyFormat.formatDzd((debt.amountCents - debt.paidCents).coerceAtLeast(0L), privacyMode), modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (trackedDebts.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("متابعة الديون المفتوحة", fontWeight = FontWeight.Bold)
                trackedDebts.forEach { debt ->
                    val remaining = (debt.amountCents - debt.paidCents).coerceAtLeast(0L)
                    val isReceivable = debt.kind in receivableKinds
                    val debtColor = if (isReceivable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(debt.creditor, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                Text(debt.item, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(MoneyFormat.formatDzd(remaining, privacyMode), modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier, color = debtColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                        Text("الأصل ${MoneyFormat.formatDzd(debt.amountCents, privacyMode)}  •  المدفوع ${MoneyFormat.formatDzd(debt.paidCents.coerceAtLeast(0L), privacyMode)}", modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LinearProgressIndicator(
                            progress = { (debt.paidCents.coerceIn(0L, debt.amountCents).toFloat() / debt.amountCents.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (isReceivable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
            if (latestPaymentOperations.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary)
                    Text("آخر عمليات التسديد", fontWeight = FontWeight.Bold)
                }
                latestPaymentOperations.forEach { operation ->
                    val total = operation.sumOf { it.amountCents }
                    val date = operation.maxOfOrNull { it.dateISO }.orEmpty()
                    val creditor = operation.firstOrNull()?.creditor.orEmpty()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(creditor.ifBlank { operation.firstOrNull()?.name.orEmpty() }, style = MaterialTheme.typography.bodySmall, maxLines = 2, fontWeight = FontWeight.SemiBold)
                            Text(date + if (operation.size > 1) " • ${operation.size} بنود" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(MoneyFormat.formatDzd(total, privacyMode), modifier = if (privacyMode) Modifier.blur(7.dp) else Modifier, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
