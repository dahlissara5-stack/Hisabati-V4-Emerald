package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.CreditorDebtEntity
import com.example.data.local.SandooqiDatabase
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object RentDueReminderScheduler {
    private const val CHANNEL_ID = "rent_due_reminders"

    fun schedule(context: Context, debtId: Long, dueDateISO: String) {
        if (debtId <= 0L || dueDateISO.isBlank()) return
        val dueAt = runCatching {
            LocalDate.parse(dueDateISO).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull() ?: return
        val delay = (dueAt - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<RentDueReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(RentDueReminderWorker.KEY_DEBT_ID to debtId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "rent-due-reminder-$debtId", ExistingWorkPolicy.REPLACE, request
        )
    }

    fun scheduleAll(context: Context, debts: List<CreditorDebtEntity>) {
        debts.asSequence()
            .filter { it.kind == "rent_in" || it.kind == "rent_out" }
            .filter { !it.settled && it.amountCents > it.paidCents && it.dueDateISO.isNotBlank() && it.dueDateISO > LocalDate.now().toString() }
            .forEach { schedule(context, it.id, it.dueDateISO) }
    }

    internal fun showDueNotification(context: Context, debt: CreditorDebtEntity) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "تذكيرات الكراء", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val incoming = debt.kind == "rent_in"
        val unit = debt.rentUnit.ifBlank { debt.item }
        val title = if (incoming) "موعد تحصيل الكراء" else "موعد تسديد الكراء"
        val message = "\${debt.creditor} • $unit • \${MoneyFormat.formatDzd((debt.amountCents - debt.paidCents).coerceAtLeast(0L), false)}"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(debt.id.toInt(), notification)
    }
}

class RentDueReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(KEY_DEBT_ID, -1L)
        if (id <= 0L) return Result.failure()
        val debt = SandooqiDatabase.getInstance(applicationContext).creditorDebtDao().getById(id)
            ?: return Result.success()
        if (debt.kind != "rent_in" && debt.kind != "rent_out") return Result.success()
        if (debt.settled || debt.amountCents <= debt.paidCents) return Result.success()
        if (debt.dueDateISO.isNotBlank() && debt.dueDateISO <= LocalDate.now().toString()) {
            RentDueReminderScheduler.showDueNotification(applicationContext, debt)
        }
        return Result.success()
    }

    companion object {
        const val KEY_DEBT_ID = "rent_debt_id"
    }
}
