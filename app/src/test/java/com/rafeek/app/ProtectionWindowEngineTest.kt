package com.rafeek.app

import com.rafeek.app.domain.BlockDecision
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.domain.ProtectionWindowMode
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionWindowEngineTest {

    private val allowlistCfg = ProtectionWindowConfig(
        enabled = true,
        startHour = 20,
        startMinute = 0,
        endHour = 3,
        endMinute = 0,
        mode = ProtectionWindowMode.ALLOWLIST
    )

    private val blocklistCfg = ProtectionWindowConfig(
        enabled = true,
        startHour = 20,
        startMinute = 0,
        endHour = 3,
        endMinute = 0,
        mode = ProtectionWindowMode.BLOCKLIST,
        blockedPackages = setOf("com.instagram.android")
    )

    @Test
    fun overnightWindowMatchesLateNightAndEarlyMorning() {
        assertTrue(ProtectionWindowEngine.isInsideWindow(20, 0, allowlistCfg))
        assertTrue(ProtectionWindowEngine.isInsideWindow(23, 59, allowlistCfg))
        assertTrue(ProtectionWindowEngine.isInsideWindow(0, 30, allowlistCfg))
        assertTrue(ProtectionWindowEngine.isInsideWindow(2, 59, allowlistCfg))
        assertTrue(!ProtectionWindowEngine.isInsideWindow(3, 0, allowlistCfg))
        assertTrue(!ProtectionWindowEngine.isInsideWindow(14, 0, allowlistCfg))
    }

    @Test
    fun blocklistModeOnlyBlocksUserSelectedApps() {
        val randomApp = ProtectionWindowEngine.evaluateApp(
            packageName = "com.random.utility",
            hour = 22, minute = 15,
            config = blocklistCfg,
            explicitBlockedApps = emptySet(),
            explicitAllowedApps = emptySet()
        )
        assertTrue(randomApp is BlockDecision.Allow)

        val chosenApp = ProtectionWindowEngine.evaluateApp(
            packageName = "com.instagram.android",
            hour = 22, minute = 15,
            config = blocklistCfg,
            explicitBlockedApps = emptySet(),
            explicitAllowedApps = emptySet()
        )
        assertTrue(chosenApp is BlockDecision.Block)
    }

    @Test
    fun defaultAllowedAppsPassDuringAllowlistWindow() {
        val whatsapp = ProtectionWindowEngine.evaluateApp(
            packageName = "com.whatsapp",
            hour = 22, minute = 15,
            config = allowlistCfg,
            explicitBlockedApps = emptySet(),
            explicitAllowedApps = emptySet()
        )
        assertTrue(whatsapp is BlockDecision.Allow)
    }

    @Test
    fun nonAllowedAppBlockedDuringAllowlistWindow() {
        val randomApp = ProtectionWindowEngine.evaluateApp(
            packageName = "com.random.social",
            hour = 22, minute = 15,
            config = allowlistCfg,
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
