package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NamazTimesApplication
import com.example.core.design.AccentPreset
import com.example.core.design.AnimationSetting
import com.example.core.design.GlassDepthPreset
import com.example.core.design.TextScalePreset
import com.example.core.notifications.NextPrayerTileService
import com.example.core.notifications.ReminderAudioPlayer
import com.example.data.local.PrayerHistoryRecord
import com.example.data.repository.AutoBackupSnapshotMeta
import com.example.data.repository.BackupPreview
import com.example.data.repository.BackupRestoreOutcome
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.LocationMode
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.PrayerName
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.QuranResetRule
import com.example.domain.model.QuranSettings
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.TasbihHapticMode
import com.example.domain.model.ZakatSnapshot
import com.example.hijri.HijriDateProvider
import com.example.prayer.CsvImportPreview
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableDay
import com.example.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val graph = (application as NamazTimesApplication).graph
    private val hijriProvider = HijriDateProvider()
    private val audioPlayer = ReminderAudioPlayer(application)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val themeShellState: StateFlow<ThemeShellState> = _uiState
        .map { it.toThemeShellState() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value.toThemeShellState())

    val shellState: StateFlow<AppShellState> = _uiState
        .map { it.toShellState() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value.toShellState())

    val navGateState: StateFlow<NavGateState> = _uiState
        .map { NavGateState(loading = it.loading, onboardingComplete = it.settings.onboardingComplete) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NavGateState(_uiState.value.loading, _uiState.value.settings.onboardingComplete))

    val todayTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toTodaySliceKey() == b.toTodaySliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val qiblaTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toQiblaSliceKey() == b.toQiblaSliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val quranTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toQuranSliceKey() == b.toQuranSliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val placesTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toPlacesSliceKey() == b.toPlacesSliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val historyTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toHistorySliceKey() == b.toHistorySliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val zakatTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toZakatSliceKey() == b.toZakatSliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val moreTabState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toMoreSliceKey() == b.toMoreSliceKey() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _uiState.value)

    val prayerSettingsDetailState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toPrayerSettingsSliceKey() == b.toPrayerSettingsSliceKey() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _uiState.value)

    val systemDetailState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toSystemDetailSliceKey() == b.toSystemDetailSliceKey() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _uiState.value)

    val devotionalDetailState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toDevotionalDetailSliceKey() == b.toDevotionalDetailSliceKey() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _uiState.value)

    val searchOnboardingState: StateFlow<AppUiState> = _uiState
        .distinctUntilChanged { a, b -> a.toSearchOnboardingSliceKey() == b.toSearchOnboardingSliceKey() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _uiState.value)

    private val _isForeground = MutableStateFlow(true)
    private val _clockTick = MutableStateFlow(ClockTick())
    val clockTick: StateFlow<ClockTick> = _clockTick.asStateFlow()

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

    private val coordinatorCtx = AppCoordinatorContext(
        application = application,
        graph = graph,
        hijriProvider = hijriProvider,
        audioPlayer = audioPlayer,
        scope = viewModelScope,
        exceptionGuard = exceptionGuard,
        uiState = _uiState,
        refreshFromStorage = { refreshFromStorage() },
        action = { block -> action(block) },
        lightweightAction = { refreshWidgets, block -> lightweightAction(refreshWidgets, block) },
        postMessage = { msg, err, label, undo -> postMessage(msg, err, label, undo) },
        reportError = { area, msg, banner, title, actionLabel, onRetry ->
            reportError(area, msg, banner, title, actionLabel, onRetry)
        },
        recordDiagnostic = { area, msg, err -> recordDiagnostic(area, msg, err) },
        refreshWidgetsSafely = { refreshWidgetsSafely() }
    )

    private val backupCloud = AppBackupCloudCoordinator(coordinatorCtx)
    private val prayerQuran = AppPrayerQuranCoordinator(coordinatorCtx)
    internal val placesSettings = AppPlacesAndSettingsCoordinator(coordinatorCtx)
    internal val preferences = AppPreferencesCoordinator(coordinatorCtx)
    private val refreshLoader = AppRefreshLoader(coordinatorCtx, prayerQuran, _clockTick)
    private val clockCoordinator = AppClockTickerCoordinator(
        graph = graph,
        uiState = _uiState,
        clockTick = _clockTick,
        isForeground = _isForeground,
        refreshLoader = refreshLoader,
        reloadAll = { reloadAll() },
        recordDiagnostic = ::recordDiagnostic
    )

    init {
        viewModelScope.launch(exceptionGuard) {
            graph.settingsRepository.settings
                .catch { recordDiagnostic("Settings", it.message ?: "Settings stream error", isError = true) }
                .collect { settings -> _uiState.update { it.copy(settings = settings) } }
        }
        viewModelScope.launch(exceptionGuard) {
            graph.zakatRepository.snapshots
                .catch { recordDiagnostic("Zakat", it.message ?: "Zakat snapshot stream error", isError = true) }
                .collect { snapshots -> _uiState.update { it.copy(zakatSnapshots = snapshots) } }
        }
        viewModelScope.launch(exceptionGuard) {
            graph.googleAuthRepository.authState.collect { authState ->
                _uiState.update { it.copy(cloudAuthState = authState) }
            }
        }
        viewModelScope.launch(exceptionGuard) { clockCoordinator.runStartupMaintenance() }
        viewModelScope.launch(exceptionGuard) { clockCoordinator.runTickerLoop() }
        viewModelScope.launch(exceptionGuard) {
            audioPlayer.isPlaying.collect { playing ->
                _uiState.update {
                    it.copy(
                        isAudioPreviewPlaying = playing,
                        audioPreviewLabel = if (playing) it.audioPreviewLabel else null
                    )
                }
            }
        }
    }

    override fun onCleared() {
        audioPlayer.stop()
        super.onCleared()
    }

    fun setForegroundActive(active: Boolean) {
        val wasActive = _isForeground.value
        _isForeground.value = active
        if (active && !wasActive) {
            viewModelScope.launch(exceptionGuard) { clockCoordinator.evaluateClockAndRollovers() }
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
        val retry = _uiState.value.activeErrorBanner?.onRetry
        clearErrorBanner()
        if (retry != null) action { retry() }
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
                activeErrorBanner = if (showBanner) UiErrorState(title = title, message = message, actionLabel = actionLabel, onRetry = onRetry) else state.activeErrorBanner
            )
        }
    }

    fun reportInfo(message: String) = postMessage(message)

    fun triggerUndo(event: UiSnackbarEvent) {
        val callback = event.onUndo ?: return
        action { callback() }
    }

    private fun postMessage(message: String, isError: Boolean = false, actionLabel: String? = null, onUndo: (suspend () -> Unit)? = null) {
        _uiState.update {
            it.copy(message = message, snackbarEvent = UiSnackbarEvent(message = message, isError = isError, actionLabel = actionLabel, onUndo = onUndo))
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
            } catch (error: Throwable) {
                val msg = error.message?.takeIf { it.isNotBlank() } ?: "The app could not refresh its local data."
                reportError("Storage", msg, showBanner = true, title = "Could not refresh schedule", actionLabel = "Retry") { refreshFromStorage() }
            }
        }
    }

    suspend fun refreshFromStorage(): Unit = refreshLoader.refreshFromStorage()

    private fun action(block: suspend () -> Unit) {
        viewModelScope.launch(exceptionGuard) {
            _uiState.update { it.copy(busy = true) }
            try {
                withContext(Dispatchers.IO) { block() }
                refreshFromStorage()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                reportError(area = "Action", message = error.message?.takeIf { it.isNotBlank() } ?: "That action could not be completed.")
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    private fun lightweightAction(refreshWidgets: Boolean = false, block: suspend () -> Unit) {
        viewModelScope.launch(exceptionGuard) {
            try {
                withContext(Dispatchers.IO) { block() }
                if (refreshWidgets) refreshWidgetsSafely()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                reportError(area = "Preferences", message = error.message?.takeIf { it.isNotBlank() } ?: "That preference could not be updated.")
            }
        }
    }

    private suspend fun refreshWidgetsSafely() {
        runCatching { WidgetUpdateCoordinator(getApplication()).refreshAll() }
        runCatching { NextPrayerTileService.requestUpdate(getApplication()) }
    }

    // Location & Selection
    fun refreshLocation(): Unit = placesSettings.refreshLocation { refreshLocation() }
    fun selectManual(mosqueId: String?, placeId: String?) = placesSettings.selectManual(mosqueId, placeId)
    fun selectTemporary(mosqueId: String, placeId: String?, hours: Int) = placesSettings.selectTemporary(mosqueId, placeId, hours)
    fun extendTemporarySelection(extraHours: Int = 2) = placesSettings.extendTemporarySelection(extraHours)
    fun clearTemporarySelection() = placesSettings.clearTemporarySelection()
    fun returnToAutomatic() = placesSettings.returnToAutomatic()
    fun setConvenienceMode(mode: LocationMode) = placesSettings.setConvenienceMode(mode)
    fun useCalculatedForCurrentLocation() = placesSettings.useCalculatedForCurrentLocation()
    fun enableAutomaticSwitching() = placesSettings.enableAutomaticSwitching()
    fun syncGeofences() = placesSettings.syncGeofences()

    // Places, Mosques & Timetables
    fun savePlace(place: SavedPlace) = placesSettings.savePlace(place)
    fun deletePlace(placeId: String) = placesSettings.deletePlace(placeId)
    fun saveMosque(mosque: MosqueProfile) = placesSettings.saveMosque(mosque)
    fun deleteMosque(mosqueId: String) = placesSettings.deleteMosque(mosqueId)
    fun saveSchedule(mosqueId: String, schedule: MosqueSchedule, entries: List<ScheduleEntry>, confirmIqamahBeforeAdhan: Boolean) =
        placesSettings.saveSchedule(mosqueId, schedule, entries, confirmIqamahBeforeAdhan)
    fun deleteSchedule(schedule: MosqueSchedule) = placesSettings.deleteSchedule(schedule)
    fun saveManualOverride(override: ManualOverride) = placesSettings.saveManualOverride(override)
    fun saveReminderPreferences(preferences: List<ReminderPreference>) = placesSettings.saveReminderPreferences(preferences)
    fun buildMonthlyTimetable(startDate: LocalDate = _uiState.value.today?.today ?: LocalDate.now(), days: Int = 30): List<MonthlyTimetableDay> =
        prayerQuran.buildMonthlyTimetable(startDate, days)
    fun exportTimetableCsv(days: Int = 30): String = prayerQuran.exportTimetableCsv(days)
    fun exportTimetableIcs(days: Int = 30, scope: IcsCalendarScope = IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH): String =
        prayerQuran.exportTimetableIcs(days, scope)
    suspend fun exportHistoryCsv(): String = prayerQuran.exportHistoryCsv()
    fun importMosqueCsv(mosqueId: String, targetSchedule: MosqueSchedule?, preview: CsvImportPreview, confirmIqamahBeforeAdhan: Boolean = false) =
        placesSettings.importMosqueCsv(mosqueId, targetSchedule, preview, confirmIqamahBeforeAdhan)
    suspend fun exportMosqueJson(mosqueId: String): String? = placesSettings.exportMosqueJson(mosqueId)
    fun importMosqueJson(raw: String) = placesSettings.importMosqueJson(raw)

    // Prayer History & Qada
    fun markPrayed(prayer: PrayerName, context: String, tags: String, note: String) = prayerQuran.markPrayed(prayer, context, tags, note)
    fun undoPrayed(recordId: String) = prayerQuran.undoPrayed(recordId)
    fun updateHistoryRecord(record: PrayerHistoryRecord) = prayerQuran.updateHistoryRecord(record)
    fun addQada(prayer: PrayerName, date: LocalDate, note: String) = prayerQuran.addQada(prayer, date, note)
    fun bulkMarkPrayers(date: LocalDate, prayers: Set<PrayerName>, context: String = "Mosque", note: String = "") =
        prayerQuran.bulkMarkPrayers(date, prayers, context, note)
    fun deleteQada(id: String) = prayerQuran.deleteQada(id)
    fun adjustQadaRemaining(prayer: PrayerName, delta: Int) = prayerQuran.adjustQadaRemaining(prayer, delta)
    fun setQadaEnabled(enabled: Boolean) = prayerQuran.setQadaEnabled(enabled)

    // Quran Ledger & Checkoff
    fun addQuranRukus(count: Int, surah: String?, rukuNumber: Int?, note: String) = prayerQuran.addQuranRukus(count, surah, rukuNumber, note)
    fun undoLastRuku() = prayerQuran.undoLastRuku()
    fun toggleRukuCheckoff(surahName: String, rukuNumber: Int, isChecked: Boolean) = prayerQuran.toggleRukuCheckoff(surahName, rukuNumber, isChecked)
    fun quickAddRukus(count: Int) = prayerQuran.quickAddRukus(count)
    fun setKhatamTargetDate(targetDate: LocalDate) = prayerQuran.setKhatamTargetDate(targetDate)
    fun correctQuranDay(date: LocalDate, newTotal: Int, reason: String) = prayerQuran.correctQuranDay(date, newTotal, reason)
    fun updateQuranSettings(newSettings: QuranSettings) = prayerQuran.updateQuranSettings(newSettings)
    fun setQuranResetRule(rule: QuranResetRule) = prayerQuran.setQuranResetRule(rule)
    fun setQuranCustomResetTime(time: LocalTime) = prayerQuran.setQuranCustomResetTime(time)
    fun setQuranSurplus(enabled: Boolean) = prayerQuran.setQuranSurplus(enabled)
    fun setQuranEditionTotal(total: Int?, label: String) = prayerQuran.setQuranEditionTotal(total, label)
    fun toggleBookmarkedRuku(rukuKey: String) = prayerQuran.toggleBookmarkedRuku(rukuKey)
    fun saveRukuNote(rukuKey: String, note: String) = prayerQuran.saveRukuNote(rukuKey, note)

    // Settings, Appearance, Devotional Tools & Reminders
    fun setCalculation(calculation: CalculationSettings) = placesSettings.setCalculation(calculation)
    fun applySuggestedCalculationPreset(preset: CalculationPreset, asr: AsrShadowFactor = AsrShadowFactor.STANDARD) =
        placesSettings.applySuggestedCalculationPreset(preset, asr)
    fun setHijri(adjustmentDays: Int, sunsetBoundary: Boolean) = placesSettings.setHijri(adjustmentDays, sunsetBoundary)
    fun setThemeMode(mode: String) = preferences.setThemeMode(mode)
    fun cycleThemeMode() = preferences.cycleThemeMode()
    fun setScheduledDarkHours(startMinutes: Int, endMinutes: Int) = preferences.setScheduledDarkHours(startMinutes, endMinutes)
    fun setWarmNightTint(enabled: Boolean) = preferences.setWarmNightTint(enabled)
    fun setCelestialBackdrop(enabled: Boolean) = preferences.setCelestialBackdrop(enabled)
    fun setUse24HourClock(enabled: Boolean) = preferences.setUse24HourClock(enabled)
    fun setOngoingCountdownEnabled(enabled: Boolean) = preferences.setOngoingCountdownEnabled(enabled)
    fun setAnimationSetting(setting: AnimationSetting) = preferences.setAnimationSetting(setting)
    fun setDynamicColor(enabled: Boolean) = preferences.setDynamicColor(enabled)
    fun setAccentPreset(preset: AccentPreset) = preferences.setAccentPreset(preset)
    fun setHighContrastGlass(enabled: Boolean) = preferences.setHighContrastGlass(enabled)
    fun setTextScalePreset(preset: TextScalePreset) = preferences.setTextScalePreset(preset)
    fun setColorBlindSafeMarkers(enabled: Boolean) = preferences.setColorBlindSafeMarkers(enabled)
    fun setQuickSettingsTileAction(tileAction: QuickSettingsTileAction) = preferences.setQuickSettingsTileAction(tileAction)
    fun setHapticsEnabled(enabled: Boolean) = preferences.setHapticsEnabled(enabled)
    fun setSetupChecklistDismissed(dismissed: Boolean) = preferences.setSetupChecklistDismissed(dismissed)
    fun setSkyPhaseBackdropEnabled(enabled: Boolean) = preferences.setSkyPhaseBackdropEnabled(enabled)
    fun setGlassDepthPreset(preset: GlassDepthPreset) = preferences.setGlassDepthPreset(preset)
    fun setGeometricAccentsEnabled(enabled: Boolean) = preferences.setGeometricAccentsEnabled(enabled)
    fun setCompactPrayerRows(compact: Boolean) = preferences.setCompactPrayerRows(compact)
    fun setTodayToolsExpanded(expanded: Boolean) = preferences.setTodayToolsExpanded(expanded)
    fun setFastingModeEnabled(enabled: Boolean) = preferences.setFastingModeEnabled(enabled)
    fun toggleFastingDate(dateIso: String) = preferences.toggleFastingDate(dateIso)
    fun toggleJumuahItem(dateIso: String, itemId: String) = preferences.toggleJumuahItem(dateIso, itemId)
    fun incrementAdhkar(dateIso: String, itemId: String, target: Int) = preferences.incrementAdhkar(dateIso, itemId, target)
    fun resetAdhkarDay(dateIso: String) = preferences.resetAdhkarDay(dateIso)
    fun savePersonalDua(entry: PersonalDuaEntry) = preferences.savePersonalDua(entry)
    fun togglePersonalDuaFavorite(id: String) = preferences.togglePersonalDuaFavorite(id)
    fun deletePersonalDua(id: String) = preferences.deletePersonalDua(id)
    fun toggleStudiedAsma(number: Int) = preferences.toggleStudiedAsma(number)
    fun togglePinnedMoreRoute(route: String) = preferences.togglePinnedMoreRoute(route)
    fun incrementTasbih() = preferences.incrementTasbih()
    fun incrementTasbihFromVolumeKey() = preferences.incrementTasbihFromVolumeKey()
    fun setVolumeKeyTasbihEnabled(enabled: Boolean) = preferences.setVolumeKeyTasbihEnabled(enabled)
    fun resetTasbih() = preferences.resetTasbih()
    fun setTasbihTarget(target: Int) = preferences.setTasbihTarget(target)
    fun setTasbihPhraseIndex(index: Int) = preferences.setTasbihPhraseIndex(index)
    fun setTasbihHapticMode(mode: TasbihHapticMode) = preferences.setTasbihHapticMode(mode)
    fun selectCustomTasbihPreset(presetId: String) = preferences.selectCustomTasbihPreset(presetId)
    fun saveCustomTasbihPreset(preset: CustomTasbihPreset) = preferences.saveCustomTasbihPreset(preset)
    fun deleteCustomTasbihPreset(presetId: String) = preferences.deleteCustomTasbihPreset(presetId)
    fun setRemindersEnabled(enabled: Boolean) = placesSettings.setRemindersEnabled(enabled)
    fun onNotificationPermissionResult(granted: Boolean) = placesSettings.onNotificationPermissionResult(granted)
    fun setReminderSound(mode: ReminderSoundMode, customUri: String?) = placesSettings.setReminderSound(mode, customUri)
    fun setSpokenAnnouncements(enabled: Boolean) = preferences.setSpokenAnnouncements(enabled)
    fun setFridayReminders(enabled: Boolean) = preferences.setFridayReminders(enabled)
    fun setFridayModeHighlight(enabled: Boolean) = preferences.setFridayModeHighlight(enabled)
    fun setTahajjudReminder(enabled: Boolean, minutesBeforeFajr: Int) = placesSettings.setTahajjudReminder(enabled, minutesBeforeFajr)
    fun setAdhkarReminders(morningEnabled: Boolean, morningMinutesAfterFajr: Int, eveningEnabled: Boolean, eveningMinutesAfterAsr: Int) =
        placesSettings.setAdhkarReminders(morningEnabled, morningMinutesAfterFajr, eveningEnabled, eveningMinutesAfterAsr)
    fun setFastingReminders(enabled: Boolean, suhoorMinutesBeforeFajr: Int) = placesSettings.setFastingReminders(enabled, suhoorMinutesBeforeFajr)
    fun setZakatConfig(standard: String, goldPrice: String, silverPrice: String, fidyahCost: String, currencyCode: String = "") =
        preferences.setZakatConfig(standard, goldPrice, silverPrice, fidyahCost, currencyCode)
    fun setWidgetDisplayOptions(showIqamah: Boolean, showHijri: Boolean) = preferences.setWidgetDisplayOptions(showIqamah, showHijri)
    fun stopAudioPreview() {
        audioPlayer.stop()
        _uiState.update { it.copy(isAudioPreviewPlaying = false, audioPreviewLabel = null) }
    }
    fun testReminderSound() = placesSettings.testReminderSound()
    fun setPrayerSilence(enabled: Boolean, minutes: Int) = placesSettings.setPrayerSilence(enabled, minutes)
    fun restoreSilenceNow() = placesSettings.restoreSilenceNow()
    fun setSelectionThresholds(maxDistanceMeters: Double, accuracyMeters: Float, dwellSeconds: Long, marginMeters: Double, maxFixAgeSeconds: Long) =
        preferences.setSelectionThresholds(maxDistanceMeters, accuracyMeters, dwellSeconds, marginMeters, maxFixAgeSeconds)
    fun rebuildReminders() = placesSettings.rebuildReminders()
    fun sendTestAlarm(delayMillis: Long = 5_000L) = placesSettings.sendTestAlarm(delayMillis)
    fun runDiagnosticsSelfCheck() = placesSettings.runDiagnosticsSelfCheck()
    fun refreshPermissions() = action { }
    fun completeOnboarding() = action {
        graph.settingsRepository.setOnboardingComplete()
        graph.rebuildCoordinator.rebuild("Onboarding complete")
        postMessage("Setup saved. You can change everything later in More.")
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
    ) = preferences.finishOnboarding(mosque, place, scheduleEntries, mode, remindersEnabled, automaticSwitching, silenceEnabled, silenceMinutes, useCalculatedFallback)
    fun setSnoozeMinutes(minutes: Int) = preferences.setSnoozeMinutes(minutes)
    fun setTravelQasrConfig(homePlaceId: String?, thresholdKm: Double, manualTravelMode: Boolean) =
        preferences.setTravelQasrConfig(homePlaceId, thresholdKm, manualTravelMode)

    // Backups, Zakat History & Optional Google/Firestore Cloud Sync
    suspend fun exportBackup(): String = backupCloud.exportBackup()
    fun setAutoBackupConfig(enabled: Boolean, intervalDays: Int) = backupCloud.setAutoBackupConfig(enabled, intervalDays)
    fun createAutoBackupNow(onDone: () -> Unit = {}) = backupCloud.createAutoBackupNow(onDone)
    fun listAutoBackups(): List<AutoBackupSnapshotMeta> = backupCloud.listAutoBackups()
    fun readAutoBackupSnapshot(fileName: String): String? = backupCloud.readAutoBackupSnapshot(fileName)
    fun deleteAutoBackupSnapshot(fileName: String, onDone: () -> Unit = {}) = backupCloud.deleteAutoBackupSnapshot(fileName, onDone)
    fun previewBackup(raw: String): BackupPreview = backupCloud.previewBackup(raw)
    fun importBackup(raw: String, replace: Boolean, onDone: (Result<BackupPreview>) -> Unit) = backupCloud.importBackup(raw, replace, onDone)
    fun importBackupWithOutcome(raw: String, replace: Boolean, onDone: (Result<BackupRestoreOutcome>) -> Unit) =
        backupCloud.importBackupWithOutcome(raw, replace, onDone)
    fun deleteAllLocalData(onDone: () -> Unit = {}) = backupCloud.deleteAllLocalData(onDone)
    fun deleteAllCloudData(onDone: () -> Unit = {}) = backupCloud.deleteAllCloudData(onDone)
    fun setPrivacyOptions(appLockEnabled: Boolean, flagSecureEnabled: Boolean, redactNotificationDetails: Boolean) =
        preferences.setPrivacyOptions(appLockEnabled, flagSecureEnabled, redactNotificationDetails)
    fun saveZakatSnapshot(snapshot: ZakatSnapshot) = backupCloud.saveZakatSnapshot(snapshot)
    fun deleteZakatSnapshot(id: String) = backupCloud.deleteZakatSnapshot(id)
    suspend fun exportEncryptedBackup(passphrase: String): Result<String> = backupCloud.exportEncryptedBackup(passphrase)
    fun isEncryptedBackup(raw: String): Boolean = backupCloud.isEncryptedBackup(raw)
    fun decryptBackup(raw: String, passphrase: String): Result<String> = backupCloud.decryptBackup(raw, passphrase)
    fun signInWithGoogle(activityContext: Context) = backupCloud.signInWithGoogle(activityContext)
    fun signOutGoogle() = backupCloud.signOutGoogle()
    fun syncCloudNow() = backupCloud.syncCloudNow()
}
