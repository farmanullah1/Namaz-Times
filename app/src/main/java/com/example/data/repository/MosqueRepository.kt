package com.example.data.repository

import com.example.data.local.Mappers.toDomain
import com.example.data.local.Mappers.toEntity
import com.example.data.local.NamazDatabase
import com.example.data.local.entity.ManualOverrideEntity
import com.example.data.local.entity.ReminderPreferenceEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.TombstoneIds
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.ReminderPreference
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.domain.model.WallClock
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.validatePrayerEntries
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class MosqueSnapshot(
    val places: List<SavedPlace>,
    val mosques: List<MosqueProfile>,
    val schedules: List<MosqueSchedule>,
    val entries: List<ScheduleEntry>,
    val overrides: List<ManualOverride>,
    val reminderPreferences: List<ReminderPreference>
) {
    fun mosque(id: String?): MosqueProfile? = mosques.firstOrNull { it.id == id }
    fun place(id: String?): SavedPlace? = places.firstOrNull { it.id == id }
    fun entriesFor(scheduleId: String): List<ScheduleEntry> = entries.filter { it.scheduleId == scheduleId }
    fun schedulesFor(mosqueId: String): List<MosqueSchedule> = schedules.filter { it.mosqueId == mosqueId }
}

class MosqueRepository(private val database: NamazDatabase) {

    private val resolver = MosqueScheduleResolver()

    val places: Flow<List<SavedPlace>> = database.placeDao().observeAll()
        .map { rows -> rows.map { it.toDomain() } }

    val mosques: Flow<List<MosqueProfile>> = database.mosqueDao().observeProfiles()
        .map { rows -> rows.map { it.toDomain() } }

    suspend fun snapshot(): MosqueSnapshot {
        val mosqueDao = database.mosqueDao()
        return MosqueSnapshot(
            places = database.placeDao().getAll().map { it.toDomain() },
            mosques = mosqueDao.getProfiles().map { it.toDomain() },
            schedules = mosqueDao.getSchedules().map { it.toDomain() },
            entries = mosqueDao.getAllEntries().map { it.toDomain() },
            overrides = mosqueDao.getAllOverrides().map { it.toDomain() },
            reminderPreferences = mosqueDao.getReminderPreferences().map { it.toDomain() }
        )
    }

    suspend fun upsertMosque(mosque: MosqueProfile) = database.withTransaction {
        val now = System.currentTimeMillis()
        val existing = database.mosqueDao().getProfile(mosque.id)
        val entity = mosque.copy(
            createdAt = existing?.createdAt ?: if (mosque.createdAt == 0L) now else mosque.createdAt,
            updatedAt = now,
            scheduleRevision = existing?.scheduleRevision ?: mosque.scheduleRevision
        ).toEntity()
        database.mosqueDao().upsertProfile(entity)
        clearTombstone(SyncEntityType.MOSQUE, entity.id)
    }

    suspend fun deleteMosque(mosqueId: String) = database.withTransaction {
        val now = System.currentTimeMillis()
        val mosqueDao = database.mosqueDao()
        val tombstones = buildList {
            add(createTombstone(SyncEntityType.MOSQUE, mosqueId, now))
            mosqueDao.getSchedulesForMosque(mosqueId).forEach { sched ->
                add(createTombstone(SyncEntityType.SCHEDULE, sched.id, now))
            }
            mosqueDao.getAllOverrides().filter { it.mosqueId == mosqueId }.forEach { ov ->
                add(createTombstone(SyncEntityType.OVERRIDE, TombstoneIds.overrideRawKey(ov.mosqueId, ov.date, ov.prayer), now))
            }
            mosqueDao.getReminderPreferences(mosqueId).forEach { pref ->
                add(createTombstone(SyncEntityType.REMINDER_PREF, TombstoneIds.reminderPrefRawKey(pref.mosqueId, pref.prayer), now))
            }
        }
        database.tombstoneDao().upsertAll(tombstones)
        database.placeDao().clearMosqueLinks(mosqueId)
        mosqueDao.deleteProfile(mosqueId)
    }

    suspend fun duplicateMosque(mosqueId: String): Result<String> {
        val snapshot = snapshot()
        val source = snapshot.mosque(mosqueId)
            ?: return Result.failure(IllegalArgumentException("The selected mosque could not be found."))
        val newMosqueId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val copyName = if (source.name.endsWith("(Copy)", ignoreCase = true)) {
            source.name
        } else {
            "${source.name} (Copy)"
        }.take(80)
        val clonedProfile = source.copy(
            id = newMosqueId,
            name = copyName,
            isArchived = false,
            scheduleRevision = 1,
            createdAt = now,
            updatedAt = now
        )
        val sourceSchedules = snapshot.schedulesFor(mosqueId)
        val sourcePrefs = snapshot.reminderPreferences.filter { it.mosqueId == mosqueId }
        database.withTransaction {
            val mosqueDao = database.mosqueDao()
            mosqueDao.upsertProfile(clonedProfile.toEntity())
            sourceSchedules.forEach { sched ->
                val newScheduleId = UUID.randomUUID().toString()
                mosqueDao.upsertSchedule(
                    sched.copy(
                        id = newScheduleId,
                        mosqueId = newMosqueId,
                        revision = 1,
                        createdAt = now,
                        updatedAt = now
                    ).toEntity()
                )
                val clonedEntries = snapshot.entriesFor(sched.id).map { entry ->
                    entry.copy(scheduleId = newScheduleId).toEntity()
                }
                if (clonedEntries.isNotEmpty()) {
                    mosqueDao.upsertEntries(clonedEntries)
                }
            }
            if (sourcePrefs.isNotEmpty()) {
                mosqueDao.upsertReminderPreferences(
                    sourcePrefs.map { pref ->
                        ReminderPreferenceEntity(
                            mosqueId = newMosqueId,
                            prayer = pref.prayer.name,
                            adhanEnabled = pref.adhanEnabled,
                            iqamahEnabled = pref.iqamahEnabled,
                            preAdhanMinutes = pref.preAdhanMinutes,
                            preIqamahMinutes = pref.preIqamahMinutes,
                            soundMode = pref.soundMode.name,
                            customSoundUri = pref.customSoundUri,
                            updatedAt = now
                        )
                    }
                )
            }
        }
        return Result.success(newMosqueId)
    }

    suspend fun upsertPlace(place: SavedPlace) = database.withTransaction {
        val now = System.currentTimeMillis()
        val existing = database.placeDao().getById(place.id)
        database.placeDao().upsert(
            place.copy(
                createdAt = existing?.createdAt ?: if (place.createdAt == 0L) now else place.createdAt,
                updatedAt = now
            ).toEntity()
        )
        clearTombstone(SyncEntityType.PLACE, place.id)
    }

    suspend fun deletePlace(placeId: String) = database.withTransaction {
        val now = System.currentTimeMillis()
        database.tombstoneDao().upsert(createTombstone(SyncEntityType.PLACE, placeId, now))
        database.placeDao().deleteById(placeId)
    }

    suspend fun deleteSchedule(schedule: MosqueSchedule) = database.withTransaction {
        val now = System.currentTimeMillis()
        database.tombstoneDao().upsert(createTombstone(SyncEntityType.SCHEDULE, schedule.id, now))
        database.mosqueDao().deleteSchedule(schedule.id)
        bumpRevision(schedule.mosqueId)
    }

    suspend fun saveSchedule(
        mosqueId: String,
        schedule: MosqueSchedule,
        entries: List<ScheduleEntry>,
        confirmIqamahBeforeAdhan: Boolean
    ): Result<Long> {
        val snapshot = snapshot()
        val mosque = snapshot.mosque(mosqueId)
            ?: return Result.failure(IllegalArgumentException("Save the mosque profile before adding a timetable."))
        val existingSchedules = snapshot.schedulesFor(mosqueId)

        val conflict = resolver.validateNoConflict(schedule.copy(mosqueId = mosqueId), existingSchedules)
        if (conflict != null) return Result.failure(IllegalArgumentException(conflict))

        val validation = validatePrayerEntries(entries, confirmIqamahBeforeAdhan)
        if (!validation.ok) {
            return Result.failure(IllegalArgumentException(validation.errors.first()))
        }

        var newRevision = mosque.scheduleRevision
        database.withTransaction {
            newRevision = mosque.scheduleRevision + 1
            val now = System.currentTimeMillis()
            val scheduleEntity = schedule.copy(
                mosqueId = mosqueId,
                revision = newRevision,
                createdAt = if (schedule.createdAt == 0L) now else schedule.createdAt,
                updatedAt = now
            ).toEntity()
            database.mosqueDao().upsertSchedule(scheduleEntity)
            clearTombstone(SyncEntityType.SCHEDULE, schedule.id)
            database.mosqueDao().deleteEntries(schedule.id)
            if (entries.isNotEmpty()) {
                database.mosqueDao().upsertEntries(
                    entries.map { it.copy(scheduleId = schedule.id).toEntity() }
                )
            }
            database.mosqueDao().upsertProfile(
                mosque.copy(scheduleRevision = newRevision, updatedAt = now).toEntity()
            )
            clearTombstone(SyncEntityType.MOSQUE, mosqueId)
        }
        return Result.success(newRevision)
    }

    suspend fun saveManualOverride(override: ManualOverride) {
        val now = System.currentTimeMillis()
        val rawKey = TombstoneIds.overrideRawKey(override.mosqueId, override.date.toString(), override.prayer.name)
        if (override.adhan == null && override.iqamah == null) {
            database.withTransaction {
                database.tombstoneDao().upsert(createTombstone(SyncEntityType.OVERRIDE, rawKey, now))
                database.mosqueDao().deleteOverride(
                    override.mosqueId,
                    override.date.toString(),
                    override.prayer.name
                )
                bumpRevision(override.mosqueId)
            }
            return
        }
        database.withTransaction {
            clearTombstone(SyncEntityType.OVERRIDE, rawKey)
            database.mosqueDao().upsertOverride(
                ManualOverrideEntity(
                    mosqueId = override.mosqueId,
                    date = override.date.toString(),
                    prayer = override.prayer.name,
                    adhan = override.adhan,
                    iqamah = override.iqamah,
                    updatedAt = now
                )
            )
            bumpRevision(override.mosqueId)
        }
    }

    suspend fun saveManualOverridesBatch(mosqueId: String, overrides: List<ManualOverride>) {
        if (overrides.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            overrides.forEach { override ->
                val rawKey = TombstoneIds.overrideRawKey(mosqueId, override.date.toString(), override.prayer.name)
                if (override.adhan != null || override.iqamah != null) {
                    clearTombstone(SyncEntityType.OVERRIDE, rawKey)
                    database.mosqueDao().upsertOverride(
                        ManualOverrideEntity(
                            mosqueId = mosqueId,
                            date = override.date.toString(),
                            prayer = override.prayer.name,
                            adhan = override.adhan,
                            iqamah = override.iqamah,
                            updatedAt = now
                        )
                    )
                }
            }
            bumpRevision(mosqueId)
        }
    }

    private suspend fun bumpRevision(mosqueId: String) {
        val mosque = database.mosqueDao().getProfile(mosqueId) ?: return
        database.mosqueDao().upsertProfile(
            mosque.copy(
                scheduleRevision = mosque.scheduleRevision + 1,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveReminderPreferences(preferences: List<ReminderPreference>) {
        if (preferences.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            preferences.forEach { pref ->
                clearTombstone(
                    SyncEntityType.REMINDER_PREF,
                    TombstoneIds.reminderPrefRawKey(pref.mosqueId, pref.prayer.name)
                )
            }
            database.mosqueDao().upsertReminderPreferences(
                preferences.map {
                    ReminderPreferenceEntity(
                        mosqueId = it.mosqueId,
                        prayer = it.prayer.name,
                        adhanEnabled = it.adhanEnabled,
                        iqamahEnabled = it.iqamahEnabled,
                        preAdhanMinutes = it.preAdhanMinutes,
                        preIqamahMinutes = it.preIqamahMinutes,
                        soundMode = it.soundMode.name,
                        customSoundUri = it.customSoundUri,
                        updatedAt = now
                    )
                }
            )
        }
    }

    private suspend fun clearTombstone(entityType: SyncEntityType, rawRecordId: String) {
        val docId = TombstoneIds.docId(entityType, rawRecordId)
        database.tombstoneDao().deleteByKey(entityType.name, docId)
    }

    private fun createTombstone(entityType: SyncEntityType, rawRecordId: String, deletedAtMillis: Long): SyncTombstoneEntity {
        val docId = TombstoneIds.docId(entityType, rawRecordId)
        return SyncTombstoneEntity(
            id = TombstoneIds.tombstoneDocId(entityType, docId),
            entityType = entityType.name,
            docId = docId,
            deletedAtMillis = deletedAtMillis,
            syncedAtMillis = null
        )
    }

    /** Export one mosque profile (no audio binaries, no history) for sharing or safekeeping. */
    suspend fun exportMosqueJson(mosqueId: String): String? {
        val snapshot = snapshot()
        val mosque = snapshot.mosque(mosqueId) ?: return null
        val schedules = snapshot.schedulesFor(mosqueId)
        val json = JSONObject().apply {
            put("schemaVersion", 1)
            put("type", "mosque-profile")
            put("mosque", JSONObject().apply {
                put("id", mosque.id)
                put("name", mosque.name)
                put("addressLabel", mosque.addressLabel)
                putNullableDouble("latitude", mosque.latitude)
                putNullableDouble("longitude", mosque.longitude)
                put("timezoneId", mosque.timezoneId)
                put("notes", mosque.notes)
                put("userPriority", mosque.userPriority)
            })
            put("schedules", JSONArray().apply {
                schedules.forEach { schedule ->
                    put(JSONObject().apply {
                        put("id", schedule.id)
                        put("kind", schedule.kind.name)
                        put("label", schedule.label)
                        putNullableInt("weekday", schedule.weekday)
                        putNullableString("effectiveFrom", schedule.effectiveFrom?.toString())
                        putNullableString("effectiveUntil", schedule.effectiveUntil?.toString())
                        put("isActive", schedule.isActive)
                        put("entries", JSONArray().apply {
                            snapshot.entriesFor(schedule.id).forEach { entry ->
                                put(JSONObject().apply {
                                    put("prayer", entry.prayer.name)
                                    putNullableString("adhan", entry.adhan)
                                    putNullableString("iqamah", entry.iqamah)
                                    put("adhanReminder", entry.adhanReminder)
                                    put("iqamahReminder", entry.iqamahReminder)
                                    put("note", entry.note)
                                    putNullableString("khutbah", entry.khutbah)
                                    putNullableString("jumuah", entry.jumuah)
                                    putNullableString("secondJumuah", entry.secondJumuah)
                                    put("fridayNote", entry.fridayNote)
                                })
                            }
                        })
                    })
                }
            })
        }
        return json.toString(2)
    }

    /**
     * Import one previously exported mosque profile. The mosque receives a fresh UUID so an
     * imported profile can never silently overwrite an existing mosque with the same ID.
     */
    suspend fun importMosqueJson(raw: String): Result<String> {
        return try {
            val json = JSONObject(raw)
            if (json.optInt("schemaVersion", -1) != 1) {
                return Result.failure(IllegalArgumentException("Unsupported mosque file version."))
            }
            val mosqueJson = json.optJSONObject("mosque")
                ?: return Result.failure(IllegalArgumentException("The file has no mosque profile."))
            val newId = UUID.randomUUID().toString()
            val timezoneId = mosqueJson.optString("timezoneId", java.time.ZoneId.systemDefault().id)
            val mosque = MosqueProfile(
                id = newId,
                name = mosqueJson.optString("name", "Imported mosque"),
                addressLabel = mosqueJson.optString("addressLabel", ""),
                latitude = mosqueJson.optDoubleOrNull("latitude"),
                longitude = mosqueJson.optDoubleOrNull("longitude"),
                timezoneId = timezoneId,
                notes = mosqueJson.optString("notes", ""),
                userPriority = mosqueJson.optInt("userPriority", 100)
            )

            database.withTransaction {
                database.mosqueDao().upsertProfile(mosque.toEntity())
                val schedulesJson = json.optJSONArray("schedules") ?: JSONArray()
                for (index in 0 until schedulesJson.length()) {
                    val scheduleJson = schedulesJson.optJSONObject(index) ?: continue
                    val scheduleId = UUID.randomUUID().toString()
                    val kind = ScheduleKind.entries.firstOrNull { it.name == scheduleJson.optString("kind") }
                        ?: ScheduleKind.FIXED
                    val schedule = MosqueSchedule(
                        id = scheduleId,
                        mosqueId = newId,
                        kind = kind,
                        label = scheduleJson.optString("label", kind.title),
                        weekday = scheduleJson.optIntOrNull("weekday"),
                        effectiveFrom = scheduleJson.optString("effectiveFrom").takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
                        effectiveUntil = scheduleJson.optString("effectiveUntil").takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
                        revision = 1,
                        isActive = scheduleJson.optBoolean("isActive", true)
                    )
                    database.mosqueDao().upsertSchedule(schedule.toEntity())
                    val entriesJson = scheduleJson.optJSONArray("entries") ?: JSONArray()
                    val entries = mutableListOf<com.example.data.local.entity.ScheduleEntryEntity>()
                    for (entryIndex in 0 until entriesJson.length()) {
                        val entryJson = entriesJson.optJSONObject(entryIndex) ?: continue
                        val prayer = com.example.domain.model.PrayerName.fromKey(entryJson.optString("prayer")) ?: continue
                        val adhan = entryJson.optString("adhan").takeIf { WallClock.isValid(it) }
                        val iqamah = entryJson.optString("iqamah").takeIf { WallClock.isValid(it) }
                        entries += ScheduleEntry(
                            scheduleId = scheduleId,
                            prayer = prayer,
                            adhan = adhan,
                            iqamah = iqamah,
                            adhanReminder = entryJson.optBoolean("adhanReminder", true),
                            iqamahReminder = entryJson.optBoolean("iqamahReminder", true),
                            note = entryJson.optString("note", ""),
                            khutbah = entryJson.optString("khutbah").takeIf { WallClock.isValid(it) },
                            jumuah = entryJson.optString("jumuah").takeIf { WallClock.isValid(it) },
                            secondJumuah = entryJson.optString("secondJumuah").takeIf { WallClock.isValid(it) },
                            fridayNote = entryJson.optString("fridayNote", "")
                        ).toEntity()
                    }
                    if (entries.isNotEmpty()) database.mosqueDao().upsertEntries(entries)
                }
            }
            Result.success(newId)
        } catch (error: org.json.JSONException) {
            Result.failure(IllegalArgumentException("The mosque file is not valid JSON."))
        } catch (error: java.time.format.DateTimeParseException) {
            Result.failure(IllegalArgumentException("The mosque file contains an invalid date."))
        }
    }

    suspend fun countPlaces(): Int = database.placeDao().getAll().size

    suspend fun deleteAll() = database.withTransaction {
        database.mosqueDao().deleteAllProfiles()
        database.placeDao().deleteAll()
    }
}

private fun JSONObject.putNullableString(key: String, value: String?) {
    if (value == null) put(key, JSONObject.NULL) else put(key, value)
}

private fun JSONObject.putNullableInt(key: String, value: Int?) {
    if (value == null) put(key, JSONObject.NULL) else put(key, value)
}

private fun JSONObject.putNullableDouble(key: String, value: Double?) {
    if (value == null) put(key, JSONObject.NULL) else put(key, value)
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    return optDouble(key)
}

private fun JSONObject.optIntOrNull(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return optInt(key)
}

