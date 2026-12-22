package com.rafeek.app.domain

import java.time.LocalDate
import kotlin.math.roundToInt

enum class DayTone {
    UNLOGGED,
    PROTECTIVE_LIGHT,
    PROTECTIVE_STRONG,
    SLIP_NEUTRAL,
    SLIP_WITH_RETURN
}

data class DaySnapshot(
    val dateKey: String,
    val hasMorningRenewal: Boolean = false,
    val hasEveningInventory: Boolean = false,
    val hasSingleTaskDone: Boolean = false,
    val wavesSurvived: Int = 0,
    val sleepHours: Float? = null,
    val moodScore: Int? = null, // 1..5
    val activeSlipCount: Int = 0,
    val slipReturnActionDone: Boolean = false
)

data class WaveTimestamp(
    val dayOfWeekIso: Int, // 1=Mon .. 7=Sun
    val hour: Int,         // 0..23
    val survived: Boolean,
    val toolUsed: String,
    val postRelief: Int    // 1..5
)

data class HeatmapDayCell(
    val dateKey: String,
    val tone: DayTone,
    val labelAr: String
)

data class CumulativeMetrics(
    val totalDaysLogged: Int,
    val cumulativeProtectiveDays: Int, // NEVER resets to 0 on slip
    val totalWavesSurvived: Int,
    val commitmentPercent: Int,
    val avgRecoveryMinutes: Int?,
    val estimatedMinutesReclaimed: Int,
    val bestToolName: String?,
    val learnedPeakRiskHour: Int?
)

data class DescriptiveCorrelations(
    val avgWavesAfterShortSleep: Float?, // < 6h
    val avgWavesAfterRestedSleep: Float?, // >= 6h
    val avgMoodOnProtectiveDays: Float?,
    val avgMoodOnHardDays: Float?,
    val hourByDayCounts: List<List<Int>> // 7 rows (Sat..Fri) x 24 cols (0..23)
)

/**
 * Compassionate metrics engine:
 * - NO resetting counter on slip
 * - NO invented "risk score"
 * - Slip day is rendered NEUTRAL, highlighting return action
 */
object MetricsAndHeatmapEngine {

    fun classifyDay(snapshot: DaySnapshot): DayTone {
        if (snapshot.activeSlipCount > 0) {
            return if (snapshot.slipReturnActionDone) DayTone.SLIP_WITH_RETURN else DayTone.SLIP_NEUTRAL
        }
        val protectivePoints =
            (if (snapshot.hasMorningRenewal) 1 else 0) +
                (if (snapshot.hasEveningInventory) 1 else 0) +
                (if (snapshot.hasSingleTaskDone) 1 else 0) +
                (if (snapshot.wavesSurvived > 0) 1 else 0)

        return when {
            protectivePoints >= 2 -> DayTone.PROTECTIVE_STRONG
            protectivePoints == 1 -> DayTone.PROTECTIVE_LIGHT
            else -> DayTone.UNLOGGED
        }
    }

    fun buildCompassionateHeatmap(
        days: List<DaySnapshot>,
        endDate: LocalDate,
        totalDays: Int = 28
    ): List<HeatmapDayCell> {
        val map = days.associateBy { it.dateKey }
        return (totalDays - 1 downTo 0).map { offset ->
            val date = endDate.minusDays(offset.toLong())
            val key = date.toString()
            val snap = map[key]
            val tone = if (snap == null) DayTone.UNLOGGED else classifyDay(snap)
            val label = when (tone) {
                DayTone.UNLOGGED -> "غير مسجّل"
                DayTone.PROTECTIVE_LIGHT -> "خطوة حماية"
                DayTone.PROTECTIVE_STRONG -> "يوم حامٍ"
                DayTone.SLIP_NEUTRAL -> "يوم زلة (محايد)"
                DayTone.SLIP_WITH_RETURN -> "زلة + رجوع وتقفيل"
            }
            HeatmapDayCell(dateKey = key, tone = tone, labelAr = label)
        }
    }

    fun computeCumulativeMetrics(
        days: List<DaySnapshot>,
        waves: List<WaveTimestamp>,
        recoveryDurationsMinutes: List<Int>,
        dailyBaselineMinutesPerProtectedDay: Int = 45
    ): CumulativeMetrics {
        val totalLogged = days.count {
            it.hasMorningRenewal || it.hasEveningInventory || it.hasSingleTaskDone ||
                it.wavesSurvived > 0 || it.activeSlipCount > 0 || it.sleepHours != null
        }
        val protectiveDays = days.count {
            it.activeSlipCount == 0 && (
                it.hasMorningRenewal || it.hasEveningInventory ||
                    it.hasSingleTaskDone || it.wavesSurvived > 0
                )
        }
        val wavesSurvived = waves.count { it.survived }
        val commitment = if (totalLogged == 0) 0 else {
            ((protectiveDays.toFloat() / totalLogged.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        }
        val avgRecovery = if (recoveryDurationsMinutes.isEmpty()) null
        else recoveryDurationsMinutes.average().roundToInt()

        val reclaimedMinutes = protectiveDays * dailyBaselineMinutesPerProtectedDay + wavesSurvived * 20

        val bestTool = waves
            .filter { it.survived && it.toolUsed.isNotBlank() }
            .groupBy { it.toolUsed }
            .maxByOrNull { (_, list) -> list.size * 2.0 + list.map { it.postRelief }.average() }
            ?.key

        val peakHour = waves
            .groupingBy { it.hour }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        return CumulativeMetrics(
            totalDaysLogged = totalLogged,
            cumulativeProtectiveDays = protectiveDays,
            totalWavesSurvived = wavesSurvived,
            commitmentPercent = commitment,
            avgRecoveryMinutes = avgRecovery,
            estimatedMinutesReclaimed = reclaimedMinutes,
            bestToolName = bestTool,
            learnedPeakRiskHour = peakHour
        )
    }

    fun computeCorrelations(
        days: List<DaySnapshot>,
        waves: List<WaveTimestamp>
    ): DescriptiveCorrelations {
        val shortSleepDays = days.filter { it.sleepHours != null && it.sleepHours < 6f }
        val restedSleepDays = days.filter { it.sleepHours != null && it.sleepHours >= 6f }
        val avgShort = if (shortSleepDays.isEmpty()) null
        else shortSleepDays.map { it.wavesSurvived }.average().toFloat()
        val avgRested = if (restedSleepDays.isEmpty()) null
        else restedSleepDays.map { it.wavesSurvived }.average().toFloat()

        val protectiveMoods = days.filter { it.activeSlipCount == 0 && it.moodScore != null }.mapNotNull { it.moodScore }
        val hardMoods = days.filter { (it.activeSlipCount > 0 || it.wavesSurvived > 0) && it.moodScore != null }.mapNotNull { it.moodScore }

        val matrix = MutableList(7) { MutableList(24) { 0 } }
        for (w in waves) {
            // Map ISO 1=Mon..7=Sun to Sat=0, Sun=1, Mon=2, Tue=3, Wed=4, Thu=5, Fri=6
            val row = when (w.dayOfWeekIso) {
                6 -> 0
                7 -> 1
                1 -> 2
                2 -> 3
                3 -> 4
                4 -> 5
                5 -> 6
                else -> 0
            }
            val col = w.hour.coerceIn(0, 23)
            matrix[row][col] += 1
        }

        return DescriptiveCorrelations(
            avgWavesAfterShortSleep = avgShort,
            avgWavesAfterRestedSleep = avgRested,
            avgMoodOnProtectiveDays = if (protectiveMoods.isEmpty()) null else protectiveMoods.average().toFloat(),
            avgMoodOnHardDays = if (hardMoods.isEmpty()) null else hardMoods.average().toFloat(),
            hourByDayCounts = matrix
        )
    }

    fun rankToolsByEffectiveness(
        defaultTools: List<String>,
        waves: List<WaveTimestamp>
    ): List<String> {
        val scores = waves
            .filter { it.survived && it.toolUsed.isNotBlank() }
            .groupBy { it.toolUsed }
            .mapValues { (_, list) -> list.size * 10.0 + list.map { it.postRelief }.average() * 3.0 }
        return defaultTools.sortedByDescending { scores[it] ?: 0.0 }
    }
}
