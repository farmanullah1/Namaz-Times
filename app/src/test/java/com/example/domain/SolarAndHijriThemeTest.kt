package com.example.domain

import com.example.core.design.AccentPreset
import com.example.core.design.AmoledAppColors
import com.example.core.design.DarkAppColors
import com.example.core.design.LightAppColors
import com.example.core.design.ThemeMode
import com.example.core.design.isPostIshaNightNow
import com.example.core.design.isScheduledDarkNow
import com.example.core.design.isSolarNightNow
import com.example.core.design.resolveAppColors
import com.example.core.design.resolveEffectiveTheme
import com.example.core.notifications.OngoingCountdownNotifier
import com.example.core.time.formatClock
import com.example.domain.model.HijriSettings
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerOccurrence
import com.example.domain.model.TimeSource
import com.example.hijri.HijriDateProvider
import com.example.prayer.TodayContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class SolarAndHijriThemeTest {

    @Test
    fun isSolarNightNow_respectsFajrAndMaghribBoundaries() {
        val date = LocalDate.of(2026, 5, 10)
        val fajr = date.atTime(4, 30).toInstant(ZoneOffset.UTC)
        val maghrib = date.atTime(18, 45).toInstant(ZoneOffset.UTC)

        assertTrue(isSolarNightNow(fajr, maghrib, date.atTime(4, 29).toInstant(ZoneOffset.UTC)))
        assertFalse(isSolarNightNow(fajr, maghrib, date.atTime(4, 30).toInstant(ZoneOffset.UTC)))
        assertFalse(isSolarNightNow(fajr, maghrib, date.atTime(12, 15).toInstant(ZoneOffset.UTC)))
        assertTrue(isSolarNightNow(fajr, maghrib, date.atTime(18, 45).toInstant(ZoneOffset.UTC)))
        assertTrue(isSolarNightNow(fajr, maghrib, date.atTime(22, 10).toInstant(ZoneOffset.UTC)))
    }

    @Test
    fun isSolarNightNow_fallsBackWhenInstantsUnavailable() {
        assertTrue(isSolarNightNow(null, null, fallbackLocalTime = LocalTime.of(4, 45)))
        assertFalse(isSolarNightNow(null, null, fallbackLocalTime = LocalTime.of(10, 0)))
        assertTrue(isSolarNightNow(null, null, fallbackLocalTime = LocalTime.of(19, 15)))
    }

    @Test
    fun resolveEffectiveTheme_and_nextQuickToggle_cycleCleanly() {
        val fajr = Instant.parse("2026-05-10T04:30:00Z")
        val maghrib = Instant.parse("2026-05-10T18:45:00Z")
        val noon = Instant.parse("2026-05-10T12:00:00Z")
        val night = Instant.parse("2026-05-10T21:00:00Z")

        assertEquals(false to false, resolveEffectiveTheme(ThemeMode.LIGHT, systemDark = true))
        assertEquals(true to false, resolveEffectiveTheme(ThemeMode.DARK, systemDark = false))
        assertEquals(true to true, resolveEffectiveTheme(ThemeMode.AMOLED, systemDark = false))
        assertEquals(true to false, resolveEffectiveTheme(ThemeMode.SYSTEM, systemDark = true))
        assertEquals(false to false, resolveEffectiveTheme(ThemeMode.AUTO_SOLAR, systemDark = true, fajr, maghrib, noon))
        assertEquals(true to false, resolveEffectiveTheme(ThemeMode.AUTO_SOLAR, systemDark = false, fajr, maghrib, night))

        assertEquals(ThemeMode.DARK, ThemeMode.SYSTEM.nextQuickToggle())
        assertEquals(ThemeMode.AMOLED, ThemeMode.DARK.nextQuickToggle())
        assertEquals(ThemeMode.AUTO_SOLAR, ThemeMode.AMOLED.nextQuickToggle())
        assertEquals(ThemeMode.SCHEDULED, ThemeMode.AUTO_SOLAR.nextQuickToggle())
        assertEquals(ThemeMode.LIGHT, ThemeMode.SCHEDULED.nextQuickToggle())
        assertEquals(ThemeMode.DARK, ThemeMode.LIGHT.nextQuickToggle())
    }

    @Test
    fun resolveAppColors_appliesAmoledAccentAndHighContrast() {
        val amoled = resolveAppColors(
            isDark = true,
            isAmoled = true,
            accentPreset = AccentPreset.EMERALD,
            highContrast = false
        )
        assertEquals(AmoledAppColors.background, amoled.background)
        assertEquals(0f, amoled.glowA.alpha)
        assertEquals(AccentPreset.EMERALD.darkAccent, amoled.accent)

        val sunlight = resolveAppColors(
            isDark = false,
            isAmoled = false,
            accentPreset = AccentPreset.SAPPHIRE,
            highContrast = true
        )
        assertEquals(0f, sunlight.glowA.alpha)
        assertEquals(AccentPreset.SAPPHIRE.lightAccent, sunlight.accent)
        assertTrue(sunlight.glassSurface.alpha > LightAppColors.glassSurface.alpha)

        val darkDefault = resolveAppColors(isDark = true, isAmoled = false)
        assertEquals(DarkAppColors.background, darkDefault.background)
    }

    @Test
    fun hijriMonthGrid_hasValidDayRangeFridayAndWhiteDaysAndRespectsSunset() {
        val provider = HijriDateProvider()
        val today = LocalDate.of(2026, 6, 15)
        val settings = HijriSettings(adjustmentDays = 0, sunsetBoundary = true)

        val currentGrid = provider.monthGrid(monthOffset = 0, today = today, settings = settings, maghribPassed = false)
        assertTrue(currentGrid.days.size in 29..30)
        assertEquals(1, currentGrid.days.count { it.isToday })
        assertTrue(currentGrid.days.count { it.isWhiteDay } == 3)
        currentGrid.days.forEach { day ->
            assertEquals(day.gregorianDate.dayOfWeek == DayOfWeek.FRIDAY, day.isFriday)
            assertEquals(day.hijriDay in 13..15, day.isWhiteDay)
        }

        val afterMaghribGrid = provider.monthGrid(monthOffset = 0, today = today, settings = settings, maghribPassed = true)
        val todayPre = currentGrid.days.first { it.isToday }.hijriDay
        val todayPost = afterMaghribGrid.days.firstOrNull { it.isToday }?.hijriDay
        assertTrue(todayPost == null || todayPost != todayPre || currentGrid.days.size == 29)

        val nextGrid = provider.monthGrid(monthOffset = 1, today = today, settings = settings, maghribPassed = false)
        assertFalse(nextGrid.days.any { it.isToday })
    }

    @Test
    fun isScheduledDarkNow_handlesMidnightWrapAndSameDayRanges() {
        // Wrap-around: 20:00 (1200) -> 06:00 (360)
        assertTrue(isScheduledDarkNow(20 * 60, 6 * 60, LocalTime.of(22, 30)))
        assertTrue(isScheduledDarkNow(20 * 60, 6 * 60, LocalTime.of(5, 59)))
        assertFalse(isScheduledDarkNow(20 * 60, 6 * 60, LocalTime.of(6, 0)))
        assertFalse(isScheduledDarkNow(20 * 60, 6 * 60, LocalTime.of(14, 0)))

        // Same-day range: 13:00 -> 17:00
        assertTrue(isScheduledDarkNow(13 * 60, 17 * 60, LocalTime.of(15, 0)))
        assertFalse(isScheduledDarkNow(13 * 60, 17 * 60, LocalTime.of(17, 0)))

        // Effective theme with SCHEDULED
        assertEquals(
            true to false,
            resolveEffectiveTheme(
                mode = ThemeMode.SCHEDULED,
                systemDark = false,
                fallbackLocalTime = LocalTime.of(21, 0),
                scheduledStartMinutes = 20 * 60,
                scheduledEndMinutes = 6 * 60
            )
        )
    }

    @Test
    fun isPostIshaNightNow_and_warmNightTintShiftPalette() {
        val date = LocalDate.of(2026, 5, 10)
        val fajr = date.atTime(4, 30).toInstant(ZoneOffset.UTC)
        val isha = date.atTime(20, 15).toInstant(ZoneOffset.UTC)

        assertTrue(isPostIshaNightNow(fajr, isha, date.atTime(3, 0).toInstant(ZoneOffset.UTC)))
        assertFalse(isPostIshaNightNow(fajr, isha, date.atTime(15, 0).toInstant(ZoneOffset.UTC)))
        assertTrue(isPostIshaNightNow(fajr, isha, date.atTime(21, 0).toInstant(ZoneOffset.UTC)))

        val plainDark = resolveAppColors(isDark = true, isAmoled = false, warmNightTint = false)
        val warmDark = resolveAppColors(isDark = true, isAmoled = false, warmNightTint = true)
        assertFalse(plainDark.background == warmDark.background)
    }

    @Test
    fun formatClock_respects12HourAnd24HourPreference() {
        assertEquals("5:18 AM", formatClock(5, 18, use24Hour = false))
        assertEquals("05:18", formatClock(5, 18, use24Hour = true))
        assertEquals("1:30 PM", formatClock(13, 30, use24Hour = false))
        assertEquals("13:30", formatClock(13, 30, use24Hour = true))
        assertEquals("00:05", formatClock(0, 5, use24Hour = true))
    }

    @Test
    fun ongoingCountdownNotifier_buildsHonestCopyWith24hAndUnenteredIqamah() {
        val date = LocalDate.of(2026, 5, 10)
        val asrInstant = date.atTime(16, 45).toInstant(ZoneOffset.UTC)
        val occurrence = PrayerOccurrence(
            id = "occ_1",
            prayer = PrayerName.ASR,
            eventType = PrayerEventType.ADHAN,
            instant = asrInstant,
            localDate = date,
            mosqueId = "m1",
            placeId = null,
            source = TimeSource.MOSQUE_TIMETABLE,
            scheduleRevision = 1L
        )
        val today = TodayContext(
            today = date,
            zone = ZoneOffset.UTC,
            mosque = null,
            place = null,
            resolved = emptyMap(),
            sunrise = null,
            timetable = null,
            next = NextPrayerInfo(
                occurrence = occurrence,
                prayer = PrayerName.ASR,
                instant = asrInstant,
                source = TimeSource.MOSQUE_TIMETABLE,
                mosqueName = "Defence Mosque",
                iqamah = null,
                isTomorrow = false
            ),
            currentPrayer = PrayerName.DHUHR,
            nextResolved = null,
            usedCalculatedOnly = false,
            travelMode = false,
            coordinateSource = "Mosque",
            calculationLabel = "Calculated",
            occurrences = emptyList(),
            scheduleRevision = 1L
        )

        val copy12 = OngoingCountdownNotifier.buildCopy(today, use24Hour = false)
        assertNotNull(copy12)
        assertEquals("Asr · العصر", copy12!!.title)
        assertEquals("Adhan 4:45 PM · Iqamah not entered", copy12.body)
        assertEquals("Defence Mosque", copy12.subText)

        val copy24 = OngoingCountdownNotifier.buildCopy(today, use24Hour = true)
        assertNotNull(copy24)
        assertEquals("Adhan 16:45 · Iqamah not entered", copy24!!.body)
    }
}
