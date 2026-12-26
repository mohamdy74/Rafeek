package com.rafeek.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rafeek.app.domain.PrayerScheduleConfig
import com.rafeek.app.domain.ProtectionWindowConfig
import com.rafeek.app.domain.ProtectionWindowMode
import com.rafeek.app.domain.WeakenDelayEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rafeek_prefs")

data class UserPrefsState(
    val darkTheme: Boolean = true,
    val flagSecure: Boolean = true,
    val discreetNotifications: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val blockerEnabled: Boolean = true,
    val protectionWindowEnabled: Boolean = false,
    val protectionWindowMode: String = ProtectionWindowMode.BLOCKLIST.name,
    val protectionStartHour: Int = 20,
    val protectionStartMinute: Int = 0,
    val protectionEndHour: Int = 3,
    val protectionEndMinute: Int = 0,
    val windowBlockedPackages: Set<String> = emptySet(),
    val allowedPackages: Set<String> = ProtectionWindowConfig.DEFAULT_ALLOWED_CANDIDATES,
    val weakenDelayHours: Int = WeakenDelayEngine.DEFAULT_DELAY_HOURS,
    val antiTamperEnabled: Boolean = false,
    val activeLifeMode: String = "NORMAL",
    val reasonCardText: String = "أنت أغلى من لحظة هروب عابرة. تذكّر وعدك لنفسك ولربك، وسكينة ما بعد الثبات.",
    val selfVoicePath: String = "",
    val innerChildLetterVoicePath: String = "",
    val lastActiveDateKey: String = "",
    val lastDeepInventoryPromptKey: String = "",
    val dailyBaselineMinutes: Int = 45,
    val autoCalcPrayerTimes: Boolean = true,
    val egyptDstEnabled: Boolean = false,
    val prayerSchedule: PrayerScheduleConfig = PrayerScheduleConfig(),
    val lastAbsencePromptMs: Long = 0L,
    val githubRepo: String = "",
    val autoCheckUpdates: Boolean = false
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val DISCREET_NOTIFS = booleanPreferencesKey("discreet_notifs")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BLOCKER_ENABLED = booleanPreferencesKey("blocker_enabled")
        val PW_ENABLED = booleanPreferencesKey("pw_enabled")
        val PW_MODE = stringPreferencesKey("pw_mode")
        val PW_START_H = intPreferencesKey("pw_start_h")
        val PW_START_M = intPreferencesKey("pw_start_m")
        val PW_END_H = intPreferencesKey("pw_end_h")
        val PW_END_M = intPreferencesKey("pw_end_m")
        val WINDOW_BLOCKED_PKGS = stringSetPreferencesKey("window_blocked_pkgs")
        val ALLOWED_PKGS = stringSetPreferencesKey("allowed_pkgs")
        val WEAKEN_DELAY_HOURS = intPreferencesKey("weaken_delay_hours")
        val ANTI_TAMPER_ENABLED = booleanPreferencesKey("anti_tamper_enabled")
        val LIFE_MODE = stringPreferencesKey("life_mode")
        val REASON_CARD = stringPreferencesKey("reason_card")
        val SELF_VOICE = stringPreferencesKey("self_voice")
        val INNER_CHILD_VOICE = stringPreferencesKey("inner_child_voice")
        val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
        val LAST_DEEP_PROMPT = stringPreferencesKey("last_deep_prompt")
        val BASELINE_MIN = intPreferencesKey("baseline_min")
        val AUTO_CALC_PRAYER = booleanPreferencesKey("auto_calc_prayer")
        val EGYPT_DST = booleanPreferencesKey("egypt_dst")
        val FAJR_H = intPreferencesKey("fajr_h")
        val FAJR_M = intPreferencesKey("fajr_m")
        val DHUHR_H = intPreferencesKey("dhuhr_h")
        val DHUHR_M = intPreferencesKey("dhuhr_m")
        val ASR_H = intPreferencesKey("asr_h")
        val ASR_M = intPreferencesKey("asr_m")
        val MAGHRIB_H = intPreferencesKey("maghrib_h")
        val MAGHRIB_M = intPreferencesKey("maghrib_m")
        val ISHA_H = intPreferencesKey("isha_h")
        val ISHA_M = intPreferencesKey("isha_m")
        val LAST_ABSENCE_MS = longPreferencesKey("last_absence_ms")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    }

    val state: Flow<UserPrefsState> = context.dataStore.data.map { p ->
        UserPrefsState(
            darkTheme = p[Keys.DARK_THEME] ?: true,
            flagSecure = p[Keys.FLAG_SECURE] ?: true,
            discreetNotifications = p[Keys.DISCREET_NOTIFS] ?: true,
            pinEnabled = p[Keys.PIN_ENABLED] ?: false,
            pinHash = p[Keys.PIN_HASH] ?: "",
            pinSalt = p[Keys.PIN_SALT] ?: "",
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
            blockerEnabled = p[Keys.BLOCKER_ENABLED] ?: true,
            protectionWindowEnabled = p[Keys.PW_ENABLED] ?: false,
            protectionWindowMode = p[Keys.PW_MODE] ?: ProtectionWindowMode.BLOCKLIST.name,
            protectionStartHour = p[Keys.PW_START_H] ?: 20,
            protectionStartMinute = p[Keys.PW_START_M] ?: 0,
            protectionEndHour = p[Keys.PW_END_H] ?: 3,
            protectionEndMinute = p[Keys.PW_END_M] ?: 0,
            windowBlockedPackages = p[Keys.WINDOW_BLOCKED_PKGS] ?: emptySet(),
            allowedPackages = p[Keys.ALLOWED_PKGS] ?: ProtectionWindowConfig.DEFAULT_ALLOWED_CANDIDATES,
            weakenDelayHours = p[Keys.WEAKEN_DELAY_HOURS] ?: WeakenDelayEngine.DEFAULT_DELAY_HOURS,
            antiTamperEnabled = p[Keys.ANTI_TAMPER_ENABLED] ?: false,
            activeLifeMode = p[Keys.LIFE_MODE] ?: "NORMAL",
            reasonCardText = p[Keys.REASON_CARD]
                ?: "أنت أغلى من لحظة هروب عابرة. تذكّر وعدك لنفسك ولربك، وسكينة ما بعد الثبات.",
            selfVoicePath = p[Keys.SELF_VOICE] ?: "",
            innerChildLetterVoicePath = p[Keys.INNER_CHILD_VOICE] ?: "",
            lastActiveDateKey = p[Keys.LAST_ACTIVE_DATE] ?: "",
            lastDeepInventoryPromptKey = p[Keys.LAST_DEEP_PROMPT] ?: "",
            dailyBaselineMinutes = p[Keys.BASELINE_MIN] ?: 45,
            autoCalcPrayerTimes = p[Keys.AUTO_CALC_PRAYER] ?: true,
            egyptDstEnabled = p[Keys.EGYPT_DST] ?: false,
            prayerSchedule = PrayerScheduleConfig(
                fajrHour = p[Keys.FAJR_H] ?: 5,
                fajrMinute = p[Keys.FAJR_M] ?: 10,
                dhuhrHour = p[Keys.DHUHR_H] ?: 12,
                dhuhrMinute = p[Keys.DHUHR_M] ?: 5,
                asrHour = p[Keys.ASR_H] ?: 14,
                asrMinute = p[Keys.ASR_M] ?: 55,
                maghribHour = p[Keys.MAGHRIB_H] ?: 17,
                maghribMinute = p[Keys.MAGHRIB_M] ?: 5,
                ishaHour = p[Keys.ISHA_H] ?: 18,
                ishaMinute = p[Keys.ISHA_M] ?: 30
            ),
            lastAbsencePromptMs = p[Keys.LAST_ABSENCE_MS] ?: 0L,
            githubRepo = p[Keys.GITHUB_REPO] ?: "",
            autoCheckUpdates = p[Keys.AUTO_CHECK_UPDATES] ?: false
        )
    }

    suspend fun getOnce(): UserPrefsState = state.first()

    suspend fun setDarkTheme(enabled: Boolean) = context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    suspend fun setFlagSecure(enabled: Boolean) = context.dataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    suspend fun setDiscreetNotifications(enabled: Boolean) = context.dataStore.edit { it[Keys.DISCREET_NOTIFS] = enabled }
    suspend fun setBlockerEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.BLOCKER_ENABLED] = enabled }
    suspend fun setProtectionWindowEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.PW_ENABLED] = enabled }
    suspend fun setProtectionWindowMode(mode: String) = context.dataStore.edit { it[Keys.PW_MODE] = mode }

    suspend fun setProtectionWindowTimes(startH: Int, startM: Int, endH: Int, endM: Int) {
        context.dataStore.edit {
            it[Keys.PW_START_H] = startH.coerceIn(0, 23)
            it[Keys.PW_START_M] = startM.coerceIn(0, 59)
            it[Keys.PW_END_H] = endH.coerceIn(0, 23)
            it[Keys.PW_END_M] = endM.coerceIn(0, 59)
        }
    }

    suspend fun setWindowBlockedPackages(pkgs: Set<String>) = context.dataStore.edit { it[Keys.WINDOW_BLOCKED_PKGS] = pkgs }
    suspend fun setAllowedPackages(pkgs: Set<String>) = context.dataStore.edit { it[Keys.ALLOWED_PKGS] = pkgs }
    suspend fun setWeakenDelayHours(hours: Int) = context.dataStore.edit { it[Keys.WEAKEN_DELAY_HOURS] = hours.coerceAtLeast(0) }
    suspend fun setAntiTamperEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.ANTI_TAMPER_ENABLED] = enabled }
    suspend fun setLifeMode(mode: String) = context.dataStore.edit { it[Keys.LIFE_MODE] = mode }
    suspend fun setReasonCard(text: String) = context.dataStore.edit { it[Keys.REASON_CARD] = text }
    suspend fun setSelfVoicePath(path: String) = context.dataStore.edit { it[Keys.SELF_VOICE] = path }
    suspend fun setInnerChildVoicePath(path: String) = context.dataStore.edit { it[Keys.INNER_CHILD_VOICE] = path }
    suspend fun setLastActiveDate(dateKey: String) = context.dataStore.edit { it[Keys.LAST_ACTIVE_DATE] = dateKey }
    suspend fun setLastDeepPrompt(key: String) = context.dataStore.edit { it[Keys.LAST_DEEP_PROMPT] = key }
    suspend fun setBiometricEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    suspend fun setAutoCalcPrayerTimes(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_CALC_PRAYER] = enabled }
    suspend fun setEgyptDstEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.EGYPT_DST] = enabled }
    suspend fun setLastAbsencePromptMs(ms: Long) = context.dataStore.edit { it[Keys.LAST_ABSENCE_MS] = ms }
    suspend fun setGithubRepo(repo: String) = context.dataStore.edit { it[Keys.GITHUB_REPO] = repo.trim() }
    suspend fun setAutoCheckUpdates(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }

    suspend fun setPin(enabled: Boolean, hash: String, salt: String) {
        context.dataStore.edit {
            it[Keys.PIN_ENABLED] = enabled
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
        }
    }

    suspend fun setPrayerSchedule(cfg: PrayerScheduleConfig) {
        context.dataStore.edit {
            it[Keys.FAJR_H] = cfg.fajrHour; it[Keys.FAJR_M] = cfg.fajrMinute
            it[Keys.DHUHR_H] = cfg.dhuhrHour; it[Keys.DHUHR_M] = cfg.dhuhrMinute
            it[Keys.ASR_H] = cfg.asrHour; it[Keys.ASR_M] = cfg.asrMinute
            it[Keys.MAGHRIB_H] = cfg.maghribHour; it[Keys.MAGHRIB_M] = cfg.maghribMinute
            it[Keys.ISHA_H] = cfg.ishaHour; it[Keys.ISHA_M] = cfg.ishaMinute
        }
    }

    suspend fun clearAll() = context.dataStore.edit { it.clear() }
}
