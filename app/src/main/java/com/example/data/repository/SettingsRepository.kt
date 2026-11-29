package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.HighLatitudeRuleOption
import com.example.domain.model.HijriSettings
import com.example.domain.model.LastLocation
import com.example.domain.model.LastSelectionDecision
import com.example.domain.model.LocationMode
import com.example.domain.model.PerPrayerAdjustments
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.QuranResetRule
import com.example.domain.model.QuranSettings
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.TasbihHapticMode
import com.example.domain.model.WallClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalTime

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "namaz_settings")

/**
 * All non-relational preferences, persisted locally in DataStore as one versioned JSON document so
 * updates stay atomic. Every field is restored on app restart and survives backup/restore.
 */
class SettingsRepository(private val context: Context) {

    private val key = stringPreferencesKey("app_settings_v1")

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> parse(preferences[key]) }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        var result = AppSettings()
        val now = System.currentTimeMillis()
        context.settingsDataStore.edit { preferences ->
            val existing = parse(preferences[key])
            val next = transform(existing)
            result = if (next.settingsUpdatedAtMillis == existing.settingsUpdatedAtMillis && next != existing) {
                next.copy(settingsUpdatedAtMillis = now)
            } else {
                next
            }
            preferences[key] = toJson(result).toString()
        }
        return result
    }

    suspend fun save(settings: AppSettings) {
        context.settingsDataStore.edit { preferences ->
            preferences[key] = toJson(settings).toString()
        }
    }

    /** Serializes preferences for a backup file. */
    fun encode(settings: AppSettings): String = toJson(settings).toString()

    /** Applies an imported preference document after validating its structure. */
    suspend fun applyEncoded(raw: String): Boolean {
        val json = try {
            JSONObject(raw)
        } catch (error: org.json.JSONException) {
            return false
        }
        if (!json.has("version")) return false
        save(parse(raw))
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

    suspend fun setHighContrastGlass(enabled: Boolean) =
        update { it.copy(highContrastGlass = enabled) }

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

    suspend fun setCompactPrayerRows(compact: Boolean) =
        update { it.copy(compactPrayerRows = compact) }

    suspend fun setTodayToolsExpanded(expanded: Boolean) =
        update { it.copy(todayToolsExpanded = expanded) }

    suspend fun setFastingModeEnabled(enabled: Boolean) =
        update { it.copy(fastingModeEnabled = enabled) }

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
        val updated = if (s.studiedAsmaNumbers.contains(number)) {
            s.studiedAsmaNumbers - number
        } else {
            s.studiedAsmaNumbers + number
        }
        s.copy(studiedAsmaNumbers = updated)
    }

    suspend fun incrementTasbih(dateIso: String = java.time.LocalDate.now().toString()): Pair<AppSettings, Boolean> {
        var reachedTargetNow = false
        val updated = update { s ->
            val target = s.tasbihTarget
            val dailyPrev = s.tasbihDailyHistory[dateIso] ?: 0
            val updatedHistory = (s.tasbihDailyHistory + (dateIso to (dailyPrev + 1)))
                .entries
                .sortedByDescending { it.key }
                .take(30)
                .associate { it.key to it.value }
            val nextLifetime = s.tasbihLifetimeCount + 1
            if (target > 0 && s.tasbihCount >= target) {
                reachedTargetNow = false
                s.copy(
                    tasbihCount = 1,
                    tasbihRounds = s.tasbihRounds + 1,
                    tasbihDailyHistory = updatedHistory,
                    tasbihLifetimeCount = nextLifetime
                )
            } else {
                val next = s.tasbihCount + 1
                reachedTargetNow = target > 0 && next == target
                s.copy(
                    tasbihCount = next,
                    tasbihDailyHistory = updatedHistory,
                    tasbihLifetimeCount = nextLifetime
                )
            }
        }
        return updated to reachedTargetNow
    }

    suspend fun setVolumeKeyTasbihEnabled(enabled: Boolean) =
        update { it.copy(volumeKeyTasbihEnabled = enabled) }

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

    suspend fun setTasbihHapticMode(mode: TasbihHapticMode) =
        update { it.copy(tasbihHapticMode = mode) }

    suspend fun selectCustomTasbihPreset(presetId: String) = update { s ->
        val preset = s.customTasbihPresets.firstOrNull { it.id == presetId }
        if (preset == null) s
        else s.copy(selectedTasbihPresetId = preset.id, tasbihTarget = preset.target, tasbihCount = 0)
    }

    suspend fun saveCustomTasbihPreset(preset: CustomTasbihPreset) = update { s ->
        val existingIdx = s.customTasbihPresets.indexOfFirst { it.id == preset.id }
        val updatedList = if (existingIdx >= 0) {
            s.customTasbihPresets.toMutableList().apply { set(existingIdx, preset) }
        } else {
            s.customTasbihPresets + preset
        }
        s.copy(
            customTasbihPresets = updatedList,
            selectedTasbihPresetId = preset.id,
            tasbihTarget = preset.target.coerceIn(0, 10_000),
            tasbihCount = 0
        )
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
        val updated = if (s.bookmarkedRukuKeys.contains(rukuKey)) {
            s.bookmarkedRukuKeys - rukuKey
        } else {
            s.bookmarkedRukuKeys + rukuKey
        }
        s.copy(bookmarkedRukuKeys = updated)
    }

    suspend fun saveRukuNote(rukuKey: String, note: String) = update { s ->
        val clean = note.trim()
        val updated = if (clean.isEmpty()) s.rukuNotes - rukuKey else s.rukuNotes + (rukuKey to clean)
        s.copy(rukuNotes = updated)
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
        it.copy(
            locationMode = it.temporaryPreviousMode,
            temporaryMosqueId = null,
            temporaryExpiresAtMillis = null
        )
    }

    suspend fun setAutomaticLocationEnabled(enabled: Boolean) = update {
        it.copy(automaticLocationEnabled = enabled, locationMode = if (enabled) LocationMode.AUTOMATIC else it.locationMode)
    }

    suspend fun saveAutomaticDecision(
        mosqueId: String?,
        placeId: String?,
        reason: String,
        decision: LastSelectionDecision?
    ) = update {
        it.copy(
            lastAutoMosqueId = mosqueId,
            lastAutoPlaceId = placeId,
            lastSelectionReason = reason,
            lastDecision = decision
        )
    }

    suspend fun saveLastLocation(location: LastLocation) = update { it.copy(lastLocation = location) }

    suspend fun setRemindersEnabled(enabled: Boolean) = update { it.copy(remindersEnabled = enabled) }

    suspend fun setReminderSound(mode: ReminderSoundMode, customUri: String?) = update {
        it.copy(reminderSoundMode = mode, customAdhanUri = customUri)
    }

    suspend fun setSpokenAnnouncements(enabled: Boolean) = update { it.copy(spokenAnnouncementEnabled = enabled) }

    suspend fun setFridayReminders(enabled: Boolean) = update { it.copy(fridayRemindersEnabled = enabled) }

    suspend fun setFridayModeHighlight(enabled: Boolean) = update { it.copy(fridayModeHighlightEnabled = enabled) }

    suspend fun setTahajjudReminder(enabled: Boolean, minutesBeforeFajr: Int) = update {
        it.copy(
            tahajjudReminderEnabled = enabled,
            tahajjudMinutesBeforeFajr = minutesBeforeFajr.coerceIn(0, 120)
        )
    }

    suspend fun setAdhkarReminders(
        morningEnabled: Boolean,
        morningAfterFajrMinutes: Int,
        eveningEnabled: Boolean,
        eveningAfterAsrMinutes: Int
    ) = update {
        it.copy(
            morningAdhkarReminderEnabled = morningEnabled,
            morningAdhkarMinutesAfterFajr = morningAfterFajrMinutes.coerceIn(0, 120),
            eveningAdhkarReminderEnabled = eveningEnabled,
            eveningAdhkarMinutesAfterAsr = eveningAfterAsrMinutes.coerceIn(0, 120)
        )
    }

    suspend fun setFastingReminders(
        enabled: Boolean,
        suhoorMinutesBeforeFajr: Int
    ) = update {
        it.copy(
            fastingRemindersEnabled = enabled,
            suhoorMinutesBeforeFajr = suhoorMinutesBeforeFajr.coerceIn(5, 120)
        )
    }

    suspend fun setZakatConfig(
        nisabStandard: String,
        goldPricePerGram: String,
        silverPricePerGram: String,
        fidyahMealCost: String
    ) = update {
        it.copy(
            zakatNisabStandard = nisabStandard,
            zakatGoldPricePerGram = goldPricePerGram.trim(),
            zakatSilverPricePerGram = silverPricePerGram.trim(),
            fidyahMealCost = fidyahMealCost.trim()
        )
    }

    suspend fun setWidgetDisplayOptions(showIqamah: Boolean, showHijri: Boolean) = update {
        it.copy(widgetShowIqamah = showIqamah, widgetShowHijri = showHijri)
    }

    suspend fun setAutoBackupConfig(enabled: Boolean, intervalDays: Int) = update {
        it.copy(
            autoBackupEnabled = enabled,
            autoBackupIntervalDays = intervalDays.coerceIn(1, 30)
        )
    }

    suspend fun recordAutoBackup(timestampMillis: Long) = update {
        it.copy(lastAutoBackupMillis = timestampMillis)
    }

    suspend fun savePersonalDua(entry: PersonalDuaEntry) = update { s ->
        val existingIdx = s.personalDuas.indexOfFirst { it.id == entry.id }
        val updatedList = if (existingIdx >= 0) {
            s.personalDuas.toMutableList().apply { set(existingIdx, entry) }
        } else {
            listOf(entry) + s.personalDuas
        }
        s.copy(personalDuas = updatedList)
    }

    suspend fun togglePersonalDuaFavorite(id: String) = update { s ->
        s.copy(
            personalDuas = s.personalDuas.map { dua ->
                if (dua.id == id) dua.copy(isFavorite = !dua.isFavorite) else dua
            }
        )
    }

    suspend fun deletePersonalDua(id: String) = update { s ->
        s.copy(personalDuas = s.personalDuas.filterNot { it.id == id })
    }

    suspend fun setQuickSettingsTileAction(action: QuickSettingsTileAction) = update {
        it.copy(quickSettingsTileAction = action)
    }

    suspend fun setColorBlindSafeMarkers(enabled: Boolean) = update {
        it.copy(colorBlindSafeMarkers = enabled)
    }

    suspend fun setQuranSettings(settings: QuranSettings) = update { it.copy(quran = settings) }

    suspend fun setQadaEnabled(enabled: Boolean) = update { it.copy(qadaEnabled = enabled) }

    suspend fun togglePinnedMoreRoute(route: String) = update { s ->
        val updated = if (s.pinnedMoreRoutes.contains(route)) {
            s.pinnedMoreRoutes - route
        } else {
            s.pinnedMoreRoutes + route
        }
        s.copy(pinnedMoreRoutes = updated)
    }

    suspend fun setSilenceSettings(enabled: Boolean, minutes: Int) = update {
        it.copy(prayerSilenceEnabled = enabled, prayerSilenceMinutes = minutes.coerceIn(1, 60))
    }

    suspend fun setDndState(previousFilter: Int?, silencedAt: Long?, restoreAt: Long?) = update {
        it.copy(
            previousDndFilter = previousFilter,
            dndSilencedAtMillis = silencedAt,
            dndRestoreAtMillis = restoreAt
        )
    }

    suspend fun setSelectionThresholds(
        maximumNearestDistanceMeters: Double,
        accuracyMeters: Float,
        dwellSeconds: Long,
        marginMeters: Double,
        maxFixAgeSeconds: Long
    ) = update {
        it.copy(
            maximumNearestDistanceMeters = maximumNearestDistanceMeters.coerceIn(100.0, 200_000.0),
            accuracyThresholdMeters = accuracyMeters.coerceIn(10f, 5_000f),
            dwellSeconds = dwellSeconds.coerceIn(0L, 600L),
            boundaryMarginMeters = marginMeters.coerceIn(0.0, 1_000.0),
            maxFixAgeSeconds = maxFixAgeSeconds.coerceIn(15L, 900L)
        )
    }

    suspend fun setRebuildState(
        successfulAt: Long?,
        reason: String,
        succeeded: Boolean,
        needsRepair: Boolean
    ) = update {
        it.copy(
            lastSuccessfulRebuildMillis = successfulAt,
            lastRebuildReason = reason,
            lastRebuildSucceeded = succeeded,
            remindersNeedRepair = needsRepair
        )
    }

    suspend fun setSnoozeMinutes(minutes: Int) = update {
        it.copy(snoozeMinutes = minutes.coerceIn(1, 60))
    }

    suspend fun setTravelQasrConfig(
        homePlaceId: String?,
        thresholdKm: Double,
        manualTravelMode: Boolean
    ) = update {
        it.copy(
            homePlaceId = homePlaceId,
            qasrThresholdKm = thresholdKm.coerceIn(10.0, 500.0),
            manualTravelMode = manualTravelMode
        )
    }

    suspend fun setCloudSyncTimestamp(timestampMillis: Long?) = update {
        it.copy(
            lastCloudSyncMillis = timestampMillis,
            settingsUpdatedAtMillis = it.settingsUpdatedAtMillis
        )
    }

    // ------------------------------------------------------------------ serialization

    private fun toJson(settings: AppSettings): JSONObject = JSONObject().apply {
        put("version", 1)
        put("onboardingComplete", settings.onboardingComplete)
        put("themeMode", settings.themeMode)
        put("scheduledDarkStartMinutes", settings.scheduledDarkStartMinutes)
        put("scheduledDarkEndMinutes", settings.scheduledDarkEndMinutes)
        put("warmNightTintEnabled", settings.warmNightTintEnabled)
        put("celestialBackdropEnabled", settings.celestialBackdropEnabled)
        put("use24HourClock", settings.use24HourClock)
        put("ongoingCountdownEnabled", settings.ongoingCountdownEnabled)
        put("animationSetting", settings.animationSetting.name)
        put("dynamicColorEnabled", settings.dynamicColorEnabled)
        put("accentPreset", settings.accentPreset.key)
        put("highContrastGlass", settings.highContrastGlass)
        put("textScalePreset", settings.textScalePreset.key)
        put("hapticsEnabled", settings.hapticsEnabled)
        put("setupChecklistDismissed", settings.setupChecklistDismissed)
        put("skyPhaseBackdropEnabled", settings.skyPhaseBackdropEnabled)
        put("glassDepthPreset", settings.glassDepthPreset.key)
        put("geometricAccentsEnabled", settings.geometricAccentsEnabled)
        put("compactPrayerRows", settings.compactPrayerRows)
        put("todayToolsExpanded", settings.todayToolsExpanded)
        put("fastingModeEnabled", settings.fastingModeEnabled)
        put("fastingDates", JSONArray(settings.fastingDates.toList()))
        put("jumuahCheckedDate", settings.jumuahCheckedDate)
        put("jumuahCheckedIds", JSONArray(settings.jumuahCheckedIds.toList()))
        put("adhkarProgressDate", settings.adhkarProgressDate)
        put("adhkarCounts", JSONObject().apply {
            settings.adhkarCounts.forEach { (k, v) -> put(k, v) }
        })
        put("studiedAsmaNumbers", JSONArray(settings.studiedAsmaNumbers.toList()))
        put("tasbihCount", settings.tasbihCount)
        put("tasbihTarget", settings.tasbihTarget)
        put("tasbihPhraseIndex", settings.tasbihPhraseIndex)
        put("tasbihRounds", settings.tasbihRounds)
        put("tasbihHapticMode", settings.tasbihHapticMode.key)
        put("selectedTasbihPresetId", settings.selectedTasbihPresetId)
        put("volumeKeyTasbihEnabled", settings.volumeKeyTasbihEnabled)
        put("tasbihLifetimeCount", settings.tasbihLifetimeCount)
        put("tasbihDailyHistory", JSONObject().apply {
            settings.tasbihDailyHistory.forEach { (k, v) -> put(k, v) }
        })
        put("customTasbihPresets", JSONArray().apply {
            settings.customTasbihPresets.forEach { preset ->
                put(JSONObject().apply {
                    put("id", preset.id)
                    put("arabic", preset.arabic)
                    put("transliteration", preset.transliteration)
                    put("meaning", preset.meaning)
                    put("target", preset.target)
                })
            }
        })
        put("bookmarkedRukuKeys", JSONArray(settings.bookmarkedRukuKeys.toList()))
        put("rukuNotes", JSONObject().apply {
            settings.rukuNotes.forEach { (k, v) -> put(k, v) }
        })
        put("calculation", calculationToJson(settings.calculation))
        put("hijriAdjustmentDays", settings.hijriAdjustmentDays)
        put("hijriSunsetBoundary", settings.hijriSunsetBoundary)
        put("hijriSource", settings.hijriSource)
        put("locationMode", settings.locationMode.name)
        putNullable("manualMosqueId", settings.manualMosqueId)
        putNullable("manualPlaceId", settings.manualPlaceId)
        putNullable("temporaryMosqueId", settings.temporaryMosqueId)
        putNullable("temporaryExpiresAtMillis", settings.temporaryExpiresAtMillis)
        put("temporaryPreviousMode", settings.temporaryPreviousMode.name)
        put("automaticLocationEnabled", settings.automaticLocationEnabled)
        putNullable("lastAutoMosqueId", settings.lastAutoMosqueId)
        putNullable("lastAutoPlaceId", settings.lastAutoPlaceId)
        put("lastSelectionReason", settings.lastSelectionReason)
        put("maximumNearestDistanceMeters", settings.maximumNearestDistanceMeters)
        put("accuracyThresholdMeters", settings.accuracyThresholdMeters.toDouble())
        put("maxFixAgeSeconds", settings.maxFixAgeSeconds)
        put("dwellSeconds", settings.dwellSeconds)
        put("boundaryMarginMeters", settings.boundaryMarginMeters)
        settings.lastLocation?.let { location ->
            put(
                "lastLocation",
                JSONObject().apply {
                    put("latitude", location.latitude)
                    put("longitude", location.longitude)
                    put("accuracyMeters", location.accuracyMeters.toDouble())
                    put("timestampMillis", location.timestampMillis)
                    put("source", location.source)
                }
            )
        }
        settings.lastDecision?.let { decision ->
            put(
                "lastDecision",
                JSONObject().apply {
                    put("timestampMillis", decision.timestampMillis)
                    put("accuracyMeters", decision.accuracyMeters.toDouble())
                    put("mode", decision.mode.name)
                    putNullable("selectedMosqueId", decision.selectedMosqueId)
                    putNullable("selectedPlaceId", decision.selectedPlaceId)
                    put("reason", decision.reason)
                    put("confidence", decision.confidence)
                }
            )
        }
        put("remindersEnabled", settings.remindersEnabled)
        put("reminderSoundMode", settings.reminderSoundMode.name)
        putNullable("customAdhanUri", settings.customAdhanUri)
        put("spokenAnnouncementEnabled", settings.spokenAnnouncementEnabled)
        put("fridayRemindersEnabled", settings.fridayRemindersEnabled)
        put("fridayModeHighlightEnabled", settings.fridayModeHighlightEnabled)
        put("tahajjudReminderEnabled", settings.tahajjudReminderEnabled)
        put("tahajjudMinutesBeforeFajr", settings.tahajjudMinutesBeforeFajr)
        put("morningAdhkarReminderEnabled", settings.morningAdhkarReminderEnabled)
        put("morningAdhkarMinutesAfterFajr", settings.morningAdhkarMinutesAfterFajr)
        put("eveningAdhkarReminderEnabled", settings.eveningAdhkarReminderEnabled)
        put("eveningAdhkarMinutesAfterAsr", settings.eveningAdhkarMinutesAfterAsr)
        put("fastingRemindersEnabled", settings.fastingRemindersEnabled)
        put("suhoorMinutesBeforeFajr", settings.suhoorMinutesBeforeFajr)
        putNullable("lastSuccessfulRebuildMillis", settings.lastSuccessfulRebuildMillis)
        put("lastRebuildReason", settings.lastRebuildReason)
        put("lastRebuildSucceeded", settings.lastRebuildSucceeded)
        put("remindersNeedRepair", settings.remindersNeedRepair)
        put("prayerSilenceEnabled", settings.prayerSilenceEnabled)
        put("prayerSilenceMinutes", settings.prayerSilenceMinutes)
        putNullable("previousDndFilter", settings.previousDndFilter)
        putNullable("dndSilencedAtMillis", settings.dndSilencedAtMillis)
        putNullable("dndRestoreAtMillis", settings.dndRestoreAtMillis)
        put("quran", quranToJson(settings.quran))
        put("qadaEnabled", settings.qadaEnabled)
        put("pinnedMoreRoutes", JSONArray(settings.pinnedMoreRoutes.toList()))
        put("zakatNisabStandard", settings.zakatNisabStandard)
        put("zakatGoldPricePerGram", settings.zakatGoldPricePerGram)
        put("zakatSilverPricePerGram", settings.zakatSilverPricePerGram)
        put("fidyahMealCost", settings.fidyahMealCost)
        put("widgetShowIqamah", settings.widgetShowIqamah)
        put("widgetShowHijri", settings.widgetShowHijri)
        put("autoBackupEnabled", settings.autoBackupEnabled)
        put("autoBackupIntervalDays", settings.autoBackupIntervalDays)
        putNullable("lastAutoBackupMillis", settings.lastAutoBackupMillis)
        put("quickSettingsTileAction", settings.quickSettingsTileAction.key)
        put("colorBlindSafeMarkers", settings.colorBlindSafeMarkers)
        put("snoozeMinutes", settings.snoozeMinutes)
        putNullable("homePlaceId", settings.homePlaceId)
        put("qasrThresholdKm", settings.qasrThresholdKm)
        put("manualTravelMode", settings.manualTravelMode)
        putNullable("lastCloudSyncMillis", settings.lastCloudSyncMillis)
        put("settingsUpdatedAtMillis", settings.settingsUpdatedAtMillis)
        put("personalDuas", JSONArray().apply {
            settings.personalDuas.forEach { dua ->
                put(JSONObject().apply {
                    put("id", dua.id)
                    put("title", dua.title)
                    put("arabic", dua.arabic)
                    put("notes", dua.notes)
                    put("tag", dua.tag)
                    put("isFavorite", dua.isFavorite)
                    put("updatedAtMillis", dua.updatedAtMillis)
                })
            }
        })
    }

    private fun parse(raw: String?): AppSettings {
        if (raw.isNullOrBlank()) return AppSettings()
        return try {
            val json = JSONObject(raw)
            val calcJson = json.optJSONObject("calculation")
            val quranJson = json.optJSONObject("quran")
            AppSettings(
                onboardingComplete = json.optBoolean("onboardingComplete", false),
                themeMode = json.optString("themeMode", "system"),
                scheduledDarkStartMinutes = json.optInt("scheduledDarkStartMinutes", 20 * 60).coerceIn(0, 1439),
                scheduledDarkEndMinutes = json.optInt("scheduledDarkEndMinutes", 6 * 60).coerceIn(0, 1439),
                warmNightTintEnabled = json.optBoolean("warmNightTintEnabled", false),
                celestialBackdropEnabled = json.optBoolean("celestialBackdropEnabled", true),
                use24HourClock = json.optBoolean("use24HourClock", false),
                ongoingCountdownEnabled = json.optBoolean("ongoingCountdownEnabled", false),
                animationSetting = enumOr(json.optString("animationSetting"), com.example.core.design.AnimationSetting.FOLLOW_SYSTEM),
                dynamicColorEnabled = json.optBoolean("dynamicColorEnabled", false),
                accentPreset = com.example.core.design.AccentPreset.fromPref(json.optString("accentPreset")),
                highContrastGlass = json.optBoolean("highContrastGlass", false),
                textScalePreset = com.example.core.design.TextScalePreset.fromPref(json.optString("textScalePreset")),
                hapticsEnabled = json.optBoolean("hapticsEnabled", true),
                setupChecklistDismissed = json.optBoolean("setupChecklistDismissed", false),
                skyPhaseBackdropEnabled = json.optBoolean("skyPhaseBackdropEnabled", true),
                glassDepthPreset = com.example.core.design.GlassDepthPreset.fromPref(json.optString("glassDepthPreset")),
                geometricAccentsEnabled = json.optBoolean("geometricAccentsEnabled", true),
                compactPrayerRows = json.optBoolean("compactPrayerRows", false),
                todayToolsExpanded = json.optBoolean("todayToolsExpanded", false),
                fastingModeEnabled = json.optBoolean("fastingModeEnabled", false),
                fastingDates = json.optStringSet("fastingDates"),
                jumuahCheckedDate = json.optString("jumuahCheckedDate", ""),
                jumuahCheckedIds = json.optStringSet("jumuahCheckedIds"),
                adhkarProgressDate = json.optString("adhkarProgressDate", ""),
                adhkarCounts = json.optIntMap("adhkarCounts"),
                studiedAsmaNumbers = json.optIntSet("studiedAsmaNumbers"),
                tasbihCount = json.optInt("tasbihCount", 0).coerceAtLeast(0),
                tasbihTarget = json.optInt("tasbihTarget", 33).coerceIn(0, 10_000),
                tasbihPhraseIndex = json.optInt("tasbihPhraseIndex", 0).coerceAtLeast(0),
                tasbihRounds = json.optInt("tasbihRounds", 0).coerceAtLeast(0),
                tasbihHapticMode = TasbihHapticMode.fromPref(json.optString("tasbihHapticMode")),
                customTasbihPresets = parseCustomTasbihPresets(json.optJSONArray("customTasbihPresets")),
                selectedTasbihPresetId = json.optString("selectedTasbihPresetId", ""),
                volumeKeyTasbihEnabled = json.optBoolean("volumeKeyTasbihEnabled", false),
                tasbihDailyHistory = json.optIntMap("tasbihDailyHistory"),
                tasbihLifetimeCount = json.optInt("tasbihLifetimeCount", 0).coerceAtLeast(0),
                bookmarkedRukuKeys = json.optStringSet("bookmarkedRukuKeys"),
                rukuNotes = json.optStringMap("rukuNotes"),
                calculation = parseCalculation(calcJson),
                hijriAdjustmentDays = json.optInt("hijriAdjustmentDays", 0).coerceIn(-2, 2),
                hijriSunsetBoundary = json.optBoolean("hijriSunsetBoundary", false),
                hijriSource = json.optString("hijriSource", HijriSettings.SOURCE_UMM_AL_QURA),
                locationMode = enumOr(json.optString("locationMode"), LocationMode.MANUAL),
                manualMosqueId = json.optStringOrNull("manualMosqueId"),
                manualPlaceId = json.optStringOrNull("manualPlaceId"),
                temporaryMosqueId = json.optStringOrNull("temporaryMosqueId"),
                temporaryExpiresAtMillis = json.optLongOrNull("temporaryExpiresAtMillis"),
                temporaryPreviousMode = enumOr(json.optString("temporaryPreviousMode"), LocationMode.MANUAL),
                automaticLocationEnabled = json.optBoolean("automaticLocationEnabled", false),
                lastAutoMosqueId = json.optStringOrNull("lastAutoMosqueId"),
                lastAutoPlaceId = json.optStringOrNull("lastAutoPlaceId"),
                lastSelectionReason = json.optString("lastSelectionReason", ""),
                maximumNearestDistanceMeters = json.optDouble("maximumNearestDistanceMeters", 20_000.0),
                accuracyThresholdMeters = json.optDouble("accuracyThresholdMeters", 100.0).toFloat(),
                maxFixAgeSeconds = json.optLong("maxFixAgeSeconds", 120L),
                dwellSeconds = json.optLong("dwellSeconds", 120L),
                boundaryMarginMeters = json.optDouble("boundaryMarginMeters", 50.0),
                lastLocation = json.optJSONObject("lastLocation")?.let { loc ->
                    LastLocation(
                        latitude = loc.optDouble("latitude"),
                        longitude = loc.optDouble("longitude"),
                        accuracyMeters = loc.optDouble("accuracyMeters").toFloat(),
                        timestampMillis = loc.optLong("timestampMillis"),
                        source = loc.optString("source", "unknown")
                    )
                },
                lastDecision = json.optJSONObject("lastDecision")?.let { d ->
                    LastSelectionDecision(
                        timestampMillis = d.optLong("timestampMillis"),
                        accuracyMeters = d.optDouble("accuracyMeters").toFloat(),
                        mode = enumOr(d.optString("mode"), LocationMode.MANUAL),
                        selectedMosqueId = d.optStringOrNull("selectedMosqueId"),
                        selectedPlaceId = d.optStringOrNull("selectedPlaceId"),
                        reason = d.optString("reason", ""),
                        confidence = d.optString("confidence", "")
                    )
                },
                remindersEnabled = json.optBoolean("remindersEnabled", false),
                reminderSoundMode = enumOr(json.optString("reminderSoundMode"), ReminderSoundMode.SYSTEM),
                customAdhanUri = json.optStringOrNull("customAdhanUri"),
                spokenAnnouncementEnabled = json.optBoolean("spokenAnnouncementEnabled", false),
                fridayRemindersEnabled = json.optBoolean("fridayRemindersEnabled", true),
                fridayModeHighlightEnabled = json.optBoolean("fridayModeHighlightEnabled", true),
                tahajjudReminderEnabled = json.optBoolean("tahajjudReminderEnabled", false),
                tahajjudMinutesBeforeFajr = json.optInt("tahajjudMinutesBeforeFajr", 0).coerceIn(0, 120),
                morningAdhkarReminderEnabled = json.optBoolean("morningAdhkarReminderEnabled", false),
                morningAdhkarMinutesAfterFajr = json.optInt("morningAdhkarMinutesAfterFajr", 20).coerceIn(0, 120),
                eveningAdhkarReminderEnabled = json.optBoolean("eveningAdhkarReminderEnabled", false),
                eveningAdhkarMinutesAfterAsr = json.optInt("eveningAdhkarMinutesAfterAsr", 15).coerceIn(0, 120),
                fastingRemindersEnabled = json.optBoolean("fastingRemindersEnabled", false),
                suhoorMinutesBeforeFajr = json.optInt("suhoorMinutesBeforeFajr", 30).coerceIn(5, 120),
                lastSuccessfulRebuildMillis = json.optLongOrNull("lastSuccessfulRebuildMillis"),
                lastRebuildReason = json.optString("lastRebuildReason", ""),
                lastRebuildSucceeded = json.optBoolean("lastRebuildSucceeded", true),
                remindersNeedRepair = json.optBoolean("remindersNeedRepair", false),
                prayerSilenceEnabled = json.optBoolean("prayerSilenceEnabled", false),
                prayerSilenceMinutes = json.optInt("prayerSilenceMinutes", 10).coerceIn(1, 60),
                previousDndFilter = json.optIntOrNull("previousDndFilter"),
                dndSilencedAtMillis = json.optLongOrNull("dndSilencedAtMillis"),
                dndRestoreAtMillis = json.optLongOrNull("dndRestoreAtMillis"),
                quran = parseQuran(quranJson),
                qadaEnabled = json.optBoolean("qadaEnabled", false),
                pinnedMoreRoutes = if (json.has("pinnedMoreRoutes")) {
                    json.optStringSet("pinnedMoreRoutes")
                } else {
                    AppSettings.DEFAULT_PINNED_MORE_ROUTES
                },
                zakatNisabStandard = json.optString("zakatNisabStandard", "GOLD"),
                zakatGoldPricePerGram = json.optString("zakatGoldPricePerGram", ""),
                zakatSilverPricePerGram = json.optString("zakatSilverPricePerGram", ""),
                fidyahMealCost = json.optString("fidyahMealCost", ""),
                widgetShowIqamah = json.optBoolean("widgetShowIqamah", true),
                widgetShowHijri = json.optBoolean("widgetShowHijri", true),
                autoBackupEnabled = json.optBoolean("autoBackupEnabled", true),
                autoBackupIntervalDays = json.optInt("autoBackupIntervalDays", 3).coerceIn(1, 30),
                lastAutoBackupMillis = json.optLongOrNull("lastAutoBackupMillis"),
                quickSettingsTileAction = QuickSettingsTileAction.fromPref(json.optString("quickSettingsTileAction")),
                colorBlindSafeMarkers = json.optBoolean("colorBlindSafeMarkers", true),
                snoozeMinutes = json.optInt("snoozeMinutes", 10).coerceIn(1, 60),
                homePlaceId = json.optStringOrNull("homePlaceId"),
                qasrThresholdKm = json.optDouble("qasrThresholdKm", 77.7).coerceIn(10.0, 500.0),
                manualTravelMode = json.optBoolean("manualTravelMode", false),
                lastCloudSyncMillis = json.optLongOrNull("lastCloudSyncMillis"),
                settingsUpdatedAtMillis = json.optLong("settingsUpdatedAtMillis", 0L).coerceAtLeast(0L),
                personalDuas = parsePersonalDuas(json.optJSONArray("personalDuas"))
            )
        } catch (error: org.json.JSONException) {
            // Keep the app usable with safe defaults rather than crashing on a damaged preference blob.
            AppSettings()
        }
    }

    private fun calculationToJson(calculation: CalculationSettings): JSONObject = JSONObject().apply {
        put("preset", calculation.preset.name)
        put("fajrAngle", calculation.fajrAngle)
        put("ishaAngle", calculation.ishaAngle)
        putNullable("ishaIntervalMinutes", calculation.ishaIntervalMinutes)
        put("asr", calculation.asr.name)
        put("highLatitude", calculation.highLatitude.name)
        put("adjustments", JSONObject().apply {
            put("fajr", calculation.adjustments.fajr)
            put("dhuhr", calculation.adjustments.dhuhr)
            put("asr", calculation.adjustments.asr)
            put("maghrib", calculation.adjustments.maghrib)
            put("isha", calculation.adjustments.isha)
        })
        put("roundingToNearestMinute", calculation.roundingToNearestMinute)
    }

    private fun parseCalculation(json: JSONObject?): CalculationSettings {
        val base = CalculationSettings()
        if (json == null) return base
        val adjustments = json.optJSONObject("adjustments")
        return CalculationSettings(
            preset = enumOr(json.optString("preset"), CalculationPreset.KARACHI),
            fajrAngle = json.optDouble("fajrAngle", base.fajrAngle),
            ishaAngle = json.optDouble("ishaAngle", base.ishaAngle),
            ishaIntervalMinutes = json.optIntOrNull("ishaIntervalMinutes"),
            asr = enumOr(json.optString("asr"), AsrShadowFactor.STANDARD),
            highLatitude = enumOr(json.optString("highLatitude"), HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT),
            adjustments = PerPrayerAdjustments(
                fajr = adjustments?.optInt("fajr", 0) ?: 0,
                dhuhr = adjustments?.optInt("dhuhr", 0) ?: 0,
                asr = adjustments?.optInt("asr", 0) ?: 0,
                maghrib = adjustments?.optInt("maghrib", 0) ?: 0,
                isha = adjustments?.optInt("isha", 0) ?: 0
            ),
            roundingToNearestMinute = json.optBoolean("roundingToNearestMinute", true)
        )
    }

    private fun quranToJson(quran: QuranSettings): JSONObject = JSONObject().apply {
        put("dailyGoal", quran.dailyGoal)
        put("surplusCreditEnabled", quran.surplusCreditEnabled)
        put("resetRule", quran.resetRule.name)
        put("customResetTime", WallClock.format(quran.customResetTime) ?: "00:00")
        put("streakCountsSurplus", quran.streakCountsSurplus)
        putNullable("startedOn", quran.startedOn?.toString())
        putNullable("editionTotalRukus", quran.editionTotalRukus)
        put("editionLabel", quran.editionLabel)
    }

    private fun parseQuran(json: JSONObject?): QuranSettings {
        val base = QuranSettings()
        if (json == null) return base
        return QuranSettings(
            dailyGoal = json.optInt("dailyGoal", 1).coerceIn(0, 50),
            surplusCreditEnabled = json.optBoolean("surplusCreditEnabled", false),
            resetRule = enumOr(json.optString("resetRule"), QuranResetRule.MIDNIGHT),
            customResetTime = WallClock.parse(json.optString("customResetTime")) ?: LocalTime.MIDNIGHT,
            streakCountsSurplus = json.optBoolean("streakCountsSurplus", true),
            startedOn = json.optStringOrNull("startedOn")?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() },
            editionTotalRukus = json.optIntOrNull("editionTotalRukus"),
            editionLabel = json.optString("editionLabel", "")
        )
    }

    private fun parseCustomTasbihPresets(array: JSONArray?): List<CustomTasbihPreset> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id").ifBlank { continue }
                add(
                    CustomTasbihPreset(
                        id = id,
                        arabic = item.optString("arabic", ""),
                        transliteration = item.optString("transliteration", "Custom Dhikr"),
                        meaning = item.optString("meaning", ""),
                        target = item.optInt("target", 33).coerceIn(0, 10_000)
                    )
                )
            }
        }
    }

    private fun parsePersonalDuas(array: JSONArray?): List<PersonalDuaEntry> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id").ifBlank { continue }
                add(
                    PersonalDuaEntry(
                        id = id,
                        title = item.optString("title", "Personal Dua"),
                        arabic = item.optString("arabic", ""),
                        notes = item.optString("notes", ""),
                        tag = item.optString("tag", "Personal"),
                        isFavorite = item.optBoolean("isFavorite", false),
                        updatedAtMillis = item.optLong("updatedAtMillis", 0L)
                    )
                )
            }
        }
    }

    private inline fun <reified T : Enum<T>> enumOr(value: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: fallback
}

private fun JSONObject.optStringSet(key: String): Set<String> {
    val arr = optJSONArray(key) ?: return emptySet()
    return buildSet {
        for (i in 0 until arr.length()) {
            arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
        }
    }
}

private fun JSONObject.optIntSet(key: String): Set<Int> {
    val arr = optJSONArray(key) ?: return emptySet()
    return buildSet {
        for (i in 0 until arr.length()) {
            add(arr.optInt(i))
        }
    }
}

private fun JSONObject.optIntMap(key: String): Map<String, Int> {
    val obj = optJSONObject(key) ?: return emptyMap()
    return buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            put(k, obj.optInt(k, 0))
        }
    }
}

private fun JSONObject.optStringMap(key: String): Map<String, String> {
    val obj = optJSONObject(key) ?: return emptyMap()
    return buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            obj.optString(k).takeIf { it.isNotBlank() }?.let { put(k, it) }
        }
    }
}

private fun JSONObject.putNullable(key: String, value: Any?) {
    if (value == null) put(key, JSONObject.NULL) else put(key, value)
}

private fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = optString(key)
    return value.ifBlank { null }
}

private fun JSONObject.optLongOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return optLong(key)
}

private fun JSONObject.optIntOrNull(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return optInt(key)
}
