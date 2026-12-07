package com.example.ui

import com.example.core.design.AccentPreset
import com.example.core.design.AnimationSetting
import com.example.core.design.GlassDepthPreset
import com.example.core.design.TextScalePreset
import com.example.core.design.ThemeMode
import com.example.core.notifications.OngoingCountdownNotifier
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.DevotionalRoutineTemplates
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.RoutineReminderAnchor
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.domain.model.TasbihHapticMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

internal class AppPreferencesCoordinator(private val ctx: AppCoordinatorContext) {

    fun cycleThemeMode() = ctx.lightweightAction(true) {
        val current = ThemeMode.fromPref(ctx.uiState.value.settings.themeMode)
        val next = current.nextQuickToggle()
        ctx.graph.settingsRepository.setThemeMode(next.prefValue)
        ctx.postMessage("Theme: ${next.label}", false, null, null)
    }

    fun setUse24HourClock(enabled: Boolean) = ctx.action {
        val updated = ctx.graph.settingsRepository.setUse24HourClock(enabled)
        val snapshot = ctx.graph.mosqueRepository.snapshot()
        val today = ctx.graph.prayerScheduleService.buildToday(updated, snapshot, Instant.now())
        runCatching { OngoingCountdownNotifier(ctx.application).sync(today, updated) }
        ctx.refreshWidgetsSafely()
        ctx.postMessage(if (enabled) "Switched to 24-hour clock format." else "Switched to 12-hour clock format.", false, null, null)
    }

    fun setOngoingCountdownEnabled(enabled: Boolean) = ctx.action {
        val updated = ctx.graph.settingsRepository.setOngoingCountdownEnabled(enabled)
        val snapshot = ctx.graph.mosqueRepository.snapshot()
        val today = ctx.graph.prayerScheduleService.buildToday(updated, snapshot, Instant.now())
        runCatching { OngoingCountdownNotifier(ctx.application).sync(today, updated) }
        ctx.postMessage(
            if (enabled) "Next-prayer status countdown enabled." else "Next-prayer status countdown turned off.",
            false, null, null
        )
    }

    fun toggleFastingDate(dateIso: String) = ctx.lightweightAction(false) {
        val updated = ctx.graph.settingsRepository.toggleFastingDate(dateIso)
        ctx.postMessage(if (updated.fastingDates.contains(dateIso)) "Fast logged for $dateIso." else "Fast log removed.", false, null, null)
    }

    fun savePersonalDua(entry: PersonalDuaEntry) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.savePersonalDua(entry)
        ctx.postMessage("Personal Du‘a saved.", false, null, null)
    }

    fun deletePersonalDua(id: String) = ctx.lightweightAction(false) {
        val prev = ctx.uiState.value.settings.personalDuas.firstOrNull { it.id == id }
        ctx.graph.settingsRepository.deletePersonalDua(id)
        if (prev != null) {
            ctx.postMessage("Personal Du‘a deleted.", false, "Undo") { ctx.graph.settingsRepository.savePersonalDua(prev) }
        } else {
            ctx.postMessage("Personal Du‘a deleted.", false, null, null)
        }
    }

    fun incrementTasbih() = ctx.lightweightAction(false) {
        val anchorDate = ctx.uiState.value.today?.today ?: LocalDate.now()
        ctx.graph.settingsRepository.incrementTasbih(anchorDate.toString())
    }

    fun incrementTasbihFromVolumeKey() {
        if (!ctx.uiState.value.settings.volumeKeyTasbihEnabled) return
        val anchorDate = ctx.uiState.value.today?.today ?: LocalDate.now()
        ctx.scope.launch(ctx.exceptionGuard) {
            withContext(Dispatchers.IO) {
                ctx.graph.settingsRepository.incrementTasbih(anchorDate.toString())
            }
        }
    }

    fun resetTasbih() = ctx.lightweightAction(false) {
        val prevCount = ctx.uiState.value.settings.tasbihCount
        val prevRounds = ctx.uiState.value.settings.tasbihRounds
        ctx.graph.settingsRepository.resetTasbih()
        if (prevCount > 0 || prevRounds > 0) {
            ctx.postMessage("Tasbih counter reset", false, "Undo") {
                ctx.graph.settingsRepository.restoreTasbihSnapshot(prevCount, prevRounds)
            }
        }
    }

    fun completeOnboarding(onDone: () -> Unit = {}) = ctx.action {
        ctx.graph.settingsRepository.setOnboardingComplete()
        ctx.graph.rebuildCoordinator.rebuild("Onboarding complete")
        ctx.postMessage("Setup saved. You can change everything later in More.", false, null, null)
        withContext(Dispatchers.Main) { onDone() }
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
        useCalculatedFallback: Boolean,
        onDone: () -> Unit = {}
    ) = ctx.action {
        if (mosque != null) {
            ctx.graph.mosqueRepository.upsertMosque(mosque)
            val hasTimes = scheduleEntries.any { !it.adhan.isNullOrBlank() || !it.iqamah.isNullOrBlank() }
            if (hasTimes) {
                val now = System.currentTimeMillis()
                val schedule = MosqueSchedule(
                    id = UUID.randomUUID().toString(),
                    mosqueId = mosque.id,
                    kind = ScheduleKind.FIXED,
                    label = "Initial timetable",
                    createdAt = now,
                    updatedAt = now
                )
                ctx.graph.mosqueRepository.saveSchedule(
                    mosqueId = mosque.id,
                    schedule = schedule,
                    entries = scheduleEntries.map { it.copy(scheduleId = schedule.id) },
                    confirmIqamahBeforeAdhan = true
                )
            }
        }
        if (place != null) {
            ctx.graph.mosqueRepository.upsertPlace(place.copy(mosqueProfileId = mosque?.id ?: place.mosqueProfileId))
        }
        if (useCalculatedFallback) {
            ctx.graph.settingsRepository.setManualSelection(null, null)
        } else {
            when (mode) {
                LocationMode.MANUAL -> ctx.graph.settingsRepository.setManualSelection(mosque?.id, place?.id)
                LocationMode.AUTOMATIC -> ctx.graph.settingsRepository.setAutomaticLocationEnabled(true)
                LocationMode.TEMPORARY -> {
                    val tempMosqueId = mosque?.id
                    if (tempMosqueId != null) {
                        ctx.graph.settingsRepository.setTemporarySelection(
                            mosqueId = tempMosqueId,
                            placeId = place?.id,
                            durationHours = 2
                        )
                    } else {
                        ctx.graph.settingsRepository.setManualSelection(null, place?.id)
                    }
                }
            }
        }
        ctx.graph.settingsRepository.setRemindersEnabled(remindersEnabled)
        ctx.graph.settingsRepository.setSilenceSettings(silenceEnabled, silenceMinutes)
        if (automaticSwitching) {
            ctx.graph.settingsRepository.setAutomaticLocationEnabled(true)
        }
        ctx.graph.settingsRepository.setOnboardingComplete()
        ctx.graph.rebuildCoordinator.rebuild("Onboarding complete")
        ctx.postMessage("Setup saved. Everything can be changed later in More.", false, null, null)
        withContext(Dispatchers.Main) { onDone() }
    }

    fun setThemeMode(mode: String) = ctx.lightweightAction(true) { ctx.graph.settingsRepository.setThemeMode(mode) }
    fun setScheduledDarkHours(startMinutes: Int, endMinutes: Int) = ctx.lightweightAction(true) {
        ctx.graph.settingsRepository.setScheduledDarkHours(startMinutes, endMinutes)
        ctx.postMessage("Scheduled dark hours updated.", false, null, null)
    }
    fun setWarmNightTint(enabled: Boolean) = ctx.lightweightAction(true) { ctx.graph.settingsRepository.setWarmNightTint(enabled) }
    fun setCelestialBackdrop(enabled: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setCelestialBackdrop(enabled) }
    fun setAnimationSetting(setting: AnimationSetting) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setAnimationSetting(setting) }
    fun setDynamicColor(enabled: Boolean) = ctx.lightweightAction(true) { ctx.graph.settingsRepository.setDynamicColor(enabled) }
    fun setAccentPreset(preset: AccentPreset) = ctx.lightweightAction(true) { ctx.graph.settingsRepository.setAccentPreset(preset) }
    fun setHighContrastGlass(enabled: Boolean) = ctx.lightweightAction(true) { ctx.graph.settingsRepository.setHighContrastGlass(enabled) }
    fun setTextScalePreset(preset: TextScalePreset) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setTextScalePreset(preset) }
    fun setColorBlindSafeMarkers(enabled: Boolean) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setColorBlindSafeMarkers(enabled)
        ctx.postMessage(if (enabled) "Color-blind safe shape markers enabled on charts and calendars." else "Color-blind safe shape markers turned off.", false, null, null)
    }
    fun setQuickSettingsTileAction(tileAction: QuickSettingsTileAction) = ctx.lightweightAction(true) {
        ctx.graph.settingsRepository.setQuickSettingsTileAction(tileAction)
        ctx.postMessage("Quick Settings tile tap set to: ${tileAction.label}.", false, null, null)
    }
    fun setHapticsEnabled(enabled: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setHapticsEnabled(enabled) }
    fun setSetupChecklistDismissed(dismissed: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setSetupChecklistDismissed(dismissed) }
    fun setSkyPhaseBackdropEnabled(enabled: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setSkyPhaseBackdropEnabled(enabled) }
    fun setGlassDepthPreset(preset: GlassDepthPreset) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setGlassDepthPreset(preset) }
    fun setGeometricAccentsEnabled(enabled: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setGeometricAccentsEnabled(enabled) }
    fun setCompactPrayerRows(compact: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setCompactPrayerRows(compact) }
    fun setTodayToolsExpanded(expanded: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setTodayToolsExpanded(expanded) }
    fun setFastingModeEnabled(enabled: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setFastingModeEnabled(enabled) }
    fun toggleJumuahItem(dateIso: String, itemId: String) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.toggleJumuahItem(dateIso, itemId) }
    fun incrementAdhkar(dateIso: String, itemId: String, target: Int) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.incrementAdhkar(dateIso, itemId, target) }
    fun resetAdhkarDay(dateIso: String) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.resetAdhkarDay(dateIso)
        ctx.postMessage("Today's Adhkar counters reset.", false, null, null)
    }
    fun togglePersonalDuaFavorite(id: String) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.togglePersonalDuaFavorite(id) }
    fun toggleStudiedAsma(number: Int) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.toggleStudiedAsma(number) }
    fun togglePinnedMoreRoute(route: String) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.togglePinnedMoreRoute(route) }
    fun setVolumeKeyTasbihEnabled(enabled: Boolean) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setVolumeKeyTasbihEnabled(enabled)
        ctx.postMessage(if (enabled) "Volume buttons will count dhikr while Tasbih is open." else "Volume-button counting turned off.", false, null, null)
    }
    fun setTasbihTarget(target: Int) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setTasbihTarget(target) }
    fun setTasbihPhraseIndex(index: Int) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setTasbihPhraseIndex(index) }
    fun setTasbihHapticMode(mode: TasbihHapticMode) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setTasbihHapticMode(mode) }
    fun selectCustomTasbihPreset(presetId: String) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.selectCustomTasbihPreset(presetId) }
    fun saveCustomTasbihPreset(preset: CustomTasbihPreset) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.saveCustomTasbihPreset(preset)
        ctx.postMessage("Custom dhikr preset saved.", false, null, null)
    }
    fun deleteCustomTasbihPreset(presetId: String) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.deleteCustomTasbihPreset(presetId)
        ctx.postMessage("Custom dhikr preset deleted.", false, null, null)
    }
    fun setSpokenAnnouncements(enabled: Boolean) = ctx.lightweightAction(false) { ctx.graph.settingsRepository.setSpokenAnnouncements(enabled) }
    fun setFridayReminders(enabled: Boolean) = ctx.action {
        ctx.graph.settingsRepository.setFridayReminders(enabled)
        ctx.graph.rebuildCoordinator.rebuild("Friday reminder setting")
    }
    fun setFridayModeHighlight(enabled: Boolean) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setFridayModeHighlight(enabled)
        ctx.postMessage(if (enabled) "Friday Jumu'ah mode highlights enabled." else "Friday Jumu'ah mode highlights turned off.", false, null, null)
    }
    fun setZakatConfig(standard: String, goldPrice: String, silverPrice: String, fidyahCost: String, currencyCode: String = "") = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setZakatConfig(standard, goldPrice, silverPrice, fidyahCost, currencyCode)
        ctx.postMessage("Zakat & Fidyah rate assumptions saved locally.", false, null, null)
    }
    fun setWidgetDisplayOptions(showIqamah: Boolean, showHijri: Boolean) = ctx.lightweightAction(true) {
        ctx.graph.settingsRepository.setWidgetDisplayOptions(showIqamah, showHijri)
        ctx.postMessage("Widget display preferences updated.", false, null, null)
    }
    fun setSelectionThresholds(maxDistanceMeters: Double, accuracyMeters: Float, dwellSeconds: Long, marginMeters: Double, maxFixAgeSeconds: Long) = ctx.action {
        ctx.graph.settingsRepository.setSelectionThresholds(maxDistanceMeters, accuracyMeters, dwellSeconds, marginMeters, maxFixAgeSeconds)
        ctx.postMessage("Location thresholds saved.", false, null, null)
    }
    fun setSnoozeMinutes(minutes: Int) = ctx.lightweightAction(false) {
        val clamped = minutes.coerceIn(1, 60)
        ctx.graph.settingsRepository.setSnoozeMinutes(clamped)
        ctx.postMessage("Notification snooze set to $clamped minute(s).", false, null, null)
    }
    fun setTravelQasrConfig(homePlaceId: String?, thresholdKm: Double, manualTravelMode: Boolean) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setTravelQasrConfig(homePlaceId, thresholdKm, manualTravelMode)
        ctx.postMessage("Travel & Qasr settings saved.", false, null, null)
    }

    fun setPrivacyOptions(
        appLockEnabled: Boolean,
        flagSecureEnabled: Boolean,
        redactNotificationDetails: Boolean
    ) = ctx.action {
        val updated = ctx.graph.settingsRepository.setPrivacyOptions(
            appLockEnabled = appLockEnabled,
            flagSecureEnabled = flagSecureEnabled,
            redactNotificationDetails = redactNotificationDetails
        )
        val snapshot = ctx.graph.mosqueRepository.snapshot()
        val today = ctx.graph.prayerScheduleService.buildToday(updated, snapshot, Instant.now())
        runCatching { OngoingCountdownNotifier(ctx.application).sync(today, updated) }
        ctx.postMessage("Privacy preferences updated.", false, null, null)
    }

    fun toggleTaraweehDate(dateIso: String) = ctx.lightweightAction(false) {
        val updated = ctx.graph.settingsRepository.toggleTaraweehDate(dateIso)
        ctx.postMessage(
            if (dateIso in updated.ramadanTaraweehDates) "Taraweeh logged for $dateIso." else "Taraweeh entry removed.",
            false, null, null
        )
    }

    fun setTaraweehRakaat(rakaat: Int) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setTaraweehRakaat(rakaat)
    }

    fun toggleLastTenDeed(nightKey: String, deedId: String) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.toggleLastTenDeed(nightKey, deedId)
    }

    fun saveDevotionalRoutine(routine: DevotionalRoutine) = ctx.lightweightAction(false) {
        val previous = ctx.uiState.value.settings.devotionalRoutines.firstOrNull { it.id == routine.id }
        ctx.graph.settingsRepository.saveDevotionalRoutine(routine)
        if (routine.reminderAnchor != RoutineReminderAnchor.NONE ||
            (previous != null && previous.reminderAnchor != RoutineReminderAnchor.NONE)
        ) {
            ctx.graph.rebuildCoordinator.rebuild("Routine reminder updated")
        }
        ctx.postMessage("Routine \"${routine.title}\" saved.", false, null, null)
    }

    fun deleteDevotionalRoutine(routineId: String) = ctx.lightweightAction(false) {
        val previous = ctx.uiState.value.settings.devotionalRoutines.firstOrNull { it.id == routineId }
        ctx.graph.settingsRepository.deleteDevotionalRoutine(routineId)
        if (previous != null && previous.reminderAnchor != RoutineReminderAnchor.NONE) {
            ctx.graph.rebuildCoordinator.rebuild("Routine reminder removed")
        }
        ctx.postMessage("Routine removed.", false, null, null)
    }

    fun toggleRoutineStep(dateIso: String, stepKey: String) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.toggleRoutineStep(dateIso, stepKey)
    }

    fun adoptRoutineTemplates() = ctx.lightweightAction(false) {
        val existingIds = ctx.uiState.value.settings.devotionalRoutines.map { it.id }.toSet()
        var added = 0
        DevotionalRoutineTemplates.suggested.forEach { tpl ->
            if (tpl.id !in existingIds) {
                ctx.graph.settingsRepository.saveDevotionalRoutine(tpl)
                added++
            }
        }
        ctx.postMessage(
            if (added > 0) "Added $added starter routine(s)." else "Starter routines are already in your list.",
            false, null, null
        )
    }
}
