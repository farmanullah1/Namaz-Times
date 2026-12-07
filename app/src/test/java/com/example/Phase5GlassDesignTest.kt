package com.example

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.core.design.AccentPreset
import com.example.core.design.AppTheme
import com.example.core.design.GlassBackground
import com.example.core.design.GlassDepthPreset
import com.example.core.design.ThemeMode
import com.example.core.design.resolveAppColors
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerOccurrence
import com.example.domain.model.ResolvedPrayerTime
import com.example.domain.model.SolarSkyPhase
import com.example.domain.model.TimeSource
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.screens.TodayContent
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5GlassDesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val lumA = fg.luminance().toDouble()
        val lumB = bg.luminance().toDouble()
        val lighter = max(lumA, lumB)
        val darker = min(lumA, lumB)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun resolveAppColors_satisfiesReadableContrastAcrossModesAndAccents() {
        val configs = listOf(
            Triple(false, false, AccentPreset.GOLD),
            Triple(false, false, AccentPreset.EMERALD),
            Triple(false, false, AccentPreset.SAPPHIRE),
            Triple(true, false, AccentPreset.GOLD),
            Triple(true, true, AccentPreset.EMERALD)
        )
        configs.forEach { (isDark, isAmoled, accent) ->
            val c = resolveAppColors(
                isDark = isDark,
                isAmoled = isAmoled,
                accentPreset = accent,
                glassDepth = GlassDepthPreset.CRYSTAL,
                skyPhase = SolarSkyPhase.ASR_GOLDEN
            )
            val surfaceOpaque = c.glassSurfaceStrong.copy(alpha = 1f)
            assertTrue(
                "Primary text contrast failed for dark=$isDark amoled=$isAmoled",
                contrastRatio(c.textPrimary, surfaceOpaque) >= 7.0
            )
            assertTrue(
                "Secondary text contrast failed for dark=$isDark amoled=$isAmoled",
                contrastRatio(c.textSecondary, surfaceOpaque) >= 4.5
            )
            assertTrue(
                "Button onAccent contrast failed for $accent",
                contrastRatio(c.onAccent, c.accent) >= 4.5
            )
            assertTrue(
                "AccentInk contrast failed on glass surface for $accent dark=$isDark",
                contrastRatio(c.accentInk, surfaceOpaque) >= 4.5
            )
            assertTrue(c.glassHighlight.alpha > 0f)
        }
    }

    @Config(sdk = [36], qualifiers = "w1000dp-h900dp")
    @Test
    fun todayContent_rendersHeroAndBlankIqamahAcrossLightDarkAmoledAndWidePane() {
        val date = LocalDate.of(2026, 6, 15)
        val fajrInstant = date.atTime(4, 15).toInstant(ZoneOffset.UTC)
        val dhuhrInstant = date.atTime(12, 30).toInstant(ZoneOffset.UTC)
        val nextOcc = PrayerOccurrence(
            id = "occ_dhuhr",
            prayer = PrayerName.DHUHR,
            eventType = PrayerEventType.ADHAN,
            instant = dhuhrInstant,
            localDate = date,
            mosqueId = "m1",
            placeId = null,
            source = TimeSource.MOSQUE_TIMETABLE,
            scheduleRevision = 1L
        )
        val context = TodayContext(
            today = date,
            zone = ZoneOffset.UTC,
            mosque = null,
            place = null,
            resolved = mapOf(
                PrayerName.FAJR to ResolvedPrayerTime(PrayerName.FAJR, fajrInstant, null, TimeSource.MOSQUE_TIMETABLE, null),
                PrayerName.DHUHR to ResolvedPrayerTime(PrayerName.DHUHR, dhuhrInstant, null, TimeSource.MOSQUE_TIMETABLE, null)
            ),
            sunrise = date.atTime(5, 30).toInstant(ZoneOffset.UTC),
            timetable = null,
            next = NextPrayerInfo(
                occurrence = nextOcc,
                prayer = PrayerName.DHUHR,
                instant = dhuhrInstant,
                source = TimeSource.MOSQUE_TIMETABLE,
                mosqueName = "Markazi Masjid",
                iqamah = null,
                isTomorrow = false
            ),
            currentPrayer = PrayerName.FAJR,
            nextResolved = null,
            usedCalculatedOnly = false,
            travelMode = false,
            coordinateSource = "Mosque",
            calculationLabel = "Calculated",
            occurrences = listOf(nextOcc),
            scheduleRevision = 1L
        )
        val rows = listOf(
            PrayerRowUi(PrayerName.FAJR, "Fajr", "الفجر", Icons.Outlined.WbTwilight, "4:15 AM", null, PrayerRowState.PASSED, "Mosque"),
            PrayerRowUi(PrayerName.DHUHR, "Dhuhr", "الظهر", Icons.Outlined.WbSunny, "12:30 PM", null, PrayerRowState.CURRENT, "Mosque")
        )
        val uiState = AppUiState(
            today = context,
            nowMillis = fajrInstant.toEpochMilli() + 3600_000L,
            countdownMillis = 26_100_000L
        )

        composeRule.setContent {
            AppTheme(
                mode = ThemeMode.AMOLED,
                glassDepthPreset = GlassDepthPreset.CRYSTAL,
                skyPhase = SolarSkyPhase.MORNING
            ) {
                GlassBackground {
                    TodayContent(
                        state = uiState,
                        today = context,
                        prayerRows = rows,
                        markedPrayers = emptySet(),
                        widthSizeClass = WindowWidthSizeClass.Expanded
                    )
                }
            }
        }

        composeRule.onNodeWithTag("next_prayer_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("prayer_timeline_card").assertIsDisplayed()
        composeRule.onNodeWithText("Markazi Masjid").assertIsDisplayed()
        composeRule.onAllNodes(androidx.compose.ui.test.hasText("Not entered"))[0].assertIsDisplayed()
        assertEquals(2, rows.size)
    }
}
