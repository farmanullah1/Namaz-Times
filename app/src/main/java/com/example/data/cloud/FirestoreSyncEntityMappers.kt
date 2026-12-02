package com.example.data.cloud

import com.example.data.local.entity.MosqueScheduleEntity
import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.QadaRecordEntity
import com.example.data.local.entity.QuranSessionEntity
import com.example.data.local.entity.ScheduleEntryEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.ZakatSnapshotEntity
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.ScheduleEntry
import com.google.firebase.firestore.FieldValue
import java.time.LocalDate

internal object FirestoreSyncEntityMappers {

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
        val updatedAt = FirestoreSyncModels.remoteTimestampMillis(data).coerceAtLeast(0L)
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
        val updatedAt = FirestoreSyncModels.remoteTimestampMillis(data).coerceAtLeast(0L)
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

    fun quranBookmarkMap(userId: String, rukuKey: String, bookmarked: Boolean, note: String, updatedAtMillis: Long, isCreate: Boolean): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("rukuKey", rukuKey.take(32))
        }
        put("bookmarked", bookmarked)
        put("note", note.take(2000))
        put("deviceUpdatedAtMillis", updatedAtMillis.coerceAtLeast(0L))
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
            updatedAtMillis = FirestoreSyncModels.remoteTimestampMillis(data).coerceAtLeast(0L)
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

    fun tombstoneMap(userId: String, entityType: SyncEntityType, docId: String, deletedAtMillis: Long, isCreate: Boolean): Map<String, Any> = buildMap {
        if (isCreate) {
            put("userId", userId)
            put("entityType", entityType.name)
            put("docId", FirestoreSyncModels.sanitizeDocId(docId))
        }
        put("deletedAtMillis", deletedAtMillis.coerceAtLeast(0L))
        putServerTimestamps(isCreate)
    }

    fun tombstoneFromRemote(tombstoneDocId: String, data: Map<String, Any>): SyncTombstoneEntity? {
        val entityType = SyncEntityType.fromName(data["entityType"] as? String) ?: return null
        val docId = (data["docId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val deletedAt = (data["deletedAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: return null
        return SyncTombstoneEntity(
            id = tombstoneDocId,
            entityType = entityType.name,
            docId = docId,
            deletedAtMillis = deletedAt,
            syncedAtMillis = deletedAt
        )
    }
}

internal fun MutableMap<String, Any>.putServerTimestamps(isCreate: Boolean) {
    if (isCreate) put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
}

internal fun MutableMap<String, Any>.deleteIfMissingLocally(
    key: String,
    localValue: Any?,
    existingRemote: Map<String, Any>
) {
    if (localValue == null && existingRemote.containsKey(key)) {
        put(key, FieldValue.delete())
    }
}
