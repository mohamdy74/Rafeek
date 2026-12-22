package com.rafeek.app.domain

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * 100% offline prayer time calculator tuned for Egypt (Egyptian General Authority of Survey:
 * Fajr 19.5°, Isha 17.5°), defaulting to Sharqia/Cairo coordinates (30.48°N, 31.34°E, UTC+2).
 */
object EgyptPrayerCalculator {

    fun calculateForDate(
        date: LocalDate,
        latitude: Double = 30.48,
        longitude: Double = 31.34,
        timeZoneOffsetHours: Double = 2.0
    ): PrayerScheduleConfig {
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = fixHour(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqt = q / 15.0 - ra

        val dhuhr = 12.0 + timeZoneOffsetHours - longitude / 15.0 - eqt
        val fajrOffset = sunAngleTimeOffset(19.5, latitude, decl)
        val ishaOffset = sunAngleTimeOffset(17.5, latitude, decl)
        val maghribOffset = sunAngleTimeOffset(0.833, latitude, decl)

        // Shafi'i Asr shadow factor = 1.
        // Sun is ABOVE the horizon at Asr, so depression angle is negative.
        val asrAltitude = atanDeg(1.0 / (1.0 + tanDeg(kotlin.math.abs(latitude - decl))))
        val asrOffset = sunAngleTimeOffset(-asrAltitude, latitude, decl)

        val fajr = toHourMin(dhuhr - fajrOffset)
        val dhuhrHM = toHourMin(dhuhr)
        val asr = toHourMin(dhuhr + asrOffset)
        val maghrib = toHourMin(dhuhr + maghribOffset)
        val isha = toHourMin(dhuhr + ishaOffset)

        return PrayerScheduleConfig(
            fajrHour = fajr.first, fajrMinute = fajr.second,
            dhuhrHour = dhuhrHM.first, dhuhrMinute = dhuhrHM.second,
            asrHour = asr.first, asrMinute = asr.second,
            maghribHour = maghrib.first, maghribMinute = maghrib.second,
            ishaHour = isha.first, ishaMinute = isha.second
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunAngleTimeOffset(depressionAngle: Double, lat: Double, decl: Double): Double {
        val term = (-sinDeg(depressionAngle) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(term.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun toHourMin(hours: Double): Pair<Int, Int> {
        val hNorm = fixHour(hours)
        val totalMinutes = kotlin.math.round(hNorm * 60.0).toInt() % 1440
        return (totalMinutes / 60) to (totalMinutes % 60)
    }

    private fun fixAngle(a: Double): Double = (a % 360.0 + 360.0) % 360.0
    private fun fixHour(h: Double): Double = (h % 24.0 + 24.0) % 24.0
    private fun sinDeg(d: Double): Double = sin(d * PI / 180.0)
    private fun cosDeg(d: Double): Double = cos(d * PI / 180.0)
    private fun tanDeg(d: Double): Double = tan(d * PI / 180.0)
    private fun asinDeg(x: Double): Double = asin(x) * 180.0 / PI
    private fun acosDeg(x: Double): Double = acos(x) * 180.0 / PI
    private fun atanDeg(x: Double): Double = kotlin.math.atan(x) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
}

data class BlockerPresetItem(val ruleType: String, val value: String, val label: String)
data class BlockerPreset(val id: String, val titleAr: String, val subtitleAr: String, val items: List<BlockerPresetItem>)

object BlockerPresets {
    val ALL: List<BlockerPreset> = listOf(
        BlockerPreset(
            id = "social_night",
            titleAr = "قالب السوشيال الليلي",
            subtitleAr = "إنستجرام، تيك توك، إكس، ريديت، سناب شات",
            items = listOf(
                BlockerPresetItem("APP", "com.instagram.android", "Instagram"),
                BlockerPresetItem("APP", "com.zhiliaoapp.musically", "TikTok"),
                BlockerPresetItem("APP", "com.twitter.android", "X / Twitter"),
                BlockerPresetItem("APP", "com.reddit.frontpage", "Reddit"),
                BlockerPresetItem("APP", "com.snapchat.android", "Snapchat")
            )
        ),
        BlockerPreset(
            id = "alt_browsers",
            titleAr = "قالب المتصفحات البديلة",
            subtitleAr = "سدّ مسارات الالتفاف الشائعة",
            items = listOf(
                BlockerPresetItem("APP", "org.mozilla.firefox", "Firefox"),
                BlockerPresetItem("APP", "com.opera.browser", "Opera"),
                BlockerPresetItem("APP", "com.opera.mini.native", "Opera Mini"),
                BlockerPresetItem("APP", "com.brave.browser", "Brave"),
                BlockerPresetItem("APP", "com.duckduckgo.mobile.android", "DuckDuckGo")
            )
        ),
        BlockerPreset(
            id = "exam_focus",
            titleAr = "قالب تركيز الامتحانات",
            subtitleAr = "فيسبوك + يوتيوب + كلمات تشتيت شائعة",
            items = listOf(
                BlockerPresetItem("APP", "com.facebook.katana", "Facebook"),
                BlockerPresetItem("APP", "com.google.android.youtube", "YouTube"),
                BlockerPresetItem("KEYWORD", "reels", "Reels"),
                BlockerPresetItem("KEYWORD", "shorts", "Shorts")
            )
        )
    )
}

object SmartToolSuggester {
    data class ToolSuggestion(val toolName: String, val reasonAr: String)

    fun suggestForHour(hour: Int, waves: List<WaveTimestamp>): ToolSuggestion {
        val windowWaves = waves.filter { it.survived && kotlin.math.abs(it.hour - hour) <= 2 }
        val pool = if (windowWaves.isNotEmpty()) windowWaves else waves.filter { it.survived }
        val best = pool
            .filter { it.toolUsed.isNotBlank() }
            .groupBy { it.toolUsed }
            .maxByOrNull { (_, list) -> list.size * 2.0 + list.map { it.postRelief }.average() }
            ?.key

        if (best != null) {
            return ToolSuggestion(
                toolName = best,
                reasonAr = "أنجح أداة في سجلك حول هذا الوقت."
            )
        }
        return when {
            hour >= 22 || hour < 4 -> ToolSuggestion("وضوء وماء بارد", "أنسب خطوة لكسر السهر والاندفاع الليلي.")
            hour in 4..10 -> ToolSuggestion("ركعتان ودعاء", "بداية هادئة تثبّت يومك لليوم فقط.")
            else -> ToolSuggestion("تنفس 4-4-6-2", "90 ثانية قد تكفي لاستعادة الهدوء، وحتى التأجيل وحده إنجاز.")
        }
    }
}
