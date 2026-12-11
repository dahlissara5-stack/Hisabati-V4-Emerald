package com.example.data.backup

import com.example.data.local.*
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewMaterialUsageCodec
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = false)
data class SewingPatternBackup(
    val name: String,
    val mimeType: String,
    val addedAt: Long,
    val contentBase64: String
)

@JsonClass(generateAdapter = false)
data class SandooqiBackupBundle(
    val app: String = "Sandooqi",
    val version: Int = 2,
    val exportedAt: String,
    val settings: SandooqiSettings,
    val transactions: List<TransactionEntity>,
    val debts: List<CreditorDebtEntity>,
    val obligations: List<ObligationEntity>,
    val facPlans: List<FacPlanEntity>,
    val goals: List<SavingsGoalEntity>,
    val seasonalBudgets: List<SeasonalBudgetEntity>,
    val orders: List<TailoringOrderEntity>,
    val sewServices: List<SewServiceEntity> = emptyList(),
    val sewProjects: List<SewProjectEntity> = emptyList(),
    val sewMaterials: List<SewMaterialEntity>,
    val measurements: List<CustomerMeasurementEntity>,
    val marketItems: List<MarketItemEntity>,
    val priceChecks: List<PriceCheckEntity>,
    val warranties: List<WarrantyEntity>,
    val monthRecords: List<MonthRecordEntity>,
    val budgetEnvelopeBalances: List<BudgetEnvelopeBalanceEntity> = emptyList(),
    val budgetEnvelopeMovements: List<BudgetEnvelopeMovementEntity> = emptyList(),
    val sewingPatterns: List<SewingPatternBackup> = emptyList(),
    val creditorInvoices: List<CreditorInvoiceEntity> = emptyList(),
    val creditorInvoiceItems: List<CreditorInvoiceItemEntity> = emptyList(),
    val sewingCustomers: List<SewingCustomerEntity> = emptyList()
)

object BackupManager {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(SandooqiBackupBundle::class.java).indent("  ")

    fun encodeJson(bundle: SandooqiBackupBundle): String = adapter.toJson(bundle)

    fun decodeJson(raw: String): SandooqiBackupBundle? {
        return try {
            val parsed = adapter.fromJson(raw) ?: return null
            if (parsed.app != "Sandooqi" || parsed.version !in 2..10) return null
            if (parsed.version >= 5 && !hasValidCreditorInvoices(parsed)) return null
            if (parsed.version >= 6 && !hasValidStockHistory(parsed)) return null
            if (parsed.version >= 7 && !hasValidMaterialPurchaseHistory(parsed)) return null
            if (parsed.version >= 8 && !hasValidOrderDeliveryDebts(parsed)) return null
            if (parsed.version >= 9 && !hasValidSewingCustomers(parsed)) return null
            if (parsed.version >= 10 && !hasValidCustomerLinks(parsed)) return null
            parsed
        } catch (_: Exception) {
            null
        }
    }

    private fun hasValidStockHistory(bundle: SandooqiBackupBundle): Boolean =
        bundle.orders.all { order ->
            val usageLines = order.stockUsageData.lineSequence().filter { it.isNotBlank() }.count()
            val usage = SewMaterialUsageCodec.decode(order.stockUsageData)
            val returnLines = order.stockReturnData.lineSequence().filter { it.isNotBlank() }.count()
            val returned = SewMaterialUsageCodec.decodeReturns(order.stockReturnData)
            val usageById = usage.associateBy { it.materialId }
            usage.size == usageLines &&
                usage.map { it.materialId }.toSet().size == usage.size &&
                usage.all { it.name.isNotBlank() && it.unit.isNotBlank() } &&
                returned.size == returnLines &&
                (returned.isEmpty() || order.isCancelled) &&
                returned.all { (id, quantity) ->
                    val consumed = usageById[id]?.quantity
                    consumed != null && quantity <= consumed + 1e-6
                }
        }

    private fun hasValidMaterialPurchaseHistory(bundle: SandooqiBackupBundle): Boolean {
        val transactions = bundle.transactions.associateBy { it.id }
        return bundle.sewMaterials.all { material ->
            when (material.purchaseSource) {
                "legacy" -> !material.purchaseEditable && material.purchaseInitialQty == 0.0 &&
                    material.purchaseTransactionId == null
                "external", "treasury", "sewing" -> {
                    val qty = material.purchaseInitialQty
                    val cost = material.purchaseUnitCostCents
                    if (!qty.isFinite() || qty <= 0.0 || cost < 0L) return@all false
                    val totalValue = qty * cost.toDouble()
                    if (!totalValue.isFinite() || totalValue > Long.MAX_VALUE.toDouble()) return@all false
                    val total = Math.round(totalValue)
                    val tx = material.purchaseTransactionId?.let { transactions[it] }
                    when (material.purchaseSource) {
                        "external" -> tx == null
                        else -> if (total == 0L) tx == null else tx != null &&
                            tx.type == "out" &&
                            tx.accountId == (if (material.purchaseSource == "sewing") "sewing" else "family") &&
                            tx.category == (if (material.purchaseSource == "sewing") "sew_out" else "shop") &&
                            tx.amountCents == total &&
                            tx.name == "شراء مخزون خياطة: ${material.name}"
                    }
                }
                else -> false
            }
        }
    }

    private fun hasValidSewingCustomers(bundle: SandooqiBackupBundle): Boolean {
        val customers = bundle.sewingCustomers
        return customers.all { it.id > 0L && it.name.isNotBlank() } &&
            customers.map { it.id }.toSet().size == customers.size
    }

    private fun hasValidCustomerLinks(bundle: SandooqiBackupBundle): Boolean {
        val customerIds = bundle.sewingCustomers.map { it.id }.toSet()
        if (bundle.orders.any { it.customerId != null && it.customerId !in customerIds }) return false
        if (bundle.sewServices.any { it.customerId != null && it.customerId !in customerIds }) return false
        if (bundle.measurements.any { it.customerId != null && it.customerId !in customerIds }) return false
        val ordersById = bundle.orders.associateBy { it.id }
        return bundle.debts.all { debt ->
            val customerId = debt.customerId ?: return@all true
            if (customerId !in customerIds) return@all false
            val linkedOrder = debt.orderId?.let(ordersById::get)
            linkedOrder == null || linkedOrder.customerId == null || linkedOrder.customerId == customerId
        }
    }

    private fun hasValidOrderDeliveryDebts(bundle: SandooqiBackupBundle): Boolean {
        val orders = bundle.orders.associateBy { it.id }
        val linkedDebts = bundle.debts.filter { it.orderId != null }
        if (linkedDebts.mapNotNull { it.orderId }.toSet().size != linkedDebts.size) return false
        return bundle.debts.all { debt ->
            val orderId = debt.orderId ?: return@all true
            val order = orders[orderId] ?: return@all false
            val balanceMatches = order.isCancelled ||
                debt.amountCents == (order.totalCents - order.paidCents + debt.paidCents).coerceAtLeast(0L)
            debt.kind == "sew_debt_in" &&
                debt.activity == "خياطة" &&
                debt.creditor == order.client &&
                (!order.isCancelled || debt.paidCents >= debt.amountCents) &&
                debt.amountCents > 0L &&
                debt.paidCents in 0L..debt.amountCents &&
                balanceMatches
        }
    }

    private fun hasValidCreditorInvoices(bundle: SandooqiBackupBundle): Boolean {
        val invoices = bundle.creditorInvoices
        val items = bundle.creditorInvoiceItems
        if (invoices.isEmpty() && items.isEmpty()) return true

        if (invoices.any {
                it.id <= 0L || it.creditor.isBlank() || it.totalCents <= 0L ||
                    runCatching { java.time.LocalDate.parse(it.invoiceDateISO) }.isFailure ||
                    it.ym != it.invoiceDateISO.take(7)
            }) return false
        if (invoices.map { it.id }.toSet().size != invoices.size) return false
        if (items.any {
                it.id <= 0L || it.invoiceId <= 0L || it.debtId <= 0L ||
                    it.itemName.isBlank() || !it.quantity.isFinite() || it.quantity <= 0.0 ||
                    it.unitPriceCents <= 0L || it.totalCents <= 0L
            }) return false
        if (items.map { it.id }.toSet().size != items.size) return false
        if (items.map { it.debtId }.toSet().size != items.size) return false

        val invoicesById = invoices.associateBy { it.id }
        val debtsById = bundle.debts.associateBy { it.id }
        if (items.any { it.invoiceId !in invoicesById || it.debtId !in debtsById }) return false

        return runCatching {
            invoices.all { invoice ->
                val invoiceItems = items.filter { it.invoiceId == invoice.id }
                if (invoiceItems.isEmpty()) return@all false

                val calculatedTotal = invoiceItems.fold(0L) { total, item ->
                    val calculatedLine = java.math.BigDecimal.valueOf(item.quantity)
                        .multiply(java.math.BigDecimal.valueOf(item.unitPriceCents))
                        .setScale(0, java.math.RoundingMode.HALF_UP)
                        .longValueExact()
                    require(calculatedLine == item.totalCents)
                    Math.addExact(total, item.totalCents)
                }
                if (calculatedTotal != invoice.totalCents) return@all false

                invoiceItems.all { item ->
                    val debt = debtsById[item.debtId] ?: return@all false
                    debt.creditor == invoice.creditor &&
                        debt.item == item.itemName &&
                        debt.amountCents == item.totalCents &&
                        debt.dateISO == invoice.invoiceDateISO &&
                        debt.ym == invoice.ym &&
                        debt.kind in setOf("home_debt", "bill_debt") &&
                        debt.paidCents in 0L..debt.amountCents
                }
            }
        }.getOrDefault(false)
    }

    fun buildMonthlyCsv(
        ym: String,
        transactions: List<TransactionEntity>,
        orders: List<TailoringOrderEntity>
    ): String {
        val sb = StringBuilder("\uFEFF") // UTF-8 BOM for Arabic Excel
        sb.appendLine("النوع;التاريخ;البيان;الحساب;التصنيف;المبلغ (دج);ملاحظة")
        for (tx in transactions.filter { it.ym == ym }) {
            val accLabel = when (tx.accountId) {
                "personal" -> "الحساب الشخصي"
                "sewing" -> "حساب الخياطة"
                else -> "الحساب العائلي"
            }
            val typeLabel = when {
                LedgerCalculator.isInternalTransfer(tx) -> "تحويل داخلي"
                tx.isCreditPurchase -> "شراء بالدين"
                tx.type == "in" -> "وارد"
                else -> "صادر"
            }
            sb.appendLine(
                listOf(
                    typeLabel,
                    tx.dateISO,
                    tx.name,
                    accLabel,
                    tx.expenseCategory.ifBlank { tx.category },
                    MoneyFormat.formatNumberOnly(tx.amountCents),
                    tx.creditor
                ).joinToString(";") { csvEscape(it) }
            )
        }
        val monthlyOrders = orders.filter { it.dateISO.startsWith(ym) }
        if (monthlyOrders.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("طلبية خياطة;التاريخ;الزبونة;الموديل;الحالة;الإجمالي (دج);المدفوع (دج)")
            for (o in monthlyOrders) {
                sb.appendLine(
                    listOf(
                        "طلبية",
                        o.dateISO,
                        o.client,
                        o.item,
                        if (o.isCancelled) "ملغاة" else o.stage,
                        MoneyFormat.formatNumberOnly(o.totalCents),
                        MoneyFormat.formatNumberOnly(o.paidCents - o.refundedCents)
                    ).joinToString(";") { csvEscape(it) }
                )
            }
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String =
        "\"" + value.replace("\"", "\"\"") + "\""
}
