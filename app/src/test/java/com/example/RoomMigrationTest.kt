package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NamazDatabase
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationTest {

    @Test
    fun migration3To4_addsUpdatedAtAndSyncTombstonesTablePreservingExistingRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v3_v4.db"
        context.deleteDatabase(dbName)

        // Create minimal v3 schema tables touched by MIGRATION_3_4
        val v3Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `manual_overrides` (
                                `mosqueId` TEXT NOT NULL,
                                `date` TEXT NOT NULL,
                                `prayer` TEXT NOT NULL,
                                `adhan` TEXT,
                                `iqamah` TEXT,
                                PRIMARY KEY(`mosqueId`, `date`, `prayer`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `reminder_preferences` (
                                `mosqueId` TEXT NOT NULL,
                                `prayer` TEXT NOT NULL,
                                `adhanEnabled` INTEGER NOT NULL,
                                `iqamahEnabled` INTEGER NOT NULL,
                                `preAdhanMinutes` INTEGER,
                                `preIqamahMinutes` INTEGER,
                                `soundMode` TEXT NOT NULL,
                                `customSoundUri` TEXT,
                                PRIMARY KEY(`mosqueId`, `prayer`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO `manual_overrides` (`mosqueId`, `date`, `prayer`, `adhan`, `iqamah`) " +
                                "VALUES ('m1', '2026-11-30', 'FAJR', '05:15', '05:45')"
                        )
                        db.execSQL(
                            "INSERT INTO `reminder_preferences` (`mosqueId`, `prayer`, `adhanEnabled`, `iqamahEnabled`, `preAdhanMinutes`, `preIqamahMinutes`, `soundMode`, `customSoundUri`) " +
                                "VALUES ('m1', 'FAJR', 1, 1, 10, 5, 'SYSTEM', NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v3Helper.writableDatabase.use { db ->
            NamazDatabase.MIGRATION_3_4.migrate(db)

            db.query("SELECT `adhan`, `updatedAt` FROM `manual_overrides` WHERE `mosqueId`='m1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("05:15", c.getString(0))
                assertEquals(0L, c.getLong(1))
            }
            db.query("SELECT `preAdhanMinutes`, `updatedAt` FROM `reminder_preferences` WHERE `mosqueId`='m1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(10, c.getInt(0))
                assertEquals(0L, c.getLong(1))
            }
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='sync_tombstones'").use { c ->
                assertTrue(c.moveToFirst())
            }
        }
        context.deleteDatabase(dbName)
    }

    @Test
    fun tombstoneDao_supportsInsertCountMarkSyncedAnd90DayPruning() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NamazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tombstoneDao()
            val oldSynced = SyncTombstoneEntity(
                id = "PLACE_old",
                entityType = SyncEntityType.PLACE.name,
                docId = "old",
                deletedAtMillis = 1_000L,
                syncedAtMillis = 2_000L
            )
            val recentPending = SyncTombstoneEntity(
                id = "MOSQUE_new",
                entityType = SyncEntityType.MOSQUE.name,
                docId = "new",
                deletedAtMillis = 100_000L,
                syncedAtMillis = null
            )
            dao.upsertAll(listOf(oldSynced, recentPending))
            assertEquals(1, dao.countPending())

            dao.pruneSyncedBefore(50_000L)
            val afterPrune = dao.getAll()
            assertEquals(1, afterPrune.size)
            assertEquals("MOSQUE_new", afterPrune.single().id)

            dao.markSynced(listOf("MOSQUE_new"), 120_000L)
            assertEquals(0, dao.countPending())
        } finally {
            db.close()
        }
    }

    @Test
    fun kspExportedRoomSchemaV4_existsAndIsValidJson() {
        val candidates = listOf(
            File("schemas/com.example.data.local.NamazDatabase/4.json"),
            File("app/schemas/com.example.data.local.NamazDatabase/4.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertNotNull("Expected exported Room v4 schema JSON to exist", schemaFile)
        val text = schemaFile!!.readText()
        assertTrue(text.contains("\"version\": 4"))
        assertTrue(text.contains("sync_tombstones"))
    }
}
