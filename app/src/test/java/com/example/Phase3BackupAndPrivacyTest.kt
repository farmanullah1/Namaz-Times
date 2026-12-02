package com.example

import android.app.job.JobScheduler
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.backup.AutoBackupScheduler
import com.example.core.design.AppTheme
import com.example.core.design.ThemeMode
import com.example.core.notifications.OngoingCountdownNotifier
import com.example.core.notifications.PrayerNotificationFactory
import com.example.data.cloud.CloudAuthState
import com.example.data.local.NamazDatabase
import com.example.data.repository.AutoBackupManager
import com.example.data.repository.BackupImportMode
import com.example.data.repository.BackupRepository
import com.example.data.repository.MosqueRepository
import com.example.data.repository.MosqueSnapshot
import com.example.data.repository.PrayerHistoryRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.ZakatRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.LastLocation
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.ZakatSnapshot
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.PrayerOccurrenceFactory
import com.example.prayer.PrayerScheduleService
import com.example.ui.AppUiState
import com.example.ui.screens.PrivacySettingsContent
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase3BackupAndPrivacyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: NamazDatabase
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var mosqueRepo: MosqueRepository
    private lateinit var backupRepo: BackupRepository
    private lateinit var autoBackupManager: AutoBackupManager
    private val zoneId: String = ZoneId.systemDefault().id

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NamazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepo = SettingsRepository(context)
        mosqueRepo = MosqueRepository(db)
        backupRepo = BackupRepository(context, db, settingsRepo)
        autoBackupManager = AutoBackupManager(context)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun encryptedBackup_roundTripWorks_wrongPassphraseAndTamperFailCleanly() = runBlocking {
        mosqueRepo.upsertMosque(MosqueProfile(id = "m-enc", name = "Encrypted Test Masjid", timezoneId = zoneId))
        val encrypted = backupRepo.exportEncryptedJson("sabr-and-shukr-2026").getOrThrow()
        assertTrue(backupRepo.isEncryptedBackup(encrypted))

        val decrypted = backupRepo.decryptBackup(encrypted, "sabr-and-shukr-2026").getOrThrow()
        assertTrue(backupRepo.preview(decrypted).valid)

        val wrong = backupRepo.decryptBackup(encrypted, "wrong-passphrase")
        assertTrue(wrong.isFailure)

        val obj = JSONObject(encrypted)
        val cipher = obj.getString("ciphertext")
        val flipped = (if (cipher.first() == 'A') 'B' else 'A') + cipher.drop(1)
        obj.put("ciphertext", flipped)
        val tampered = backupRepo.decryptBackup(obj.toString(), "sabr-and-shukr-2026")
        assertTrue(tampered.isFailure)
    }

    @Test
    fun importWithOutcome_rejectsCorruptJson_createsSafetySnapshotInFilesDir_andReportsCategories() = runBlocking {
        mosqueRepo.upsertMosque(MosqueProfile(id = "m-orig", name = "Original Masjid", timezoneId = zoneId))
        ZakatRepository(db).saveSnapshot(
            ZakatSnapshot(
                id = "z-orig",
                label = "1447 AH Original",
                hijriYear = "1447 AH",
                gregorianDate = "2026-03-01",
                nisabStandard = "GOLD",
                nisabThresholdAmount = 8000.0,
                totalAssets = 12000.0,
                totalLiabilities = 0.0,
                netZakatableWealth = 12000.0,
                zakatDue = 300.0,
                aboveNisab = true
            )
        )
        val exported = backupRepo.exportJson()

        val corrupt = backupRepo.importWithOutcome("{not valid json", replaceExisting = true)
        assertTrue(corrupt.isFailure)
        assertEquals(1, mosqueRepo.snapshot().mosques.size)

        val mergeOutcome = backupRepo.importWithOutcome(exported, replaceExisting = false).getOrThrow()
        assertEquals(BackupImportMode.MERGE, mergeOutcome.mode)
        assertTrue(mergeOutcome.settingsSkipped)
        assertFalse(mergeOutcome.settingsApplied)
        assertEquals(1, mergeOutcome.restoredCategories["Mosques"])
        assertEquals(1, mergeOutcome.restoredCategories["Zakat snapshots"])

        mosqueRepo.upsertMosque(MosqueProfile(id = "m-extra", name = "Extra Masjid", timezoneId = zoneId))
        val replaceOutcome = backupRepo.importWithOutcome(exported, replaceExisting = true).getOrThrow()
        assertEquals(BackupImportMode.REPLACE, replaceOutcome.mode)
        assertTrue(replaceOutcome.settingsApplied)
        assertNotNull(replaceOutcome.safetyBackupPath)
        assertTrue(replaceOutcome.safetyBackupPath!!.contains("safety_backups"))
        assertTrue(File(replaceOutcome.safetyBackupPath!!).exists())
        assertEquals(listOf("m-orig"), mosqueRepo.snapshot().mosques.map { it.id })
    }

    @Test
    fun importReplace_validatesSettingsBeforeTouchingDatabase() = runBlocking {
        mosqueRepo.upsertMosque(MosqueProfile(id = "m-safe", name = "Safe Masjid", timezoneId = zoneId))
        assertTrue(settingsRepo.validateEncoded("not-json").isFailure)

        val badVersion = JSONObject(backupRepo.exportJson()).apply { put("schemaVersion", 99) }.toString()
        val failed = backupRepo.importWithOutcome(badVersion, replaceExisting = true)
        assertTrue(failed.isFailure)
        assertEquals(listOf("m-safe"), mosqueRepo.snapshot().mosques.map { it.id })
    }

    @Test
    fun autoBackupManager_atomicWritePrunesOlderSnapshots_andJobSchedulerUsesKeepAndCancel() = runBlocking {
        mosqueRepo.upsertMosque(MosqueProfile(id = "m-ab", name = "Auto Backup Masjid", timezoneId = zoneId))
        repeat(4) { i ->
            val res = autoBackupManager.createSnapshotNow(backupRepo, nowMillis = 1_700_000_000_000L + i * 1_000L)
            assertTrue(res.isSuccess)
        }
        val listed = autoBackupManager.listSnapshots()
        assertEquals(AutoBackupManager.MAX_RETAINED_SNAPSHOTS, listed.size)
        assertTrue(listed.all { backupRepo.preview(autoBackupManager.readSnapshot(it.fileName)!!).valid })
        assertEquals(null, autoBackupManager.readSnapshot("../secret.json"))

        AutoBackupScheduler.sync(context, enabled = true, intervalDays = 3)
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        assertNotNull(scheduler.getPendingJob(AutoBackupScheduler.JOB_ID_AUTO_BACKUP))

        AutoBackupScheduler.sync(context, enabled = false, intervalDays = 3)
        assertEquals(null, scheduler.getPendingJob(AutoBackupScheduler.JOB_ID_AUTO_BACKUP))
    }

    @Test
    fun notificationRedaction_hidesPrayerAndMosqueNamesInBothAlertsAndLiveCountdown() {
        val factory = PrayerNotificationFactory(context)
        val copy = factory.copyFor(
            prayer = PrayerName.FAJR,
            eventType = PrayerEventType.ADHAN,
            timeLabel = "05:15",
            mosqueName = "Masjid Al-Noor",
            sourceLabel = "Mosque timetable",
            iqamahLabel = "05:45",
            offsetMinutes = 0,
            inexact = false,
            redactDetails = true
        )
        val built = factory.build(
            occurrenceId = "ev-1",
            prayer = PrayerName.FAJR,
            trackingDate = LocalDate.now().toString(),
            mosqueId = "m-1",
            copy = copy,
            soundMode = ReminderSoundMode.SYSTEM,
            includeMarkPrayed = true,
            eventType = PrayerEventType.ADHAN,
            snoozeMinutes = 10,
            redactDetails = true
        )
        val shadowNotif = Shadows.shadowOf(built)
        assertEquals("Namaz Times", shadowNotif.contentTitle.toString())
        assertFalse(shadowNotif.contentText.toString().contains("Fajr"))
        assertFalse(shadowNotif.contentText.toString().contains("Masjid Al-Noor"))
        val actionTitles = built.actions?.map { it.title.toString() }.orEmpty()
        assertEquals(listOf("Snooze 10m"), actionTitles)

        val scheduleService = PrayerScheduleService(
            PrayerOccurrenceFactory(AdhanPrayerCalculator(), MosqueScheduleResolver())
        )
        val settings = AppSettings(
            lastLocation = LastLocation(
                latitude = 24.8607,
                longitude = 67.0011,
                accuracyMeters = 15f,
                timestampMillis = System.currentTimeMillis(),
                source = "test"
            ),
            redactNotificationDetails = true
        )
        val today = scheduleService.buildToday(
            settings,
            MosqueSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
            Instant.now()
        )
        val liveCopy = OngoingCountdownNotifier.buildCopy(today, use24Hour = true, redactDetails = true)
        assertNotNull(liveCopy)
        assertEquals("Namaz Times", liveCopy!!.title)
        assertEquals("Private mode", liveCopy.subText)
        assertFalse(liveCopy.body.contains("Adhan"))
    }

    @Test
    fun clearAllLocalData_wipesRoomSettingsAndAutoBackupsWithoutTouchingCloudSync() = runBlocking {
        mosqueRepo.upsertMosque(MosqueProfile(id = "m-wipe", name = "Wipe Masjid", timezoneId = zoneId))
        val today = LocalDate.now()
        PrayerHistoryRepository(db).markPrayed(
            prayer = PrayerName.FAJR,
            trackingDate = today,
            occurrence = null,
            mosqueId = "m-wipe",
            placeId = null,
            context = "Mosque",
            tags = "",
            note = ""
        )
        QuranRepository(db).addRukus(dateKey = today, count = 2, surah = "Al-Baqarah")
        settingsRepo.setPrivacyOptions(appLockEnabled = false, flagSecureEnabled = true, redactNotificationDetails = true)
        autoBackupManager.createSnapshotNow(backupRepo).getOrThrow()

        assertTrue(backupRepo.clearAllLocalData(autoBackupManager).isSuccess)
        assertTrue(mosqueRepo.snapshot().mosques.isEmpty())
        assertTrue(db.prayerDao().getHistoryBetween("0001-01-01", "9999-12-31").isEmpty())
        assertTrue(db.quranDao().getSessions().isEmpty())
        assertTrue(autoBackupManager.listSnapshots().isEmpty())
        val resetSettings = settingsRepo.current()
        assertFalse(resetSettings.flagSecureEnabled)
        assertFalse(resetSettings.redactNotificationDetails)
    }

    @Test
    fun privacySettingsScreen_displaysControlsAndSeparatesLocalFromCloudDeletion() {
        var localEraseTriggered = false
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                PrivacySettingsContent(
                    state = AppUiState(
                        settings = AppSettings(flagSecureEnabled = true, redactNotificationDetails = true),
                        cloudAuthState = CloudAuthState.SignedOut
                    ),
                    onSetPrivacyOptions = { _, _, _ -> },
                    onDeleteLocalData = { localEraseTriggered = true },
                    onDeleteCloudData = {},
                    onOpenBackup = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("privacy_flag_secure_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_redact_notifications_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_settings_list")
            .performScrollToNode(hasTestTag("privacy_delete_local_button"))
        composeRule.onNodeWithTag("privacy_delete_local_button").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_settings_list")
            .performScrollToNode(hasTestTag("privacy_delete_cloud_button"))
        composeRule.onNodeWithTag("privacy_delete_cloud_button").assertIsDisplayed()

        composeRule.onNodeWithTag("privacy_delete_local_button").performClick()
        composeRule.onNodeWithTag("confirm_delete_local_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Your Google Cloud backup (if you use Cloud Sync) will NOT be deleted.").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_local_button").performClick()
        assertTrue(localEraseTriggered)
    }
}
