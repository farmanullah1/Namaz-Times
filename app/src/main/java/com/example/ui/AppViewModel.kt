package com.example.ui

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NamazTimesApplication
import com.example.core.notifications.NotificationChannels
import com.example.core.notifications.PrayerChannel
import com.example.core.notifications.ReminderAudioPlayer
import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.data.local.QuranSession
import com.example.data.repository.BackupPreview
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.AppSettings
import com.example.domain.model.CalculationSettings
import com.example.domain.model.HijriInfo
import com.example.domain.model.HijriSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.QuranDayBoundary
import com.example.domain.model.QuranResetRule
import com.example.domain.model.QuranSettings
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.QuranStructureData
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.hijri.HijriDateProvider
import com.example.prayer.TodayContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class UiSnackbarEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val isError: Boolean = false,
    val actionLabel: String? = null,
    val onUndo: (suspend () -> Unit)? = null
)

data class UiErrorState(
    val id: Long = System.nanoTime(),
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val onRetry: (suspend () -> Unit)? = null
)

data class DiagnosticEvent(
    val id: Long = System.nanoTime(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val area: String,
    val message: String,
    val isError: Boolean = false
)

data class AppUiState(
    val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val snapshot: MosqueSnapshot = MosqueSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val today: TodayContext? = null,
    val history: List<PrayerHistoryRecord> = emptyList(),
    val recentHistory: List<PrayerHistoryRecord> = emptyList(),
    val qada: List<QadaRecord> = emptyList(),
    val quran: QuranSnapshot = QuranSnapshot(),
    val quranSessionsToday: List<QuranSession> = emptyList(),
    val markedRukuKeys: Set<String> = emptySet(),
    val hijri: HijriInfo? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val countdownMillis: Long = 0,
    val message: String? = null,
    val snackbarEvent: UiSnackbarEvent? = null,
    val activeErrorBanner: UiErrorState? = null,
    val diagnosticEvents: List<DiagnosticEvent> = emptyList(),
    val exactAlarmAvailable: Boolean = true,
    val notificationsAllowed: Boolean = true,
    val adhanChannelEnabled: Boolean = true,
    val locationPermissionGranted: Boolean = false,
    val backgroundLocationGranted: Boolean = false,
    val locationServicesEnabled: Boolean = false,
    val batteryOptimizationIgnored: Boolean = true,
    val busy: Boolean = false
) {
    val activeMosque: MosqueProfile? get() = today?.mosque
    val activePlace: SavedPlace? get() = today?.place
    val reliabilityIssueCount: Int
        get() {
            var count = 0
            if (settings.remindersNeedRepair) count++
            if (settings.remindersEnabled) {
                if (!notificationsAllowed) count++
                if (!adhanChannelEnabled) count++
                if (!exactAlarmAvailable) count++
                if (!batteryOptimizationIgnored) count++
            }
            return count
        }
    val destinationsNeedingAttention: Set<com.example.navigation.AppDestination>
        get() = if (reliabilityIssueCount > 0) setOf(com.example.navigation.AppDestination.MORE) else emptySet()
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val graph = (application as NamazTimesApplication).graph
    private val hijriProvider = HijriDateProvider()
    private val audioPlayer = ReminderAudioPlayer(application)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var lastReloadedDate: LocalDate? = null

    private val exceptionGuard = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        val msg = throwable.message?.takeIf { it.isNotBlank() } ?: "An unexpected error occurred."
        recordDiagnostic(area = "Runtime", message = msg, isError = true)
        _uiState.update {
            it.copy(
                busy = false,
                loading = false,
                activeErrorBanner = UiErrorState(
                    title = "Something didn't complete",
                    message = msg,
                    actionLabel = "Retry refresh",
                    onRetry = { refreshFromStorage() }
                ),
                snackbarEvent = UiSnackbarEvent(message = msg, isError = true)
            )
        }
    }

    init {
        viewModelScope.launch(exceptionGuard) {
            graph.settingsRepository.settings
                .catch { error ->
                    recordDiagnostic("Settings", error.message ?: "Settings stream error", isError = true)
                }
                .collect { settings ->
                    _uiState.update { it.copy(settings = settings) }
                }
        }
        viewModelScope.launch(exceptionGuard) {
            runCatching { graph.silenceManager.restoreIfDue() }
                .onFailure { recordDiagnostic("Silence", it.message ?: "Could not restore DND", isError = true) }
            runCatching { graph.activeSelection.expireTemporaryIfNeeded() }
                .onSuccess { expired ->
                    if (expired) {
                        _uiState.update { it.copy(message = "The temporary mosque override expired.") }
                    }
                }
            reloadAll()
        }
        viewModelScope.launch(exceptionGuard) { ticker() }
    }

    private suspend fun ticker() {
        while (true) {
            delay(1000)
            try {
                val state = _uiState.value
                val next = state.today?.next?.instant?.toEpochMilli()
                val now = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        nowMillis = now,
                        countdownMillis = next?.minus(now)?.coerceAtLeast(0) ?: 0
                    )
                }
                val today = state.today ?: continue
                val localDate = Instant.ofEpochMilli(now).atZone(today.zone).toLocalDate()
                if (localDate != lastReloadedDate || (next != null && now >= next)) {
                    reloadAll()
                }
                val tempExpiry = state.settings.temporaryExpiresAtMillis
                if (tempExpiry != null && tempExpiry <= now) {
                    graph.activeSelection.expireTemporaryIfNeeded()
                    reloadAll()
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                recordDiagnostic("Ticker", error.message ?: "Timer tick failed", isError = true)
            }
        }
    }

    private fun recordDiagnostic(area: String, message: String, isError: Boolean) {
        _uiState.update { state ->
            val updated = (listOf(DiagnosticEvent(area = area, message = message, isError = isError)) + state.diagnosticEvents).take(15)
            state.copy(diagnosticEvents = updated)
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null, snackbarEvent = null) }

    fun clearErrorBanner() = _uiState.update { it.copy(activeErrorBanner = null) }

    fun triggerErrorBannerRetry() {
        val error = _uiState.value.activeErrorBanner ?: return
        val retry = error.onRetry
        clearErrorBanner()
        if (retry != null) {
            action { retry() }
        }
    }

    fun reportError(
        area: String,
        message: String,
        showBanner: Boolean = false,
        title: String = "$area issue",
        actionLabel: String? = null,
        onRetry: (suspend () -> Unit)? = null
    ) {
        recordDiagnostic(area = area, message = message, isError = true)
        _uiState.update { state ->
            state.copy(
                message = message,
                snackbarEvent = UiSnackbarEvent(message = message, isError = true),
                activeErrorBanner = if (showBanner) {
                    UiErrorState(title = title, message = message, actionLabel = actionLabel, onRetry = onRetry)
                } else {
                    state.activeErrorBanner
                }
            )
        }
    }

    fun reportInfo(message: String) {
        postMessage(message)
    }

    fun triggerUndo(event: UiSnackbarEvent) {
        val callback = event.onUndo ?: return
        action { callback() }
    }

    private fun postMessage(
        message: String,
        isError: Boolean = false,
        actionLabel: String? = null,
        onUndo: (suspend () -> Unit)? = null
    ) {
        _uiState.update {
            it.copy(
                message = message,
                snackbarEvent = UiSnackbarEvent(
                    message = message,
                    isError = isError,
                    actionLabel = actionLabel,
                    onUndo = onUndo
                )
            )
        }
    }

    fun reloadAll(block: suspend () -> Unit = {}) {
        viewModelScope.launch(exceptionGuard) {
            try {
                withContext(Dispatchers.IO) { block() }
                refreshFromStorage()
                _uiState.update { it.copy(activeErrorBanner = null) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                val msg = error.message?.takeIf { it.isNotBlank() } ?: "The app could not refresh its local data."
                reportError(
                    area = "Storage",
                    message = msg,
                    showBanner = true,
                    title = "Could not refresh schedule",
                    actionLabel = "Retry",
                    onRetry = { refreshFromStorage() }
                )
            }
        }
    }

    suspend fun refreshFromStorage() {
        val context = getApplication<Application>()
        val settings = graph.settingsRepository.current()
        val snapshot = graph.mosqueRepository.snapshot()
        val now = Instant.now()
        val today = graph.prayerScheduleService.buildToday(settings, snapshot, now)
        lastReloadedDate = today.today

        val history = graph.prayerHistoryRepository.historyForDate(today.today)
        val recent = graph.prayerHistoryRepository.historyBetween(today.today.minusDays(29), today.today)
        val qada = graph.prayerHistoryRepository.qadaRecords()

        var quranSettings = settings.quran.copy(
            startedOn = settings.quran.startedOn ?: graph.quranRepository.firstSessionDate() ?: today.today
        )
        val goals = graph.quranRepository.goalHistory()
        if (goals.isEmpty() && quranSettings.startedOn != null) {
            graph.quranRepository.setDailyGoal(quranSettings.dailyGoal, quranSettings.startedOn!!)
        }
        if (quranSettings != settings.quran) {
            graph.settingsRepository.setQuranSettings(quranSettings)
        }

        val quranKey = quranDateKey(quranSettings, today, now)
        val quranSnapshot = graph.quranRepository.snapshot(quranKey, quranSettings)
        val sessions = graph.quranRepository.sessionsForDate(quranKey)
        val markedRukus = graph.quranRepository.markedRukuKeys()

        val maghrib = today.resolved[PrayerName.MAGHRIB]?.adhan
        val maghribPassed = maghrib != null && now.isAfter(maghrib)
        val hijri = hijriProvider.hijriFor(
            date = today.today,
            settings = HijriSettings(
                adjustmentDays = settings.hijriAdjustmentDays,
                sunsetBoundary = settings.hijriSunsetBoundary
            ),
            maghribPassed = maghribPassed
        )

        val exactAlarmAvailable = graph.alarmScheduler.canUseExactAlarms()
        val notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val adhanChannel = NotificationChannels.isChannelEnabled(context, PrayerChannel.ADHAN)
        val batteryIgnored = try {
            val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            power?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } catch (error: Exception) {
            true
        }

        _uiState.update {
            it.copy(
                loading = false,
                settings = settings.copy(quran = quranSettings),
                snapshot = snapshot,
                today = today,
                history = history,
                recentHistory = recent,
                qada = qada,
                quran = quranSnapshot,
                quranSessionsToday = sessions,
                markedRukuKeys = markedRukus,
                hijri = hijri,
                nowMillis = now.toEpochMilli(),
                countdownMillis = today.next?.instant?.toEpochMilli()?.minus(now.toEpochMilli())?.coerceAtLeast(0) ?: 0,
                exactAlarmAvailable = exactAlarmAvailable,
                notificationsAllowed = notificationsAllowed,
                adhanChannelEnabled = adhanChannel,
                locationPermissionGranted = graph.locationRepository.hasForegroundLocationPermission(),
                backgroundLocationGranted = graph.locationRepository.hasBackgroundLocationPermission(),
                locationServicesEnabled = graph.locationRepository.isLocationEnabled(),
                batteryOptimizationIgnored = batteryIgnored
            )
        }
    }

    private suspend fun quranDateKey(settings: QuranSettings, today: TodayContext, now: Instant): LocalDate =
        QuranDayBoundary.dateKeyFor(
            now = now,
            zone = today.zone,
            rule = settings.resetRule,
            customTime = settings.customResetTime,
            todaysFajr = today.resolved[PrayerName.FAJR]?.adhan,
            todaysMaghrib = today.resolved[PrayerName.MAGHRIB]?.adhan
        )

    private fun action(block: suspend () -> Unit) {
        viewModelScope.launch(exceptionGuard) {
            _uiState.update { it.copy(busy = true) }
            try {
                block()
                refreshFromStorage()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                val msg = error.message?.takeIf { it.isNotBlank() } ?: "That action could not be completed."
                reportError(area = "Action", message = msg, showBanner = false)
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    // ------------------------------------------------------------------ location & selection

    fun refreshLocation(): Unit = action {
        val update = graph.activeSelection.refreshFromLocation("Manual refresh")
        val isProblem = !update.changed && (update.message.contains("permission", ignoreCase = true) ||
            update.message.contains("disabled", ignoreCase = true) ||
            update.message.contains("unavailable", ignoreCase = true) ||
            update.message.contains("could not", ignoreCase = true))
        if (isProblem) {
            reportError(
                area = "Location",
                message = update.message,
                showBanner = true,
                title = "Location refresh needed attention",
                actionLabel = "Retry GPS",
                onRetry = { refreshLocation() }
            )
        } else {
            recordDiagnostic("Location", update.message, isError = false)
            postMessage(update.message)
        }
        if (update.changed) {
            graph.rebuildCoordinator.rebuild("Location selection changed")
        }
    }

    fun selectManual(mosqueId: String?, placeId: String?) = action {
        graph.settingsRepository.setManualSelection(mosqueId, placeId)
        graph.rebuildCoordinator.rebuild("Manual mosque selection")
        postMessage("Manual selection saved.")
    }

    fun selectTemporary(mosqueId: String, placeId: String?, hours: Int) = action {
        graph.settingsRepository.setTemporarySelection(mosqueId, placeId, hours)
        graph.rebuildCoordinator.rebuild("Temporary override started")
        postMessage("Temporary selection active for $hours hour(s).")
    }

    fun returnToAutomatic() = action {
        graph.settingsRepository.setAutomaticLocationEnabled(true)
        val update = graph.activeSelection.refreshFromLocation("Returned to automatic")
        graph.rebuildCoordinator.rebuild("Automatic mode")
        postMessage(update.message)
    }

    fun setConvenienceMode(mode: LocationMode) = action {
        graph.settingsRepository.setLocationMode(mode)
        graph.rebuildCoordinator.rebuild("Location mode changed")
    }

    fun useCalculatedForCurrentLocation() = action {
        graph.settingsRepository.setManualSelection(null, null)
        graph.rebuildCoordinator.rebuild("Travel / calculated mode")
        postMessage("Using calculated times for your current location.")
    }

    fun enableAutomaticSwitching() = action {
        graph.settingsRepository.setAutomaticLocationEnabled(true)
        val update = graph.activeSelection.refreshFromLocation("Automatic switching enabled")
        if (graph.locationRepository.hasBackgroundLocationPermission()) {
            val result = graph.geofenceManager.sync(
                graph.mosqueRepository.snapshot().places,
                hasBackgroundPermission = true
            )
            if (result.isFailure) postMessage("Geofences could not be registered. Manual selection still works.")
        }
        graph.rebuildCoordinator.rebuild("Automatic switching")
        postMessage(update.message)
    }

    fun syncGeofences() = action {
        val result = graph.geofenceManager.sync(
            graph.mosqueRepository.snapshot().places,
            graph.locationRepository.hasBackgroundLocationPermission()
        )
        postMessage(
            result.fold(
                onSuccess = { count -> "$count saved place boundary(ies) registered." },
                onFailure = { it.message ?: "Geofences could not be registered." }
            )
        )
    }

    // ------------------------------------------------------------------ places & mosques

    fun savePlace(place: SavedPlace) = action {
        graph.mosqueRepository.upsertPlace(place)
        graph.rebuildCoordinator.rebuild("Saved place updated")
        postMessage("Place saved.")
    }

    fun deletePlace(placeId: String) = action {
        val deleted = _uiState.value.snapshot.place(placeId)
        graph.mosqueRepository.deletePlace(placeId)
        graph.rebuildCoordinator.rebuild("Saved place deleted")
        if (deleted != null) {
            postMessage("Place deleted.", actionLabel = "Undo") {
                graph.mosqueRepository.upsertPlace(deleted)
                graph.rebuildCoordinator.rebuild("Saved place restored")
            }
        } else {
            postMessage("Place deleted.")
        }
    }

    fun saveMosque(mosque: MosqueProfile) = action {
        val previous = _uiState.value.snapshot.mosque(mosque.id)
        graph.mosqueRepository.upsertMosque(mosque)
        graph.rebuildCoordinator.rebuild("Mosque profile saved")
        if (previous != null && previous.isEnabled && !mosque.isEnabled) {
            postMessage("${mosque.name} disabled.", actionLabel = "Undo") {
                graph.mosqueRepository.upsertMosque(previous)
                graph.rebuildCoordinator.rebuild("Mosque re-enabled")
            }
        } else {
            postMessage("Mosque profile saved.")
        }
    }

    fun deleteMosque(mosqueId: String) = action {
        graph.mosqueRepository.deleteMosque(mosqueId)
        graph.rebuildCoordinator.rebuild("Mosque profile deleted")
        postMessage("Mosque profile and its timetables were deleted.")
    }

    fun saveSchedule(
        mosqueId: String,
        schedule: MosqueSchedule,
        entries: List<ScheduleEntry>,
        confirmIqamahBeforeAdhan: Boolean
    ) = action {
        val result = graph.mosqueRepository.saveSchedule(mosqueId, schedule, entries, confirmIqamahBeforeAdhan)
        result.fold(
            onSuccess = {
                val outcome = graph.rebuildCoordinator.rebuild("Timetable revision $it")
                postMessage(outcome.message)
            },
            onFailure = { postMessage(it.message ?: "The timetable could not be saved.") }
        )
    }

    fun deleteSchedule(schedule: MosqueSchedule) = action {
        graph.mosqueRepository.deleteSchedule(schedule)
        graph.rebuildCoordinator.rebuild("Timetable deleted")
        postMessage("Timetable deleted.")
    }

    fun saveManualOverride(override: ManualOverride) = action {
        graph.mosqueRepository.saveManualOverride(override)
        graph.rebuildCoordinator.rebuild("Manual prayer override")
        postMessage("Override saved for ${override.date}.")
    }

    fun saveReminderPreferences(preferences: List<ReminderPreference>) = action {
        graph.mosqueRepository.saveReminderPreferences(preferences)
        graph.rebuildCoordinator.rebuild("Reminder preferences changed")
        postMessage("Reminder preferences saved.")
    }

    // ------------------------------------------------------------------ prayer history

    fun markPrayed(prayer: PrayerName, context: String, tags: String, note: String) = action {
        val today = _uiState.value.today ?: return@action
        val occurrence = today.occurrences.firstOrNull {
            it.prayer == prayer && it.eventType == PrayerEventType.ADHAN
        }
        graph.prayerHistoryRepository.markPrayed(
            prayer = prayer,
            trackingDate = today.today,
            occurrence = occurrence,
            mosqueId = today.mosque?.id,
            placeId = today.place?.id,
            context = context,
            tags = tags,
            note = note
        )
        val savedRecord = graph.prayerHistoryRepository.historyForDate(today.today).firstOrNull { it.prayer == prayer }
        postMessage(
            message = "${prayer.title} marked as prayed.",
            actionLabel = if (savedRecord != null) "Undo" else null,
            onUndo = savedRecord?.let { record ->
                suspend { graph.prayerHistoryRepository.undo(record.id) }
            }
        )
    }

    fun undoPrayed(recordId: String) = action {
        graph.prayerHistoryRepository.undo(recordId)
        postMessage("Prayer record removed.")
    }

    fun updateHistoryRecord(record: PrayerHistoryRecord) = action {
        graph.prayerHistoryRepository.updateRecord(record)
        postMessage("Prayer record updated.")
    }

    fun addQada(prayer: PrayerName, date: LocalDate, note: String) = action {
        graph.prayerHistoryRepository.addQada(prayer, date, note)
        postMessage("Qada record added.")
    }

    fun bulkMarkPrayers(
        date: LocalDate,
        prayers: Set<PrayerName>,
        context: String = "Mosque",
        note: String = ""
    ) = action {
        if (prayers.isEmpty()) return@action
        val today = _uiState.value.today
        val zone = today?.zone ?: java.time.ZoneId.systemDefault()
        val existingPrayers = graph.prayerHistoryRepository.historyForDate(date)
            .map { it.prayer }
            .toSet()
        val toAdd = PrayerName.obligatories.filter { it in prayers && it !in existingPrayers }
        if (toAdd.isEmpty()) {
            postMessage("Selected prayers were already marked for $date.")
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
                today.occurrences.firstOrNull {
                    it.prayer == prayer && it.eventType == PrayerEventType.ADHAN
                }
            } else {
                null
            }
            graph.prayerHistoryRepository.markPrayed(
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
        postMessage("Marked ${toAdd.size} prayer(s) for $date.")
    }

    fun deleteQada(id: String) = action {
        graph.prayerHistoryRepository.deleteQada(id)
        postMessage("Qada record removed.")
    }

    fun adjustQadaRemaining(prayer: PrayerName, delta: Int) = action {
        if (delta > 0) {
            val anchorDate = _uiState.value.today?.today ?: LocalDate.now()
            graph.prayerHistoryRepository.addQada(prayer, anchorDate, "Quick log")
            postMessage("Added 1 ${prayer.title} Qada.")
        } else if (delta < 0) {
            val existing = _uiState.value.qada.firstOrNull { it.prayer == prayer }
            if (existing != null) {
                graph.prayerHistoryRepository.deleteQada(existing.id)
                postMessage("Removed 1 ${prayer.title} Qada.")
            } else {
                postMessage("No ${prayer.title} Qada entries to reduce.")
            }
        }
    }

    fun setQadaEnabled(enabled: Boolean) = action {
        graph.settingsRepository.setQadaEnabled(enabled)
    }

    // ------------------------------------------------------------------ Quran

    private suspend fun quranContext(): Pair<QuranSettings, LocalDate> {
        val settings = graph.settingsRepository.current()
        val snapshot = graph.mosqueRepository.snapshot()
        val today = graph.prayerScheduleService.buildToday(settings, snapshot, Instant.now())
        return settings.quran to quranDateKey(settings.quran, today, Instant.now())
    }

    fun addQuranRukus(count: Int, surah: String?, rukuNumber: Int?, note: String) = action {
        val (_, dateKey) = quranContext()
        val result = graph.quranRepository.addRukus(
            dateKey = dateKey,
            count = count,
            surah = textOrNull(surah),
            rukuNumber = rukuNumber,
            note = note
        )
        result.onFailure { postMessage(it.message ?: "The reading entry could not be saved.") }
    }

    fun undoLastRuku() = action {
        val removed = graph.quranRepository.undoLast()
        postMessage(if (removed != null) "Last reading entry removed." else "There is no reading entry to undo.")
    }

    fun toggleRukuCheckoff(surahName: String, rukuNumber: Int, isChecked: Boolean) = action {
        val (_, dateKey) = quranContext()
        if (isChecked) {
            graph.quranRepository.addRukus(
                dateKey = dateKey,
                count = 1,
                surah = surahName,
                rukuNumber = rukuNumber,
                note = "Checked from Ruku checklist"
            )
            postMessage("Ruku $rukuNumber of $surahName marked read.")
        } else {
            graph.quranRepository.deleteRukuSession(surahName, rukuNumber)
            postMessage("Ruku $rukuNumber of $surahName unmarked.")
        }
    }

    fun quickAddRukus(count: Int) = action {
        val (_, dateKey) = quranContext()
        val result = graph.quranRepository.addRukus(
            dateKey = dateKey,
            count = count,
            note = "Quick log (+$count)"
        )
        result.fold(
            onSuccess = {
                postMessage(
                    message = "Added $count Ruku${if (count > 1) "s" else ""} for today.",
                    actionLabel = "Undo",
                    onUndo = { graph.quranRepository.undoLast() }
                )
            },
            onFailure = { postMessage(it.message ?: "Could not log Rukus.") }
        )
    }

    fun setKhatamTargetDate(targetDate: LocalDate) = action {
        val snapshot = _uiState.value.quran
        val remaining = (QuranStructureData.TOTAL_RUKUS - snapshot.totalCompleted).coerceAtLeast(1)
        val pace = QuranStructureData.calculateRequiredPace(remaining, targetDate = targetDate)
        val current = graph.settingsRepository.current().quran
        val (_, todayKey) = quranContext()
        graph.quranRepository.setDailyGoal(pace, todayKey.plusDays(1))
        graph.settingsRepository.setQuranSettings(current.copy(dailyGoal = pace))
        postMessage("Khatam target set. Daily goal updated to $pace Rukus per day.")
    }

    fun correctQuranDay(date: LocalDate, newTotal: Int, reason: String) = action {
        val result = graph.quranRepository.correctDayTotal(date, newTotal, reason)
        result.fold(
            onSuccess = { postMessage("Reading day corrected. Ledger recalculated.") },
            onFailure = { postMessage(it.message ?: "The correction could not be saved.") }
        )
    }

    fun updateQuranSettings(newSettings: QuranSettings) = action {
        val current = graph.settingsRepository.current().quran
        val (_, todayKey) = quranContext()
        if (newSettings.dailyGoal != current.dailyGoal) {
            graph.quranRepository.setDailyGoal(newSettings.dailyGoal, todayKey.plusDays(1))
            postMessage("Daily goal updated. It applies from the next reading day.")
        }
        graph.settingsRepository.setQuranSettings(newSettings)
    }

    fun setQuranResetRule(rule: QuranResetRule) = action {
        val current = graph.settingsRepository.current().quran
        graph.settingsRepository.setQuranSettings(current.copy(resetRule = rule))
        postMessage("Reading-day reset rule updated.")
    }

    fun setQuranCustomResetTime(time: LocalTime) = action {
        val current = graph.settingsRepository.current().quran
        graph.settingsRepository.setQuranSettings(
            current.copy(resetRule = QuranResetRule.CUSTOM_TIME, customResetTime = time)
        )
        postMessage("Reading-day reset time updated.")
    }

    fun setQuranSurplus(enabled: Boolean) = action {
        val current = graph.settingsRepository.current().quran
        graph.settingsRepository.setQuranSettings(current.copy(surplusCreditEnabled = enabled))
    }

    fun setQuranEditionTotal(total: Int?, label: String) = action {
        val current = graph.settingsRepository.current().quran
        graph.settingsRepository.setQuranSettings(
            current.copy(editionTotalRukus = total, editionLabel = label)
        )
        postMessage(if (total != null) "Quran edition total saved." else "Overall percentage disabled.")
    }

    // ------------------------------------------------------------------ settings

    fun setCalculation(calculation: CalculationSettings) = action {
        graph.settingsRepository.setCalculation(calculation)
        val outcome = graph.rebuildCoordinator.rebuild("Calculation settings changed")
        postMessage(outcome.message)
    }

    fun setHijri(adjustmentDays: Int, sunsetBoundary: Boolean) = action {
        graph.settingsRepository.setHijri(adjustmentDays, sunsetBoundary)
        postMessage("Hijri display settings saved.")
    }

    fun setThemeMode(mode: String) = action {
        graph.settingsRepository.setThemeMode(mode)
        refreshWidgetsSafely()
    }

    fun cycleThemeMode() = action {
        val current = com.example.core.design.ThemeMode.fromPref(_uiState.value.settings.themeMode)
        val next = current.nextQuickToggle()
        graph.settingsRepository.setThemeMode(next.prefValue)
        refreshWidgetsSafely()
        postMessage("Theme: ${next.label}")
    }

    fun setScheduledDarkHours(startMinutes: Int, endMinutes: Int) = action {
        graph.settingsRepository.setScheduledDarkHours(startMinutes, endMinutes)
        refreshWidgetsSafely()
        postMessage("Scheduled dark hours updated.")
    }

    fun setWarmNightTint(enabled: Boolean) = action {
        graph.settingsRepository.setWarmNightTint(enabled)
        refreshWidgetsSafely()
    }

    fun setCelestialBackdrop(enabled: Boolean) = action {
        graph.settingsRepository.setCelestialBackdrop(enabled)
    }

    fun setUse24HourClock(enabled: Boolean) = action {
        val updated = graph.settingsRepository.setUse24HourClock(enabled)
        val snapshot = graph.mosqueRepository.snapshot()
        val today = graph.prayerScheduleService.buildToday(updated, snapshot, Instant.now())
        runCatching { com.example.core.notifications.OngoingCountdownNotifier(getApplication()).sync(today, updated) }
        refreshWidgetsSafely()
        postMessage(if (enabled) "Switched to 24-hour clock format." else "Switched to 12-hour clock format.")
    }

    fun setOngoingCountdownEnabled(enabled: Boolean) = action {
        val updated = graph.settingsRepository.setOngoingCountdownEnabled(enabled)
        val snapshot = graph.mosqueRepository.snapshot()
        val today = graph.prayerScheduleService.buildToday(updated, snapshot, Instant.now())
        runCatching { com.example.core.notifications.OngoingCountdownNotifier(getApplication()).sync(today, updated) }
        postMessage(
            if (enabled) "Next-prayer status countdown enabled."
            else "Next-prayer status countdown turned off."
        )
    }

    fun setAnimationSetting(setting: com.example.core.design.AnimationSetting) = action {
        graph.settingsRepository.setAnimationSetting(setting)
    }

    fun setDynamicColor(enabled: Boolean) = action {
        graph.settingsRepository.setDynamicColor(enabled)
        refreshWidgetsSafely()
    }

    fun setAccentPreset(preset: com.example.core.design.AccentPreset) = action {
        graph.settingsRepository.setAccentPreset(preset)
        refreshWidgetsSafely()
    }

    fun setHighContrastGlass(enabled: Boolean) = action {
        graph.settingsRepository.setHighContrastGlass(enabled)
        refreshWidgetsSafely()
    }

    fun setTextScalePreset(preset: com.example.core.design.TextScalePreset) = action {
        graph.settingsRepository.setTextScalePreset(preset)
    }

    fun setHapticsEnabled(enabled: Boolean) = action {
        graph.settingsRepository.setHapticsEnabled(enabled)
    }

    fun setSetupChecklistDismissed(dismissed: Boolean) = action {
        graph.settingsRepository.setSetupChecklistDismissed(dismissed)
    }

    fun setSkyPhaseBackdropEnabled(enabled: Boolean) = action {
        graph.settingsRepository.setSkyPhaseBackdropEnabled(enabled)
    }

    fun setGlassDepthPreset(preset: com.example.core.design.GlassDepthPreset) = action {
        graph.settingsRepository.setGlassDepthPreset(preset)
    }

    fun setGeometricAccentsEnabled(enabled: Boolean) = action {
        graph.settingsRepository.setGeometricAccentsEnabled(enabled)
    }

    fun setCompactPrayerRows(compact: Boolean) = action {
        graph.settingsRepository.setCompactPrayerRows(compact)
    }

    fun setTodayToolsExpanded(expanded: Boolean) = action {
        graph.settingsRepository.setTodayToolsExpanded(expanded)
    }

    fun setFastingModeEnabled(enabled: Boolean) = action {
        graph.settingsRepository.setFastingModeEnabled(enabled)
    }

    fun toggleFastingDate(dateIso: String) = action {
        val updated = graph.settingsRepository.toggleFastingDate(dateIso)
        postMessage(
            if (updated.fastingDates.contains(dateIso)) "Fast logged for $dateIso."
            else "Fast log removed."
        )
    }

    fun toggleJumuahItem(dateIso: String, itemId: String) = action {
        graph.settingsRepository.toggleJumuahItem(dateIso, itemId)
    }

    fun incrementAdhkar(dateIso: String, itemId: String, target: Int) = action {
        graph.settingsRepository.incrementAdhkar(dateIso, itemId, target)
    }

    fun resetAdhkarDay(dateIso: String) = action {
        graph.settingsRepository.resetAdhkarDay(dateIso)
        postMessage("Today's Adhkar counters reset.")
    }

    fun toggleStudiedAsma(number: Int) = action {
        graph.settingsRepository.toggleStudiedAsma(number)
    }

    private suspend fun refreshWidgetsSafely() {
        runCatching { com.example.widgets.WidgetUpdateCoordinator(getApplication()).refreshAll() }
        runCatching { com.example.core.notifications.NextPrayerTileService.requestUpdate(getApplication()) }
    }

    fun incrementTasbih() = action {
        graph.settingsRepository.incrementTasbih()
    }

    fun resetTasbih() = action {
        val prevCount = _uiState.value.settings.tasbihCount
        val prevRounds = _uiState.value.settings.tasbihRounds
        graph.settingsRepository.resetTasbih()
        if (prevCount > 0 || prevRounds > 0) {
            postMessage(
                message = "Tasbih counter reset",
                actionLabel = "Undo",
                onUndo = { graph.settingsRepository.restoreTasbihSnapshot(prevCount, prevRounds) }
            )
        }
    }

    fun setTasbihTarget(target: Int) = action {
        graph.settingsRepository.setTasbihTarget(target)
    }

    fun setTasbihPhraseIndex(index: Int) = action {
        graph.settingsRepository.setTasbihPhraseIndex(index)
    }

    fun setTasbihHapticMode(mode: com.example.domain.model.TasbihHapticMode) = action {
        graph.settingsRepository.setTasbihHapticMode(mode)
    }

    fun selectCustomTasbihPreset(presetId: String) = action {
        graph.settingsRepository.selectCustomTasbihPreset(presetId)
    }

    fun saveCustomTasbihPreset(preset: com.example.domain.model.CustomTasbihPreset) = action {
        graph.settingsRepository.saveCustomTasbihPreset(preset)
        postMessage("Custom dhikr preset saved.")
    }

    fun deleteCustomTasbihPreset(presetId: String) = action {
        graph.settingsRepository.deleteCustomTasbihPreset(presetId)
        postMessage("Custom dhikr preset deleted.")
    }

    fun toggleBookmarkedRuku(rukuKey: String) = action {
        val updated = graph.settingsRepository.toggleBookmarkedRuku(rukuKey)
        postMessage(
            if (updated.bookmarkedRukuKeys.contains(rukuKey)) "Ruku bookmarked."
            else "Bookmark removed."
        )
    }

    fun saveRukuNote(rukuKey: String, note: String) = action {
        graph.settingsRepository.saveRukuNote(rukuKey, note)
        postMessage(if (note.isBlank()) "Reflection note removed." else "Reflection note saved.")
    }

    fun setRemindersEnabled(enabled: Boolean) = action {
        graph.settingsRepository.setRemindersEnabled(enabled)
        val outcome = graph.rebuildCoordinator.rebuild(if (enabled) "Reminders enabled" else "Reminders disabled")
        postMessage(outcome.message)
    }

    fun onNotificationPermissionResult(granted: Boolean) = action {
        if (granted) {
            graph.settingsRepository.setRemindersEnabled(true)
            graph.rebuildCoordinator.rebuild("Notification permission granted")
            postMessage("Notifications enabled. Adhan and Iqamah reminders are armed.")
        } else {
            postMessage("Notification permission denied. Timetables still work; reminders will not appear.")
        }
    }

    fun setReminderSound(mode: ReminderSoundMode, customUri: String?) = action {
        graph.settingsRepository.setReminderSound(mode, customUri)
        graph.rebuildCoordinator.rebuild("Reminder sound changed")
        postMessage("Reminder sound preference saved.")
    }

    fun setSpokenAnnouncements(enabled: Boolean) = action {
        graph.settingsRepository.setSpokenAnnouncements(enabled)
    }

    fun setFridayReminders(enabled: Boolean) = action {
        graph.settingsRepository.setFridayReminders(enabled)
        graph.rebuildCoordinator.rebuild("Friday reminder setting")
    }

    fun testReminderSound() {
        val settings = _uiState.value.settings
        when (settings.reminderSoundMode) {
            ReminderSoundMode.CUSTOM_AUDIO -> {
                val played = runCatching { audioPlayer.playCustomAudio(settings.customAdhanUri) }.getOrDefault(false)
                if (!played) reportError("Audio", "Imported Adhan audio could not be played. Choose the audio file again.")
                else postMessage("Playing your imported Adhan audio.")
            }
            ReminderSoundMode.SILENT -> postMessage("Reminder sound is set to silent.")
            ReminderSoundMode.VIBRATE -> postMessage("Reminder sound is set to vibration only.")
            else -> {
                runCatching { audioPlayer.playShortTone() }
                    .onSuccess { postMessage("Played the system reminder tone.") }
                    .onFailure { reportError("Audio", "Could not play system notification tone.") }
            }
        }
    }

    fun setPrayerSilence(enabled: Boolean, minutes: Int) = action {
        graph.settingsRepository.setSilenceSettings(enabled, minutes)
        refreshWidgetsSafely()
        if (enabled && !graph.silenceManager.hasPolicyAccess()) {
            postMessage("Do Not Disturb access is needed before automatic silence can work.")
        } else {
            postMessage("Automatic silence setting saved.")
        }
    }

    fun restoreSilenceNow() = action {
        val restored = graph.silenceManager.restoreNow()
        refreshWidgetsSafely()
        postMessage(if (restored) "Do Not Disturb state restored." else "There is no app-managed silence to restore.")
    }

    fun setSelectionThresholds(
        maxDistanceMeters: Double,
        accuracyMeters: Float,
        dwellSeconds: Long,
        marginMeters: Double,
        maxFixAgeSeconds: Long
    ) = action {
        graph.settingsRepository.setSelectionThresholds(
            maximumNearestDistanceMeters = maxDistanceMeters,
            accuracyMeters = accuracyMeters,
            dwellSeconds = dwellSeconds,
            marginMeters = marginMeters,
            maxFixAgeSeconds = maxFixAgeSeconds
        )
        postMessage("Location thresholds saved.")
    }

    fun rebuildReminders() = action {
        val outcome = graph.rebuildCoordinator.rebuild("Manual reminder repair")
        recordDiagnostic("Reminders", outcome.message, isError = !outcome.succeeded)
        postMessage(outcome.message, isError = !outcome.succeeded)
    }

    fun runDiagnosticsSelfCheck() = action {
        refreshFromStorage()
        val s = _uiState.value
        val issues = s.reliabilityIssueCount
        if (issues == 0 && s.settings.lastRebuildSucceeded) {
            recordDiagnostic("Self-Check", "All channels, storage, and schedules healthy.", isError = false)
            postMessage("Diagnostics self-check passed with no issues.")
        } else {
            val summary = "$issues reminder or permission check(s) need attention."
            recordDiagnostic("Self-Check", summary, isError = true)
            postMessage(summary, isError = true)
        }
    }

    fun refreshPermissions() = action {
        // refreshFromStorage re-reads every system permission state.
    }

    // ------------------------------------------------------------------ backup

    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        graph.backupRepository.exportJson()
    }

    fun previewBackup(raw: String): BackupPreview = graph.backupRepository.preview(raw)

    fun importBackup(raw: String, replace: Boolean, onDone: (Result<BackupPreview>) -> Unit) {
        viewModelScope.launch(exceptionGuard) {
            _uiState.update { it.copy(busy = true) }
            val result = withContext(Dispatchers.IO) {
                graph.backupRepository.import(raw, replace)
            }
            result.fold(
                onSuccess = { preview ->
                    graph.rebuildCoordinator.rebuild("Backup imported")
                    refreshFromStorage()
                    recordDiagnostic("Backup", "Imported ${preview.totalRecords} record(s).", isError = false)
                    postMessage("Imported ${preview.totalRecords} record(s).")
                },
                onFailure = {
                    val msg = it.message ?: "The backup could not be imported."
                    reportError("Backup", msg)
                }
            )
            _uiState.update { it.copy(busy = false) }
            onDone(result)
        }
    }

    fun completeOnboarding() = action {
        graph.settingsRepository.setOnboardingComplete()
        graph.rebuildCoordinator.rebuild("Onboarding complete")
        postMessage("Setup saved. You can change everything later in More.")
    }

    suspend fun exportMosqueJson(mosqueId: String): String? = withContext(Dispatchers.IO) {
        graph.mosqueRepository.exportMosqueJson(mosqueId)
    }

    fun importMosqueJson(raw: String) = action {
        val result = graph.mosqueRepository.importMosqueJson(raw)
        result.fold(
            onSuccess = {
                graph.rebuildCoordinator.rebuild("Mosque profile imported")
                recordDiagnostic("Mosque Import", "Imported mosque timetable profile.", isError = false)
                postMessage("Mosque profile imported as a new profile.")
            },
            onFailure = { reportError("Mosque Import", it.message ?: "The mosque profile could not be imported.") }
        )
    }

    fun finishOnboarding(
        mosque: MosqueProfile?,
        place: SavedPlace?,
        scheduleEntries: List<ScheduleEntry>,
        mode: LocationMode,
        remindersEnabled: Boolean,
        automaticSwitching: Boolean,
        silenceEnabled: Boolean,
        silenceMinutes: Int,
        useCalculatedFallback: Boolean = false
    ) = action {
        if (mosque != null) {
            graph.mosqueRepository.upsertMosque(mosque)
            val hasTimes = scheduleEntries.any { !it.adhan.isNullOrBlank() || !it.iqamah.isNullOrBlank() }
            if (hasTimes) {
                val now = System.currentTimeMillis()
                val schedule = MosqueSchedule(
                    id = java.util.UUID.randomUUID().toString(),
                    mosqueId = mosque.id,
                    kind = com.example.domain.model.ScheduleKind.FIXED,
                    label = "Initial timetable",
                    createdAt = now,
                    updatedAt = now
                )
                graph.mosqueRepository.saveSchedule(
                    mosqueId = mosque.id,
                    schedule = schedule,
                    entries = scheduleEntries.map { it.copy(scheduleId = schedule.id) },
                    confirmIqamahBeforeAdhan = true
                )
            }
        }
        if (place != null) {
            graph.mosqueRepository.upsertPlace(place.copy(mosqueProfileId = mosque?.id ?: place.mosqueProfileId))
        }
        if (useCalculatedFallback) {
            graph.settingsRepository.setManualSelection(null, null)
        } else {
            when (mode) {
                LocationMode.MANUAL -> graph.settingsRepository.setManualSelection(mosque?.id, place?.id)
                LocationMode.AUTOMATIC -> graph.settingsRepository.setAutomaticLocationEnabled(true)
                LocationMode.TEMPORARY -> graph.settingsRepository.setTemporarySelection(
                    mosqueId = mosque?.id ?: return@action,
                    placeId = place?.id,
                    durationHours = 2
                )
            }
        }
        graph.settingsRepository.setRemindersEnabled(remindersEnabled)
        graph.settingsRepository.setSilenceSettings(silenceEnabled, silenceMinutes)
        if (automaticSwitching) {
            graph.settingsRepository.setAutomaticLocationEnabled(true)
        }
        graph.settingsRepository.setOnboardingComplete()
        graph.rebuildCoordinator.rebuild("Onboarding complete")
        postMessage("Setup saved. Everything can be changed later in More.")
    }

    private fun textOrNull(value: String?): String? =
        value?.trim()?.takeIf { it.isNotEmpty() }
}

/**
 * Counts consecutive days with at least one explicitly logged prayer, starting from [anchorDate]
 * (or yesterday if nothing has been logged yet today). Never assumes or invents unmarked days.
 */
fun computePrayerLoggingStreak(
    history: List<PrayerHistoryRecord>,
    anchorDate: LocalDate = LocalDate.now()
): Int {
    if (history.isEmpty()) return 0
    val loggedDates = history.mapTo(HashSet()) { it.trackingDate }
    var cursor = when {
        anchorDate in loggedDates -> anchorDate
        anchorDate.minusDays(1) in loggedDates -> anchorDate.minusDays(1)
        else -> return 0
    }
    var streak = 0
    while (cursor in loggedDates) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}
