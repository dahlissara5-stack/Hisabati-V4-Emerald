package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.SandooqiDatabase
import com.example.data.local.SandooqiPreferences
import com.example.domain.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/**
 * Builds the same complete v10 backup used by the manual export, without depending on
 * a ViewModel or a subscribed Compose screen. Room rows are captured in one transaction;
 * potentially large pattern files are read after the database transaction has completed.
 */
object AutomaticBackupSnapshotExporter {
    private const val MAX_SINGLE_PATTERN_BYTES = 20L * 1024L * 1024L
    private const val MAX_TOTAL_PATTERN_BYTES = 80L * 1024L * 1024L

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
            val bytes = appContext.openPatternStream(pattern.uri).use { input ->
                input.readBoundedBytes(MAX_SINGLE_PATTERN_BYTES, pattern.name)
            }
            require(bytes.isNotEmpty()) { "ملف الباترون فارغ: ${pattern.name}" }
            totalPatternBytes += bytes.size
            require(totalPatternBytes <= MAX_TOTAL_PATTERN_BYTES) {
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

    private fun Context.openPatternStream(rawUri: String): InputStream {
        require(rawUri.isNotBlank()) { "مسار ملف الباترون فارغ" }
        val parsed = Uri.parse(rawUri)
        return when (parsed.scheme?.lowercase()) {
            "content", "file" -> contentResolver.openInputStream(parsed)
                ?: error("تعذر فتح ملف الباترون: $rawUri")
            null, "" -> File(rawUri).takeIf { it.isFile && it.canRead() }?.inputStream()
                ?: error("تعذر قراءة ملف الباترون: $rawUri")
            else -> error("نوع مسار الباترون غير مدعوم: ${parsed.scheme}")
        }
    }

    private fun InputStream.readBoundedBytes(limit: Long, patternName: String): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "حجم ملف الباترون يتجاوز الحد المسموح: $patternName" }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}
