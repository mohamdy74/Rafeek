package com.rafeek.app.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DailyCheckInEntity::class,
        WaveLogEntity::class,
        SlipLogEntity::class,
        BlockerRuleEntity::class,
        PendingWeakenRequestEntity::class,
        TamperEventEntity::class,
        PatternEntryEntity::class,
        DeepInventoryEntity::class,
        CapsuleProgressEntity::class,
        CompanionContactEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RafeekDatabase : RoomDatabase() {
    abstract fun dao(): RafeekDao

    companion object {
        @Volatile
        private var INSTANCE: RafeekDatabase? = null

        fun getInstance(context: Context): RafeekDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RafeekDatabase::class.java,
                    "rafeek_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
