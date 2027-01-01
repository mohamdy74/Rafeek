package com.rafeek.app.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.rafeek.app.core.data.BlockerRuleEntity
import com.rafeek.app.core.data.PendingWeakenRequestEntity
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.TamperEventEntity
import com.rafeek.app.core.data.UserPrefsState
import com.rafeek.app.core.data.UserPreferences
import com.rafeek.app.domain.BlockDecision
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowEngine
import com.rafeek.app.domain.ProtectionWindowMode
import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import com.rafeek.app.domain.WeakenRequest
import com.rafeek.app.guardian.GuardianScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicLong

class RafeekAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastShieldLaunchMs = AtomicLong(0L)
    private val lastSettingsScanMs = AtomicLong(0L)

    @Volatile private var cachedLauncherPkgs: Set<String> = emptySet()
    @Volatile private var cachedPrefs: UserPrefsState = UserPrefsState()
    @Volatile private var cachedRules: List<BlockerRuleEntity> = emptyList()
    @Volatile private var cachedWeakenList: List<PendingWeakenRequestEntity> = emptyList()
    @Volatile private var cacheReady: Boolean = false

    private val browserUrlBarIds = mapOf(
        "com.android.chrome" to "com.android.chrome:id/url_bar",
        "com.brave.browser" to "com.brave.browser:id/url_bar",
        "com.microsoft.emmx" to "com.microsoft.emmx:id/url_bar",
        "com.opera.browser" to "com.opera.browser:id/url_field",
        "org.mozilla.firefox" to "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
        "com.sec.android.app.sbrowser" to "com.sec.android.app.sbrowser:id/location_bar_edit_text",
        "com.duckduckgo.mobile.android" to "com.duckduckgo.mobile.android:id/omnibarTextInput"
    )

    private val browserPackages = browserUrlBarIds.keys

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
        "مشرفي الأجهزة"
    )

    private val accessibilityHints = listOf(
        "accessibilitysettings",
        "accessibility_settings",
        "accessibility settings",
        "installed accessibility",
        "إمكانية الوصول",
        "سهولة الوصول",
        "الخدمات المثبتة"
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

        val dao = RafeekDatabase.getInstance(this).dao()
        val userPrefs = UserPreferences(this)

        scope.launch {
            userPrefs.state.collectLatest {
                cachedPrefs = it
                cacheReady = true
            }
        }
        scope.launch {
            dao.observeAllRules().collectLatest { list ->
                cachedRules = list.filter { it.enabled }
            }
        }
        scope.launch {
            dao.observeAllWeakenRequests().collectLatest { list ->
                cachedWeakenList = list
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (!cacheReady) return

        val prefs = cachedPrefs
        if (!prefs.blockerEnabled) return

        val pkg = event.packageName?.toString()?.lowercase() ?: return
        if (pkg == packageName.lowercase() || pkg in ProtectionWindowConfig.ALWAYS_SAFE_SYSTEM_PACKAGES) return

        val now = System.currentTimeMillis()
        if (now - lastShieldLaunchMs.get() < 1400L) return

        // 0. Optional Anti-Tamper Guard (user-controlled toggle)
        if (prefs.antiTamperEnabled && pkg in settingsAndInstallerPackages) {
            val prevScan = lastSettingsScanMs.get()
            if (now - prevScan >= 450L && lastSettingsScanMs.compareAndSet(prevScan, now)) {
                val className = event.className?.toString()?.lowercase().orEmpty()
                val eventText = buildString {
                    event.text.forEach { append(it).append(' ') }
                    event.contentDescription?.let { append(it).append(' ') }
                }.lowercase()
                val fullText = (className + " " + eventText + " " + collectShallowNodeText()).lowercase()
                val tryingDeviceAdmin = deviceAdminHints.any { fullText.contains(it) }
                val referencesRafeek = fullText.contains("رفيق") ||
                    fullText.contains("rafeek") ||
                    fullText.contains(packageName.lowercase())
                val tryingUninstallRafeek = referencesRafeek && uninstallHints.any { fullText.contains(it) }
                // Guard the Accessibility settings screens themselves: turning this
                // service off there kills the blocker. Only acts while the service is
                // running, so first-time enabling is never blocked. Narrowed to the
                // accessibility settings activity, or accessibility text naming Rafeek.
                val tryingAccessibilityOff =
                    className.contains("accessibility") ||
                        (referencesRafeek && accessibilityHints.any { fullText.contains(it) })

                if (tryingDeviceAdmin || tryingUninstallRafeek || tryingAccessibilityOff) {
                    val weakenList = cachedWeakenList
                    val allowedByCooldown = prefs.weakenDelayHours <= 0 || weakenList.any { req ->
                        val type = runCatching { WeakenActionType.valueOf(req.actionType) }.getOrNull()
                        val status = runCatching { RequestStatus.valueOf(req.status) }.getOrNull()
                        if (type != WeakenActionType.DISABLE_DEVICE_ADMIN &&
                            type != WeakenActionType.DISABLE_ANTI_TAMPER &&
                            type != WeakenActionType.UNINSTALL_REQUEST
                        ) {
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
                            requestedElapsedMs = req.requestedElapsedMs,
                            executeElapsedMs = req.executeElapsedMs,
                            status = status
                        )
                        status == RequestStatus.EXECUTED || WeakenDelayEngine.canExecute(
                            domain, now, SystemClock.elapsedRealtime()
                        )
                    }

                    if (!allowedByCooldown) {
                        val delayLabel = WeakenDelayEngine.formatDelayArabic(prefs.weakenDelayHours)
                        val pending = weakenList.firstOrNull {
                            it.status == RequestStatus.PENDING.name &&
                                (it.actionType == WeakenActionType.DISABLE_DEVICE_ADMIN.name ||
                                    it.actionType == WeakenActionType.DISABLE_ANTI_TAMPER.name ||
                                    it.actionType == WeakenActionType.UNINSTALL_REQUEST.name)
                        }
                        val remainingLabel = if (pending != null) {
                            val rem = (pending.executeAtMs - now).coerceAtLeast(0L)
                            "المتبقي من مهلة $delayLabel: ${WeakenDelayEngine.formatRemainingArabic(rem)}"
                        } else {
                            "قدّم طلب إضعاف من داخل شاشة الحماية وانتظر مهلة $delayLabel أولًا."
                        }
                        val kind = when {
                            tryingDeviceAdmin -> "DEVICE_ADMIN_BLOCK"
                            tryingAccessibilityOff -> "ACCESSIBILITY_BLOCK"
                            else -> "UNINSTALL_BLOCK"
                        }
                        val reason = when {
                            tryingDeviceAdmin ->
                                "صفحة مسؤول الجهاز محمية لحين انتهاء مهلة $delayLabel.\n$remainingLabel"
                            tryingAccessibilityOff ->
                                "إيقاف خدمة إمكانية الوصول بيوقف الحماية كلها، فهي محمية لحين انتهاء مهلة $delayLabel.\n$remainingLabel"
                            else ->
                                "لا يمكن حذف أو تعطيل رفيق قبل انتهاء مهلة $delayLabel.\n$remainingLabel"
                        }
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerShieldAsync(
                            BlockDecision.Block(reason, kind, "SETTINGS_TAMPER"),
                            now,
                            eventKind = "SETTINGS_TAMPER"
                        )
                        return
                    }
                }
            }
        }

        val rules = cachedRules
        val blockedApps = rules.filter { it.ruleType == "APP" }.map { it.value }.toSet()
        val allowedApps = rules.filter { it.ruleType == "ALLOW_APP" }.map { it.value }.toSet()
        val blockedSites = rules.filter { it.ruleType == "SITE" }.map { it.value }.toSet()
        val blockedKeywords = rules.filter { it.ruleType == "KEYWORD" }.map { it.value }.toSet()

        val time = LocalTime.now()
        val mode = runCatching { ProtectionWindowMode.valueOf(prefs.protectionWindowMode) }
            .getOrDefault(ProtectionWindowMode.BLOCKLIST)
        val pwConfig = ProtectionWindowConfig(
            enabled = prefs.protectionWindowEnabled,
            startHour = prefs.protectionStartHour,
            startMinute = prefs.protectionStartMinute,
            endHour = prefs.protectionEndHour,
            endMinute = prefs.protectionEndMinute,
            mode = mode,
            blockedPackages = prefs.windowBlockedPackages,
            allowedPackages = prefs.allowedPackages
        )

        // 1. Check explicit blocked apps + user-configured protection window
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
            triggerShieldAsync(appDecision, now)
            return
        }

        // 2. Check visible URL/text ONLY inside browsers (avoids scanning private chats/notes)
        if (pkg in browserPackages && (blockedSites.isNotEmpty() || blockedKeywords.isNotEmpty())) {
            val visibleText = extractBrowserText(pkg, event)
            val textDecision = ProtectionWindowEngine.evaluateTextOrUrl(
                text = visibleText,
                blockedSites = blockedSites,
                blockedKeywords = blockedKeywords
            )
            if (textDecision is BlockDecision.Block) {
                triggerShieldAsync(textDecision, now)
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
            while (queue.isNotEmpty() && visited < 40) {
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

    private fun extractBrowserText(pkg: String, event: AccessibilityEvent): String {
        val sb = StringBuilder()
        event.text.forEach { sb.append(it).append(' ') }
        val urlBarId = browserUrlBarIds[pkg] ?: return sb.toString()
        runCatching {
            val root: AccessibilityNodeInfo? = rootInActiveWindow
            if (root != null) {
                val urlNodes = root.findAccessibilityNodeInfosByViewId(urlBarId)
                urlNodes?.forEach { node -> node.text?.let { sb.append(it).append(' ') } }
            }
        }
        return sb.toString()
    }

    private fun triggerShieldAsync(
        decision: BlockDecision.Block,
        nowMs: Long,
        eventKind: String = "BLOCK_ATTEMPT"
    ) {
        val prev = lastShieldLaunchMs.get()
        if (nowMs - prev < 1400L || !lastShieldLaunchMs.compareAndSet(prev, nowMs)) return

        val shieldIntent = Intent(this@RafeekAccessibilityService, BlockShieldActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(BlockShieldActivity.EXTRA_REASON, decision.reasonAr)
            putExtra(BlockShieldActivity.EXTRA_MATCHED, decision.matchedValue)
        }
        runCatching { startActivity(shieldIntent) }

        scope.launch {
            runCatching {
                val dao = RafeekDatabase.getInstance(this@RafeekAccessibilityService).dao()
                dao.insertTamperEvent(
                    TamperEventEntity(
                        timestampMs = nowMs,
                        kind = eventKind,
                        detail = "${decision.ruleKind}: ${decision.matchedValue}"
                    )
                )
                GuardianScheduler.schedulePostBlockFollowUp(this@RafeekAccessibilityService)
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
