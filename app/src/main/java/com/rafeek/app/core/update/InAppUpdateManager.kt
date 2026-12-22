package com.rafeek.app.core.update

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.rafeek.app.BuildConfig
import com.rafeek.app.R
import com.rafeek.app.guardian.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data object UpToDate : UpdateUiState()
    data class Available(
        val versionName: String,
        val notes: String,
        val apkDownloadUrl: String
    ) : UpdateUiState()
    data class Downloading(
        val versionName: String,
        val progress: Float,
        val percent: Int
    ) : UpdateUiState()
    data class ReadyToInstall(
        val versionName: String,
        val apkFile: File
    ) : UpdateUiState()
    data class Error(val messageAr: String) : UpdateUiState()
}

/**
 * Minimal, opt-in GitHub Releases in-app updater.
 * NEVER sends any recovery data, logs, or identifiers — only a plain GET to the public release API.
 */
object InAppUpdateManager {

    private const val NOTIF_ID = 5050
    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val r = remoteTag.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val c = currentVersion.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    suspend fun checkForUpdate(context: Context, githubRepo: String) = withContext(Dispatchers.IO) {
        val repo = githubRepo.trim().removePrefix("https://github.com/").trim('/')
        if (!repo.contains('/')) {
            _state.value = UpdateUiState.Error("اكتب اسم المستودع بصيغة owner/repo في الإعدادات.")
            return@withContext
        }
        _state.value = UpdateUiState.Checking
        runCatching {
            val conn = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Rafeek-Android-Updater")
            }
            val code = conn.responseCode
            if (code != 200) {
                error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            val notes = json.optString("body", "").take(220)
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        break
                    }
                }
            }
            if (tag.isNotBlank() && isNewerVersion(tag, BuildConfig.VERSION_NAME) && apkUrl.isNotBlank()) {
                _state.value = UpdateUiState.Available(tag, notes, apkUrl)
                NotificationHelper.showDiscreetNotification(
                    context = context,
                    id = NOTIF_ID,
                    channelId = NotificationHelper.CH_REMINDERS,
                    title = "تحديث جديد متاح ($tag)",
                    body = "افتح التطبيق للتحميل المباشر والتثبيت دون مغادرة رفيق."
                )
            } else {
                _state.value = UpdateUiState.UpToDate
            }
        }.onFailure {
            _state.value = UpdateUiState.Error("تعذر فحص التحديثات الآن — تأكد من الاتصال واسم المستودع.")
        }
    }

    suspend fun downloadAndPrepareInstall(
        context: Context,
        versionName: String,
        apkUrl: String
    ) = withContext(Dispatchers.IO) {
        NotificationHelper.ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val outDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(outDir, "rafeek-$versionName.apk")

        _state.value = UpdateUiState.Downloading(versionName, 0f, 0)
        runCatching {
            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Rafeek-Android-Updater")
            }
            val total = conn.contentLengthLong.coerceAtLeast(-1L)
            var downloaded = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                _state.value = UpdateUiState.Downloading(versionName, pct / 100f, pct)
                                val n = NotificationCompat.Builder(context, NotificationHelper.CH_REMINDERS)
                                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                                    .setContentTitle("جارٍ تحميل تحديث رفيق $versionName")
                                    .setContentText("$pct%")
                                    .setProgress(100, pct, false)
                                    .setOngoing(true)
                                    .setOnlyAlertOnce(true)
                                    .build()
                                nm.notify(NOTIF_ID, n)
                            }
                        }
                    }
                }
            }
            conn.disconnect()
            nm.cancel(NOTIF_ID)
            _state.value = UpdateUiState.ReadyToInstall(versionName, outFile)
            installApk(context, outFile)
        }.onFailure {
            nm.cancel(NOTIF_ID)
            _state.value = UpdateUiState.Error("فشل تحميل ملف التحديث. حاول مرة أخرى.")
        }
    }

    fun installApk(context: Context, apkFile: File) {
        if (!apkFile.exists()) return
        runCatching {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
