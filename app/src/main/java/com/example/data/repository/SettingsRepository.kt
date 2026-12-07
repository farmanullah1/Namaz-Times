package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.CalculationSettings
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.HijriSettings
import com.example.domain.model.LastLocation
import com.example.domain.model.LastSelectionDecision
import com.example.domain.model.LocationMode
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.QuranSettings
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.TasbihHapticMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "namaz_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/**
 * All non-relational preferences, persisted locally in DataStore as one versioned JSON document so
 * updates stay atomic. Every field is restored on app restart and survives backup/restore.
 */
class SettingsRepository(private val context: Context) {

    private val key = stringPreferencesKey("app_settings_v1")

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> SettingsJsonParser.parse(preferences[key]) }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        var result = AppSettings()
        val now = System.currentTimeMillis()
        context.settingsDataStore.edit { preferences ->
            val existing = SettingsJsonParser.parse(preferences[key])
            val next = transform(existing)
            result = if (next.settingsUpdatedAtMillis == existing.settingsUpdatedAtMillis && next != existing) {
                next.copy(settingsUpdatedAtMillis = now)
            } else {
                next
            }
            preferences[key] = SettingsJsonCodec.toJson(result).toString()
        }
        return result
    }

    suspend fun save(settings: AppSettings) {
        context.settingsDataStore.edit { preferences ->
            preferences[key] = SettingsJsonCodec.toJson(settings).toString()
        }
    }

    /** Serializes preferences for a backup file. */
    fun encode(settings: AppSettings): String = SettingsJsonCodec.toJson(settings).toString()

    /** Validates and parses an imported preference document before modifying live state. */
    fun validateEncoded(raw: String): Result<AppSettings> {
        val json = try {
            JSONObject(raw)
        } catch (error: org.json.JSONException) {
            return Result.failure(IllegalArgumentException("The backup settings block is not valid JSON."))
        }
        val version = json.optInt("version", -1)
        if (version != 1) {
            return Result.failure(IllegalArgumentException("Unsupported settings format version ($version)."))
        }
        return Result.success(SettingsJsonParser.parse(raw))
    }

    /** Applies an imported preference document after validating its structure. */
    suspend fun applyEncoded(raw: String): Boolean {
        val parsed = validateEncoded(raw).getOrNull() ?: return false
        save(parsed)
        return true
    }

    suspend fun setOnboardingComplete() = update { it.copy(onboardingComplete = true) }

    suspend fun setThemeMode(mode: String) = update { it.copy(themeMode = mode) }

    suspend fun setScheduledDarkHours(startMinutes: Int, endMinutes: Int) = update {
        it.copy(
            scheduledDarkStartMinutes = startMinutes.coerceIn(0, 1439),
            scheduledDarkEndMinutes = endMinutes.coerceIn(0, 1439)
        )
    }

    suspend fun setWarmNightTint(enabled: Boolean) = update { it.copy(warmNightTintEnabled = enabled) }

    suspend fun setCelestialBackdrop(enabled: Boolean) = update { it.copy(celestialBackdropEnabled = enabled) }

    suspend fun setUse24HourClock(enabled: Boolean) = update { it.copy(use24HourClock = enabled) }

    suspend fun setOngoingCountdownEnabled(enabled: Boolean) = update { it.copy(ongoingCountdownEnabled = enabled) }

    suspend fun setAnimationSetting(setting: com.example.core.design.AnimationSetting) =
        update { it.copy(animationSetting = setting) }

    suspend fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColorEnabled = enabled) }

    suspend fun setAccentPreset(preset: com.example.core.design.AccentPreset) =
        update { it.copy(accentPreset = preset) }

    suspend fun setHighContrastGlass(enabled: Boolean) = update { it.copy(highContrastGlass = enabled) }

    suspend fun setTextScalePreset(preset: com.example.core.design.TextScalePreset) =
        update { it.copy(textScalePreset = preset) }

    suspend fun setHapticsEnabled(enabled: Boolean) = update { it.copy(hapticsEnabled = enabled) }

    suspend fun setSetupChecklistDismissed(dismissed: Boolean) =
        update { it.copy(setupChecklistDismissed = dismissed) }

    suspend fun setSkyPhaseBackdropEnabled(enabled: Boolean) =
        update { it.copy(skyPhaseBackdropEnabled = enabled) }

    suspend fun setGlassDepthPreset(preset: com.example.core.design.GlassDepthPreset) =
        update { it.copy(glassDepthPreset = preset) }

    suspend fun setGeometricAccentsEnabled(enabled: Boolean) =
        update { it.copy(geometricAccentsEnabled = enabled) }

    suspend fun setCompactPrayerRows(compact: Boolean) = update { it.copy(compactPrayerRows = compact) }

    suspend fun setTodayToolsExpanded(expanded: Boolean) = update { it.copy(todayToolsExpanded = expanded) }

    suspend fun setFastingModeEnabled(enabled: Boolean) = update { it.copy(fastingModeEnabled = enabled) }

    suspend fun toggleFastingDate(dateIso: String) = update { s ->
        val updated = if (s.fastingDates.contains(dateIso)) s.fastingDates - dateIso else s.fastingDates + dateIso
        s.copy(fastingDates = updated)
    }

    suspend fun toggleJumuahItem(dateIso: String, itemId: String) = update { s ->
        val currentForDay = if (s.jumuahCheckedDate == dateIso) s.jumuahCheckedIds else emptySet()
        val updated = if (currentForDay.contains(itemId)) currentForDay - itemId else currentForDay + itemId
        s.copy(jumuahCheckedDate = dateIso, jumuahCheckedIds = updated)
    }

    suspend fun incrementAdhkar(dateIso: String, itemId: String, target: Int) = update { s ->
        val baseMap = if (s.adhkarProgressDate == dateIso) s.adhkarCounts else emptyMap()
        val cur = baseMap[itemId] ?: 0
        val next = if (cur >= target) 0 else cur + 1
        s.copy(adhkarProgressDate = dateIso, adhkarCounts = baseMap + (itemId to next))
    }

    suspend fun resetAdhkarDay(dateIso: String) = update {
        it.copy(adhkarProgressDate = dateIso, adhkarCounts = emptyMap())
    }

    suspend fun toggleStudiedAsma(number: Int) = update { s ->
        val updated = if (s.studiedAsmaNumbers.contains(number)) s.studiedAsmaNumbers - number else s.studiedAsmaNumbers + number
        s.copy(studiedAsmaNumbers = updated)
    }

    suspend fun incrementTasbih(dateIso: String = java.time.LocalDate.now().toString()): Pair<AppSettings, Boolean> {
        var reachedTargetNow = false
        val updated = update { s ->
            val (next, hit) = SettingsMutations.incrementTasbih(s, dateIso)
            reachedTargetNow = hit
            next
        }
        return updated to reachedTargetNow
    }

    suspend fun setVolumeKeyTasbihEnabled(enabled: Boolean) = update { it.copy(volumeKeyTasbihEnabled = enabled) }

    suspend fun resetTasbih() = update { it.copy(tasbihCount = 0, tasbihRounds = 0) }

    suspend fun restoreTasbihSnapshot(count: Int, rounds: Int) =
        update { it.copy(tasbihCount = count.coerceAtLeast(0), tasbihRounds = rounds.coerceAtLeast(0)) }

    suspend fun setTasbihTarget(target: Int) = update {
        val clean = target.coerceIn(0, 10_000)
        it.copy(
            tasbihTarget = clean,
            tasbihCount = if (clean > 0 && it.tasbihCount > clean) it.tasbihCount % clean else it.tasbihCount
        )
    }

    suspend fun setTasbihPhraseIndex(index: Int) =
        update { it.copy(tasbihPhraseIndex = index.coerceAtLeast(0), selectedTasbihPresetId = "", tasbihCount = 0) }

    suspend fun setTasbihHapticMode(mode: TasbihHapticMode) = update { it.copy(tasbihHapticMode = mode) }

    suspend fun selectCustomTasbihPreset(presetId: String) = update { s ->
        val preset = s.customTasbihPresets.firstOrNull { it.id == presetId }
        if (preset == null) s else s.copy(selectedTasbihPresetId = preset.id, tasbihTarget = preset.target, tasbihCount = 0)
    }

    suspend fun saveCustomTasbihPreset(preset: CustomTasbihPreset) = update { s ->
        SettingsMutations.saveCustomTasbihPreset(s, preset)
    }

    suspend fun deleteCustomTasbihPreset(presetId: String) = update { s ->
        val filtered = s.customTasbihPresets.filterNot { it.id == presetId }
        val resetSelection = s.selectedTasbihPresetId == presetId
        s.copy(
            customTasbihPresets = filtered,
            selectedTasbihPresetId = if (resetSelection) "" else s.selectedTasbihPresetId,
            tasbihCount = if (resetSelection) 0 else s.tasbihCount
        )
    }

    suspend fun toggleBookmarkedRuku(rukuKey: String) = update { s ->
        SettingsMutations.toggleBookmarkedRuku(s, rukuKey, System.currentTimeMillis())
    }

    suspend fun saveRukuNote(rukuKey: String, note: String) = update { s ->
        SettingsMutations.saveRukuNote(s, rukuKey, note, System.currentTimeMillis())
    }

    suspend fun setCalculation(calculation: CalculationSettings) = update { it.copy(calculation = calculation) }

    suspend fun setHijri(adjustmentDays: Int, sunsetBoundary: Boolean) = update {
        it.copy(
            hijriAdjustmentDays = adjustmentDays.coerceIn(-2, 2),
            hijriSunsetBoundary = sunsetBoundary,
            hijriSource = HijriSettings.SOURCE_UMM_AL_QURA
        )
    }

    suspend fun setLocationMode(mode: LocationMode) = update {
        it.copy(locationMode = mode, temporaryMosqueId = null, temporaryExpiresAtMillis = null)
    }

    suspend fun setManualSelection(mosqueId: String?, placeId: String?) = update {
        it.copy(
            locationMode = LocationMode.MANUAL,
            manualMosqueId = mosqueId,
            manualPlaceId = placeId,
            temporaryMosqueId = null,
            temporaryExpiresAtMillis = null,
            lastSelectionReason = "Manual selection"
        )
    }

    suspend fun setTemporarySelection(mosqueId: String, placeId: String?, durationHours: Int) = update {
        val now = System.currentTimeMillis()
        it.copy(
            locationMode = LocationMode.TEMPORARY,
            temporaryPreviousMode = it.locationMode,
            temporaryMosqueId = mosqueId,
            temporaryExpiresAtMillis = now + durationHours * 60L * 60L * 1000L,
            manualPlaceId = it.manualPlaceId,
            lastSelectionReason = "Temporary override",
            lastAutoPlaceId = placeId
        )
    }

    suspend fun clearTemporarySelection() = update {
        it.copy(locationMode = it.temporaryPreviousMode, temporaryMosqueId = null, temporaryExpiresAtMillis = null)
    }

    suspend fun extendTemporarySelection(extraHours: Int) = update {
        val mosqueId = it.temporaryMosqueId ?: return@update it
        val now = System.currentTimeMillis()
        val base = maxOf(now, it.temporaryExpiresAtMillis ?: now)
        it.copy(
            locationMode = LocationMode.TEMPORARY,
            temporaryMosqueId = mosqueId,
            temporaryExpiresAtMillis = base + extraHours.coerceIn(1, 72) * 60L * 60L * 1000L,
            lastSelectionReason = "Temporary override (+${extraHours.coerceIn(1, 72)}h)"
        )
    }

    suspend fun setAutomaticLocationEnabled(enabled: Boolean) = update {
        it.copy(automaticLocationEnabled = enabled, locationMode = if (enabled) LocationMode.AUTOMATIC else it.locationMode)
    }

    suspend fun saveAutomaticDecision(mosqueId: String?, placeId: String?, reason: String, decision: LastSelectionDecision?) =
        update { it.copy(lastAutoMosqueId = mosqueId, lastAutoPlaceId = placeId, lastSelectionReason = reason, lastDecision = decision) }

    suspend fun saveLastLocation(location: LastLocation) = update { it.copy(lastLocation = location) }

    suspend fun setRemindersEnabled(enabled: Boolean) = update { it.copy(remindersEnabled = enabled) }

    suspend fun setReminderSound(mode: ReminderSoundMode, customUri: String?) =
        update { it.copy(reminderSoundMode = mode, customAdhanUri = customUri) }

    suspend fun setSpokenAnnouncements(enabled: Boolean) = update { it.copy(spokenAnnouncementEnabled = enabled) }

    suspend fun setFridayReminders(enabled: Boolean) = update { it.copy(fridayRemindersEnabled = enabled) }

    suspend fun setFridayModeHighlight(enabled: Boolean) = update { it.copy(fridayModeHighlightEnabled = enabled) }

    suspend fun setTahajjudReminder(enabled: Boolean, minutesBeforeFajr: Int) = update {
        it.copy(tahajjudReminderEnabled = enabled, tahajjudMinutesBeforeFajr = minutesBeforeFajr.coerceIn(0, 120))
    }

    suspend fun setAdhkarReminders(morningEnabled: Boolean, morningAfterFajrMinutes: Int, eveningEnabled: Boolean, eveningAfterAsrMinutes: Int) =
        update {
            it.copy(
                morningAdhkarReminderEnabled = morningEnabled,
                morningAdhkarMinutesAfterFajr = morningAfterFajrMinutes.coerceIn(0, 120),
                eveningAdhkarReminderEnabled = eveningEnabled,
                eveningAdhkarMinutesAfterAsr = eveningAfterAsrMinutes.coerceIn(0, 120)
            )
        }

    suspend fun setFastingReminders(enabled: Boolean, suhoorMinutesBeforeFajr: Int) = update {
        it.copy(fastingRemindersEnabled = enabled, suhoorMinutesBeforeFajr = suhoorMinutesBeforeFajr.coerceIn(5, 120))
    }

    suspend fun setZakatConfig(
        nisabStandard: String,
        goldPricePerGram: String,
        silverPricePerGram: String,
        fidyahMealCost: String,
        currencyCode: String = ""
    ) =
        update {
            it.copy(
                zakatNisabStandard = nisabStandard,
                zakatGoldPricePerGram = goldPricePerGram.trim(),
                zakatSilverPricePerGram = silverPricePerGram.trim(),
                fidyahMealCost = fidyahMealCost.trim(),
                zakatCurrencyCode = currencyCode.trim().uppercase(java.util.Locale.US).take(8)
            )
        }

    suspend fun setWidgetDisplayOptions(showIqamah: Boolean, showHijri: Boolean) =
        update { it.copy(widgetShowIqamah = showIqamah, widgetShowHijri = showHijri) }

    suspend fun setAutoBackupConfig(enabled: Boolean, intervalDays: Int) =
        update { it.copy(autoBackupEnabled = enabled, autoBackupIntervalDays = intervalDays.coerceIn(1, 30)) }

    suspend fun recordAutoBackup(timestampMillis: Long) = update { it.copy(lastAutoBackupMillis = timestampMillis) }

    suspend fun savePersonalDua(entry: PersonalDuaEntry) = update { s ->
        SettingsMutations.savePersonalDua(s, entry, System.currentTimeMillis())
    }

    suspend fun togglePersonalDuaFavorite(id: String) = update { s ->
        val now = System.currentTimeMillis()
        s.copy(personalDuas = s.personalDuas.map { dua -> if (dua.id == id) dua.copy(isFavorite = !dua.isFavorite, updatedAtMillis = now) else dua })
    }

    suspend fun deletePersonalDua(id: String) = update { s ->
        SettingsMutations.deletePersonalDua(s, id, System.currentTimeMillis())
    }

    suspend fun setQuickSettingsTileAction(action: QuickSettingsTileAction) =
        update { it.copy(quickSettingsTileAction = action) }

    suspend fun setColorBlindSafeMarkers(enabled: Boolean) = update { it.copy(colorBlindSafeMarkers = enabled) }

    suspend fun setQuranSettings(settings: QuranSettings) = update { it.copy(quran = settings) }

    suspend fun setQadaEnabled(enabled: Boolean) = update { it.copy(qadaEnabled = enabled) }

    suspend fun togglePinnedMoreRoute(route: String) = update { s ->
        val updated = if (s.pinnedMoreRoutes.contains(route)) s.pinnedMoreRoutes - route else s.pinnedMoreRoutes + route
        s.copy(pinnedMoreRoutes = updated)
    }

    suspend fun setSilenceSettings(enabled: Boolean, minutes: Int) =
        update { it.copy(prayerSilenceEnabled = enabled, prayerSilenceMinutes = minutes.coerceIn(1, 60)) }

    suspend fun setDndState(previousFilter: Int?, silencedAt: Long?, restoreAt: Long?) =
        update { it.copy(previousDndFilter = previousFilter, dndSilencedAtMillis = silencedAt, dndRestoreAtMillis = restoreAt) }

    suspend fun setSelectionThresholds(
        maximumNearestDistanceMeters: Double,
        accuracyMeters: Float,
        dwellSeconds: Long,
        marginMeters: Double,
        maxFixAgeSeconds: Long
    ) = update {
        val safeMaxDist = if (maximumNearestDistanceMeters.isFinite()) {
            maximumNearestDistanceMeters.coerceIn(100.0, 200_000.0)
        } else {
            it.maximumNearestDistanceMeters
        }
        val safeAcc = if (accuracyMeters.isFinite()) accuracyMeters.coerceIn(10f, 5_000f) else it.accuracyThresholdMeters
        val safeMargin = if (marginMeters.isFinite()) marginMeters.coerceIn(0.0, 1_000.0) else it.boundaryMarginMeters
        it.copy(
            maximumNearestDistanceMeters = safeMaxDist,
            accuracyThresholdMeters = safeAcc,
            dwellSeconds = dwellSeconds.coerceIn(0L, 600L),
            boundaryMarginMeters = safeMargin,
            maxFixAgeSeconds = maxFixAgeSeconds.coerceIn(15L, 900L)
        )
    }

    suspend fun setRebuildState(successfulAt: Long?, reason: String, succeeded: Boolean, needsRepair: Boolean) = update {
        it.copy(
            lastSuccessfulRebuildMillis = successfulAt,
            lastRebuildReason = reason,
            lastRebuildSucceeded = succeeded,
            remindersNeedRepair = needsRepair
        )
    }

    suspend fun setSnoozeMinutes(minutes: Int) = update { it.copy(snoozeMinutes = minutes.coerceIn(1, 60)) }

    suspend fun setTravelQasrConfig(homePlaceId: String?, thresholdKm: Double, manualTravelMode: Boolean) = update {
        val safeThreshold = if (thresholdKm.isFinite()) thresholdKm.coerceIn(10.0, 500.0) else it.qasrThresholdKm
        it.copy(homePlaceId = homePlaceId, qasrThresholdKm = safeThreshold, manualTravelMode = manualTravelMode)
    }

    suspend fun setCloudSyncTimestamp(timestampMillis: Long?) =
        update { it.copy(lastCloudSyncMillis = timestampMillis, settingsUpdatedAtMillis = it.settingsUpdatedAtMillis) }

    suspend fun setTestAlarmState(status: String, timestampMillis: Long) = update {
        it.copy(lastTestAlarmStatus = status, lastTestAlarmAtMillis = timestampMillis, settingsUpdatedAtMillis = it.settingsUpdatedAtMillis)
    }

    suspend fun setPrivacyOptions(appLockEnabled: Boolean, flagSecureEnabled: Boolean, redactNotificationDetails: Boolean) =
        update { it.copy(appLockEnabled = appLockEnabled, flagSecureEnabled = flagSecureEnabled, redactNotificationDetails = redactNotificationDetails) }

    suspend fun recordAutoBackupOutcome(timestampMillis: Long?, errorMessage: String) = update {
        it.copy(
            lastAutoBackupMillis = timestampMillis ?: it.lastAutoBackupMillis,
            lastAutoBackupError = errorMessage,
            settingsUpdatedAtMillis = it.settingsUpdatedAtMillis
        )
    }

    suspend fun toggleTaraweehDate(dateIso: String) = update { s ->
        val updated = if (dateIso in s.ramadanTaraweehDates) s.ramadanTaraweehDates - dateIso else s.ramadanTaraweehDates + dateIso
        s.copy(ramadanTaraweehDates = updated)
    }

    suspend fun setTaraweehRakaat(rakaat: Int) = update {
        it.copy(ramadanTaraweehRakaat = rakaat.coerceIn(2, 36))
    }

    suspend fun toggleLastTenDeed(nightKey: String, deedId: String) = update { s ->
        val existing = s.ramadanLastTenDeeds[nightKey].orEmpty()
        val nextSet = if (deedId in existing) existing - deedId else existing + deedId
        val nextMap = if (nextSet.isEmpty()) s.ramadanLastTenDeeds - nightKey else s.ramadanLastTenDeeds + (nightKey to nextSet)
        s.copy(ramadanLastTenDeeds = nextMap)
    }

    suspend fun saveDevotionalRoutine(routine: DevotionalRoutine) = update { s ->
        val filtered = s.devotionalRoutines.filterNot { it.id == routine.id }
        s.copy(devotionalRoutines = filtered + routine)
    }

    suspend fun deleteDevotionalRoutine(routineId: String) = update { s ->
        s.copy(devotionalRoutines = s.devotionalRoutines.filterNot { it.id == routineId })
    }

    suspend fun toggleRoutineStep(dateIso: String, stepKey: String) = update { s ->
        val currentForDay = s.routineCompletedSteps[dateIso].orEmpty()
        val updatedSet = if (stepKey in currentForDay) currentForDay - stepKey else currentForDay + stepKey
        val nextMap = if (updatedSet.isEmpty()) s.routineCompletedSteps - dateIso else s.routineCompletedSteps + (dateIso to updatedSet)
        s.copy(routineCompletedSteps = nextMap)
    }

    suspend fun resetLocalSettings(keepOnboardingComplete: Boolean = true) {
        save(AppSettings(onboardingComplete = keepOnboardingComplete, settingsUpdatedAtMillis = System.currentTimeMillis()))
    }
}
