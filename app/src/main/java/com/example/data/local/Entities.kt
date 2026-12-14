package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "transactions", indices = [Index(value = ["idempotencyKey"], unique = true)])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ym: String,
    val dateISO: String,
    val accountId: String, // "family", "personal", "sewing"
    val type: String,      // "in", "out", "transfer"
    val category: String,  // "salary","shop","bill","fam","fac","srv","sav","extra","sew_in","sew_out","order_fabric_purchase","order_refund","account_transfer","debt_payment"
    val name: String,
    val amountCents: Long,
    val expenseCategory: String = "",
    val creditor: String = "",
    val transferId: Long? = null,
    val transferFromAccountId: String? = null,
    val transferToAccountId: String? = null,
    val orderId: Long? = null,
    val homeDebtId: Long? = null,
    val isCreditPurchase: Boolean = false,
    val personName: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val sewServiceId: Long? = null,
    val sewProjectId: Long? = null,
    val idempotencyKey: String? = null,
    @ColumnInfo(defaultValue = "''") val receiptUri: String = ""
)

@Entity(tableName = "creditor_debts", indices = [Index("customerId")])
data class CreditorDebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val creditor: String,
    val item: String,
    val activity: String = "أخرى",
    val amountCents: Long,
    val paidCents: Long = 0L,
    val dueDateISO: String = "",
    val dateISO: String,
    val ym: String,
    val expenseCategory: String = "",
    val photoUri: String = "",
    val kind: String = "home_debt", // "home_debt","bill_debt","rent_out","rent_in","sew_debt_in","sew_debt_out"
    val rentUnit: String = "",
    val settled: Boolean = false,
    val creditorCapCents: Long = 0L,
    val note: String = "",
    val orderId: Long? = null,
    @ColumnInfo(defaultValue = "NULL") val customerId: Long? = null
)

@Entity(tableName = "obligations")
data class ObligationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountCents: Long,
    val creditor: String = "",
    val startYM: String,
    val paidMonthsCsv: String = "", // comma separated yyyy-MM
    val isRecurringBill: Boolean = false,
    val photoUri: String = "",
    @ColumnInfo(defaultValue = "1") val dueDayOfMonth: Int = 1,
    @ColumnInfo(defaultValue = "0") val isPaused: Boolean = false,
    @ColumnInfo(defaultValue = "''") val pausedAtYM: String = "",
    @ColumnInfo(defaultValue = "''") val suspendedMonthsCsv: String = ""
)

@Entity(tableName = "fac_plans")
data class FacPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val installmentCents: Long,
    val totalMonths: Int,
    val paidMonths: Int = 0,
    val lastPaidYM: String = "",
    val planType: String = "fac" // "fac" = فاسيليتي, "srv" = خدمات
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetCents: Long,
    val savedCents: Long = 0L,
    val fromHomeCents: Long = 0L,
    val fromSewingCents: Long = 0L,
    val fromExternalCents: Long = 0L,
    val deadlineYM: String = ""
)

@Entity(tableName = "seasonal_budgets")
data class SeasonalBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "🌙",
    val targetCents: Long,
    val savedCents: Long = 0L,
    val targetYM: String
)

@Entity(tableName = "sewing_customers", indices = [Index("name"), Index("phone")])
data class SewingCustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tailoring_orders", indices = [Index("customerId")])
data class TailoringOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val client: String,
    val phone: String = "",
    val item: String,
    val stage: String = "جديدة",
    val totalCents: Long,
    val paidCents: Long = 0L,
    val refundedCents: Long = 0L,
    val materialCostCents: Long = 0L,
    val laborCents: Long = 0L,
    val adjustmentCents: Long = 0L,
    val dueDateISO: String = "",
    val fittingDateISO: String = "",
    val dateISO: String,
    val photoUri: String = "",
    val fabricsSummary: String = "",
    val suppliesSummary: String = "",
    val measurementsSummary: String = "",
    val checklistMask: Int = 0, // bitmask for 4 prep steps: قص, سرفلة, خياطة, كيّ وتغليف
    val isDone: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isHiddenFromBook: Boolean = false,
    val isCancelled: Boolean = false,
    val note: String = "",
    // Append-only timestamped production-stage events: epochMillis|stage, one per line.
    val stageHistory: String = "",
    val assignedWorker: String = "",
    @ColumnInfo(defaultValue = "''") val pieceLinesJson: String = "",
    // Snapshots of stock items consumed by this order, plus quantities actually returned on cancellation.
    @ColumnInfo(defaultValue = "''") val stockUsageData: String = "",
    @ColumnInfo(defaultValue = "''") val stockReturnData: String = "",
    @ColumnInfo(defaultValue = "NULL") val customerId: Long? = null
)

@Entity(tableName = "sew_services", indices = [Index("customerId")])
data class SewServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val client: String,
    val item: String,
    val meters: Double = 0.0,
    val ratePerMeterCents: Long = 0L,
    val priceCents: Long = 0L,
    val threadCostCents: Long = 0L,
    val suppliesCostCents: Long = 0L,
    val paidCents: Long = 0L,
    val dateISO: String,
    val ym: String,
    @ColumnInfo(defaultValue = "0") val isCancelled: Boolean = false,
    @ColumnInfo(defaultValue = "NULL") val customerId: Long? = null
)

@Entity(tableName = "sew_projects")
data class SewProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val meters: Double = 0.0,
    val fabricRateCents: Long = 0L,
    val fabricCostCents: Long = 0L,
    val suppliesCostCents: Long = 0L,
    val otherCostCents: Long = 0L,
    val salePriceCents: Long = 0L,
    val paidCents: Long = 0L,
    val status: String = "work", // "work", "ready", "sold"
    val dateISO: String,
    val ym: String
)

@Entity(tableName = "sew_materials")
data class SewMaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String = "متر",
    val qty: Double = 0.0,
    val minQty: Double = 2.0,
    val costPerUnitCents: Long = 0L,
    @ColumnInfo(defaultValue = "0") val purchaseInitialQty: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val purchaseUnitCostCents: Long = 0L,
    @ColumnInfo(defaultValue = "'legacy'") val purchaseSource: String = "legacy",
    val purchaseTransactionId: Long? = null,
    @ColumnInfo(defaultValue = "0") val purchaseEditable: Boolean = false
)

@Entity(tableName = "sewing_patterns")
data class SewingPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val uri: String,
    val mimeType: String = "application/pdf",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customer_measurements", indices = [Index("customerId")])
data class CustomerMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val garmentType: String = "عام",
    val len: String = "",
    val width: String = "",
    val shoulder: String = "",
    val chest: String = "",
    val waist: String = "",
    val hip: String = "",
    val sleeve: String = "",
    val note: String = "",
    val modelImageUris: String = "",
    @ColumnInfo(defaultValue = "NULL") val customerId: Long? = null
)

@Entity(tableName = "market_items")
data class MarketItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Double = 1.0,
    val unit: String = "حبة",
    val unitPriceCents: Long = 0L,
    val isDone: Boolean = false,
    val category: String = "مواد غذائية",
    val imageUri: String = "",
    val categoryKey: String = "",
    @ColumnInfo(defaultValue = "''") val dateISO: String = ""
)

@Entity(tableName = "price_checks")
data class PriceCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val product: String,
    val store: String,
    val unitPriceCents: Long,
    val dateISO: String
)

@Entity(tableName = "warranties")
data class WarrantyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val store: String = "",
    val category: String = "أجهزة منزلية",
    val purchaseDateISO: String,
    val expiryDateISO: String,
    val priceCents: Long = 0L,
    val photoUri: String = "",
    val note: String = ""
)

@Entity(tableName = "month_records")
data class MonthRecordEntity(
    @PrimaryKey val ym: String,
    val salary1Cents: Long = 0L,
    val salary2Cents: Long = 0L,
    val carryoverInCents: Long? = null,
    val isClosed: Boolean = false,
    val closedAt: String = "",
    val savedToGoalCents: Long = 0L,
    val carriedForwardCents: Long = 0L,
    @ColumnInfo(defaultValue = "0") val mainAccountMerged: Boolean = false
)


@Entity(tableName = "budget_envelope_balances")
data class BudgetEnvelopeBalanceEntity(
    @PrimaryKey val envelopeId: Long,
    val balanceCents: Long = 0L
)

@Entity(tableName = "budget_envelope_movements", indices = [Index("envelopeId"), Index("relatedEnvelopeId")])
data class BudgetEnvelopeMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val envelopeId: Long,
    val relatedEnvelopeId: Long? = null,
    val kind: String,
    val amountCents: Long,
    val dateISO: String,
    val note: String = "",
    val transactionId: Long? = null
)

// A supplier invoice groups multiple independently payable debt lines.
// Legacy creditor_debts remain untouched; invoiceId is represented by the
// invoice-item relation so old debt records require no schema rewrite.
@Entity(tableName = "creditor_invoices")
data class CreditorInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val creditor: String,
    val invoiceDateISO: String,
    val ym: String,
    val totalCents: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "creditor_invoice_items",
    indices = [Index("invoiceId"), Index(value = ["debtId"], unique = true)]
)
data class CreditorInvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val debtId: Long,
    val itemName: String,
    val quantity: Double,
    val unitPriceCents: Long,
    val totalCents: Long
)
