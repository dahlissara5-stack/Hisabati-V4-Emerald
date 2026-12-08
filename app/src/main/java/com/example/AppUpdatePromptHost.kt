package com.example

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AppUpdatePromptHost() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<AvailableAppUpdate?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(context) {
        update = runCatching { HisabatiUpdater.checkForUpdate(context) }.getOrNull()
    }

    val available = update ?: return
    AlertDialog(
        onDismissRequest = { if (!isBusy) update = null },
        title = { Text("يتوفر تحديث جديد لحساباتي") },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("الإصدار الجديد: ${available.versionName}")
                if (available.releaseNotes.isNotBlank()) {
                    Text(available.releaseNotes)
                }
                errorMessage?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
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
                            val apk = downloadedApk ?: HisabatiUpdater.downloadUpdate(context, available)
                            downloadedApk = apk
                            val started = HisabatiUpdater.installUpdate(context, apk)
                            if (!started) {
                                errorMessage = "اسمح للتطبيق بتثبيت التطبيقات من هذا المصدر، ثم ارجع واضغط تثبيت التحديث."
                            }
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "تعذر إكمال التحديث. تحقق من اتصال الإنترنت وحاول مجدداً."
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
