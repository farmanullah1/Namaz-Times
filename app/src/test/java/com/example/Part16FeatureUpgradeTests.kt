package com.example

import android.app.Application
import android.content.Context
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
import com.example.core.design.ThemeMode
import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.data.repository.MosqueSnapshot
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.HijriSettings
import com.example.domain.model.LastLocation
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.OfflineCity
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.PrayerName
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.hijri.HijriDateProvider
import com.example.navigation.PermissionActions
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.HistoryCsvExporter
import com.example.prayer.IcsCalendarExporter
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableBuilder
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.PrayerOccurrenceFactory
import com.example.qibla.CelestialBearingCalculator
import com.example.qibla.QiblaCalculator
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.components.HijriCalendarCard
import com.example.ui.components.OfflineCityPickerDialog
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.QiblaScreen
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h1280dp")
class Part16FeatureUpgradeTests {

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

    @Test
    fun celestialBearingCalculator_azimuthNormalized_deltaSignsAndMinuteSnapshot() {
        val lat = 51.5074
        val lon = -0.1278
        val qibla = QiblaCalculator.bearingFromTrueNorth(lat, lon)
        val noonUtc = LocalDate.of(2026, 6, 21).atTime(12, 0).toInstant(ZoneOffset.UTC)
        val snapshot = CelestialBearingCalculator.snapshot(lat, lon, qibla, noonUtc)

        assertTrue(snapshot.sun.azimuthDegrees in 0.0..360.0)
        assertTrue(snapshot.moon.azimuthDegrees in 0.0..360.0)
        assertTrue(snapshot.sun.isAboveHorizon)
        assertEquals(noonUtc.epochSecond / 60L, snapshot.computedAtEpochMinute)

        assertEquals(30.0, CelestialBearingCalculator.signedDelta(90.0, 120.0), 0.001)
        assertEquals(-40.0, CelestialBearingCalculator.signedDelta(20.0, 340.0), 0.001)
    }

    @Test
    fun offlineCityCatalog_allTimezonesValid_andSearchFiltersByCityAndRegion() {
        assertTrue(OfflineCityCatalog.cities.size >= 40)
        OfflineCityCatalog.cities.forEach { city ->
            assertNotNull("Invalid ZoneId for ${city.city}", ZoneId.of(city.timezoneId))
        }

        val karachi = OfflineCityCatalog.search("Karachi")
        assertTrue(karachi.any { it.id == "karachi" })

        val europeLondon = OfflineCityCatalog.search("London", region = "Europe")
        assertTrue(europeLondon.any { it.id == "london" && it.timezoneId == "Europe/London" })
        assertTrue(europeLondon.all { it.region == "Europe" })

        val europeParis = OfflineCityCatalog.search("Paris", region = "Europe")
        assertEquals(1, europeParis.size)
        assertEquals("Europe/Paris", europeParis.first().timezoneId)

        assertTrue(OfflineCityCatalog.search("Karachi", region = "Americas").isEmpty())
    }

    @Test
    fun icsCalendarExporter_formatsAllPrayersAndJumuah_andPreservesUnenteredIqamah() {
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
            name = "East Masjid",
            latitude = 51.5074,
            longitude = -0.1278,
            timezoneId = "UTC"
        )
        val schedule = MosqueSchedule(id = "s1", mosqueId = "m1", kind = ScheduleKind.FIXED, label = "Daily")
        val entries = listOf(
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.FAJR, adhan = "04:15", iqamah = "04:45"),
            ScheduleEntry(scheduleId = "s1", prayer = PrayerName.DHUHR, adhan = "13:00", iqamah = null, jumuah = "13:30"),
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
        // 2026-05-08 is a Friday
        val days = MonthlyTimetableBuilder.build(
            startDate = LocalDate.of(2026, 5, 8),
            days = 2,
            mosque = mosque,
            place = place,
            snapshot = snapshot,
            settings = AppSettings(use24HourClock = true),
            factory = factory
        )

        val fullIcs = IcsCalendarExporter.formatIcs(
            days = days,
            placeTitle = "East Masjid",
            zone = ZoneId.of("UTC"),
            use24Hour = true,
            scope = IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH
        )
        assertTrue(fullIcs.contains("BEGIN:VCALENDAR"))
        assertTrue(fullIcs.contains("BEGIN:VEVENT"))
        assertTrue(fullIcs.contains("Iqamah: Not entered"))
        assertTrue(fullIcs.contains("Jumu'ah Prayer (East Masjid)"))
        assertTrue(fullIcs.contains("END:VCALENDAR"))

        val jumuahOnlyIcs = IcsCalendarExporter.formatIcs(
            days = days,
            placeTitle = "East Masjid",
            zone = ZoneId.of("UTC"),
            use24Hour = true,
            scope = IcsCalendarScope.JUMUAH_ONLY
        )
        assertTrue(jumuahOnlyIcs.contains("Jumu'ah Prayer (East Masjid)"))
        assertFalse(jumuahOnlyIcs.contains("Fajr Adhan"))
    }

    @Test
    fun historyCsvExporter_summaryAndCsv_escapeQuotesAndHandleEmptyHistory() {
        val month = YearMonth.of(2026, 5)
        val today = LocalDate.of(2026, 5, 8)

        val emptySummary = HistoryCsvExporter.buildMonthlySummary(month, today, emptyList(), emptyList())
        assertEquals(0, emptySummary.totalLoggedPrayers)
        assertEquals(0, emptySummary.overallPercent)
        assertEquals(0, emptySummary.perfectFiveCount)

        val records = PrayerName.obligatories.map { prayer ->
            PrayerHistoryRecord(
                id = "id-${prayer.name}",
                prayer = prayer,
                trackingDate = today,
                scheduledAdhan = null,
                scheduledIqamah = null,
                completedAt = today.atTime(12, 0).toInstant(ZoneOffset.UTC),
                mosqueId = null,
                placeId = null,
                scheduleRevision = null,
                context = "Mosque, Central",
                tags = "",
                note = "With \"quoted\" text"
            )
        }
        val qada = listOf(
            QadaRecord(
                id = "q1",
                prayer = PrayerName.FAJR,
                performedDate = today,
                note = "Made up",
                createdAt = today.atTime(6, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
            )
        )

        val summary = HistoryCsvExporter.buildMonthlySummary(month, today, records, qada)
        assertEquals(5, summary.totalLoggedPrayers)
        assertEquals(1, summary.perfectFiveCount)
        assertEquals(1, summary.currentPerfectStreak)
        assertEquals(1, summary.qadaLoggedInMonth)

        val csv = HistoryCsvExporter.formatCsv(records, qada, ZoneOffset.UTC)
        assertTrue(csv.startsWith("RecordType,Date,Prayer"))
        assertTrue(csv.contains("\"Mosque, Central\""))
        assertTrue(csv.contains("\"With \"\"quoted\"\" text\""))
        assertTrue(csv.contains("QADA,$today,Fajr"))
    }

    @Test
    fun hijriDateProvider_marksWhiteDaysAndMondayThursdayAndLabels() {
        val provider = HijriDateProvider()
        val grid = provider.monthGrid(
            monthOffset = 0,
            today = LocalDate.of(2026, 5, 8),
            settings = HijriSettings(),
            maghribPassed = false
        )
        assertTrue(grid.days.any { it.isWhiteDay && it.hijriDay == 14 })
        assertTrue(grid.days.any { it.isMondayOrThursday })
        assertTrue(grid.days.any { it.hasSunnahFast && it.sunnahFastLabels.isNotEmpty() })
    }

    @Test
    fun settingsRepository_roundTripsPersonalDuas_qsTileAction_andColorBlindSafe() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        val dua = PersonalDuaEntry(
            id = "d1",
            title = "Guidance & Steadfastness",
            arabic = "اللهم اهدني",
            notes = "Recite after Fajr",
            tag = "Personal",
            isFavorite = true,
            updatedAtMillis = 123456L
        )
        repo.savePersonalDua(dua)
        repo.setQuickSettingsTileAction(QuickSettingsTileAction.MARK_PRAYED)
        repo.setColorBlindSafeMarkers(false)

        val encoded = repo.encode(repo.current())

        repo.deletePersonalDua("d1")
        repo.setQuickSettingsTileAction(QuickSettingsTileAction.OPEN_TODAY)
        repo.setColorBlindSafeMarkers(true)

        assertTrue(repo.applyEncoded(encoded))
        val restored = repo.current()
        assertEquals(1, restored.personalDuas.size)
        assertEquals("Guidance & Steadfastness", restored.personalDuas.first().title)
        assertTrue(restored.personalDuas.first().isFavorite)
        assertEquals(QuickSettingsTileAction.MARK_PRAYED, restored.quickSettingsTileAction)
        assertFalse(restored.colorBlindSafeMarkers)
    }

    @Test
    fun qiblaScreen_rendersCelestialSkyReferenceCardWithCoordinates() {
        val state = AppUiState(
            loading = false,
            settings = AppSettings(
                lastLocation = LastLocation(51.5074, -0.1278, 12f, 1_780_000_000_000L, "manual")
            )
        )
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                QiblaScreen(
                    state = state,
                    permissions = noopPermissions(),
                    widthSizeClass = WindowWidthSizeClass.Compact
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("qibla_celestial_card"))
        composeRule.onNodeWithTag("qibla_celestial_card").assertIsDisplayed()
        composeRule.onNodeWithText("Sun & Moon sky reference").assertExists()
        composeRule.onNodeWithTag("qibla_guide_sun_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qibla_guide_moon_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun hijriCalendarCard_rendersSunnahLegend_andInvokesToggleFastCallback() {
        val today = LocalDate.of(2026, 5, 8)
        var toggledIso: String? = null
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                HijriCalendarCard(
                    settings = HijriSettings(),
                    maghribPassed = false,
                    today = today,
                    fastingDates = emptySet(),
                    colorBlindSafe = true,
                    onToggleFastDate = { toggledIso = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hijri_sunnah_legend").assertIsDisplayed()
        composeRule.onNodeWithTag("hijri_toggle_fast_button").performClick()
        composeRule.waitForIdle()
        assertEquals(today.toString(), toggledIso)
    }

    @Test
    fun adhkarScreen_switchesToMyDuasTab_andOpensEditorDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                AdhkarScreen(
                    state = AppUiState(loading = false, settings = AppSettings()),
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_tab_my_duas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_personal_dua_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("personal_dua_title_input").assertIsDisplayed()
        composeRule.onNodeWithTag("personal_dua_save_button").assertIsDisplayed()
    }

    @Test
    fun historyScreen_rendersMonthlySummaryCsvAndColorBlindHeatmapLegend() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                HistoryScreen(
                    state = AppUiState(loading = false, settings = AppSettings(colorBlindSafeMarkers = true)),
                    viewModel = viewModel,
                    onBack = {},
                    widthSizeClass = WindowWidthSizeClass.Compact
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("heatmap_color_blind_legend"))
        composeRule.onNodeWithTag("heatmap_color_blind_legend").assertIsDisplayed()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("history_monthly_summary_card"))
        composeRule.onNodeWithTag("history_monthly_summary_card").assertIsDisplayed()
        composeRule.onNodeWithTag("history_export_csv_button").assertIsDisplayed()
    }

    @Test
    fun offlineCityPickerDialog_searchesFiltersAndSelectsCity() {
        var selectedCity: OfflineCity? = null
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                OfflineCityPickerDialog(
                    onSelect = { selectedCity = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("city_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("city_picker_search").performTextInput("Toronto")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("city_picker_item_toronto").performClick()
        composeRule.waitForIdle()
        assertEquals("America/Toronto", selectedCity?.timezoneId)
    }

    @Test
    fun appearanceScreen_showsColorBlindSafeToggle() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                AppearanceScreen(
                    state = AppUiState(loading = false, settings = AppSettings(colorBlindSafeMarkers = true)),
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("toggle_color_blind_safe"))
        composeRule.onNodeWithTag("toggle_color_blind_safe").assertIsDisplayed()
    }

    @Test
    fun notificationSettingsScreen_showsQuickSettingsTileActionCard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                NotificationSettingsScreen(
                    state = AppUiState(
                        loading = false,
                        settings = AppSettings(quickSettingsTileAction = QuickSettingsTileAction.MARK_PRAYED)
                    ),
                    viewModel = viewModel,
                    permissions = noopPermissions(),
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("qs_tile_action_card"))
        composeRule.onNodeWithTag("qs_tile_action_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qs_tile_option_mark_prayed").assertExists()
    }
}
