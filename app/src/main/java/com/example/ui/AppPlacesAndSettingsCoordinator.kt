package com.example.ui

import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.prayer.CsvImportPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

internal class AppPlacesAndSettingsCoordinator(private val ctx: AppCoordinatorContext) {

    fun refreshLocation(onRetry: suspend () -> Unit): Unit = ctx.action {
        val update = ctx.graph.activeSelection.refreshFromLocation("Manual refresh")
        val isProblem = !update.changed && (update.message.contains("permission", ignoreCase = true) ||
            update.message.contains("disabled", ignoreCase = true) ||
            update.message.contains("unavailable", ignoreCase = true) ||
            update.message.contains("could not", ignoreCase = true))
        if (isProblem) {
            ctx.reportError("Location", update.message, true, "Location refresh needed attention", "Retry GPS", onRetry)
        } else {
            ctx.recordDiagnostic("Location", update.message, false)
            ctx.postMessage(update.message, false, null, null)
        }
        if (update.changed) {
            ctx.graph.rebuildCoordinator.rebuild("Location selection changed")
        }
    }

    fun selectManual(mosqueId: String?, placeId: String?) = ctx.action {
        ctx.graph.settingsRepository.setManualSelection(mosqueId, placeId)
        ctx.graph.rebuildCoordinator.rebuild("Manual mosque selection")
        ctx.postMessage("Manual selection saved.", false, null, null)
    }

    fun selectTemporary(mosqueId: String, placeId: String?, hours: Int) = ctx.action {
        ctx.graph.settingsRepository.setTemporarySelection(mosqueId, placeId, hours)
        ctx.graph.rebuildCoordinator.rebuild("Temporary override started")
        ctx.postMessage("Temporary selection active for $hours hour(s).", false, null, null)
    }

    fun extendTemporarySelection(extraHours: Int) = ctx.action {
        ctx.graph.settingsRepository.extendTemporarySelection(extraHours)
        ctx.graph.rebuildCoordinator.rebuild("Temporary override extended")
        ctx.postMessage("Temporary selection extended by $extraHours hour(s).", false, null, null)
    }

    fun clearTemporarySelection() = ctx.action {
        ctx.graph.settingsRepository.clearTemporarySelection()
        ctx.graph.rebuildCoordinator.rebuild("Temporary override cleared")
        ctx.postMessage("Temporary selection cleared.", false, null, null)
    }

    fun returnToAutomatic() = ctx.action {
        ctx.graph.settingsRepository.setAutomaticLocationEnabled(true)
        val update = ctx.graph.activeSelection.refreshFromLocation("Returned to automatic")
        ctx.graph.rebuildCoordinator.rebuild("Automatic mode")
        ctx.postMessage(update.message, false, null, null)
    }

    fun setConvenienceMode(mode: LocationMode) = ctx.action {
        ctx.graph.settingsRepository.setLocationMode(mode)
        ctx.graph.rebuildCoordinator.rebuild("Location mode changed")
    }

    fun useCalculatedForCurrentLocation() = ctx.action {
        ctx.graph.settingsRepository.setManualSelection(null, null)
        ctx.graph.rebuildCoordinator.rebuild("Travel / calculated mode")
        ctx.postMessage("Using calculated times for your current location.", false, null, null)
    }

    fun enableAutomaticSwitching() = ctx.action {
        ctx.graph.settingsRepository.setAutomaticLocationEnabled(true)
        val update = ctx.graph.activeSelection.refreshFromLocation("Automatic switching enabled")
        if (ctx.graph.locationRepository.hasBackgroundLocationPermission()) {
            val result = ctx.graph.geofenceManager.sync(
                ctx.graph.mosqueRepository.snapshot().places,
                hasBackgroundPermission = true
            )
            if (result.isFailure) {
                ctx.postMessage("Geofences could not be registered. Manual selection still works.", false, null, null)
            }
        }
        ctx.graph.rebuildCoordinator.rebuild("Automatic switching")
        ctx.postMessage(update.message, false, null, null)
    }

    fun syncGeofences() = ctx.action {
        val result = ctx.graph.geofenceManager.sync(
            ctx.graph.mosqueRepository.snapshot().places,
            ctx.graph.locationRepository.hasBackgroundLocationPermission()
        )
        ctx.postMessage(
            result.fold(
                onSuccess = { count -> "$count saved place boundary(ies) registered." },
                onFailure = { it.message ?: "Geofences could not be registered." }
            ),
            false, null, null
        )
    }

    fun savePlace(place: SavedPlace) = ctx.action {
        ctx.graph.mosqueRepository.upsertPlace(place)
        ctx.graph.rebuildCoordinator.rebuild("Saved place updated")
        ctx.postMessage("Place saved.", false, null, null)
    }

    fun deletePlace(placeId: String) = ctx.action {
        val deleted = ctx.uiState.value.snapshot.place(placeId)
        ctx.graph.mosqueRepository.deletePlace(placeId)
        ctx.graph.rebuildCoordinator.rebuild("Saved place deleted")
        if (deleted != null) {
            ctx.postMessage("Place deleted.", false, "Undo") {
                ctx.graph.mosqueRepository.upsertPlace(deleted)
                ctx.graph.rebuildCoordinator.rebuild("Saved place restored")
            }
        } else {
            ctx.postMessage("Place deleted.", false, null, null)
        }
    }

    fun saveMosque(mosque: MosqueProfile) = ctx.action {
        val previous = ctx.uiState.value.snapshot.mosque(mosque.id)
        ctx.graph.mosqueRepository.upsertMosque(mosque)
        ctx.graph.rebuildCoordinator.rebuild("Mosque profile saved")
        if (previous != null && previous.isEnabled && !mosque.isEnabled) {
            ctx.postMessage("${mosque.name} disabled.", false, "Undo") {
                ctx.graph.mosqueRepository.upsertMosque(previous)
                ctx.graph.rebuildCoordinator.rebuild("Mosque re-enabled")
            }
        } else {
            ctx.postMessage("Mosque profile saved.", false, null, null)
        }
    }

    fun deleteMosque(mosqueId: String) = ctx.action {
        ctx.graph.mosqueRepository.deleteMosque(mosqueId)
        ctx.graph.rebuildCoordinator.rebuild("Mosque profile deleted")
        ctx.postMessage("Mosque profile and its timetables were deleted.", false, null, null)
    }

    fun duplicateMosque(mosqueId: String) = ctx.action {
        val result = ctx.graph.mosqueRepository.duplicateMosque(mosqueId)
        result.fold(
            onSuccess = {
                ctx.graph.rebuildCoordinator.rebuild("Mosque profile duplicated")
                ctx.postMessage("Mosque profile duplicated with its timetables.", false, null, null)
            },
            onFailure = { err ->
                ctx.reportError("Mosque", err.message ?: "Could not duplicate mosque profile.", false, "Mosque issue", null, null)
            }
        )
    }

    fun saveSchedule(
        mosqueId: String,
        schedule: MosqueSchedule,
        entries: List<ScheduleEntry>,
        confirmIqamahBeforeAdhan: Boolean
    ) = ctx.action {
        val result = ctx.graph.mosqueRepository.saveSchedule(mosqueId, schedule, entries, confirmIqamahBeforeAdhan)
        result.fold(
            onSuccess = {
                val outcome = ctx.graph.rebuildCoordinator.rebuild("Timetable revision $it")
                ctx.postMessage(outcome.message, false, null, null)
            },
            onFailure = { ctx.postMessage(it.message ?: "The timetable could not be saved.", false, null, null) }
        )
    }

    fun deleteSchedule(schedule: MosqueSchedule) = ctx.action {
        ctx.graph.mosqueRepository.deleteSchedule(schedule)
        ctx.graph.rebuildCoordinator.rebuild("Timetable deleted")
        ctx.postMessage("Timetable deleted.", false, null, null)
    }

    fun saveManualOverride(override: ManualOverride) = ctx.action {
        ctx.graph.mosqueRepository.saveManualOverride(override)
        ctx.graph.rebuildCoordinator.rebuild("Manual prayer override")
        val removed = override.adhan == null && override.iqamah == null
        ctx.postMessage(
            if (removed) "Override removed for ${override.date}." else "Override saved for ${override.date}.",
            false,
            null,
            null
        )
    }

    fun clearPastManualOverrides(mosqueId: String, beforeDate: LocalDate = LocalDate.now()) = ctx.action {
        val past = ctx.graph.mosqueRepository.snapshot().overrides
            .filter { it.mosqueId == mosqueId && it.date.isBefore(beforeDate) }
        if (past.isEmpty()) return@action
        past.forEach { ov ->
            ctx.graph.mosqueRepository.saveManualOverride(ov.copy(adhan = null, iqamah = null))
        }
        ctx.graph.rebuildCoordinator.rebuild("Cleared ${past.size} past overrides")
        ctx.postMessage("Cleared ${past.size} past override(s).", false, null, null)
    }

    fun saveReminderPreferences(preferences: List<ReminderPreference>) = ctx.action {
        ctx.graph.mosqueRepository.saveReminderPreferences(preferences)
        ctx.graph.rebuildCoordinator.rebuild("Reminder preferences changed")
        ctx.postMessage("Reminder preferences saved.", false, null, null)
    }

    fun importMosqueCsv(
        mosqueId: String,
        targetSchedule: MosqueSchedule?,
        preview: CsvImportPreview,
        confirmIqamahBeforeAdhan: Boolean
    ) = ctx.action {
        if (preview.isEmpty) {
            ctx.reportError("CSV Import", "No valid prayer times were found in the imported CSV.", false, "CSV Import issue", null, null)
            return@action
        }
        val messages = mutableListOf<String>()
        if (preview.entries.isNotEmpty()) {
            val scheduleId = targetSchedule?.id ?: UUID.randomUUID().toString()
            val schedule = targetSchedule ?: MosqueSchedule(
                id = scheduleId,
                mosqueId = mosqueId,
                kind = ScheduleKind.FIXED,
                label = "CSV Timetable"
            )
            val result = ctx.graph.mosqueRepository.saveSchedule(
                mosqueId = mosqueId,
                schedule = schedule,
                entries = preview.entries.map { it.copy(scheduleId = scheduleId) },
                confirmIqamahBeforeAdhan = confirmIqamahBeforeAdhan
            )
            result.getOrElse { err ->
                ctx.reportError("CSV Import", err.message ?: "Daily CSV entries could not be saved.", false, "CSV Import issue", null, null)
                return@action
            }
            messages += "${preview.entries.size} daily prayers"
        }
        if (preview.overrides.isNotEmpty()) {
            ctx.graph.mosqueRepository.saveManualOverridesBatch(mosqueId, preview.overrides)
            messages += "${preview.overrides.size} dated slot(s)"
        }
        ctx.graph.rebuildCoordinator.rebuild("CSV timetable imported")
        ctx.postMessage("Imported ${messages.joinToString(" and ")}.", false, null, null)
    }

    suspend fun exportMosqueJson(mosqueId: String): String? = withContext(Dispatchers.IO) {
        ctx.graph.mosqueRepository.exportMosqueJson(mosqueId)
    }

    fun importMosqueJson(raw: String) = ctx.action {
        val result = ctx.graph.mosqueRepository.importMosqueJson(raw)
        result.fold(
            onSuccess = {
                ctx.graph.rebuildCoordinator.rebuild("Mosque profile imported")
                ctx.recordDiagnostic("Mosque Import", "Imported mosque timetable profile.", false)
                ctx.postMessage("Mosque profile imported as a new profile.", false, null, null)
            },
            onFailure = {
                ctx.reportError("Mosque Import", it.message ?: "The mosque profile could not be imported.", false, "Mosque Import issue", null, null)
            }
        )
    }

    fun setCalculation(calculation: CalculationSettings) = ctx.action {
        ctx.graph.settingsRepository.setCalculation(calculation)
        val outcome = ctx.graph.rebuildCoordinator.rebuild("Calculation settings changed")
        ctx.postMessage(outcome.message, false, null, null)
    }

    fun applySuggestedCalculationPreset(preset: CalculationPreset, asr: AsrShadowFactor) = ctx.action {
        val updated = CalculationSettings.applyPreset(ctx.uiState.value.settings.calculation, preset).copy(asr = asr)
        ctx.graph.settingsRepository.setCalculation(updated)
        val outcome = ctx.graph.rebuildCoordinator.rebuild("Applied suggested calculation method")
        ctx.postMessage("Applied ${preset.title}. ${outcome.message}", false, null, null)
    }

    fun setHijri(adjustmentDays: Int, sunsetBoundary: Boolean) = ctx.action {
        ctx.graph.settingsRepository.setHijri(adjustmentDays, sunsetBoundary)
        ctx.postMessage("Hijri display settings saved.", false, null, null)
    }


    fun setRemindersEnabled(enabled: Boolean) = ctx.action {
        ctx.graph.settingsRepository.setRemindersEnabled(enabled)
        val outcome = ctx.graph.rebuildCoordinator.rebuild(if (enabled) "Reminders enabled" else "Reminders disabled")
        ctx.postMessage(outcome.message, false, null, null)
    }

    fun onNotificationPermissionResult(granted: Boolean) = ctx.action {
        if (granted) {
            ctx.graph.settingsRepository.setRemindersEnabled(true)
            ctx.graph.rebuildCoordinator.rebuild("Notification permission granted")
            ctx.postMessage("Notifications enabled. Adhan and Iqamah reminders are armed.", false, null, null)
        } else {
            ctx.postMessage("Notification permission denied. Timetables still work; reminders will not appear.", false, null, null)
        }
    }

    fun setReminderSound(mode: ReminderSoundMode, customUri: String?) = ctx.action {
        ctx.graph.settingsRepository.setReminderSound(mode, customUri)
        ctx.graph.rebuildCoordinator.rebuild("Reminder sound changed")
        ctx.postMessage("Reminder sound preference saved.", false, null, null)
    }

    fun setTahajjudReminder(enabled: Boolean, minutesBeforeFajr: Int) = ctx.action {
        ctx.graph.settingsRepository.setTahajjudReminder(enabled, minutesBeforeFajr)
        val outcome = ctx.graph.rebuildCoordinator.rebuild("Tahajjud reminder updated")
        ctx.postMessage(
            if (enabled) {
                val leadText = if (minutesBeforeFajr <= 0) "at the start of the last third of night" else "$minutesBeforeFajr minutes before Fajr"
                "Tahajjud reminder set ($leadText). ${outcome.message}"
            } else {
                "Last-Third-of-Night reminder turned off."
            },
            false, null, null
        )
    }

    fun setAdhkarReminders(morningEnabled: Boolean, morningMinutesAfterFajr: Int, eveningEnabled: Boolean, eveningMinutesAfterAsr: Int) = ctx.action {
        ctx.graph.settingsRepository.setAdhkarReminders(morningEnabled, morningMinutesAfterFajr, eveningEnabled, eveningMinutesAfterAsr)
        val outcome = ctx.graph.rebuildCoordinator.rebuild("Adhkar reminders updated")
        ctx.postMessage("Adhkar reminder schedule updated. ${outcome.message}", false, null, null)
    }

    fun setFastingReminders(enabled: Boolean, suhoorMinutesBeforeFajr: Int) = ctx.action {
        ctx.graph.settingsRepository.setFastingReminders(enabled, suhoorMinutesBeforeFajr)
        val outcome = ctx.graph.rebuildCoordinator.rebuild("Fasting reminders updated")
        ctx.postMessage(
            if (enabled) "Suhoor ($suhoorMinutesBeforeFajr min before Fajr) & Iftar alerts updated. ${outcome.message}" else "Suhoor & Iftar alerts turned off.",
            false, null, null
        )
    }

    fun testReminderSound() {
        if (ctx.audioPlayer.isPlaying.value) {
            ctx.audioPlayer.stop()
            ctx.updateState { it.copy(isAudioPreviewPlaying = false, audioPreviewLabel = null) }
            ctx.postMessage("Audio preview stopped.", false, null, null)
            return
        }
        val settings = ctx.uiState.value.settings
        when (settings.reminderSoundMode) {
            ReminderSoundMode.CUSTOM_AUDIO -> {
                ctx.scope.launch(ctx.exceptionGuard) {
                    val played = withContext(Dispatchers.IO) {
                        runCatching { ctx.audioPlayer.playCustomAudio(settings.customAdhanUri) }.getOrDefault(false)
                    }
                    if (!played) {
                        ctx.reportError("Audio", "Imported Adhan audio could not be played. Choose the audio file again.", false, "Audio issue", null, null)
                    } else {
                        ctx.updateState { it.copy(audioPreviewLabel = "Imported Adhan audio") }
                        ctx.postMessage("Playing your imported Adhan audio.", false, null, null)
                    }
                }
            }
            ReminderSoundMode.SILENT -> ctx.postMessage("Reminder sound is set to silent.", false, null, null)
            ReminderSoundMode.VIBRATE -> ctx.postMessage("Reminder sound is set to vibration only.", false, null, null)
            else -> {
                ctx.scope.launch(ctx.exceptionGuard) {
                    val toneResult = withContext(Dispatchers.IO) { runCatching { ctx.audioPlayer.playShortTone() } }
                    toneResult
                        .onSuccess { ctx.postMessage("Played the system reminder tone.", false, null, null) }
                        .onFailure { ctx.reportError("Audio", "Could not play system notification tone.", false, "Audio issue", null, null) }
                }
            }
        }
    }

    fun setPrayerSilence(enabled: Boolean, minutes: Int) = ctx.action {
        ctx.graph.settingsRepository.setSilenceSettings(enabled, minutes)
        ctx.refreshWidgetsSafely()
        if (enabled && !ctx.graph.silenceManager.hasPolicyAccess()) {
            ctx.postMessage("Do Not Disturb access is needed before automatic silence can work.", false, null, null)
        } else {
            ctx.postMessage("Automatic silence setting saved.", false, null, null)
        }
    }

    fun restoreSilenceNow() = ctx.action {
        val restored = ctx.graph.silenceManager.restoreNow()
        ctx.refreshWidgetsSafely()
        ctx.postMessage(if (restored) "Do Not Disturb state restored." else "There is no app-managed silence to restore.", false, null, null)
    }

    fun rebuildReminders() = ctx.action {
        val outcome = ctx.graph.rebuildCoordinator.rebuild("Manual reminder repair")
        ctx.recordDiagnostic("Reminders", outcome.message, !outcome.succeeded)
        ctx.postMessage(outcome.message, !outcome.succeeded, null, null)
    }

    fun sendTestAlarm(delayMillis: Long) = ctx.action {
        val result = ctx.graph.alarmScheduler.scheduleTestAlarm(delayMillis)
        val now = System.currentTimeMillis()
        result.fold(
            onSuccess = {
                val secs = (delayMillis / 1000L).coerceAtLeast(1L)
                ctx.graph.settingsRepository.setTestAlarmState("Scheduled (${secs}s)", now)
                ctx.recordDiagnostic("Alarm Test", "Test alert armed for ${secs}s from now.", false)
                ctx.postMessage("Test alert scheduled for $secs seconds from now.", false, null, null)
            },
            onFailure = { err ->
                val msg = err.message ?: "Could not schedule a test alert."
                ctx.graph.settingsRepository.setTestAlarmState("Failed: $msg", now)
                ctx.reportError("Alarm Test", msg, false, "Alarm Test issue", null, null)
            }
        )
    }

    fun runDiagnosticsSelfCheck() = ctx.action {
        ctx.refreshFromStorage()
        val s = ctx.uiState.value
        val issues = s.reliabilityIssueCount
        if (issues == 0 && s.settings.lastRebuildSucceeded) {
            ctx.recordDiagnostic("Self-Check", "All channels, storage, and schedules healthy.", false)
            ctx.postMessage("Diagnostics self-check passed with no issues.", false, null, null)
        } else {
            val summary = "$issues reminder or permission check(s) need attention."
            ctx.recordDiagnostic("Self-Check", summary, true)
            ctx.postMessage(summary, true, null, null)
        }
    }

}
