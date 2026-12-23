package com.example.data.backup

import android.content.Context
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.SandooqiDatabase
import com.example.data.local.SandooqiPreferences
import com.example.domain.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Builds the same complete v10 backup used by the manual export, without depending on
 * a ViewModel or a subscribed Compose screen. Room rows are captured in one transaction;
 * potentially large pattern files are read after the database transaction has completed.
 */
object AutomaticBackupSnapshotExporter {
    suspend fun export(context: Context): String = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val database = SandooqiDatabase.getInstance(appContext)
        val settings = SandooqiPreferences(appContext).settingsFlow.first()

        val (baseBundle, patterns) = database.withTransaction {
            val patternRows = database.sewingPatternDao().getAll()
            val bundle = SandooqiBackupBundle(
                version = 10,
                exportedAt = DateUtils.todayISO(),
                settings = settings,
                transactions = database.transactionDao().getAll(),
                debts = database.creditorDebtDao().getAll(),
                obligations = database.obligationDao().getAll(),
                facPlans = database.facPlanDao().getAll(),
                goals = database.savingsGoalDao().getAll(),
                seasonalBudgets = database.seasonalBudgetDao().getAll(),
                orders = database.tailoringOrderDao().getAll(),
                sewServices = database.sewServiceDao().getAll(),
                sewProjects = database.sewProjectDao().getAll(),
                sewMaterials = database.sewMaterialDao().getAll(),
                measurements = database.customerMeasurementDao().getAll(),
                marketItems = database.marketItemDao().getAll(),
                priceChecks = database.priceCheckDao().getAll(),
                warranties = database.warrantyDao().getAll(),
                monthRecords = database.monthRecordDao().getAll(),
                budgetEnvelopeBalances = database.budgetEnvelopeDao().getAllBalances(),
                budgetEnvelopeMovements = database.budgetEnvelopeDao().getAllMovements(),
                creditorInvoices = database.creditorInvoiceDao().getAll(),
                creditorInvoiceItems = database.creditorInvoiceItemDao().getAll(),
                sewingCustomers = database.sewingCustomerDao().getAll()
            )
            bundle to patternRows
        }

        var totalPatternBytes = 0L
        val patternBackups = patterns.map { pattern ->
            val source = File(pattern.uri)
            require(source.isFile && source.canRead()) {
                "تعذر قراءة ملف الباترون: ${pattern.name}"
            }
            val bytes = source.readBytes()
            require(bytes.isNotEmpty() && bytes.size <= 20 * 1024 * 1024) {
                "حجم ملف الباترون غير صالح: ${pattern.name}"
            }
            totalPatternBytes += bytes.size
            require(totalPatternBytes <= 80L * 1024L * 1024L) {
                "إجمالي ملفات الباترونات يتجاوز الحد المسموح للنسخة الاحتياطية"
            }
            SewingPatternBackup(
                name = pattern.name,
                mimeType = pattern.mimeType,
                addedAt = pattern.addedAt,
                contentBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            )
        }
        BackupManager.encodeJson(baseBundle.copy(sewingPatterns = patternBackups))
    }
}
