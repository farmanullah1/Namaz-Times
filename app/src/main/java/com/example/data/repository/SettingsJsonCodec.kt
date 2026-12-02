package com.example.data.repository

import com.example.domain.model.AppSettings
import com.example.domain.model.CalculationSettings
import com.example.domain.model.QuranSettings
import com.example.domain.model.WallClock
import org.json.JSONArray
import org.json.JSONObject

internal object SettingsJsonCodec {

    fun toJson(settings: AppSettings): JSONObject = JSONObject().apply {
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
        put("zakatCurrencyCode", settings.zakatCurrencyCode)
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
        put("lastCloudSyncMillis", JSONObject.NULL.takeIf { settings.lastCloudSyncMillis == null } ?: settings.lastCloudSyncMillis)
        put("settingsUpdatedAtMillis", settings.settingsUpdatedAtMillis)
        put("lastTestAlarmStatus", settings.lastTestAlarmStatus)
        putNullable("lastTestAlarmAtMillis", settings.lastTestAlarmAtMillis)
        put("appLockEnabled", settings.appLockEnabled)
        put("flagSecureEnabled", settings.flagSecureEnabled)
        put("redactNotificationDetails", settings.redactNotificationDetails)
        put("lastAutoBackupError", settings.lastAutoBackupError)
        put("rukuBookmarkUpdatedAtMillis", JSONObject().apply {
            settings.rukuBookmarkUpdatedAtMillis.forEach { (k, v) -> put(k, v) }
        })
        put("deletedDuaTombstones", JSONObject().apply {
            settings.deletedDuaTombstones.forEach { (k, v) -> put(k, v) }
        })
        put("deletedBookmarkTombstones", JSONObject().apply {
            settings.deletedBookmarkTombstones.forEach { (k, v) -> put(k, v) }
        })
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
        put("ramadanTaraweehDates", JSONArray(settings.ramadanTaraweehDates.toList()))
        put("ramadanTaraweehRakaat", settings.ramadanTaraweehRakaat)
        put("ramadanLastTenDeeds", JSONObject().apply {
            settings.ramadanLastTenDeeds.forEach { (night, deeds) ->
                put(night, JSONArray(deeds.toList()))
            }
        })
        put("devotionalRoutines", JSONArray().apply {
            settings.devotionalRoutines.forEach { routine ->
                put(JSONObject().apply {
                    put("id", routine.id)
                    put("title", routine.title)
                    put("windowLabel", routine.windowLabel)
                    put("steps", JSONArray(routine.steps))
                    put("reminderAnchor", routine.reminderAnchor.key)
                    put("reminderOffsetMinutes", routine.reminderOffsetMinutes)
                })
            }
        })
        put("routineCompletedSteps", JSONObject().apply {
            settings.routineCompletedSteps.forEach { (dateIso, stepKeys) ->
                put(dateIso, JSONArray(stepKeys.toList()))
            }
        })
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
}

internal fun JSONObject.putNullable(key: String, value: Any?) {
    if (value == null) put(key, JSONObject.NULL) else put(key, value)
}
