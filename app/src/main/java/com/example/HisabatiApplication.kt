package com.example

import android.app.Application
import androidx.room.InvalidationTracker
import com.example.data.backup.AutomaticBackupScheduler
import com.example.data.local.SandooqiDatabase
import com.example.data.local.SandooqiPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HisabatiApplication : Application() {
    private val backupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val database = SandooqiDatabase.getInstance(this)
        database.invalidationTracker.addObserver(object : InvalidationTracker.Observer(*BACKUP_TABLES) {
            override fun onInvalidated(tables: Set<String>) {
                backupScope.launch {
                    if (SandooqiPreferences(this@HisabatiApplication)
                            .isAutomaticDriveBackupEnabled()
                    ) {
                        AutomaticBackupScheduler.schedule(this@HisabatiApplication)
                    }
                }
            }
        })
    }

    companion object {
        private val BACKUP_TABLES = arrayOf(
            "transactions", "creditor_debts", "obligations", "fac_plans",
            "savings_goals", "seasonal_budgets", "sewing_customers",
            "tailoring_orders", "sew_services", "sew_projects", "sew_materials",
            "sewing_patterns", "customer_measurements", "market_items",
            "price_checks", "warranties", "month_records",
            "budget_envelope_balances", "budget_envelope_movements",
            "creditor_invoices", "creditor_invoice_items"
        )
    }
}
