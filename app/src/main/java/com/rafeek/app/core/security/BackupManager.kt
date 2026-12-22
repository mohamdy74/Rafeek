package com.rafeek.app.core.security

import com.rafeek.app.core.data.BlockerRuleEntity
import com.rafeek.app.core.data.CapsuleProgressEntity
import com.rafeek.app.core.data.CompanionContactEntity
import com.rafeek.app.core.data.DailyCheckInEntity
import com.rafeek.app.core.data.DeepInventoryEntity
import com.rafeek.app.core.data.PatternEntryEntity
import com.rafeek.app.core.data.PendingWeakenRequestEntity
import com.rafeek.app.core.data.RafeekDao
import com.rafeek.app.core.data.SlipLogEntity
import com.rafeek.app.core.data.TamperEventEntity
import com.rafeek.app.core.data.WaveLogEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMs: Long,
    val checkIns: List<DailyCheckInEntity>,
    val waves: List<WaveLogEntity>,
    val slips: List<SlipLogEntity>,
    val rules: List<BlockerRuleEntity>,
    val weakenRequests: List<PendingWeakenRequestEntity>,
    val tamperEvents: List<TamperEventEntity>,
    val patterns: List<PatternEntryEntity>,
    val deepInventory: List<DeepInventoryEntity>,
    val capsules: List<CapsuleProgressEntity>,
    val companions: List<CompanionContactEntity>
)

object BackupManager {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportEncrypted(dao: RafeekDao, password: String): ByteArray {
        require(password.length >= 4) { "كلمة مرور النسخة الاحتياطية لا تقل عن 4 أحرف" }
        val payload = BackupPayload(
            exportedAtMs = System.currentTimeMillis(),
            checkIns = dao.getAllCheckInsOnce(),
            waves = dao.getAllWavesOnce(),
            slips = dao.getAllSlipsOnce(),
            rules = dao.getAllRulesOnce(),
            weakenRequests = dao.getAllWeakenRequestsOnce(),
            tamperEvents = dao.getAllTamperEventsOnce(),
            patterns = dao.getAllPatternEntriesOnce(),
            deepInventory = dao.getAllDeepInventoryOnce(),
            capsules = dao.getAllCapsuleProgressOnce(),
            companions = dao.getAllCompanionsOnce()
        )
        val raw = json.encodeToString(BackupPayload.serializer(), payload).toByteArray(Charsets.UTF_8)
        return SecurityManager.encryptWithPassword(raw, password)
    }

    suspend fun importEncrypted(dao: RafeekDao, encryptedBytes: ByteArray, password: String): Result<Int> =
        runCatching {
            val raw = SecurityManager.decryptWithPassword(encryptedBytes, password)
            val payload = json.decodeFromString(BackupPayload.serializer(), String(raw, Charsets.UTF_8))
            payload.checkIns.forEach { dao.upsertCheckIn(it) }
            payload.waves.forEach { dao.insertWave(it) }
            payload.slips.forEach { dao.insertSlip(it) }
            payload.rules.forEach { dao.insertRule(it) }
            payload.weakenRequests.forEach { dao.insertWeakenRequest(it) }
            payload.tamperEvents.forEach { dao.insertTamperEvent(it) }
            payload.patterns.forEach { dao.insertPatternEntry(it) }
            payload.deepInventory.forEach { dao.upsertDeepInventory(it) }
            payload.capsules.forEach { dao.upsertCapsuleProgress(it) }
            payload.companions.forEach { dao.insertCompanion(it) }
            payload.checkIns.size + payload.waves.size + payload.patterns.size
        }
}
