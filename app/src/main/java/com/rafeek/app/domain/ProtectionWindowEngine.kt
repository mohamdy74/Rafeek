package com.rafeek.app.domain

enum class ProtectionWindowMode(val labelAr: String) {
    /** Only apps explicitly picked by the user are blocked during the window. */
    BLOCKLIST("قائمة حظر (اختر اللي يقف)"),
    /** Every app is blocked during the window EXCEPT allowed apps. */
    ALLOWLIST("قائمة سماح (اقفل الكل ماعدا)")
}

data class ProtectionWindowConfig(
    val enabled: Boolean = false,
    val startHour: Int = 20,
    val startMinute: Int = 0,
    val endHour: Int = 3,
    val endMinute: Int = 0,
    val mode: ProtectionWindowMode = ProtectionWindowMode.BLOCKLIST,
    val blockedPackages: Set<String> = emptySet(),
    val allowedPackages: Set<String> = DEFAULT_ALLOWED_CANDIDATES
) {
    companion object {
        // Default allowed apps when installed (used in ALLOWLIST mode): WhatsApp, Gemini, Muse, Dialer, Clock
        val DEFAULT_ALLOWED_CANDIDATES: Set<String> = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.google.android.apps.bard",
            "com.google.android.apps.ai.muse",
            "com.muse.app",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.deskclock",
            "com.google.android.deskclock",
            "com.android.systemui",
            "com.rafeek.app",
            "com.rafeek.app.debug"
        )

        // System permission dialogs must NEVER be blocked so requesting Mic/Notifs works cleanly.
        val ALWAYS_SAFE_SYSTEM_PACKAGES: Set<String> = setOf(
            "com.android.systemui",
            "android",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.samsung.android.permissioncontroller",
            "com.miui.securitycore",
            "com.android.inputmethod.latin",
            "com.google.android.inputmethod.latin",
            "com.samsung.android.honeyboard"
        )
    }
}

sealed class BlockDecision {
    data object Allow : BlockDecision()
    data class Block(val reasonAr: String, val matchedValue: String, val ruleKind: String) : BlockDecision()
}

object ProtectionWindowEngine {

    /**
     * Handles both normal windows (e.g. 09:00–17:00) and overnight wrap-around (e.g. 20:00–03:00).
     */
    fun isInsideWindow(
        hour: Int,
        minute: Int,
        config: ProtectionWindowConfig
    ): Boolean {
        if (!config.enabled) return false
        val current = hour * 60 + minute
        val start = config.startHour * 60 + config.startMinute
        val end = config.endHour * 60 + config.endMinute
        if (start == end) return false
        return if (start < end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }

    fun evaluateApp(
        packageName: String,
        hour: Int,
        minute: Int,
        config: ProtectionWindowConfig,
        explicitBlockedApps: Set<String>,
        explicitAllowedApps: Set<String>,
        launcherPackages: Set<String> = emptySet(),
        selfPackage: String = "com.rafeek.app"
    ): BlockDecision {
        val pkg = packageName.trim().lowercase()
        if (pkg.isBlank() || pkg == selfPackage.lowercase() || pkg == "com.rafeek.app.debug") {
            return BlockDecision.Allow
        }
        if (pkg in launcherPackages) return BlockDecision.Allow
        if (pkg in ProtectionWindowConfig.ALWAYS_SAFE_SYSTEM_PACKAGES) return BlockDecision.Allow

        // Permanent/always-on explicit block rules chosen by user
        if (pkg in explicitBlockedApps.map { it.lowercase() }) {
            return BlockDecision.Block(
                reasonAr = "التطبيق ده ضمن قائمة الحظر الدائمة اللي اخترتها.",
                matchedValue = pkg,
                ruleKind = "APP"
            )
        }

        if (isInsideWindow(hour, minute, config)) {
            val windowRange = "${formatTime(config.startHour, config.startMinute)}–${formatTime(config.endHour, config.endMinute)}"
            when (config.mode) {
                ProtectionWindowMode.BLOCKLIST -> {
                    val allowedLower = explicitAllowedApps.map { it.lowercase() }.toSet()
                    val blockedLower = config.blockedPackages.map { it.lowercase() }.toSet()
                    if (pkg in blockedLower && pkg !in allowedLower) {
                        return BlockDecision.Block(
                            reasonAr = "التطبيق ده ضمن تطبيقات «وقت الخطر» المحددة منك ($windowRange).",
                            matchedValue = pkg,
                            ruleKind = "PROTECTION_WINDOW"
                        )
                    }
                }
                ProtectionWindowMode.ALLOWLIST -> {
                    val allAllowed = (config.allowedPackages + explicitAllowedApps).map { it.lowercase() }.toSet()
                    if (pkg !in allAllowed) {
                        return BlockDecision.Block(
                            reasonAr = "أنت داخل نافذة الحماية ($windowRange) بوضع قائمة السماح. مسموح فقط بالتطبيقات اللي اخترتها.",
                            matchedValue = pkg,
                            ruleKind = "PROTECTION_WINDOW"
                        )
                    }
                }
            }
        }

        return BlockDecision.Allow
    }

    fun evaluateTextOrUrl(
        text: String,
        blockedSites: Set<String>,
        blockedKeywords: Set<String>
    ): BlockDecision {
        val normalized = text.trim().lowercase()
        if (normalized.isBlank()) return BlockDecision.Allow

        for (site in blockedSites) {
            val s = site.trim().lowercase()
            if (s.isNotBlank() && normalized.contains(s)) {
                return BlockDecision.Block(
                    reasonAr = "تم رصد موقع محظور. لحظة توقف صغيرة تحميك من سلسلة كاملة.",
                    matchedValue = s,
                    ruleKind = "SITE"
                )
            }
        }
        for (kw in blockedKeywords) {
            val k = kw.trim().lowercase()
            if (k.length >= 2 && normalized.contains(k)) {
                return BlockDecision.Block(
                    reasonAr = "تم رصد كلمة قد تفتح باب موجة. خُد 90 ثانية تنفس قبل أي خطوة.",
                    matchedValue = k,
                    ruleKind = "KEYWORD"
                )
            }
        }
        return BlockDecision.Allow
    }

    fun formatTime(hour: Int, minute: Int): String =
        "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}
