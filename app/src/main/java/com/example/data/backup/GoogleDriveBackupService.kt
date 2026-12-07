package com.example.data.backup

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Google Drive transport for the user-visible Hisabati backup folder.
 *
 * The app requests drive.file access only. The folder is created by this app and is
 * therefore visible in the user's regular Google Drive file list. OAuth access tokens
 * are supplied per operation and are never persisted here.
 */
class GoogleDriveBackupService(
    context: Context,
    private val client: OkHttpClient = defaultClient
) {
    data class RemoteBackup(
        val id: String,
        val name: String,
        val modifiedTime: String,
        val sizeBytes: Long
    )

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    suspend fun listBackups(accessToken: String): List<RemoteBackup> = withContext(Dispatchers.IO) {
        requireToken(accessToken)
        val folderId = ensureBackupFolder(accessToken)
        val query = "'$folderId' in parents and trashed = false"
        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "$FILES_URL?q=$encodedQuery&orderBy=modifiedTime%20desc&pageSize=100&fields=files(id,name,modifiedTime,size)"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw apiError(response.code, body)
            val files = JSONObject(body).optJSONArray("files") ?: JSONArray()
            buildList {
                for (index in 0 until files.length()) {
                    val item = files.optJSONObject(index) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    add(
                        RemoteBackup(
                            id = id,
                            name = item.optString("name"),
                            modifiedTime = item.optString("modifiedTime"),
                            sizeBytes = item.optString("size").toLongOrNull() ?: 0L
                        )
                    )
                }
            }
        }
    }

    suspend fun uploadBackup(accessToken: String, backupJson: String): RemoteBackup =
        withContext(Dispatchers.IO) {
            requireToken(accessToken)
            require(backupJson.isNotBlank()) { "ملف النسخة الاحتياطية فارغ" }
            val payload = backupJson.toByteArray(StandardCharsets.UTF_8)
            require(payload.size <= MAX_BACKUP_BYTES) { "حجم النسخة الاحتياطية يتجاوز الحد المسموح" }
            val folderId = ensureBackupFolder(accessToken)

            val stamp = System.currentTimeMillis()
            val metadata = JSONObject()
                .put("name", "Hisabati_V4_Backup_$stamp.json")
                .put("mimeType", JSON_MIME)
                .put("parents", JSONArray().put(folderId))
                .put("description", "Hisabati V4 Emerald application backup")

            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadata.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .addPart(payload.toRequestBody(JSON_MIME.toMediaType()))
                .build()

            val request = Request.Builder()
                .url("$UPLOAD_URL?uploadType=multipart&fields=id,name,modifiedTime,size")
                .header("Authorization", "Bearer $accessToken")
                .post(multipart)
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw apiError(response.code, body)
                val item = JSONObject(body)
                RemoteBackup(
                    id = item.getString("id"),
                    name = item.optString("name"),
                    modifiedTime = item.optString("modifiedTime"),
                    sizeBytes = item.optString("size").toLongOrNull() ?: payload.size.toLong()
                )
            }
        }

    suspend fun downloadBackup(accessToken: String, fileId: String): String =
        withContext(Dispatchers.IO) {
            requireToken(accessToken)
            require(fileId.isNotBlank()) { "معرّف النسخة غير صالح" }
            val request = Request.Builder()
                .url("$FILES_URL/${encodePathSegment(fileId)}?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw apiError(response.code, response.body?.string().orEmpty())
                }
                val body = response.body ?: throw IOException("استجابة Google Drive فارغة")
                val declaredLength = body.contentLength()
                if (declaredLength > MAX_BACKUP_BYTES) {
                    throw IOException("حجم النسخة الاحتياطية يتجاوز الحد المسموح")
                }
                body.byteStream().use { input ->
                    val output = java.io.ByteArrayOutputStream(
                        if (declaredLength in 0..MAX_BACKUP_BYTES) declaredLength.toInt() else 32 * 1024
                    )
                    val buffer = ByteArray(8 * 1024)
                    var totalBytes = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        if (totalBytes > MAX_BACKUP_BYTES) {
                            throw IOException("حجم النسخة الاحتياطية يتجاوز الحد المسموح")
                        }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray().toString(StandardCharsets.UTF_8)
                }
            }
        }

    private fun ensureBackupFolder(accessToken: String): String {
        val cachedId = preferences.getString(KEY_FOLDER_ID, null)
        if (!cachedId.isNullOrBlank()) {
            val cached = getFileMetadata(accessToken, cachedId)
            if (cached != null && cached.optString("mimeType") == FOLDER_MIME && cached.optString("trashed") != "true") {
                return cachedId
            }
            preferences.edit().remove(KEY_FOLDER_ID).apply()
        }

        val query = "name = '$FOLDER_NAME' and mimeType = '$FOLDER_MIME' and trashed = false"
        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val findRequest = Request.Builder()
            .url("$FILES_URL?q=$encodedQuery&pageSize=20&orderBy=createdTime&fields=files(id,name,mimeType,trashed)")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(findRequest).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw apiError(response.code, body)
            val files = JSONObject(body).optJSONArray("files") ?: JSONArray()
            if (files.length() > 0) {
                val id = files.getJSONObject(0).optString("id")
                if (id.isNotBlank()) {
                    preferences.edit().putString(KEY_FOLDER_ID, id).apply()
                    return id
                }
            }
        }

        val metadata = JSONObject()
            .put("name", FOLDER_NAME)
            .put("mimeType", FOLDER_MIME)
            .put("description", "Visible backups for Hisabati V4 Emerald")
        val createRequest = Request.Builder()
            .url("$FILES_URL?fields=id,name,mimeType")
            .header("Authorization", "Bearer $accessToken")
            .post(metadata.toString().toRequestBody(JSON_MIME.toMediaType()))
            .build()
        client.newCall(createRequest).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw apiError(response.code, body)
            val id = JSONObject(body).getString("id")
            preferences.edit().putString(KEY_FOLDER_ID, id).apply()
            return id
        }
    }

    private fun getFileMetadata(accessToken: String, fileId: String): JSONObject? {
        val request = Request.Builder()
            .url("$FILES_URL/${encodePathSegment(fileId)}?fields=id,mimeType,trashed")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return null
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw apiError(response.code, body)
            return JSONObject(body)
        }
    }

    private fun requireToken(token: String) {
        require(token.isNotBlank()) { "لم يتم الحصول على إذن Google Drive" }
    }

    private fun apiError(code: Int, body: String): IOException {
        val message = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        return IOException(
            if (message.isNotBlank()) "Google Drive ($code): $message"
            else "تعذر الاتصال بـ Google Drive (HTTP $code)"
        )
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    companion object {
        private const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val JSON_MIME = "application/json"
        private const val FOLDER_MIME = "application/vnd.google-apps.folder"
        private const val FOLDER_NAME = "Hisabati V4 Emerald Backups"
        private const val PREFS_NAME = "hisabati_google_drive_backup"
        private const val KEY_FOLDER_ID = "visible_backup_folder_id"
        private const val MAX_BACKUP_BYTES = 120L * 1024L * 1024L

        private val defaultClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .build()
    }
}
