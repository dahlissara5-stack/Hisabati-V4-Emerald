package com.example.data.backup

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Uploads the latest staged backup even if Android stops the app process.
 * AuthorizationClient returns a cached/refreshed short-lived token when the user
 * has already granted drive.file. If consent is needed, the worker stops and asks
 * the user to re-authorize from the app UI on the next foreground session.
 * Tokens remain local to this invocation and are never written to disk.
 */
class GoogleDriveAutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!preferences.getBoolean(KEY_ENABLED, false)) return Result.success()

        val pendingFile = File(applicationContext.noBackupFilesDir, PENDING_BACKUP_FILE)
        if (!pendingFile.isFile) return Result.success()

        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()
            val authorization = Identity.getAuthorizationClient(applicationContext)
                .authorize(request)
                .awaitResult()
            val token = authorization.accessToken?.takeIf { it.isNotBlank() }

            if (authorization.hasResolution() || token == null) {
                preferences.edit()
                    .putString(KEY_STATUS, STATUS_REAUTH)
                    .apply()
                return Result.failure()
            }

            val service = GoogleDriveBackupService(applicationContext)

            // If another edit arrives while uploading, the staged file is atomically replaced.
            // Loop until the most recent snapshot is the one that reached Drive.
            repeat(MAX_UPLOAD_PASSES) {
                if (!pendingFile.isFile) return Result.success()
                val snapshot = pendingFile.readBytes()
                if (snapshot.isEmpty()) throw IOException("ملف النسخة الاحتياطية المؤقت فارغ")
                val snapshotHash = sha256(snapshot)
                val lastUploadedHash = preferences.getString(KEY_LAST_HASH, null)
                if (snapshotHash == lastUploadedHash) {
                    preferences.edit().putString(KEY_STATUS, STATUS_SUCCESS).apply()
                    return Result.success()
                }

                service.uploadBackup(token, snapshot.toString(Charsets.UTF_8))
                preferences.edit()
                    .putString(KEY_LAST_HASH, snapshotHash)
                    .putLong(KEY_LAST_AT, System.currentTimeMillis())
                    .putString(KEY_STATUS, STATUS_SUCCESS)
                    .remove(KEY_LAST_ERROR)
                    .apply()

                val latestHash = if (pendingFile.isFile) sha256(pendingFile.readBytes()) else null
                if (latestHash == snapshotHash) return Result.success()
            }

            // A continuous stream of edits arrived while uploads were running.
            Result.retry()
        } catch (error: Exception) {
            Log.w(TAG, "Automatic Google Drive backup failed", error)
            preferences.edit()
                .putString(KEY_STATUS, STATUS_ERROR)
                .putString(KEY_LAST_ERROR, error.localizedMessage.orEmpty().take(240))
                .apply()
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

    private suspend fun <T> Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result ->
                if (continuation.isActive) continuation.resume(result)
            }
            addOnFailureListener { error ->
                if (continuation.isActive) continuation.resumeWithException(error)
            }
            addOnCanceledListener { continuation.cancel() }
        }

    companion object {
        const val UNIQUE_WORK_NAME = "hisabati_google_drive_auto_backup"
        const val PREFS_NAME = "hisabati_google_drive_backup"
        const val KEY_ENABLED = "auto_backup_enabled"
        const val KEY_LAST_HASH = "last_auto_backup_sha256"
        const val KEY_LAST_AT = "last_auto_backup_at"
        const val KEY_STATUS = "last_auto_backup_status"
        const val KEY_LAST_ERROR = "last_auto_backup_error"
        const val PENDING_BACKUP_FILE = "google_drive_pending_backup.json"
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val STATUS_SUCCESS = "success"
        const val STATUS_REAUTH = "reauthorization_required"
        const val STATUS_ERROR = "error"
        private const val MAX_UPLOAD_PASSES = 3
        private const val MAX_RETRIES = 8
        private const val TAG = "HisabatiDriveBackupWorker"
    }
}