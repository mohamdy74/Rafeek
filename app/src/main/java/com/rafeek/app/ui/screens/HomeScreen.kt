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
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.CalmGrowthVisual
import com.rafeek.app.ui.components.MetricTile
import com.rafeek.app.ui.components.SectionCard
import com.rafeek.app.ui.components.UpdateDownloadBanner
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
    val updateState by vm.updateState.collectAsStateWithLifecycle()

    var showDua by remember { mutableStateOf(false) }
    var taskDraft by remember(today.singleFocusTask) { mutableStateOf(today.singleFocusTask) }
    var sleepDraft by remember(today.sleepHours) { mutableFloatStateOf(today.sleepHours ?: 7f) }
    var moodDraft by remember(today.moodScore) { mutableIntStateOf(today.moodScore ?: 3) }

    // 3-minute bedtime checklist state
    val nowHour = remember { LocalTime.now().hour }
    val isBedtimeHours = nowHour >= 22 || nowHour < 4
    var bedCheck1 by remember { mutableStateOf(false) }
    var bedCheck2 by remember { mutableStateOf(false) }
    var bedCheck3 by remember { mutableStateOf(false) }

    val inWindow = remember(state.prefs.protectionWindowEnabled, state.prefs.protectionStartHour, state.prefs.protectionEndHour) {
        val now = LocalTime.now()
        ProtectionWindowEngine.isInsideWindow(
            now.hour,
            now.minute,
            ProtectionWindowConfig(
                enabled = state.prefs.protectionWindowEnabled,
                startHour = state.prefs.protectionStartHour,
                startMinute = state.prefs.protectionStartMinute,
                endHour = state.prefs.protectionEndHour,
                endMinute = state.prefs.protectionEndMinute
            )
        )
    }
    val activeMode = remember(state.prefs.activeLifeMode) {
        StaticArabicContent.LIFE_MODES.firstOrNull { it.key == state.prefs.activeLifeMode }
            ?: StaticArabicContent.LIFE_MODES.first()
    }
    val unackedTampers = remember(state.tamperEvents) { state.tamperEvents.count { !it.acknowledged } }
    val pendingWeaken = remember(state.weakenRequests) { state.weakenRequests.count { it.status == "PENDING" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item(key = "header") {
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
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                        IconButton(onClick = onOpenCompanion) {
                            Icon(Icons.Rounded.People, contentDescription = "الرفيق", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // In-App Update Download Banner (animated download icon + live progress bar)
        item(key = "update_banner") {
            UpdateDownloadBanner(
                updateState = updateState,
                onStartDownload = { ver, url -> vm.startUpdateDownload(ver, url) },
                onInstallNow = { vm.installReadyUpdate() }
            )
        }

        // Giant Wave Emergency Card
        item(key = "wave_cta") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenWave),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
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
                                text = "90 ثانية تنفس، عجلة مشاعر، رسالتك الصوتية، سبحة وتمديد 20 دقيقة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        Box(
                            modifier = Modifier.size(58.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Waves, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }

        // Feature #4: Smart Tool Suggestion Card based on hour & user logs
        item(key = "smart_tool") {
            SectionCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                padding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenWave),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.size(38.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.size(10.dp))
                        Column {
                            Text("اقتراح ذكي لهذا الوقت: ${state.suggestedTool.toolName}", style = MaterialTheme.typography.titleMedium)
                            Text(state.suggestedTool.reasonAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Feature #5: 3-Minute Bedtime Plan (highlighted at night 22:00–03:59)
        item(key = "bedtime_plan") {
            SectionCard(
                containerColor = if (isBedtimeHours) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (isBedtimeHours) "خطة 3 دقائق قبل النوم (وقت النوم الآن)" else "خطة 3 دقائق قبل النوم",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bedCheck1, onCheckedChange = { bedCheck1 = it })
                    Text("إبعاد الهاتف والشاحن خارج متناول السرير", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bedCheck2, onCheckedChange = { bedCheck2 = it })
                    Text("التأكد أن نافذة الحماية الليلية نشطة", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = bedCheck3,
                        onCheckedChange = {
                            bedCheck3 = it
                            if (it) vm.updateTodayCheckIn { c -> c.copy(preRiskChecked = true) }
                        }
                    )
                    Text("سطر حمد وشكر واحد قبل إغلاق العين", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Lush Dawn Olive Tree + Cumulative No-Reset Counters
        item(key = "growth") {
            SectionCard(padding = 14.dp) {
                CalmGrowthVisual(
                    cumulativeDays = state.metrics.cumulativeProtectiveDays,
                    wavesSurvived = state.metrics.totalWavesSurvived
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("أيام حامية تراكمية", "${state.metrics.cumulativeProtectiveDays}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricTile("موجات نجت", "${state.metrics.totalWavesSurvived}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    MetricTile("التزام", "${state.metrics.commitmentPercent}%", MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "لا يوجد عدّاد يتصفر هنا — كل خطوة صادقة تبقى وتبني جذورك.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (inWindow || pendingWeaken > 0 || unackedTampers > 0) {
            item(key = "alerts") {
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
                        Text("يوجد $pendingWeaken طلب إضعاف في انتظار مهلة 24 ساعة.", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (unackedTampers > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text("تم رصد $unackedTampers تنبيه حماية جديد (راجع تبويب الحماية).", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }

        // Morning Renewal
        item(key = "morning") {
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
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = today.morningRenewed, onCheckedChange = { vm.updateTodayCheckIn { c -> c.copy(morningRenewed = it) } })
                    Text("أجدّد نيتي لله — لليوم فقط، مع الأخذ بالأسباب", style = MaterialTheme.typography.bodyLarge)
                }
                Text("يا رب ساعدني أبطل النهارده — لليوم فقط.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(6.dp))
                Text("أنا جاي منين؟ افتكر خسائرك في: " + StaticArabicContent.LOSS_DOMAINS.joinToString("، ") + " — تذكُّر بلا جلد، عشان متنساش تمن الرجوع.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(StaticArabicContent.ROTATING_REMINDERS[java.time.LocalDate.now().dayOfYear % StaticArabicContent.ROTATING_REMINDERS.size], style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("فحص خماسية الإنذار: " + StaticArabicContent.HALT_CHECK.joinToString(" • ") + " — لو واحدة حاضرة، عالجها الأول.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = today.dailyCovenantSigned, onCheckedChange = { vm.updateTodayCheckIn { c -> c.copy(dailyCovenantSigned = it) } })
                    Text("عقد اليوم: عند أول موجة أضغط «موجة دلوقتي» قبل أي قرار", style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = if (showDua) "إخفاء دعاء اليوم" else "اقرأ دعاء الصباح",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            showDua = !showDua
                            if (showDua) vm.updateTodayCheckIn { c -> c.copy(morningDuaRead = true) }
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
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

        // Single Focus Task
        item(key = "single_task") {
            SectionCard {
                Text("مهمة واحدة لليوم المشغول", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = taskDraft,
                    onValueChange = { taskDraft = it },
                    placeholder = { Text("مثال: مذاكرة ساعة ونصف + مشي العصر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = today.singleFocusDone, onCheckedChange = { done -> vm.updateTodayCheckIn { c -> c.copy(singleFocusTask = taskDraft, singleFocusDone = done) } })
                        Text("أنجزتها", style = MaterialTheme.typography.bodyLarge)
                    }
                    Button(onClick = { vm.updateTodayCheckIn { c -> c.copy(singleFocusTask = taskDraft) } }, shape = RoundedCornerShape(12.dp)) {
                        Text("حفظ المهمة")
                    }
                }
            }
        }

        // Sleep & Mood
        item(key = "sleep_mood") {
            SectionCard {
                Text("النوم والمزاج وفحص المساء", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ساعات النوم الليلة الماضية", style = MaterialTheme.typography.bodyLarge)
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = "${String.format("%.1f", sleepDraft)} س",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Slider(
                    value = sleepDraft,
                    onValueChange = { sleepDraft = (it * 2f).toInt() / 2f },
                    valueRange = 2f..12f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    onValueChangeFinished = { vm.updateTodayCheckIn { c -> c.copy(sleepHours = sleepDraft) } }
                )
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { m ->
                        FilterChip(
                            selected = moodDraft == m,
                            onClick = {
                                moodDraft = m
                                vm.updateTodayCheckIn { c -> c.copy(moodScore = m) }
                            },
                            label = { Text("$m", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Shortcuts
        item(key = "shortcuts") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard("الجرد\nالمسائي والعميق", Icons.Rounded.EditNote, Modifier.weight(1f), onOpenInventory)
                QuickActionCard("رحلة\nوكبسولات", Icons.Rounded.AutoStories, Modifier.weight(1f), onOpenJourney)
                QuickActionCard("الرفيق\nوالتقرير", Icons.Rounded.Favorite, Modifier.weight(1f), onOpenCompanion)
            }
        }

        item(key = "bottom_pad") { Spacer(Modifier.height(16.dp)) }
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
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}
