package com.rafeek.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.core.security.SecurityManager
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard

@Composable
fun InventoryScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("DAILY") } // DAILY or DEEP
    var hardDayMode by remember(state.todayCheckIn.hardDayMode) { mutableStateOf(state.todayCheckIn.hardDayMode) }
    var eveningText by remember(state.todayCheckIn.eveningNoteEncrypted) {
        mutableStateOf(SecurityManager.decryptLocal(state.todayCheckIn.eveningNoteEncrypted))
    }
    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val res = vm.voiceManager.startRecording("evening_${state.todayKey}")
            isRecording = res.isSuccess
            res.onFailure { vm.notifyUser("تعذّر بدء التسجيل الصوتي على هذا الجهاز") }
        } else {
            vm.notifyUser("يلزم السماح بصلاحية الميكروفون لتسجيل الجرد الصوتي")
        }
    }

    // Resume deep inventory from last saved axis
    val lastAxisKey = remember(state.prefs.lastDeepInventoryPromptKey) {
        StaticArabicContent.DEEP_AXES.firstOrNull { axis ->
            axis.prompts.any { it.first == state.prefs.lastDeepInventoryPromptKey }
        }?.key ?: StaticArabicContent.DEEP_AXES.first().key
    }
    var selectedAxisKey by remember(lastAxisKey) { mutableStateOf(lastAxisKey) }
    val selectedAxis = StaticArabicContent.DEEP_AXES.first { it.key == selectedAxisKey }

    val pendingWeakenToday = state.weakenRequests.filter { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("الجرد اليومي والعميق", style = MaterialTheme.typography.displaySmall)
            Text("جرد هادئ لا جلد — قلم وتليفون لفهم نفسك لا لمعاقبتها.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "DAILY", onClick = { tab = "DAILY" }, label = { Text("الجرد المسائي") })
                FilterChip(selected = tab == "DEEP", onClick = { tab = "DEEP" }, label = { Text("الجرد العميق") })
            }
        }

        if (tab == "DAILY") {
            if (pendingWeakenToday.isNotEmpty()) {
                item {
                    SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                        Text("طلبات إضعاف ظهرت اليوم للمراجعة:", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        pendingWeakenToday.forEach { r ->
                            Text("• ${r.label} (قيد مهلة 24 ساعة)", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("نسخة اليوم الصعب", style = MaterialTheme.typography.titleMedium)
                            Text("لو طاقتك قليلة اليوم: سطر واحد يكفي تمامًا.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = hardDayMode, onCheckedChange = { hardDayMode = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (hardDayMode) "سؤال واحد فقط: ما الشيء الصغير الذي تحمد الله عليه اليوم، وما خطوة الراحة الليلة؟"
                        else "جرد منظم اختياري — اكتب باختصار:\n• امتنانات (حاول 7):\n• سلبيات/تحديات (حاول 7 بلا جلد):\n• مخاوف:\n• استياءات:\n• اشتياقات/رغبات هروب:\n• خطوة بسيطة للغد:\nومراجعة أسبوعية: إيه اللي نجح معايا الأسبوع ده؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = eveningText,
                        onValueChange = { eveningText = it },
                        minLines = if (hardDayMode) 2 else 5,
                        placeholder = { Text("اكتب بحرية — محفوظ محليًا ومشفرًا فقط...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { vm.saveEveningNote(eveningText, hardDayMode) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("حفظ الجرد") }
                        OutlinedButton(
                            onClick = {
                                if (isRecording) {
                                    val path = vm.voiceManager.stopRecording()
                                    isRecording = false
                                    if (path != null) vm.saveEveningVoicePath(path)
                                } else {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (ok) {
                                        val res = vm.voiceManager.startRecording("evening_${state.todayKey}")
                                        isRecording = res.isSuccess
                                        res.onFailure { vm.notifyUser("تعذّر بدء التسجيل الصوتي على هذا الجهاز") }
                                    } else {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text(if (isRecording) "إيقاف" else "صوت")
                        }
                    }
                    state.todayCheckIn.eveningVoicePath?.let { voicePath ->
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (isPlaying) { vm.voiceManager.stopPlaying(); isPlaying = false }
                                else { isPlaying = true; vm.voiceManager.play(voicePath) { isPlaying = false } }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text(if (isPlaying) "إيقاف التسجيل" else "استمع لتسجيل اليوم")
                        }
                    }
                }
            }
        } else {
            item {
                SectionCard {
                    Text("محاور الجرد العميق (يُستكمل من حيث توقفت)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    StaticArabicContent.DEEP_AXES.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { axis ->
                                FilterChip(
                                    selected = selectedAxisKey == axis.key,
                                    onClick = { selectedAxisKey = axis.key },
                                    label = { Text(axis.title) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Text(selectedAxis.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(10.dp))
                    selectedAxis.prompts.forEach { (promptKey, question) ->
                        val existingEnc = state.deepInventory.firstOrNull { it.promptKey == promptKey }?.answerEncrypted ?: ""
                        var draft by remember(promptKey, existingEnc) {
                            mutableStateOf(SecurityManager.decryptLocal(existingEnc))
                        }
                        Text(question, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            minLines = 3,
                            placeholder = { Text("اكتب بهدوء وصدق...") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { vm.saveDeepAnswer(selectedAxis.key, promptKey, draft) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("حفظ هذه الإجابة") }
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
