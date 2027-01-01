package com.rafeek.app.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "daily_check_ins")
data class DailyCheckInEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val morningRenewed: Boolean = false,
    val morningDuaRead: Boolean = false,
    val dailyCovenantSigned: Boolean = false,
    val singleFocusTask: String = "",
    val singleFocusDone: Boolean = false,
    val sleepHours: Float? = null,
    val moodScore: Int? = null, // 1..5
    val preRiskChecked: Boolean = false,
    val eveningNoteEncrypted: String = "",
    val eveningVoicePath: String? = null,
    val hardDayMode: Boolean = false,
    val lifeMode: String = "NORMAL",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "wave_logs")
data class WaveLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val dateKey: String,
    val dayOfWeekIso: Int,
    val hour: Int,
    val emotion: String,
    val toolUsed: String,
    val durationSec: Int,
    val survived: Boolean,
    val extended: Boolean = false,
    val postRelief: Int = 3, // 1..5
    val noteEncrypted: String = ""
)

@Serializable
@Entity(tableName = "slip_logs")
data class SlipLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val dateKey: String,
    val triggerSummaryEncrypted: String = "",
    val gapClosed: Boolean = false,
    val tawbahDone: Boolean = false,
    val autopsyDone: Boolean = false,
    val basicsDone: Boolean = false,
    val lessonEncrypted: String = "",
    val undone: Boolean = false
)

@Serializable
@Entity(tableName = "blocker_rules")
data class BlockerRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleType: String, // APP, SITE, KEYWORD, ALLOW_APP
    val value: String,
    val label: String,
    val enabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "pending_weaken_requests")
data class PendingWeakenRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String,
    val targetValue: String,
    val label: String,
    val requestedAtMs: Long,
    val executeAtMs: Long,
    // Monotonic anchor (SystemClock.elapsedRealtime); -1 = legacy row without anchor.
    val requestedElapsedMs: Long = -1L,
    val executeElapsedMs: Long = -1L,
    val status: String = "PENDING" // PENDING, CANCELLED, EXECUTED
)

@Serializable
@Entity(tableName = "tamper_events")
data class TamperEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val kind: String, // BLOCK_ATTEMPT, NEW_APP, VPN_SIGNAL, SETTINGS_TAMPER
    val detail: String,
    val acknowledged: Boolean = false
)

@Serializable
@Entity(tableName = "pattern_entries")
data class PatternEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val bodyEncrypted: String,
    val extraMeta: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "deep_inventory")
data class DeepInventoryEntity(
    @PrimaryKey val promptKey: String,
    val axisKey: String,
    val answerEncrypted: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "capsule_progress")
data class CapsuleProgressEntity(
    @PrimaryKey val capsuleId: String,
    val completed: Boolean = false,
    val taskDone: Boolean = false,
    val reflectionEncrypted: String = "",
    val completedAtMs: Long = 0L
)

@Serializable
@Entity(tableName = "companion_contacts")
data class CompanionContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relation: String,
    val contactNote: String = "",
    val lastSharedAtMs: Long = 0L
)
