package com.rafeek.app

import com.rafeek.app.domain.DaySnapshot
import com.rafeek.app.domain.DayTone
import com.rafeek.app.domain.MetricsAndHeatmapEngine
import com.rafeek.app.domain.ReminderSchedulerLogic
import com.rafeek.app.domain.PrayerScheduleConfig
import com.rafeek.app.domain.SlipRecordState
import com.rafeek.app.domain.SlipUndoEngine
import com.rafeek.app.domain.WaveTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MetricsSlipAndReminderTest {

    @Test
    fun cumulativeProtectiveDaysNeverResetOnSlip() {
        val days = listOf(
            DaySnapshot("2026-12-01", hasMorningRenewal = true, wavesSurvived = 1),
            DaySnapshot("2026-12-02", hasEveningInventory = true, hasSingleTaskDone = true),
            DaySnapshot("2026-12-03", activeSlipCount = 1, slipReturnActionDone = true),
            DaySnapshot("2026-12-04", hasMorningRenewal = true)
        )
        val waves = listOf(
            WaveTimestamp(dayOfWeekIso = 1, hour = 22, survived = true, toolUsed = "تنفس", postRelief = 4),
            WaveTimestamp(dayOfWeekIso = 2, hour = 22, survived = true, toolUsed = "وضوء", postRelief = 5)
        )
        val m = MetricsAndHeatmapEngine.computeCumulativeMetrics(days, waves, listOf(120, 60))
        assertEquals(3, m.cumulativeProtectiveDays)
        assertEquals(2, m.totalWavesSurvived)
        assertEquals(22, m.learnedPeakRiskHour)
        assertEquals(90, m.avgRecoveryMinutes)
    }

    @Test
    fun slipDayIsNeutralAndShowsReturnActionInHeatmap() {
        val s1 = DaySnapshot("2026-12-03", activeSlipCount = 1, slipReturnActionDone = false)
        val s2 = DaySnapshot("2026-12-04", activeSlipCount = 1, slipReturnActionDone = true)
        assertEquals(DayTone.SLIP_NEUTRAL, MetricsAndHeatmapEngine.classifyDay(s1))
        assertEquals(DayTone.SLIP_WITH_RETURN, MetricsAndHeatmapEngine.classifyDay(s2))

        val map = MetricsAndHeatmapEngine.buildCompassionateHeatmap(listOf(s1, s2), LocalDate.of(2026, 12, 4), 7)
        assertEquals(7, map.size)
        assertEquals(DayTone.SLIP_WITH_RETURN, map.last().tone)
    }

    @Test
    fun slipUndoWindowIsExactly30Minutes() {
        val loggedAt = 1_000_000L
        val rec = SlipRecordState(id = 1, timestampMs = loggedAt, undone = false)
        assertTrue(SlipUndoEngine.canUndo(rec, loggedAt + 29 * 60_000L))
        assertFalse(SlipUndoEngine.canUndo(rec, loggedAt + 30 * 60_000L + 1L))
        assertFalse(SlipUndoEngine.canUndo(rec.copy(undone = true), loggedAt + 5_000L))
    }

    @Test
    fun remindersIncludePreRiskLearnedAlert45MinBeforePeakAndPrayerOffsets() {
        val reminders = ReminderSchedulerLogic.buildDailyReminders(
            prayer = PrayerScheduleConfig(fajrHour = 5, fajrMinute = 10, ishaHour = 18, ishaMinute = 30),
            learnedPeakRiskHour = 23
        )
        val learned = reminders.firstOrNull { it.id == "learned_pre_risk" }
        assertTrue(learned != null)
        assertEquals(22, learned!!.hour)
        assertEquals(15, learned.minute)

        val fajr = reminders.first { it.id == "after_fajr" }
        assertEquals(5, fajr.hour)
        assertEquals(25, fajr.minute)
    }
}
