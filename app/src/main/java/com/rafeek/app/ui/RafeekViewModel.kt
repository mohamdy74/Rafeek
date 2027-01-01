package com.rafeek.app.ui

import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rafeek.app.blocker.InstalledAppInfo
import com.rafeek.app.blocker.PermissionHealth
import com.rafeek.app.blocker.PermissionStatusHelper
import com.rafeek.app.core.audio.LocalVoiceManager
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.core.data.BlockerRuleEntity
import com.rafeek.app.core.data.CapsuleProgressEntity
import com.rafeek.app.core.data.CompanionContactEntity
import com.rafeek.app.core.data.DailyCheckInEntity
import com.rafeek.app.core.data.DeepInventoryEntity
import com.rafeek.app.core.data.PatternEntryEntity
import com.rafeek.app.core.data.PendingWeakenRequestEntity
import com.rafeek.app.core.data.RafeekDatabase
import com.rafeek.app.core.data.SlipLogEntity
import com.rafeek.app.core.data.TamperEventEntity
import com.rafeek.app.core.data.UserPrefsState
import com.rafeek.app.core.data.UserPreferences
import com.rafeek.app.core.data.WaveLogEntity
import com.rafeek.app.core.security.BackupManager
import com.rafeek.app.core.security.SecurityManager
import com.rafeek.app.core.update.InAppUpdateManager
import com.rafeek.app.core.update.UpdateUiState
import com.rafeek.app.domain.BlockerPreset
import com.rafeek.app.domain.CumulativeMetrics
import com.rafeek.app.domain.DaySnapshot
import com.rafeek.app.domain.DescriptiveCorrelations
import com.rafeek.app.domain.EgyptPrayerCalculator
import com.rafeek.app.domain.HeatmapDayCell
import com.rafeek.app.domain.MetricsAndHeatmapEngine
import com.rafeek.app.domain.ProtectionWindowMode
import com.rafeek.app.domain.PrayerScheduleConfig
import com.rafeek.app.domain.ReportBuilder
import com.rafeek.app.domain.ReportFieldOptions
import com.rafeek.app.domain.RequestStatus
import com.rafeek.app.domain.SlipRecordState
import com.rafeek.app.domain.SlipUndoEngine
import com.rafeek.app.domain.SmartToolSuggester
import com.rafeek.app.domain.WaveTimestamp
import com.rafeek.app.domain.WeakenActionType
import com.rafeek.app.domain.WeakenDelayEngine
import com.rafeek.app.domain.WeakenRequest
import com.rafeek.app.guardian.GuardianScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Immutable
data class RafeekUiState(
    val todayKey: String = LocalDate.now().toString(),
    val prefs: UserPrefsState = UserPrefsState(),
    val todayCheckIn: DailyCheckInEntity = DailyCheckInEntity(dateKey = LocalDate.now().toString()),
    val allCheckIns: List<DailyCheckInEntity> = emptyList(),
    val allWaves: List<WaveLogEntity> = emptyList(),
    val allSlips: List<SlipLogEntity> = emptyList(),
    val blockerRules: List<BlockerRuleEntity> = emptyList(),
    val weakenRequests: List<PendingWeakenRequestEntity> = emptyList(),
    val tamperEvents: List<TamperEventEntity> = emptyList(),
    val patternEntries: List<PatternEntryEntity> = emptyList(),
    val decryptedPatternBodies: Map<Long, String> = emptyMap(),
    val deepInventory: List<DeepInventoryEntity> = emptyList(),
    val decryptedDeepAnswers: Map<String, String> = emptyMap(),
    val capsuleProgress: List<CapsuleProgressEntity> = emptyList(),
    val companions: List<CompanionContactEntity> = emptyList(),
    val metrics: CumulativeMetrics = MetricsAndHeatmapEngine.computeCumulativeMetrics(emptyList(), emptyList(), emptyList()),
    val heatmapCells: List<HeatmapDayCell> = emptyList(),
    val correlations: DescriptiveCorrelations = MetricsAndHeatmapEngine.computeCorrelations(emptyList(), emptyList()),
    val rankedWaveTools: List<String> = StaticArabicContent.WAVE_TOOLS,
    val suggestedTool: SmartToolSuggester.ToolSuggestion = SmartToolSuggester.suggestForHour(LocalTime.now().hour, emptyList())
)

class RafeekViewModel(application: Application) : AndroidViewModel(application) {

    private val db = RafeekDatabase.getInstance(application)
    private val dao = db.dao()
    val prefs = UserPreferences(application)
    val voiceManager = LocalVoiceManager(application)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _permissionHealth = MutableStateFlow(PermissionHealth(false, false, false, false, false))
    val permissionHealth: StateFlow<PermissionHealth> = _permissionHealth.asStateFlow()

    val updateState: StateFlow<UpdateUiState> = InAppUpdateManager.state

    init {
        refreshBlockerEnvironment(forceReloadApps = true)
        viewModelScope.launch {
            val p = prefs.getOnce()
            if (p.autoCalcPrayerTimes) {
                runCatching {
                    val tzOffset = if (p.egyptDstEnabled) 3.0 else 2.0
                    prefs.setPrayerSchedule(EgyptPrayerCalculator.calculateForDate(LocalDate.now(), timeZoneOffsetHours = tzOffset))
                    GuardianScheduler.scheduleAllDailyReminders(getApplication())
                }
            }
            if (p.autoCheckUpdates && p.githubRepo.isNotBlank()) {
                InAppUpdateManager.checkForUpdate(getApplication(), p.githubRepo)
            }
        }
    }

    fun refreshBlockerEnvironment(forceReloadApps: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            _permissionHealth.value = PermissionStatusHelper.check(app)
            if (forceReloadApps || _installedApps.value.isEmpty()) {
                _installedApps.value = PermissionStatusHelper.getLaunchableApps(app)
            }
        }
    }

    val uiState: StateFlow<RafeekUiState> = combine(
        prefs.state,
        dao.observeAllCheckIns(),
        dao.observeAllWaves(),
        dao.observeAllSlips(),
        dao.observeAllRules(),
        dao.observeAllWeakenRequests(),
        dao.observeTamperEvents(),
        dao.observePatternEntries(),
        dao.observeDeepInventory(),
        dao.observeCapsuleProgress(),
        dao.observeCompanions()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val p = arr[0] as UserPrefsState
        @Suppress("UNCHECKED_CAST")
        val checkIns = arr[1] as List<DailyCheckInEntity>
        @Suppress("UNCHECKED_CAST")
        val waves = arr[2] as List<WaveLogEntity>
        @Suppress("UNCHECKED_CAST")
        val slips = arr[3] as List<SlipLogEntity>
        @Suppress("UNCHECKED_CAST")
        val rules = arr[4] as List<BlockerRuleEntity>
        @Suppress("UNCHECKED_CAST")
        val weakenReqs = arr[5] as List<PendingWeakenRequestEntity>
        @Suppress("UNCHECKED_CAST")
        val tampers = arr[6] as List<TamperEventEntity>
        @Suppress("UNCHECKED_CAST")
        val patterns = arr[7] as List<PatternEntryEntity>
        @Suppress("UNCHECKED_CAST")
        val deep = arr[8] as List<DeepInventoryEntity>
        @Suppress("UNCHECKED_CAST")
        val capsules = arr[9] as List<CapsuleProgressEntity>
        @Suppress("UNCHECKED_CAST")
        val companions = arr[10] as List<CompanionContactEntity>

        val todayKey = LocalDate.now().toString()
        val today = checkIns.firstOrNull { it.dateKey == todayKey } ?: DailyCheckInEntity(dateKey = todayKey)

        val snapshots = buildDaySnapshots(checkIns, waves, slips)
        val waveTs = waves.map {
            WaveTimestamp(it.dayOfWeekIso, it.hour, it.survived, it.toolUsed, it.postRelief)
        }
        val metrics = MetricsAndHeatmapEngine.computeCumulativeMetrics(
            days = snapshots,
            waves = waveTs,
            recoveryDurationsMinutes = emptyList(),
            dailyBaselineMinutesPerProtectedDay = p.dailyBaselineMinutes
        )
        val heatmap = MetricsAndHeatmapEngine.buildCompassionateHeatmap(snapshots, LocalDate.now(), 28)
        val corr = MetricsAndHeatmapEngine.computeCorrelations(snapshots, waveTs)
        val ranked = MetricsAndHeatmapEngine.rankToolsByEffectiveness(StaticArabicContent.WAVE_TOOLS, waveTs)
        val suggested = SmartToolSuggester.suggestForHour(LocalTime.now().hour, waveTs)

        val decryptedPatterns = patterns.associate { it.id to SecurityManager.decryptLocal(it.bodyEncrypted) }
        val decryptedDeep = deep.associate { it.promptKey to SecurityManager.decryptLocal(it.answerEncrypted) }

        RafeekUiState(
            todayKey = todayKey,
            prefs = p,
            todayCheckIn = today,
            allCheckIns = checkIns,
            allWaves = waves,
            allSlips = slips,
            blockerRules = rules,
            weakenRequests = weakenReqs,
            tamperEvents = tampers,
            patternEntries = patterns,
            decryptedPatternBodies = decryptedPatterns,
            deepInventory = deep,
            decryptedDeepAnswers = decryptedDeep,
            capsuleProgress = capsules,
            companions = companions,
            metrics = metrics,
            heatmapCells = heatmap,
            correlations = corr,
            rankedWaveTools = ranked,
            suggestedTool = suggested
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RafeekUiState())

    private fun buildDaySnapshots(
        checkIns: List<DailyCheckInEntity>,
        waves: List<WaveLogEntity>,
        slips: List<SlipLogEntity>
    ): List<DaySnapshot> {
        val keys = (checkIns.map { it.dateKey } + waves.map { it.dateKey } + slips.map { it.dateKey }).toSet()
        return keys.map { key ->
            val ci = checkIns.firstOrNull { it.dateKey == key }
            val dayWaves = waves.filter { it.dateKey == key && it.survived }
            val daySlips = slips.filter { it.dateKey == key && !it.undone }
            DaySnapshot(
                dateKey = key,
                hasMorningRenewal = ci?.morningRenewed == true,
                hasEveningInventory = ci?.eveningNoteEncrypted?.isNotBlank() == true || ci?.eveningVoicePath != null,
                hasSingleTaskDone = ci?.singleFocusDone == true,
                wavesSurvived = dayWaves.size,
                sleepHours = ci?.sleepHours,
                moodScore = ci?.moodScore,
                activeSlipCount = daySlips.size,
                slipReturnActionDone = daySlips.any { it.tawbahDone || it.gapClosed || it.autopsyDone }
            )
        }
    }

    fun clearToast() { _toastMessage.value = null }
    private fun showToast(msg: String) { _toastMessage.value = msg }

    fun markActiveToday() = viewModelScope.launch {
        prefs.setLastActiveDate(LocalDate.now().toString())
    }

    // --- Full User-Controlled Protection & Cooldown ---
    // Strengthening (enable/add/raise delay/widen window) is instant.
    // EVERY weakening (disable/remove/lower delay/narrow window) goes through
    // requestWeakenInternal and waits the CURRENT delay. No instant path remains.
    fun setBlockerEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled) {
            prefs.setBlockerEnabled(true)
            showToast("تم تفعيل البلوكر")
        } else {
            requestWeakenInternal(WeakenActionType.DISABLE_BLOCKER, "blocker", "إيقاف البلوكر بالكامل")
        }
    }

    fun setProtectionWindowEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled) {
            prefs.setProtectionWindowEnabled(true)
            showToast("تم تفعيل نافذة وقت الخطر")
        } else {
            requestWeakenInternal(
                WeakenActionType.SHORTEN_PROTECTION_WINDOW, "window", "إيقاف نافذة وقت الخطر"
            )
        }
    }

    fun setProtectionWindowMode(mode: String) = viewModelScope.launch {
        val current = prefs.getOnce().protectionWindowMode
        // ALLOWLIST (block everything except allowed) is stronger than BLOCKLIST.
        val weakening = current == ProtectionWindowMode.ALLOWLIST.name &&
            mode == ProtectionWindowMode.BLOCKLIST.name
        if (weakening) {
            requestWeakenInternal(
                WeakenActionType.CHANGE_PROTECTION_WINDOW, "mode:$mode",
                "تخفيف وضع نافذة الحماية إلى قائمة حظر"
            )
        } else {
            prefs.setProtectionWindowMode(mode)
            showToast(
                if (mode == "BLOCKLIST") "الوضع الآن: قفل التطبيقات اللي اخترتها بس"
                else "الوضع الآن: قفل الكل ماعدا التطبيقات المسموحة"
            )
        }
    }

    fun setProtectionWindowTimes(startH: Int, startM: Int, endH: Int, endM: Int) = viewModelScope.launch {
        val p = prefs.getOnce()
        val weakening = p.protectionWindowEnabled && WeakenDelayEngine.windowChangeIsWeakening(
            oldStartMin = p.protectionStartHour * 60 + p.protectionStartMinute,
            oldEndMin = p.protectionEndHour * 60 + p.protectionEndMinute,
            newStartMin = startH * 60 + startM,
            newEndMin = endH * 60 + endM
        )
        if (weakening) {
            requestWeakenInternal(
                WeakenActionType.CHANGE_PROTECTION_WINDOW,
                "times:$startH:$startM-$endH:$endM",
                "تعديل وقت نافذة الحماية"
            )
        } else {
            prefs.setProtectionWindowTimes(startH, startM, endH, endM)
            showToast("تم تحديث وقت نافذة الحماية")
        }
    }

    fun setWeakenDelayHours(hours: Int) = viewModelScope.launch {
        val current = prefs.getOnce().weakenDelayHours
        val target = hours.coerceAtLeast(0)
        if (WeakenDelayEngine.delayChangeIsWeakening(current, target)) {
            // Lowering the delay is itself weakening: it waits the CURRENT delay.
            requestWeakenInternal(
                WeakenActionType.REDUCE_DELAY, target.toString(),
                "تقليل مهلة الإيقاف والتعديل إلى ${WeakenDelayEngine.formatDelayArabic(target)}"
            )
        } else {
            prefs.setWeakenDelayHours(target)
            showToast("مهلة الإيقاف والتعديل الآن: ${WeakenDelayEngine.formatDelayArabic(target)}")
        }
    }

    fun setAntiTamperEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled) {
            prefs.setAntiTamperEnabled(true)
            showToast("تم تفعيل حارس منع الحذف")
        } else {
            requestWeakenInternal(
                WeakenActionType.DISABLE_ANTI_TAMPER, "anti_tamper", "إيقاف حارس منع الحذف"
            )
        }
    }

    fun toggleWindowBlockedPackage(pkg: String, label: String) = viewModelScope.launch {
        val clean = pkg.trim().lowercase()
        val cur = prefs.getOnce().windowBlockedPackages.map { it.lowercase() }.toSet()
        if (clean in cur) {
            // Removing from the danger-window block list weakens: gated.
            requestWeakenInternal(
                WeakenActionType.REMOVE_WINDOW_BLOCKED_APP, clean,
                "إزالة $label من تطبيقات وقت الخطر"
            )
        } else {
            prefs.setWindowBlockedPackages(cur + clean)
            showToast("تمت إضافة $label لقائمة وقت الخطر فورًا")
        }
    }

    // --- In-App Updater ---
    fun setGithubRepo(repo: String) = viewModelScope.launch { prefs.setGithubRepo(repo) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { prefs.setAutoCheckUpdates(enabled) }
    fun checkForUpdateNow(repoOverride: String? = null) = viewModelScope.launch {
        val repo = (repoOverride ?: prefs.getOnce().githubRepo).trim()
        InAppUpdateManager.checkForUpdate(getApplication(), repo)
    }
    fun startUpdateDownload(versionName: String, apkUrl: String) = viewModelScope.launch {
        InAppUpdateManager.downloadAndPrepareInstall(getApplication(), versionName, apkUrl)
    }
    fun installReadyUpdate() {
        val st = updateState.value
        if (st is UpdateUiState.ReadyToInstall) {
            InAppUpdateManager.installApk(getApplication(), st.apkFile)
        }
    }

    // --- Egypt Offline Prayer Times ---
    fun setAutoCalcPrayerTimes(enabled: Boolean) = viewModelScope.launch {
        prefs.setAutoCalcPrayerTimes(enabled)
        showToast(if (enabled) "تم تفعيل الحساب التلقائي لمواقيت الصلاة" else "تم إيقاف التعديل التلقائي — مواعيدك اليدوية محفوظة")
    }

    fun setEgyptDstEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setEgyptDstEnabled(enabled)
        val calc = EgyptPrayerCalculator.calculateForDate(
            date = LocalDate.now(),
            timeZoneOffsetHours = if (enabled) 3.0 else 2.0
        )
        prefs.setPrayerSchedule(calc)
        GuardianScheduler.scheduleAllDailyReminders(getApplication())
        showToast(if (enabled) "تم ضبط التوقيت الصيفي (UTC+3)" else "تم ضبط التوقيت الشتوي (UTC+2)")
    }

    fun autoCalculateEgyptPrayerTimes() = viewModelScope.launch {
        val p = prefs.getOnce()
        val calc = EgyptPrayerCalculator.calculateForDate(
            date = LocalDate.now(),
            timeZoneOffsetHours = if (p.egyptDstEnabled) 3.0 else 2.0
        )
        prefs.setPrayerSchedule(calc)
        GuardianScheduler.scheduleAllDailyReminders(getApplication())
        showToast("تم حساب مواقيت الصلاة أوفلاين لمصر وتحديث التذكيرات")
    }

    // --- Daily Check-in ---
    fun updateTodayCheckIn(transform: (DailyCheckInEntity) -> DailyCheckInEntity) = viewModelScope.launch {
        val key = LocalDate.now().toString()
        val current = dao.getCheckInOnce(key) ?: DailyCheckInEntity(dateKey = key)
        dao.upsertCheckIn(transform(current).copy(updatedAtMs = System.currentTimeMillis()))
        prefs.setLastActiveDate(key)
    }

    fun saveEveningNote(text: String, hardDay: Boolean) = viewModelScope.launch {
        val enc = SecurityManager.encryptLocal(text)
        updateTodayCheckIn { it.copy(eveningNoteEncrypted = enc, hardDayMode = hardDay) }
        showToast("تم حفظ الجرد المسائي محليًا ومشفرًا")
    }

    fun saveEveningVoicePath(path: String) = viewModelScope.launch {
        updateTodayCheckIn { it.copy(eveningVoicePath = path) }
        showToast("تم حفظ التسجيل الصوتي محليًا فقط")
    }

    // --- Wave ---
    fun logWave(
        emotion: String,
        toolUsed: String,
        durationSec: Int,
        survived: Boolean,
        extended: Boolean,
        postRelief: Int,
        note: String
    ) = viewModelScope.launch {
        val now = LocalDateTime.now()
        dao.insertWave(
            WaveLogEntity(
                timestampMs = System.currentTimeMillis(),
                dateKey = now.toLocalDate().toString(),
                dayOfWeekIso = now.dayOfWeek.value,
                hour = now.hour,
                emotion = emotion,
                toolUsed = toolUsed,
                durationSec = durationSec,
                survived = survived,
                extended = extended,
                postRelief = postRelief,
                noteEncrypted = SecurityManager.encryptLocal(note)
            )
        )
        GuardianScheduler.scheduleAllDailyReminders(getApplication())
        showToast(if (survived) "عاش — الموجة عدّت بسلام" else "تم تسجيل اللحظة بلطف")
    }

    // --- Slip & 30-min Undo ---
    fun logSlip(triggerSummary: String) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        dao.insertSlip(
            SlipLogEntity(
                timestampMs = now,
                dateKey = LocalDate.now().toString(),
                triggerSummaryEncrypted = SecurityManager.encryptLocal(triggerSummary)
            )
        )
        showToast("تم التسجيل — باب التوبة مفتوح وخطة 24 ساعة جاهزة")
    }

    fun undoSlipIfAllowed(slip: SlipLogEntity) = viewModelScope.launch {
        val ok = SlipUndoEngine.canUndo(
            SlipRecordState(slip.id, slip.timestampMs, slip.undone),
            System.currentTimeMillis()
        )
        if (ok) {
            dao.updateSlip(slip.copy(undone = true))
            showToast("تم التراجع عن تسجيل الزلة")
        } else {
            showToast("انتهت مهلة التراجع (30 دقيقة)")
        }
    }

    fun updateSlipStep(slip: SlipLogEntity, field: String, value: Boolean, lesson: String? = null) = viewModelScope.launch {
        val updated = when (field) {
            "tawbah" -> slip.copy(tawbahDone = value)
            "gap" -> slip.copy(gapClosed = value)
            "autopsy" -> slip.copy(autopsyDone = value)
            "basics" -> slip.copy(basicsDone = value)
            else -> slip
        }.let { if (lesson != null) it.copy(lessonEncrypted = SecurityManager.encryptLocal(lesson)) else it }
        dao.updateSlip(updated)
    }

    // --- Blocker & 1-Tap Presets ---
    fun addBlockerRuleImmediately(ruleType: String, value: String, label: String) = viewModelScope.launch {
        val clean = value.trim()
        if (clean.isBlank()) return@launch
        dao.insertRule(BlockerRuleEntity(ruleType = ruleType, value = clean, label = label.ifBlank { clean }))
        showToast("تم تقوية الحماية فورًا")
    }

    fun applyBlockerPreset(preset: BlockerPreset) = viewModelScope.launch {
        val existing = dao.getAllRulesOnce().map { "${it.ruleType}:${it.value.lowercase()}" }.toSet()
        var added = 0
        preset.items.forEach { item ->
            val key = "${item.ruleType}:${item.value.lowercase()}"
            if (key !in existing) {
                dao.insertRule(BlockerRuleEntity(ruleType = item.ruleType, value = item.value, label = item.label))
                added += 1
            }
        }
        showToast(if (added > 0) "تم تفعيل «${preset.titleAr}» ($added قاعدة جديدة)" else "القالب مفعّل بالفعل")
    }

    fun requestWeakenAction(actionType: WeakenActionType, targetValue: String, label: String) =
        viewModelScope.launch { requestWeakenInternal(actionType, targetValue, label) }

    private suspend fun requestWeakenInternal(
        actionType: WeakenActionType,
        targetValue: String,
        label: String
    ) {
        val delayHours = prefs.getOnce().weakenDelayHours
        if (delayHours <= 0) {
            executeWeakenActionNow(actionType, targetValue)
            showToast("تم التنفيذ فورًا (المهلة مضبوطة على: فوري)")
            return
        }
        // One pending request per action+target; re-tapping does not stack or reset it.
        val alreadyPending = dao.getAllWeakenRequestsOnce().any {
            it.status == RequestStatus.PENDING.name &&
                it.actionType == actionType.name && it.targetValue == targetValue
        }
        if (alreadyPending) {
            showToast("الطلب مسجل بالفعل — ينفّذ بعد ${WeakenDelayEngine.formatDelayArabic(delayHours)} من وقت تسجيله")
            return
        }
        val req = WeakenDelayEngine.createPendingRequest(
            actionType = actionType,
            targetValue = targetValue,
            label = label,
            nowMs = System.currentTimeMillis(),
            delayHours = delayHours,
            nowElapsedMs = SystemClock.elapsedRealtime()
        )
        dao.insertWeakenRequest(
            PendingWeakenRequestEntity(
                actionType = req.actionType.name,
                targetValue = req.targetValue,
                label = req.label,
                requestedAtMs = req.requestedAtMs,
                executeAtMs = req.executeAtMs,
                requestedElapsedMs = req.requestedElapsedMs,
                executeElapsedMs = req.executeElapsedMs,
                status = req.status.name
            )
        )
        showToast(
            if (actionType == WeakenActionType.REDUCE_DELAY) {
                "تقليل المهلة طلب إضعاف — هيتطبق بعد المهلة الحالية (${WeakenDelayEngine.formatDelayArabic(delayHours)})، مش فورًا"
            } else {
                "تم تسجيل الطلب — ينفّذ بعد ${WeakenDelayEngine.formatDelayArabic(delayHours)}"
            }
        )
    }

    private suspend fun executeWeakenActionNow(actionType: WeakenActionType, targetValue: String) {
        when (actionType) {
            WeakenActionType.DISABLE_BLOCKER -> prefs.setBlockerEnabled(false)
            WeakenActionType.REMOVE_BLOCKED_APP -> dao.deleteRuleByValue("APP", targetValue)
            WeakenActionType.REMOVE_BLOCKED_SITE -> dao.deleteRuleByValue("SITE", targetValue)
            WeakenActionType.REMOVE_BLOCKED_KEYWORD -> dao.deleteRuleByValue("KEYWORD", targetValue)
            WeakenActionType.ADD_ALLOWED_APP -> {
                val cur = prefs.getOnce().allowedPackages + targetValue
                prefs.setAllowedPackages(cur)
            }
            WeakenActionType.SHORTEN_PROTECTION_WINDOW -> prefs.setProtectionWindowEnabled(false)
            WeakenActionType.DISABLE_DEVICE_ADMIN,
            WeakenActionType.DISABLE_ANTI_TAMPER -> prefs.setAntiTamperEnabled(false)
            WeakenActionType.REDUCE_DELAY ->
                targetValue.toIntOrNull()?.let { prefs.setWeakenDelayHours(it) }
            WeakenActionType.REMOVE_WINDOW_BLOCKED_APP -> {
                val cur = prefs.getOnce().windowBlockedPackages
                    .map { it.lowercase() }.toSet()
                prefs.setWindowBlockedPackages(cur - targetValue.lowercase())
            }
            WeakenActionType.CHANGE_PROTECTION_WINDOW -> when {
                targetValue.startsWith("mode:") ->
                    prefs.setProtectionWindowMode(targetValue.removePrefix("mode:"))
                targetValue.startsWith("times:") -> {
                    val parts = targetValue.removePrefix("times:")
                        .split("-", ":").mapNotNull { it.toIntOrNull() }
                    if (parts.size == 4) {
                        prefs.setProtectionWindowTimes(parts[0], parts[1], parts[2], parts[3])
                    }
                }
            }
            WeakenActionType.UNINSTALL_REQUEST -> Unit
        }
    }

    fun notifyUser(msg: String) = showToast(msg)

    fun cancelWeakenRequest(req: PendingWeakenRequestEntity) = viewModelScope.launch {
        dao.updateWeakenRequest(req.copy(status = RequestStatus.CANCELLED.name))
        showToast("تم إلغاء الطلب وإعادة التفعيل فورًا")
    }

    fun cancelPendingWeakenFor(actionType: WeakenActionType, targetValue: String) = viewModelScope.launch {
        val pending = dao.getAllWeakenRequestsOnce().filter {
            it.status == RequestStatus.PENDING.name &&
                it.actionType == actionType.name &&
                it.targetValue == targetValue
        }
        pending.forEach { dao.updateWeakenRequest(it.copy(status = RequestStatus.CANCELLED.name)) }
        if (pending.isNotEmpty()) {
            showToast("تم إلغاء الإيقاف وإبقاء الحماية مفعّلة")
        }
    }

    fun executeWeakenRequestIfReady(req: PendingWeakenRequestEntity) = viewModelScope.launch {
        val domainReq = WeakenRequest(
            id = req.id,
            actionType = WeakenActionType.valueOf(req.actionType),
            targetValue = req.targetValue,
            label = req.label,
            requestedAtMs = req.requestedAtMs,
            executeAtMs = req.executeAtMs,
            requestedElapsedMs = req.requestedElapsedMs,
            executeElapsedMs = req.executeElapsedMs,
            status = RequestStatus.valueOf(req.status)
        )
        if (!WeakenDelayEngine.canExecute(
                domainReq, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
        ) {
            showToast("لم تنتهِ المهلة المحددة بعد")
            return@launch
        }
        executeWeakenActionNow(domainReq.actionType, req.targetValue)
        dao.updateWeakenRequest(req.copy(status = RequestStatus.EXECUTED.name))
        showToast("تم تنفيذ الطلب بعد انتهاء المهلة")
    }

    fun toggleAllowedPackageImmediateRemove(pkg: String) = viewModelScope.launch {
        val cur = prefs.getOnce().allowedPackages
        if (pkg in cur) {
            prefs.setAllowedPackages(cur - pkg)
            showToast("تمت إزالة التطبيق من السماح الليلي فورًا (تقوية)")
        }
    }

    fun acknowledgeTampers() = viewModelScope.launch {
        dao.acknowledgeAllTamperEvents()
    }

    // --- Patterns & Inner Child ---
    fun addPatternEntry(category: String, title: String, body: String, extraMeta: String = "") = viewModelScope.launch {
        if (title.isBlank() && body.isBlank()) return@launch
        dao.insertPatternEntry(
            PatternEntryEntity(
                category = category,
                title = title.trim(),
                bodyEncrypted = SecurityManager.encryptLocal(body.trim()),
                extraMeta = extraMeta
            )
        )
        showToast("تم الحفظ محليًا")
    }

    fun deletePatternEntry(id: Long) = viewModelScope.launch { dao.deletePatternEntry(id) }

    // --- Deep Inventory ---
    fun saveDeepAnswer(axisKey: String, promptKey: String, answer: String) = viewModelScope.launch {
        dao.upsertDeepInventory(
            DeepInventoryEntity(
                promptKey = promptKey,
                axisKey = axisKey,
                answerEncrypted = SecurityManager.encryptLocal(answer.trim())
            )
        )
        prefs.setLastDeepPrompt(promptKey)
        showToast("تم الحفظ واستكمال مكان التوقف محفوظ")
    }

    // --- Capsules ---
    fun toggleCapsuleDone(capsuleId: String, completed: Boolean, taskDone: Boolean, reflection: String = "") =
        viewModelScope.launch {
            dao.upsertCapsuleProgress(
                CapsuleProgressEntity(
                    capsuleId = capsuleId,
                    completed = completed,
                    taskDone = taskDone,
                    reflectionEncrypted = SecurityManager.encryptLocal(reflection),
                    completedAtMs = if (completed) System.currentTimeMillis() else 0L
                )
            )
        }

    // --- Companion & Opt-in Report ---
    fun addCompanion(name: String, relation: String, note: String) = viewModelScope.launch {
        if (name.isBlank()) return@launch
        dao.insertCompanion(CompanionContactEntity(name = name.trim(), relation = relation.trim(), contactNote = note.trim()))
        showToast("تمت إضافة الرفيق محليًا")
    }

    fun deleteCompanion(id: Long) = viewModelScope.launch { dao.deleteCompanion(id) }

    fun shareTextSystem(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة باختيارك").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        getApplication<Application>().startActivity(chooser)
    }

    fun buildReport(options: ReportFieldOptions, personalNote: String): String {
        val s = uiState.value
        val sleeps = s.allCheckIns.mapNotNull { it.sleepHours }
        val moods = s.allCheckIns.mapNotNull { it.moodScore }
        return ReportBuilder.buildCompanionReport(
            options = options,
            metrics = s.metrics,
            avgSleepHours = if (sleeps.isEmpty()) null else sleeps.average().toFloat(),
            avgMood = if (moods.isEmpty()) null else moods.average().toFloat(),
            weakenRequestsCount = s.weakenRequests.size,
            personalNote = personalNote,
            dateLabel = s.todayKey
        )
    }

    // --- Settings, Security, Backup ---
    fun setDarkTheme(v: Boolean) = viewModelScope.launch { prefs.setDarkTheme(v) }
    fun setFlagSecure(v: Boolean) = viewModelScope.launch { prefs.setFlagSecure(v) }
    fun setDiscreetNotifs(v: Boolean) = viewModelScope.launch { prefs.setDiscreetNotifications(v) }
    fun setLifeMode(mode: String) = viewModelScope.launch {
        prefs.setLifeMode(mode)
        updateTodayCheckIn { it.copy(lifeMode = mode) }
    }
    fun setReasonCard(text: String) = viewModelScope.launch {
        prefs.setReasonCard(text)
        showToast("تم تحديث كارت السبب")
    }
    fun setSelfVoicePath(path: String) = viewModelScope.launch {
        prefs.setSelfVoicePath(path)
        showToast("تم حفظ رسالتك الصوتية لنفسك محليًا")
    }
    fun setPrayerSchedule(cfg: PrayerScheduleConfig) = viewModelScope.launch {
        prefs.setPrayerSchedule(cfg)
        GuardianScheduler.scheduleAllDailyReminders(getApplication())
        showToast("تم تحديث مواعيد الصلوات والتذكيرات")
    }

    fun enablePin(pin: String) = viewModelScope.launch {
        val (hash, salt) = SecurityManager.hashPin(pin)
        prefs.setPin(true, hash, salt)
        showToast("تم تفعيل قفل التطبيق")
    }

    fun disablePin() = viewModelScope.launch {
        prefs.setPin(false, "", "")
        prefs.setBiometricEnabled(false)
        showToast("تم إيقاف القفل")
    }

    fun setBiometric(enabled: Boolean) = viewModelScope.launch {
        prefs.setBiometricEnabled(enabled)
    }

    suspend fun exportEncryptedBackup(password: String): Result<ByteArray> = runCatching {
        BackupManager.exportEncrypted(dao, password)
    }

    suspend fun importEncryptedBackup(bytes: ByteArray, password: String): Result<Int> {
        return BackupManager.importEncrypted(dao, bytes, password)
    }

    fun wipeAllData() = viewModelScope.launch {
        voiceManager.deleteAll()
        dao.clearCheckIns()
        dao.clearWaves()
        dao.clearSlips()
        dao.clearRules()
        dao.clearWeakenRequests()
        dao.clearTamperEvents()
        dao.clearPatternEntries()
        dao.clearDeepInventory()
        dao.clearCapsuleProgress()
        dao.clearCompanions()
        prefs.clearAll()
        showToast("تم حذف جميع البيانات المحلية نهائيًا")
    }
}
