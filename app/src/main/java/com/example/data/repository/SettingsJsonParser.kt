package com.example.data.repository

import com.example.domain.model.AppSettings
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.GeoMath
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
import com.example.domain.model.RoutineReminderAnchor
import com.example.domain.model.TasbihHapticMode
import com.example.domain.model.WallClock
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime
import java.util.Locale

internal object SettingsJsonParser {

    fun parse(raw: String?): AppSettings {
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
                maximumNearestDistanceMeters = json.optFiniteDouble("maximumNearestDistanceMeters", 20_000.0).coerceAtLeast(100.0),
                accuracyThresholdMeters = json.optFiniteDouble("accuracyThresholdMeters", 100.0).toFloat().coerceAtLeast(5f),
                maxFixAgeSeconds = json.optLong("maxFixAgeSeconds", 120L).coerceAtLeast(1L),
                dwellSeconds = json.optLong("dwellSeconds", 120L).coerceAtLeast(0L),
                boundaryMarginMeters = json.optFiniteDouble("boundaryMarginMeters", 50.0).coerceAtLeast(0.0),
                lastLocation = json.optJSONObject("lastLocation")?.let { loc ->
                    val lat = loc.optFiniteDouble("latitude", Double.NaN)
                    val lon = loc.optFiniteDouble("longitude", Double.NaN)
                    if (GeoMath.isValidLatitude(lat) && GeoMath.isValidLongitude(lon)) {
                        LastLocation(
                            latitude = lat,
                            longitude = lon,
                            accuracyMeters = loc.optFiniteDouble("accuracyMeters", 50.0).toFloat().coerceAtLeast(0f),
                            timestampMillis = loc.optLong("timestampMillis", 0L),
                            source = loc.optString("source", "unknown")
                        )
                    } else {
                        null
                    }
                },
                lastDecision = json.optJSONObject("lastDecision")?.let { d ->
                    LastSelectionDecision(
                        timestampMillis = d.optLong("timestampMillis"),
                        accuracyMeters = d.optFiniteDouble("accuracyMeters", 0.0).toFloat().coerceAtLeast(0f),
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
                zakatCurrencyCode = json.optString("zakatCurrencyCode", "").trim().uppercase(Locale.US).take(8),
                widgetShowIqamah = json.optBoolean("widgetShowIqamah", true),
                widgetShowHijri = json.optBoolean("widgetShowHijri", true),
                autoBackupEnabled = json.optBoolean("autoBackupEnabled", true),
                autoBackupIntervalDays = json.optInt("autoBackupIntervalDays", 3).coerceIn(1, 30),
                lastAutoBackupMillis = json.optLongOrNull("lastAutoBackupMillis"),
                quickSettingsTileAction = QuickSettingsTileAction.fromPref(json.optString("quickSettingsTileAction")),
                colorBlindSafeMarkers = json.optBoolean("colorBlindSafeMarkers", true),
                snoozeMinutes = json.optInt("snoozeMinutes", 10).coerceIn(1, 60),
                homePlaceId = json.optStringOrNull("homePlaceId"),
                qasrThresholdKm = json.optFiniteDouble("qasrThresholdKm", 77.7).coerceIn(10.0, 500.0),
                manualTravelMode = json.optBoolean("manualTravelMode", false),
                lastCloudSyncMillis = json.optLongOrNull("lastCloudSyncMillis"),
                settingsUpdatedAtMillis = json.optLong("settingsUpdatedAtMillis", 0L).coerceAtLeast(0L),
                lastTestAlarmStatus = json.optString("lastTestAlarmStatus", ""),
                lastTestAlarmAtMillis = json.optLongOrNull("lastTestAlarmAtMillis"),
                appLockEnabled = json.optBoolean("appLockEnabled", false),
                flagSecureEnabled = json.optBoolean("flagSecureEnabled", false),
                redactNotificationDetails = json.optBoolean("redactNotificationDetails", false),
                lastAutoBackupError = json.optString("lastAutoBackupError", ""),
                rukuBookmarkUpdatedAtMillis = json.optLongMap("rukuBookmarkUpdatedAtMillis"),
                deletedDuaTombstones = json.optLongMap("deletedDuaTombstones"),
                deletedBookmarkTombstones = json.optLongMap("deletedBookmarkTombstones"),
                personalDuas = parsePersonalDuas(json.optJSONArray("personalDuas")),
                ramadanTaraweehDates = json.optStringSet("ramadanTaraweehDates"),
                ramadanTaraweehRakaat = json.optInt("ramadanTaraweehRakaat", 8).coerceIn(2, 36),
                ramadanLastTenDeeds = json.optStringSetMap("ramadanLastTenDeeds"),
                devotionalRoutines = parseDevotionalRoutines(json.optJSONArray("devotionalRoutines")),
                routineCompletedSteps = json.optStringSetMap("routineCompletedSteps")
            )
        } catch (error: org.json.JSONException) {
            AppSettings()
        }
    }

    private fun parseCalculation(json: JSONObject?): CalculationSettings {
        val base = CalculationSettings()
        if (json == null) return base
        val adjustments = json.optJSONObject("adjustments")
        return CalculationSettings(
            preset = enumOr(json.optString("preset"), CalculationPreset.KARACHI),
            fajrAngle = json.optFiniteDouble("fajrAngle", base.fajrAngle).coerceIn(1.0, 30.0),
            ishaAngle = json.optFiniteDouble("ishaAngle", base.ishaAngle).coerceIn(1.0, 30.0),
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

private fun JSONObject.optLongMap(key: String): Map<String, Long> {
    val obj = optJSONObject(key) ?: return emptyMap()
    return buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            put(k, obj.optLong(k, 0L))
        }
    }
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

private fun JSONObject.optFiniteDouble(key: String, fallback: Double): Double {
    if (!has(key) || isNull(key)) return fallback
    return optDouble(key, fallback).takeIf { it.isFinite() } ?: fallback
}

private fun JSONObject.optStringSetMap(key: String): Map<String, Set<String>> {
    val obj = optJSONObject(key) ?: return emptyMap()
    return buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val arr = obj.optJSONArray(k) ?: continue
            val set = buildSet {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
            if (set.isNotEmpty()) put(k, set)
        }
    }
}

private fun parseDevotionalRoutines(array: JSONArray?): List<DevotionalRoutine> {
    if (array == null) return emptyList()
    return buildList {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { continue }
            val title = obj.optString("title").ifBlank { continue }
            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val steps = buildList {
                for (s in 0 until stepsArr.length()) {
                    stepsArr.optString(s).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }
            add(
                DevotionalRoutine(
                    id = id,
                    title = title,
                    windowLabel = obj.optString("windowLabel", "Anytime"),
                    steps = steps,
                    reminderAnchor = RoutineReminderAnchor.fromKey(obj.optString("reminderAnchor", "none")),
                    reminderOffsetMinutes = obj.optInt("reminderOffsetMinutes", 15).coerceIn(0, 120)
                )
            )
        }
    }
}
