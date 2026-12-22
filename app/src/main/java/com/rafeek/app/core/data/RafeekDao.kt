package com.rafeek.app.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RafeekDao {

    // Daily Check-ins
    @Query("SELECT * FROM daily_check_ins ORDER BY dateKey DESC")
    fun observeAllCheckIns(): Flow<List<DailyCheckInEntity>>

    @Query("SELECT * FROM daily_check_ins WHERE dateKey = :dateKey LIMIT 1")
    fun observeCheckIn(dateKey: String): Flow<DailyCheckInEntity?>

    @Query("SELECT * FROM daily_check_ins WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getCheckInOnce(dateKey: String): DailyCheckInEntity?

    @Query("SELECT * FROM daily_check_ins")
    suspend fun getAllCheckInsOnce(): List<DailyCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(entity: DailyCheckInEntity)

    // Wave Logs
    @Query("SELECT * FROM wave_logs ORDER BY timestampMs DESC")
    fun observeAllWaves(): Flow<List<WaveLogEntity>>

    @Query("SELECT * FROM wave_logs")
    suspend fun getAllWavesOnce(): List<WaveLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWave(entity: WaveLogEntity): Long

    // Slip Logs
    @Query("SELECT * FROM slip_logs ORDER BY timestampMs DESC")
    fun observeAllSlips(): Flow<List<SlipLogEntity>>

    @Query("SELECT * FROM slip_logs")
    suspend fun getAllSlipsOnce(): List<SlipLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlip(entity: SlipLogEntity): Long

    @Update
    suspend fun updateSlip(entity: SlipLogEntity)

    @Query("SELECT * FROM slip_logs WHERE id = :id LIMIT 1")
    suspend fun getSlipById(id: Long): SlipLogEntity?

    // Blocker Rules
    @Query("SELECT * FROM blocker_rules ORDER BY createdAtMs DESC")
    fun observeAllRules(): Flow<List<BlockerRuleEntity>>

    @Query("SELECT * FROM blocker_rules")
    suspend fun getAllRulesOnce(): List<BlockerRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(entity: BlockerRuleEntity): Long

    @Update
    suspend fun updateRule(entity: BlockerRuleEntity)

    @Query("DELETE FROM blocker_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    @Query("DELETE FROM blocker_rules WHERE ruleType = :type AND LOWER(value) = LOWER(:value)")
    suspend fun deleteRuleByValue(type: String, value: String)

    // Pending 24h Weaken Requests
    @Query("SELECT * FROM pending_weaken_requests ORDER BY requestedAtMs DESC")
    fun observeAllWeakenRequests(): Flow<List<PendingWeakenRequestEntity>>

    @Query("SELECT * FROM pending_weaken_requests")
    suspend fun getAllWeakenRequestsOnce(): List<PendingWeakenRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeakenRequest(entity: PendingWeakenRequestEntity): Long

    @Update
    suspend fun updateWeakenRequest(entity: PendingWeakenRequestEntity)

    // Tamper Events
    @Query("SELECT * FROM tamper_events ORDER BY timestampMs DESC LIMIT 100")
    fun observeTamperEvents(): Flow<List<TamperEventEntity>>

    @Query("SELECT * FROM tamper_events")
    suspend fun getAllTamperEventsOnce(): List<TamperEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTamperEvent(entity: TamperEventEntity)

    @Query("UPDATE tamper_events SET acknowledged = 1 WHERE acknowledged = 0")
    suspend fun acknowledgeAllTamperEvents()

    // Patterns & Inner Child
    @Query("SELECT * FROM pattern_entries ORDER BY createdAtMs DESC")
    fun observePatternEntries(): Flow<List<PatternEntryEntity>>

    @Query("SELECT * FROM pattern_entries")
    suspend fun getAllPatternEntriesOnce(): List<PatternEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatternEntry(entity: PatternEntryEntity): Long

    @Query("DELETE FROM pattern_entries WHERE id = :id")
    suspend fun deletePatternEntry(id: Long)

    // Deep Inventory
    @Query("SELECT * FROM deep_inventory ORDER BY updatedAtMs DESC")
    fun observeDeepInventory(): Flow<List<DeepInventoryEntity>>

    @Query("SELECT * FROM deep_inventory")
    suspend fun getAllDeepInventoryOnce(): List<DeepInventoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeepInventory(entity: DeepInventoryEntity)

    // Capsule Progress
    @Query("SELECT * FROM capsule_progress")
    fun observeCapsuleProgress(): Flow<List<CapsuleProgressEntity>>

    @Query("SELECT * FROM capsule_progress")
    suspend fun getAllCapsuleProgressOnce(): List<CapsuleProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCapsuleProgress(entity: CapsuleProgressEntity)

    // Companion Contacts
    @Query("SELECT * FROM companion_contacts ORDER BY id ASC")
    fun observeCompanions(): Flow<List<CompanionContactEntity>>

    @Query("SELECT * FROM companion_contacts")
    suspend fun getAllCompanionsOnce(): List<CompanionContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanion(entity: CompanionContactEntity): Long

    @Query("DELETE FROM companion_contacts WHERE id = :id")
    suspend fun deleteCompanion(id: Long)

    // Full wipe
    @Query("DELETE FROM daily_check_ins") suspend fun clearCheckIns()
    @Query("DELETE FROM wave_logs") suspend fun clearWaves()
    @Query("DELETE FROM slip_logs") suspend fun clearSlips()
    @Query("DELETE FROM blocker_rules") suspend fun clearRules()
    @Query("DELETE FROM pending_weaken_requests") suspend fun clearWeakenRequests()
    @Query("DELETE FROM tamper_events") suspend fun clearTamperEvents()
    @Query("DELETE FROM pattern_entries") suspend fun clearPatternEntries()
    @Query("DELETE FROM deep_inventory") suspend fun clearDeepInventory()
    @Query("DELETE FROM capsule_progress") suspend fun clearCapsuleProgress()
    @Query("DELETE FROM companion_contacts") suspend fun clearCompanions()
}
