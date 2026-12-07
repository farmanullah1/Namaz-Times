package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.hardware.SensorManager
import android.view.ContextThemeWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AccentPreset
import com.example.core.design.AppTheme
import com.example.core.design.BreathingIcon
import com.example.core.design.GlassBackground
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.ThemeMode
import com.example.core.design.findActivity
import com.example.core.design.findFragmentActivity
import com.example.core.design.resolveAppColors
import com.example.core.notifications.OngoingCountdownNotifier
import com.example.core.notifications.ReminderAudioPlayer
import com.example.core.time.safeRoundToInt
import com.example.data.cloud.FirestoreSyncRepository
import com.example.data.cloud.GoogleAuthRepository
import com.example.data.local.NamazDatabase
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.GeoMath
import com.example.domain.model.HijriSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSelection
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.PrayerName
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.SelectionState
import com.example.domain.model.UniversalSearchEngine
import com.example.domain.model.WallClock
import com.example.domain.model.resolveMosqueSelection
import com.example.hijri.HijriDateProvider
import com.example.location.GeofenceManager
import com.example.location.LocationConfidenceEvaluator
import com.example.location.LocationFix
import com.example.location.LocationRepository
import com.example.navigation.AppDestination
import com.example.navigation.DetailRoutes
import com.example.navigation.GlassBottomBar
import com.example.prayer.IcsCalendarExporter
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableDay
import com.example.prayer.MonthlyTimetablePdfExporter
import com.example.prayer.TodayContext
import com.example.privacy.AppLockManager
import com.example.qibla.CelestialBearingCalculator
import com.example.qibla.CompassAccuracy
import com.example.qibla.CompassSensorManager
import com.example.qibla.QiblaCalculator
import com.example.ui.AppUiState
import com.example.ui.screens.QuranHeroRingCard
import com.example.ui.today.NextPrayerHero
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.TimetableCardSharer
import com.example.ui.today.TodayHeader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashHardeningRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun contextUnwrapping_unwrapsNestedThemeWrappersSafely() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).create().get()
        val wrappedTwice = ContextThemeWrapper(ContextThemeWrapper(activity, 0), 0)
        assertSame(activity, wrappedTwice.findActivity())
        assertSame(activity, wrappedTwice.findFragmentActivity())

        val appContext = ApplicationProvider.getApplicationContext<Application>()
        assertNull(appContext.findActivity())
        assertNull(appContext.findFragmentActivity())
    }

    @Test
    fun resolveMosqueSelection_handlesExpiredTempAndEmptyCandidatesGracefully() {
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val result = resolveMosqueSelection(
            state = SelectionState(
                mode = LocationMode.AUTOMATIC,
                temporaryMosqueId = "missing_mosque",
                temporaryExpiresAt = now.minusSeconds(60)
            ),
            candidates = emptyList(),
            now = now
        )
        assertEquals(MosqueSelection.UseCalculatedFallback, result)
    }

    @Test
    fun geofenceManagerAndAppLockManager_doNotThrowInApplicationContext() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val geofenceResult: Result<Int> = runBlocking {
            GeofenceManager(appContext).sync(emptyList(), hasBackgroundPermission = false)
        }
        assertTrue(geofenceResult.isFailure)

        // Ensure lock availability check safely completes across devices/environments.
        AppLockManager.checkAvailability(appContext)
    }

    @Test
    fun heroAndTodayHeader_renderCleanlyAcrossAccentPresets() {
        val snapshot = QuranSnapshot(
            todayDateKey = LocalDate.of(2026, 6, 15),
            target = 4,
            completedToday = 2,
            remainingToday = 2,
            backlog = 0,
            surplusCredit = 0,
            streak = 5L,
            totalCompleted = 120,
            completionPercent = 21,
            resetExplanation = "Resets at Fajr",
            recentDays = emptyList()
        )
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, accentPreset = AccentPreset.SAPPHIRE) {
                GlassBackground {
                    Column {
                        TodayHeader(
                            state = AppUiState(settings = AppSettings()),
                            today = null,
                            showFridayHighlight = false,
                            onOpenQuickSwitch = {},
                            onOpenSoundSheet = {},
                            onOpenFiqhGuide = {},
                            onCycleTheme = {},
                            onOpenHijri = {},
                            onShareTimetable = {},
                            onOpenMonthlyTimetable = {},
                            onToggleFastingMode = {}
                        )
                        NextPrayerHero(
                            state = AppUiState(),
                            today = null,
                            clockTickFlow = null,
                            onOpenMosques = {}
                        )
                        QuranHeroRingCard(
                            snapshot = snapshot,
                            hapticsEnabled = false,
                            onQuickAdd = {},
                            onUndoLast = {},
                            onOpenCustomAdd = {},
                            onOpenKhatamCalculator = {},
                            onOpenCorrectTotal = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("today_theme_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("today_mosque_card").assertIsDisplayed()
        composeRule.onNodeWithTag("next_prayer_hero").assertIsDisplayed()
        composeRule.onNodeWithText("DAILY TILAWAT").assertIsDisplayed()
        composeRule.onNodeWithText("5 day streak").assertIsDisplayed()
    }

    @Config(sdk = [36], qualifiers = "ar")
    @Test
    fun newHeroAndTilawatStrings_resolveInArabic() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("الصلاة القادمة", context.getString(R.string.hero_next_prayer))
        assertEquals("التلاوة اليومية", context.getString(R.string.quran_daily_tilawat))
        assertEquals("سلسلة ٧ يوم", context.getString(R.string.quran_day_streak, 7))
        assertEquals("اليوم", context.getString(R.string.today_header_title))
        assertEquals("الجمعة", context.getString(R.string.today_jumuah_title))
    }

    @Config(sdk = [36], qualifiers = "ur")
    @Test
    fun newHeroAndTilawatStrings_resolveInUrdu() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("اگلی نماز", context.getString(R.string.hero_next_prayer))
        assertEquals("روزانہ تلاوت", context.getString(R.string.quran_daily_tilawat))
        assertEquals("7 دن کا تسلسل", context.getString(R.string.quran_day_streak, 7))
        assertEquals("آج", context.getString(R.string.today_header_title))
        assertEquals("جمعہ", context.getString(R.string.today_jumuah_title))
    }

    @Test
    fun wallClockAndIcsExport_produceAsciiUnderArabicLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            assertEquals("05:09", WallClock.format(LocalTime.of(5, 9)))

            val day = MonthlyTimetableDay(
                date = LocalDate.of(2026, 6, 19), // Friday
                hijriLabel = "4 Muharram 1448 AH",
                isFriday = true,
                resolved = emptyMap(),
                sunrise = null,
                jumuahLabel = "1:30 PM",
                usedCalculatedOnly = false
            )
            val ics = IcsCalendarExporter.formatIcs(
                days = listOf(day),
                placeTitle = "Masjid Test",
                zone = ZoneId.of("UTC"),
                use24Hour = true,
                scope = IcsCalendarScope.JUMUAH_ONLY,
                stampInstant = Instant.parse("2026-06-15T10:00:00Z")
            )
            assertTrue(ics.contains("BEGIN:VEVENT"))
            assertTrue(ics.contains("DTSTART:20260619T133000Z"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun mathAndSensors_guardAgainstNaNInfinityAndOutOfRange() {
        assertEquals(0, Double.NaN.safeRoundToInt())
        assertEquals(0, Float.POSITIVE_INFINITY.safeRoundToInt())

        assertFalse(GeoMath.isValidLatitude(Double.NaN))
        assertFalse(GeoMath.isValidLongitude(Double.POSITIVE_INFINITY))
        assertEquals(0.0, GeoMath.distanceMeters(Double.NaN, 0.0, 21.4, 39.8), 0.001)
        assertTrue(GeoMath.distanceMeters(24.86, 67.01, -24.86, -112.99).isFinite())

        assertEquals(0.0, QiblaCalculator.distanceToKaabaKm(Double.NaN, 39.8), 0.001)
        assertEquals("N", QiblaCalculator.cardinalDirection(Double.NaN))
        assertEquals(0.0, QiblaCalculator.angularDifference(Double.NaN, 120.0), 0.001)

        val celestial = CelestialBearingCalculator.snapshot(Double.NaN, Double.POSITIVE_INFINITY, Double.NaN)
        assertTrue(celestial.sun.directionalCue.isNotBlank())
        assertTrue(celestial.moon.horizonLabel.isNotBlank())

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val compass = CompassSensorManager(appContext)
        compass.updateLocation(Double.NaN, Double.NaN, Double.NaN)
        compass.onSensorChanged(null)
        assertTrue(compass.headingDegrees.value.isFinite())

        val evaluator = LocationConfidenceEvaluator()
        val eval = evaluator.evaluate(
            fix = LocationFix(Double.NaN, 67.0, 10f, 1_000L),
            places = emptyList(),
            mosques = emptyList(),
            settings = AppSettings(),
            nowMillis = 2_000L,
            currentAcceptedMosqueId = null
        )
        assertFalse(eval.usable)
        assertTrue(eval.accuracyRejected)
    }

    @Test
    fun hijriDateProvider_handlesExtremeMonthOffsetsWithoutCrashing() {
        val provider = HijriDateProvider()
        val settings = HijriSettings()
        val farFuture = provider.monthGrid(
            monthOffset = 10_000,
            today = LocalDate.of(2026, 6, 15),
            settings = settings,
            maghribPassed = false
        )
        val farPast = provider.monthGrid(
            monthOffset = -10_000,
            today = LocalDate.of(2026, 6, 15),
            settings = settings,
            maghribPassed = false
        )
        assertNotNull(farFuture.days)
        assertNotNull(farPast.days)
        assertTrue(farFuture.days.isNotEmpty())
        assertTrue(farPast.days.isNotEmpty())
    }

    @Config(sdk = [36])
    @Test
    fun locationRepository_backgroundPermissionCheckWorksSafely() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = shadowOf(app)
        val repo = LocationRepository(app)

        shadowApp.denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION
        )
        assertFalse(repo.hasForegroundLocationPermission())
        assertFalse(repo.hasBackgroundLocationPermission())

        shadowApp.grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        assertTrue(repo.hasForegroundLocationPermission())
        assertFalse(repo.hasBackgroundLocationPermission())

        shadowApp.grantPermissions(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        assertTrue(repo.hasBackgroundLocationPermission())
    }

    @Test
    fun turkishLocale_doesNotBreakThemeSearchOrCityCatalog() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals(ThemeMode.AUTO_SOLAR, ThemeMode.fromPref("AUTO_SOLAR"))
            assertEquals(ThemeMode.LIGHT, ThemeMode.fromPref("LIGHT"))

            val istanbulHits = OfflineCityCatalog.search("ISTANBUL")
            assertTrue(istanbulHits.any { it.id == "istanbul" })

            val islamabadHits = OfflineCityCatalog.search("islam")
            assertTrue(islamabadHits.any { it.id == "islamabad" })

            val searchHits = UniversalSearchEngine.search("HIJRI")
            assertTrue(searchHits.any { it.id == "tool_hijri" })
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun exportersAndAudioPlayerAndRoutes_handleEdgeCasesSafely() {
        val colors = resolveAppColors(isDark = false, isAmoled = false)
        val longNameMosque = MosqueProfile(
            id = "m/1?x=2",
            name = "Masjid Al-Noor Very Long Community Center Name That Could Overflow Margins",
            timezoneId = "UTC"
        )
        val today = TodayContext(
            today = LocalDate.of(2026, 6, 15),
            zone = ZoneId.of("UTC"),
            mosque = longNameMosque,
            place = null,
            resolved = emptyMap(),
            sunrise = null,
            timetable = null,
            next = null,
            currentPrayer = PrayerName.FAJR,
            nextResolved = null,
            usedCalculatedOnly = false,
            travelMode = false,
            coordinateSource = "Manual",
            calculationLabel = "MWL",
            occurrences = emptyList(),
            scheduleRevision = 1L
        )
        val rows = PrayerName.obligatories.map { prayer ->
            PrayerRowUi(
                prayer = prayer,
                name = prayer.title,
                arabicName = prayer.arabicTitle,
                icon = Icons.Filled.Schedule,
                adhanFormatted = "05:00",
                iqamahFormatted = "05:15",
                state = if (prayer == PrayerName.FAJR) PrayerRowState.CURRENT else PrayerRowState.UPCOMING
            )
        }
        val bitmap = TimetableCardSharer.renderBitmap(
            colors = colors,
            today = today,
            prayerRows = rows,
            hijriFormatted = "29 Dhu al-Hijjah 1447 AH",
            sunriseLabel = "05:45"
        )
        assertEquals(1080, bitmap.width)
        assertEquals(1380, bitmap.height)
        bitmap.recycle()

        val tallBitmap = TimetableCardSharer.renderBitmap(
            colors = colors,
            today = today,
            prayerRows = rows + rows.take(2),
            hijriFormatted = "29 Dhu al-Hijjah 1447 AH",
            sunriseLabel = "05:45"
        )
        assertTrue(tallBitmap.height > 1380)
        tallBitmap.recycle()

        val pages = MonthlyTimetablePdfExporter.preparePages(
            days = listOf(
                MonthlyTimetableDay(
                    date = LocalDate.of(2026, 6, 15),
                    hijriLabel = "29 Dhu al-Hijjah 1447",
                    isFriday = false,
                    resolved = emptyMap(),
                    sunrise = null,
                    jumuahLabel = null,
                    usedCalculatedOnly = true
                )
            ),
            mosqueTitle = longNameMosque.name,
            zone = ZoneId.of("UTC"),
            use24Hour = true
        )
        assertEquals(1, pages.size)
        assertEquals(longNameMosque.name, pages.first().title)

        val route = DetailRoutes.mosqueEditor(longNameMosque.id)
        assertTrue(route.contains("mosqueId=m%2F1%3Fx%3D2"))

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val player = ReminderAudioPlayer(appContext)
        assertFalse(player.playCustomAudio(null))
        player.speak("")
        player.playShortTone()
        player.stop()
    }

    @Test
    fun compassLifecycleAndNotifierAndFirestoreSignedOut_remainCrashSafe() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val compass = CompassSensorManager(appContext)
        compass.start()
        compass.start()
        compass.onAccuracyChanged(null, SensorManager.SENSOR_STATUS_ACCURACY_LOW)
        assertEquals(CompassAccuracy.UNAVAILABLE, compass.accuracy.value)
        compass.stop()
        compass.stop()

        val notifier = OngoingCountdownNotifier(appContext)
        notifier.sync(today = null, settings = AppSettings(ongoingCountdownEnabled = true))
        notifier.cancel()

        val authRepo = GoogleAuthRepository(appContext)
        val syncRepo = FirestoreSyncRepository(
            context = appContext,
            database = NamazDatabase.get(appContext),
            settingsRepository = SettingsRepository(appContext),
            authRepository = authRepo
        )
        runBlocking {
            assertTrue(syncRepo.syncNow().isFailure)
            assertTrue(syncRepo.deleteAllCloudData().isFailure)
        }
    }

    @Test
    fun settingsRepository_atomicUpdateAndValidationHandleMalformedPayload() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(appContext)
        assertTrue(repo.validateEncoded("not-json").isFailure)
        assertTrue(repo.validateEncoded("{\"version\":999}").isFailure)
        runBlocking {
            val updated = repo.update { it.copy(tasbihCount = 7) }
            assertEquals(7, updated.tasbihCount)
            assertEquals(7, repo.current().tasbihCount)
        }
    }

    @Test
    fun narrowGlassBottomBarAndReducedMotionBreathingIcon_renderWithoutArithmeticCrash() {
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                CompositionLocalProvider(LocalMotion provides Motion(reduced = true)) {
                    GlassBackground {
                        Column {
                            Box(modifier = Modifier.width(0.dp)) {
                                GlassBottomBar(
                                    destinations = AppDestination.entries,
                                    current = AppDestination.TODAY,
                                    attentionDestinations = setOf(AppDestination.MORE),
                                    onSelect = {}
                                )
                            }
                            Box(modifier = Modifier.width(180.dp)) {
                                GlassBottomBar(
                                    destinations = AppDestination.entries,
                                    current = AppDestination.QIBLA,
                                    attentionDestinations = emptySet(),
                                    onSelect = {}
                                )
                            }
                            BreathingIcon(icon = Icons.Filled.Schedule)
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }
}
