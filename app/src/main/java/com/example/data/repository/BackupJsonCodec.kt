package com.example.data.repository

import com.example.data.local.NamazDatabase
import com.example.data.local.entity.ManualOverrideEntity
import com.example.data.local.entity.MosqueProfileEntity
import com.example.data.local.entity.MosqueScheduleEntity
import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.QadaRecordEntity
import com.example.data.local.entity.QuranGoalEntity
import com.example.data.local.entity.QuranSessionEntity
import com.example.data.local.entity.ReminderPreferenceEntity
import com.example.data.local.entity.SavedPlaceEntity
import com.example.data.local.entity.ScheduleEntryEntity
import com.example.data.local.entity.ZakatSnapshotEntity
import com.example.domain.model.GeoMath
import com.example.domain.model.PrayerName
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal object BackupJsonCodec {

    suspend fun exportJson(
        database: NamazDatabase,
        settingsRepository: SettingsRepository
    ): String {
        val snapshot = MosqueRepository(database).snapshot()
        val prayerDao = database.prayerDao()
        val quranDao = database.quranDao()
        val zakatDao = database.zakatDao()

        val json = JSONObject().apply {
            put("schemaVersion", BackupRepository.SCHEMA_VERSION)
            put("app", "Namaz Times")
            put("exportedAt", Instant.now().toString())
            put("settings", JSONObject(settingsRepository.encode(settingsRepository.current())))
            put("places", JSONArray().apply {
                snapshot.places.forEach { place ->
                    put(JSONObject().apply {
                        put("id", place.id)
                        put("displayName", place.displayName)
                        putNullable("latitude", place.latitude)
                        putNullable("longitude", place.longitude)
                        put("geofenceRadiusMeters", place.geofenceRadiusMeters)
                        put("timezoneId", place.timezoneId)
                        putNullable("mosqueProfileId", place.mosqueProfileId)
                        put("priorityRank", place.priorityRank)
                        put("isEnabled", place.isEnabled)
                        put("isPriorityLocation", place.isPriorityLocation)
                        put("createdAt", place.createdAt)
                        put("updatedAt", place.updatedAt)
                    })
                }
            })
            put("mosques", JSONArray().apply {
                snapshot.mosques.forEach { mosque ->
                    put(JSONObject().apply {
                        put("id", mosque.id)
                        put("name", mosque.name)
                        put("addressLabel", mosque.addressLabel)
                        putNullable("latitude", mosque.latitude)
                        putNullable("longitude", mosque.longitude)
                        put("timezoneId", mosque.timezoneId)
                        put("isEnabled", mosque.isEnabled)
                        put("isArchived", mosque.isArchived)
                        put("userPriority", mosque.userPriority)
                        put("notes", mosque.notes)
                        put("scheduleRevision", mosque.scheduleRevision)
                        putNullable("defaultReminderProfileId", mosque.defaultReminderProfileId)
                        put("createdAt", mosque.createdAt)
                        put("updatedAt", mosque.updatedAt)
                    })
                }
            })
            put("schedules", JSONArray().apply {
                snapshot.schedules.forEach { schedule ->
                    put(JSONObject().apply {
                        put("id", schedule.id)
                        put("mosqueId", schedule.mosqueId)
                        put("kind", schedule.kind.name)
                        put("label", schedule.label)
                        putNullable("weekday", schedule.weekday)
                        putNullable("effectiveFrom", schedule.effectiveFrom?.toString())
                        putNullable("effectiveUntil", schedule.effectiveUntil?.toString())
                        put("revision", schedule.revision)
                        put("isActive", schedule.isActive)
                        put("createdAt", schedule.createdAt)
                        put("updatedAt", schedule.updatedAt)
                    })
                }
            })
            put("entries", JSONArray().apply {
                snapshot.entries.forEach { entry ->
                    put(JSONObject().apply {
                        put("scheduleId", entry.scheduleId)
                        put("prayer", entry.prayer.name)
                        putNullable("adhan", entry.adhan)
                        putNullable("iqamah", entry.iqamah)
                        put("adhanReminder", entry.adhanReminder)
                        put("iqamahReminder", entry.iqamahReminder)
                        put("note", entry.note)
                        putNullable("khutbah", entry.khutbah)
                        putNullable("jumuah", entry.jumuah)
                        putNullable("secondJumuah", entry.secondJumuah)
                        put("fridayNote", entry.fridayNote)
                    })
                }
            })
            put("overrides", JSONArray().apply {
                snapshot.overrides.forEach { override ->
                    put(JSONObject().apply {
                        put("mosqueId", override.mosqueId)
                        put("date", override.date.toString())
                        put("prayer", override.prayer.name)
                        putNullable("adhan", override.adhan)
                        putNullable("iqamah", override.iqamah)
                    })
                }
            })
            put("reminderPreferences", JSONArray().apply {
                snapshot.reminderPreferences.forEach { preference ->
                    put(JSONObject().apply {
                        put("mosqueId", preference.mosqueId)
                        put("prayer", preference.prayer.name)
                        put("adhanEnabled", preference.adhanEnabled)
                        put("iqamahEnabled", preference.iqamahEnabled)
                        putNullable("preAdhanMinutes", preference.preAdhanMinutes)
                        putNullable("preIqamahMinutes", preference.preIqamahMinutes)
                        put("soundMode", preference.soundMode.name)
                        putNullable("customSoundUri", preference.customSoundUri)
                    })
                }
            })
            put("history", JSONArray().apply {
                prayerDao.getHistoryBetween("0001-01-01", "9999-12-31").forEach { record ->
                    put(JSONObject().apply {
                        put("id", record.id)
                        put("prayer", record.prayer)
                        put("trackingDate", record.trackingDate)
                        putNullable("scheduledAdhanMillis", record.scheduledAdhanMillis)
                        putNullable("scheduledIqamahMillis", record.scheduledIqamahMillis)
                        put("completedAtMillis", record.completedAtMillis)
                        putNullable("mosqueId", record.mosqueId)
                        putNullable("placeId", record.placeId)
                        putNullable("scheduleRevision", record.scheduleRevision)
                        put("context", record.context)
                        put("tags", record.tags)
                        put("note", record.note)
                        put("createdAt", record.createdAt)
                        put("updatedAt", record.updatedAt)
                    })
                }
            })
            put("qada", JSONArray().apply {
                prayerDao.getQada().forEach { record ->
                    put(JSONObject().apply {
                        put("id", record.id)
                        put("prayer", record.prayer)
                        put("performedDate", record.performedDate)
                        put("note", record.note)
                        put("createdAt", record.createdAt)
                    })
                }
            })
            put("quranSessions", JSONArray().apply {
                quranDao.getSessions().forEach { session ->
                    put(JSONObject().apply {
                        put("id", session.id)
                        put("dateKey", session.dateKey)
                        put("occurredAtMillis", session.occurredAtMillis)
                        put("rukus", session.rukus)
                        putNullable("surah", session.surah)
                        putNullable("rukuNumber", session.rukuNumber)
                        put("note", session.note)
                        put("isCorrection", session.isCorrection)
                        putNullable("correctionReason", session.correctionReason)
                        put("createdAt", session.createdAt)
                    })
                }
            })
            put("quranGoals", JSONArray().apply {
                quranDao.getGoals().forEach { goal ->
                    put(JSONObject().apply {
                        put("effectiveFrom", goal.effectiveFrom)
                        put("dailyGoal", goal.dailyGoal)
                    })
                }
            })
            put("zakatSnapshots", JSONArray().apply {
                zakatDao.getAll().forEach { snap ->
                    put(JSONObject().apply {
                        put("id", snap.id)
                        put("label", snap.label)
                        put("hijriYear", snap.hijriYear)
                        put("gregorianDate", snap.gregorianDate)
                        put("nisabStandard", snap.nisabStandard)
                        put("nisabThresholdAmount", snap.nisabThresholdAmount)
                        put("totalAssets", snap.totalAssets)
                        put("totalLiabilities", snap.totalLiabilities)
                        put("netZakatableWealth", snap.netZakatableWealth)
                        put("zakatDue", snap.zakatDue)
                        put("aboveNisab", snap.aboveNisab)
                        put("note", snap.note)
                        put("savedAtMillis", snap.savedAtMillis)
                    })
                }
            })
        }
        return json.toString(2)
    }

    suspend fun importAllTables(database: NamazDatabase, json: JSONObject) {
        importPlaces(database, json.optJSONArray("places"))
        importMosques(database, json.optJSONArray("mosques"))
        importSchedules(database, json.optJSONArray("schedules"))
        importEntries(database, json.optJSONArray("entries"))
        importOverrides(database, json.optJSONArray("overrides"))
        importReminderPreferences(database, json.optJSONArray("reminderPreferences"))
        importHistory(database, json.optJSONArray("history"))
        importQada(database, json.optJSONArray("qada"))
        importQuranSessions(database, json.optJSONArray("quranSessions"))
        importQuranGoals(database, json.optJSONArray("quranGoals"))
        importZakatSnapshots(database, json.optJSONArray("zakatSnapshots"))
    }

    private suspend fun importPlaces(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: continue
            val lat = row.optDoubleOrNull("latitude")?.takeIf { GeoMath.isValidLatitude(it) }
            val lon = row.optDoubleOrNull("longitude")?.takeIf { GeoMath.isValidLongitude(it) }
            database.placeDao().upsert(
                SavedPlaceEntity(
                    id = id,
                    displayName = row.optString("displayName", "Imported place"),
                    latitude = lat,
                    longitude = lon,
                    geofenceRadiusMeters = row.optInt("geofenceRadiusMeters", 250).coerceAtLeast(100),
                    timezoneId = sanitizeZoneId(row.optStringOrNull("timezoneId")),
                    mosqueProfileId = row.optStringOrNull("mosqueProfileId"),
                    priorityRank = row.optInt("priorityRank", 100),
                    isEnabled = row.optBoolean("isEnabled", true),
                    isPriorityLocation = row.optBoolean("isPriorityLocation", false),
                    createdAt = row.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun importMosques(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: continue
            val lat = row.optDoubleOrNull("latitude")?.takeIf { GeoMath.isValidLatitude(it) }
            val lon = row.optDoubleOrNull("longitude")?.takeIf { GeoMath.isValidLongitude(it) }
            database.mosqueDao().upsertProfile(
                MosqueProfileEntity(
                    id = id,
                    name = row.optString("name", "Imported mosque"),
                    addressLabel = row.optString("addressLabel", ""),
                    latitude = lat,
                    longitude = lon,
                    timezoneId = sanitizeZoneId(row.optStringOrNull("timezoneId")),
                    isEnabled = row.optBoolean("isEnabled", true),
                    isArchived = row.optBoolean("isArchived", false),
                    userPriority = row.optInt("userPriority", 100),
                    notes = row.optString("notes", ""),
                    scheduleRevision = row.optLong("scheduleRevision", 0L),
                    defaultReminderProfileId = row.optStringOrNull("defaultReminderProfileId"),
                    createdAt = row.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun importSchedules(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: continue
            val mosqueId = row.optString("mosqueId").takeIf { it.isNotBlank() } ?: continue
            database.mosqueDao().upsertSchedule(
                MosqueScheduleEntity(
                    id = id,
                    mosqueId = mosqueId,
                    kind = row.optString("kind", "FIXED"),
                    label = row.optString("label", ""),
                    weekday = row.optIntOrNull("weekday"),
                    effectiveFrom = parseLocalDateOrNull(row.optStringOrNull("effectiveFrom")),
                    effectiveUntil = parseLocalDateOrNull(row.optStringOrNull("effectiveUntil")),
                    revision = row.optLong("revision", 1L),
                    isActive = row.optBoolean("isActive", true),
                    createdAt = row.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun importEntries(database: NamazDatabase, array: JSONArray?) {
        val entries = mutableListOf<ScheduleEntryEntity>()
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val scheduleId = row.optString("scheduleId").takeIf { it.isNotBlank() } ?: continue
            val prayer = row.optString("prayer").takeIf { it.isNotBlank() } ?: continue
            entries += ScheduleEntryEntity(
                scheduleId = scheduleId,
                prayer = prayer,
                adhan = row.optStringOrNull("adhan"),
                iqamah = row.optStringOrNull("iqamah"),
                adhanReminder = row.optBoolean("adhanReminder", true),
                iqamahReminder = row.optBoolean("iqamahReminder", true),
                note = row.optString("note", ""),
                khutbah = row.optStringOrNull("khutbah"),
                jumuah = row.optStringOrNull("jumuah"),
                secondJumuah = row.optStringOrNull("secondJumuah"),
                fridayNote = row.optString("fridayNote", "")
            )
        }
        if (entries.isNotEmpty()) database.mosqueDao().upsertEntries(entries)
    }

    private suspend fun importOverrides(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val mosqueId = row.optString("mosqueId").takeIf { it.isNotBlank() } ?: continue
            val date = parseLocalDateOrNull(row.optStringOrNull("date")) ?: continue
            val prayer = PrayerName.fromKey(row.optString("prayer"))?.name ?: continue
            database.mosqueDao().upsertOverride(
                ManualOverrideEntity(
                    mosqueId = mosqueId,
                    date = date,
                    prayer = prayer,
                    adhan = row.optStringOrNull("adhan"),
                    iqamah = row.optStringOrNull("iqamah")
                )
            )
        }
    }

    private suspend fun importReminderPreferences(database: NamazDatabase, array: JSONArray?) {
        val preferences = mutableListOf<ReminderPreferenceEntity>()
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val mosqueId = row.optString("mosqueId").takeIf { it.isNotBlank() } ?: continue
            val prayer = PrayerName.fromKey(row.optString("prayer"))?.name ?: continue
            preferences += ReminderPreferenceEntity(
                mosqueId = mosqueId,
                prayer = prayer,
                adhanEnabled = row.optBoolean("adhanEnabled", true),
                iqamahEnabled = row.optBoolean("iqamahEnabled", true),
                preAdhanMinutes = row.optIntOrNull("preAdhanMinutes"),
                preIqamahMinutes = row.optIntOrNull("preIqamahMinutes"),
                soundMode = row.optString("soundMode", "SYSTEM"),
                customSoundUri = row.optStringOrNull("customSoundUri")
            )
        }
        if (preferences.isNotEmpty()) database.mosqueDao().upsertReminderPreferences(preferences)
    }

    private suspend fun importHistory(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val prayer = PrayerName.fromKey(row.optString("prayer"))?.name ?: continue
            val trackingDate = parseLocalDateOrNull(row.optStringOrNull("trackingDate")) ?: continue
            val existing = database.prayerDao().findHistory(prayer, trackingDate)
            database.prayerDao().upsertHistory(
                PrayerHistoryEntity(
                    id = existing?.id ?: row.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                    prayer = prayer,
                    trackingDate = trackingDate,
                    scheduledAdhanMillis = row.optLongOrNull("scheduledAdhanMillis"),
                    scheduledIqamahMillis = row.optLongOrNull("scheduledIqamahMillis"),
                    completedAtMillis = row.optLong("completedAtMillis", System.currentTimeMillis()),
                    mosqueId = row.optStringOrNull("mosqueId"),
                    placeId = row.optStringOrNull("placeId"),
                    scheduleRevision = row.optLongOrNull("scheduleRevision"),
                    context = row.optString("context", ""),
                    tags = row.optString("tags", ""),
                    note = row.optString("note", ""),
                    createdAt = row.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun importQada(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val prayer = PrayerName.fromKey(row.optString("prayer"))?.name ?: continue
            val date = parseLocalDateOrNull(row.optStringOrNull("performedDate")) ?: continue
            database.prayerDao().upsertQada(
                QadaRecordEntity(
                    id = row.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                    prayer = prayer,
                    performedDate = date,
                    note = row.optString("note", ""),
                    createdAt = row.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private suspend fun importQuranSessions(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val dateKey = parseLocalDateOrNull(row.optStringOrNull("dateKey")) ?: continue
            val rukus = row.optInt("rukus", 0).coerceIn(-100, 100)
            if (rukus == 0) continue
            database.quranDao().upsertSession(
                QuranSessionEntity(
                    id = row.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                    dateKey = dateKey,
                    occurredAtMillis = row.optLong("occurredAtMillis", System.currentTimeMillis()),
                    rukus = rukus,
                    surah = row.optStringOrNull("surah"),
                    rukuNumber = row.optIntOrNull("rukuNumber"),
                    note = row.optString("note", ""),
                    isCorrection = row.optBoolean("isCorrection", false),
                    correctionReason = row.optStringOrNull("correctionReason"),
                    createdAt = row.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private suspend fun importQuranGoals(database: NamazDatabase, array: JSONArray?) {
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val effectiveFrom = parseLocalDateOrNull(row.optStringOrNull("effectiveFrom")) ?: continue
            database.quranDao().upsertGoal(
                QuranGoalEntity(
                    effectiveFrom = effectiveFrom,
                    dailyGoal = row.optInt("dailyGoal", 1).coerceIn(0, 50)
                )
            )
        }
    }

    private suspend fun importZakatSnapshots(database: NamazDatabase, array: JSONArray?) {
        val entities = mutableListOf<ZakatSnapshotEntity>()
        for (index in 0 until (array?.length() ?: 0)) {
            val row = array?.optJSONObject(index) ?: continue
            val id = row.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val label = row.optString("label").takeIf { it.isNotBlank() } ?: continue
            val gregorianDate = parseLocalDateOrNull(row.optStringOrNull("gregorianDate")) ?: LocalDate.now().toString()
            entities += ZakatSnapshotEntity(
                id = id,
                label = label,
                hijriYear = row.optString("hijriYear", "1447 AH"),
                gregorianDate = gregorianDate,
                nisabStandard = row.optString("nisabStandard", "GOLD"),
                nisabThresholdAmount = row.optFiniteDouble("nisabThresholdAmount", 0.0).coerceAtLeast(0.0),
                totalAssets = row.optFiniteDouble("totalAssets", 0.0).coerceAtLeast(0.0),
                totalLiabilities = row.optFiniteDouble("totalLiabilities", 0.0).coerceAtLeast(0.0),
                netZakatableWealth = row.optFiniteDouble("netZakatableWealth", 0.0),
                zakatDue = row.optFiniteDouble("zakatDue", 0.0).coerceAtLeast(0.0),
                aboveNisab = row.optBoolean("aboveNisab", false),
                note = row.optString("note", ""),
                savedAtMillis = row.optLong("savedAtMillis", System.currentTimeMillis())
            )
        }
        if (entities.isNotEmpty()) database.zakatDao().upsertAll(entities)
    }

    private fun parseLocalDateOrNull(raw: String?): String? =
        raw?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it).toString() }.getOrNull() }

    private fun sanitizeZoneId(raw: String?): String =
        raw?.takeIf { it.isNotBlank() }?.let { runCatching { ZoneId.of(it).id }.getOrNull() }
            ?: ZoneId.systemDefault().id
}

private fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() }
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    return optDouble(key).takeIf { it.isFinite() }
}

private fun JSONObject.optFiniteDouble(key: String, fallback: Double): Double {
    if (!has(key) || isNull(key)) return fallback
    return optDouble(key, fallback).takeIf { it.isFinite() } ?: fallback
}

private fun JSONObject.optLongOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return optLong(key)
}

private fun JSONObject.optIntOrNull(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return optInt(key)
}
