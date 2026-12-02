package com.example

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.GlassBackground
import com.example.core.design.ThemeMode
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.SettingsJsonCodec
import com.example.data.repository.SettingsJsonParser
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.QuranStructureData
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.domain.model.ZakatSnapshot
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.QuranRukuFilter
import com.example.ui.screens.QuranScrollHelper
import com.example.ui.screens.ZakatScreen
import com.example.ui.toDevotionalDetailSliceKey
import com.example.ui.toPrayerSettingsSliceKey
import com.example.ui.toSearchOnboardingSliceKey
import com.example.ui.toSystemDetailSliceKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase10LocalizationPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun detailSliceKeys_ignoreClockTicksAndMutateIndependently() {
        val base = AppUiState(loading = false, nowMillis = 1_000L, countdownMillis = 5_000L)
        val ticked = base.copy(nowMillis = 99_000L, countdownMillis = 1_000L, message = "Tick")

        assertEquals(base.toPrayerSettingsSliceKey(), ticked.toPrayerSettingsSliceKey())
        assertEquals(base.toSystemDetailSliceKey(), ticked.toSystemDetailSliceKey())
        assertEquals(base.toDevotionalDetailSliceKey(), ticked.toDevotionalDetailSliceKey())
        assertEquals(base.toSearchOnboardingSliceKey(), ticked.toSearchOnboardingSliceKey())

        val withTasbih = base.copy(settings = base.settings.copy(tasbihCount = 33))
        assertNotEquals(base.toDevotionalDetailSliceKey(), withTasbih.toDevotionalDetailSliceKey())
        assertEquals(base.toPrayerSettingsSliceKey(), withTasbih.toPrayerSettingsSliceKey())
        assertEquals(base.toSystemDetailSliceKey(), withTasbih.toSystemDetailSliceKey())
    }

    @Test
    fun duplicateMosque_clonesProfileSchedulesBlankSlotsAndReminderPrefs(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NamazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MosqueRepository(db)
            val sourceId = "src-mosque-1"
            val schedId = "src-sched-1"
            repo.upsertMosque(
                MosqueProfile(
                    id = sourceId,
                    name = "Al-Noor Masjid",
                    addressLabel = "Main Street",
                    timezoneId = "Asia/Karachi",
                    isArchived = true
                )
            )
            repo.saveSchedule(
                mosqueId = sourceId,
                schedule = MosqueSchedule(
                    id = schedId,
                    mosqueId = sourceId,
                    kind = ScheduleKind.FIXED,
                    label = "Regular Timetable"
                ),
                entries = listOf(
                    ScheduleEntry(scheduleId = schedId, prayer = PrayerName.FAJR, adhan = "05:00", iqamah = null),
                    ScheduleEntry(scheduleId = schedId, prayer = PrayerName.MAGHRIB, adhan = "18:10", iqamah = "18:15")
                ),
                confirmIqamahBeforeAdhan = false
            ).getOrThrow()
            repo.saveReminderPreferences(
                listOf(
                    ReminderPreference(
                        mosqueId = sourceId,
                        prayer = PrayerName.FAJR,
                        preAdhanMinutes = 15,
                        iqamahEnabled = false
                    )
                )
            )

            val clonedId = repo.duplicateMosque(sourceId).getOrThrow()
            assertNotEquals(sourceId, clonedId)

            val snap = repo.snapshot()
            val cloned = snap.mosque(clonedId)
            assertNotNull(cloned)
            assertEquals("Al-Noor Masjid (Copy)", cloned!!.name)
            assertEquals(false, cloned.isArchived)
            assertEquals(1L, cloned.scheduleRevision)

            val clonedSchedules = snap.schedulesFor(clonedId)
            assertEquals(1, clonedSchedules.size)
            assertNotEquals(schedId, clonedSchedules.first().id)

            val clonedEntries = snap.entriesFor(clonedSchedules.first().id)
            val clonedFajr = clonedEntries.first { it.prayer == PrayerName.FAJR }
            assertEquals("05:00", clonedFajr.adhan)
            assertNull(clonedFajr.iqamah)

            val clonedPrefs = snap.reminderPreferences.filter { it.mosqueId == clonedId }
            assertEquals(1, clonedPrefs.size)
            assertEquals(15, clonedPrefs.first().preAdhanMinutes)
            assertEquals(false, clonedPrefs.first().iqamahEnabled)

            // Source remains untouched
            assertEquals("Al-Noor Masjid", snap.mosque(sourceId)?.name)
            assertEquals(true, snap.mosque(sourceId)?.isArchived)
        } finally {
            db.close()
        }
    }

    @Test
    fun quranScrollHelper_computesCompactAndTabletIndicesAccurately() {
        val juz1Surahs = QuranStructureData.surahsForJuz(1)
        assertTrue(juz1Surahs.size >= 2)

        val secondSurah = juz1Surahs[1]
        assertEquals(QuranScrollHelper.COMPACT_HEADER_COUNT + 1, QuranScrollHelper.computeTargetIndex(true, juz1Surahs, secondSurah.number))
        assertEquals(QuranScrollHelper.TABLET_HEADER_COUNT + 1, QuranScrollHelper.computeTargetIndex(false, juz1Surahs, secondSurah.number))
        assertNull(QuranScrollHelper.computeTargetIndex(true, juz1Surahs, 114))

        val filtered = QuranScrollHelper.computeVisibleSurahs(
            selectedJuzNumber = 1,
            surahQuery = "Ya-Sin",
            activeFilter = QuranRukuFilter.ALL,
            bookmarkedKeys = emptySet(),
            rukuNotes = emptyMap()
        )
        assertTrue(filtered.any { it.number == 36 })
    }

    @Test
    fun zakatCurrencyConfig_persistsAndFormatsInUiAndSnapshotQuickActionAppliesStandard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        runBlocking {
            repo.setZakatConfig(
                nisabStandard = "SILVER",
                goldPricePerGram = "85",
                silverPricePerGram = "1.1",
                fidyahMealCost = "5",
                currencyCode = "  pkr  "
            )
            assertEquals("PKR", repo.current().zakatCurrencyCode)
        }

        val roundTripped = SettingsJsonParser.parse(
            SettingsJsonCodec.toJson(AppSettings(zakatCurrencyCode = "AED")).toString()
        )
        assertEquals("AED", roundTripped.zakatCurrencyCode)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        val snap = ZakatSnapshot(
            id = "z-p10",
            label = "1447 AH",
            hijriYear = "1447 AH",
            gregorianDate = "2026-03-01",
            nisabStandard = "SILVER",
            nisabThresholdAmount = 612.36,
            totalAssets = 10_000.0,
            totalLiabilities = 0.0,
            netZakatableWealth = 10_000.0,
            zakatDue = 250.0,
            aboveNisab = true,
            savedAtMillis = 5_000L
        )

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    ZakatScreen(
                        state = AppUiState(
                            loading = false,
                            settings = AppSettings(zakatNisabStandard = "GOLD", zakatCurrencyCode = "PKR"),
                            zakatSnapshots = listOf(snap)
                        ),
                        viewModel = vm,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("PKR 0.00", substring = true)[0].assertIsDisplayed()
        composeRule.onNodeWithTag("zakat_list")
            .performScrollToNode(hasTestTag("zakat_snapshot_row_z-p10"))
        composeRule.onAllNodesWithText("PKR 250.00", substring = true)[0].assertIsDisplayed()
        composeRule.onNodeWithTag("zakat_list")
            .performScrollToNode(hasTestTag("zakat_apply_latest_snapshot_button"))
        composeRule.onNodeWithTag("zakat_apply_latest_snapshot_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_list")
            .performScrollToNode(hasTestTag("zakat_summary_card"))
        composeRule.onAllNodesWithText("612.36g Silver", substring = true)[0].assertIsDisplayed()
    }

    @Test
    fun localizedStrings_haveKeyParityAndResolveInArabicAndUrdu() {
        val baseDir = listOf(File("app/src/main/res"), File("src/main/res")).first { it.exists() }
        val keyRegex = Regex("""name="([^"]+)"""")
        fun keysIn(folder: String): Set<String> =
            keyRegex.findAll(File(baseDir, "$folder/strings.xml").readText())
                .map { it.groupValues[1] }
                .toSet()

        val enKeys = keysIn("values")
        val arKeys = keysIn("values-ar")
        val urKeys = keysIn("values-ur")
        assertEquals("Missing Arabic keys: ${enKeys - arKeys}", enKeys, arKeys)
        assertEquals("Missing Urdu keys: ${enKeys - urKeys}", enKeys, urKeys)

        val baseCtx = ApplicationProvider.getApplicationContext<Context>()
        val arCtx = baseCtx.createConfigurationContext(Configuration(baseCtx.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ar"))
        })
        val urCtx = baseCtx.createConfigurationContext(Configuration(baseCtx.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ur"))
        })
        assertNotEquals(baseCtx.getString(R.string.screen_privacy_title), arCtx.getString(R.string.screen_privacy_title))
        assertNotEquals(baseCtx.getString(R.string.screen_privacy_title), urCtx.getString(R.string.screen_privacy_title))
        assertEquals("نسخ", arCtx.getString(R.string.mosque_action_clone))
        assertEquals("نقل بنائیں", urCtx.getString(R.string.mosque_action_clone))
    }
}
