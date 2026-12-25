package com.example.data.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.io.File
import java.io.FileOutputStream
import android.system.Os
import java.util.concurrent.TimeUnit

object AutomaticDriveBackup {
    const val AUTO_BACKUP_NAME = "Hisabati_V4_Backup_Auto.json"
    private const val PREFS = "hisabati_auto_backup"
    private const val WORK_NAME = "hisabati_google_drive_auto_backup"
    private const val SNAPSHOT_FILE = "automatic_drive_backup.json"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", false)

    fun status(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("status", "disabled") ?: "disabled"

    fun enable(context: Context, snapshotJson: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", true)
            .putString("status", "pending")
            .apply()
        try {
            saveAndSchedule(context, snapshotJson)
        } catch (error: Exception) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", false)
                .putString("status", "error")
                .apply()
            throw error
        }
    }

    fun captureAndSchedule(context: Context, snapshotJson: String) {
        if (isEnabled(context)) {
            setStatus(context, "pending")
            try {
                saveAndSchedule(context, snapshotJson)
            } catch (error: Exception) {
                setStatus(context, "error")
                throw error
            }
        }
    }

    fun disable(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", false)
            .putString("status", "disabled")
            .apply()
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    internal fun setStatus(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("status", value)
            .apply()
    }

    internal fun snapshot(context: Context): File = File(context.filesDir, SNAPSHOT_FILE)

    private fun saveAndSchedule(context: Context, json: String) {
        val destination = snapshot(context)
        val temporary = File(context.filesDir, "$SNAPSHOT_FILE.tmp")
        FileOutputStream(temporary).use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
            stream.fd.sync()
        }
        try {
            // Atomic replacement keeps the previous good snapshot if the new write fails.
            Os.rename(temporary.absolutePath, destination.absolutePath)
        } catch (error: Exception) {
            temporary.delete()
            throw IllegalStateException("تعذر حفظ النسخة المحلية المؤقتة", error)
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<AutomaticDriveBackupWorker>()
            .setConstraints(constraints)
            .setInitialDelay(15, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
