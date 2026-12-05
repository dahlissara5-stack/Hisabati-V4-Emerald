package com.example.data.backup

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Stores one encrypted-by-transport JSON backup in the app-private Drive appDataFolder.
 * Access tokens are supplied per operation and are never persisted.
 */
object GoogleDriveAppDataBackup {
    private const val FILE_NAME = "hisabati_v5_beta_emerald_backup.json"
    private const val API = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"

    fun upload(accessToken: String, json: String): String {
        require(accessToken.isNotBlank()) { "رمز الوصول غير متاح" }
        val existingId = findBackupId(accessToken)
        val connection: HttpURLConnection
        val boundary = "HisabatiBoundary" + UUID.randomUUID().toString().replace("-", "")
        if (existingId != null) {
            connection = (URL("$UPLOAD/$existingId?uploadType=media").openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        } else {
            connection = (URL("$UPLOAD?uploadType=multipart&fields=id,name").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }
            val metadata = JSONObject()
                .put("name", FILE_NAME)
                .put("mimeType", "application/json")
                .put("parents", org.json.JSONArray().put("appDataFolder"))
            connection.outputStream.use { out ->
                out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray())
                out.write(metadata.toString().toByteArray(Charsets.UTF_8))
                out.write("\r\n--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray())
                out.write(json.toByteArray(Charsets.UTF_8))
                out.write("\r\n--$boundary--".toByteArray())
            }
        }
        return connection.useResponse { "تم رفع النسخة الاحتياطية إلى Google Drive" }
    }

    fun download(accessToken: String): String {
        val id = findBackupId(accessToken) ?: throw IllegalStateException("لا توجد نسخة احتياطية على Google Drive")
        val connection = (URL("$API/$id?alt=media").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return connection.useResponse { inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } }
    }

    private fun findBackupId(accessToken: String): String? {
        val q = "name='$FILE_NAME' and trashed=false"
        val encoded = java.net.URLEncoder.encode(q, "UTF-8")
        val connection = (URL("$API?spaces=appDataFolder&pageSize=10&fields=files(id,name,modifiedTime)&q=$encoded").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        val body = connection.useResponse { inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } }
        val files = JSONObject(body).optJSONArray("files")
        return files?.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
    }

    private inline fun <T> HttpURLConnection.useResponse(block: HttpURLConnection.() -> T): T {
        try {
            val code = responseCode
            if (code !in 200..299) {
                val details = errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("Google Drive HTTP $code: $details")
            }
            return block()
        } finally {
            disconnect()
        }
    }
}
