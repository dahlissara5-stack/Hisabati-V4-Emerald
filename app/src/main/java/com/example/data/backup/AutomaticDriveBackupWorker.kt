package com.example.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AutomaticDriveBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!AutomaticDriveBackup.isEnabled(applicationContext)) return Result.success()
        val snapshot = AutomaticDriveBackup.snapshot(applicationContext)
        if (!snapshot.isFile || snapshot.length() == 0L) {
            AutomaticDriveBackup.setStatus(applicationContext, "pending")
            return Result.retry()
        }
        if (snapshot.length() > 120L * 1024L * 1024L) {
            AutomaticDriveBackup.setStatus(applicationContext, "error")
            return Result.failure()
        }

        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata")))
                .build()
            val authorization = Identity.getAuthorizationClient(applicationContext)
                .authorize(request).awaitTask()

            // A background worker cannot display Google's consent/resolution UI.
            // Keep the local snapshot and ask the user to re-authorize from the app.
            val token = authorization.accessToken
            if (authorization.hasResolution() || token.isNullOrBlank()) {
                AutomaticDriveBackup.setStatus(applicationContext, "auth_required")
                return Result.failure()
            }
            val json = snapshot.readText(Charsets.UTF_8)
            val service = GoogleDriveBackupService()
            val existing = service.listBackups(token).firstOrNull {
                it.name == AutomaticDriveBackup.AUTO_BACKUP_NAME
            }
            service.uploadBackup(token, json, replaceFileId = existing?.id)
            AutomaticDriveBackup.setStatus(applicationContext, "synced")
            Result.success()
        } catch (error: Exception) {
            if (runAttemptCount < 8) {
                AutomaticDriveBackup.setStatus(applicationContext, "pending")
                Result.retry()
            } else {
                AutomaticDriveBackup.setStatus(applicationContext, "error")
                Result.failure()
            }
        }
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T =
        suspendCancellableCoroutine { continuation ->
            addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (task.isSuccessful) continuation.resume(task.result)
                else continuation.resumeWithException(
                    task.exception ?: IOException("تعذر الحصول على إذن Google Drive")
                )
            }
        }
}
