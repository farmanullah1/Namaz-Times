package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AnimationSetting
import com.example.core.design.AppTheme
import com.example.core.design.DarkAppColors
import com.example.core.design.ErrorBanner
import com.example.core.design.GlassDepthPreset
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.LightAppColors
import com.example.core.design.ThemeMode
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AdhkarCategory
import com.example.domain.model.AppSettings
import com.example.domain.model.AsmaUlHusnaCatalog
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.DevotionalCatalog
import com.example.domain.model.PrayerName
import com.example.domain.model.ResolvedPrayerTime
import com.example.domain.model.SolarSkyPhase
import com.example.domain.model.SunnahWindows
import com.example.domain.model.TasbihHapticMode
import com.example.domain.model.TimeSource
import com.example.domain.model.resolveSolarSkyPhase
import com.example.ui.AppUiState
import com.example.ui.UiErrorState
import com.example.ui.screens.TodayContent
import com.example.ui.today.PrayerRow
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h1280dp")
class DevotionalAndUiUpgradesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun instantAt(hour: Int, minute: Int, dayOffset: Long = 0): Instant =
        LocalDate.of(2026, 5, 8)
            .plusDays(dayOffset)
            .atTime(hour, minute)
            .toInstant(ZoneOffset.UTC)

    private fun sampleResolved(): Map<PrayerName, ResolvedPrayerTime> = mapOf(
        PrayerName.FAJR to ResolvedPrayerTime(
            prayer = PrayerName.FAJR,
            adhan = instantAt(4, 30),
            iqamah = instantAt(5, 0),
            adhanSource = TimeSource.CALCULATED,
            iqamahSource = TimeSource.MOSQUE_TIMETABLE
        ),
        PrayerName.DHUHR to ResolvedPrayerTime(
            prayer = PrayerName.DHUHR,
            adhan = instantAt(12, 30),
            iqamah = instantAt(13, 15),
            adhanSource = TimeSource.MOSQUE_TIMETABLE,
            iqamahSource = TimeSource.MOSQUE_TIMETABLE
        ),
        PrayerName.ASR to ResolvedPrayerTime(
            prayer = PrayerName.ASR,
            adhan = instantAt(16, 15),
            iqamah = instantAt(16, 45),
            adhanSource = TimeSource.CALCULATED,
            iqamahSource = TimeSource.MOSQUE_TIMETABLE
        ),
        PrayerName.MAGHRIB to ResolvedPrayerTime(
            prayer = PrayerName.MAGHRIB,
            adhan = instantAt(19, 30),
            iqamah = instantAt(19, 35),
            adhanSource = TimeSource.CALCULATED,
            iqamahSource = TimeSource.MOSQUE_TIMETABLE
        ),
        PrayerName.ISHA to ResolvedPrayerTime(
            prayer = PrayerName.ISHA,
            adhan = instantAt(21, 0),
            iqamah = instantAt(21, 30),
            adhanSource = TimeSource.CALCULATED,
            iqamahSource = TimeSource.MOSQUE_TIMETABLE
        )
    )

    private fun sampleRows() = listOf(
        PrayerRowUi(
            prayer = PrayerName.FAJR,
            name = "Fajr",
            arabicName = "الفجر",
            icon = Icons.Filled.WbTwilight,
            adhanFormatted = "04:30",
            iqamahFormatted = "05:00",
            state = PrayerRowState.PASSED,
            sourceLabel = "Calculated"
        ),
        PrayerRowUi(
            prayer = PrayerName.DHUHR,
            name = "Dhuhr",
            arabicName = "الظهر",
            icon = Icons.Filled.WbSunny,
            adhanFormatted = "12:30",
            iqamahFormatted = "13:15",
            state = PrayerRowState.CURRENT,
            sourceLabel = "Mosque timetable",
            isFridayJumuah = true
        ),
        PrayerRowUi(
            prayer = PrayerName.ASR,
            name = "Asr",
            arabicName = "العصر",
            icon = Icons.Filled.WbSunny,
            adhanFormatted = null,
            iqamahFormatted = null,
            state = PrayerRowState.UPCOMING,
            sourceLabel = null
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
    fun sunnahWindows_calculatesLastThirdTahajjudIshraqAndDuhaFromRealInstants() {
        val fajr = instantAt(4, 30)
        val sunrise = instantAt(6, 0)
        val dhuhr = instantAt(12, 30)
        val maghrib = instantAt(19, 30)
        val nextFajr = instantAt(4, 30, dayOffset = 1) // 9-hour night: 19:30 -> 04:30, last third starts at 01:30

        val eveningWindows = SunnahWindows.calculate(
            maghrib = maghrib,
            fajr = fajr,
            nextFajr = nextFajr,
            sunrise = sunrise,
            dhuhr = dhuhr,
            now = instantAt(20, 0)
        )
        assertTrue(eveningWindows.hasAnyWindow)
        assertEquals(instantAt(1, 30, dayOffset = 1), eveningWindows.tahajjudStart)
        assertEquals(nextFajr, eveningWindows.tahajjudEnd)
        assertEquals(sunrise.plusSeconds(15 * 60), eveningWindows.ishraqStart)
        assertEquals(sunrise.plusSeconds(35 * 60), eveningWindows.ishraqEnd)
        assertEquals(sunrise.plusSeconds(15 * 60), eveningWindows.duhaStart)
        assertEquals(dhuhr.minusSeconds(10 * 60), eveningWindows.duhaEnd)

        val emptyWindows = SunnahWindows.calculate(
            maghrib = null,
            fajr = null,
            nextFajr = null,
            sunrise = null,
            dhuhr = null,
            now = instantAt(10, 0)
        )
        assertFalse(emptyWindows.hasAnyWindow)
        assertNull(emptyWindows.tahajjudStart)
        assertNull(emptyWindows.duhaEnd)
    }

    @Test
    fun resolveSolarSkyPhase_transitionsAcrossAllSevenPrayerWindows() {
        val resolved = sampleResolved()
        val sunrise = instantAt(6, 0)

        assertEquals(SolarSkyPhase.NIGHT, resolveSolarSkyPhase(resolved, sunrise, instantAt(1, 0), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.PRE_FAJR, resolveSolarSkyPhase(resolved, sunrise, instantAt(3, 15), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.DAWN, resolveSolarSkyPhase(resolved, sunrise, instantAt(5, 10), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.MORNING, resolveSolarSkyPhase(resolved, sunrise, instantAt(9, 0), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.SOLAR_NOON, resolveSolarSkyPhase(resolved, sunrise, instantAt(13, 0), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.ASR_GOLDEN, resolveSolarSkyPhase(resolved, sunrise, instantAt(17, 0), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.MAGHRIB_DUSK, resolveSolarSkyPhase(resolved, sunrise, instantAt(20, 0), ZoneOffset.UTC))
        assertEquals(SolarSkyPhase.NIGHT, resolveSolarSkyPhase(resolved, sunrise, instantAt(22, 0), ZoneOffset.UTC))
    }

    @Test
    fun devotionalAndAsmaCatalogs_haveCompleteCleanContentWithoutHadith() {
        assertEquals(99, AsmaUlHusnaCatalog.all.size)
        assertEquals((1..99).toList(), AsmaUlHusnaCatalog.all.map { it.number })
        AsmaUlHusnaCatalog.all.forEach { item ->
            assertTrue(item.arabic.isNotBlank())
            assertTrue(item.transliteration.isNotBlank())
            assertTrue(item.meaning.isNotBlank())
            assertTrue(item.reflection.isNotBlank())
            assertFalse(item.reflection.contains("hadith", ignoreCase = true))
        }

        assertEquals(6, DevotionalCatalog.jumuahChecklist.size)
        AdhkarCategory.entries.forEach { cat ->
            val items = DevotionalCatalog.adhkarItems.filter { it.category == cat }
            assertTrue("Category $cat should have items", items.isNotEmpty())
            items.forEach { item ->
                assertTrue(item.targetCount >= 1)
                assertTrue(item.arabic.isNotBlank())
                assertTrue(item.translation.isNotBlank())
            }
        }
    }

    @Test
    fun settingsRepository_roundTripsAllNewDevotionalVisualAndQuranFields() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        val customPreset = CustomTasbihPreset(
            id = "istighfar_short",
            arabic = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullah",
            meaning = "I seek forgiveness from Allah",
            target = 100
        )

        repo.setSkyPhaseBackdropEnabled(false)
        repo.setTodayToolsExpanded(true)
        repo.setGlassDepthPreset(GlassDepthPreset.CRYSTAL)
        repo.setGeometricAccentsEnabled(false)
        repo.setCompactPrayerRows(true)
        repo.setFastingModeEnabled(true)
        repo.toggleFastingDate("2026-05-08")
        repo.toggleJumuahItem("2026-05-08", "kahf")
        repo.incrementAdhkar("2026-05-08", "sabah_3quls", target = 3)
        repo.incrementAdhkar("2026-05-08", "sabah_3quls", target = 3)
        repo.toggleStudiedAsma(1)
        repo.toggleStudiedAsma(99)
        repo.setTasbihHapticMode(TasbihHapticMode.MILESTONES_ONLY)
        repo.saveCustomTasbihPreset(customPreset)
        repo.toggleBookmarkedRuku("18:2")
        repo.saveRukuNote("18:2", "Read before Jumuah khutbah")

        val encoded = repo.encode(repo.current())

        // Reset several values before applying encoded backup
        repo.setSkyPhaseBackdropEnabled(true)
        repo.setGlassDepthPreset(GlassDepthPreset.SOFT)
        repo.setGeometricAccentsEnabled(true)
        repo.setCompactPrayerRows(false)
        repo.setFastingModeEnabled(false)
        repo.setTasbihHapticMode(TasbihHapticMode.SILENT)
        repo.deleteCustomTasbihPreset("istighfar_short")
        repo.saveRukuNote("18:2", "")

        assertTrue(repo.applyEncoded(encoded))
        val restored = repo.current()

        assertFalse(restored.skyPhaseBackdropEnabled)
        assertTrue(restored.todayToolsExpanded)
        assertEquals(GlassDepthPreset.CRYSTAL, restored.glassDepthPreset)
        assertFalse(restored.geometricAccentsEnabled)
        assertTrue(restored.compactPrayerRows)
        assertTrue(restored.fastingModeEnabled)
        assertEquals(setOf("2026-05-08"), restored.fastingDates)
        assertEquals("2026-05-08", restored.jumuahCheckedDate)
        assertEquals(setOf("kahf"), restored.jumuahCheckedIds)
        assertEquals("2026-05-08", restored.adhkarProgressDate)
        assertEquals(2, restored.adhkarCounts["sabah_3quls"])
        assertEquals(setOf(1, 99), restored.studiedAsmaNumbers)
        assertEquals(TasbihHapticMode.MILESTONES_ONLY, restored.tasbihHapticMode)
        assertEquals(listOf(customPreset), restored.customTasbihPresets)
        assertEquals("istighfar_short", restored.selectedTasbihPresetId)
        assertTrue(restored.bookmarkedRukuKeys.contains("18:2"))
        assertEquals("Read before Jumuah khutbah", restored.rukuNotes["18:2"])
    }

    @Test
    fun timetableCardSharer_rendersExpectedSizedBitmapForLightAndDarkThemes() {
        val rows = sampleRows()
        val lightBitmap = TimetableCardSharer.renderBitmap(
            colors = LightAppColors,
            today = null,
            prayerRows = rows,
            hijriFormatted = "20 Dhu al-Qi'dah 1447 AH"
        )
        assertNotNull(lightBitmap)
        assertEquals(1080, lightBitmap.width)
        assertEquals(1380, lightBitmap.height)
        lightBitmap.recycle()

        val darkBitmap = TimetableCardSharer.renderBitmap(
            colors = DarkAppColors,
            today = null,
            prayerRows = rows,
            hijriFormatted = null
        )
        assertNotNull(darkBitmap)
        assertEquals(1080, darkBitmap.width)
        assertEquals(1380, darkBitmap.height)
        darkBitmap.recycle()
    }

    @Test
    fun todayContent_minimalByDefault_expandsToolsDrawerAndShowsFastingAndErrorBanner() {
        var fastedClicked = 0
        var adhkarClicked = 0
        var namesClicked = 0
        var retryClicked = 0
        var dismissClicked = 0
        var toolsExpanded by mutableStateOf(false)
        val rows = sampleRows()

        composeRule.setContent {
            AppTheme(
                mode = ThemeMode.DARK,
                animationSetting = AnimationSetting.OFF,
                compactPrayerRows = true
            ) {
                Box(
                    Modifier
                        .width(360.dp)
                        .height(900.dp)
                        .testTag("today_upgrade_root")
                ) {
                    TodayContent(
                        state = AppUiState(
                            loading = false,
                            settings = AppSettings(
                                onboardingComplete = true,
                                fastingModeEnabled = true,
                                compactPrayerRows = true,
                                todayToolsExpanded = toolsExpanded
                            ),
                            activeErrorBanner = UiErrorState(
                                title = "GPS fix failed",
                                message = "Enable Location services to refresh distance.",
                                actionLabel = "Retry GPS",
                                onRetry = {}
                            )
                        ),
                        today = null,
                        prayerRows = rows,
                        markedPrayers = setOf(PrayerName.FAJR),
                        widthSizeClass = WindowWidthSizeClass.Compact,
                        onOpenAdhkar = { adhkarClicked++ },
                        onOpenNames99 = { namesClicked++ },
                        onToggleFastedToday = { fastedClicked++ },
                        onToggleToolsDrawer = { toolsExpanded = !toolsExpanded },
                        onRetryErrorBanner = { retryClicked++ },
                        onDismissErrorBanner = { dismissClicked++ }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Error banner is visible inline and actionable
        composeRule.onNodeWithText("GPS fix failed").assertExists()
        composeRule.onNodeWithText("Retry GPS").performClick()
        composeRule.waitForIdle()
        assertEquals(1, retryClicked)

        // Minimal Today keeps secondary tools tucked inside drawer until expanded
        composeRule.onNodeWithTag("quick_open_adhkar").assertDoesNotExist()
        composeRule.onNodeWithTag("today_list")
            .performScrollToNode(hasTestTag("today_tools_drawer_toggle"))
        composeRule.onNodeWithTag("today_tools_drawer_toggle").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_list")
            .performScrollToNode(hasTestTag("quick_open_adhkar"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_open_adhkar").performClick()
        composeRule.onNodeWithTag("quick_open_names99").performClick()
        composeRule.waitForIdle()
        assertEquals(1, adhkarClicked)
        assertEquals(1, namesClicked)

        composeRule.onNodeWithTag("today_list")
            .performScrollToNode(hasTestTag("fasting_log_today_button"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fasting_log_today_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, fastedClicked)

        composeRule.onNodeWithText("Hadith", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun glassFilterChip_segmentedTabs_andErrorBanner_handleInteractions() {
        var selectedFilter by mutableStateOf("all")
        var selectedTab by mutableStateOf("one")
        var actionHits = 0
        var dismissHits = 0

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT, animationSetting = AnimationSetting.OFF) {
                androidx.compose.foundation.layout.Column {
                    androidx.compose.foundation.layout.Row {
                        GlassFilterChip(
                            label = "All",
                            selected = selectedFilter == "all",
                            onClick = { selectedFilter = "all" }
                        )
                        GlassFilterChip(
                            label = "Learned",
                            selected = selectedFilter == "learned",
                            onClick = { selectedFilter = "learned" }
                        )
                    }
                    GlassSegmentedTabs(
                        items = listOf(
                            GlassTabItem(value = "one", label = "Morning", subLabel = "الصباح", testTag = "tab_one"),
                            GlassTabItem(value = "two", label = "Evening", subLabel = "المساء", testTag = "tab_two")
                        ),
                        selected = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                    ErrorBanner(
                        title = "Export failed",
                        message = "Could not open output file.",
                        actionLabel = "Try again",
                        onAction = { actionHits++ },
                        onDismiss = { dismissHits++ }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Learned").performClick()
        composeRule.onNodeWithTag("tab_two").performClick()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.waitForIdle()

        assertEquals("learned", selectedFilter)
        assertEquals("two", selectedTab)
        assertEquals(1, actionHits)
    }

    @Test
    fun prayerRow_compactModeFitsBoundsAtSmallWidth() {
        var compact by mutableStateOf(true)
        val asrUnentered = sampleRows()[2]

        composeRule.setContent {
            AppTheme(
                mode = ThemeMode.LIGHT,
                animationSetting = AnimationSetting.OFF,
                compactPrayerRows = compact
            ) {
                Box(
                    Modifier
                        .width(320.dp)
                        .testTag("compact_row_wrap")
                ) {
                    PrayerRow(
                        row = asrUnentered,
                        isMarked = false,
                        hapticsEnabled = false,
                        onRowClick = {},
                        onTogglePrayed = {},
                        modifier = Modifier.testTag("compact_asr_row")
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val compactWrap = composeRule.onNodeWithTag("compact_row_wrap").getBoundsInRoot()
        val compactRow = composeRule.onNodeWithTag("compact_asr_row").getBoundsInRoot()
        assertTrue(compactRow.right.value <= compactWrap.right.value + 2f)

        compact = false
        composeRule.waitForIdle()
        val detailedRow = composeRule.onNodeWithTag("compact_asr_row").getBoundsInRoot()
        assertTrue(detailedRow.bottom.value >= compactRow.bottom.value)
    }
}
