package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.core.design.AmoledAppColors
import com.example.core.design.AnimationSetting
import com.example.core.design.AppTheme
import com.example.core.design.DarkAppColors
import com.example.core.design.NumberEntryField
import com.example.core.design.ThemeMode
import com.example.core.design.TimeEntryField
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.AppSettings
import com.example.domain.model.PrayerName
import com.example.ui.computePrayerLoggingStreak
import com.example.ui.screens.BulkMarkPrayersDialog
import com.example.widgets.WidgetUpdateCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SettingsRepository
import com.example.ui.components.SoundSelectorSheet
import com.example.ui.computeWeeklyPrayerCounts
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class DarkModeAndValidationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun historyRecord(date: LocalDate, prayer: PrayerName) = PrayerHistoryRecord(
        id = "$date:${prayer.name}",
        prayer = prayer,
        trackingDate = date,
        scheduledAdhan = null,
        scheduledIqamah = null,
        completedAt = Instant.now(),
        mosqueId = null,
        placeId = null,
        scheduleRevision = null,
        context = "Mosque",
        tags = "",
        note = ""
    )

    @Test
    fun appTheme_providesHighContrastLocalContentColorInDarkAndAmoled() {
        var darkContentColor = DarkAppColors.background
        var amoledContentColor = AmoledAppColors.background

        composeRule.setContent {
            Column {
                AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                    darkContentColor = LocalContentColor.current
                    Text("Dark readable")
                }
                AppTheme(mode = ThemeMode.AMOLED, animationSetting = AnimationSetting.OFF) {
                    amoledContentColor = LocalContentColor.current
                    Text("AMOLED readable")
                }
            }
        }
        composeRule.waitForIdle()

        assertEquals(DarkAppColors.textPrimary, darkContentColor)
        assertEquals(AmoledAppColors.textPrimary, amoledContentColor)
    }

    @Test
    fun computePrayerLoggingStreak_countsConsecutiveDaysWithoutAssumingUnmarkedDays() {
        val anchor = LocalDate.of(2026, 5, 10)
        assertEquals(0, computePrayerLoggingStreak(emptyList(), anchorDate = anchor))

        // Streak broken yesterday and today unmarked -> 0
        val olderOnly = listOf(historyRecord(anchor.minusDays(2), PrayerName.FAJR))
        assertEquals(0, computePrayerLoggingStreak(olderOnly, anchorDate = anchor))

        // Streak active through yesterday even if today not yet logged -> 2
        val throughYesterday = listOf(
            historyRecord(anchor.minusDays(1), PrayerName.MAGHRIB),
            historyRecord(anchor.minusDays(2), PrayerName.FAJR),
            historyRecord(anchor.minusDays(4), PrayerName.ISHA)
        )
        assertEquals(2, computePrayerLoggingStreak(throughYesterday, anchorDate = anchor))

        // Streak continues through today -> 3
        val includingToday = throughYesterday + historyRecord(anchor, PrayerName.FAJR)
        assertEquals(3, computePrayerLoggingStreak(includingToday, anchorDate = anchor))
    }

    @Test
    fun bulkMarkPrayersDialog_validatesDateAndSelectionAndSubmitsSelectedPrayers() {
        val anchor = LocalDate.of(2026, 5, 10)
        var savedDate: LocalDate? = null
        var savedPrayers: Set<PrayerName> = emptySet()

        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                BulkMarkPrayersDialog(
                    anchorDate = anchor,
                    onDismiss = {},
                    onSave = { date, prayers, _, _ ->
                        savedDate = date
                        savedPrayers = prayers
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Clear all prayers -> attempting save shows validation banner
        composeRule.onNodeWithText("Clear all").performClick()
        composeRule.onNodeWithTag("bulk_mark_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Select at least one prayer to mark.").assertExists()

        // Invalid date string shows inline format hint and blocks submission
        composeRule.onNodeWithTag("bulk_mark_prayer_fajr").performClick()
        composeRule.onNodeWithTag("bulk_mark_date_input").performTextReplacement("2026/05/09")
        composeRule.onNodeWithTag("bulk_mark_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Format must be yyyy-MM-dd").assertExists()

        // Quick pick Yesterday + toggle Asr -> saves cleanly
        composeRule.onNodeWithText("Yesterday").performClick()
        composeRule.onNodeWithTag("bulk_mark_prayer_asr").performClick()
        composeRule.onNodeWithTag("bulk_mark_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(anchor.minusDays(1), savedDate)
        assertEquals(setOf(PrayerName.FAJR, PrayerName.ASR), savedPrayers)
    }

    @Test
    fun entryFields_showInlineValidationErrorInDarkMode() {
        var number by mutableStateOf("999")
        var time by mutableStateOf("25:99")

        composeRule.setContent {
            AppTheme(mode = ThemeMode.AMOLED, animationSetting = AnimationSetting.OFF) {
                Column {
                    NumberEntryField(
                        label = "Offset",
                        value = number,
                        onValueChange = { number = it },
                        isError = true,
                        supportingText = "Must be 1 to 180"
                    )
                    TimeEntryField(
                        label = "Adhan",
                        value = time,
                        onValueChange = { time = it ?: "" },
                        isError = true
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Must be 1 to 180").assertExists()
        composeRule.onNodeWithText("Use 24h format HH:mm").assertExists()
    }

    @Test
    fun widgetUpdateCoordinator_exposesRefreshActionAndHighContrastAmoledPalette() {
        assertEquals("com.example.widgets.ACTION_WIDGET_REFRESH", WidgetUpdateCoordinator.ACTION_WIDGET_REFRESH)
        val palette = WidgetUpdateCoordinator.resolveWidgetPalette(
            settings = AppSettings(themeMode = ThemeMode.AMOLED.prefValue),
            systemDark = true
        )
        assertEquals(R.drawable.widget_bg_amoled, palette.backgroundRes)
        assertTrue(palette.primaryColor != 0)
    }

    @Test
    fun computeWeeklyPrayerCounts_countsExactLoggedPrayersOver7DaysWithoutAssumingUnmarkedDays() {
        val anchor = LocalDate.of(2026, 5, 10)
        val history = listOf(
            historyRecord(anchor, PrayerName.FAJR),
            historyRecord(anchor, PrayerName.DHUHR),
            historyRecord(anchor.minusDays(2), PrayerName.ASR),
            historyRecord(anchor.minusDays(6), PrayerName.MAGHRIB),
            historyRecord(anchor.minusDays(6), PrayerName.ISHA),
            // Out of 7-day window -> ignored
            historyRecord(anchor.minusDays(7), PrayerName.FAJR)
        )

        val weekly = computeWeeklyPrayerCounts(history, anchorDate = anchor)
        assertEquals(7, weekly.size)
        // Sorted chronological oldest -> today
        assertEquals(anchor.minusDays(6), weekly.first().first)
        assertEquals(2, weekly.first().second)
        assertEquals(0, weekly[1].second)
        assertEquals(1, weekly[4].second)
        assertEquals(anchor, weekly.last().first)
        assertEquals(2, weekly.last().second)
    }

    @Test
    fun settingsRepository_persistsPinnedMoreRoutesAndDefaultsOldBackups() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SettingsRepository(context)

        // Old backup JSON without pinnedMoreRoutes falls back cleanly to default shortcuts
        val legacyJson = """{"version":1,"themeMode":"DARK"}"""
        assertTrue(repo.applyEncoded(legacyJson))
        assertEquals(AppSettings.DEFAULT_PINNED_MORE_ROUTES, repo.current().pinnedMoreRoutes)

        // Toggling updates and persists round-trip via encode/applyEncoded
        val afterToggle = repo.togglePinnedMoreRoute("detail/quran")
        assertTrue(afterToggle.pinnedMoreRoutes.contains("detail/quran"))
        val encoded = repo.encode(afterToggle)
        repo.save(AppSettings())
        assertTrue(repo.applyEncoded(encoded))
        assertTrue(repo.current().pinnedMoreRoutes.contains("detail/quran"))
    }

    @Test
    fun soundSelectorSheet_showsPlayThenStopWhenPlaying() {
        var playing by mutableStateOf(false)
        composeRule.setContent {
            AppTheme(mode = ThemeMode.DARK, animationSetting = AnimationSetting.OFF) {
                SoundSelectorSheet(
                    settings = AppSettings(),
                    onSetSoundMode = { _, _ -> },
                    onSetSpokenAnnouncement = {},
                    onTestSound = {},
                    onDismiss = {},
                    isPlaying = playing
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Play Sound Preview").assertExists()

        playing = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Stop Audio Preview").assertExists()
    }

    @Test
    fun heroAndLauncherResources_loadCleanly() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertNotNull(context.getDrawable(R.drawable.img_launcher_emblem))
        assertNotNull(context.getDrawable(R.drawable.img_today_hero))
        assertNotNull(context.getDrawable(R.drawable.img_quran_hero))
        assertNotNull(context.getDrawable(R.mipmap.ic_launcher))
        assertNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
    }
}
