package com.rafeek.app.domain

data class ReportFieldOptions(
    val includeProtectiveDays: Boolean = true,
    val includeWavesSurvived: Boolean = true,
    val includeCommitmentRate: Boolean = true,
    val includeSleepSummary: Boolean = false,
    val includeMoodSummary: Boolean = false,
    val includeWeakenRequests: Boolean = false,
    val includePersonalNote: Boolean = false
)

object ReportBuilder {

    fun buildCompanionReport(
        options: ReportFieldOptions,
        metrics: CumulativeMetrics,
        avgSleepHours: Float?,
        avgMood: Float?,
        weakenRequestsCount: Int,
        personalNote: String,
        dateLabel: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("تقرير متابعة مختصر — $dateLabel")
        sb.appendLine("(مُرسَل باختيارك من تطبيق رفيق — أوفلاين بالكامل)")
        sb.appendLine()

        if (options.includeProtectiveDays) {
            sb.appendLine("• الأيام الحامية التراكمية: ${metrics.cumulativeProtectiveDays} يومًا")
        }
        if (options.includeWavesSurvived) {
            sb.appendLine("• الموجات التي نجت: ${metrics.totalWavesSurvived} موجة")
        }
        if (options.includeCommitmentRate) {
            sb.appendLine("• نسبة الالتزام بالخطوات الحامية: ${metrics.commitmentPercent}%")
        }
        if (options.includeSleepSummary && avgSleepHours != null) {
            sb.appendLine("• متوسط النوم: ${String.format("%.1f", avgSleepHours)} ساعة")
        }
        if (options.includeMoodSummary && avgMood != null) {
            sb.appendLine("• متوسط المزاج العام: ${String.format("%.1f", avgMood)} / 5")
        }
        if (options.includeWeakenRequests) {
            sb.appendLine("• طلبات إضعاف الحماية المسجّلة: $weakenRequestsCount")
        }
        if (options.includePersonalNote && personalNote.isNotBlank()) {
            sb.appendLine()
            sb.appendLine("ملاحظة شخصية:")
            sb.appendLine(personalNote.trim())
        }
        sb.appendLine()
        sb.append("جزاك الله خيرًا على وجودك ومساندتك.")
        return sb.toString()
    }
}
