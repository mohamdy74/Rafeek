package com.rafeek.app.domain

enum class WeakenActionType(val labelAr: String) {
    DISABLE_BLOCKER("إيقاف الحظر مؤقتًا"),
    REMOVE_BLOCKED_APP("حذف تطبيق من الحظر"),
    REMOVE_BLOCKED_SITE("حذف موقع من الحظر"),
    REMOVE_BLOCKED_KEYWORD("حذف كلمة من الحظر"),
    ADD_ALLOWED_APP("إضافة تطبيق لقائمة السماح الليلية"),
    DISABLE_DEVICE_ADMIN("تعطيل حماية الحذف"),
    SHORTEN_PROTECTION_WINDOW("إيقاف أو تعديل نافذة الحماية"),
    REDUCE_DELAY("تقليل مهلة الإيقاف والتعديل"),
    DISABLE_ANTI_TAMPER("إيقاف حارس منع الحذف"),
    REMOVE_WINDOW_BLOCKED_APP("إزالة تطبيق من قائمة وقت الخطر"),
    CHANGE_PROTECTION_WINDOW("تعديل نافذة الحماية"),
    UNINSTALL_REQUEST("طلب حذف التطبيق")
}

enum class RequestStatus {
    PENDING,
    CANCELLED,
    EXECUTED
}

data class WeakenRequest(
    val id: Long = 0,
    val actionType: WeakenActionType,
    val targetValue: String,
    val label: String,
    val requestedAtMs: Long,
    val executeAtMs: Long,
    // Monotonic anchor (SystemClock.elapsedRealtime). -1 = absent (legacy rows).
    val requestedElapsedMs: Long = WeakenDelayEngine.NO_ELAPSED_ANCHOR,
    val executeElapsedMs: Long = WeakenDelayEngine.NO_ELAPSED_ANCHOR,
    val status: RequestStatus = RequestStatus.PENDING
)

/**
 * User-configurable weakening delay engine:
 * - Strengthening rules happens IMMEDIATELY.
 * - Any weakening, disabling, or uninstalling waits the user-selected cooldown
 *   (0 = instant, or 1/6/12/24/48 hours) and is recorded for the evening inventory.
 */
object WeakenDelayEngine {

    const val NO_ELAPSED_ANCHOR: Long = -1L
    const val DEFAULT_DELAY_HOURS: Int = 24
    const val DELAY_MS: Long = DEFAULT_DELAY_HOURS * 60L * 60L * 1000L
    val PRESET_DELAY_HOURS: List<Int> = listOf(0, 1, 6, 12, 24, 48)

    fun delayMillisForHours(hours: Int): Long = hours.coerceAtLeast(0).toLong() * 60L * 60L * 1000L

    /** Raising the delay strengthens protection (instant); lowering it weakens (gated). */
    fun delayChangeIsWeakening(currentHours: Int, newHours: Int): Boolean = newHours < currentHours

    /**
     * A protection-window change weakens iff the new window does not cover every
     * minute the old one covered (shorter OR merely shifted). A superset strengthens.
     * Times are minutes-of-day; start == end means an empty window.
     */
    fun windowChangeIsWeakening(
        oldStartMin: Int, oldEndMin: Int, newStartMin: Int, newEndMin: Int
    ): Boolean {
        fun minutes(start: Int, end: Int): Set<Int> {
            if (start == end) return emptySet()
            val out = mutableSetOf<Int>()
            var m = start
            while (m != end) { out.add(m); m = (m + 1) % 1440 }
            return out
        }
        val old = minutes(oldStartMin, oldEndMin)
        if (old.isEmpty()) return false
        return !minutes(newStartMin, newEndMin).containsAll(old)
    }

    fun formatDelayArabic(hours: Int): String = when {
        hours <= 0 -> "فوري"
        hours == 1 -> "ساعة واحدة"
        hours == 2 -> "ساعتان"
        hours in 3..10 -> "$hours ساعات"
        else -> "$hours ساعة"
    }

    fun isStrengtheningAction(actionDescription: String): Boolean {
        return actionDescription.startsWith("ADD_BLOCK_") ||
            actionDescription.startsWith("ENABLE_") ||
            actionDescription.startsWith("EXTEND_") ||
            actionDescription.startsWith("REMOVE_ALLOW_")
    }

    fun createPendingRequest(
        actionType: WeakenActionType,
        targetValue: String,
        label: String,
        nowMs: Long,
        delayHours: Int = DEFAULT_DELAY_HOURS,
        nowElapsedMs: Long = NO_ELAPSED_ANCHOR
    ): WeakenRequest {
        val delayMs = delayMillisForHours(delayHours)
        return WeakenRequest(
            actionType = actionType,
            targetValue = targetValue,
            label = label,
            requestedAtMs = nowMs,
            executeAtMs = nowMs + delayMs,
            requestedElapsedMs = nowElapsedMs,
            executeElapsedMs = if (nowElapsedMs >= 0) nowElapsedMs + delayMs else NO_ELAPSED_ANCHOR,
            status = RequestStatus.PENDING
        )
    }

    /**
     * Executable only when BOTH clocks agree the delay passed, so moving the wall
     * clock forward cannot unlock a request early. Legacy rows without an elapsed
     * anchor fall back to wall clock only. If an anchor exists but the caller did
     * not supply elapsed time, fail closed.
     *
     * Reboot: elapsedRealtime resets, so nowElapsedMs < requestedElapsedMs means the
     * device rebooted since the request. The monotonic wait then restarts from boot:
     * the full delay must elapse again since boot (nowElapsedMs >= delay) in addition
     * to the wall-clock deadline. Stricter, never weaker.
     */
    fun canExecute(
        request: WeakenRequest,
        nowMs: Long,
        nowElapsedMs: Long = NO_ELAPSED_ANCHOR
    ): Boolean {
        if (request.status != RequestStatus.PENDING) return false
        if (nowMs < request.executeAtMs) return false
        if (request.requestedElapsedMs < 0 || request.executeElapsedMs < request.requestedElapsedMs) {
            return true // legacy row, no anchor
        }
        if (nowElapsedMs < 0) return false // anchored but caller gave no elapsed: fail closed
        return if (nowElapsedMs >= request.requestedElapsedMs) {
            nowElapsedMs >= request.executeElapsedMs
        } else {
            // Reboot since request: require the full delay again since boot.
            nowElapsedMs >= request.executeElapsedMs - request.requestedElapsedMs
        }
    }

    fun remainingMillis(
        request: WeakenRequest,
        nowMs: Long,
        nowElapsedMs: Long = NO_ELAPSED_ANCHOR
    ): Long {
        if (request.status != RequestStatus.PENDING) return 0L
        val wallRemaining = (request.executeAtMs - nowMs).coerceAtLeast(0L)
        if (request.requestedElapsedMs < 0 || nowElapsedMs < 0) return wallRemaining
        val elapsedRemaining = if (nowElapsedMs >= request.requestedElapsedMs) {
            (request.executeElapsedMs - nowElapsedMs).coerceAtLeast(0L)
        } else {
            ((request.executeElapsedMs - request.requestedElapsedMs) - nowElapsedMs).coerceAtLeast(0L)
        }
        return maxOf(wallRemaining, elapsedRemaining)
    }

    fun formatRemainingArabic(remainingMs: Long): String {
        if (remainingMs <= 0L) return "جاهز للتنفيذ الآن"
        val totalMinutes = remainingMs / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "متبقي $hours س و $minutes د"
            hours > 0 -> "متبقي $hours ساعة"
            else -> "متبقي $minutes دقيقة"
        }
    }

    fun requestsForInventoryDay(
        requests: List<WeakenRequest>,
        dayStartMs: Long,
        dayEndMs: Long
    ): List<WeakenRequest> {
        return requests.filter { it.requestedAtMs in dayStartMs..dayEndMs }
    }
}
