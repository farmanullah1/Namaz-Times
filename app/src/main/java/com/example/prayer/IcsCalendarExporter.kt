package com.example.prayer

import com.example.core.time.formatClock
import com.example.domain.model.PrayerName
import com.example.domain.model.WallClock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class IcsCalendarScope(val label: String) {
    ALL_PRAYERS_AND_JUMUAH("Daily prayers + Jumu'ah"),
    JUMUAH_ONLY("Jumu'ah only")
}

/**
 * Generates standards-compliant RFC 5545 `.ics` VCALENDAR exports from already-resolved
 * prayer and Friday schedules. Unentered Iqamah times remain explicitly omitted/unmodified.
 */
object IcsCalendarExporter {

    private val utcFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.US).withZone(ZoneOffset.UTC)

    fun formatIcs(
        days: List<MonthlyTimetableDay>,
        placeTitle: String,
        zone: ZoneId,
        use24Hour: Boolean,
        scope: IcsCalendarScope = IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH,
        stampInstant: Instant = Instant.now()
    ): String {
        val dtStamp = utcFormatter.format(stampInstant)
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Namaz Times//Offline Prayer Calendar//EN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("METHOD:PUBLISH")
        sb.appendLine("X-WR-CALNAME:${escapeIcs("$placeTitle Prayer Timetable")}")

        days.forEach { day ->
            if (scope == IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH) {
                PrayerName.obligatories.forEach { prayer ->
                    val slot = day.resolved[prayer] ?: return@forEach
                    val adhan = slot.adhan ?: return@forEach
                    val end = adhan.plusSeconds(15 * 60L)
                    val iqamahDesc = slot.iqamah?.atZone(zone)?.toLocalTime()?.let {
                        "Iqamah: ${formatClock(it.hour, it.minute, use24Hour)}"
                    } ?: "Iqamah: Not entered"
                    val adhanSource = slot.adhanSource?.label ?: "Schedule"
                    val summary = if (day.isFriday && prayer == PrayerName.DHUHR) {
                        "Jumu'ah / Dhuhr ($placeTitle)"
                    } else {
                        "${prayer.title} Adhan ($placeTitle)"
                    }
                    val desc = buildString {
                        append("Source: $adhanSource")
                        append("\\n$iqamahDesc")
                        if (slot.note.isNotBlank()) append("\\nNote: ${slot.note}")
                    }
                    appendEvent(
                        sb = sb,
                        uid = "${day.date}-${prayer.name.lowercase(Locale.US)}@namaztimes.offline",
                        dtStamp = dtStamp,
                        start = adhan,
                        end = end,
                        summary = summary,
                        description = desc,
                        location = placeTitle
                    )
                }
            }

            if (day.isFriday && !day.jumuahLabel.isNullOrBlank()) {
                val parsed = parseClockFlexible(day.jumuahLabel)
                if (parsed != null) {
                    val start = day.date.atTime(parsed).atZone(zone).toInstant()
                    val end = start.plusSeconds(45 * 60L)
                    appendEvent(
                        sb = sb,
                        uid = "${day.date}-jumuah@namaztimes.offline",
                        dtStamp = dtStamp,
                        start = start,
                        end = end,
                        summary = "Jumu'ah Prayer ($placeTitle)",
                        description = "Friday congregation at $placeTitle (${day.hijriLabel})",
                        location = placeTitle
                    )
                }
            }
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    private fun parseClockFlexible(raw: String): LocalTime? {
        WallClock.parse(raw)?.let { return it }
        val clean = raw.trim().uppercase(Locale.US)
        return runCatching {
            LocalTime.parse(clean, DateTimeFormatter.ofPattern("h:mm a", Locale.US))
        }.getOrNull() ?: runCatching {
            LocalTime.parse(clean, DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
        }.getOrNull()
    }

    private fun appendEvent(
        sb: StringBuilder,
        uid: String,
        dtStamp: String,
        start: Instant,
        end: Instant,
        summary: String,
        description: String,
        location: String
    ) {
        sb.appendLine("BEGIN:VEVENT")
        sb.appendLine("UID:$uid")
        sb.appendLine("DTSTAMP:$dtStamp")
        sb.appendLine("DTSTART:${utcFormatter.format(start)}")
        sb.appendLine("DTEND:${utcFormatter.format(end)}")
        sb.appendLine("SUMMARY:${escapeIcs(summary)}")
        sb.appendLine("LOCATION:${escapeIcs(location)}")
        sb.appendLine("DESCRIPTION:$description")
        sb.appendLine("END:VEVENT")
    }

    private fun escapeIcs(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
}
