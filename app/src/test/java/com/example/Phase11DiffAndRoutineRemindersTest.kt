package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.GlassBackground
import com.example.core.design.ThemeMode
import com.example.core.notifications.PrayerNotificationFactory
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.SettingsJsonCodec
import com.example.data.repository.SettingsJsonParser
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.LastLocation
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.RoutineReminderAnchor
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MosqueScheduleDiffCalculator
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.PrayerAlarmScheduler
import com.example.prayer.PrayerOccurrenceFactory
import com.example.prayer.RoutineReminderOccurrenceBuilder
import com.example.prayer.ScheduleRebuildCoordinator
import com.example.prayer.SlotDiffStatus
import com.example.prayer.SlotFieldKind
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.DevotionalRoutinesScreen
import com.example.ui.screens.MosqueCsvImportDialog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase11DiffAndRoutineRemindersTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mosqueScheduleDiffCalculator_detectsAddedChangedClearedAndUnchangedSlots() {
        val existing = listOf(
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.FAJR, adhan = "05:00", iqamah = null),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.DHUHR, adhan = "12:30", iqamah = "13:30"),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.MAGHRIB, adhan = "18:10", iqamah = "18:15")
        )
        val candidate = listOf(
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.FAJR, adhan = "05:15", iqamah = "05:45"),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.DHUHR, adhan = "12:30", iqamah = null),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.MAGHRIB, adhan = "18:10", iqamah = "18:15")
        )

        val report = MosqueScheduleDiffCalculator.diffScheduleEntries(existing, candidate)
        assertTrue(report.hasChanges)
        assertEquals(1, report.addedCount)
        assertEquals(1, report.changedCount)
        assertEquals(1, report.clearedCount)
        assertEquals(3, report.unchangedCount)

        val fajrIqamah = report.diffs.first { it.prayer == PrayerName.FAJR && it.field == SlotFieldKind.IQAMAH }
        assertEquals(SlotDiffStatus.ADDED, fajrIqamah.status)
        assertNull(fajrIqamah.beforeValue)
        assertEquals("05:45", fajrIqamah.afterValue)

        val dhuhrIqamah = report.diffs.first { it.prayer == PrayerName.DHUHR && it.field == SlotFieldKind.IQAMAH }
        assertEquals(SlotDiffStatus.CLEARED, dhuhrIqamah.status)
        assertEquals("13:30", dhuhrIqamah.beforeValue)
        assertNull(dhuhrIqamah.afterValue)

        val today = LocalDate.of(2026, 4, 1)
        val overrideDiff = MosqueScheduleDiffCalculator.diffOverrides(
            existing = listOf(ManualOverride("m1", today, PrayerName.ASR, "16:00", null)),
            candidate = listOf(ManualOverride("m1", today, PrayerName.ASR, "16:15", "16:45"))
        )
        assertEquals(1, overrideDiff.changedCount)
        assertEquals(1, overrideDiff.addedCount)
    }

    @Test
    fun mosqueCsvImportDialog_rendersSlotDiffPreviewAgainstExistingSchedule() {
        val existingEntries = listOf(
            ScheduleEntry(scheduleId = "s-csv", prayer = PrayerName.FAJR, adhan = "05:00", iqamah = null),
            ScheduleEntry(scheduleId = "s-csv", prayer = PrayerName.DHUHR, adhan = "12:30", iqamah = "13:30")
        )
        val schedule = MosqueSchedule(id = "s-csv", mosqueId = "m-csv", kind = ScheduleKind.FIXED, label = "Daily")

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    MosqueCsvImportDialog(
                        mosqueId = "m-csv",
                        targetSchedule = schedule,
                        existingEntries = existingEntries,
                        onDismiss = {},
                        onImport = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("csv_import_input")
            .performTextInput("Prayer,Adhan,Iqamah\nFajr,05:15,05:45\nDhuhr,12:30,")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("csv_diff_preview").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("05:00 → 05:15", substring = true)[0].performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Not entered → 05:45", substring = true)[0].performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("13:30 → Not entered", substring = true)[0].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun devotionalRoutineReminderJson_roundTripsAndPreservesLegacyDefaults() {
        val routine = DevotionalRoutine(
            id = "custom_1",
            title = "Morning Shield",
            windowLabel = "After Fajr",
            steps = listOf("Ayat al-Kursi", "3 Quls"),
            reminderAnchor = RoutineReminderAnchor.AFTER_FAJR,
            reminderOffsetMinutes = 20
        )
        val encoded = SettingsJsonCodec.toJson(AppSettings(devotionalRoutines = listOf(routine))).toString()
        val parsed = SettingsJsonParser.parse(encoded)
        assertEquals(1, parsed.devotionalRoutines.size)
        val parsedRoutine = parsed.devotionalRoutines.first()
        assertEquals(RoutineReminderAnchor.AFTER_FAJR, parsedRoutine.reminderAnchor)
        assertEquals(20, parsedRoutine.reminderOffsetMinutes)

        // Legacy JSON without reminderAnchor / reminderOffsetMinutes keeps safe defaults
        val legacyJson = """
            {
              "devotionalRoutines": [
                { "id": "legacy_1", "title": "Night Dhikr", "windowLabel": "After Isha", "steps": ["Witr"] }
              ]
            }
        """.trimIndent()
        val legacyParsed = SettingsJsonParser.parse(legacyJson)
        assertEquals(RoutineReminderAnchor.NONE, legacyParsed.devotionalRoutines.first().reminderAnchor)
        assertEquals(15, legacyParsed.devotionalRoutines.first().reminderOffsetMinutes)
    }

    @Test
    fun scheduleRebuildAndNotificationFactory_scheduleAndRedactCustomRoutineReminders(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NamazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val settingsRepo = SettingsRepository(context)
            val mosqueRepo = MosqueRepository(db)
            val factory = PrayerOccurrenceFactory(AdhanPrayerCalculator(), MosqueScheduleResolver())
            val scheduler = PrayerAlarmScheduler(context)
            val coordinator = ScheduleRebuildCoordinator(context, db, settingsRepo, factory, scheduler)

            mosqueRepo.upsertMosque(
                MosqueProfile(
                    id = "m-r1",
                    name = "Masjid Taqwa",
                    latitude = 24.8607,
                    longitude = 67.0011,
                    timezoneId = ZoneId.systemDefault().id,
                    isEnabled = true
                )
            )
            settingsRepo.setManualSelection("m-r1", null)
            settingsRepo.setRemindersEnabled(true)
            settingsRepo.update { current ->
                current.copy(
                    lastLocation = LastLocation(24.8607, 67.0011, 15f, System.currentTimeMillis(), "test"),
                    devotionalRoutines = listOf(
                        DevotionalRoutine(
                            id = "r_fajr",
                            title = "Morning Wird",
                            windowLabel = "After Fajr",
                            steps = listOf("SubhanAllah 33x"),
                            reminderAnchor = RoutineReminderAnchor.AFTER_FAJR,
                            reminderOffsetMinutes = 25
                        ),
                        DevotionalRoutine(
                            id = "r_plain",
                            title = "Anytime Checklist",
                            windowLabel = "Anytime",
                            steps = listOf("Salawat"),
                            reminderAnchor = RoutineReminderAnchor.NONE
                        )
                    )
                )
            }

            val outcome = coordinator.rebuild("Phase 11 routine test")
            assertTrue(outcome.succeeded)

            val occurrences = db.prayerDao().occurrencesFrom(0L)
            val routineOccurrences = occurrences.filter { it.eventType == PrayerEventType.DEVOTIONAL_ROUTINE.name }
            assertTrue(routineOccurrences.isNotEmpty())
            assertTrue(routineOccurrences.all { RoutineReminderOccurrenceBuilder.extractRoutineId(it.id) == "r_fajr" })
            assertTrue(routineOccurrences.none { RoutineReminderOccurrenceBuilder.extractRoutineId(it.id) == "r_plain" })

            val notifFactory = PrayerNotificationFactory(context)
            val visibleCopy = notifFactory.copyFor(
                prayer = PrayerName.FAJR,
                eventType = PrayerEventType.DEVOTIONAL_ROUTINE,
                timeLabel = "05:40",
                mosqueName = "Masjid Taqwa",
                sourceLabel = "Calculated",
                iqamahLabel = null,
                offsetMinutes = 25,
                inexact = false,
                redactDetails = false,
                routineTitle = "Morning Wird",
                routineAnchorLabel = RoutineReminderAnchor.AFTER_FAJR.label
            )
            assertEquals("Morning Wird", visibleCopy.title)
            assertTrue(visibleCopy.body.contains("After Fajr"))

            val builtVisible = notifFactory.build(
                occurrenceId = routineOccurrences.first().id,
                prayer = PrayerName.FAJR,
                trackingDate = LocalDate.now().toString(),
                mosqueId = "m-r1",
                copy = visibleCopy,
                soundMode = ReminderSoundMode.SYSTEM,
                includeMarkPrayed = false,
                eventType = PrayerEventType.DEVOTIONAL_ROUTINE,
                redactDetails = false
            )
            assertEquals(listOf("Open Routines"), builtVisible.actions?.map { it.title.toString() }.orEmpty())

            val redactedCopy = notifFactory.copyFor(
                prayer = PrayerName.FAJR,
                eventType = PrayerEventType.DEVOTIONAL_ROUTINE,
                timeLabel = "05:40",
                mosqueName = "Masjid Taqwa",
                sourceLabel = "Calculated",
                iqamahLabel = null,
                offsetMinutes = 25,
                inexact = false,
                redactDetails = true,
                routineTitle = "Morning Wird",
                routineAnchorLabel = RoutineReminderAnchor.AFTER_FAJR.label
            )
            val builtRedacted = notifFactory.build(
                occurrenceId = routineOccurrences.first().id,
                prayer = PrayerName.FAJR,
                trackingDate = LocalDate.now().toString(),
                mosqueId = "m-r1",
                copy = redactedCopy,
                soundMode = ReminderSoundMode.SYSTEM,
                includeMarkPrayed = false,
                eventType = PrayerEventType.DEVOTIONAL_ROUTINE,
                redactDetails = true
            )
            val shadowRedacted = Shadows.shadowOf(builtRedacted)
            assertEquals("Namaz Times", shadowRedacted.contentTitle.toString())
            assertFalse(shadowRedacted.contentText.toString().contains("Morning Wird"))
        } finally {
            db.close()
        }
    }

    @Test
    fun devotionalRoutinesScreen_displaysReminderBadgeAndAllowsReminderDialogUpdate() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        val routine = DevotionalRoutine(
            id = "ui_r1",
            title = "Evening Fortress",
            windowLabel = "After Asr",
            steps = listOf("Adhkar"),
            reminderAnchor = RoutineReminderAnchor.AFTER_ASR,
            reminderOffsetMinutes = 15
        )

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    DevotionalRoutinesScreen(
                        state = AppUiState(
                            loading = false,
                            settings = AppSettings(devotionalRoutines = listOf(routine), remindersEnabled = true)
                        ),
                        viewModel = vm,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("routine_reminder_badge_ui_r1").assertIsDisplayed()
        composeRule.onNodeWithTag("routine_reminder_button_ui_r1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("routine_anchor_after_maghrib").performScrollTo().performClick()
        composeRule.onNodeWithTag("routine_offset_30").performScrollTo().performClick()
        composeRule.onNodeWithTag("routine_reminder_save_button").performClick()
        composeRule.waitForIdle()
        assertNotNull(vm)
    }

    @Test
    fun localizedStrings_remainSynchronizedAfterPhase11Additions() {
        val baseDir = listOf(File("app/src/main/res"), File("src/main/res")).first { it.exists() }
        val keyRegex = Regex("""name="([^"]+)"""")
        fun keysIn(folder: String): Set<String> =
            keyRegex.findAll(File(baseDir, "$folder/strings.xml").readText())
                .map { it.groupValues[1] }
                .toSet()

        val enKeys = keysIn("values")
        assertTrue(enKeys.size >= 140)
        assertEquals(enKeys, keysIn("values-ar"))
        assertEquals(enKeys, keysIn("values-ur"))
    }
}
