package com.example.data.backup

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
 * Minimal Google Drive appDataFolder transport.
 *
 * Access tokens are supplied per operation by Google Identity AuthorizationClient and are
 * deliberately never persisted by this class. The appDataFolder is private to this app.
 */
class GoogleDriveBackupService(
    private val client: OkHttpClient = defaultClient
) {
    data class RemoteBackup(
        val id: String,
        val name: String,
        val modifiedTime: String,
        val sizeBytes: Long
    )

    suspend fun listBackups(accessToken: String): List<RemoteBackup> = withContext(Dispatchers.IO) {
        requireToken(accessToken)
        val query = "'appDataFolder' in parents and trashed = false and name contains 'Hisabati_V4_Backup'"
        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "$FILES_URL?q=$encodedQuery&spaces=appDataFolder&orderBy=modifiedTime%20desc&pageSize=100&fields=files(id,name,modifiedTime,size)"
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

    suspend fun uploadBackup(accessToken: String, backupJson: String, replaceFileId: String? = null): RemoteBackup =
        withContext(Dispatchers.IO) {
            requireToken(accessToken)
            require(backupJson.isNotBlank()) { "ملف النسخة الاحتياطية فارغ" }
            val payload = backupJson.toByteArray(StandardCharsets.UTF_8)
            require(payload.size <= MAX_BACKUP_BYTES) { "حجم النسخة الاحتياطية يتجاوز الحد المسموح" }

            val stamp = System.currentTimeMillis()
            val metadata = JSONObject()
                .put("name", if (replaceFileId == null) "Hisabati_V4_Backup_$stamp.json" else AutomaticDriveBackup.AUTO_BACKUP_NAME)
                .put("mimeType", JSON_MIME)
                .put("description", "Hisabati V4 Emerald application backup")
            if (replaceFileId == null) metadata.put("parents", JSONArray().put("appDataFolder"))

            // RequestBody supplies each part's Content-Type. Do not also pass
            // Content-Type in part headers: OkHttp rejects duplicate part headers.
            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metadata.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .addPart(payload.toRequestBody(JSON_MIME.toMediaType()))
                .build()

            val uploadUrl = if (replaceFileId == null) {
                "$UPLOAD_URL?uploadType=multipart&fields=id,name,modifiedTime,size"
            } else {
                "$FILES_URL/${encodePathSegment(replaceFileId)}?uploadType=multipart&fields=id,name,modifiedTime,size"
            }
            val requestBuilder = Request.Builder()
                .url(uploadUrl)
                .header("Authorization", "Bearer $accessToken")
            val request = if (replaceFileId == null) requestBuilder.post(multipart).build()
                else requestBuilder.patch(multipart).build()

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

                // Enforce the limit while streaming too: some HTTP responses do not
                // provide Content-Length, so checking only the header is insufficient.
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
        private const val MAX_BACKUP_BYTES = 120L * 1024L * 1024L

        private val defaultClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .build()
    }
}
