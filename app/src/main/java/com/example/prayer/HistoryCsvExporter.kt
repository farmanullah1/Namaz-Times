package com.example.prayer

import androidx.compose.runtime.Immutable
import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.domain.model.PrayerName
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class PrayerMonthlyBreakdown(
    val prayer: PrayerName,
    val loggedDays: Int,
    val totalDays: Int,
    val qadaCount: Int
) {
    val percent: Int
        get() = if (totalDays <= 0) 0 else ((loggedDays * 100f) / totalDays).toInt().coerceIn(0, 100)
}

@Immutable
data class MonthlyWorshipSummary(
    val monthLabel: String,
    val totalLoggedPrayers: Int,
    val daysElapsed: Int,
    val perfectFiveCount: Int,
    val currentPerfectStreak: Int,
    val qadaLoggedInMonth: Int,
    val breakdown: List<PrayerMonthlyBreakdown>
) {
    val overallPercent: Int
        get() {
            val possible = daysElapsed * PrayerName.obligatories.size
            return if (possible <= 0) 0 else ((totalLoggedPrayers * 100f) / possible).toInt().coerceIn(0, 100)
        }
}

object HistoryCsvExporter {

    private val isoInstantFmt = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun buildMonthlySummary(
        month: YearMonth,
        today: LocalDate,
        historyRecords: List<PrayerHistoryRecord>,
        qadaRecords: List<QadaRecord>
    ): MonthlyWorshipSummary {
        val monthStart = month.atDay(1)
        val monthEnd = minOf(month.atEndOfMonth(), today)
        val daysElapsed = if (monthEnd < monthStart) {
            0
        } else {
            (monthStart.toEpochDay()..monthEnd.toEpochDay()).count()
        }

        val monthHistory = historyRecords.filter { YearMonth.from(it.trackingDate) == month }
        val monthQada = qadaRecords.filter { YearMonth.from(it.performedDate) == month }

        val byDate = monthHistory.groupBy { it.trackingDate }
        val perfectFiveCount = byDate.values.count { entries ->
            entries.map { it.prayer }.toSet().size == PrayerName.obligatories.size
        }

        var streak = 0
        var cursor = monthEnd
        while (cursor >= monthStart) {
            val prayersOnDay = byDate[cursor]?.map { it.prayer }?.toSet().orEmpty()
            if (prayersOnDay.size == PrayerName.obligatories.size) {
                streak += 1
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        val breakdown = PrayerName.obligatories.map { prayer ->
            val logged = monthHistory
                .filter { it.prayer == prayer }
                .map { it.trackingDate }
                .distinct()
                .size
            val qada = monthQada.count { it.prayer == prayer }
            PrayerMonthlyBreakdown(
                prayer = prayer,
                loggedDays = logged,
                totalDays = daysElapsed.coerceAtLeast(1),
                qadaCount = qada
            )
        }

        return MonthlyWorshipSummary(
            monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
            totalLoggedPrayers = monthHistory.distinctBy { it.trackingDate to it.prayer }.size,
            daysElapsed = daysElapsed,
            perfectFiveCount = perfectFiveCount,
            currentPerfectStreak = streak,
            qadaLoggedInMonth = monthQada.size,
            breakdown = breakdown
        )
    }

    fun formatCsv(
        historyRecords: List<PrayerHistoryRecord>,
        qadaRecords: List<QadaRecord>,
        zone: ZoneId
    ): String = buildString {
        appendLine("RecordType,Date,Prayer,CompletedAt,ScheduledAdhan,ScheduledIqamah,Context,Tags,Note")
        historyRecords
            .sortedWith(compareByDescending<PrayerHistoryRecord> { it.trackingDate }.thenByDescending { it.completedAt })
            .forEach { rec ->
                appendLine(
                    listOf(
                        "PRAYER",
                        rec.trackingDate.toString(),
                        rec.prayer.title,
                        isoInstantFmt.format(rec.completedAt.atZone(zone)),
                        rec.scheduledAdhan?.let { isoInstantFmt.format(it.atZone(zone)) }.orEmpty(),
                        rec.scheduledIqamah?.let { isoInstantFmt.format(it.atZone(zone)) }.orEmpty(),
                        rec.context,
                        rec.tags,
                        rec.note
                    ).joinToString(",") { csvCell(it) }
                )
            }
        qadaRecords
            .sortedByDescending { it.performedDate }
            .forEach { q ->
                appendLine(
                    listOf(
                        "QADA",
                        q.performedDate.toString(),
                        q.prayer.title,
                        isoInstantFmt.format(java.time.Instant.ofEpochMilli(q.createdAt).atZone(zone)),
                        "",
                        "",
                        "Make-up prayer",
                        "",
                        q.note
                    ).joinToString(",") { csvCell(it) }
                )
            }
    }

    private fun csvCell(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        if (!needsQuotes) return raw
        return "\"${raw.replace("\"", "\"\"")}\""
    }
}
