package com.rafeek.app.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 2,
    exportSchema = false
)
abstract class RafeekDatabase : RoomDatabase() {
    abstract fun dao(): RafeekDao

    companion object {
        /** v1 -> v2: monotonic elapsed anchor on weaken requests. No destructive fallback. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE pending_weaken_requests " +
                        "ADD COLUMN requestedElapsedMs INTEGER NOT NULL DEFAULT -1"
                )
                db.execSQL(
                    "ALTER TABLE pending_weaken_requests " +
                        "ADD COLUMN executeElapsedMs INTEGER NOT NULL DEFAULT -1"
                )
            }
        }

        @Volatile
        private var INSTANCE: RafeekDatabase? = null

        fun getInstance(context: Context): RafeekDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RafeekDatabase::class.java,
                    "rafeek_local.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
