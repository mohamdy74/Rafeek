package com.rafeek.app

import com.rafeek.app.domain.EgyptPrayerCalculator
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecoveryBoostersTest {

    @Test
    fun egyptPrayerTimesAreChronologicalAndAccurateForDecember() {
        val ps = EgyptPrayerCalculator.calculateForDate(LocalDate.of(2026, 12, 22))
        val fajr = ps.fajrHour * 60 + ps.fajrMinute
        val dhuhr = ps.dhuhrHour * 60 + ps.dhuhrMinute
        val asr = ps.asrHour * 60 + ps.asrMinute
        val maghrib = ps.maghribHour * 60 + ps.maghribMinute
        val isha = ps.ishaHour * 60 + ps.ishaMinute

        assertTrue("Fajr ($fajr) < Dhuhr ($dhuhr)", fajr < dhuhr)
        assertTrue("Dhuhr ($dhuhr) < Asr ($asr)", dhuhr < asr)
        assertTrue("Asr ($asr) < Maghrib ($maghrib)", asr < maghrib)
        assertTrue("Maghrib ($maghrib) < Isha ($isha)", maghrib < isha)

        // Expected Cairo/Sharqia late-December range: Asr around 14:30–14:55
        assertTrue("Asr hour should be 14, was ${ps.asrHour}:${ps.asrMinute}", ps.asrHour == 14)
    }

    @Test
    fun permissionControllerIsNeverBlockedDuringProtectionWindow() {
        val config = ProtectionWindowConfig(enabled = true, startHour = 20, startMinute = 0, endHour = 3, endMinute = 0)
        val decision = ProtectionWindowEngine.evaluateApp(
            packageName = "com.google.android.permissioncontroller",
            hour = 23,
            minute = 15,
            config = config,
            explicitBlockedApps = emptySet(),
            explicitAllowedApps = emptySet()
        )
        assertEquals(com.rafeek.app.domain.BlockDecision.Allow, decision)
    }
}
