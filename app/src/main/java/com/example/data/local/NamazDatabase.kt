package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.MosqueDao
import com.example.data.local.dao.PlaceDao
import com.example.data.local.dao.PrayerDao
import com.example.data.local.dao.QuranDao
import com.example.data.local.dao.TombstoneDao
import com.example.data.local.dao.ZakatDao
import com.example.data.local.entity.ManualOverrideEntity
import com.example.data.local.entity.MosqueProfileEntity
import com.example.data.local.entity.MosqueScheduleEntity
import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.PrayerOccurrenceEntity
import com.example.data.local.entity.QadaRecordEntity
import com.example.data.local.entity.QuranGoalEntity
import com.example.data.local.entity.QuranSessionEntity
import com.example.data.local.entity.ReminderPreferenceEntity
import com.example.data.local.entity.SavedPlaceEntity
import com.example.data.local.entity.ScheduledAlarmEntity
import com.example.data.local.entity.ScheduleEntryEntity
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.ZakatSnapshotEntity

/**
 * Local-only Room database. All data stays in app-private storage.
 *
 * Schema note: every schema change must add an explicit migration here; destructive fallback is
 * never used and schema JSONs are exported to app/schemas/.
 */
@Database(
    entities = [
        SavedPlaceEntity::class,
        MosqueProfileEntity::class,
        MosqueScheduleEntity::class,
        ScheduleEntryEntity::class,
        ManualOverrideEntity::class,
        ReminderPreferenceEntity::class,
        PrayerOccurrenceEntity::class,
        ScheduledAlarmEntity::class,
        PrayerHistoryEntity::class,
        QadaRecordEntity::class,
        QuranSessionEntity::class,
        QuranGoalEntity::class,
        ZakatSnapshotEntity::class,
        SyncTombstoneEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class NamazDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun mosqueDao(): MosqueDao
    abstract fun prayerDao(): PrayerDao
    abstract fun quranDao(): QuranDao
    abstract fun zakatDao(): ZakatDao
    abstract fun tombstoneDao(): TombstoneDao

    companion object {
        @Volatile
        private var INSTANCE: NamazDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_prayer_history_mosqueId ON prayer_history(mosqueId)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_prayer_history_trackingDate_completedAtMillis " +
                        "ON prayer_history(trackingDate, completedAtMillis)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_qada_records_performedDate ON qada_records(performedDate)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `zakat_snapshots` (
                        `id` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `hijriYear` TEXT NOT NULL,
                        `gregorianDate` TEXT NOT NULL,
                        `nisabStandard` TEXT NOT NULL,
                        `nisabThresholdAmount` REAL NOT NULL,
                        `totalAssets` REAL NOT NULL,
                        `totalLiabilities` REAL NOT NULL,
                        `netZakatableWealth` REAL NOT NULL,
                        `zakatDue` REAL NOT NULL,
                        `aboveNisab` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `savedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_zakat_snapshots_savedAtMillis` " +
                        "ON `zakat_snapshots` (`savedAtMillis`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `manual_overrides` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `reminder_preferences` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_tombstones` (
                        `id` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `docId` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        `syncedAtMillis` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_tombstones_entityType_docId` " +
                        "ON `sync_tombstones` (`entityType`, `docId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_sync_tombstones_deletedAtMillis` " +
                        "ON `sync_tombstones` (`deletedAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_sync_tombstones_syncedAtMillis` " +
                        "ON `sync_tombstones` (`syncedAtMillis`)"
                )
            }
        }

        fun get(context: Context): NamazDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                NamazDatabase::class.java,
                "namaz_times.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
        }
    }
}
