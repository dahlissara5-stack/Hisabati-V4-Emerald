package com.example

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.ui.screens.tools.PrivateRelease
import com.example.ui.screens.tools.PrivateReleaseClient
import com.example.ui.screens.tools.UpdaterTokenStore
import com.example.ui.screens.tools.isVersionNewer
import com.example.ui.screens.tools.launchApkInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AppUpdatePromptHost() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<PrivateRelease?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Use the same encrypted GitHub token and release source as the updater card.
    LaunchedEffect(context) {
        val token = UpdaterTokenStore.read(context) ?: return@LaunchedEffect
        runCatching {
            withContext(Dispatchers.IO) { PrivateReleaseClient.fetchLatestRelease(token) }
        }.onSuccess { latest ->
            if (isVersionNewer(latest.tag, BuildConfig.VERSION_NAME)) update = latest
        }
    }

    val available = update ?: return
    AlertDialog(
        onDismissRequest = { if (!isBusy) update = null },
        title = { Text("يتوفر تحديث جديد لحساباتي") },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("الإصدار الجديد: ${available.tag}")
                if (available.notes.isNotBlank()) Text(available.notes)
                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
                if (isBusy) {
                    CircularProgressIndicator()
                    Text("جارٍ تجهيز التحديث...")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isBusy,
                onClick = {
                    scope.launch {
                        isBusy = true
                        errorMessage = null
                        try {
                            val apk = downloadedApk ?: withContext(Dispatchers.IO) {
                                val token = UpdaterTokenStore.read(context)
                                    ?: error("رمز GitHub غير متوفر. افتح إعدادات التحديث وأعد حفظ الرمز.")
                                PrivateReleaseClient.downloadApk(context, token, available)
                            }
                            downloadedApk = apk
                            launchApkInstaller(context, apk)
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "تعذر إكمال التحديث."
                        } finally {
                            isBusy = false
                        }
                    }
                }
            ) {
                Text(if (downloadedApk == null) "تنزيل وتثبيت" else "تثبيت التحديث")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = { update = null }) {
                Text("لاحقاً")
            }
        }
    )
}
