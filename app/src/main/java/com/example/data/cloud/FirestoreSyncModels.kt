package com.example.data.cloud

import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.data.local.QuranSession
import com.example.data.local.entity.ManualOverrideEntity
import com.example.data.local.entity.MosqueProfileEntity
import com.example.data.local.entity.MosqueScheduleEntity
import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.QadaRecordEntity
import com.example.data.local.entity.QuranSessionEntity
import com.example.data.local.entity.ReminderPreferenceEntity
import com.example.data.local.entity.SavedPlaceEntity
import com.example.data.local.entity.ScheduleEntryEntity
import com.example.data.local.entity.ZakatSnapshotEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.HighLatitudeRuleOption
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderPreference
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ZakatSnapshot
import com.google.firebase.firestore.FieldValue
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate

/**
 * Deterministic Firestore document serialization/deserialization strictly matching firestore.rules.
 * - No "id" fields stored inside document maps.
 * - No null values in written maps (optional keys omitted or deleted explicitly).
 * - Creates include userId + createdAt/updatedAt server timestamps.
 * - Updates omit immutable keys (userId, createdAt, mosqueId where locked, rukuKey).
 */
object FirestoreSyncModels {

    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    fun sanitizeDocId(raw: String): String {
        if (raw.length in 1..128 && VALID_ID_REGEX.matches(raw)) return raw
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
        val prefix = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).trim('_')
        return if (prefix.isNotEmpty()) "${prefix}_$digest" else "id_$digest"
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
        val updatedCalc = CalculationSettings.applyPreset(local.calculation, preset).copy(
            asr = asr,
            highLatitude = highLat
        )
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
        val updatedAt = (data["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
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
        val updatedAt = (data["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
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

    fun scheduleMap(
        userId: String,
        schedule: MosqueSchedule,
        entries: List<ScheduleEntry>,
        isCreate: Boolean,
        existing: Map<String, Any>?
    ): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("mosqueId", schedule.mosqueId.take(128))
        }
        put("kind", schedule.kind.name.take(40))
        put("label", schedule.label.take(160))
        schedule.weekday?.takeIf { it in 1..7 }?.let { put("weekday", it) }
        schedule.effectiveFrom?.toString()?.let { put("effectiveFrom", it.take(32)) }
        schedule.effectiveUntil?.toString()?.let { put("effectiveUntil", it.take(32)) }
        put("revision", schedule.revision.coerceAtLeast(0L))
        put("active", schedule.isActive)
        put("entries", entries.take(10).map { entry ->
            buildMap<String, Any> {
                put("prayer", entry.prayer.name)
                entry.adhan?.let { put("adhan", it) }
                entry.iqamah?.let { put("iqamah", it) }
                put("adhanReminder", entry.adhanReminder)
                put("iqamahReminder", entry.iqamahReminder)
                put("note", entry.note)
                entry.khutbah?.let { put("khutbah", it) }
                entry.jumuah?.let { put("jumuah", it) }
                entry.secondJumuah?.let { put("secondJumuah", it) }
                put("fridayNote", entry.fridayNote)
            }
        })
        put("deviceUpdatedAtMillis", schedule.updatedAt.coerceAtLeast(0L))
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("weekday", schedule.weekday?.takeIf { it in 1..7 }, existing)
            deleteIfMissingLocally("effectiveFrom", schedule.effectiveFrom?.toString(), existing)
            deleteIfMissingLocally("effectiveUntil", schedule.effectiveUntil?.toString(), existing)
        }
        putServerTimestamps(isCreate)
    }

    fun scheduleFromRemote(docId: String, data: Map<String, Any>): Pair<MosqueScheduleEntity, List<ScheduleEntryEntity>>? {
        val mosqueId = (data["mosqueId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val kind = (data["kind"] as? String)?.takeIf { it.isNotBlank() } ?: "FIXED"
        val updatedAt = (data["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
        val sched = MosqueScheduleEntity(
            id = docId,
            mosqueId = mosqueId,
            kind = kind,
            label = (data["label"] as? String).orEmpty(),
            weekday = (data["weekday"] as? Number)?.toInt(),
            effectiveFrom = (data["effectiveFrom"] as? String)?.takeIf { it.isNotBlank() },
            effectiveUntil = (data["effectiveUntil"] as? String)?.takeIf { it.isNotBlank() },
            revision = ((data["revision"] as? Number)?.toLong() ?: 1L).coerceAtLeast(0L),
            isActive = (data["active"] as? Boolean) ?: true,
            createdAt = updatedAt,
            updatedAt = updatedAt
        )
        @Suppress("UNCHECKED_CAST")
        val rawEntries = (data["entries"] as? List<Map<String, Any?>>).orEmpty()
        val entries = rawEntries.mapNotNull { row ->
            val prayer = (row["prayer"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ScheduleEntryEntity(
                scheduleId = docId,
                prayer = prayer,
                adhan = (row["adhan"] as? String)?.takeIf { it.isNotBlank() },
                iqamah = (row["iqamah"] as? String)?.takeIf { it.isNotBlank() },
                adhanReminder = (row["adhanReminder"] as? Boolean) ?: true,
                iqamahReminder = (row["iqamahReminder"] as? Boolean) ?: true,
                note = (row["note"] as? String).orEmpty(),
                khutbah = (row["khutbah"] as? String)?.takeIf { it.isNotBlank() },
                jumuah = (row["jumuah"] as? String)?.takeIf { it.isNotBlank() },
                secondJumuah = (row["secondJumuah"] as? String)?.takeIf { it.isNotBlank() },
                fridayNote = (row["fridayNote"] as? String).orEmpty()
            )
        }
        return sched to entries
    }

    fun overrideMap(userId: String, ov: com.example.domain.model.ManualOverride, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("mosqueId", ov.mosqueId.take(128))
        }
        put("date", ov.date.toString().take(20))
        put("prayer", ov.prayer.name.take(32))
        ov.adhan?.takeIf { it.isNotBlank() }?.let { put("adhan", it.take(16)) }
        ov.iqamah?.takeIf { it.isNotBlank() }?.let { put("iqamah", it.take(16)) }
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
            mosqueId = mosqueId,
            date = date,
            prayer = prayer,
            adhan = (data["adhan"] as? String)?.takeIf { it.isNotBlank() },
            iqamah = (data["iqamah"] as? String)?.takeIf { it.isNotBlank() }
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
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("preAdhanMinutes", pref.preAdhanMinutes?.takeIf { it in 0..180 }, existing)
            deleteIfMissingLocally("preIqamahMinutes", pref.preIqamahMinutes?.takeIf { it in 0..180 }, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun reminderPrefFromRemote(data: Map<String, Any>): ReminderPreferenceEntity? {
        val mosqueId = (data["mosqueId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val prayer = (data["prayer"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return ReminderPreferenceEntity(
            mosqueId = mosqueId,
            prayer = prayer,
            adhanEnabled = (data["adhanEnabled"] as? Boolean) ?: true,
            iqamahEnabled = (data["iqamahEnabled"] as? Boolean) ?: true,
            preAdhanMinutes = (data["preAdhanMinutes"] as? Number)?.toInt()?.coerceIn(0, 180),
            preIqamahMinutes = (data["preIqamahMinutes"] as? Number)?.toInt()?.coerceIn(0, 180),
            soundMode = (data["soundMode"] as? String) ?: "SYSTEM",
            customSoundUri = null
        )
    }

    fun prayerLogMap(userId: String, entity: PrayerHistoryEntity, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) put("userId", userId)
        put("prayer", entity.prayer.take(32))
        put("trackingDate", entity.trackingDate.take(20))
        entity.scheduledAdhanMillis?.let { put("scheduledAdhanMillis", it) }
        entity.scheduledIqamahMillis?.let { put("scheduledIqamahMillis", it) }
        put("completedAtMillis", entity.completedAtMillis.coerceAtLeast(0L))
        entity.mosqueId?.takeIf { it.isNotBlank() }?.let { put("mosqueId", it.take(128)) }
        entity.placeId?.takeIf { it.isNotBlank() }?.let { put("placeId", it.take(128)) }
        entity.scheduleRevision?.let { put("scheduleRevision", it) }
        put("context", entity.context.take(64))
        put("tags", entity.tags.take(500))
        put("note", entity.note.take(1000))
        put("deviceUpdatedAtMillis", entity.updatedAt.coerceAtLeast(0L))
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("scheduledAdhanMillis", entity.scheduledAdhanMillis, existing)
            deleteIfMissingLocally("scheduledIqamahMillis", entity.scheduledIqamahMillis, existing)
            deleteIfMissingLocally("mosqueId", entity.mosqueId?.takeIf { it.isNotBlank() }, existing)
            deleteIfMissingLocally("placeId", entity.placeId?.takeIf { it.isNotBlank() }, existing)
            deleteIfMissingLocally("scheduleRevision", entity.scheduleRevision, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun prayerLogFromRemote(docId: String, data: Map<String, Any>): PrayerHistoryEntity? {
        val prayer = (data["prayer"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val trackingDate = (data["trackingDate"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val updatedAt = (data["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
        return PrayerHistoryEntity(
            id = docId,
            prayer = prayer,
            trackingDate = trackingDate,
            scheduledAdhanMillis = (data["scheduledAdhanMillis"] as? Number)?.toLong(),
            scheduledIqamahMillis = (data["scheduledIqamahMillis"] as? Number)?.toLong(),
            completedAtMillis = ((data["completedAtMillis"] as? Number)?.toLong() ?: updatedAt).coerceAtLeast(0L),
            mosqueId = (data["mosqueId"] as? String)?.takeIf { it.isNotBlank() },
            placeId = (data["placeId"] as? String)?.takeIf { it.isNotBlank() },
            scheduleRevision = (data["scheduleRevision"] as? Number)?.toLong(),
            context = (data["context"] as? String).orEmpty(),
            tags = (data["tags"] as? String).orEmpty(),
            note = (data["note"] as? String).orEmpty(),
            createdAt = updatedAt,
            updatedAt = updatedAt
        )
    }

    fun qadaMap(userId: String, entity: QadaRecordEntity, isCreate: Boolean): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("clientCreatedAtMillis", entity.createdAt.coerceAtLeast(0L))
        }
        put("prayer", entity.prayer.take(32))
        put("performedDate", entity.performedDate.take(20))
        put("note", entity.note.take(1000))
        putServerTimestamps(isCreate)
    }

    fun qadaFromRemote(docId: String, data: Map<String, Any>): QadaRecordEntity? {
        val prayer = (data["prayer"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val performedDate = (data["performedDate"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return QadaRecordEntity(
            id = docId,
            prayer = prayer,
            performedDate = performedDate,
            note = (data["note"] as? String).orEmpty(),
            createdAt = ((data["clientCreatedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()).coerceAtLeast(0L)
        )
    }

    fun quranSessionMap(userId: String, entity: QuranSessionEntity, isCreate: Boolean, existing: Map<String, Any>?): Map<String, Any> = buildMap {
        if (isCreate) put("userId", userId)
        put("dateKey", entity.dateKey.take(20))
        put("occurredAtMillis", entity.occurredAtMillis.coerceAtLeast(0L))
        put("rukus", entity.rukus.coerceIn(-558, 558))
        entity.surah?.takeIf { it.isNotBlank() }?.let { put("surah", it.take(120)) }
        entity.rukuNumber?.takeIf { it in 1..558 }?.let { put("rukuNumber", it) }
        put("note", entity.note.take(1000))
        put("correction", entity.isCorrection)
        entity.correctionReason?.takeIf { it.isNotBlank() }?.let { put("correctionReason", it.take(500)) }
        if (!isCreate && existing != null) {
            deleteIfMissingLocally("surah", entity.surah?.takeIf { it.isNotBlank() }, existing)
            deleteIfMissingLocally("rukuNumber", entity.rukuNumber?.takeIf { it in 1..558 }, existing)
            deleteIfMissingLocally("correctionReason", entity.correctionReason?.takeIf { it.isNotBlank() }, existing)
        }
        putServerTimestamps(isCreate)
    }

    fun quranSessionFromRemote(docId: String, data: Map<String, Any>): QuranSessionEntity? {
        val dateKey = (data["dateKey"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val rukus = (data["rukus"] as? Number)?.toInt() ?: return null
        if (rukus == 0) return null
        val occurred = ((data["occurredAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()).coerceAtLeast(0L)
        return QuranSessionEntity(
            id = docId,
            dateKey = dateKey,
            occurredAtMillis = occurred,
            rukus = rukus,
            surah = (data["surah"] as? String)?.takeIf { it.isNotBlank() },
            rukuNumber = (data["rukuNumber"] as? Number)?.toInt(),
            note = (data["note"] as? String).orEmpty(),
            isCorrection = (data["correction"] as? Boolean) ?: false,
            correctionReason = (data["correctionReason"] as? String)?.takeIf { it.isNotBlank() },
            createdAt = occurred
        )
    }

    fun quranBookmarkMap(userId: String, rukuKey: String, bookmarked: Boolean, note: String, isCreate: Boolean): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("rukuKey", rukuKey.take(32))
        }
        put("bookmarked", bookmarked)
        put("note", note.take(2000))
        putServerTimestamps(isCreate)
    }

    fun duaMap(userId: String, dua: PersonalDuaEntry, isCreate: Boolean): Map<String, Any> = buildMap {
        if (isCreate) put("userId", userId)
        put("title", dua.title.take(200).ifBlank { "Personal Dua" })
        put("arabic", dua.arabic.take(2000))
        put("notes", dua.notes.take(4000))
        put("tag", dua.tag.take(64))
        put("favorite", dua.isFavorite)
        put("deviceUpdatedAtMillis", dua.updatedAtMillis.coerceAtLeast(0L))
        putServerTimestamps(isCreate)
    }

    fun duaFromRemote(docId: String, data: Map<String, Any>): PersonalDuaEntry? {
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return PersonalDuaEntry(
            id = docId,
            title = title,
            arabic = (data["arabic"] as? String).orEmpty(),
            notes = (data["notes"] as? String).orEmpty(),
            tag = (data["tag"] as? String).orEmpty(),
            isFavorite = (data["favorite"] as? Boolean) ?: false,
            updatedAtMillis = ((data["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        )
    }

    fun zakatSnapshotMap(userId: String, snap: ZakatSnapshotEntity, isCreate: Boolean): Map<String, Any> = buildMap {
        if (isCreate) put("userId", userId)
        put("label", snap.label.take(160).ifBlank { "Zakat Snapshot" })
        put("hijriYear", snap.hijriYear.take(32).ifBlank { "1447 AH" })
        put("gregorianDate", snap.gregorianDate.take(20).ifBlank { LocalDate.now().toString() })
        put("nisabStandard", if (snap.nisabStandard == "SILVER") "SILVER" else "GOLD")
        put("nisabThresholdAmount", snap.nisabThresholdAmount.coerceAtLeast(0.0))
        put("totalAssets", snap.totalAssets.coerceAtLeast(0.0))
        put("totalLiabilities", snap.totalLiabilities.coerceAtLeast(0.0))
        put("netZakatableWealth", snap.netZakatableWealth)
        put("zakatDue", snap.zakatDue.coerceAtLeast(0.0))
        put("aboveNisab", snap.aboveNisab)
        put("note", snap.note.take(1000))
        put("savedAtMillis", snap.savedAtMillis.coerceAtLeast(0L))
        putServerTimestamps(isCreate)
    }

    fun zakatSnapshotFromRemote(docId: String, data: Map<String, Any>): ZakatSnapshotEntity? {
        val label = (data["label"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return ZakatSnapshotEntity(
            id = docId,
            label = label,
            hijriYear = (data["hijriYear"] as? String).orEmpty().ifBlank { "1447 AH" },
            gregorianDate = (data["gregorianDate"] as? String).orEmpty().ifBlank { LocalDate.now().toString() },
            nisabStandard = if (data["nisabStandard"] == "SILVER") "SILVER" else "GOLD",
            nisabThresholdAmount = ((data["nisabThresholdAmount"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
            totalAssets = ((data["totalAssets"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
            totalLiabilities = ((data["totalLiabilities"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
            netZakatableWealth = (data["netZakatableWealth"] as? Number)?.toDouble() ?: 0.0,
            zakatDue = ((data["zakatDue"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
            aboveNisab = (data["aboveNisab"] as? Boolean) ?: false,
            note = (data["note"] as? String).orEmpty(),
            savedAtMillis = ((data["savedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()).coerceAtLeast(0L)
        )
    }

    private fun MutableMap<String, Any>.putServerTimestamps(isCreate: Boolean) {
        if (isCreate) put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    private fun MutableMap<String, Any>.deleteIfMissingLocally(
        key: String,
        localValue: Any?,
        existingRemote: Map<String, Any>
    ) {
        if (localValue == null && existingRemote.containsKey(key)) {
            put(key, FieldValue.delete())
        }
    }
}
