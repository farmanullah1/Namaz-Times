package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AppTheme
import com.example.core.design.GlassBackground
import com.example.core.design.ThemeMode
import com.example.data.repository.SettingsJsonCodec
import com.example.data.repository.SettingsJsonParser
import com.example.domain.model.AppSettings
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.PrayerName
import com.example.domain.model.QrMatrixEncoder
import com.example.domain.model.RamadanSunnahHelper
import com.example.domain.model.ResolvedPrayerTime
import com.example.domain.model.TimeSource
import com.example.prayer.MonthlyTimetableDay
import com.example.prayer.MonthlyTimetablePdfExporter
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.screens.DevotionalRoutinesScreen
import com.example.ui.screens.MosqueJsonPasteImportDialog
import com.example.ui.screens.QrCodeMatrixBox
import com.example.ui.screens.RamadanDashboardScreen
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
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase7And8FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsJsonRoundTrip_preservesRamadanAndRoutineStateWithHonestDefaults() {
        val fresh = AppSettings()
        assertTrue(fresh.ramadanTaraweehDates.isEmpty())
        assertTrue(fresh.ramadanLastTenDeeds.isEmpty())
        assertTrue(fresh.devotionalRoutines.isEmpty())
        assertTrue(fresh.routineCompletedSteps.isEmpty())
        assertEquals(8, fresh.ramadanTaraweehRakaat)

        val populated = AppSettings(
            ramadanTaraweehDates = setOf("2026-03-01", "2026-03-02"),
            ramadanTaraweehRakaat = 12,
            ramadanLastTenDeeds = mapOf("night_27" to setOf("qiyam", "dua")),
            devotionalRoutines = listOf(
                DevotionalRoutine(
                    id = "r1",
                    title = "Morning Shield",
                    windowLabel = "After Fajr",
                    steps = listOf("Ayat al-Kursi", "Three Quls")
                )
            ),
            routineCompletedSteps = mapOf("2026-03-01" to setOf("r1::0"))
        )

        val encoded = SettingsJsonCodec.toJson(populated).toString()
        val decoded = SettingsJsonParser.parse(encoded)

        assertEquals(populated.ramadanTaraweehDates, decoded.ramadanTaraweehDates)
        assertEquals(12, decoded.ramadanTaraweehRakaat)
        assertEquals(setOf("qiyam", "dua"), decoded.ramadanLastTenDeeds["night_27"])
        assertEquals(1, decoded.devotionalRoutines.size)
        assertEquals("Morning Shield", decoded.devotionalRoutines.first().title)
        assertEquals(listOf("Ayat al-Kursi", "Three Quls"), decoded.devotionalRoutines.first().steps)
        assertEquals(setOf("r1::0"), decoded.routineCompletedSteps["2026-03-01"])
    }

    @Test
    fun ramadanSunnahHelper_computesSuhoorThenIftarTransitionsHonestly() {
        val fajr = Instant.parse("2026-03-10T00:00:00Z")
        val maghrib = Instant.parse("2026-03-10T13:15:00Z")
        val nextFajr = Instant.parse("2026-03-11T00:01:00Z")

        val beforeFajr = RamadanSunnahHelper.summarize(
            now = Instant.parse("2026-03-09T23:30:00Z"),
            todayFajr = fajr,
            nextFajr = nextFajr,
            todayMaghrib = maghrib,
            fastingDates = emptySet(),
            taraweehDates = emptySet()
        )
        assertTrue(beforeFajr.activeCountdownLabel.contains("Suhoor"))
        assertEquals(30 * 60_000L, beforeFajr.countdownMillis)
        assertEquals(0, beforeFajr.fastingDaysLogged)
        assertEquals(0, beforeFajr.taraweehNightsLogged)

        val beforeMaghrib = RamadanSunnahHelper.summarize(
            now = Instant.parse("2026-03-10T12:15:00Z"),
            todayFajr = fajr,
            nextFajr = nextFajr,
            todayMaghrib = maghrib,
            fastingDates = setOf("2026-03-09"),
            taraweehDates = setOf("2026-03-09")
        )
        assertTrue(beforeMaghrib.activeCountdownLabel.contains("Iftar"))
        assertEquals(60 * 60_000L, beforeMaghrib.countdownMillis)
        assertEquals(1, beforeMaghrib.fastingDaysLogged)
        assertEquals(1, beforeMaghrib.taraweehNightsLogged)
    }

    @Test
    fun monthlyTimetablePdfExporter_paginatesAndPreservesMissingSlotsAsEmDash() {
        val zone = ZoneId.of("Asia/Karachi")
        val fridayTemplate = MonthlyTimetableDay(
            date = LocalDate.of(2026, 3, 6), // Friday
            hijriLabel = "16 Ramadan 1447",
            isFriday = true,
            sunrise = Instant.parse("2026-03-06T01:25:00Z"),
            jumuahLabel = "13:30",
            usedCalculatedOnly = false,
            resolved = mapOf(
                PrayerName.FAJR to ResolvedPrayerTime(
                    prayer = PrayerName.FAJR,
                    adhan = Instant.parse("2026-03-06T00:10:00Z"),
                    iqamah = null, // unentered iqamah must stay "—"
                    adhanSource = TimeSource.CALCULATED,
                    iqamahSource = null
                ),
                PrayerName.MAGHRIB to ResolvedPrayerTime(
                    prayer = PrayerName.MAGHRIB,
                    adhan = Instant.parse("2026-03-06T13:12:00Z"),
                    iqamah = Instant.parse("2026-03-06T13:15:00Z"),
                    adhanSource = TimeSource.MOSQUE_TIMETABLE,
                    iqamahSource = TimeSource.MOSQUE_TIMETABLE
                )
            )
        )
        val days = List(20) { idx ->
            val date = fridayTemplate.date.plusDays(idx.toLong())
            fridayTemplate.copy(date = date, isFriday = idx == 0)
        }

        val pages = MonthlyTimetablePdfExporter.preparePages(
            days = days,
            mosqueTitle = "Al-Noor Masjid",
            zone = zone,
            use24Hour = true
        )

        assertEquals(2, pages.size)
        assertEquals(16, pages[0].rows.size)
        assertEquals(4, pages[1].rows.size)
        assertEquals("Al-Noor Masjid", pages[0].title)

        val firstRow = pages[0].rows.first()
        assertTrue(firstRow.isFriday)
        assertEquals("13:30", firstRow.jumuahText)
        // Fajr has entered adhan ("05:10" in UTC+5) and missing iqamah ("—")
        assertEquals("05:10", firstRow.slots[0].adhan)
        assertEquals("—", firstRow.slots[0].iqamah)
        // Maghrib has both adhan and iqamah formatted in Asia/Karachi
        assertEquals("18:12", firstRow.slots[3].adhan)
        assertEquals("18:15", firstRow.slots[3].iqamah)

        val secondRow = pages[0].rows[1]
        assertFalse(secondRow.isFriday)
        assertEquals("—", secondRow.jumuahText)
    }

    @Test
    fun qrMatrixEncoder_encodesMosqueJsonAndFinderCorners() {
        val small = QrMatrixEncoder.encodeUtf8("{\"type\":\"mosque-profile\",\"name\":\"Al-Noor\"}")
        assertNotNull(small)
        small!!
        assertTrue(small.size >= 21)
        assertTrue(small.get(3, 3))
        assertTrue(small.get(0, 0))
        assertTrue(!small.get(1, 1))

        val mediumPayload = buildString {
            append("{\"schemaVersion\":1,\"type\":\"mosque-profile\",\"mosque\":{\"name\":\"Central Jamia Masjid\",")
            append("\"addressLabel\":\"Gulberg III, Lahore\",\"timezoneId\":\"Asia/Karachi\"},")
            append("\"schedules\":[{\"kind\":\"FIXED\",\"entries\":[")
            append("{\"prayer\":\"FAJR\",\"adhan\":\"05:10\",\"iqamah\":\"05:40\"},")
            append("{\"prayer\":\"DHUHR\",\"adhan\":\"12:30\",\"iqamah\":null},")
            append("{\"prayer\":\"ASR\",\"adhan\":\"16:00\",\"iqamah\":\"16:30\"},")
            append("{\"prayer\":\"MAGHRIB\",\"adhan\":\"18:15\",\"iqamah\":\"18:20\"},")
            append("{\"prayer\":\"ISHA\",\"adhan\":\"19:45\",\"iqamah\":\"20:15\"}]}]}")
        }
        val qr = QrMatrixEncoder.encodeUtf8(mediumPayload)
        assertNotNull(qr)
        assertTrue(qr!!.version in 10..24)

        val oversized = "x".repeat(QrMatrixEncoder.maxSupportedBytes() + 20)
        assertNull(QrMatrixEncoder.encodeUtf8(oversized))
    }

    @Test
    fun ramadanDashboardScreen_rendersHeroAndLastTenChecklist() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    RamadanDashboardScreen(
                        state = AppUiState(),
                        viewModel = vm,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ramadan_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ramadan_toggle_fast_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ramadan_dashboard_list")
            .performScrollToNode(hasTestTag("ramadan_deed_qiyam"))
        composeRule.onNodeWithTag("ramadan_deed_qiyam").assertIsDisplayed()
    }

    @Test
    fun devotionalRoutinesScreen_rendersNewAndStarterPackButtons() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)

        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    DevotionalRoutinesScreen(
                        state = AppUiState(),
                        viewModel = vm,
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("routines_new_button").assertIsDisplayed()
        composeRule.onNodeWithTag("routines_starter_pack_button").assertIsDisplayed()
    }

    @Test
    fun mosqueQrBoxAndPasteDialog_renderAndForwardJsonPayload() {
        var importedPayload: String? = null
        val qr = QrMatrixEncoder.encodeUtf8("{\"type\":\"mosque-profile\"}")!!
        composeRule.setContent {
            AppTheme(mode = ThemeMode.LIGHT) {
                GlassBackground {
                    QrCodeMatrixBox(matrix = qr)
                    MosqueJsonPasteImportDialog(
                        onDismiss = {},
                        onImportJson = { importedPayload = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mosque_paste_json_input").performTextInput("{\"name\":\"Test Masjid\"}")
        composeRule.onNodeWithTag("mosque_paste_json_confirm").performClick()
        composeRule.waitForIdle()
        assertEquals("{\"name\":\"Test Masjid\"}", importedPayload)
    }
}
