package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AvailableAppUpdate(
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val fileName: String,
    val expectedSha256: String
)

object HisabatiUpdater {
    private const val RELEASE_API =
        "https://api.github.com/repos/dahlissara5-stack/Hisabati-V4-Emerald/releases/latest"
    private const val PREFS = "hisabati_update_state"
    private const val LAST_CHECK = "last_check_time"
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(context: Context, force: Boolean = false): AvailableAppUpdate? =
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            if (!force && now - prefs.getLong(LAST_CHECK, 0L) < 6 * 60 * 60 * 1000L) {
                return@withContext null
            }
            val request = Request.Builder()
                .url(RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Hisabati-V4-Emerald-Android")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("تعذر التحقق من التحديثات (${response.code})")
                val body = response.body?.string() ?: error("استجابة التحديث فارغة")
                val release = JSONObject(body)
                if (release.optBoolean("draft") || release.optBoolean("prerelease")) {
                    return@withContext null
                }
                val tag = release.optString("tag_name").removePrefix("v").removePrefix("V")
                val latestCode = versionParts(tag)
                val currentCode = versionParts(BuildConfig.VERSION_NAME)
                if (compareVersions(latestCode, currentCode) <= 0) {
                    prefs.edit().putLong(LAST_CHECK, now).apply()
                    return@withContext null
                }
                val assets = release.optJSONArray("assets") ?: error("ملف التحديث غير مرفق")
                // Never choose the first APK: releases contain both independent applications.
                // Select only the APK whose identity matches the currently installed package.
                val expectedAssetName = if (BuildConfig.APPLICATION_ID.endsWith(".second")) {
                    "ZZZ-Hisabati-V4-Emerald-App2-Release.apk"
                } else {
                    "Hisabati-V4-Emerald-Release.apk"
                }
                var selectedUpdate: AvailableAppUpdate? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name != expectedAssetName) continue
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        val digest = asset.optString("digest")
                        val expectedSha256 = digest.removePrefix("sha256:").lowercase()
                        if (!digest.startsWith("sha256:") ||
                            !expectedSha256.matches(Regex("[0-9a-f]{64}"))
                        ) {
                            error("الإصدار لا يحتوي على بصمة SHA-256 صالحة لملف APK")
                        }
                        val safeName = name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
                        selectedUpdate = AvailableAppUpdate(
                            tag,
                            release.optString("body").take(1800),
                            url,
                            safeName,
                            expectedSha256
                        )
                        break
                    }
                }
                val update = selectedUpdate ?: error("لم يتم العثور على ملف APK في الإصدار الجديد")
                prefs.edit().putLong(LAST_CHECK, now).apply()
                update
            }
        }

    suspend fun downloadUpdate(context: Context, update: AvailableAppUpdate): File =
        withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "updates").apply { mkdirs() }
            val output = File(directory, update.fileName)
            val temp = File(directory, update.fileName + ".part")
            val request = Request.Builder()
                .url(update.apkUrl)
                .header("User-Agent", "Hisabati-V4-Emerald-Android")
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("فشل تنزيل التحديث (${response.code})")
                    val body = response.body ?: error("ملف التحديث فارغ")
                    temp.outputStream().use { outputStream ->
                        body.byteStream().use { it.copyTo(outputStream) }
                    }
                }
                if (!temp.exists() || temp.length() < 1024L) {
                    error("ملف التحديث غير مكتمل")
                }
                val actualSha256 = sha256(temp)
                if (!MessageDigest.isEqual(
                        actualSha256.toByteArray(Charsets.US_ASCII),
                        update.expectedSha256.lowercase().toByteArray(Charsets.US_ASCII)
                    )
                ) {
                    error("فشل التحقق من سلامة التحديث (SHA-256). لن يتم تثبيت الملف.")
                }
                // A valid checksum is not enough: the APK must update this exact installed app.
                val archiveInfo = context.packageManager.getPackageArchiveInfo(temp.absolutePath, 0)
                    ?: error("ملف APK غير صالح")
                if (archiveInfo.packageName != context.packageName) {
                    error("ملف التحديث لا يخص هذا التطبيق. تم إيقاف التثبيت لحماية بياناتك.")
                }
                if (output.exists() && !output.delete()) {
                    error("تعذر استبدال ملف التحديث السابق")
                }
                if (!temp.renameTo(output)) {
                    temp.copyTo(output, overwrite = true)
                    temp.delete()
                }
                output
            } catch (error: Exception) {
                temp.delete()
                throw error
            }
        }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun installUpdate(context: Context, apk: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    private fun versionParts(value: String): List<Int> =
        Regex("\\d+").findAll(value).map { it.value.toIntOrNull() ?: 0 }.toList()

    private fun compareVersions(left: List<Int>, right: List<Int>): Int {
        val count = maxOf(left.size, right.size)
        for (i in 0 until count) {
            val a = left.getOrElse(i) { 0 }
            val b = right.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }
}
