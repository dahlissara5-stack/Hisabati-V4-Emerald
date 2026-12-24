package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE transferId = :transferId")
    suspend fun countByTransferId(transferId: Long): Int

    @Query("SELECT * FROM transactions ORDER BY dateISO DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions")
    suspend fun getAll(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(item: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM transactions WHERE orderId = :orderId")
    suspend fun countLinkedTransactions(orderId: Long): Int

    @Query("SELECT * FROM transactions WHERE sewServiceId = :serviceId ORDER BY id ASC")
    suspend fun getLinkedTransactionsForSewService(serviceId: Long): List<TransactionEntity>

    @Query("DELETE FROM transactions WHERE orderId = :orderId")
    suspend fun deleteByOrderId(orderId: Long): Int

    @Query("DELETE FROM transactions WHERE transferId = :transferId")
    suspend fun deleteByTransferId(transferId: Long)

    @Query("DELETE FROM transactions WHERE ym = :ym AND accountId = 'family'")
    suspend fun clearFamilyMonth(ym: String)

    @Query("DELETE FROM transactions WHERE accountId = 'sewing' OR transferFromAccountId = 'sewing' OR transferToAccountId = 'sewing'")
    suspend fun clearSewingAccount()

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface CreditorDebtDao {
    @Query("SELECT * FROM creditor_debts ORDER BY settled ASC, dateISO DESC, id DESC")
    fun observeAll(): Flow<List<CreditorDebtEntity>>

    @Query("SELECT * FROM creditor_debts")
    suspend fun getAll(): List<CreditorDebtEntity>

    @Query("SELECT * FROM creditor_debts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CreditorDebtEntity?

    @Query("SELECT * FROM creditor_debts WHERE orderId = :orderId LIMIT 1")
    suspend fun getByOrderId(orderId: Long): CreditorDebtEntity?

    @Query("SELECT * FROM creditor_debts WHERE customerId = :customerId ORDER BY dateISO DESC, id DESC")
    suspend fun getByCustomerId(customerId: Long): List<CreditorDebtEntity>

    @Query("SELECT COUNT(*) FROM creditor_debts WHERE orderId = :orderId")
    suspend fun countByOrderId(orderId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CreditorDebtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CreditorDebtEntity>)

    @Update
    suspend fun update(item: CreditorDebtEntity)

    @Query("DELETE FROM creditor_debts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM creditor_debts WHERE creditor = :creditor AND kind IN ('home_debt','bill_debt')")
    suspend fun deleteCreditorDebts(creditor: String)

    @Query("DELETE FROM creditor_debts WHERE kind IN ('home_debt','bill_debt','rent_in','rent_out')")
    suspend fun clearHomeAndBillDebts()

    @Query("DELETE FROM creditor_debts WHERE kind IN ('sew_debt_in','sew_debt_out')")
    suspend fun clearSewingDebts()

    @Query("DELETE FROM creditor_debts")
    suspend fun clearAll()
}

@Dao
interface ObligationDao {
    @Query("SELECT * FROM obligations")
    suspend fun getAll(): List<ObligationEntity>
    @Query("SELECT * FROM obligations ORDER BY id DESC")
    fun observeAll(): Flow<List<ObligationEntity>>

    @Query("SELECT * FROM obligations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ObligationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ObligationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ObligationEntity>)

    @Update
    suspend fun update(item: ObligationEntity)

    @Query("DELETE FROM obligations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM obligations")
    suspend fun clearAll()
}

@Dao
interface FacPlanDao {
    @Query("SELECT * FROM fac_plans")
    suspend fun getAll(): List<FacPlanEntity>
    @Query("SELECT * FROM fac_plans ORDER BY id DESC")
    fun observeAll(): Flow<List<FacPlanEntity>>

    @Query("SELECT * FROM fac_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FacPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FacPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FacPlanEntity>)

    @Update
    suspend fun update(item: FacPlanEntity)

    @Query("DELETE FROM fac_plans WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM fac_plans")
    suspend fun clearAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals")
    suspend fun getAll(): List<SavingsGoalEntity>
    @Query("SELECT * FROM savings_goals ORDER BY id ASC")
    fun observeAll(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SavingsGoalEntity>)

    @Update
    suspend fun update(item: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun clearAll()
}

@Dao
interface SeasonalBudgetDao {
    @Query("SELECT * FROM seasonal_budgets")
    suspend fun getAll(): List<SeasonalBudgetEntity>
    @Query("SELECT * FROM seasonal_budgets ORDER BY targetYM ASC, id DESC")
    fun observeAll(): Flow<List<SeasonalBudgetEntity>>

    @Query("SELECT * FROM seasonal_budgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SeasonalBudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SeasonalBudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SeasonalBudgetEntity>)

    @Update
    suspend fun update(item: SeasonalBudgetEntity)

    @Query("DELETE FROM seasonal_budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM seasonal_budgets")
    suspend fun clearAll()
}

@Dao
interface SewingCustomerDao {
    @Query("SELECT * FROM sewing_customers")
    suspend fun getAll(): List<SewingCustomerEntity>
    @Query("SELECT * FROM sewing_customers ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAll(): Flow<List<SewingCustomerEntity>>

    @Query("SELECT * FROM sewing_customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SewingCustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: SewingCustomerEntity): Long

    @Update
    suspend fun update(item: SewingCustomerEntity)

    @Query("DELETE FROM sewing_customers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<SewingCustomerEntity>)

    @Query("DELETE FROM sewing_customers")
    suspend fun clearAll()
}

@Dao
interface TailoringOrderDao {
    @Query("SELECT * FROM tailoring_orders ORDER BY isCancelled ASC, isDone ASC, id DESC")
    fun observeAll(): Flow<List<TailoringOrderEntity>>

    @Query("SELECT * FROM tailoring_orders")
    suspend fun getAll(): List<TailoringOrderEntity>

    @Query("SELECT * FROM tailoring_orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TailoringOrderEntity?

    @Query("SELECT * FROM tailoring_orders WHERE customerId = :customerId ORDER BY dateISO DESC, id DESC")
    suspend fun getByCustomerId(customerId: Long): List<TailoringOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TailoringOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TailoringOrderEntity>)

    @Update
    suspend fun update(item: TailoringOrderEntity)

    @Query("DELETE FROM tailoring_orders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tailoring_orders")
    suspend fun clearAll()
}

@Dao
interface SewServiceDao {
    @Query("SELECT * FROM sew_services ORDER BY dateISO DESC, id DESC")
    fun observeAll(): Flow<List<SewServiceEntity>>

    @Query("SELECT * FROM sew_services")
    suspend fun getAll(): List<SewServiceEntity>

    @Query("SELECT * FROM sew_services WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SewServiceEntity?

    @Query("SELECT * FROM sew_services WHERE customerId = :customerId ORDER BY dateISO DESC, id DESC")
    suspend fun getByCustomerId(customerId: Long): List<SewServiceEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE sewServiceId IS NULL AND dateISO = :dateISO AND ym = :ym AND (name = :incomeName OR name = :expenseName)")
    suspend fun countLegacyLinkedTransactions(dateISO: String, ym: String, incomeName: String, expenseName: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE sewServiceId = :serviceId")
    suspend fun countLinkedTransactions(serviceId: Long): Int


    @Query("DELETE FROM transactions WHERE sewServiceId = :serviceId")
    suspend fun deleteLinkedTransactions(serviceId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SewServiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SewServiceEntity>)

    @Update
    suspend fun update(item: SewServiceEntity)

    @Query("DELETE FROM sew_services WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sew_services")
    suspend fun clearAll()
}

@Dao
interface SewProjectDao {
    @Query("SELECT * FROM sew_projects")
    suspend fun getAll(): List<SewProjectEntity>
    @Query("SELECT * FROM sew_projects ORDER BY dateISO DESC, id DESC")
    fun observeAll(): Flow<List<SewProjectEntity>>
    @Query("SELECT * FROM sew_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SewProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SewProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SewProjectEntity>)

    @Update
    suspend fun update(item: SewProjectEntity)

    @Query("SELECT COUNT(*) FROM transactions WHERE sewProjectId IS NULL AND ((dateISO = :dateISO AND ym = :ym AND (name = :costName OR name = :saleName)) OR name = :paymentName)")
    suspend fun countLegacyLinkedTransactions(dateISO: String, ym: String, costName: String, saleName: String, paymentName: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE sewProjectId = :projectId")
    suspend fun countLinkedTransactions(projectId: Long): Int

    @Query("DELETE FROM transactions WHERE sewProjectId = :projectId")
    suspend fun deleteLinkedTransactions(projectId: Long): Int

    @Query("DELETE FROM sew_projects WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sew_projects")
    suspend fun clearAll()
}

@Dao
interface SewMaterialDao {
    @Query("SELECT * FROM sew_materials")
    suspend fun getAll(): List<SewMaterialEntity>
    @Query("SELECT * FROM sew_materials ORDER BY id DESC")
    fun observeAll(): Flow<List<SewMaterialEntity>>

    @Query("SELECT * FROM sew_materials WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SewMaterialEntity?

    @Query("UPDATE sew_materials SET qty = qty + :delta WHERE id = :id AND qty + :delta >= 0")
    suspend fun changeQuantity(id: Long, delta: Double): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SewMaterialEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SewMaterialEntity>)

    @Update
    suspend fun update(item: SewMaterialEntity)

    @Query("DELETE FROM sew_materials WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sew_materials")
    suspend fun clearAll()
}

@Dao
interface SewingPatternDao {
    @Query("SELECT * FROM sewing_patterns")
    suspend fun getAll(): List<SewingPatternEntity>
    @Query("SELECT * FROM sewing_patterns ORDER BY addedAt DESC, id DESC")
    fun observeAll(): Flow<List<SewingPatternEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SewingPatternEntity): Long

    @Query("DELETE FROM sewing_patterns WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sewing_patterns")
    suspend fun clearAll()
}

@Dao
interface CustomerMeasurementDao {
    @Query("SELECT * FROM customer_measurements ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomerMeasurementEntity>>

    @Query("SELECT * FROM customer_measurements")
    suspend fun getAll(): List<CustomerMeasurementEntity>

    @Query("SELECT * FROM customer_measurements WHERE customerId = :customerId ORDER BY garmentType ASC, id DESC")
    suspend fun getByCustomerId(customerId: Long): List<CustomerMeasurementEntity>

    @Query("SELECT * FROM customer_measurements WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomerMeasurementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CustomerMeasurementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CustomerMeasurementEntity>)

    @Update
    suspend fun update(item: CustomerMeasurementEntity)

    @Query("DELETE FROM customer_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM customer_measurements")
    suspend fun clearAll()
}

@Dao
interface MarketItemDao {
    @Query("SELECT * FROM market_items")
    suspend fun getAll(): List<MarketItemEntity>
    @Query("SELECT * FROM market_items ORDER BY isDone ASC, id DESC")
    fun observeAll(): Flow<List<MarketItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MarketItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MarketItemEntity>)

    @Update
    suspend fun update(item: MarketItemEntity)

    @Query("UPDATE market_items SET dateISO = :dateISO WHERE dateISO = ''")
    suspend fun assignUndatedItemsToDate(dateISO: String)

    @Query("DELETE FROM market_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM market_items WHERE isDone = 1")
    suspend fun clearDone()

    @Query("DELETE FROM market_items")
    suspend fun clearAll()
}

@Dao
interface PriceCheckDao {
    @Query("SELECT * FROM price_checks")
    suspend fun getAll(): List<PriceCheckEntity>
    @Query("SELECT * FROM price_checks ORDER BY dateISO DESC, id DESC")
    fun observeAll(): Flow<List<PriceCheckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PriceCheckEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PriceCheckEntity>)

    @Query("DELETE FROM price_checks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM price_checks")
    suspend fun clearAll()
}

@Dao
interface WarrantyDao {
    @Query("SELECT * FROM warranties")
    suspend fun getAll(): List<WarrantyEntity>
    @Query("SELECT * FROM warranties ORDER BY expiryDateISO ASC, id DESC")
    fun observeAll(): Flow<List<WarrantyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WarrantyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WarrantyEntity>)

    @Query("DELETE FROM warranties WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM warranties")
    suspend fun clearAll()
}

@Dao
interface MonthRecordDao {
    @Query("SELECT * FROM month_records ORDER BY ym DESC")
    fun observeAll(): Flow<List<MonthRecordEntity>>

    @Query("SELECT * FROM month_records")
    suspend fun getAll(): List<MonthRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MonthRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MonthRecordEntity>)

    @Query("SELECT * FROM month_records WHERE ym = :ym LIMIT 1")
    suspend fun getByYm(ym: String): MonthRecordEntity?

    @Query("DELETE FROM month_records")
    suspend fun clearAll()
}


@Dao
interface BudgetEnvelopeDao {
    @Query("SELECT * FROM budget_envelope_movements ORDER BY id ASC")
    suspend fun getAllMovements(): List<BudgetEnvelopeMovementEntity>
    @Query("SELECT COUNT(*) FROM budget_envelope_movements WHERE transactionId = :transactionId")
    suspend fun countMovementsForTransaction(transactionId: Long): Int

    @Query("SELECT * FROM budget_envelope_balances")
    fun observeBalances(): Flow<List<BudgetEnvelopeBalanceEntity>>

    @Query("SELECT * FROM budget_envelope_balances")
    suspend fun getAllBalances(): List<BudgetEnvelopeBalanceEntity>

    @Query("SELECT * FROM budget_envelope_balances WHERE envelopeId = :envelopeId LIMIT 1")
    suspend fun getBalance(envelopeId: Long): BudgetEnvelopeBalanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putBalance(item: BudgetEnvelopeBalanceEntity)

    @Query("DELETE FROM budget_envelope_balances WHERE envelopeId = :envelopeId")
    suspend fun deleteBalance(envelopeId: Long)

    @Query("UPDATE budget_envelope_balances SET balanceCents = balanceCents + :delta WHERE envelopeId = :envelopeId AND balanceCents + :delta >= 0")
    suspend fun changeBalance(envelopeId: Long, delta: Long): Int

    @Query("SELECT * FROM budget_envelope_movements WHERE envelopeId = :envelopeId OR relatedEnvelopeId = :envelopeId ORDER BY id DESC")
    fun observeMovements(envelopeId: Long): Flow<List<BudgetEnvelopeMovementEntity>>

    @Insert
    suspend fun insertMovement(item: BudgetEnvelopeMovementEntity): Long

    @Query("SELECT * FROM budget_envelope_movements ORDER BY id ASC")
    fun observeAllMovements(): Flow<List<BudgetEnvelopeMovementEntity>>

    @Query("DELETE FROM budget_envelope_balances")
    suspend fun clearAllBalances()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBalances(items: List<BudgetEnvelopeBalanceEntity>)

    @Query("DELETE FROM budget_envelope_movements")
    suspend fun clearAllMovements()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMovements(items: List<BudgetEnvelopeMovementEntity>)
}

@Dao
interface CreditorInvoiceDao {
    @Query("SELECT * FROM creditor_invoices ORDER BY invoiceDateISO DESC, id DESC")
    fun observeAll(): Flow<List<CreditorInvoiceEntity>>

    @Query("SELECT * FROM creditor_invoices ORDER BY invoiceDateISO DESC, id DESC")
    suspend fun getAll(): List<CreditorInvoiceEntity>

    @Query("SELECT * FROM creditor_invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CreditorInvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(invoice: CreditorInvoiceEntity): Long

    @Update
    suspend fun update(invoice: CreditorInvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(invoices: List<CreditorInvoiceEntity>)

    @Query("DELETE FROM creditor_invoices WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM creditor_invoices")
    suspend fun clearAll()
}

@Dao
interface CreditorInvoiceItemDao {
    @Query("SELECT * FROM creditor_invoice_items WHERE invoiceId = :invoiceId ORDER BY id ASC")
    fun observeForInvoice(invoiceId: Long): Flow<List<CreditorInvoiceItemEntity>>

    @Query("SELECT * FROM creditor_invoice_items ORDER BY id ASC")
    fun observeAll(): Flow<List<CreditorInvoiceItemEntity>>

    @Query("SELECT * FROM creditor_invoice_items WHERE invoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getForInvoice(invoiceId: Long): List<CreditorInvoiceItemEntity>

    @Query("SELECT * FROM creditor_invoice_items WHERE debtId = :debtId LIMIT 1")
    suspend fun getByDebtId(debtId: Long): CreditorInvoiceItemEntity?

    @Update
    suspend fun update(item: CreditorInvoiceItemEntity)

    @Query("SELECT * FROM creditor_invoice_items ORDER BY id ASC")
    suspend fun getAll(): List<CreditorInvoiceItemEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<CreditorInvoiceItemEntity>)

    @Query("DELETE FROM creditor_invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteForInvoice(invoiceId: Long)

    @Query("DELETE FROM creditor_invoice_items WHERE debtId = :debtId")
    suspend fun deleteByDebtId(debtId: Long)

    @Query("DELETE FROM creditor_invoice_items")
    suspend fun clearAll()
}
