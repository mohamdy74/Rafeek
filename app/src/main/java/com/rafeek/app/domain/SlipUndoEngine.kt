package com.rafeek.app.domain

data class SlipRecordState(
    val id: Long,
    val timestampMs: Long,
    val undone: Boolean = false
)

/**
 * 30-minute undo window for accidental slip logging,
 * plus structured 24-hour compassionate return plan.
 */
object SlipUndoEngine {

    const val UNDO_WINDOW_MS: Long = 30L * 60L * 1000L

    fun undoDeadlineMs(loggedAtMs: Long): Long = loggedAtMs + UNDO_WINDOW_MS

    fun canUndo(record: SlipRecordState, nowMs: Long): Boolean {
        return !record.undone && nowMs <= undoDeadlineMs(record.timestampMs) && nowMs >= record.timestampMs
    }

    fun remainingUndoSeconds(record: SlipRecordState, nowMs: Long): Long {
        if (!canUndo(record, nowMs)) return 0L
        return ((undoDeadlineMs(record.timestampMs) - nowMs) / 1000L).coerceAtLeast(0L)
    }

    data class RecoveryStep(val key: String, val titleAr: String, val subtitleAr: String)

    val postSlip24hSteps: List<RecoveryStep> = listOf(
        RecoveryStep(
            key = "tawbah",
            titleAr = "توبة وغُسل وركعتان",
            subtitleAr = "باب التوبة مفتوح دائمًا — ارجع إلى الله برجاء وصدق لا بجلد."
        ),
        RecoveryStep(
            key = "close_gap",
            titleAr = "تقفيل ثغرة واحدة فورًا",
            subtitleAr = "من أين دخلت الزلة؟ تطبيق؟ متصفح؟ وقت فراغ؟ اقفل هذا الباب الآن."
        ),
        RecoveryStep(
            key = "autopsy",
            titleAr = "تشريح هادئ بلا جلد",
            subtitleAr = "اكتب الحلقات: حالة الجسم ← الفكرة ← الشعور ← الفعل ← البديل القادم."
        ),
        RecoveryStep(
            key = "basics",
            titleAr = "رجوع للأساسيات اليوم",
            subtitleAr = "نوم منضبط، أكل متوازن، صلاة في وقتها، تواصل مع رفيق بشري أو إشغال نافع."
        )
    )
}
