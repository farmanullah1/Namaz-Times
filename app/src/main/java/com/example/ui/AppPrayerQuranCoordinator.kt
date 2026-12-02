package com.example.ui

import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.QuranDayBoundary
import com.example.domain.model.QuranResetRule
import com.example.domain.model.QuranSettings
import com.example.domain.model.QuranStructureData
import com.example.prayer.HistoryCsvExporter
import com.example.prayer.IcsCalendarExporter
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableBuilder
import com.example.prayer.MonthlyTimetableDay
import com.example.prayer.TodayContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

internal class AppPrayerQuranCoordinator(private val ctx: AppCoordinatorContext) {

    fun buildMonthlyTimetable(startDate: LocalDate, days: Int): List<MonthlyTimetableDay> {
        val current = ctx.uiState.value
        return MonthlyTimetableBuilder.build(
            startDate = startDate,
            days = days,
            mosque = current.today?.mosque,
            place = current.today?.place,
            snapshot = current.snapshot,
            settings = current.settings,
            factory = ctx.graph.occurrenceFactory,
            hijriProvider = ctx.hijriProvider
        )
    }

    fun exportTimetableCsv(days: Int): String {
        val current = ctx.uiState.value
        val zone = current.today?.zone ?: ZoneId.systemDefault()
        return MonthlyTimetableBuilder.formatCsvText(
            days = buildMonthlyTimetable(current.today?.today ?: LocalDate.now(), days),
            zone = zone
        )
    }

    fun exportTimetableIcs(days: Int, scope: IcsCalendarScope): String {
        val current = ctx.uiState.value
        val zone = current.today?.zone ?: ZoneId.systemDefault()
        val placeTitle = current.today?.mosque?.name
            ?: current.today?.place?.displayName
            ?: "Namaz Times"
        return IcsCalendarExporter.formatIcs(
            days = buildMonthlyTimetable(current.today?.today ?: LocalDate.now(), days),
            placeTitle = placeTitle,
            zone = zone,
            use24Hour = current.settings.use24HourClock,
            scope = scope
        )
    }

    suspend fun exportHistoryCsv(): String = withContext(Dispatchers.IO) {
        val current = ctx.uiState.value
        val today = current.today?.today ?: LocalDate.now()
        val zone = current.today?.zone ?: ZoneId.systemDefault()
        val allHistory = ctx.graph.prayerHistoryRepository.historyBetween(today.minusYears(5), today.plusDays(1))
        val qada = ctx.graph.prayerHistoryRepository.qadaRecords()
        HistoryCsvExporter.formatCsv(
            historyRecords = allHistory,
            qadaRecords = qada,
            zone = zone
        )
    }

    fun markPrayed(prayer: PrayerName, context: String, tags: String, note: String) = ctx.action {
        val today = ctx.uiState.value.today ?: return@action
        val occurrence = today.occurrences.firstOrNull {
            it.prayer == prayer && it.eventType == PrayerEventType.ADHAN
        }
        ctx.graph.prayerHistoryRepository.markPrayed(
            prayer = prayer,
            trackingDate = today.today,
            occurrence = occurrence,
            mosqueId = today.mosque?.id,
            placeId = today.place?.id,
            context = context,
            tags = tags,
            note = note
        )
        val savedRecord = ctx.graph.prayerHistoryRepository.historyForDate(today.today).firstOrNull { it.prayer == prayer }
        val undoCallback: (suspend () -> Unit)? = savedRecord?.let { record ->
            { ctx.graph.prayerHistoryRepository.undo(record.id) }
        }
        ctx.postMessage(
            "${prayer.title} marked as prayed.",
            false,
            if (savedRecord != null) "Undo" else null,
            undoCallback
        )
    }

    fun undoPrayed(recordId: String) = ctx.action {
        ctx.graph.prayerHistoryRepository.undo(recordId)
        ctx.postMessage("Prayer record removed.", false, null, null)
    }

    fun updateHistoryRecord(record: PrayerHistoryRecord) = ctx.action {
        ctx.graph.prayerHistoryRepository.updateRecord(record)
        ctx.postMessage("Prayer record updated.", false, null, null)
    }

    fun addQada(prayer: PrayerName, date: LocalDate, note: String) = ctx.action {
        ctx.graph.prayerHistoryRepository.addQada(prayer, date, note)
        ctx.postMessage("Qada record added.", false, null, null)
    }

    fun bulkMarkPrayers(date: LocalDate, prayers: Set<PrayerName>, context: String, note: String) = ctx.action {
        if (prayers.isEmpty()) return@action
        val today = ctx.uiState.value.today
        val zone = today?.zone ?: ZoneId.systemDefault()
        val existingPrayers = ctx.graph.prayerHistoryRepository.historyForDate(date).map { it.prayer }.toSet()
        val toAdd = PrayerName.obligatories.filter { it in prayers && it !in existingPrayers }
        if (toAdd.isEmpty()) {
            ctx.postMessage("Selected prayers were already marked for $date.", false, null, null)
            return@action
        }
        val completionInstant = if (date == (today?.today ?: LocalDate.now(zone))) {
            Instant.now()
        } else {
            date.atTime(LocalTime.now(zone)).atZone(zone).toInstant()
        }
        val cleanContext = context.trim().ifBlank { "Mosque" }
        val cleanNote = note.trim()
        toAdd.forEach { prayer ->
            val occurrence = if (date == today?.today) {
                today.occurrences.firstOrNull { it.prayer == prayer && it.eventType == PrayerEventType.ADHAN }
            } else {
                null
            }
            ctx.graph.prayerHistoryRepository.markPrayed(
                prayer = prayer,
                trackingDate = date,
                occurrence = occurrence,
                mosqueId = today?.mosque?.id,
                placeId = today?.place?.id,
                context = cleanContext,
                tags = "",
                note = cleanNote,
                completedAt = completionInstant
            )
        }
        ctx.postMessage("Marked ${toAdd.size} prayer(s) for $date.", false, null, null)
    }

    fun deleteQada(id: String) = ctx.action {
        ctx.graph.prayerHistoryRepository.deleteQada(id)
        ctx.postMessage("Qada record removed.", false, null, null)
    }

    fun adjustQadaRemaining(prayer: PrayerName, delta: Int) = ctx.action {
        if (delta > 0) {
            val anchorDate = ctx.uiState.value.today?.today ?: LocalDate.now()
            ctx.graph.prayerHistoryRepository.addQada(prayer, anchorDate, "Quick log")
            ctx.postMessage("Added 1 ${prayer.title} Qada.", false, null, null)
        } else if (delta < 0) {
            val existing = ctx.uiState.value.qada.firstOrNull { it.prayer == prayer }
            if (existing != null) {
                ctx.graph.prayerHistoryRepository.deleteQada(existing.id)
                ctx.postMessage("Removed 1 ${prayer.title} Qada.", false, null, null)
            } else {
                ctx.postMessage("No ${prayer.title} Qada entries to reduce.", false, null, null)
            }
        }
    }

    fun setQadaEnabled(enabled: Boolean) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setQadaEnabled(enabled)
    }

    suspend fun quranDateKey(settings: QuranSettings, today: TodayContext, now: Instant): LocalDate =
        QuranDayBoundary.dateKeyFor(
            now = now,
            zone = today.zone,
            rule = settings.resetRule,
            customTime = settings.customResetTime,
            todaysFajr = today.resolved[PrayerName.FAJR]?.adhan,
            todaysMaghrib = today.resolved[PrayerName.MAGHRIB]?.adhan
        )

    private suspend fun quranContext(): Pair<QuranSettings, LocalDate> {
        val settings = ctx.graph.settingsRepository.current()
        val snapshot = ctx.graph.mosqueRepository.snapshot()
        val now = Instant.now()
        val today = ctx.graph.prayerScheduleService.buildToday(settings, snapshot, now)
        return settings.quran to quranDateKey(settings.quran, today, now)
    }

    fun addQuranRukus(count: Int, surah: String?, rukuNumber: Int?, note: String) = ctx.action {
        val (_, dateKey) = quranContext()
        val result = ctx.graph.quranRepository.addRukus(
            dateKey = dateKey,
            count = count,
            surah = surah?.trim()?.takeIf { it.isNotEmpty() },
            rukuNumber = rukuNumber,
            note = note
        )
        result.onFailure { ctx.postMessage(it.message ?: "The reading entry could not be saved.", false, null, null) }
    }

    fun undoLastRuku() = ctx.action {
        val removed = ctx.graph.quranRepository.undoLast()
        ctx.postMessage(if (removed != null) "Last reading entry removed." else "There is no reading entry to undo.", false, null, null)
    }

    fun toggleRukuCheckoff(surahName: String, rukuNumber: Int, isChecked: Boolean) = ctx.action {
        val (_, dateKey) = quranContext()
        if (isChecked) {
            ctx.graph.quranRepository.addRukus(
                dateKey = dateKey,
                count = 1,
                surah = surahName,
                rukuNumber = rukuNumber,
                note = "Checked from Ruku checklist"
            )
            ctx.postMessage("Ruku $rukuNumber of $surahName marked read.", false, null, null)
        } else {
            ctx.graph.quranRepository.deleteRukuSession(surahName, rukuNumber)
            ctx.postMessage("Ruku $rukuNumber of $surahName unmarked.", false, null, null)
        }
    }

    fun quickAddRukus(count: Int) = ctx.action {
        val (_, dateKey) = quranContext()
        val result = ctx.graph.quranRepository.addRukus(
            dateKey = dateKey,
            count = count,
            note = "Quick log (+$count)"
        )
        result.fold(
            onSuccess = {
                ctx.postMessage(
                    "Added $count Ruku${if (count > 1) "s" else ""} for today.",
                    false,
                    "Undo",
                    { ctx.graph.quranRepository.undoLast() }
                )
            },
            onFailure = { ctx.postMessage(it.message ?: "Could not log Rukus.", false, null, null) }
        )
    }

    fun setKhatamTargetDate(targetDate: LocalDate) = ctx.action {
        val snapshot = ctx.uiState.value.quran
        val remaining = (QuranStructureData.TOTAL_RUKUS - snapshot.totalCompleted).coerceAtLeast(1)
        val pace = QuranStructureData.calculateRequiredPace(remaining, targetDate = targetDate)
        val current = ctx.graph.settingsRepository.current().quran
        val (_, todayKey) = quranContext()
        ctx.graph.quranRepository.setDailyGoal(pace, todayKey.plusDays(1))
        ctx.graph.settingsRepository.setQuranSettings(current.copy(dailyGoal = pace))
        ctx.postMessage("Khatam target set. Daily goal updated to $pace Rukus per day.", false, null, null)
    }

    fun correctQuranDay(date: LocalDate, newTotal: Int, reason: String) = ctx.action {
        val result = ctx.graph.quranRepository.correctDayTotal(date, newTotal, reason)
        result.fold(
            onSuccess = { ctx.postMessage("Reading day corrected. Ledger recalculated.", false, null, null) },
            onFailure = { ctx.postMessage(it.message ?: "The correction could not be saved.", false, null, null) }
        )
    }

    fun updateQuranSettings(newSettings: QuranSettings) = ctx.action {
        val current = ctx.graph.settingsRepository.current().quran
        val (_, todayKey) = quranContext()
        if (newSettings.dailyGoal != current.dailyGoal) {
            ctx.graph.quranRepository.setDailyGoal(newSettings.dailyGoal, todayKey.plusDays(1))
            ctx.postMessage("Daily goal updated. It applies from the next reading day.", false, null, null)
        }
        ctx.graph.settingsRepository.setQuranSettings(newSettings)
    }

    fun setQuranResetRule(rule: QuranResetRule) = ctx.action {
        val current = ctx.graph.settingsRepository.current().quran
        ctx.graph.settingsRepository.setQuranSettings(current.copy(resetRule = rule))
        ctx.postMessage("Reading-day reset rule updated.", false, null, null)
    }

    fun setQuranCustomResetTime(time: LocalTime) = ctx.action {
        val current = ctx.graph.settingsRepository.current().quran
        ctx.graph.settingsRepository.setQuranSettings(
            current.copy(resetRule = QuranResetRule.CUSTOM_TIME, customResetTime = time)
        )
        ctx.postMessage("Reading-day reset time updated.", false, null, null)
    }

    fun setQuranSurplus(enabled: Boolean) = ctx.action {
        val current = ctx.graph.settingsRepository.current().quran
        ctx.graph.settingsRepository.setQuranSettings(current.copy(surplusCreditEnabled = enabled))
    }

    fun setQuranEditionTotal(total: Int?, label: String) = ctx.action {
        val current = ctx.graph.settingsRepository.current().quran
        ctx.graph.settingsRepository.setQuranSettings(
            current.copy(editionTotalRukus = total, editionLabel = label)
        )
        ctx.postMessage(if (total != null) "Quran edition total saved." else "Overall percentage disabled.", false, null, null)
    }

    fun toggleBookmarkedRuku(rukuKey: String) = ctx.lightweightAction(false) {
        val updated = ctx.graph.settingsRepository.toggleBookmarkedRuku(rukuKey)
        ctx.postMessage(if (updated.bookmarkedRukuKeys.contains(rukuKey)) "Ruku bookmarked." else "Bookmark removed.", false, null, null)
    }

    fun saveRukuNote(rukuKey: String, note: String) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.saveRukuNote(rukuKey, note)
        ctx.postMessage(if (note.isBlank()) "Reflection note removed." else "Reflection note saved.", false, null, null)
    }
}
