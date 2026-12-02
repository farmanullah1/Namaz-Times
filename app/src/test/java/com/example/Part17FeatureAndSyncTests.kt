package com.example

import android.app.Application
import android.content.Context
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AnimationSetting
import com.example.core.design.AppTheme
import com.example.core.design.ThemeMode
import com.example.data.cloud.FirestoreSyncModels
import com.example.data.local.Mappers.toDomain
import com.example.data.local.Mappers.toEntity
import com.example.data.repository.BackupCrypto
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.CalculationPreset
import com.example.domain.model.MosqueProfile
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.QasrAdvisor
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SavedPlace
import com.example.domain.model.ZakatCalculator
import com.example.domain.model.ZakatInput
import com.example.domain.model.ZakatNisabStandard
import com.example.domain.model.ZakatSnapshot
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.ZakatSnapshotHistoryCard
import com.example.ui.today.TodayQasrCard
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
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h1280dp")
class Part17FeatureAndSyncTests {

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
    fun backupCrypto_encryptDecryptRoundTrip_andRejectsShortOrWrongPassphrase() {
        val sampleJson = """{"formatVersion":3,"places":[{"id":"p1","name":"Home"}],"zakatSnapshots":[]}"""
        assertFalse(BackupCrypto.isEncryptedEnvelope(sampleJson))

        val tooShort = BackupCrypto.encrypt(sampleJson, "123")
        assertTrue(tooShort.isFailure)

        val encrypted = BackupCrypto.encrypt(sampleJson, "Sabr-2026-Key").getOrThrow()
        assertTrue(BackupCrypto.isEncryptedEnvelope(encrypted))

        val decrypted = BackupCrypto.decrypt(encrypted, "Sabr-2026-Key").getOrThrow()
        assertEquals(sampleJson, decrypted)

        val wrongPass = BackupCrypto.decrypt(encrypted, "WrongPassphrase")
        assertTrue(wrongPass.isFailure)
    }

    @Test
    fun qasrAdvisor_evaluatesHomeDistanceThreshold_andManualTravelOverride() {
        val home = SavedPlace(
            id = "home-1",
            displayName = "Karachi Home",
            latitude = 24.8607,
            longitude = 67.0011,
            timezoneId = "Asia/Karachi",
            mosqueProfileId = null,
            isPriorityLocation = true
        )
        val nearby = SavedPlace(
            id = "office-1",
            displayName = "Clifton Office",
            latitude = 24.8138,
            longitude = 67.0299,
            timezoneId = "Asia/Karachi",
            mosqueProfileId = null
        )
        val distant = SavedPlace(
            id = "hyd-1",
            displayName = "Hyderabad Stay",
            latitude = 25.3960,
            longitude = 68.3578,
            timezoneId = "Asia/Karachi",
            mosqueProfileId = null
        )

        val settings = AppSettings(
            homePlaceId = home.id,
            qasrThresholdKm = 77.7,
            manualTravelMode = false
        )

        val atOffice = QasrAdvisor.evaluate(
            settings = settings,
            places = listOf(home, nearby, distant),
            activePlace = nearby,
            activeMosque = null
        )
        assertFalse(atOffice.isTraveling)
        assertNotNull(atOffice.distanceKm)
        assertTrue((atOffice.distanceKm ?: 999.0) < 77.7)

        val awayInHyderabad = QasrAdvisor.evaluate(
            settings = settings,
            places = listOf(home, nearby, distant),
            activePlace = distant,
            activeMosque = null
        )
        assertTrue(awayInHyderabad.isTraveling)
        assertFalse(awayInHyderabad.isManualOverride)
        assertTrue((awayInHyderabad.distanceKm ?: 0.0) >= 77.7)

        val manualOverride = QasrAdvisor.evaluate(
            settings = settings.copy(manualTravelMode = true),
            places = listOf(home, nearby),
            activePlace = nearby,
            activeMosque = null
        )
        assertTrue(manualOverride.isTraveling)
        assertTrue(manualOverride.isManualOverride)
    }

    @Test
    fun offlineCityCatalog_suggestsExpectedRegionalCalculationMethods() {
        val makkah = OfflineCityCatalog.cities.first { it.id == "makkah" }
        val karachi = OfflineCityCatalog.cities.first { it.id == "karachi" }
        val cairo = OfflineCityCatalog.cities.first { it.id == "cairo" }
        val newYork = OfflineCityCatalog.cities.first { it.id == "newyork" }
        val london = OfflineCityCatalog.cities.first { it.id == "london" }

        assertEquals(CalculationPreset.UMM_AL_QURA, OfflineCityCatalog.suggestedCalculationFor(makkah).preset)
        assertEquals(CalculationPreset.KARACHI, OfflineCityCatalog.suggestedCalculationFor(karachi).preset)
        assertEquals(CalculationPreset.EGYPTIAN, OfflineCityCatalog.suggestedCalculationFor(cairo).preset)
        assertEquals(CalculationPreset.MOONSIGHTING_COMMITTEE, OfflineCityCatalog.suggestedCalculationFor(newYork).preset)
        assertEquals(CalculationPreset.MUSLIM_WORLD_LEAGUE, OfflineCityCatalog.suggestedCalculationFor(london).preset)
    }

    @Test
    fun zakatSnapshotMapper_roundTripsEntityAndDomainModels() {
        val snap = ZakatSnapshot(
            id = "z-2026",
            label = "Ramadan 1447 Zakat",
            hijriYear = "1447 AH",
            gregorianDate = "2026-03-15",
            nisabStandard = "SILVER",
            nisabThresholdAmount = 1200.0,
            totalAssets = 15000.0,
            totalLiabilities = 2000.0,
            netZakatableWealth = 13000.0,
            zakatDue = 325.0,
            aboveNisab = true,
            note = "Paid in full",
            savedAtMillis = 1_773_532_800_000L
        )
        val restored = snap.toEntity().toDomain()
        assertEquals(snap, restored)
    }

    @Test
    fun firestoreSyncModels_sanitizeIds_andExcludeNullsOrIdFieldsFromWrittenMaps() {
        val idPattern = Regex("^[a-zA-Z0-9_\\-]+$")
        val sanitizedColon = FirestoreSyncModels.sanitizeDocId("Al-Baqarah:12")
        val sanitizedLong = FirestoreSyncModels.sanitizeDocId("x".repeat(200) + "/weird:chars")
        assertTrue(idPattern.matches(sanitizedColon))
        assertTrue(sanitizedColon.length <= 128)
        assertTrue(idPattern.matches(sanitizedLong))
        assertTrue(sanitizedLong.length <= 128)

        val settingsMap = FirestoreSyncModels.settingsCreateMap(
            userId = "user-123",
            settings = AppSettings(homePlaceId = "home-1", snoozeMinutes = 15, qasrThresholdKm = 80.0, manualTravelMode = true)
        )
        assertFalse(settingsMap.containsKey("id"))
        assertEquals("user-123", settingsMap["userId"])
        assertEquals(15, settingsMap["snoozeMinutes"])

        val mosqueMap = FirestoreSyncModels.mosqueMap(
            userId = "user-123",
            mosque = MosqueProfile(id = "m-1", name = "Masjid Al-Noor", timezoneId = "UTC"),
            isCreate = true,
            existing = null
        )
        assertFalse(mosqueMap.containsKey("id"))
        assertFalse(mosqueMap.containsKey("latitude"))

        val zakatSnap = ZakatSnapshot(
            id = "z-1",
            label = "1447 Annual",
            hijriYear = "1447 AH",
            gregorianDate = "2026-05-01",
            nisabStandard = "GOLD",
            nisabThresholdAmount = 7000.0,
            totalAssets = 12000.0,
            totalLiabilities = 1000.0,
            netZakatableWealth = 11000.0,
            zakatDue = 275.0,
            aboveNisab = true,
            note = "",
            savedAtMillis = 123456L
        )
        val zakatMap = FirestoreSyncModels.zakatSnapshotMap("user-123", zakatSnap.toEntity(), isCreate = true)
        assertFalse(zakatMap.containsKey("id"))
        assertEquals("user-123", zakatMap["userId"])
        assertEquals(275.0, zakatMap["zakatDue"])
    }

    @Test
    fun settingsRepository_roundTripsSnoozeAndTravelQasrPreferences() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        repo.setSnoozeMinutes(20)
        repo.setTravelQasrConfig(homePlaceId = "home-abc", thresholdKm = 88.5, manualTravelMode = true)
        val encoded = repo.encode(repo.current())

        repo.setSnoozeMinutes(5)
        repo.setTravelQasrConfig(homePlaceId = null, thresholdKm = 77.7, manualTravelMode = false)

        assertTrue(repo.applyEncoded(encoded))
        val restored = repo.current()
        assertEquals(20, restored.snoozeMinutes)
        assertEquals("home-abc", restored.homePlaceId)
        assertEquals(88.5, restored.qasrThresholdKm, 0.01)
        assertTrue(restored.manualTravelMode)
    }

    @Test
    fun todayQasrCard_rendersAdvisoryAndTriggersManageCallback() {
        var clicked = false
        val status = QasrAdvisor.evaluate(
            settings = AppSettings(manualTravelMode = true),
            places = emptyList(),
            activePlace = null,
            activeMosque = null
        )
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                TodayQasrCard(status = status, onOpenPlaces = { clicked = true })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_qasr_advisory_card").assertIsDisplayed()
        composeRule.onNodeWithTag("today_qasr_manage_button").performClick()
        composeRule.waitForIdle()
        assertTrue(clicked)
    }

    @Test
    fun zakatSnapshotHistoryCard_displaysSavedSnapshotsAndSaveButton() {
        val breakdown = ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = 10000.0,
                goldPricePerGram = 80.0,
                nisabStandard = ZakatNisabStandard.GOLD
            )
        )
        val snapshot = ZakatSnapshot(
            id = "snap-1",
            label = "Ramadan 1447",
            hijriYear = "1447 AH",
            gregorianDate = "2026-03-20",
            nisabStandard = "GOLD",
            nisabThresholdAmount = breakdown.nisabThreshold,
            totalAssets = breakdown.grossWealth,
            totalLiabilities = 0.0,
            netZakatableWealth = breakdown.netWealth,
            zakatDue = breakdown.zakatDue,
            aboveNisab = true,
            note = "Verified"
        )
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                ZakatSnapshotHistoryCard(
                    snapshots = listOf(snapshot),
                    breakdown = breakdown,
                    standard = ZakatNisabStandard.GOLD,
                    currentHijriYear = "1447 AH",
                    gregorianDate = LocalDate.of(2026, 3, 20),
                    onSaveSnapshot = {},
                    onDeleteSnapshot = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_snapshot_history_card").assertIsDisplayed()
        composeRule.onNodeWithTag("zakat_save_snapshot_button").assertIsDisplayed()
        composeRule.onNodeWithText("Ramadan 1447").assertIsDisplayed()
    }

    @Test
    fun notificationSettingsScreen_displaysCustomSnoozeDurationCard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                NotificationSettingsScreen(
                    state = AppUiState(loading = false, settings = AppSettings(snoozeMinutes = 15)),
                    viewModel = viewModel,
                    permissions = noopPermissions(),
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("snooze_duration_card"))
        composeRule.onNodeWithTag("snooze_duration_card").assertIsDisplayed()
        composeRule.onNodeWithTag("snooze_chip_15").assertIsDisplayed()
    }

    @Test
    fun quranStructureData_classifiesMadaniAndMakkiSurahsAccurately() {
        val surahs = QuranStructureData.surahs
        assertEquals(114, surahs.size)
        val madani = surahs.filter { it.isMadani }
        val makki = surahs.filter { !it.isMadani }
        assertEquals(28, madani.size)
        assertEquals(86, makki.size)

        assertTrue(surahs.first { it.number == 2 }.isMadani)   // Al-Baqarah
        assertTrue(surahs.first { it.number == 110 }.isMadani) // An-Nasr
        assertFalse(surahs.first { it.number == 1 }.isMadani)  // Al-Fatihah
        assertFalse(surahs.first { it.number == 112 }.isMadani) // Al-Ikhlas
    }

    @Test
    fun zakatSnapshotHistoryCard_showsNisabThresholdAndYoyDeltasForMultipleSnapshots() {
        val breakdown = ZakatCalculator.calculateZakat(
            ZakatInput(
                cash = 12000.0,
                goldPricePerGram = 80.0,
                nisabStandard = ZakatNisabStandard.GOLD
            )
        )
        val older = ZakatSnapshot(
            id = "snap-1446",
            label = "Ramadan 1446",
            hijriYear = "1446 AH",
            gregorianDate = "2025-03-20",
            nisabStandard = "GOLD",
            nisabThresholdAmount = 6800.0,
            totalAssets = 10000.0,
            totalLiabilities = 0.0,
            netZakatableWealth = 10000.0,
            zakatDue = 250.0,
            aboveNisab = true,
            note = "",
            savedAtMillis = 1_000_000L
        )
        val newer = ZakatSnapshot(
            id = "snap-1447",
            label = "Ramadan 1447",
            hijriYear = "1447 AH",
            gregorianDate = "2026-03-10",
            nisabStandard = "GOLD",
            nisabThresholdAmount = 7000.0,
            totalAssets = 12000.0,
            totalLiabilities = 0.0,
            netZakatableWealth = 12000.0,
            zakatDue = 300.0,
            aboveNisab = true,
            note = "",
            savedAtMillis = 2_000_000L
        )
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                ZakatSnapshotHistoryCard(
                    snapshots = listOf(older, newer),
                    breakdown = breakdown,
                    standard = ZakatNisabStandard.GOLD,
                    currentHijriYear = "1447 AH",
                    gregorianDate = LocalDate.of(2026, 3, 10),
                    onSaveSnapshot = {},
                    onDeleteSnapshot = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_snapshot_yoy_snap-1447").assertIsDisplayed()
        composeRule.onNodeWithText("+2,000.00").assertIsDisplayed()
        composeRule.onNodeWithText("+50.00").assertIsDisplayed()
        composeRule.onNodeWithText("GOLD · 7,000").assertIsDisplayed()
    }

    @Test
    fun quranScreen_filtersMakkiAndMadaniSurahsAndUpdatesLiveCount() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = AppViewModel(app)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                QuranScreen(
                    state = AppUiState(loading = false, settings = AppSettings()),
                    viewModel = viewModel,
                    widthSizeClass = WindowWidthSizeClass.Compact
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("quran_filter_madani"))
        composeRule.onNodeWithTag("quran_filter_madani").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quran_surah_count_label").assertTextEquals("28 Surahs")
        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasText("2. Al-Baqarah"))
        composeRule.onNodeWithText("2. Al-Baqarah").assertIsDisplayed()
        composeRule.onNodeWithText("1. Al-Fatihah").assertDoesNotExist()

        composeRule.onNode(hasVerticalScroll()).performScrollToNode(hasTestTag("quran_filter_makki"))
        composeRule.onNodeWithTag("quran_filter_makki").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_surah_count_label").assertTextEquals("86 Surahs")
    }
}
