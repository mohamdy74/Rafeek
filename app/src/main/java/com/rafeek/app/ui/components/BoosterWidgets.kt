package com.rafeek.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness5
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafeek.app.core.update.UpdateUiState
import com.rafeek.app.domain.PrayerScheduleConfig
import java.time.LocalTime

/**
 * Animated in-app update banner with Download icon & live progress bar.
 */
@Composable
fun UpdateDownloadBanner(
    updateState: UpdateUiState,
    onStartDownload: (versionName: String, url: String) -> Unit,
    onInstallNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showBanner = updateState is UpdateUiState.Available ||
        updateState is UpdateUiState.Downloading ||
        updateState is UpdateUiState.ReadyToInstall

    AnimatedVisibility(visible = showBanner, modifier = modifier) {
        val bounce = rememberInfiniteTransition(label = "dl_bounce")
        val offsetY by bounce.animateFloat(
            initialValue = -2f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "dl_y"
        )

        SectionCard(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        ) {
            when (updateState) {
                is UpdateUiState.Available -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = "تحديث",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.graphicsLayer { translationY = offsetY }
                                )
                            }
                            Spacer(Modifier.size(10.dp))
                            Column {
                                Text("تحديث جديد متاح (${updateState.versionName})", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "تحميل وتثبيت مباشر داخل التطبيق",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = { onStartDownload(updateState.versionName, updateState.apkDownloadUrl) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("تحميل") }
                    }
                }
                is UpdateUiState.Downloading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.graphicsLayer { translationY = offsetY }
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "جارٍ تحميل ${updateState.versionName} (${updateState.percent}%)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { updateState.progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
                is UpdateUiState.ReadyToInstall -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.InstallMobile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.size(8.dp))
                            Text("التحديث ${updateState.versionName} جاهز للتثبيت", style = MaterialTheme.typography.titleMedium)
                        }
                        Button(onClick = onInstallNow, shape = RoundedCornerShape(12.dp)) {
                            Text("تثبيت الآن")
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

/**
 * Calm digital Tasbih (Istighfar / Dhikr) with haptic feedback for Wave 20-min extension.
 */
@Composable
fun CalmTasbihCard(modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val phrases = remember {
        listOf(
            "أستغفر الله العظيم",
            "سبحان الله وبحمده",
            "لا إله إلا الله",
            "اللهم صلِّ على محمد"
        )
    }
    var phraseIdx by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(33) }

    SectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("سبحة هادئة للذكر والاستغفار", style = MaterialTheme.typography.titleLarge)
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = "تصفير",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { count = 0 }
                    .padding(6.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 100).forEach { t ->
                FilterChip(selected = target == t, onClick = { target = t }, label = { Text("$t") })
            }
            FilterChip(
                selected = false,
                onClick = { phraseIdx = (phraseIdx + 1) % phrases.size; count = 0 },
                label = { Text("تغيير الذكر") }
            )
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    count += 1
                    haptic.performHapticFeedback(
                        if (count == target) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                    )
                },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(
                modifier = Modifier.padding(vertical = 20.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = phrases[phraseIdx],
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$count / $target",
                    style = MaterialTheme.typography.displaySmall,
                    color = if (count >= target) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "اضغط هنا مع كل تسبيحة بهدوء",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class PrayerRowItem(
    val name: String,
    val hour: Int,
    val minute: Int,
    val icon: ImageVector
)

/**
 * Clean, balanced Egyptian Prayer Times card with 12-hour Arabic format & next prayer highlight.
 */
@Composable
fun PrayerTimesCard(
    schedule: PrayerScheduleConfig,
    onRecalculate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMinutes = remember {
        val now = LocalTime.now()
        now.hour * 60 + now.minute
    }
    val prayers = remember(schedule) {
        listOf(
            PrayerRowItem("الفجر", schedule.fajrHour, schedule.fajrMinute, Icons.Rounded.WbTwilight),
            PrayerRowItem("الظهر", schedule.dhuhrHour, schedule.dhuhrMinute, Icons.Rounded.WbSunny),
            PrayerRowItem("العصر", schedule.asrHour, schedule.asrMinute, Icons.Rounded.Brightness5),
            PrayerRowItem("المغرب", schedule.maghribHour, schedule.maghribMinute, Icons.Rounded.NightsStay),
            PrayerRowItem("العشاء", schedule.ishaHour, schedule.ishaMinute, Icons.Rounded.DarkMode)
        )
    }
    val nextPrayerIdx = remember(prayers, nowMinutes) {
        prayers.indexOfFirst { (it.hour * 60 + it.minute) > nowMinutes }.let { if (it == -1) 0 else it }
    }
    val nextPrayer = prayers[nextPrayerIdx]
    val diffMins = remember(nextPrayer, nowMinutes) {
        val target = nextPrayer.hour * 60 + nextPrayer.minute
        if (target > nowMinutes) target - nowMinutes else (1440 - nowMinutes) + target
    }

    SectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("مواقيت الصلاة — مصر (أوفلاين)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "الهيئة المصرية العامة للمساحة • القادمة: ${nextPrayer.name} بعد ${diffMins / 60} س ${diffMins % 60} د",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = "تحديث المواقيت",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onRecalculate)
                    .padding(6.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            prayers.forEachIndexed { idx, p ->
                val isNext = idx == nextPrayerIdx
                val bgColor = if (isNext) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
                val borderColor = if (isNext) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            p.icon,
                            contentDescription = null,
                            tint = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                            color = if (isNext) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isNext) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "القادمة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = formatArabic12Hour(p.hour, p.minute),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onRecalculate,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("حساب وتحديث التذكيرات تلقائيًا")
        }
    }
}

private fun formatArabic12Hour(hour24: Int, minute: Int): String {
    val period = if (hour24 < 12) "ص" else "م"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "${h12.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')} $period"
}
