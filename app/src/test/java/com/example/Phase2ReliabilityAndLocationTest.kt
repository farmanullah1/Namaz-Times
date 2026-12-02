package com.example

import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.ThemeMode
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.navigation.PermissionActions
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.PrayerAlarmScheduler
import com.example.prayer.PrayerOccurrenceFactory
import com.example.prayer.PrayerSilenceManager
import com.example.prayer.ScheduleMaintenanceScheduler
import com.example.prayer.ScheduleRebuildCoordinator
import com.example.receivers.BootReceiver
import com.example.ui.AppViewModel
import com.example.ui.AppUiState
import com.example.ui.screens.ReliabilityScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase2ReliabilityAndLocationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: NamazDatabase
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var mosqueRepo: MosqueRepository
    private lateinit var scheduler: PrayerAlarmScheduler
    private lateinit var coordinator: ScheduleRebuildCoordinator

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NamazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepo = SettingsRepository(context)
        mosqueRepo = MosqueRepository(db)
        scheduler = PrayerAlarmScheduler(context)
        val factory = PrayerOccurrenceFactory(AdhanPrayerCalculator(), MosqueScheduleResolver())
        coordinator = ScheduleRebuildCoordinator(context, db, settingsRepo, factory, scheduler)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun rebuildHorizon_isIdempotent_schedulesPreOffsets_andClearsWhenDisabled() = runBlocking {
        val mosque = MosqueProfile(
            id = "m-phase2",
            name = "Phase 2 Masjid",
            latitude = 24.8607,
            longitude = 67.0011,
            timezoneId = ZoneId.systemDefault().id,
            isEnabled = true
        )
        mosqueRepo.upsertMosque(mosque)
        val scheduleId = "sched-phase2"
        val saveResult = mosqueRepo.saveSchedule(
            mosqueId = mosque.id,
            schedule = MosqueSchedule(id = scheduleId, mosqueId = mosque.id, kind = ScheduleKind.FIXED, label = "Daily"),
            entries = listOf(
                ScheduleEntry(scheduleId = scheduleId, prayer = PrayerName.FAJR, adhan = "05:00", iqamah = "05:30"),
                ScheduleEntry(scheduleId = scheduleId, prayer = PrayerName.DHUHR, adhan = "12:30", iqamah = "13:30"),
                ScheduleEntry(scheduleId = scheduleId, prayer = PrayerName.ASR, adhan = "16:00", iqamah = "16:45"),
                ScheduleEntry(scheduleId = scheduleId, prayer = PrayerName.MAGHRIB, adhan = "18:15", iqamah = "18:22"),
                ScheduleEntry(scheduleId = scheduleId, prayer = PrayerName.ISHA, adhan = "19:45", iqamah = "20:15")
            ),
            confirmIqamahBeforeAdhan = false
        )
        assertTrue("saveSchedule failed: ${saveResult.exceptionOrNull()?.message}", saveResult.isSuccess)
        mosqueRepo.saveReminderPreferences(
            listOf(
                ReminderPreference(
                    mosqueId = mosque.id,
                    prayer = PrayerName.FAJR,
                    preAdhanMinutes = 15,
                    preIqamahMinutes = 10
                )
            )
        )
        settingsRepo.setManualSelection(mosque.id, null)
        settingsRepo.setRemindersEnabled(true)

        val first = coordinator.rebuild("First run")
        assertTrue(first.succeeded)
        assertTrue(first.scheduledEvents > 0)
        val armedAfterFirst = db.prayerDao().getScheduledAlarms()
        val ids = armedAfterFirst.map { it.eventId }
        assertTrue("Expected PRE_ADHAN|15 in $ids", ids.any { it.contains("PRE_ADHAN|15") })
        assertTrue("Expected PRE_IQAMAH|10 in $ids", ids.any { it.contains("PRE_IQAMAH|10") })

        val second = coordinator.rebuild("Idempotent second run")
        assertTrue(second.succeeded)
        val armedAfterSecond = db.prayerDao().getScheduledAlarms()
        assertEquals(armedAfterFirst.map { it.eventId to it.requestCode }, armedAfterSecond.map { it.eventId to it.requestCode })

        mosqueRepo.upsertMosque(mosque.copy(isEnabled = false))
        coordinator.rebuild("Disabled mosque")
        val afterDisable = db.prayerDao().getScheduledAlarms()
        assertTrue(afterDisable.none { it.eventId.contains(mosque.id) })
    }

    @Test
    fun scheduleMaintenanceScheduler_usesKeepSemanticsAndDoesNotDuplicate() {
        val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        jobScheduler.cancelAll()

        assertTrue(ScheduleMaintenanceScheduler.ensureScheduled(context))
        val firstJob = jobScheduler.getPendingJob(ScheduleMaintenanceScheduler.JOB_ID_SCHEDULE_MAINTENANCE)
        assertNotNull(firstJob)
        assertTrue(firstJob!!.isPersisted)

        assertTrue(ScheduleMaintenanceScheduler.ensureScheduled(context))
        assertEquals(1, jobScheduler.allPendingJobs.count { it.id == ScheduleMaintenanceScheduler.JOB_ID_SCHEDULE_MAINTENANCE })
    }

    @Test
    fun silenceManager_recoversAcrossReboot_preservesUserOverride_andHandlesRevokedPolicy() = runBlocking {
        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(notifManager)
        shadowNm.setNotificationPolicyAccessGranted(true)
        notifManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)

        settingsRepo.setSilenceSettings(enabled = true, minutes = 15)
        val silenceManager = PrayerSilenceManager(context, settingsRepo, scheduler)

        val result = silenceManager.silenceForPrayer()
        assertTrue(result.changed)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, notifManager.currentInterruptionFilter)

        // Future restore after reboot should re-arm without clobbering active silence
        assertTrue(silenceManager.recoverPendingSilenceAfterBoot())
        assertNotNull(settingsRepo.current().dndRestoreAtMillis)

        // Overdue restore after reboot restores previous filter and clears saved state
        settingsRepo.setDndState(
            previousFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
            silencedAt = System.currentTimeMillis() - 30 * 60_000L,
            restoreAt = System.currentTimeMillis() - 60_000L
        )
        assertTrue(silenceManager.recoverPendingSilenceAfterBoot())
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, notifManager.currentInterruptionFilter)
        assertNull(settingsRepo.current().dndRestoreAtMillis)

        // Manual user DND change wins and is not overwritten
        silenceManager.silenceForPrayer()
        notifManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        assertFalse(silenceManager.restoreNow())
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALARMS, notifManager.currentInterruptionFilter)
        assertNull(settingsRepo.current().previousDndFilter)

        // Revoked policy access during restore clears state safely without SecurityException
        silenceManager.silenceForPrayer()
        shadowNm.setNotificationPolicyAccessGranted(false)
        assertFalse(silenceManager.restoreNow())
        assertNull(settingsRepo.current().dndRestoreAtMillis)
    }

    @Test
    fun temporarySelection_extendAndClear_updatesSettingsCleanly() = runBlocking {
        settingsRepo.setManualSelection("m-home", "p-home")
        settingsRepo.setTemporarySelection("m-visit", "p-visit", durationHours = 2)
        val initialExpiry = settingsRepo.current().temporaryExpiresAtMillis!!
        assertEquals(LocationMode.TEMPORARY, settingsRepo.current().locationMode)

        settingsRepo.extendTemporarySelection(extraHours = 2)
        val extendedExpiry = settingsRepo.current().temporaryExpiresAtMillis!!
        assertTrue(extendedExpiry >= initialExpiry + 2 * 60 * 60 * 1000L - 1000L)

        settingsRepo.clearTemporarySelection()
        assertEquals(LocationMode.MANUAL, settingsRepo.current().locationMode)
        assertNull(settingsRepo.current().temporaryMosqueId)
        assertNull(settingsRepo.current().temporaryExpiresAtMillis)
    }

    @Test
    fun bootReceiver_rebuildsAndSchedulesMaintenanceJob() {
        val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        jobScheduler.cancelAll()
        val receiver = BootReceiver()
        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        var pendingJob = jobScheduler.getPendingJob(ScheduleMaintenanceScheduler.JOB_ID_SCHEDULE_MAINTENANCE)
        var attempts = 0
        while (pendingJob == null && attempts < 20) {
            Thread.sleep(100L)
            pendingJob = jobScheduler.getPendingJob(ScheduleMaintenanceScheduler.JOB_ID_SCHEDULE_MAINTENANCE)
            attempts++
        }
        assertNotNull(pendingJob)
    }

    @Test
    fun reliabilityScreen_neverReportsHealthyWhenChecksFail() {
        val app = ApplicationProvider.getApplicationContext<NamazTimesApplication>()
        val viewModel = AppViewModel(app)
        val brokenState = AppUiState(
            loading = false,
            settings = AppSettings(
                remindersEnabled = true,
                remindersNeedRepair = true,
                lastRebuildSucceeded = true
            ),
            exactAlarmAvailable = false,
            notificationsAllowed = true,
            adhanChannelEnabled = true,
            batteryOptimizationIgnored = true,
            bootReceiverEnabled = true,
            armedAlarmCount = 10
        )
        assertTrue(brokenState.reliabilityIssueCount >= 2)

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK) {
                ReliabilityScreen(
                    state = brokenState,
                    viewModel = viewModel,
                    permissions = PermissionActions(
                        requestNotifications = {},
                        requestForegroundLocation = {},
                        requestBackgroundLocation = {},
                        openExactAlarmSettings = {},
                        openBatterySettings = {},
                        openDndSettings = {},
                        openAppNotificationSettings = {}
                    ),
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("reliability_overall_pill")
            .assertTextContains("Action needed", substring = true)
    }
}
