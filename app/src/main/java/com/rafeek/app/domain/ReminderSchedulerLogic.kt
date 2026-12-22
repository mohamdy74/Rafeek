package com.rafeek.app.domain

data class ScheduledReminder(
    val id: String,
    val titleDiscreet: String,
    val bodyDiscreet: String,
    val hour: Int,
    val minute: Int,
    val category: String
)

data class PrayerScheduleConfig(
    val fajrHour: Int = 5, val fajrMinute: Int = 10,
    val dhuhrHour: Int = 12, val dhuhrMinute: Int = 5,
    val asrHour: Int = 14, val asrMinute: Int = 55,
    val maghribHour: Int = 17, val maghribMinute: Int = 5,
    val ishaHour: Int = 18, val ishaMinute: Int = 30
)

object ReminderSchedulerLogic {

    /**
     * Combines fixed anchors (morning, 19:30 pre-risk, evening inventory),
     * learned peak risk window minus 45 minutes, and prayer-linked reminders
     * using discreet lockscreen phrasing.
     */
    fun buildDailyReminders(
        prayer: PrayerScheduleConfig,
        morningHour: Int = 7,
        morningMinute: Int = 30,
        preRiskHour: Int = 19,
        preRiskMinute: Int = 30,
        eveningHour: Int = 21,
        eveningMinute: Int = 45,
        learnedPeakRiskHour: Int? = null
    ): List<ScheduledReminder> {
        val list = mutableListOf(
            ScheduledReminder(
                id = "morning_renewal",
                titleDiscreet = "بداية هادئة",
                bodyDiscreet = "دقيقة لترتيب نية اليوم ومهمة واحدة.",
                hour = morningHour,
                minute = morningMinute,
                category = "FIXED"
            ),
            ScheduledReminder(
                id = "pre_risk_1930",
                titleDiscreet = "فحص المساء",
                bodyDiscreet = "وقفة سريعة لتأمين بقية يومك.",
                hour = preRiskHour,
                minute = preRiskMinute,
                category = "PRE_RISK"
            ),
            ScheduledReminder(
                id = "evening_inventory",
                titleDiscreet = "ملخص اليوم",
                bodyDiscreet = "سجّل دقيقتين قبل النوم براحة.",
                hour = eveningHour,
                minute = eveningMinute,
                category = "EVENING"
            )
        )

        // Add prayer-linked gentle reminders (+15 min after Fajr, +10 min after Maghrib, +10 min after Isha)
        val afterFajr = addMinutes(prayer.fajrHour, prayer.fajrMinute, 15)
        list.add(
            ScheduledReminder(
                id = "after_fajr",
                titleDiscreet = "ورد الصباح",
                bodyDiscreet = "تثبيت سريع بعد الفجر لليوم فقط.",
                hour = afterFajr.first,
                minute = afterFajr.second,
                category = "PRAYER"
            )
        )
        val afterIsha = addMinutes(prayer.ishaHour, prayer.ishaMinute, 10)
        list.add(
            ScheduledReminder(
                id = "after_isha",
                titleDiscreet = "تهدئة الإيقاع",
                bodyDiscreet = "خفف الشاشة ورتّب ما بقي من ليلتك.",
                hour = afterIsha.first,
                minute = afterIsha.second,
                category = "PRAYER"
            )
        )

        // Learned risk window alert: 45 minutes BEFORE peak hour
        if (learnedPeakRiskHour != null) {
            val preLearned = addMinutes(learnedPeakRiskHour, 0, -45)
            list.add(
                ScheduledReminder(
                    id = "learned_pre_risk",
                    titleDiscreet = "تذكير لطيف",
                    bodyDiscreet = "وقتك القادم يحتاج خطة بسيطة مسبقة.",
                    hour = preLearned.first,
                    minute = preLearned.second,
                    category = "LEARNED"
                )
            )
        }

        return list.sortedBy { it.hour * 60 + it.minute }
    }

    fun addMinutes(hour: Int, minute: Int, deltaMinutes: Int): Pair<Int, Int> {
        val total = ((hour * 60 + minute + deltaMinutes) % 1440 + 1440) % 1440
        return (total / 60) to (total % 60)
    }

    fun isLateNightLongUsageAlertNeeded(
        hour: Int,
        minute: Int,
        config: ProtectionWindowConfig,
        continuousMinutes: Int,
        thresholdMinutes: Int = 25
    ): Boolean {
        return ProtectionWindowEngine.isInsideWindow(hour, minute, config) &&
            continuousMinutes >= thresholdMinutes
    }
}
