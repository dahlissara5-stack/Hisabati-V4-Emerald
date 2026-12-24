package com.example.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.SandooqiPreferences
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Background uploader. Interactive consent is never attempted from this worker. */
class AutomaticBackupWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = SandooqiPreferences(applicationContext)
        if (!preferences.isAutomaticDriveBackupEnabled()) return Result.success()
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
                .build()
            val authorization = Identity.getAuthorizationClient(applicationContext)
                .authorize(request).awaitResult()

            if (authorization.hasResolution() || authorization.accessToken.isNullOrBlank()) {
                preferences.setAutomaticDriveBackupStatus(STATUS_REAUTHORIZE)
                return Result.failure()
            }

            preferences.setAutomaticDriveBackupStatus(STATUS_UPLOADING)
            val json = AutomaticBackupSnapshotExporter.export(applicationContext)
            GoogleDriveBackupService().uploadBackup(authorization.accessToken!!, json)
            preferences.setAutomaticDriveBackupSuccess(System.currentTimeMillis())
            Result.success()
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            preferences.setAutomaticDriveBackupStatus(
                if (error is IOException) STATUS_RETRYING else STATUS_ERROR
            )
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private suspend fun com.google.android.gms.tasks.Task<AuthorizationResult>.awaitResult():
        AuthorizationResult = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
        addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    }

    companion object {
        const val STATUS_READY = "ready"
        const val STATUS_UPLOADING = "uploading"
        const val STATUS_RETRYING = "retrying"
        const val STATUS_REAUTHORIZE = "reauthorize"
        const val STATUS_ERROR = "error"
        private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val MAX_RETRIES = 5
    }
}
