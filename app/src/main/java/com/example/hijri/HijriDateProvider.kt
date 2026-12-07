package com.example.hijri

import com.example.domain.model.HijriInfo
import com.example.domain.model.HijriSettings
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

data class HijriCalendarDay(
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val gregorianDate: LocalDate,
    val isToday: Boolean,
    val isFriday: Boolean,
    val isWhiteDay: Boolean,
    val isMondayOrThursday: Boolean = false,
    val isRamadan: Boolean = false,
    val isArafah: Boolean = false,
    val isAshura: Boolean = false,
    val hasSunnahFast: Boolean = false,
    val sunnahFastLabels: List<String> = emptyList()
)

data class HijriMonthGrid(
    val monthNumber: Int,
    val year: Int,
    val monthName: String,
    val monthNameArabic: String,
    val leadingEmptyCells: Int,
    val days: List<HijriCalendarDay>
)

/**
 * Hijri date source: java.time's Hijrah chronology (Umm al-Qura data on Android).
 * An algorithmic date is never presented as an official local moon-sighting announcement.
 */
class HijriDateProvider {

    fun hijriFor(
        date: LocalDate,
        settings: HijriSettings,
        maghribPassed: Boolean
    ): HijriInfo {
        val boundaryDate = if (settings.sunsetBoundary && maghribPassed) date.plusDays(1) else date
        val adjustedDate = boundaryDate.plusDays(settings.adjustmentDays.toLong())
        val hijri = runCatching { HijrahDate.from(adjustedDate) }
            .getOrElse { HijrahDate.now() }

        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val year = hijri.get(ChronoField.YEAR)

        val monthName = monthNames.getOrElse(month - 1) { "Month $month" }
        val monthArabic = monthNamesArabic.getOrElse(month - 1) { "" }

        return HijriInfo(
            day = day,
            month = month,
            year = year,
            monthName = monthName,
            monthNameArabic = monthArabic,
            formatted = "$day $monthName $year AH",
            formattedArabic = "${toArabicDigits(day)} $monthArabic ${toArabicDigits(year)} هـ",
            adjustmentDays = settings.adjustmentDays,
            sourceLabel = "Umm al-Qura Hijri chronology (estimated)",
            originalGregorianDate = date,
            displayedGregorianDate = adjustedDate,
            usedSunsetBoundary = settings.sunsetBoundary && maghribPassed
        )
    }

    /**
     * Generates a complete Hijri month calendar grid (29 or 30 days) aligned to its Gregorian dates
     * and Mon–Sun columns, shifting by [monthOffset] from the active Hijri month.
     */
    fun monthGrid(
        monthOffset: Int,
        today: LocalDate,
        settings: HijriSettings,
        maghribPassed: Boolean
    ): HijriMonthGrid {
        val safeOffset = monthOffset.coerceIn(-MAX_MONTH_OFFSET, MAX_MONTH_OFFSET)
        val boundaryToday = if (settings.sunsetBoundary && maghribPassed) today.plusDays(1) else today
        val effectiveToday = boundaryToday.plusDays(settings.adjustmentDays.toLong())
        val currentHijri = runCatching { HijrahDate.from(effectiveToday) }.getOrElse { HijrahDate.now() }
        val baseMonthStart = currentHijri.with(ChronoField.DAY_OF_MONTH, 1)
        val targetStart = runCatching {
            baseMonthStart.plus(safeOffset.toLong(), ChronoUnit.MONTHS)
        }.getOrElse { baseMonthStart }

        val monthNumber = targetStart.get(ChronoField.MONTH_OF_YEAR)
        val year = targetStart.get(ChronoField.YEAR)
        val length = targetStart.lengthOfMonth()

        val firstGregorian = runCatching {
            LocalDate.from(targetStart).minusDays(settings.adjustmentDays.toLong())
        }.getOrElse { effectiveToday }
        // 0 = Monday .. 6 = Sunday
        val leadingEmptyCells = (firstGregorian.dayOfWeek.value - 1).coerceIn(0, 6)

        val days = (1..length).map { day ->
            val hijriDay = targetStart.with(ChronoField.DAY_OF_MONTH, day.toLong())
            val gDate = runCatching {
                LocalDate.from(hijriDay).minusDays(settings.adjustmentDays.toLong())
            }.getOrElse { firstGregorian.plusDays((day - 1).toLong()) }
            val isWhiteDay = day in 13..15
            val isMonThu = gDate.dayOfWeek == java.time.DayOfWeek.MONDAY ||
                gDate.dayOfWeek == java.time.DayOfWeek.THURSDAY
            val isRamadan = monthNumber == 9
            val isArafah = monthNumber == 12 && day == 9
            val isAshura = monthNumber == 1 && (day == 9 || day == 10)
            val labels = buildList {
                if (isArafah) add("Day of Arafah (9 Dhul-Hijjah)")
                if (monthNumber == 1 && day == 9) add("Tasu'a (9 Muharram)")
                if (monthNumber == 1 && day == 10) add("Day of Ashura (10 Muharram)")
                if (isWhiteDay && !isRamadan) add("Ayyam al-Beed (White Day)")
                if (isMonThu && !isRamadan) {
                    add(
                        if (gDate.dayOfWeek == java.time.DayOfWeek.MONDAY) {
                            "Sunnah Monday Fast"
                        } else {
                            "Sunnah Thursday Fast"
                        }
                    )
                }
                if (isRamadan) add("Ramadan Fasting")
            }
            HijriCalendarDay(
                hijriDay = day,
                hijriMonth = monthNumber,
                hijriYear = year,
                gregorianDate = gDate,
                isToday = monthOffset == 0 && day == currentHijri.get(ChronoField.DAY_OF_MONTH),
                isFriday = gDate.dayOfWeek == java.time.DayOfWeek.FRIDAY,
                isWhiteDay = isWhiteDay,
                isMondayOrThursday = isMonThu,
                isRamadan = isRamadan,
                isArafah = isArafah,
                isAshura = isAshura,
                hasSunnahFast = !isRamadan && (isArafah || isAshura || isWhiteDay || isMonThu),
                sunnahFastLabels = labels
            )
        }

        return HijriMonthGrid(
            monthNumber = monthNumber,
            year = year,
            monthName = monthNames.getOrElse(monthNumber - 1) { "Month $monthNumber" },
            monthNameArabic = monthNamesArabic.getOrElse(monthNumber - 1) { "" },
            leadingEmptyCells = leadingEmptyCells,
            days = days
        )
    }

    private fun toArabicDigits(value: Int): String = value.toString().map { ch ->
        if (ch in '0'..'9') '٠' + (ch - '0') else ch
    }.joinToString("")

    companion object {
        private const val MAX_MONTH_OFFSET = 240
        private val monthNames = listOf(
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
            "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhul-Qi'dah", "Dhul-Hijjah"
        )
        private val monthNamesArabic = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
            "جمادى الأولى", "جمادى الثانية", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
    }
}
