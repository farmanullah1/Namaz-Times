package com.example

import android.app.Application
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AnimationSetting
import com.example.core.design.AppTheme
import com.example.core.design.LightAppColors
import com.example.core.design.ThemeMode
import com.example.data.local.NamazDatabase
import com.example.data.repository.AutoBackupManager
import com.example.data.repository.BackupRepository
import com.example.data.repository.MosqueSnapshot
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.QuranDayResult
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.domain.model.ZakatCalculator
import com.example.domain.model.ZakatInput
import com.example.domain.model.ZakatNisabStandard
import com.example.navigation.PermissionActions
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MonthlyTimetableBuilder
import com.example.prayer.MosqueCsvParser
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.PrayerOccurrenceFactory
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.QuranPaceTrendCard
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.ReliabilityScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.ZakatScreen
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.TimetableCardSharer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h1280dp")
class Part15FeatureUpgradeTests {

    @get:Rule
    val composeRule = createComposeRule()

    private fun hasVerticalScroll() = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    private fun noopPermissions() = PermissionActions(
        requestNotifications = {},
        requestForegroundLocation = {},
        requestBackgroundLocation = {},
        openExactAlarmSettings = {},
        openBatterySettings = {},
        openDndSettings = {},
        openAppNotificationSettings = {}
    )

    private fun instantAt(hour: Int, minute: Int): Instant =
        LocalDate.of(2026, 5, 8).atTime(hour, minute).toInstant(ZoneOffset.UTC)

    private fun sampleRows() = listOf(
        PrayerRowUi(
            prayer = PrayerName.FAJR,
            name = "Fajr",
            arabicName = "الفجر",
            icon = Icons.Filled.WbTwilight,
            adhanFormatted = "04:30",
            iqamahFormatted = "05:00",
            state = PrayerRowState.PASSED
        ),
        PrayerRowUi(
            prayer = PrayerName.DHUHR,
            name = "Dhuhr",
            arabicName = "الظهر",
            icon = Icons.Filled.WbSunny,
            adhanFormatted = "12:30",
            iqamahFormatted = "13:15",
            state = PrayerRowState.CURRENT
        ),
        PrayerRowUi(
            prayer = PrayerName.ASR,
            name = "Asr",
            arabicName = "العصر",
            icon = Icons.Filled.WbSunny,
            adhanFormatted = "16:15",
            iqamahFormatted = null,
            state = PrayerRowState.UPCOMING
        ),
        PrayerRowUi(
            prayer = PrayerName.MAGHRIB,
            name = "Maghrib",
            arabicName = "المغرب",
            icon = Icons.Filled.NightsStay,
            adhanFormatted = "19:30",
            iqamahFormatted = "19:35",
            state = PrayerRowState.UPCOMING
        ),
        PrayerRowUi(
            prayer = PrayerName.ISHA,
            name = "Isha",
            arabicName = "العشاء",
            icon = Icons.Filled.Brightness2,
            adhanFormatted = "21:00",
            iqamahFormatted = null,
            state = PrayerRowState.UPCOMING
        )
    )

    @Test
    fun zakatCalculator_requiresUserRateNeverInventsPrices_andComputesGoldSilverAndFidyah() {
        val noPrice = ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = 10_000.0,
                goldPricePerGram = 0.0,
                nisabStandard = ZakatNisabStandard.GOLD
            )
        )
        assertFalse(noPrice.hasNisabPrice)
        assertFalse(noPrice.eligible)
        assertEquals(0.0, noPrice.zakatDue, 0.001)

        // Gold Nisab: 87.48g * 100 = 8748.0; net wealth = 10_000 + (5*100) + 1_000 - 500 = 11_000 -> 2.5% = 275.0
        val goldAbove = ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = 10_000.0,
                goldGrams = 5.0,
                goldPricePerGram = 100.0,
                investmentsAndGoods = 1_000.0,
                shortTermLiabilities = 500.0,
                nisabStandard = ZakatNisabStandard.GOLD
            )
        )
        assertTrue(goldAbove.hasNisabPrice)
        assertEquals(8748.0, goldAbove.nisabThreshold, 0.001)
        assertTrue(goldAbove.eligible)
        assertEquals(11_000.0, goldAbove.netWealth, 0.001)
        assertEquals(275.0, goldAbove.zakatDue, 0.001)

        // Silver Nisab: 612.36g * 2 = 1224.72; net wealth = 900 -> below Nisab
        val silverBelow = ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = 900.0,
                silverPricePerGram = 2.0,
                nisabStandard = ZakatNisabStandard.SILVER
            )
        )
        assertTrue(silverBelow.hasNisabPrice)
        assertEquals(1224.72, silverBelow.nisabThreshold, 0.001)
        assertFalse(silverBelow.eligible)
        assertEquals(0.0, silverBelow.zakatDue, 0.001)

        val invalidFidyah = ZakatCalculator.calculateFidyah(missedDays = 10, singleMealCost = 0.0)
        assertFalse(invalidFidyah.hasValidCost)
        assertEquals(0.0, invalidFidyah.totalAmount, 0.001)

        val validFidyah = ZakatCalculator.calculateFidyah(missedDays = 12, singleMealCost = 7.5)
        assertTrue(validFidyah.hasValidCost)
        assertEquals(90.0, validFidyah.totalAmount, 0.001)
    }

    @Test
    fun monthlyTimetableBuilder_formatCsvText_preservesMissingIqamahAndRoundTripsViaMosqueCsvParser() {
        val factory = PrayerOccurrenceFactory(AdhanPrayerCalculator(), MosqueScheduleResolver())
        val place = SavedPlace(
            id = "p1",
            displayName = "London",
            latitude = 51.5074,
            longitude = -0.1278,
            timezoneId = "UTC",
            mosqueProfileId = "m1"
        )
        val mosque = MosqueProfile(
            id = "m1",
            name = "Central Masjid",
            latitude = 51.5074,
            longitude = -0.1278,
            timezoneId = "UTC"
        )
        val schedule = MosqueSchedule(id = "s1", mosqueId = "m1", kind = ScheduleKind.FIXED, label = "Daily")
        val entries = listOf(
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.FAJR, adhan = "04:15", iqamah = "04:45"),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.DHUHR, adhan = "13:00", iqamah = "13:30"),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.ASR, adhan = "16:45", iqamah = null),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.MAGHRIB, adhan = "20:20", iqamah = "20:25"),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.ISHA, adhan = "21:45", iqamah = null)
        )
        val snapshot = MosqueSnapshot(
            places = listOf(place),
            mosques = listOf(mosque),
            schedules = listOf(schedule),
            entries = entries,
            overrides = emptyList(),
            reminderPreferences = emptyList()
        )
        val days = MonthlyTimetableBuilder.build(
            startDate = LocalDate.of(2026, 6, 1),
            days = 3,
            mosque = mosque,
            place = place,
            snapshot = snapshot,
            settings = AppSettings(use24HourClock = true),
            factory = factory
        )
        val csv = MonthlyTimetableBuilder.formatCsvText(days, ZoneId.of("UTC"))
        assertTrue(csv.startsWith("Date,Fajr Adhan,Fajr Iqamah"))

        val parsed = MosqueCsvParser.parse(csv, mosqueId = "m1", scheduleId = "s1")
        assertTrue(parsed.skippedLines.isEmpty())
        val firstDayAsr = parsed.overrides.firstOrNull {
            it.date == LocalDate.of(2026, 6, 1) && it.prayer == PrayerName.ASR
        }
        assertNotNull(firstDayAsr)
        assertEquals("16:45", firstDayAsr?.adhan)
        assertNull("Unentered Iqamah must stay null in CSV round-trip", firstDayAsr?.iqamah)
    }

    @Test
    fun autoBackupManager_respectsIntervalAndPrunesRollingSnapshotsToMaxThree() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupDir = File(context.filesDir, "auto_backups")
        backupDir.deleteRecursively()

        val db = NamazDatabase.get(context)
        val settingsRepo = SettingsRepository(context)
        val backupRepo = BackupRepository(context, db, settingsRepo)
        val manager = AutoBackupManager(context)

        val dayMs = 24L * 60L * 60L * 1000L
        val base = 1_780_000_000_000L

        // Disabled -> no snapshot created
        assertEquals(
            null,
            manager.maybeRunPeriodicBackup(
                backupRepository = backupRepo,
                enabled = false,
                intervalDays = 1,
                lastBackupMillis = null,
                nowMillis = base
            ).getOrNull()
        )
        assertTrue(manager.listSnapshots().isEmpty())

        // Create snapshot 1
        val stamp1 = manager.maybeRunPeriodicBackup(
            backupRepo, enabled = true, intervalDays = 3, lastBackupMillis = null, nowMillis = base
        ).getOrThrow()?.timestampMillis
        assertEquals(base, stamp1)

        // Too soon (only 1 day elapsed for 3-day interval)
        assertEquals(
            null,
            manager.maybeRunPeriodicBackup(
                backupRepo, enabled = true, intervalDays = 3, lastBackupMillis = stamp1, nowMillis = base + dayMs
            ).getOrNull()
        )

        // Create 3 more backups sequentially so total attempts = 4 -> rolling max 3 kept
        Thread.sleep(20)
        val stamp2 = manager.maybeRunPeriodicBackup(
            backupRepo, enabled = true, intervalDays = 1, lastBackupMillis = stamp1, nowMillis = base + 3 * dayMs
        ).getOrThrow()?.timestampMillis
        assertNotNull(stamp2)
        Thread.sleep(20)
        val stamp3 = manager.maybeRunPeriodicBackup(
            backupRepo, enabled = true, intervalDays = 1, lastBackupMillis = stamp2, nowMillis = base + 5 * dayMs
        ).getOrThrow()?.timestampMillis
        assertNotNull(stamp3)
        Thread.sleep(20)
        val stamp4 = manager.maybeRunPeriodicBackup(
            backupRepo, enabled = true, intervalDays = 1, lastBackupMillis = stamp3, nowMillis = base + 7 * dayMs
        ).getOrThrow()?.timestampMillis
        assertNotNull(stamp4)

        val listed = manager.listSnapshots()
        assertEquals(3, listed.size)
        val newestRaw = manager.readSnapshot(listed.first().fileName)
        assertNotNull(newestRaw)
        assertTrue(newestRaw!!.contains("\"schemaVersion\""))
        assertTrue(manager.deleteSnapshot(listed.last().fileName))
        assertEquals(2, manager.listSnapshots().size)
    }

    @Test
    fun settingsRepository_roundTripsPart15FieldsAndTasbihHistory() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        repo.setVolumeKeyTasbihEnabled(true)
        repo.incrementTasbih(dateIso = "2026-05-08")
        repo.incrementTasbih(dateIso = "2026-05-08")
        repo.setAdhkarReminders(
            morningEnabled = true,
            morningAfterFajrMinutes = 20,
            eveningEnabled = true,
            eveningAfterAsrMinutes = 30
        )
        repo.setFastingReminders(enabled = true, suhoorMinutesBeforeFajr = 45)
        repo.setZakatConfig(
            nisabStandard = ZakatNisabStandard.SILVER.name,
            goldPricePerGram = "92.50",
            silverPricePerGram = "1.15",
            fidyahMealCost = "8.00"
        )
        repo.setWidgetDisplayOptions(showIqamah = false, showHijri = false)
        repo.setAutoBackupConfig(enabled = true, intervalDays = 7)

        val encoded = repo.encode(repo.current())

        // Mutate before restoring
        repo.setVolumeKeyTasbihEnabled(false)
        repo.setAdhkarReminders(false, 15, false, 15)
        repo.setFastingReminders(false, 30)
        repo.setZakatConfig("GOLD", "", "", "")
        repo.setWidgetDisplayOptions(showIqamah = true, showHijri = true)
        repo.setAutoBackupConfig(false, 3)

        assertTrue(repo.applyEncoded(encoded))
        val restored = repo.current()
        assertTrue(restored.volumeKeyTasbihEnabled)
        assertEquals(2, restored.tasbihDailyHistory["2026-05-08"])
        assertTrue(restored.tasbihLifetimeCount >= 2)
        assertTrue(restored.morningAdhkarReminderEnabled)
        assertEquals(20, restored.morningAdhkarMinutesAfterFajr)
        assertTrue(restored.eveningAdhkarReminderEnabled)
        assertEquals(30, restored.eveningAdhkarMinutesAfterAsr)
        assertTrue(restored.fastingRemindersEnabled)
        assertEquals(45, restored.suhoorMinutesBeforeFajr)
        assertEquals(ZakatNisabStandard.SILVER.name, restored.zakatNisabStandard)
        assertEquals("92.50", restored.zakatGoldPricePerGram)
        assertEquals("1.15", restored.zakatSilverPricePerGram)
        assertEquals("8.00", restored.fidyahMealCost)
        assertFalse(restored.widgetShowIqamah)
        assertFalse(restored.widgetShowHijri)
        assertTrue(restored.autoBackupEnabled)
        assertEquals(7, restored.autoBackupIntervalDays)
    }

    @Test
    fun timetableCardSharer_rendersWithOptionalSunriseLabel() {
        val bitmap = TimetableCardSharer.renderBitmap(
            colors = LightAppColors,
            today = null,
            prayerRows = sampleRows(),
            hijriFormatted = "20 Dhu al-Qi'dah 1447 AH",
            sunriseLabel = "05:52"
        )
        assertNotNull(bitmap)
        assertEquals(1080, bitmap.width)
        assertEquals(1380, bitmap.height)
        bitmap.recycle()
    }

    @Test
    fun zakatScreen_calculatesZakatAndFidyahInteractively() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                ZakatScreen(
                    state = AppUiState(loading = false, settings = AppSettings()),
                    viewModel = viewModel,
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_summary_card").assertIsDisplayed()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("zakat_gold_price_input"))
        composeRule.onNodeWithTag("zakat_gold_price_input").performTextInput("100")
        composeRule.onNodeWithTag("zakat_cash_input").performTextInput("10000")
        composeRule.waitForIdle()

        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("zakat_due_value"))
        composeRule.onNodeWithText("Above Nisab — Zakat due").assertExists()
        composeRule.onNodeWithText("250.00").assertExists()

        // Switch to Fidyah calculator
        composeRule.onNodeWithText("Fidyah & Kaffarah").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("fidyah_cost_input"))
        composeRule.onNodeWithTag("fidyah_cost_input").performTextInput("12")
        composeRule.onNodeWithText("30 days").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("fidyah_total_value"))
        composeRule.onNodeWithText("360.00").assertExists()
    }

    @Test
    fun quranPaceTrendCard_rendersGoalLineAndSevenDayAvg() {
        val recent = (0L until 7L).map { idx ->
            QuranDayResult(
                dateKey = LocalDate.of(2026, 5, 8).minusDays(idx),
                openingBalance = 0,
                requiredTarget = 4,
                completedRukus = 4,
                remainingForToday = 0,
                closingBalance = 0,
                backlogAfterClose = 0,
                surplusCreditAfterClose = 0
            )
        }

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                QuranPaceTrendCard(recentDays = recent, dailyGoal = 4)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_pace_trend_card").assertIsDisplayed()
        composeRule.onNodeWithText("7d avg 4.0").assertExists()
    }

    @Test
    fun quranScreen_opensQuickJumpDialogOnClick() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                QuranScreen(
                    state = AppUiState(loading = false, settings = AppSettings()),
                    viewModel = viewModel,
                    widthSizeClass = WindowWidthSizeClass.Compact
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("quran_quick_jump_button"))
        composeRule.onNodeWithTag("quran_quick_jump_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Jump to Surah or Juz").assertIsDisplayed()
    }

    private fun samplePart15State(): AppUiState = AppUiState(
        loading = false,
        settings = AppSettings(
            volumeKeyTasbihEnabled = true,
            tasbihLifetimeCount = 42,
            tasbihDailyHistory = mapOf(LocalDate.now().toString() to 12),
            morningAdhkarReminderEnabled = true,
            fastingRemindersEnabled = true,
            autoBackupEnabled = true
        )
    )

    @Test
    fun tasbihScreen_showsVolumeKeyToggleAndSevenDayHistory() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        val sampleState = samplePart15State()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                TasbihScreen(state = sampleState, viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("tasbih_volume_key_toggle"))
        composeRule.onNodeWithTag("tasbih_volume_key_toggle").assertIsDisplayed()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("tasbih_history_card"))
        composeRule.onNodeWithTag("tasbih_history_card").assertIsDisplayed()
        composeRule.onNodeWithText("Lifetime: 42").assertExists()
    }

    @Test
    fun notificationSettingsScreen_showsAdhkarAndFastingReminderCards() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        val sampleState = samplePart15State()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                NotificationSettingsScreen(
                    state = sampleState,
                    viewModel = viewModel,
                    permissions = noopPermissions(),
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("adhkar_reminders_card"))
        composeRule.onNodeWithTag("adhkar_reminders_card").assertIsDisplayed()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("fasting_reminders_card"))
        composeRule.onNodeWithTag("fasting_reminders_card").assertIsDisplayed()
    }

    @Test
    fun reliabilityScreen_showsFiveSecondTestAlertAndOemBatteryGuide() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        val sampleState = samplePart15State()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                ReliabilityScreen(
                    state = sampleState,
                    viewModel = viewModel,
                    permissions = noopPermissions(),
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("reliability_test_alarm_button"))
        composeRule.onNodeWithTag("reliability_test_alarm_button").assertIsDisplayed()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("oem_battery_guide_card"))
        composeRule.onNodeWithTag("oem_battery_guide_card").assertIsDisplayed()
    }

    @Test
    fun backupScreen_shows30DayCsvExportAndAutoBackupCard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        val sampleState = samplePart15State()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                BackupScreen(state = sampleState, viewModel = viewModel, onBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("export_30day_csv_button"))
        composeRule.onNodeWithTag("export_30day_csv_button").assertIsDisplayed()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("auto_backup_card"))
        composeRule.onNodeWithTag("auto_backup_card").assertIsDisplayed()
        composeRule.onNodeWithTag("auto_backup_snapshot_now_button").assertExists()
    }
}
