package com.example.data.cloud

import com.example.data.local.entity.ManualOverrideEntity
import com.example.data.local.entity.MosqueProfileEntity
import com.example.data.local.entity.MosqueScheduleEntity
import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.QadaRecordEntity
import com.example.data.local.entity.QuranSessionEntity
import com.example.data.local.entity.ReminderPreferenceEntity
import com.example.data.local.entity.SavedPlaceEntity
import com.example.data.local.entity.ScheduleEntryEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.TombstoneIds
import com.example.data.local.entity.ZakatSnapshotEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.HighLatitudeRuleOption
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.ReminderPreference
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import java.util.Date

/**
 * Deterministic Firestore document serialization/deserialization strictly matching firestore.rules.
 */
object FirestoreSyncModels {

    fun sanitizeDocId(raw: String): String = TombstoneIds.sanitizeDocId(raw)

    fun remoteTimestampMillis(data: Map<String, Any>?, clientKey: String = "deviceUpdatedAtMillis"): Long {
        if (data == null) return -1L
        val clientVal = (data[clientKey] as? Number)?.toLong()
        if (clientVal != null && clientVal >= 0L) return clientVal
        return when (val serverUpdated = data["updatedAt"]) {
            is Timestamp -> serverUpdated.toDate().time
            is Date -> serverUpdated.time
            is Number -> serverUpdated.toLong()
            else -> 0L
        }
    }

    fun settingsCreateMap(userId: String, settings: AppSettings): Map<String, Any> = buildMap {
        put("userId", userId)
        putSettingsBody(settings)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun settingsUpdateMap(settings: AppSettings, existing: Map<String, Any>): Map<String, Any> = buildMap {
        putSettingsBody(settings)
        deleteIfMissingLocally("homePlaceId", settings.homePlaceId?.takeIf { it.isNotBlank() }, existing)
        deleteIfMissingLocally("zakatGoldPricePerGram", settings.zakatGoldPricePerGram.takeIf { it.isNotBlank() }, existing)
        deleteIfMissingLocally("zakatSilverPricePerGram", settings.zakatSilverPricePerGram.takeIf { it.isNotBlank() }, existing)
        deleteIfMissingLocally("fidyahMealCost", settings.fidyahMealCost.takeIf { it.isNotBlank() }, existing)
        put("updatedAt", FieldValue.serverTimestamp())
    }

    private fun MutableMap<String, Any>.putSettingsBody(settings: AppSettings) {
        put("themeMode", settings.themeMode.take(32).ifBlank { "system" })
        put("use24HourClock", settings.use24HourClock)
        put("calculationPreset", settings.calculation.preset.name.take(64))
        put("asrMethod", settings.calculation.asr.name.take(32))
        put("highLatitudeRule", settings.calculation.highLatitude.name.take(32))
        put("hijriSource", settings.hijriSource.take(64).ifBlank { "UMM_AL_QURA" })
        put("hijriAdjustmentDays", settings.hijriAdjustmentDays.coerceIn(-2, 2))
        put("snoozeMinutes", settings.snoozeMinutes.coerceIn(1, 60))
        put("qasrThresholdKm", settings.qasrThresholdKm.coerceIn(10.0, 500.0))
        put("manualTravelMode", settings.manualTravelMode)
        settings.homePlaceId?.takeIf { it.isNotBlank() }?.let { put("homePlaceId", it.take(128)) }
        put("zakatNisabStandard", if (settings.zakatNisabStandard == "SILVER") "SILVER" else "GOLD")
        settings.zakatGoldPricePerGram.takeIf { it.isNotBlank() }?.let { put("zakatGoldPricePerGram", it.take(32)) }
        settings.zakatSilverPricePerGram.takeIf { it.isNotBlank() }?.let { put("zakatSilverPricePerGram", it.take(32)) }
        settings.fidyahMealCost.takeIf { it.isNotBlank() }?.let { put("fidyahMealCost", it.take(32)) }
        put("remindersEnabled", settings.remindersEnabled)
        put("deviceUpdatedAtMillis", settings.settingsUpdatedAtMillis.coerceAtLeast(0L))
    }

    fun applyRemoteSettings(local: AppSettings, data: Map<String, Any>): AppSettings {
        val presetName = data["calculationPreset"] as? String
        val preset = CalculationPreset.entries.firstOrNull { it.name == presetName } ?: local.calculation.preset
        val asr = AsrShadowFactor.entries.firstOrNull { it.name == data["asrMethod"] } ?: local.calculation.asr
        val highLat = HighLatitudeRuleOption.entries.firstOrNull { it.name == data["highLatitudeRule"] }
            ?: local.calculation.highLatitude
        val updatedCalc = CalculationSettings.applyPreset(local.calculation, preset).copy(asr = asr, highLatitude = highLat)
        return local.copy(
            themeMode = (data["themeMode"] as? String) ?: local.themeMode,
            use24HourClock = (data["use24HourClock"] as? Boolean) ?: local.use24HourClock,
            calculation = updatedCalc,
            hijriSource = (data["hijriSource"] as? String) ?: local.hijriSource,
            hijriAdjustmentDays = ((data["hijriAdjustmentDays"] as? Number)?.toInt() ?: local.hijriAdjustmentDays).coerceIn(-2, 2),
            snoozeMinutes = ((data["snoozeMinutes"] as? Number)?.toInt() ?: local.snoozeMinutes).coerceIn(1, 60),
            qasrThresholdKm = ((data["qasrThresholdKm"] as? Number)?.toDouble() ?: local.qasrThresholdKm).coerceIn(10.0, 500.0),
            manualTravelMode = (data["manualTravelMode"] as? Boolean) ?: local.manualTravelMode,
            homePlaceId = (data["homePlaceId"] as? String)?.takeIf { it.isNotBlank() },
            zakatNisabStandard = (data["zakatNisabStandard"] as? String) ?: local.zakatNisabStandard,
            zakatGoldPricePerGram = (data["zakatGoldPricePerGram"] as? String).orEmpty(),
            zakatSilverPricePerGram = (data["zakatSilverPricePerGram"] as? String).orEmpty(),
            fidyahMealCost = (data["fidyahMealCost"] as? String).orEmpty(),
            remindersEnabled = (data["remindersEnabled"] as? Boolean) ?: local.remindersEnabled,
            settingsUpdatedAtMillis = ((data["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: local.settingsUpdatedAtMillis).coerceAtLeast(0L)
        )
    }

    fun placeMap(userId: String, place: SavedPlace, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) put("userId", userId)
        put("displayName", place.displayName.take(160).ifBlank { "Saved Place" })
        place.latitude?.takeIf { it in -90.0..90.0 }?.let { put("latitude", it) }
        place.longitude?.takeIf { it in -180.0..180.0 }?.let { put("longitude", it) }
        put("geofenceRadiusMeters", place.geofenceRadiusMeters.coerceIn(50, 50_000))
        put("timezoneId", place.timezoneId.take(80).ifBlank { "UTC" })
        place.mosqueProfileId?.takeIf { it.isNotBlank() }?.let { put("mosqueProfileId", it.take(128)) }
        put("priorityRank", place.priorityRank.coerceIn(0, 100_000))
        put("enabled", place.isEnabled)
        put("priorityLocation", place.isPriorityLocation)
        put("deviceUpdatedAtMillis", place.updatedAt.coerceAtLeast(0L))
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("latitude", place.latitude, existing)
            deleteIfMissingLocally("longitude", place.longitude, existing)
            deleteIfMissingLocally("mosqueProfileId", place.mosqueProfileId?.takeIf { it.isNotBlank() }, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun placeFromRemote(docId: String, data: Map<String, Any>): SavedPlaceEntity? {
        val displayName = (data["displayName"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val updatedAt = remoteTimestampMillis(data).coerceAtLeast(0L)
        return SavedPlaceEntity(
            id = docId,
            displayName = displayName,
            latitude = (data["latitude"] as? Number)?.toDouble(),
            longitude = (data["longitude"] as? Number)?.toDouble(),
            geofenceRadiusMeters = ((data["geofenceRadiusMeters"] as? Number)?.toInt() ?: 250).coerceIn(50, 50_000),
            timezoneId = (data["timezoneId"] as? String)?.takeIf { it.isNotBlank() } ?: java.time.ZoneId.systemDefault().id,
            mosqueProfileId = (data["mosqueProfileId"] as? String)?.takeIf { it.isNotBlank() },
            priorityRank = ((data["priorityRank"] as? Number)?.toInt() ?: 100).coerceIn(0, 100_000),
            isEnabled = (data["enabled"] as? Boolean) ?: true,
            isPriorityLocation = (data["priorityLocation"] as? Boolean) ?: false,
            createdAt = updatedAt,
            updatedAt = updatedAt
        )
    }

    fun mosqueMap(userId: String, mosque: MosqueProfile, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) put("userId", userId)
        put("name", mosque.name.take(160).ifBlank { "Mosque" })
        put("addressLabel", mosque.addressLabel.take(300))
        mosque.latitude?.takeIf { it in -90.0..90.0 }?.let { put("latitude", it) }
        mosque.longitude?.takeIf { it in -180.0..180.0 }?.let { put("longitude", it) }
        put("timezoneId", mosque.timezoneId.take(80).ifBlank { "UTC" })
        put("enabled", mosque.isEnabled)
        put("archived", mosque.isArchived)
        put("userPriority", mosque.userPriority.coerceIn(0, 100_000))
        put("notes", mosque.notes.take(2000))
        put("scheduleRevision", mosque.scheduleRevision.coerceAtLeast(0L))
        put("deviceUpdatedAtMillis", mosque.updatedAt.coerceAtLeast(0L))
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("latitude", mosque.latitude, existing)
            deleteIfMissingLocally("longitude", mosque.longitude, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun mosqueFromRemote(docId: String, data: Map<String, Any>): MosqueProfileEntity? {
        val name = (data["name"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val updatedAt = remoteTimestampMillis(data).coerceAtLeast(0L)
        return MosqueProfileEntity(
            id = docId,
            name = name,
            addressLabel = (data["addressLabel"] as? String).orEmpty(),
            latitude = (data["latitude"] as? Number)?.toDouble(),
            longitude = (data["longitude"] as? Number)?.toDouble(),
            timezoneId = (data["timezoneId"] as? String)?.takeIf { it.isNotBlank() } ?: java.time.ZoneId.systemDefault().id,
            isEnabled = (data["enabled"] as? Boolean) ?: true,
            isArchived = (data["archived"] as? Boolean) ?: false,
            userPriority = ((data["userPriority"] as? Number)?.toInt() ?: 100).coerceIn(0, 100_000),
            notes = (data["notes"] as? String).orEmpty(),
            scheduleRevision = ((data["scheduleRevision"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            defaultReminderProfileId = null,
            createdAt = updatedAt,
            updatedAt = updatedAt
        )
    }

    fun overrideMap(userId: String, ov: ManualOverride, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("mosqueId", ov.mosqueId.take(128))
        }
        put("date", ov.date.toString().take(20))
        put("prayer", ov.prayer.name.take(32))
        ov.adhan?.takeIf { it.isNotBlank() }?.let { put("adhan", it.take(16)) }
        ov.iqamah?.takeIf { it.isNotBlank() }?.let { put("iqamah", it.take(16)) }
        put("deviceUpdatedAtMillis", ov.updatedAt.coerceAtLeast(0L))
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("adhan", ov.adhan?.takeIf { it.isNotBlank() }, existing)
            deleteIfMissingLocally("iqamah", ov.iqamah?.takeIf { it.isNotBlank() }, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun overrideFromRemote(data: Map<String, Any>): ManualOverrideEntity? {
        val mosqueId = (data["mosqueId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val date = (data["date"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val prayer = (data["prayer"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return ManualOverrideEntity(
            mosqueId = mosqueId, date = date, prayer = prayer,
            adhan = (data["adhan"] as? String)?.takeIf { it.isNotBlank() },
            iqamah = (data["iqamah"] as? String)?.takeIf { it.isNotBlank() },
            updatedAt = remoteTimestampMillis(data).coerceAtLeast(0L)
        )
    }

    fun reminderPrefMap(userId: String, pref: ReminderPreference, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("mosqueId", pref.mosqueId.take(128))
        }
        put("prayer", pref.prayer.name.take(32))
        put("adhanEnabled", pref.adhanEnabled)
        put("iqamahEnabled", pref.iqamahEnabled)
        pref.preAdhanMinutes?.takeIf { it in 0..180 }?.let { put("preAdhanMinutes", it) }
        pref.preIqamahMinutes?.takeIf { it in 0..180 }?.let { put("preIqamahMinutes", it) }
        put("soundMode", pref.soundMode.name.take(32))
        put("deviceUpdatedAtMillis", pref.updatedAt.coerceAtLeast(0L))
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("preAdhanMinutes", pref.preAdhanMinutes?.takeIf { it in 0..180 }, existing)
            deleteIfMissingLocally("preIqamahMinutes", pref.preIqamahMinutes?.takeIf { it in 0..180 }, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun reminderPrefFromRemote(data: Map<String, Any>, preservedCustomSoundUri: String? = null): ReminderPreferenceEntity? {
        val mosqueId = (data["mosqueId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val prayer = (data["prayer"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val mode = (data["soundMode"] as? String) ?: "SYSTEM"
        return ReminderPreferenceEntity(
            mosqueId = mosqueId, prayer = prayer,
            adhanEnabled = (data["adhanEnabled"] as? Boolean) ?: true,
            iqamahEnabled = (data["iqamahEnabled"] as? Boolean) ?: true,
            preAdhanMinutes = (data["preAdhanMinutes"] as? Number)?.toInt()?.coerceIn(0, 180),
            preIqamahMinutes = (data["preIqamahMinutes"] as? Number)?.toInt()?.coerceIn(0, 180),
            soundMode = mode,
            customSoundUri = if (mode == "CUSTOM_AUDIO") preservedCustomSoundUri else null,
            updatedAt = remoteTimestampMillis(data).coerceAtLeast(0L)
        )
    }

    fun scheduleMap(userId: String, schedule: MosqueSchedule, entries: List<ScheduleEntry>, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> =
        FirestoreSyncEntityMappers.scheduleMap(userId, schedule, entries, isCreate, existing)
    fun scheduleFromRemote(docId: String, data: Map<String, Any>): Pair<MosqueScheduleEntity, List<ScheduleEntryEntity>>? =
        FirestoreSyncEntityMappers.scheduleFromRemote(docId, data)
    fun prayerLogMap(userId: String, entity: PrayerHistoryEntity, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> =
        FirestoreSyncEntityMappers.prayerLogMap(userId, entity, isCreate, existing)
    fun prayerLogFromRemote(docId: String, data: Map<String, Any>): PrayerHistoryEntity? =
        FirestoreSyncEntityMappers.prayerLogFromRemote(docId, data)
    fun qadaMap(userId: String, entity: QadaRecordEntity, isCreate: Boolean): Map<String, Any> =
        FirestoreSyncEntityMappers.qadaMap(userId, entity, isCreate)
    fun qadaFromRemote(docId: String, data: Map<String, Any>): QadaRecordEntity? =
        FirestoreSyncEntityMappers.qadaFromRemote(docId, data)
    fun quranSessionMap(userId: String, entity: QuranSessionEntity, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> =
        FirestoreSyncEntityMappers.quranSessionMap(userId, entity, isCreate, existing)
    fun quranSessionFromRemote(docId: String, data: Map<String, Any>): QuranSessionEntity? =
        FirestoreSyncEntityMappers.quranSessionFromRemote(docId, data)
    fun quranBookmarkMap(userId: String, rukuKey: String, bookmarked: Boolean, note: String, updatedAtMillis: Long, isCreate: Boolean): Map<String, Any> =
        FirestoreSyncEntityMappers.quranBookmarkMap(userId, rukuKey, bookmarked, note, updatedAtMillis, isCreate)
    fun duaMap(userId: String, dua: PersonalDuaEntry, isCreate: Boolean): Map<String, Any> =
        FirestoreSyncEntityMappers.duaMap(userId, dua, isCreate)
    fun duaFromRemote(docId: String, data: Map<String, Any>): PersonalDuaEntry? =
        FirestoreSyncEntityMappers.duaFromRemote(docId, data)
    fun zakatSnapshotMap(userId: String, snap: ZakatSnapshotEntity, isCreate: Boolean): Map<String, Any> =
        FirestoreSyncEntityMappers.zakatSnapshotMap(userId, snap, isCreate)
    fun zakatSnapshotFromRemote(docId: String, data: Map<String, Any>): ZakatSnapshotEntity? =
        FirestoreSyncEntityMappers.zakatSnapshotFromRemote(docId, data)
    fun tombstoneMap(userId: String, entityType: SyncEntityType, docId: String, deletedAtMillis: Long, isCreate: Boolean): Map<String, Any> =
        FirestoreSyncEntityMappers.tombstoneMap(userId, entityType, docId, deletedAtMillis, isCreate)
    fun tombstoneFromRemote(tombstoneDocId: String, data: Map<String, Any>): SyncTombstoneEntity? =
        FirestoreSyncEntityMappers.tombstoneFromRemote(tombstoneDocId, data)
}
