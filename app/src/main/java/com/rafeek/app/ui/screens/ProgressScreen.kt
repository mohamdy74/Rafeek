package com.rafeek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rafeek.app.domain.SlipRecordState
import com.rafeek.app.domain.SlipUndoEngine
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.CalmGrowthVisual
import com.rafeek.app.ui.components.CompassionateHeatmap
import com.rafeek.app.ui.components.DescriptiveRiskHeatmap
import com.rafeek.app.ui.components.MetricTile
import com.rafeek.app.ui.components.SectionCard

@Composable
fun ProgressScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    var slipTriggerDraft by remember { mutableStateOf("") }
    var showSlipForm by remember { mutableStateOf(false) }

    val latestSlip = state.allSlips.firstOrNull { !it.undone }
    val nowMs = System.currentTimeMillis()
    val canUndoLatest = latestSlip != null && SlipUndoEngine.canUndo(
        SlipRecordState(latestSlip.id, latestSlip.timestampMs, latestSlip.undone),
        nowMs
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("التقدم والارتباطات", style = MaterialTheme.typography.displaySmall)
            Text("مقاييس تراكمية لا تتصفر — التقدم رحلة جذور لا رقم ينهار.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Calm Visual + Cumulative metrics
        item {
            SectionCard {
                CalmGrowthVisual(
                    cumulativeDays = state.metrics.cumulativeProtectiveDays,
                    wavesSurvived = state.metrics.totalWavesSurvived
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("أيام حامية", "${state.metrics.cumulativeProtectiveDays}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricTile("موجات نجت", "${state.metrics.totalWavesSurvived}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    MetricTile("التزام", "${state.metrics.commitmentPercent}%", MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                val hoursReclaimed = state.metrics.estimatedMinutesReclaimed / 60
                Text(
                    "وقت محمي تقديري تقريبي: $hoursReclaimed ساعة — رقم وصفي للتشجيع لا قياس دقيق، والأهم أيامك الحامية التراكمية اللي مبتتصفرش.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                state.metrics.bestToolName?.let {
                    Text("أكثر أداة نجحت معك حتى الآن: $it", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Compassionate Habit Heatmap
        item {
            SectionCard {
                Text("خريطة العادات الحامية (آخر 28 يومًا)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                CompassionateHeatmap(cells = state.heatmapCells)
            }
        }

        // Descriptive Hour x Day Risk Heatmap (NO invented score)
        item {
            SectionCard {
                Text("توزيع الموجات بالساعة واليوم (وصفي)", style = MaterialTheme.typography.titleLarge)
                Text("يُظهر الأوقات الأكثر تكرارًا فعليًا في سجلك دون أي سكور خطر مخترع.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                DescriptiveRiskHeatmap(matrix = state.correlations.hourByDayCounts)
                Spacer(Modifier.height(8.dp))
                val shortS = state.correlations.avgWavesAfterShortSleep
                val restedS = state.correlations.avgWavesAfterRestedSleep
                if (shortS != null || restedS != null) {
                    Text(
                        "ارتباط النوم والموجات: متوسط الموجات بعد نوم <6 س = ${shortS?.let { String.format("%.1f", it) } ?: "—"} | بعد نوم ≥6 س = ${restedS?.let { String.format("%.1f", it) } ?: "—"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Post-Slip 24h Plan + 30-min Undo
        item {
            SectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                Text("ما بعد الزلة (خطة 24 ساعة وتراجع 30 دقيقة)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                if (latestSlip != null) {
                    if (canUndoLatest) {
                        val remMin = (SlipUndoEngine.remainingUndoSeconds(
                            SlipRecordState(latestSlip.id, latestSlip.timestampMs, latestSlip.undone),
                            nowMs
                        ) / 60) + 1
                        OutlinedButton(
                            onClick = { vm.undoSlipIfAllowed(latestSlip) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("سُجِّلت بالخطأ؟ تراجع (متبقي ~$remMin دقيقة)")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    SlipUndoEngine.postSlip24hSteps.forEach { step ->
                        val checked = when (step.key) {
                            "tawbah" -> latestSlip.tawbahDone
                            "close_gap" -> latestSlip.gapClosed
                            "autopsy" -> latestSlip.autopsyDone
                            else -> latestSlip.basicsDone
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { vm.updateSlipStep(latestSlip, step.key.replace("close_gap", "gap"), it) }
                            )
                            Column {
                                Text(step.titleAr, style = MaterialTheme.typography.titleMedium)
                                Text(step.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (!showSlipForm) {
                    OutlinedButton(onClick = { showSlipForm = true }, shape = RoundedCornerShape(12.dp)) {
                        Text("تسجيل زلة والبدء بخطة الرجوع")
                    }
                } else {
                    OutlinedTextField(
                        value = slipTriggerDraft,
                        onValueChange = { slipTriggerDraft = it },
                        label = { Text("ما الثغرة أو السياق؟ (بلا جلد)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.logSlip(slipTriggerDraft)
                                slipTriggerDraft = ""
                                showSlipForm = false
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("تسجيل وفتح الخطة") }
                        OutlinedButton(onClick = { showSlipForm = false }) { Text("إلغاء") }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
