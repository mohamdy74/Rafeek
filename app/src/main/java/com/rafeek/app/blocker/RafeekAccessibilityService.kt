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
import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import com.rafeek.app.domain.WeakenRequest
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

    private val settingsAndInstallerPackages = setOf(
        "com.android.settings",
        "com.miui.securitycenter",
        "com.samsung.android.lool",
        "com.samsung.android.settings",
        "com.coloros.safecenter",
        "com.huawei.systemmanager",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller"
    )

    private val deviceAdminHints = listOf(
        "deviceadminsettings",
        "deviceadminadd",
        "device admin",
        "device administrators",
        "device admin apps",
        "تطبيقات مسؤول الجهاز",
        "مسؤول الجهاز",
        "مسؤولي الأجهزة",
        "مشرف الجهاز",
        "مشرفي الأجهزة",
        "إلغاء تنشيط"
    )

    private val uninstallHints = listOf(
        "uninstalleractivity",
        "uninstall",
        "إلغاء التثبيت",
        "حذف التطبيق",
        "فرض الإيقاف",
        "force stop",
        "مسح البيانات",
        "clear storage",
        "clear data"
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
        val pkg = event.packageName?.toString()?.lowercase() ?: return
        if (pkg == packageName.lowercase() || pkg in ProtectionWindowConfig.ALWAYS_SAFE_SYSTEM_PACKAGES) return

        val now = System.currentTimeMillis()
        if (now - lastShieldLaunchMs < 1400L) return

        val className = event.className?.toString()?.lowercase().orEmpty()
        val eventText = buildString {
            event.text.forEach { append(it).append(' ') }
            event.contentDescription?.let { append(it).append(' ') }
        }.lowercase()

        scope.launch {
            val prefs = UserPreferences(this@RafeekAccessibilityService).getOnce()
            if (!prefs.blockerEnabled) return@launch

            val dao = RafeekDatabase.getInstance(this@RafeekAccessibilityService).dao()
            val weakenList = dao.getAllWeakenRequestsOnce()

            // 0. Anti-Tamper Guard: block Device Admin apps page & uninstalling Rafeek
            //    unless a 24-hour weaken request has expired and is ready.
            if (pkg in settingsAndInstallerPackages) {
                val fullText = (className + " " + eventText + " " + collectShallowNodeText()).lowercase()
                val tryingDeviceAdmin = deviceAdminHints.any { fullText.contains(it) }
                val referencesRafeek = fullText.contains("رفيق") ||
                    fullText.contains("rafeek") ||
                    fullText.contains(packageName.lowercase())
                val tryingUninstallRafeek = referencesRafeek && uninstallHints.any { fullText.contains(it) }

                if (tryingDeviceAdmin || tryingUninstallRafeek) {
                    val allowedByCooldown = weakenList.any { req ->
                        val type = runCatching { WeakenActionType.valueOf(req.actionType) }.getOrNull()
                        val status = runCatching { RequestStatus.valueOf(req.status) }.getOrNull()
                        if (type != WeakenActionType.DISABLE_DEVICE_ADMIN && type != WeakenActionType.UNINSTALL_REQUEST) {
                            return@any false
                        }
                        if (status == null) return@any false
                        val domain = WeakenRequest(
                            id = req.id,
                            actionType = type,
                            targetValue = req.targetValue,
                            label = req.label,
                            requestedAtMs = req.requestedAtMs,
                            executeAtMs = req.executeAtMs,
                            status = status
                        )
                        status == RequestStatus.EXECUTED || WeakenDelayEngine.canExecute(domain, now)
                    }

                    if (!allowedByCooldown) {
                        val pending = weakenList.firstOrNull {
                            it.status == RequestStatus.PENDING.name &&
                                (it.actionType == WeakenActionType.DISABLE_DEVICE_ADMIN.name ||
                                    it.actionType == WeakenActionType.UNINSTALL_REQUEST.name)
                        }
                        val remainingLabel = if (pending != null) {
                            val rem = (pending.executeAtMs - now).coerceAtLeast(0L)
                            "المتبقي من مهلة 24 ساعة: ${WeakenDelayEngine.formatRemainingArabic(rem)}"
                        } else {
                            "قدّم طلب إضعاف من داخل شاشة الحماية وانتظر 24 ساعة أولًا."
                        }
                        val kind = if (tryingDeviceAdmin) "DEVICE_ADMIN_BLOCK" else "UNINSTALL_BLOCK"
                        val reason = if (tryingDeviceAdmin) {
                            "صفحة مسؤول الجهاز محمية لحين انتهاء مهلة 24 ساعة.\n$remainingLabel"
                        } else {
                            "لا يمكن حذف أو تعطيل رفيق قبل انتهاء مهلة 24 ساعة.\n$remainingLabel"
                        }
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerShield(
                            BlockDecision.Block(reason, kind, "SETTINGS_TAMPER"),
                            now,
                            eventKind = "SETTINGS_TAMPER"
                        )
                        return@launch
                    }
                }
            }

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

    private fun collectShallowNodeText(): String {
        val sb = StringBuilder()
        runCatching {
            val root = rootInActiveWindow ?: return ""
            val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            queue.add(root to 0)
            var visited = 0
            while (queue.isNotEmpty() && visited < 45) {
                val (node, depth) = queue.removeFirst()
                visited++
                node.text?.let { sb.append(it).append(' ') }
                node.contentDescription?.let { sb.append(it).append(' ') }
                if (depth < 4) {
                    for (i in 0 until node.childCount) {
                        node.getChild(i)?.let { queue.add(it to depth + 1) }
                    }
                }
            }
        }
        return sb.toString()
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

    private suspend fun triggerShield(
        decision: BlockDecision.Block,
        nowMs: Long,
        eventKind: String = "BLOCK_ATTEMPT"
    ) {
        lastShieldLaunchMs = nowMs
        val dao = RafeekDatabase.getInstance(this@RafeekAccessibilityService).dao()
        dao.insertTamperEvent(
            TamperEventEntity(
                timestampMs = nowMs,
                kind = eventKind,
                detail = "${decision.ruleKind}: ${decision.matchedValue}"
            )
        )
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
