package com.rafeek.app.domain

enum class WeakenActionType(val labelAr: String) {
    DISABLE_BLOCKER("إيقاف الحظر مؤقتًا"),
    REMOVE_BLOCKED_APP("حذف تطبيق من الحظر"),
    REMOVE_BLOCKED_SITE("حذف موقع من الحظر"),
    REMOVE_BLOCKED_KEYWORD("حذف كلمة من الحظر"),
    ADD_ALLOWED_APP("إضافة تطبيق لقائمة السماح الليلية"),
    DISABLE_DEVICE_ADMIN("تعطيل حماية الحذف"),
    SHORTEN_PROTECTION_WINDOW("تقليص نافذة الحماية"),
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
    val status: RequestStatus = RequestStatus.PENDING
)

/**
 * Core safety rule from brief:
 * - Strengthening rules happens IMMEDIATELY.
 * - Any weakening, disabling, or uninstalling waits a mandatory 24 hours
 *   and is recorded so it shows up in the evening inventory.
 */
object WeakenDelayEngine {

    const val DELAY_MS: Long = 24L * 60L * 60L * 1000L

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
        nowMs: Long
    ): WeakenRequest {
        return WeakenRequest(
            actionType = actionType,
            targetValue = targetValue,
            label = label,
            requestedAtMs = nowMs,
            executeAtMs = nowMs + DELAY_MS,
            status = RequestStatus.PENDING
        )
    }

    fun canExecute(request: WeakenRequest, nowMs: Long): Boolean {
        return request.status == RequestStatus.PENDING && nowMs >= request.executeAtMs
    }

    fun remainingMillis(request: WeakenRequest, nowMs: Long): Long {
        if (request.status != RequestStatus.PENDING) return 0L
        return (request.executeAtMs - nowMs).coerceAtLeast(0L)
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
