package com.example.ui.screens.sewing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SewMaterialEntity
import com.example.domain.MoneyFormat
import com.example.ui.components.SandooqiActionButton
import com.example.ui.components.SandooqiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.FintechScreenHeader
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.SandooqiUiState
import com.example.ui.viewmodel.SandooqiViewModel

fun LazyListScope.sewingWorkshopItems(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    item {
        WorkshopStockAndProjectsSection(state = state, viewModel = viewModel)
    }
}

@Composable
private fun WorkshopStockAndProjectsSection(
    state: SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    val privacy = state.settings.privacyMode
    val totalStockValueCents = state.sewMaterials.sumOf { Math.round(it.qty * it.costPerUnitCents.toDouble()).coerceAtLeast(0L) }

    // Stock form
    var matName by remember { mutableStateOf("") }
    var matUnit by remember { mutableStateOf("قطعة") }
    var matQty by remember { mutableStateOf("10") }
    var matMin by remember { mutableStateOf("2") }
    var matUnitCost by remember { mutableStateOf("") }
    var materialPaymentSource by remember { mutableStateOf("sewing") }
    val materialQuantityDrafts = remember { mutableStateMapOf<Long, String>() }
    var editingMaterial by remember { mutableStateOf<SewMaterialEntity?>(null) }
    var editMaterialName by remember { mutableStateOf("") }
    var editMaterialUnit by remember { mutableStateOf("") }
    var editMaterialQty by remember { mutableStateOf("") }
    var editMaterialMin by remember { mutableStateOf("") }
    var editMaterialCost by remember { mutableStateOf("") }

    // Own Project form (مشاريعي الخاصة)
    var prjName by remember { mutableStateOf("") }
    var prjMeters by remember { mutableStateOf("") }
    var prjFabRate by remember { mutableStateOf("") }
    var prjSupplies by remember { mutableStateOf("") }
    var prjOther by remember { mutableStateOf("") }
    var prjSale by remember { mutableStateOf("") }
    var prjPaid by remember { mutableStateOf("") }
    var prjStatus by remember { mutableStateOf("work") }
    var prjCostsPaidFromSewingCash by remember { mutableStateOf(false) }
    var paymentProjectId by remember { mutableStateOf<Long?>(null) }
    var paymentAmount by remember { mutableStateOf("") }
    var paymentRequestId by remember { mutableStateOf("") }

    val mVal = MoneyFormat.normalizeDigits(prjMeters).replace(",", ".").toDoubleOrNull() ?: 0.0
    val rVal = MoneyFormat.parseToCents(prjFabRate) ?: 0L
    val fabTotalCents = Math.round(mVal * rVal)
    val totalPrjCost = fabTotalCents + (MoneyFormat.parseToCents(prjSupplies) ?: 0L) + (MoneyFormat.parseToCents(prjOther) ?: 0L)
    val saleCents = MoneyFormat.parseToCents(prjSale) ?: 0L
    val expectedPrjProfit = saleCents - totalPrjCost

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FintechScreenHeader(
            title = "المخزون ومشاريعي",
            subtitle = "متابعة الخيوط واللوازم وتكاليف المشاريع وأرباحها",
            icon = Icons.Rounded.Inventory2
        )

        // Materials Stock
        SandooqiCard {
            SectionHeader(
                title = "مخزون الخيوط واللوازم",
                subtitle = "${state.sewMaterials.size} مادة • ${state.lowStockMaterialsCount} منخفضة • القيمة: ${MoneyFormat.formatDzd(totalStockValueCents, privacy)}",
                icon = Icons.Rounded.Inventory2,
                subtitleModifier = if (privacy) Modifier.blur(7.dp) else Modifier
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = matName, onValueChange = { matName = it }, label = { Text("اسم المادة (خيط، سحاب، أزرار...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("قطعة", "بكرة", "متر", "علبة").forEach { u ->
                    FilterChip(selected = matUnit == u, onClick = { matUnit = u }, label = { Text(u) }, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = matQty, onValueChange = { matQty = it }, label = { Text("الكمية") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = matUnitCost, onValueChange = { matUnitCost = it }, label = { Text("تكلفة الوحدة") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = matMin, onValueChange = { matMin = it }, label = { Text("حد التنبيه للمخزون") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            Text("جهة تسجيل مبلغ الشراء", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("treasury" to "الخزينة", "sewing" to "حساب الخياطة", "external" to "خارج الحسابات").forEach { (source, label) ->
                    FilterChip(
                        selected = materialPaymentSource == source,
                        onClick = { materialPaymentSource = source },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            SandooqiActionButton(
                onClick = {
                    val q = MoneyFormat.normalizeDigits(matQty).replace(",", ".").toDoubleOrNull() ?: 1.0
                    val minQ = MoneyFormat.normalizeDigits(matMin).replace(",", ".").toDoubleOrNull() ?: 2.0
                    val c = MoneyFormat.parseToCents(matUnitCost) ?: 0L
                    viewModel.addSewMaterial(matName, matUnit, q, minQ, c, materialPaymentSource)
                    if (matName.isNotBlank()) { matName = ""; matUnitCost = "" }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("+ إضافة للمخزون") }

            if (state.sewMaterials.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                state.sewMaterials.forEach { mat ->
                    val low = mat.qty <= mat.minQty
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(mat.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, softWrap = true)
                        Text(
                            "${formatSewStockQuantity(mat.qty)} ${mat.unit}" + if (low) " • مخزون منخفض!" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (low) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "تكلفة الوحدة: ${MoneyFormat.formatDzd(mat.costPerUnitCents, privacy)} • قيمة المخزون: ${MoneyFormat.formatDzd(Math.round(mat.qty * mat.costPerUnitCents.toDouble()).coerceAtLeast(0L), privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            softWrap = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = materialQuantityDrafts[mat.id] ?: "1",
                                onValueChange = { raw ->
                                    materialQuantityDrafts[mat.id] = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                },
                                label = { Text("الكمية") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.75f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val amount = MoneyFormat.normalizeDigits(materialQuantityDrafts[mat.id] ?: "1").replace(",", ".").toDoubleOrNull() ?: 0.0
                                    viewModel.consumeSewMaterial(mat, amount)
                                },
                                contentPadding = PaddingValues(horizontal = 9.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("استهلاك") }
                            OutlinedButton(
                                onClick = {
                                    val amount = MoneyFormat.normalizeDigits(materialQuantityDrafts[mat.id] ?: "1").replace(",", ".").toDoubleOrNull() ?: 0.0
                                    viewModel.restockSewMaterial(mat, amount)
                                },
                                contentPadding = PaddingValues(horizontal = 9.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("إضافة") }
                            if (mat.purchaseEditable && mat.purchaseSource != "legacy") {
                                IconButton(onClick = {
                                    editingMaterial = mat
                                    editMaterialName = mat.name
                                    editMaterialUnit = mat.unit
                                    editMaterialQty = formatSewStockQuantity(mat.purchaseInitialQty)
                                    editMaterialMin = formatSewStockQuantity(mat.minQty)
                                    editMaterialCost = MoneyFormat.formatNumberOnly(mat.purchaseUnitCostCents)
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل شراء المادة")
                                }
                            }
                            IconButton(onClick = { viewModel.deleteSewMaterial(mat.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
            editingMaterial?.let { material ->
                AlertDialog(
                    onDismissRequest = { editingMaterial = null },
                    title = { Text("تعديل شراء المادة") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = editMaterialName, onValueChange = { editMaterialName = it },
                                label = { Text("اسم المادة") }, singleLine = true)
                            OutlinedTextField(value = editMaterialUnit, onValueChange = { editMaterialUnit = it },
                                label = { Text("الوحدة") }, singleLine = true)
                            OutlinedTextField(value = editMaterialQty, onValueChange = { editMaterialQty = it },
                                label = { Text("الكمية المشتراة") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            OutlinedTextField(value = editMaterialCost, onValueChange = { editMaterialCost = it },
                                label = { Text("تكلفة الوحدة بالدينار") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            OutlinedTextField(value = editMaterialMin, onValueChange = { editMaterialMin = it },
                                label = { Text("حد التنبيه") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            Text("يمكن تعديل الشراء قبل استهلاك المادة أو إضافة كمية أخرى. بعد تحريك المخزون يُقفل التعديل لحماية الحسابات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            val qty = MoneyFormat.normalizeDigits(editMaterialQty).replace(",", ".").toDoubleOrNull() ?: 0.0
                            val min = MoneyFormat.normalizeDigits(editMaterialMin).replace(",", ".").toDoubleOrNull() ?: 0.0
                            val cost = MoneyFormat.parseToCents(editMaterialCost) ?: 0L
                            viewModel.updateSewMaterialPurchase(material.id, editMaterialName, editMaterialUnit, qty, min, cost)
                            editingMaterial = null
                        }) { Text("حفظ التعديل") }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingMaterial = null }) { Text("إلغاء") }
                    }
                )
            }
        }

        // Own Workshop Projects (مشاريعي الخاصة)
        SandooqiCard {
            SectionHeader(
                title = "مشاريعي الخاصة",
                subtitle = "قطع من تصميمك الخاص وتكلفة تصنيعها وبيعها",
                icon = Icons.Rounded.AutoAwesome
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = prjName, onValueChange = { prjName = it }, label = { Text("اسم المنتج / المشروع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = prjMeters, onValueChange = { prjMeters = it }, label = { Text("كمية القماش (م)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = prjFabRate, onValueChange = { prjFabRate = it }, label = { Text("ثمن المتر (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = prjSupplies, onValueChange = { prjSupplies = it }, label = { Text("الخيط واللوازم") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = prjOther, onValueChange = { prjOther = it }, label = { Text("مصاريف أخرى") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = prjSale, onValueChange = { prjSale = it }, label = { Text("سعر البيع (دج)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(value = prjPaid, onValueChange = { prjPaid = it }, label = { Text("المحصّل فعلياً") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("work" to "قيد التصنيع", "ready" to "جاهز للبيع", "sold" to "تم البيع").forEach { (st, lbl) ->
                    FilterChip(selected = prjStatus == st, onClick = { prjStatus = st }, label = { Text(lbl, maxLines = 1) }, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = prjCostsPaidFromSewingCash,
                    onCheckedChange = { prjCostsPaidFromSewingCash = it }
                )
                Column(Modifier.weight(1f)) {
                    Text("دفعت تكاليف المشروع الآن من صندوق الخياطة", style = MaterialTheme.typography.bodyMedium)
                    Text("اتركه غير محدد إذا كانت المواد مشتراة سابقاً أو لم تدفع ثمنها الآن؛ تبقى تكلفتها محسوبة في الربح.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "التكلفة: ${MoneyFormat.formatDzd(totalPrjCost, privacy)} • الربح المتوقع: ${MoneyFormat.formatDzd(expectedPrjProfit, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                style = MaterialTheme.typography.labelMedium,
                color = if (expectedPrjProfit >= 0L) IncomeGreen else ExpenseRed
            )
            Spacer(Modifier.height(8.dp))
            SandooqiActionButton(
                onClick = {
                    val sup = MoneyFormat.parseToCents(prjSupplies) ?: 0L
                    val oth = MoneyFormat.parseToCents(prjOther) ?: 0L
                    val paid = MoneyFormat.parseToCents(prjPaid) ?: 0L
                    viewModel.addSewProject(prjName, mVal, rVal, sup, oth, saleCents, paid, prjStatus, prjCostsPaidFromSewingCash)
                    if (prjName.isNotBlank()) {
                        prjName = ""; prjMeters = ""; prjFabRate = ""; prjSupplies = ""; prjOther = ""; prjSale = ""; prjPaid = ""; prjCostsPaidFromSewingCash = false
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("+ تسجيل مشروعي") }

            if (state.sewProjects.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                state.sewProjects.forEach { p ->
                    val cost = p.fabricCostCents + p.suppliesCostCents + p.otherCostCents
                    val profit = p.salePriceCents - cost
                    val statusLbl = when (p.status) {
                        "ready" -> "جاهز للبيع"
                        "sold" -> "تم البيع"
                        else -> "قيد التصنيع"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${p.name} ($statusLbl)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "تكلفة: ${MoneyFormat.formatDzd(cost, privacy)} • بيع: ${MoneyFormat.formatDzd(p.salePriceCents, privacy)} • ربح متوقع: ${MoneyFormat.formatDzd(profit, privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldMain,
                                maxLines = 3,
                                softWrap = true
                            )
                            Text(
                                "المحصّل: ${MoneyFormat.formatDzd(p.paidCents, privacy)} • المتبقي: ${MoneyFormat.formatDzd((p.salePriceCents - p.paidCents).coerceAtLeast(0L), privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                softWrap = true
                            )
                        }
                        Row {
                            if (p.paidCents < p.salePriceCents) {
                                TextButton(onClick = { paymentProjectId = p.id; paymentAmount = ""; paymentRequestId = java.util.UUID.randomUUID().toString() }) {
                                    Text("تسجيل دفعة")
                                }
                            }
                            if (p.status != "sold") {
                                TextButton(onClick = { viewModel.updateSewProjectStatus(p, if (p.status == "work") "ready" else "sold") }) {
                                    Text(if (p.status == "work") "جاهز" else "بيع")
                                }
                            }
                            IconButton(onClick = { viewModel.deleteSewProject(p.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        val selectedPaymentProject = state.sewProjects.firstOrNull { it.id == paymentProjectId }
        if (selectedPaymentProject != null) {
            AlertDialog(
                onDismissRequest = { paymentProjectId = null; paymentAmount = ""; paymentRequestId = "" },
                title = { Text("تسجيل دفعة: ${selectedPaymentProject.name}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("المتبقي: ${MoneyFormat.formatDzd((selectedPaymentProject.salePriceCents - selectedPaymentProject.paidCents).coerceAtLeast(0L), privacy)}", modifier = if (privacy) Modifier.blur(7.dp) else Modifier)
                        OutlinedTextField(
                            value = paymentAmount,
                            onValueChange = { paymentAmount = it },
                            label = { Text("مبلغ الدفعة (دج)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val amount = MoneyFormat.parseToCents(paymentAmount) ?: 0L
                        viewModel.recordSewProjectPayment(selectedPaymentProject, amount, paymentRequestId)
                        paymentProjectId = null
                        paymentAmount = ""
                        paymentRequestId = ""
                    }) { Text("تأكيد التحصيل") }
                },
                dismissButton = {
                    TextButton(onClick = { paymentProjectId = null; paymentAmount = ""; paymentRequestId = "" }) { Text("إلغاء") }
                }
            )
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
