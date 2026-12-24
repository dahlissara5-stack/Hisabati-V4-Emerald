package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        CreditorDebtEntity::class,
        ObligationEntity::class,
        FacPlanEntity::class,
        SavingsGoalEntity::class,
        SeasonalBudgetEntity::class,
        SewingCustomerEntity::class,
        TailoringOrderEntity::class,
        SewServiceEntity::class,
        SewProjectEntity::class,
        SewMaterialEntity::class,
        CustomerMeasurementEntity::class,
        MarketItemEntity::class,
        PriceCheckEntity::class,
        WarrantyEntity::class,
        MonthRecordEntity::class,
        BudgetEnvelopeBalanceEntity::class,
        BudgetEnvelopeMovementEntity::class,
        SewingPatternEntity::class,
        CreditorInvoiceEntity::class,
        CreditorInvoiceItemEntity::class
    ],
    version = 29,
    exportSchema = false
)
abstract class SandooqiDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun creditorDebtDao(): CreditorDebtDao
    abstract fun obligationDao(): ObligationDao
    abstract fun facPlanDao(): FacPlanDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun seasonalBudgetDao(): SeasonalBudgetDao
    abstract fun sewingCustomerDao(): SewingCustomerDao
    abstract fun tailoringOrderDao(): TailoringOrderDao
    abstract fun sewServiceDao(): SewServiceDao
    abstract fun sewProjectDao(): SewProjectDao
    abstract fun sewMaterialDao(): SewMaterialDao
    abstract fun customerMeasurementDao(): CustomerMeasurementDao
    abstract fun marketItemDao(): MarketItemDao
    abstract fun priceCheckDao(): PriceCheckDao
    abstract fun warrantyDao(): WarrantyDao
    abstract fun monthRecordDao(): MonthRecordDao
    abstract fun budgetEnvelopeDao(): BudgetEnvelopeDao
    abstract fun sewingPatternDao(): SewingPatternDao
    abstract fun creditorInvoiceDao(): CreditorInvoiceDao
    abstract fun creditorInvoiceItemDao(): CreditorInvoiceItemDao

    companion object {
        @Volatile
        private var INSTANCE: SandooqiDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE fac_plans ADD COLUMN planType TEXT NOT NULL DEFAULT 'fac'")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add a garment label while preserving every previously saved measurement.
                db.execSQL("ALTER TABLE customer_measurements ADD COLUMN garmentType TEXT NOT NULL DEFAULT 'عام'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE market_items ADD COLUMN imageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE market_items ADD COLUMN categoryKey TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Link sewing ledger movements to their source records without rewriting history.
                db.execSQL("ALTER TABLE transactions ADD COLUMN sewServiceId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN sewProjectId INTEGER")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS budget_envelope_balances (envelopeId INTEGER NOT NULL PRIMARY KEY, balanceCents INTEGER NOT NULL DEFAULT 0)")
                db.execSQL("CREATE TABLE IF NOT EXISTS budget_envelope_movements (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, envelopeId INTEGER NOT NULL, relatedEnvelopeId INTEGER, kind TEXT NOT NULL, amountCents INTEGER NOT NULL, dateISO TEXT NOT NULL, note TEXT NOT NULL DEFAULT '', transactionId INTEGER)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_envelope_movements_envelopeId ON budget_envelope_movements(envelopeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_budget_envelope_movements_relatedEnvelopeId ON budget_envelope_movements(relatedEnvelopeId)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add kitchen width without affecting existing customer measurements.
                db.execSQL("ALTER TABLE customer_measurements ADD COLUMN width TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Store one or more model-photo URIs for each measurement set.
                db.execSQL("ALTER TABLE customer_measurements ADD COLUMN modelImageUris TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve all existing orders; history starts when the next stage transition is recorded.
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN stageHistory TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Optional worker assignment; existing orders remain unassigned.
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN assignedWorker TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS sewing_patterns (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, uri TEXT NOT NULL, mimeType TEXT NOT NULL, addedAt INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Legacy transactions retain NULL keys; new keyed requests are protected from duplicates.
                db.execSQL("ALTER TABLE transactions ADD COLUMN idempotencyKey TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_idempotencyKey ON transactions(idempotencyKey)")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Mark months closed after the family/personal merge so legacy personal
                // balances are carried forward exactly once, without rewriting transactions.
                db.execSQL("ALTER TABLE month_records ADD COLUMN mainAccountMerged INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add a day-of-month due date while preserving all existing obligations.
                db.execSQL("ALTER TABLE obligations ADD COLUMN dueDayOfMonth INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE obligations ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE obligations ADD COLUMN pausedAtYM TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE obligations ADD COLUMN suspendedMonthsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                fun hasColumn(table: String, column: String): Boolean {
                    db.query("PRAGMA table_info($table)").use { cursor ->
                        val nameIndex = cursor.getColumnIndex("name")
                        while (cursor.moveToNext()) {
                            if (nameIndex >= 0 && cursor.getString(nameIndex) == column) return true
                        }
                    }
                    return false
                }

                // Add the daily-list date without dropping or rewriting any market item.
                if (!hasColumn("market_items", "dateISO")) {
                    db.execSQL("ALTER TABLE market_items ADD COLUMN dateISO TEXT NOT NULL DEFAULT ''")
                }
                db.execSQL("UPDATE market_items SET dateISO = date('now', 'localtime') WHERE dateISO = ''")

                // Keep schema compatibility with installations that already contain these fields.
                if (!hasColumn("obligations", "dueDayOfMonth")) {
                    db.execSQL("ALTER TABLE obligations ADD COLUMN dueDayOfMonth INTEGER NOT NULL DEFAULT 1")
                }
                if (!hasColumn("obligations", "isPaused")) {
                    db.execSQL("ALTER TABLE obligations ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                }
                if (!hasColumn("obligations", "pausedAtYM")) {
                    db.execSQL("ALTER TABLE obligations ADD COLUMN pausedAtYM TEXT NOT NULL DEFAULT ''")
                }
                if (!hasColumn("obligations", "suspendedMonthsCsv")) {
                    db.execSQL("ALTER TABLE obligations ADD COLUMN suspendedMonthsCsv TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                var hasColumn = false
                db.query("PRAGMA table_info(month_records)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0 && cursor.getString(nameIndex) == "mainAccountMerged") {
                            hasColumn = true
                            break
                        }
                    }
                }
                if (!hasColumn) {
                    db.execSQL("ALTER TABLE month_records ADD COLUMN mainAccountMerged INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add invoice containers and line metadata without altering any legacy debt rows.
                db.execSQL("CREATE TABLE IF NOT EXISTS creditor_invoices (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, creditor TEXT NOT NULL, invoiceDateISO TEXT NOT NULL, ym TEXT NOT NULL, totalCents INTEGER NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS creditor_invoice_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, invoiceId INTEGER NOT NULL, debtId INTEGER NOT NULL, itemName TEXT NOT NULL, quantity REAL NOT NULL, unitPriceCents INTEGER NOT NULL, totalCents INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_creditor_invoice_items_invoiceId ON creditor_invoice_items(invoiceId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_creditor_invoice_items_debtId ON creditor_invoice_items(debtId)")
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Persist receipt-photo references on expense transactions; existing rows remain blank.
                db.execSQL("ALTER TABLE transactions ADD COLUMN receiptUri TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Store optional piece-priced work lines; legacy orders remain unchanged.
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN pieceLinesJson TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve existing sewing services and their ledger movements; add an operational cancellation flag.
                db.execSQL("ALTER TABLE sew_services ADD COLUMN isCancelled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add optional stock-usage and actual-return snapshots without rewriting existing orders.
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN stockUsageData TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN stockReturnData TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Purchase provenance is optional; legacy stock remains explicitly non-editable.
                db.execSQL("ALTER TABLE sew_materials ADD COLUMN purchaseInitialQty REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sew_materials ADD COLUMN purchaseUnitCostCents INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sew_materials ADD COLUMN purchaseSource TEXT NOT NULL DEFAULT 'legacy'")
                db.execSQL("ALTER TABLE sew_materials ADD COLUMN purchaseTransactionId INTEGER")
                db.execSQL("ALTER TABLE sew_materials ADD COLUMN purchaseEditable INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Link an unpaid delivery balance to its exact tailoring order.
                db.execSQL("ALTER TABLE creditor_debts ADD COLUMN orderId INTEGER")
            }
        }

        private val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Create a durable customer directory without guessing links from legacy names.
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS sewing_customers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL, notes TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sewing_customers_name ON sewing_customers(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sewing_customers_phone ON sewing_customers(phone)")
            }
        }

        internal val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Optional links preserve legacy records; no name-based auto-linking is performed.
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN customerId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE sew_services ADD COLUMN customerId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE customer_measurements ADD COLUMN customerId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE creditor_debts ADD COLUMN customerId INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tailoring_orders_customerId ON tailoring_orders(customerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sew_services_customerId ON sew_services(customerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_customer_measurements_customerId ON customer_measurements(customerId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_creditor_debts_customerId ON creditor_debts(customerId)")
            }
        }

        private val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Hide archived orders from the main notebook without deleting orders or financial history.
                db.execSQL("ALTER TABLE tailoring_orders ADD COLUMN isHiddenFromBook INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): SandooqiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): SandooqiDatabase {
            return Room.databaseBuilder(
                appContext,
                SandooqiDatabase::class.java,
                "sandooqi_local.db"
            ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29).addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(Dispatchers.IO).launch {
                        val instance = getInstance(appContext)
                        val ym = DateUtils.currentYM()
                        instance.monthRecordDao().upsert(
                            MonthRecordEntity(
                                ym = ym,
                                salary1Cents = 120_000_00L,
                                salary2Cents = 30_000_00L
                            )
                        )
                        instance.savingsGoalDao().insert(
                            SavingsGoalEntity(
                                name = "حصّالة الطوارئ والعيد",
                                targetCents = 50_000_00L,
                                savedCents = 0L
                            )
                        )
                    }
                }
            }).build()
        }
    }
}
