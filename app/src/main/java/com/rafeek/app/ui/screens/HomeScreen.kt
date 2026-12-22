package com.rafeek.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.CalmGrowthVisual
import com.rafeek.app.ui.components.MetricTile
import com.rafeek.app.ui.components.SectionCard
import java.time.LocalTime

@Composable
fun HomeScreen(
    state: RafeekUiState,
    vm: RafeekViewModel,
    onOpenWave: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenJourney: () -> Unit,
    onOpenCompanion: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val today = state.todayCheckIn
    var showDua by remember { mutableStateOf(false) }
    var taskDraft by remember(today.singleFocusTask) { mutableStateOf(today.singleFocusTask) }
    var sleepDraft by remember(today.sleepHours) { mutableFloatStateOf(today.sleepHours ?: 7f) }
    var moodDraft by remember(today.moodScore) { mutableStateOf(today.moodScore ?: 3) }

    val inWindow = ProtectionWindowEngine.isInsideWindow(
        LocalTime.now().hour,
        LocalTime.now().minute,
        ProtectionWindowConfig(
            enabled = state.prefs.protectionWindowEnabled,
            startHour = state.prefs.protectionStartHour,
            startMinute = state.prefs.protectionStartMinute,
            endHour = state.prefs.protectionEndHour,
            endMinute = state.prefs.protectionEndMinute
        )
    )
    val activeMode = StaticArabicContent.LIFE_MODES.firstOrNull { it.key == state.prefs.activeLifeMode }
        ?: StaticArabicContent.LIFE_MODES.first()
    val unackedTampers = state.tamperEvents.count { !it.acknowledged }
    val pendingWeaken = state.weakenRequests.count { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "لليوم فقط",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.todayKey}  •  وضع: ${activeMode.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onOpenCompanion) {
                        Icon(Icons.Rounded.People, contentDescription = "الرفيق", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Giant Wave Emergency Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onOpenWave),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "موجة دلوقتي",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "90 ثانية تنفس، عجلة مشاعر، رسالتك الصوتية، وتمديد 20 دقيقة عند الشدة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Waves,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }

        // Calm Growth Tree Visual + No-reset cumulative counters
        item {
            SectionCard {
                CalmGrowthVisual(
                    cumulativeDays = state.metrics.cumulativeProtectiveDays,
                    wavesSurvived = state.metrics.totalWavesSurvived
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "أيام حامية تراكمية",
                        value = "${state.metrics.cumulativeProtectiveDays}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "موجات نجت",
                        value = "${state.metrics.totalWavesSurvived}",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "التزام",
                        value = "${state.metrics.commitmentPercent}%",
                        accent = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "لا يوجد عدّاد يتصفر هنا — كل خطوة صادقة تبقى وتبني جذورك.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Status alerts (Protection window / pending weaken / tamper)
        if (inWindow || pendingWeaken > 0 || unackedTampers > 0) {
            item {
                SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                    if (inWindow) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Nightlight, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.size(8.dp))
                            Text("نافذة الحماية الليلية نشطة الآن.", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (pendingWeaken > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "يوجد $pendingWeaken طلب إضعاف في انتظار مهلة 24 ساعة — سيظهر في جردك المسائي.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (unackedTampers > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "تم رصد $unackedTampers تنبيه حماية جديد (راجع تبويب الحماية).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // Morning Renewal & Daily Covenant
        item {
            SectionCard(modifier = Modifier.animateContentSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("التجديد الصباحي", style = MaterialTheme.typography.titleLarge)
                    if (today.morningRenewed) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = today.morningRenewed,
                        onCheckedChange = { vm.updateTodayCheckIn { c -> c.copy(morningRenewed = it) } }
                    )
                    Text("أجدّد نيتي لله — لليوم فقط، مع الأخذ بالأسباب")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = today.dailyCovenantSigned,
                        onCheckedChange = { vm.updateTodayCheckIn { c -> c.copy(dailyCovenantSigned = it) } }
                    )
                    Text("عقد اليوم: عند أول موجة أضغط «موجة دلوقتي» قبل أي قرار")
                }
                Text(
                    text = if (showDua) "إخفاء دعاء اليوم" else "اقرأ دعاء الصباح",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clickable {
                            showDua = !showDua
                            if (showDua) vm.updateTodayCheckIn { c -> c.copy(morningDuaRead = true) }
                        }
                        .padding(vertical = 6.dp)
                )
                AnimatedVisibility(visible = showDua) {
                    Text(
                        text = StaticArabicContent.MORNING_DUA,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    )
                }
            }
        }

        // Single Focus Task (Busy day protects)
        item {
            SectionCard {
                Text("مهمة واحدة لليوم المشغول", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "التخطيط الزائد يرهق — اختَر خطوة واحدة ملموسة تحمي يومك.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = taskDraft,
                    onValueChange = { taskDraft = it },
                    placeholder = { Text("مثال: مذاكرة ساعة ونصف + مشي العصر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = today.singleFocusDone,
                            onCheckedChange = { done ->
                                vm.updateTodayCheckIn { c -> c.copy(singleFocusTask = taskDraft, singleFocusDone = done) }
                            }
                        )
                        Text("أنجزتها")
                    }
                    Button(
                        onClick = { vm.updateTodayCheckIn { c -> c.copy(singleFocusTask = taskDraft) } },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("حفظ")
                    }
                }
            }
        }

        // Sleep & Mood + Pre-risk 19:30 check
        item {
            SectionCard {
                Text("النوم والمزاج وفحص المساء", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("ساعات النوم الليلة الماضية: ${String.format("%.1f", sleepDraft)} س", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = sleepDraft,
                    onValueChange = { sleepDraft = it },
                    valueRange = 2f..12f,
                    steps = 19,
                    onValueChangeFinished = {
                        vm.updateTodayCheckIn { c -> c.copy(sleepHours = sleepDraft) }
                    }
                )
                Text("المزاج العام (1–5):", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { m ->
                        FilterChip(
                            selected = moodDraft == m,
                            onClick = {
                                moodDraft = m
                                vm.updateTodayCheckIn { c -> c.copy(moodScore = m) }
                            },
                            label = { Text("$m") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = today.preRiskChecked,
                        onCheckedChange = { vm.updateTodayCheckIn { c -> c.copy(preRiskChecked = it) } }
                    )
                    Text("فحص 19:30: الشاحن بعيد، خطة الليل جاهزة، الحظر نشط")
                }
                state.metrics.learnedPeakRiskHour?.let { peak ->
                    val preHour = (peak - 1 + 24) % 24
                    Text(
                        text = "أكثر ساعة مسجلة لموجاتك: $peak:00 — تنبيه التهيئة مضبوط عند $preHour:15 (قبلها بـ45 دقيقة).",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Quick Shortcuts to Inventory, Journey, Companion
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard("الجرد المسائي\nوالعميق", Icons.Rounded.EditNote, Modifier.weight(1f), onOpenInventory)
                QuickActionCard("رحلة\nوكبسولات", Icons.Rounded.AutoStories, Modifier.weight(1f), onOpenJourney)
                QuickActionCard("الرفيق\nوالتقرير", Icons.Rounded.Favorite, Modifier.weight(1f), onOpenCompanion)
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2
            )
        }
    }
}
