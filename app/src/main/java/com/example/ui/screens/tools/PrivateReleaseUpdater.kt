package com.example.ui.screens.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import com.example.ui.components.SectionHeader
import com.example.ui.components.SandooqiCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val RELEASE_API =
    "https://api.github.com/repos/dahlissara5-stack/Hisabati-V4-Emerald/releases/latest"

internal data class PrivateRelease(
    val tag: String,
    val title: String,
    val notes: String,
    val assetId: Long,
    val assetSize: Long,
    val sha256: String,
    val assetName: String
)

@Composable
fun PrivateReleaseUpdaterCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tokenInput by remember { mutableStateOf("") }
    var tokenSaved by remember { mutableStateOf(UpdaterTokenStore.read(context) != null) }
    var showTokenInput by remember { mutableStateOf(!tokenSaved) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("أدخل رمز GitHub الذي أنشأته لفحص إصدارات المستودع الخاص.") }
    var release by remember { mutableStateOf<PrivateRelease?>(null) }
    var newerVersion by remember { mutableStateOf(false) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var rollbackReleases by remember { mutableStateOf<List<PrivateRelease>>(emptyList()) }
    var showRollbackMenu by remember { mutableStateOf(false) }
    var selectedRollback by remember { mutableStateOf(false) }

    fun checkForUpdates() {
        scope.launch {
            busy = true
            status = "جارٍ التحقق من الرمز والبحث عن آخر إصدار..."
            try {
                val token = if (tokenInput.isNotBlank()) {
                    UpdaterTokenStore.save(context, tokenInput.trim())
                    tokenInput = ""
                    tokenSaved = true
                    showTokenInput = false
                    UpdaterTokenStore.read(context)
                        ?: throw IllegalStateException("تعذر حفظ رمز الوصول المشفر.")
                } else {
                    UpdaterTokenStore.read(context)
                        ?: throw IllegalStateException("أدخل رمز GitHub أولاً.")
                }
                val found = withContext(Dispatchers.IO) {
                    PrivateReleaseClient.fetchLatestRelease(token)
                }
                release = found
                rollbackReleases = withContext(Dispatchers.IO) { PrivateReleaseClient.fetchRollbackReleases(token) }
                selectedRollback = false
                newerVersion = isVersionNewer(found.tag, BuildConfig.VERSION_NAME)
                downloadedApk = null
                status = if (newerVersion) {
                    "يتوفر إصدار أحدث: ${found.tag} (الإصدار الحالي ${BuildConfig.VERSION_NAME})."
                } else {
                    "تطبيقك محدث. الإصدار المثبت: ${BuildConfig.VERSION_NAME}."
                }
            } catch (error: Exception) {
                status = error.message ?: "تعذر فحص التحديثات. تحقق من الاتصال والرمز."
            } finally {
                busy = false
            }
        }
    }

    SandooqiCard {
        SectionHeader(
            title = "التحديث الذكي للتطبيق",
            subtitle = "تحديث حساباتي مباشرة من مستودع GitHub الخاص",
            icon = Icons.Rounded.SystemUpdate
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "الإصدار المثبت: ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            androidx.compose.material3.Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                if (tokenSaved) "رمز الوصول محفوظ مشفراً على هذا الجهاز." else "لم تتم إضافة رمز الوصول بعد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showTokenInput) {
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("رمز GitHub fine-grained") },
                placeholder = { Text("github_pat_…") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Text(
                "يُستخدم الرمز للقراءة فقط من مستودعك، ولا يُرسل إلى أي جهة أخرى. لا تضعه في المحادثة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { checkForUpdates() },
                enabled = !busy && tokenInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("حفظ الرمز وفحص التحديثات") }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { checkForUpdates() },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("فحص التحديثات") }
                OutlinedButton(
                    onClick = {
                        UpdaterTokenStore.clear(context)
                        tokenSaved = false
                        showTokenInput = true
                        tokenInput = ""
                        release = null
                        downloadedApk = null
                        status = "تم حذف الرمز المحفوظ من هذا الجهاز."
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("حذف الرمز") }
            }
            TextButtonCompat(
                onClick = { showTokenInput = true },
                label = "تغيير الرمز"
            )
        }
        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
        }
        if (rollbackReleases.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.Box {
                OutlinedButton(onClick = { showRollbackMenu = true }, enabled = !busy) {
                    Text("الرجوع إلى نسخة سابقة")
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = showRollbackMenu,
                    onDismissRequest = { showRollbackMenu = false }
                ) {
                    rollbackReleases.forEach { previous ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("الإصدار ${previous.tag.removePrefix("v")}") },
                            onClick = {
                                release = previous
                                selectedRollback = true
                                newerVersion = false
                                downloadedApk = null
                                showRollbackMenu = false
                                status = "اخترت الرجوع إلى ${previous.tag}. نزّل الملف ثم وافق على التثبيت."
                            }
                        )
                    }
                }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        release?.let { info ->
            if (info.notes.isNotBlank()) {
                Text(info.title.ifBlank { info.tag }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(info.notes, style = MaterialTheme.typography.bodySmall, maxLines = 7)
            }
            if ((newerVersion || selectedRollback) && downloadedApk == null) {
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            status = "جارٍ تنزيل ملف التحديث والتحقق من سلامته..."
                            try {
                                val token = UpdaterTokenStore.read(context)
                                    ?: throw IllegalStateException("أعد إدخال رمز GitHub.")
                                val file = withContext(Dispatchers.IO) {
                                    PrivateReleaseClient.downloadApk(context, token, info)
                                }
                                downloadedApk = file
                                status = "اكتمل التنزيل والتحقق من الملف. اضغط تثبيت التحديث للمتابعة."
                            } catch (error: Exception) {
                                status = error.message ?: "تعذر تنزيل التحديث."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("تنزيل التحديث")
                }
            }
        }
        downloadedApk?.let { apk ->
            Button(
                onClick = { launchApkInstaller(context, apk) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("تثبيت التحديث") }
            Text(
                "سيعرض Android شاشة تثبيت النظام. يجب أن يكون التحديث موقعاً بنفس شهادة التطبيق الحالية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TextButtonCompat(onClick: () -> Unit, label: String) {
    androidx.compose.material3.TextButton(onClick = onClick) { Text(label) }
}

internal fun isVersionNewer(remoteTag: String, installedVersion: String): Boolean {
    fun parts(value: String) = value.trim().removePrefix("v").split(".")
        .map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val remote = parts(remoteTag)
    val installed = parts(installedVersion)
    for (index in 0 until maxOf(remote.size, installed.size)) {
        val left = remote.getOrElse(index) { 0 }
        val right = installed.getOrElse(index) { 0 }
        if (left != right) return left > right
    }
    return false
}

internal object UpdaterTokenStore {
    private const val PREFS = "private_release_updater"
    private const val TOKEN = "encrypted_token"
    private const val KEY_ALIAS = "hisabati_private_release_token_key"

    fun save(context: Context, token: String) {
        require(token.startsWith("github_pat_") || token.startsWith("ghp_")) {
            "صيغة الرمز غير صحيحة. تأكد من نسخ رمز GitHub كاملاً."
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted
        val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(TOKEN, encoded).commit()) {
            "تعذر حفظ رمز الوصول على الجهاز."
        }
    }

    fun read(context: Context): String? {
        val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(TOKEN, null) ?: return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            require(combined.size > 12)
            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(TOKEN).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

internal object PrivateReleaseClient {
    private const val REPO = "dahlissara5-stack/Hisabati-V4-Emerald"
    private val client = OkHttpClient.Builder().followRedirects(true).build()

    fun fetchLatestRelease(token: String): PrivateRelease {
        val request = Request.Builder()
            .url(RELEASE_API)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Hisabati-Emerald-Updater")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException(
                    when (response.code) {
                        401, 403 -> "رفض GitHub الرمز أو صلاحية القراءة. راجع Contents: Read-only."
                        404 -> "لم يعثر GitHub على إصدار منشور أو لا يملك الرمز صلاحية قراءة المستودع."
                        else -> "تعذر الاتصال بـ GitHub (HTTP ${response.code})."
                    }
                )
            }
            val json = JSONObject(response.body?.string() ?: error("استجابة GitHub فارغة."))
            val assets = json.optJSONArray("assets") ?: error("الإصدار لا يحتوي على ملفات.")
            val expectedAssetName = if (BuildConfig.APPLICATION_ID.endsWith(".second")) {
                "Hisabati-V4-Emerald-App2-Release.apk"
            } else {
                "Hisabati-V4-Emerald-Release.apk"
            }
            var apk: JSONObject? = null
            for (index in 0 until assets.length()) {
                val candidate = assets.optJSONObject(index) ?: continue
                val assetName = candidate.optString("name")
                if (assetName.equals(expectedAssetName, ignoreCase = true)) {
                    apk = candidate
                    break
                }
            }
            val asset = apk ?: error("لم أجد ملف APK ضمن الإصدار.")
            return PrivateRelease(
                tag = json.optString("tag_name"),
                title = json.optString("name"),
                notes = json.optString("body"),
                assetId = asset.getLong("id"),
                assetSize = asset.optLong("size"),
                sha256 = asset.optString("digest")
                    .takeIf { it.startsWith("sha256:") }
                    ?.removePrefix("sha256:")
                    ?.takeIf { it.matches(Regex("[0-9a-fA-F]{64}")) }
                    ?: error("لا يحتوي ملف APK على بصمة SHA-256 صالحة؛ أوقفت التحديث للحماية."),
                assetName = asset.optString("name")
            )
        }
    }

    fun fetchRollbackReleases(token: String): List<PrivateRelease> {
        val request = Request.Builder()
            .url(RELEASE_API)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Hisabati-Emerald-Updater")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("تعذر جلب النسخ السابقة (HTTP ${response.code}).")
            val json = JSONObject(response.body?.string() ?: error("استجابة GitHub فارغة."))
            val assets = json.optJSONArray("assets") ?: return emptyList()
            val prefix = if (BuildConfig.APPLICATION_ID.endsWith(".second")) {
                "ZZZ-Hisabati-V4-Emerald-App2-Rollback-"
            } else {
                "Hisabati-V4-Emerald-Rollback-"
            }
            val result = mutableListOf<PrivateRelease>()
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                if (!name.startsWith(prefix) || !name.endsWith("-Release.apk")) continue
                val oldTag = name.removePrefix(prefix).removeSuffix("-Release.apk")
                val digest = asset.optString("digest").removePrefix("sha256:")
                if (!oldTag.matches(Regex("v[0-9]+(\\.[0-9]+)*")) ||
                    !digest.matches(Regex("[0-9a-fA-F]{64}"))) continue
                result += PrivateRelease(
                    tag = oldTag,
                    title = "نسخة سابقة $oldTag",
                    notes = "نسخة رجوع مبنية من مصدر الإصدار $oldTag.",
                    assetId = asset.getLong("id"),
                    assetSize = asset.optLong("size"),
                    sha256 = digest,
                    assetName = name
                )
            }
            return result.sortedWith(compareByDescending { it.tag })
        }
    }

    fun downloadApk(context: Context, token: String, release: PrivateRelease): File {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$REPO/releases/assets/${release.assetId}")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/octet-stream")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Hisabati-Emerald-Updater")
            .get()
            .build()
        val folder = File(context.cacheDir, "updates").apply { mkdirs() }
        val destination = File(folder, release.assetName)
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("فشل تنزيل ملف APK من GitHub (HTTP ${response.code}).")
            }
            val body = response.body ?: error("ملف التحديث فارغ.")
            if (release.assetSize > 0L && body.contentLength() > 0L &&
                body.contentLength() != release.assetSize
            ) error("حجم ملف التحديث لا يطابق بيانات الإصدار.")
            body.byteStream().use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        }
        run {
            val actual = MessageDigest.getInstance("SHA-256").digest(destination.readBytes())
                .joinToString("") { "%02x".format(it) }
            if (!actual.equals(release.sha256, ignoreCase = true)) {
                destination.delete()
                error("فشل التحقق من سلامة ملف APK؛ تم إلغاء التثبيت.")
            }
        }
        if (destination.length() < 1_000_000L) {
            destination.delete()
            error("ملف APK الذي تم تنزيله أصغر من المتوقع.")
        }
        val archive = context.packageManager.getPackageArchiveInfo(destination.absolutePath, 0)
            ?: run { destination.delete(); error("ملف APK غير صالح.") }
        if (archive.packageName != context.packageName) {
            destination.delete()
            error("ملف APK لا يخص نسخة التطبيق المثبتة؛ أوقفت العملية لحماية بياناتك.")
        }
        val installedCode = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        if (PackageInfoCompat.getLongVersionCode(archive) < installedCode) {
            destination.delete()
            error("رقم تثبيت هذه النسخة أقدم من المثبت. لا يمكن الرجوع إليها بأمان.")
        }
        return destination
    }
}

internal fun launchApkInstaller(context: Context, apk: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        val settingsIntent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(settingsIntent)
        return
    }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apk
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(installIntent)
}
