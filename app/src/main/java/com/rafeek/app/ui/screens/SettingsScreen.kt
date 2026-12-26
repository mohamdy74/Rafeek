package com.rafeek.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafeek.app.BuildConfig
import com.rafeek.app.core.security.SecurityManager
import com.rafeek.app.core.update.UpdateUiState
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.PrayerTimesCard
import com.rafeek.app.ui.components.SectionCard
import com.rafeek.app.ui.components.UpdateDownloadBanner
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateState by vm.updateState.collectAsStateWithLifecycle()

    var pinDraft by remember { mutableStateOf("") }
    var currentPinCheck by remember { mutableStateOf("") }
    var pinDisableError by remember { mutableStateOf<String?>(null) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var backupPass by remember { mutableStateOf("") }
    var reasonDraft by remember(state.prefs.reasonCardText) { mutableStateOf(state.prefs.reasonCardText) }
    var repoDraft by remember(state.prefs.githubRepo) { mutableStateOf(state.prefs.githubRepo) }
    var confirmWipe by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && backupPass.length >= 4) {
            scope.launch {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    val res = vm.importEncryptedBackup(bytes, backupPass)
                    statusMsg = res.fold(
                        onSuccess = { "تم استيراد $it سجل بنجاح" },
                        onFailure = { "فشل الاستيراد: تأكد من كلمة المرور" }
                    )
                }
            }
        } else if (uri != null) {
            statusMsg = "اكتب كلمة مرور النسخة (4 أحرف فأكثر) أولًا"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Text("الإعدادات والخصوصية", style = MaterialTheme.typography.displaySmall)
            Text(
                "بياناتك محلية على جهازك، والحساس منها مشفر محليًا. الاتصال بالإنترنت مخصص فقط لفحص تحديثات GitHub عند تفعيله.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // In-App GitHub Updater
        item(key = "updater") {
            SectionCard {
                Text("تحديثات التطبيق (v${BuildConfig.VERSION_NAME})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "تحميل وتثبيت مباشر داخل التطبيق مع إشعار وشريط تقدم — بدون خروج للمتصفح أو GitHub.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = repoDraft,
                    onValueChange = { repoDraft = it },
                    label = { Text("مستودع GitHub (مثال: user/rafeek)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(6.dp))
                ToggleRow("فحص تلقائي عند فتح التطبيق", state.prefs.autoCheckUpdates) {
                    vm.setGithubRepo(repoDraft)
                    vm.setAutoCheckUpdates(it)
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        vm.setGithubRepo(repoDraft)
                        vm.checkForUpdateNow(repoDraft)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("فحص التحديثات الآن")
                }
                when (val u = updateState) {
                    is UpdateUiState.Checking -> Text("جارٍ الفحص...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    is UpdateUiState.UpToDate -> Text("لديك أحدث إصدار بالفعل.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    is UpdateUiState.Error -> Text(u.messageAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                    else -> Unit
                }
                Spacer(Modifier.height(8.dp))
                UpdateDownloadBanner(
                    updateState = updateState,
                    onStartDownload = { ver, url -> vm.startUpdateDownload(ver, url) },
                    onInstallNow = { vm.installReadyUpdate() }
                )
            }
        }

        // Offline Egypt Prayer Times + User Control Toggles
        item(key = "prayer_times") {
            SectionCard {
                PrayerTimesCard(
                    schedule = state.prefs.prayerSchedule,
                    onRecalculate = { vm.autoCalculateEgyptPrayerTimes() }
                )
                Spacer(Modifier.height(6.dp))
                ToggleRow("حساب مواقيت الصلاة تلقائيًا", state.prefs.autoCalcPrayerTimes) { vm.setAutoCalcPrayerTimes(it) }
                ToggleRow("التوقيت الصيفي لمصر (UTC+3)", state.prefs.egyptDstEnabled) { vm.setEgyptDstEnabled(it) }
            }
        }

        item(key = "appearance") {
            SectionCard {
                Text("المظهر والخصوصية", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                ToggleRow("الوضع الداكن الهادئ", state.prefs.darkTheme) { vm.setDarkTheme(it) }
                ToggleRow("منع لقطات الشاشة (FLAG_SECURE)", state.prefs.flagSecure) { vm.setFlagSecure(it) }
                ToggleRow("إشعارات متخفية على شاشة القفل", state.prefs.discreetNotifications) { vm.setDiscreetNotifs(it) }
            }
        }

        item(key = "lock") {
            SectionCard {
                Text("قفل التطبيق (PIN وبصمة)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                if (!state.prefs.pinEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinDraft,
                            onValueChange = { if (it.length <= 8) pinDraft = it },
                            label = { Text("PIN جديد (4+ أرقام)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(onClick = { if (pinDraft.length >= 4) { vm.enablePin(pinDraft); pinDraft = "" } }, shape = RoundedCornerShape(12.dp)) {
                            Text("تفعيل")
                        }
                    }
                } else {
                    ToggleRow("فتح بالبصمة", state.prefs.biometricEnabled) { vm.setBiometric(it) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            currentPinCheck = ""
                            pinDisableError = null
                            showDisablePinDialog = true
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("إيقاف رمز PIN") }
                }
            }
        }

        item(key = "reason_card") {
            SectionCard {
                Text("كارت السبب (يظهر في شاشة الموجة)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = reasonDraft, onValueChange = { reasonDraft = it }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(6.dp))
                Button(onClick = { vm.setReasonCard(reasonDraft) }, shape = RoundedCornerShape(12.dp)) { Text("حفظ كارت السبب") }
            }
        }

        item(key = "backup") {
            SectionCard {
                Text("نسخة احتياطية مشفّرة (AES-256-GCM)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = backupPass,
                    onValueChange = { backupPass = it },
                    label = { Text("كلمة مرور التشفير (4 أحرف فأكثر)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = vm.exportEncryptedBackup(backupPass)
                                res.onSuccess { bytes ->
                                    val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                                    val file = File(dir, "rafeek_backup_${state.todayKey}.rfk")
                                    file.writeBytes(bytes)
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/octet-stream"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "حفظ النسخة المشفّرة"))
                                    statusMsg = "تم تجهيز النسخة المشفّرة"
                                }.onFailure { statusMsg = "أدخل كلمة مرور من 4 أحرف على الأقل" }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("تصدير مشفّر") }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("استيراد مشفّر")
                    }
                }
                statusMsg?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        item(key = "wipe") {
            SectionCard {
                Text("حذف كامل للبيانات المحلية", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(6.dp))
                Button(onClick = { confirmWipe = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), shape = RoundedCornerShape(12.dp)) {
                    Text("حذف كل شيء من الجهاز")
                }
            }
        }

        item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
    }

    if (showDisablePinDialog) {
        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text("تأكيد رمز PIN الحالي") },
            text = {
                Column {
                    OutlinedTextField(
                        value = currentPinCheck,
                        onValueChange = { if (it.length <= 8) { currentPinCheck = it; pinDisableError = null } },
                        label = { Text("رمز PIN الحالي") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    pinDisableError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (SecurityManager.verifyPin(currentPinCheck, state.prefs.pinHash, state.prefs.pinSalt)) {
                        vm.disablePin()
                        showDisablePinDialog = false
                    } else {
                        pinDisableError = "الرمز الحالي غير صحيح"
                    }
                }) { Text("إيقاف القفل") }
            },
            dismissButton = {
                TextButton(onClick = { showDisablePinDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("تأكيد الحذف الكامل") },
            text = { Text("سيتم حذف جميع السجلات والتسجيلات الصوتية والإعدادات من هذا الجهاز نهائيًا.") },
            confirmButton = {
                TextButton(onClick = { vm.wipeAllData(); confirmWipe = false }) {
                    Text("حذف نهائي", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
