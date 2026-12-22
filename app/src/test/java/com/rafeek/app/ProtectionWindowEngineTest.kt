package com.rafeek.app

import com.rafeek.app.domain.BlockDecision
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionWindowEngineTest {

    private val cfg = ProtectionWindowConfig(enabled = true, startHour = 20, startMinute = 0, endHour = 3, endMinute = 0)

    @Test
    fun overnightWindowMatchesLateNightAndEarlyMorning() {
        assertTrue(ProtectionWindowEngine.isInsideWindow(20, 0, cfg))
        assertTrue(ProtectionWindowEngine.isInsideWindow(23, 59, cfg))
        assertTrue(ProtectionWindowEngine.isInsideWindow(0, 30, cfg))
        assertTrue(ProtectionWindowEngine.isInsideWindow(2, 59, cfg))
        assertTrue(!ProtectionWindowEngine.isInsideWindow(3, 0, cfg))
        assertTrue(!ProtectionWindowEngine.isInsideWindow(14, 0, cfg))
    }

    @Test
    fun defaultAllowedAppsPassDuringProtectionWindow() {
        val whatsapp = ProtectionWindowEngine.evaluateApp(
            packageName = "com.whatsapp",
            hour = 22, minute = 15,
            config = cfg,
            explicitBlockedApps = emptySet(),
            explicitAllowedApps = emptySet()
        )
        assertTrue(whatsapp is BlockDecision.Allow)
    }

    @Test
    fun nonAllowedAppBlockedDuringProtectionWindow() {
        val randomApp = ProtectionWindowEngine.evaluateApp(
            packageName = "com.random.social",
            hour = 22, minute = 15,
            config = cfg,
            explicitBlockedApps = emptySet(),
            explicitAllowedApps = emptySet()
        )
        assertTrue(randomApp is BlockDecision.Block)
    }

    @Test
    fun urlAndKeywordDetectionWorksCaseInsensitively() {
        val hit = ProtectionWindowEngine.evaluateTextOrUrl(
            text = "Visiting BadSite.COM now",
            blockedSites = setOf("badsite.com"),
            blockedKeywords = setOf("unsafe")
        )
        assertTrue(hit is BlockDecision.Block)
    }
}
