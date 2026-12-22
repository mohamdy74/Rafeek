package com.rafeek.app.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.TamperEventEntity
import com.rafeek.app.core.data.UserPreferences
import com.rafeek.app.domain.BlockDecision
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.guardian.GuardianScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalTime

class RafeekAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastShieldLaunchMs = 0L
    private var cachedLauncherPkgs: Set<String> = emptySet()

    private val browserPackages = setOf(
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.opera.browser",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        cachedLauncherPkgs = runCatching {
            packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .map { it.activityInfo.packageName.lowercase() }
                .toSet()
        }.getOrDefault(emptySet())
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        val now = System.currentTimeMillis()
        if (now - lastShieldLaunchMs < 1500L) return

        scope.launch {
            val prefs = UserPreferences(this@RafeekAccessibilityService).getOnce()
            if (!prefs.blockerEnabled) return@launch

            val dao = RafeekDatabase.getInstance(this@RafeekAccessibilityService).dao()
            val rules = dao.getAllRulesOnce().filter { it.enabled }

            val blockedApps = rules.filter { it.ruleType == "APP" }.map { it.value }.toSet()
            val allowedApps = rules.filter { it.ruleType == "ALLOW_APP" }.map { it.value }.toSet()
            val blockedSites = rules.filter { it.ruleType == "SITE" }.map { it.value }.toSet()
            val blockedKeywords = rules.filter { it.ruleType == "KEYWORD" }.map { it.value }.toSet()

            val time = LocalTime.now()
            val pwConfig = ProtectionWindowConfig(
                enabled = prefs.protectionWindowEnabled,
                startHour = prefs.protectionStartHour,
                startMinute = prefs.protectionStartMinute,
                endHour = prefs.protectionEndHour,
                endMinute = prefs.protectionEndMinute,
                allowedPackages = prefs.allowedPackages
            )

            // 1. Check app / protection window allowlist
            val appDecision = ProtectionWindowEngine.evaluateApp(
                packageName = pkg,
                hour = time.hour,
                minute = time.minute,
                config = pwConfig,
                explicitBlockedApps = blockedApps,
                explicitAllowedApps = allowedApps,
                launcherPackages = cachedLauncherPkgs,
                selfPackage = packageName
            )
            if (appDecision is BlockDecision.Block) {
                triggerShield(appDecision, now)
                return@launch
            }

            // 2. Check visible URL/text in browsers & text-changed events for sites/keywords
            if (pkg in browserPackages || event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
                val visibleText = extractEventText(event)
                val textDecision = ProtectionWindowEngine.evaluateTextOrUrl(
                    text = visibleText,
                    blockedSites = blockedSites,
                    blockedKeywords = blockedKeywords
                )
                if (textDecision is BlockDecision.Block) {
                    triggerShield(textDecision, now)
                }
            }
        }
    }

    private fun extractEventText(event: AccessibilityEvent): String {
        val sb = StringBuilder()
        event.text.forEach { sb.append(it).append(' ') }
        runCatching {
            val root: AccessibilityNodeInfo? = rootInActiveWindow
            if (root != null) {
                val urlNodes = root.findAccessibilityNodeInfosByViewId("com.android.chrome:id/url_bar")
                urlNodes?.forEach { node -> node.text?.let { sb.append(it).append(' ') } }
            }
        }
        return sb.toString()
    }

    private suspend fun triggerShield(decision: BlockDecision.Block, nowMs: Long) {
        lastShieldLaunchMs = nowMs
        val dao = RafeekDatabase.getInstance(this@RafeekAccessibilityService).dao()
        dao.insertTamperEvent(
            TamperEventEntity(
                timestampMs = nowMs,
                kind = "BLOCK_ATTEMPT",
                detail = "${decision.ruleKind}: ${decision.matchedValue}"
            )
        )
        // Schedule gentle 10-minute post-block check-in
        GuardianScheduler.schedulePostBlockFollowUp(this@RafeekAccessibilityService)

        val shieldIntent = Intent(this@RafeekAccessibilityService, BlockShieldActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(BlockShieldActivity.EXTRA_REASON, decision.reasonAr)
            putExtra(BlockShieldActivity.EXTRA_MATCHED, decision.matchedValue)
        }
        runCatching { startActivity(shieldIntent) }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
