package com.rafeek.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rafeek.app.core.content.EmotionCategory
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.ArabicEmotionWheel
import com.rafeek.app.ui.components.BreathingWaveOrb
import com.rafeek.app.ui.components.CalmTasbihCard
import com.rafeek.app.ui.components.FocusRippleGame
import com.rafeek.app.ui.components.SectionCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var totalSeconds by remember { mutableIntStateOf(90) }
    var secondsLeft by remember { mutableIntStateOf(90) }
    var isRunning by remember { mutableStateOf(false) }
    var isExtended by remember { mutableStateOf(false) }

    var selectedCat by remember { mutableStateOf<EmotionCategory?>(null) }
    var selectedSub by remember { mutableStateOf("") }
    var selectedTool by remember(state.rankedWaveTools) { mutableStateOf(state.rankedWaveTools.firstOrNull() ?: "تنفس 4-4-6-2") }
    var postRelief by remember { mutableFloatStateOf(4f) }
    var shortNote by remember { mutableStateOf("") }
    var painNote by remember { mutableStateOf("") }
    var voiceNote by remember { mutableStateOf("") }
    var falsePromise by remember { mutableStateOf("") }
    var showGame by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val res = vm.voiceManager.startRecording("self_wave")
            isRecording = res.isSuccess
            res.onFailure {
                vm.notifyUser("تعذّر بدء التسجيل الصوتي على هذا الجهاز")
            }
        } else {
            vm.notifyUser("يلزم السماح بصلاحية الميكروفون لتسجيل الرسالة الصوتية")
        }
    }

    LaunchedEffect(isRunning, secondsLeft) {
        if (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft == 0) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isRunning = false
            }
        }
    }

    val phaseText = when {
        !isRunning && secondsLeft == 0 -> "عدّت الموجة — برافو!"
        !isRunning -> "اضغط بدء للتنفس"
        (secondsLeft % 16) >= 12 -> "شهيق هادئ..."
        (secondsLeft % 16) >= 8 -> "اثبت بلطف..."
        (secondsLeft % 16) >= 2 -> "زفير بطيء..."
        else -> "سكينة لحظة..."
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Text("موجة دلوقتي", style = MaterialTheme.typography.displaySmall)
            Text(
                "التأجيل إنجاز. 90 ثانية قد تكفي لكسر الاندفاع، وحتى التأجيل وحده إنجاز.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item(key = "pen_phone") {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Text("قلم وتليفون — فورًا، قبل أي حاجة", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text("فرّغ الثلاثة ومتشيلش القلم لحد ما تهدأ. وبعدها كلّم إنسان أمين.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = painNote, onValueChange = { painNote = it }, label = { Text("الألم الحقيقي دلوقتي إيه؟") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = voiceNote, onValueChange = { voiceNote = it }, label = { Text("الصوت الداخلي بيقول إيه؟") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = falsePromise, onValueChange = { falsePromise = it }, label = { Text("الوعد الزائف إيه؟") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(10.dp))
                Button(onClick = { vm.shareTextSystem("سلام يا رفيق، أنا في موجة دلوقتي ومحتاج دقيقتين كلام أو دعوة منك. مش عايز أعديها لوحدي.") }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) { Text("راسل الرفيق دلوقتي — وقت اللهفة") }
            }
        }

        item(key = "orb") {
            SectionCard {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    BreathingWaveOrb(
                        secondsLeft = secondsLeft,
                        totalSeconds = totalSeconds,
                        isRunning = isRunning,
                        phaseText = phaseText
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (secondsLeft == 0) secondsLeft = totalSeconds
                                isRunning = !isRunning
                            },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(if (isRunning) "إيقاف مؤقت" else "ابدأ التنفس")
                        }
                        OutlinedButton(
                            onClick = {
                                isExtended = true
                                totalSeconds = 20 * 60
                                secondsLeft = 20 * 60
                                isRunning = true
                                showGame = true
                            },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text("تمديد 20 د")
                        }
                    }
                }
            }
        }

        item(key = "reason") {
            SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                Text("كارت السبب — لماذا أختار التعافي؟", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(6.dp))
                Text(state.prefs.reasonCardText, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (isRecording) {
                                val path = vm.voiceManager.stopRecording()
                                isRecording = false
                                if (path != null) vm.setSelfVoicePath(path)
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val res = vm.voiceManager.startRecording("self_wave")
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
                        Spacer(Modifier.size(6.dp))
                        Text(if (isRecording) "إيقاف وحفظ" else "سجّل رسالة لنفسك")
                    }
                    if (state.prefs.selfVoicePath.isNotBlank()) {
                        Button(
                            onClick = {
                                if (isPlaying) { vm.voiceManager.stopPlaying(); isPlaying = false }
                                else { isPlaying = true; vm.voiceManager.play(state.prefs.selfVoicePath) { isPlaying = false } }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text(if (isPlaying) "إيقاف" else "اسمع صوتك")
                        }
                    }
                }
            }
        }

        // Feature #3: Calm digital Tasbih (haptic Istighfar / Dhikr)
        item(key = "tasbih") {
            CalmTasbihCard()
        }

        item(key = "wheel") {
            SectionCard {
                Text("سمِّ الشعور الحقيقي (عجلة المشاعر)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                ArabicEmotionWheel(
                    categories = StaticArabicContent.EMOTION_WHEEL,
                    selectedCategory = selectedCat,
                    selectedSubFeeling = selectedSub,
                    onSelectCategory = { selectedCat = it; selectedSub = "" },
                    onSelectSubFeeling = { selectedSub = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "tools") {
            SectionCard {
                Text("الأدوات (مرتّبة بما ينجح معك)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.rankedWaveTools.forEach { tool ->
                        FilterChip(
                            selected = selectedTool == tool,
                            onClick = {
                                selectedTool = tool
                                if (tool.contains("تركيز")) showGame = true
                            },
                            label = { Text(tool) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "عند الشدة: وضوء وماء بارد ← ركعتان ← حركة دقيقتين ← اخرج من الغرفة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(visible = showGame) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        FocusRippleGame()
                    }
                }
            }
        }

        item(key = "wrapup") {
            SectionCard {
                Text("توثيق سريع بعد الموجة", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("مستوى الهدوء الآن: ${postRelief.toInt()} / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = postRelief, onValueChange = { postRelief = it }, valueRange = 1f..5f, steps = 3)
                OutlinedTextField(
                    value = shortNote,
                    onValueChange = { shortNote = it },
                    label = { Text("سطر قصير (اختياري): إيه اللي ساعدني؟") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val emotionLabel = listOfNotNull(selectedCat?.name, selectedSub.ifBlank { null })
                                .joinToString(" - ")
                                .ifBlank { "غير محدد" }
                            vm.logWave(
                                emotion = emotionLabel,
                                toolUsed = selectedTool,
                                durationSec = (totalSeconds - secondsLeft).coerceAtLeast(30),
                                survived = true,
                                extended = isExtended,
                                postRelief = postRelief.toInt(),
                                note = listOf(
                                    painNote.takeIf { it.isNotBlank() }?.let { "الألم: $it" },
                                    voiceNote.takeIf { it.isNotBlank() }?.let { "الصوت: $it" },
                                    falsePromise.takeIf { it.isNotBlank() }?.let { "الوعد الزائف: $it" },
                                    shortNote.takeIf { it.isNotBlank() }
                                ).filterNotNull().joinToString(" | ")
                            )
                            shortNote = ""; painNote = ""; voiceNote = ""; falsePromise = ""
                            secondsLeft = 90
                            totalSeconds = 90
                            isRunning = false
                            isExtended = false
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("عدّت بسلام — سجّلها", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val emo = selectedCat?.name ?: "ضغط وموجة"
                            vm.shareTextSystem("سلام يا رفيق، عدّيت بموجة ($emo) دلوقتي وأخذت 90 ثانية تنفس. محتاج دقيقتين كلام أو دعوة منك.")
                        },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "مشاركة للرفيق")
                    }
                }
            }
        }

        item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
    }
}
