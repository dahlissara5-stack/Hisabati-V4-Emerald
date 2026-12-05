package com.example.data.backup

import com.example.data.local.*
import com.example.domain.LedgerCalculator
import com.example.domain.MoneyFormat
import com.example.domain.SewingMachine
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = false)
data class SewingMachineImageBackup(
    val machineId: Long,
    val accessoryId: Long? = null,
    val mimeType: String = "image/jpeg",
    val contentBase64: String
)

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
    /** Operational machine data is restored independently from optional app preferences. */
    val sewingMachines: List<SewingMachine>? = null,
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
    val sewingMachineImages: List<SewingMachineImageBackup> = emptyList()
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
            if (parsed.app != "Sandooqi" || parsed.version !in 2..6) return null
            parsed
        } catch (_: Exception) {
            null
        }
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
