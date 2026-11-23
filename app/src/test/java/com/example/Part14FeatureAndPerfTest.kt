package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.design.AnimationSetting
import com.example.core.design.AppTheme
import com.example.core.design.ThemeMode
import com.example.data.repository.MosqueSnapshot
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MonthlyTimetableBuilder
import com.example.prayer.MosqueCsvParser
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.PrayerOccurrenceFactory
import com.example.ui.AppUiState
import com.example.ui.screens.TodayContent
import com.example.ui.today.PrayerRow
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h1280dp")
class Part14FeatureAndPerfTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun monthlyTimetableBuilder_builds30SequentialDaysWithHijriAndNeverInventsIqamah() {
        val factory = PrayerOccurrenceFactory(AdhanPrayerCalculator(), MosqueScheduleResolver())
        val place = SavedPlace(
            id = "place_1",
            displayName = "Karachi",
            latitude = 24.8607,
            longitude = 67.0011,
            timezoneId = "Asia/Karachi",
            mosqueProfileId = "mosque_1"
        )
        val mosque = MosqueProfile(
            id = "mosque_1",
            name = "Masjid Al-Noor",
            latitude = 24.8607,
            longitude = 67.0011,
            timezoneId = "Asia/Karachi"
        )
        val schedule = MosqueSchedule(
            id = "sched_1",
            mosqueId = "mosque_1",
            kind = ScheduleKind.FIXED,
            label = "Daily"
        )
        val entries = listOf(
            ScheduleEntry(scheduleId = "sched_1", prayer = PrayerName.FAJR, adhan = "05:00", iqamah = "05:30"),
            ScheduleEntry(
                scheduleId = "sched_1",
                prayer = PrayerName.DHUHR,
                adhan = "12:30",
                iqamah = "13:15",
                jumuah = "13:15"
            ),
            ScheduleEntry(scheduleId = "sched_1", prayer = PrayerName.ASR, adhan = "16:15", iqamah = null),
            ScheduleEntry(scheduleId = "sched_1", prayer = PrayerName.MAGHRIB, adhan = "18:45", iqamah = "18:50"),
            ScheduleEntry(scheduleId = "sched_1", prayer = PrayerName.ISHA, adhan = "20:00", iqamah = "20:30")
        )
        val snapshot = MosqueSnapshot(
            places = listOf(place),
            mosques = listOf(mosque),
            schedules = listOf(schedule),
            entries = entries,
            overrides = emptyList(),
            reminderPreferences = emptyList()
        )
        val settings = AppSettings(use24HourClock = true)
        val start = LocalDate.of(2026, 4, 1)

        val days = MonthlyTimetableBuilder.build(
            startDate = start,
            days = 30,
            mosque = mosque,
            place = place,
            snapshot = snapshot,
            settings = settings,
            factory = factory
        )

        assertEquals(30, days.size)
        days.forEachIndexed { idx, day ->
            assertEquals(start.plusDays(idx.toLong()), day.date)
            assertTrue("Hijri label missing on $idx", day.hijriLabel.isNotBlank())
            assertEquals(day.date.dayOfWeek == DayOfWeek.FRIDAY, day.isFriday)
            assertNotNull("Fajr iqamah should be present", day.resolved[PrayerName.FAJR]?.iqamah)
            assertNull("Asr missing iqamah must never be fabricated", day.resolved[PrayerName.ASR]?.iqamah)
            if (day.isFriday) {
                assertEquals("13:15", day.jumuahLabel)
            }
        }
        assertTrue(days.count { it.isFriday } >= 4)

        val shareText = MonthlyTimetableBuilder.formatShareText(
            days = days,
            title = mosque.name,
            zone = ZoneId.of("Asia/Karachi"),
            use24Hour = true
        )
        assertTrue(shareText.contains("Masjid Al-Noor"))
        assertTrue(shareText.contains("[Jumu'ah 13:15]"))
        assertTrue(shareText.contains("Asr 16:15 ·"))
    }

    @Test
    fun mosqueCsvParser_parsesDaily12h24hAndMultiDateWithoutFabricatingMissingIqamah() {
        val dailyCsv = """
            Prayer,Adhan,Iqamah,Note
            Fajr,5:10 AM,5:40 AM,Basement hall
            Dhuhr,12:30,1:15 PM,
            Asr,16:30,-,Unentered iqamah
            Maghrib,6:45 PM,,Sunset
            Isha,20:10,20:30,
            BadRow,99:99,10:00,Should skip
        """.trimIndent()

        val dailyPreview = MosqueCsvParser.parse(
            rawText = dailyCsv,
            mosqueId = "mosque_csv",
            scheduleId = "sched_csv"
        )
        assertFalse(dailyPreview.isEmpty)
        assertEquals(5, dailyPreview.entries.size)
        val byPrayer = dailyPreview.entries.associateBy { it.prayer }
        assertEquals("05:10", byPrayer[PrayerName.FAJR]?.adhan)
        assertEquals("05:40", byPrayer[PrayerName.FAJR]?.iqamah)
        assertEquals("13:15", byPrayer[PrayerName.DHUHR]?.iqamah)
        assertEquals("16:30", byPrayer[PrayerName.ASR]?.adhan)
        assertNull(byPrayer[PrayerName.ASR]?.iqamah)
        assertEquals("18:45", byPrayer[PrayerName.MAGHRIB]?.adhan)
        assertNull(byPrayer[PrayerName.MAGHRIB]?.iqamah)
        assertEquals(1, dailyPreview.skippedLines.size)

        val multiDateCsv = """
            Date,Fajr,Dhuhr,Asr,Maghrib,Isha
            2026-04-03,04:45,12:25,15:50,18:45,20:05
        """.trimIndent()
        val multiPreview = MosqueCsvParser.parse(
            rawText = multiDateCsv,
            mosqueId = "mosque_csv",
            scheduleId = "sched_csv"
        )
        assertEquals(5, multiPreview.overrides.size)
        assertTrue(multiPreview.overrides.all { it.iqamah == null })
        assertEquals("04:45", multiPreview.overrides.first { it.prayer == PrayerName.FAJR }.adhan)
    }

    @Test
    fun settingsRepository_persistsAndRestoresFridayHighlightAndTahajjudPreferences() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.setFridayModeHighlight(false)
        repo.setTahajjudReminder(enabled = true, minutesBeforeFajr = 45)

        val saved = repo.current()
        assertFalse(saved.fridayModeHighlightEnabled)
        assertTrue(saved.tahajjudReminderEnabled)
        assertEquals(45, saved.tahajjudMinutesBeforeFajr)

        val encoded = repo.encode(saved)
        repo.setFridayModeHighlight(true)
        repo.setTahajjudReminder(enabled = false, minutesBeforeFajr = 0)

        assertTrue(repo.applyEncoded(encoded))
        val restored = repo.current()
        assertFalse(restored.fridayModeHighlightEnabled)
        assertTrue(restored.tahajjudReminderEnabled)
        assertEquals(45, restored.tahajjudMinutesBeforeFajr)
    }

    @Test
    fun todayContent_and_prayerRow_exposeMonthlyChipAndTalkBackCustomActions() {
        var monthlyClicks = 0
        var toggledPrayer: PrayerName? = null
        var toggledState: Boolean? = null
        val rows = listOf(
            PrayerRowUi(
                prayer = PrayerName.FAJR,
                name = "Fajr",
                arabicName = "الفجر",
                icon = Icons.Filled.WbTwilight,
                adhanFormatted = "05:05",
                iqamahFormatted = null,
                state = PrayerRowState.UPCOMING,
                sourceLabel = "Defence Mosque"
            )
        )

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                TodayContent(
                    state = AppUiState(
                        loading = false,
                        settings = AppSettings(onboardingComplete = true, remindersEnabled = true)
                    ),
                    today = null,
                    prayerRows = rows,
                    markedPrayers = emptySet(),
                    widthSizeClass = WindowWidthSizeClass.Expanded,
                    onTogglePrayed = { prayer, marked ->
                        toggledPrayer = prayer
                        toggledState = marked
                    },
                    onOpenMonthlyTimetable = { monthlyClicks++ }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Iqamah not entered").assertExists()
        composeRule.onNodeWithTag("today_monthly_chip").performClick()
        composeRule.waitForIdle()
        assertEquals(1, monthlyClicks)

        val actionNode = composeRule.onNode(
            androidx.compose.ui.test.SemanticsMatcher("Has Mark Fajr as prayed custom action") { node ->
                node.config.getOrNull(SemanticsActions.CustomActions)
                    ?.any { it.label == "Mark Fajr as prayed" } == true
            }
        )
        actionNode.assertExists()
        val markAction = actionNode.fetchSemanticsNode().config[SemanticsActions.CustomActions]
            .first { it.label == "Mark Fajr as prayed" }
        markAction.action.invoke()
        assertEquals(PrayerName.FAJR, toggledPrayer)
        assertEquals(true, toggledState)
    }
}
