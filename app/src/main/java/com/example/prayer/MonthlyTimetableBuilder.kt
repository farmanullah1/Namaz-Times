package com.example.prayer

import androidx.compose.runtime.Immutable
import com.example.core.time.formatClock
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.AppSettings
import com.example.domain.model.HijriSettings
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.domain.model.ResolvedPrayerTime
import com.example.domain.model.SavedPlace
import com.example.domain.model.WallClock
import com.example.hijri.HijriDateProvider
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class MonthlyTimetableDay(
    val date: LocalDate,
    val hijriLabel: String,
    val isFriday: Boolean,
    val resolved: Map<PrayerName, ResolvedPrayerTime>,
    val sunrise: Instant?,
    val jumuahLabel: String?,
    val usedCalculatedOnly: Boolean
)

/**
 * Derives a rolling N-day horizon timetable strictly from saved mosque schedules, explicit date
 * overrides, and astronomical coordinates without mutating stored schedules or inventing Iqamah.
 */
object MonthlyTimetableBuilder {

    fun build(
        startDate: LocalDate,
        days: Int = 30,
        mosque: MosqueProfile?,
        place: SavedPlace?,
        snapshot: MosqueSnapshot,
        settings: AppSettings,
        factory: PrayerOccurrenceFactory,
        hijriProvider: HijriDateProvider = HijriDateProvider()
    ): List<MonthlyTimetableDay> {
        val clampedDays = days.coerceIn(1, 60)
        val travelMode = mosque == null
        val hijriSettings = HijriSettings(
            adjustmentDays = settings.hijriAdjustmentDays,
            sunsetBoundary = settings.hijriSunsetBoundary
        )
        return (0L until clampedDays).map { offset ->
            val date = startDate.plusDays(offset)
            val build = factory.buildDay(
                date = date,
                mosque = mosque,
                place = place,
                schedules = snapshot.schedules,
                entries = snapshot.entries,
                overrides = snapshot.overrides,
                settings = settings,
                travelMode = travelMode
            )
            val hijri = hijriProvider.hijriFor(
                date = date,
                settings = hijriSettings,
                maghribPassed = false
            )
            val jumuah = build.timetable?.jumuah
                ?.let { WallClock.parse(it) }
                ?.let { formatClock(it.hour, it.minute, settings.use24HourClock) }
            MonthlyTimetableDay(
                date = date,
                hijriLabel = "${hijri.day} ${hijri.monthName}",
                isFriday = date.dayOfWeek == DayOfWeek.FRIDAY,
                resolved = build.resolved,
                sunrise = build.sunrise,
                jumuahLabel = jumuah,
                usedCalculatedOnly = build.usedCalculatedOnly
            )
        }
    }

    fun formatShareText(
        days: List<MonthlyTimetableDay>,
        title: String,
        zone: ZoneId,
        use24Hour: Boolean
    ): String = buildString {
        val fmt = DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())
        appendLine(title)
        appendLine("30-Day Prayer Timetable")
        appendLine()
        days.forEach { day ->
            fun slot(prayer: PrayerName): String {
                val r = day.resolved[prayer]
                val a = r?.adhan?.atZone(zone)?.toLocalTime()?.let { formatClock(it.hour, it.minute, use24Hour) } ?: "--:--"
                val q = r?.iqamah?.atZone(zone)?.toLocalTime()?.let { formatClock(it.hour, it.minute, use24Hour) }
                return if (q != null) "$a/$q" else a
            }
            val fri = if (day.isFriday) " [Jumu'ah${day.jumuahLabel?.let { " $it" } ?: ""}]" else ""
            appendLine("${day.date.format(fmt)} (${day.hijriLabel})$fri")
            appendLine(
                "  Fajr ${slot(PrayerName.FAJR)} · Dhuhr ${slot(PrayerName.DHUHR)} · " +
                    "Asr ${slot(PrayerName.ASR)} · Maghrib ${slot(PrayerName.MAGHRIB)} · Isha ${slot(PrayerName.ISHA)}"
            )
        }
    }

    /**
     * Generates a clean CSV compatible with MosqueCsvParser's multi-date format.
     * Unentered Adhan or Iqamah slots remain blank rather than fabricated.
     */
    fun formatCsvText(
        days: List<MonthlyTimetableDay>,
        zone: ZoneId
    ): String = buildString {
        appendLine("Date,Fajr Adhan,Fajr Iqamah,Dhuhr Adhan,Dhuhr Iqamah,Asr Adhan,Asr Iqamah,Maghrib Adhan,Maghrib Iqamah,Isha Adhan,Isha Iqamah")
        days.forEach { day ->
            fun clock24(instant: Instant?): String =
                instant?.atZone(zone)?.toLocalTime()?.let { WallClock.format(it) }.orEmpty()
            val cells = buildList {
                add(day.date.toString())
                PrayerName.obligatories.forEach { prayer ->
                    val r = day.resolved[prayer]
                    add(clock24(r?.adhan))
                    add(clock24(r?.iqamah))
                }
            }
            appendLine(cells.joinToString(","))
        }
    }
}
