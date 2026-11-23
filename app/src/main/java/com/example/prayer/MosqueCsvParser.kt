package com.example.prayer

import com.example.domain.model.ManualOverride
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.WallClock
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CsvImportPreview(
    val entries: List<ScheduleEntry>,
    val overrides: List<ManualOverride>,
    val skippedLines: List<String>,
    val summary: String
) {
    val isEmpty: Boolean get() = entries.isEmpty() && overrides.isEmpty()
}

/**
 * Forgiving, offline CSV/TSV parser for mosque prayer spreadsheets.
 * Supports:
 * 1) Daily rows: `Prayer,Adhan,Iqamah[,Note]` (CSV/TSV/semicolon separated, 24h or 12h AM/PM).
 * 2) Multi-date rows: `Date,Fajr,Dhuhr,Asr,Maghrib,Isha` (or alternating Adhan/Iqamah pairs).
 * Missing Iqamah values always stay null ("Not entered") and are never fabricated.
 */
object MosqueCsvParser {

    fun parse(
        rawText: String,
        mosqueId: String,
        scheduleId: String
    ): CsvImportPreview {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) {
            return CsvImportPreview(emptyList(), emptyList(), listOf("No non-empty rows found."), "Nothing parsed.")
        }

        val delimiter = detectDelimiter(lines.first())
        val firstCells = splitLine(lines.first(), delimiter)
        val hasHeader = firstCells.any { cell ->
            val lower = cell.lowercase(Locale.US)
            lower in setOf("prayer", "date", "adhan", "iqamah", "fajr", "dhuhr", "asr", "maghrib", "isha")
        }

        val header = if (hasHeader) firstCells.map { it.lowercase(Locale.US).trim() } else emptyList()
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val entriesMap = LinkedHashMap<PrayerName, ScheduleEntry>()
        val overrides = mutableListOf<ManualOverride>()
        val skipped = mutableListOf<String>()

        dataLines.forEachIndexed { idx, line ->
            val rowNum = if (hasHeader) idx + 2 else idx + 1
            val cells = splitLine(line, delimiter)
            if (cells.isEmpty()) return@forEachIndexed

            val dateCandidate = parseFlexibleDate(cells[0])
            if (dateCandidate != null) {
                parseDateRow(
                    date = dateCandidate,
                    cells = cells,
                    header = header,
                    mosqueId = mosqueId,
                    rowNum = rowNum,
                    outOverrides = overrides,
                    outSkipped = skipped
                )
            } else {
                val prayer = parsePrayerName(cells[0])
                if (prayer == null) {
                    skipped += "Line $rowNum: unrecognized prayer or date '${cells[0]}'."
                } else {
                    val adhanRaw = cells.getOrNull(1)?.trim().orEmpty()
                    val iqamahRaw = cells.getOrNull(2)?.trim().orEmpty()
                    val note = cells.getOrNull(3)?.trim().orEmpty()
                    val adhan = normalizeTime(adhanRaw)
                    val iqamah = normalizeTime(iqamahRaw)
                    if (adhanRaw.isNotEmpty() && !isBlankPlaceholder(adhanRaw) && adhan == null) {
                        skipped += "Line $rowNum (${prayer.title}): invalid Adhan '$adhanRaw'."
                    } else if (iqamahRaw.isNotEmpty() && !isBlankPlaceholder(iqamahRaw) && iqamah == null) {
                        skipped += "Line $rowNum (${prayer.title}): invalid Iqamah '$iqamahRaw'."
                    } else {
                        entriesMap[prayer] = ScheduleEntry(
                            scheduleId = scheduleId,
                            prayer = prayer,
                            adhan = adhan,
                            iqamah = iqamah,
                            note = note
                        )
                    }
                }
            }
        }

        val entries = if (entriesMap.isNotEmpty()) {
            PrayerName.obligatories.map { prayer ->
                entriesMap[prayer] ?: ScheduleEntry(scheduleId = scheduleId, prayer = prayer)
            }
        } else {
            emptyList()
        }

        val summary = buildString {
            if (entriesMap.isNotEmpty()) append("${entriesMap.size} daily prayer row(s)")
            if (overrides.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append("${overrides.size} date slot(s)")
            }
            if (skipped.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append("${skipped.size} skipped")
            }
            if (isEmpty()) append("No valid rows found.")
        }
        return CsvImportPreview(entries = entries, overrides = overrides, skippedLines = skipped, summary = summary)
    }

    private fun parseDateRow(
        date: LocalDate,
        cells: List<String>,
        header: List<String>,
        mosqueId: String,
        rowNum: Int,
        outOverrides: MutableList<ManualOverride>,
        outSkipped: MutableList<String>
    ) {
        // Check if header explicitly names columns, else assume Date, Fajr, Dhuhr, Asr, Maghrib, Isha
        // or Date, FajrAdhan, FajrIqamah, DhuhrAdhan, DhuhrIqamah, ...
        if (header.isNotEmpty() && header.any { it.contains("fajr") }) {
            PrayerName.obligatories.forEach { prayer ->
                val key = prayer.name.lowercase(Locale.US)
                val adhanIdx = header.indexOfFirst { it == key || it == "${key}_adhan" || it == "$key adhan" }
                val iqamahIdx = header.indexOfFirst { it == "${key}_iqamah" || it == "$key iqamah" }
                val adhan = adhanIdx.takeIf { it >= 0 }?.let { cells.getOrNull(it) }?.let(::normalizeTime)
                val iqamah = iqamahIdx.takeIf { it >= 0 }?.let { cells.getOrNull(it) }?.let(::normalizeTime)
                if (adhan != null || iqamah != null) {
                    outOverrides += ManualOverride(mosqueId, date, prayer, adhan, iqamah)
                }
            }
        } else if (cells.size >= 11) {
            PrayerName.obligatories.forEachIndexed { idx, prayer ->
                val adhan = normalizeTime(cells.getOrNull(1 + idx * 2))
                val iqamah = normalizeTime(cells.getOrNull(2 + idx * 2))
                if (adhan != null || iqamah != null) {
                    outOverrides += ManualOverride(mosqueId, date, prayer, adhan, iqamah)
                }
            }
        } else if (cells.size >= 6) {
            PrayerName.obligatories.forEachIndexed { idx, prayer ->
                val adhan = normalizeTime(cells.getOrNull(1 + idx))
                if (adhan != null) {
                    outOverrides += ManualOverride(mosqueId, date, prayer, adhan, null)
                }
            }
        } else {
            outSkipped += "Line $rowNum ($date): expected 5 prayer columns after date."
        }
    }

    private fun detectDelimiter(sample: String): Char = when {
        sample.contains('\t') -> '\t'
        sample.count { it == ';' } > sample.count { it == ',' } -> ';'
        else -> ','
    }

    private fun splitLine(line: String, delimiter: Char): List<String> =
        line.split(delimiter).map { it.trim().trim('"', '\'') }

    private fun parsePrayerName(raw: String): PrayerName? = when (raw.lowercase(Locale.US).trim()) {
        "fajr", "subh", "sobh" -> PrayerName.FAJR
        "dhuhr", "zuhr", "dhuhar", "jumuah", "jummah" -> PrayerName.DHUHR
        "asr" -> PrayerName.ASR
        "maghrib", "magrib" -> PrayerName.MAGHRIB
        "isha", "ishaa", "esha" -> PrayerName.ISHA
        else -> null
    }

    private fun parseFlexibleDate(raw: String): LocalDate? {
        val trimmed = raw.trim()
        val formatters = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
            DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US),
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US)
        )
        for (formatter in formatters) {
            val parsed = runCatching { LocalDate.parse(trimmed, formatter) }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun isBlankPlaceholder(raw: String): Boolean {
        val cleaned = raw.trim().uppercase(Locale.US)
        return cleaned.isEmpty() || cleaned == "-" || cleaned == "—" || cleaned == "--:--" || cleaned == "N/A" || cleaned == "NONE"
    }

    internal fun normalizeTime(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().uppercase(Locale.US)
        if (isBlankPlaceholder(cleaned)) return null

        // Direct 24h HH:mm or H:mm
        WallClock.parse(cleaned)?.let { return WallClock.format(it) }

        // Optional AM/PM format like "5:15 AM" or "01:30PM"
        val isPm = cleaned.endsWith("PM")
        val isAm = cleaned.endsWith("AM")
        if (isPm || isAm) {
            val core = cleaned.removeSuffix("PM").removeSuffix("AM").trim()
            val parts = core.split(':')
            if (parts.size == 2) {
                val h12 = parts[0].trim().toIntOrNull() ?: return null
                val m = parts[1].trim().toIntOrNull() ?: return null
                if (h12 !in 1..12 || m !in 0..59) return null
                val h24 = when {
                    isAm && h12 == 12 -> 0
                    isPm && h12 != 12 -> h12 + 12
                    else -> h12
                }
                return WallClock.format(LocalTime.of(h24, m))
            }
        }
        return null
    }
}
