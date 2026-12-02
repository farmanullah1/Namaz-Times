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
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.ZakatSnapshotEntity
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.AppSettings

data class RemoteSyncDoc(
    val id: String,
    val data: Map<String, Any>
)

data class RemoteSyncSnapshot(
    val profileSettings: Map<String, Any>? = null,
    val places: List<RemoteSyncDoc> = emptyList(),
    val mosques: List<RemoteSyncDoc> = emptyList(),
    val schedules: List<RemoteSyncDoc> = emptyList(),
    val overrides: List<RemoteSyncDoc> = emptyList(),
    val reminderPrefs: List<RemoteSyncDoc> = emptyList(),
    val prayerLogs: List<RemoteSyncDoc> = emptyList(),
    val qadaRecords: List<RemoteSyncDoc> = emptyList(),
    val quranSessions: List<RemoteSyncDoc> = emptyList(),
    val quranBookmarks: List<RemoteSyncDoc> = emptyList(),
    val duaJournal: List<RemoteSyncDoc> = emptyList(),
    val zakatSnapshots: List<RemoteSyncDoc> = emptyList(),
    val tombstones: List<RemoteSyncDoc> = emptyList()
)

data class LocalSyncSnapshot(
    val settings: AppSettings,
    val mosqueSnapshot: MosqueSnapshot,
    val prayerHistory: List<PrayerHistoryEntity>,
    val qadaRecords: List<QadaRecordEntity>,
    val quranSessions: List<QuranSessionEntity>,
    val zakatSnapshots: List<ZakatSnapshotEntity>,
    val roomTombstones: List<SyncTombstoneEntity>
)

sealed interface RemoteOp {
    val collection: String
    val docId: String
    val syncedRoomTombstoneId: String?
    val syncedDuaTombstoneDocId: String?
    val syncedBookmarkTombstoneDocId: String?

    data class Set(
        override val collection: String,
        override val docId: String,
        val data: Map<String, Any>,
        override val syncedRoomTombstoneId: String? = null,
        override val syncedDuaTombstoneDocId: String? = null,
        override val syncedBookmarkTombstoneDocId: String? = null
    ) : RemoteOp

    data class Update(
        override val collection: String,
        override val docId: String,
        val data: Map<String, Any>,
        override val syncedRoomTombstoneId: String? = null,
        override val syncedDuaTombstoneDocId: String? = null,
        override val syncedBookmarkTombstoneDocId: String? = null
    ) : RemoteOp

    data class Delete(
        override val collection: String,
        override val docId: String,
        override val syncedRoomTombstoneId: String? = null,
        override val syncedDuaTombstoneDocId: String? = null,
        override val syncedBookmarkTombstoneDocId: String? = null
    ) : RemoteOp
}

data class ScheduleWithEntriesLocal(
    val schedule: MosqueScheduleEntity,
    val entries: List<ScheduleEntryEntity>
)

data class OverrideKeyLocal(
    val mosqueId: String,
    val date: String,
    val prayer: String
)

data class CloudSyncReport(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val deletedLocallyCount: Int,
    val deletedRemotelyCount: Int,
    val customAudioNeedsReplacement: Boolean,
    val syncedAtMillis: Long
)

data class CloudSyncPlan(
    val nextSettings: AppSettings?,
    val placesToUpsert: List<SavedPlaceEntity> = emptyList(),
    val placesToDeleteIds: List<String> = emptyList(),
    val mosquesToUpsert: List<MosqueProfileEntity> = emptyList(),
    val mosquesToDeleteIds: List<String> = emptyList(),
    val schedulesToUpsert: List<ScheduleWithEntriesLocal> = emptyList(),
    val schedulesToDeleteIds: List<String> = emptyList(),
    val overridesToUpsert: List<ManualOverrideEntity> = emptyList(),
    val overridesToDeleteKeys: List<OverrideKeyLocal> = emptyList(),
    val prefsToUpsert: List<ReminderPreferenceEntity> = emptyList(),
    val prefsToDeleteKeys: List<Pair<String, String>> = emptyList(),
    val logsToUpsert: List<PrayerHistoryEntity> = emptyList(),
    val logsToDeleteIds: List<String> = emptyList(),
    val qadaToUpsert: List<QadaRecordEntity> = emptyList(),
    val qadaToDeleteIds: List<String> = emptyList(),
    val sessionsToUpsert: List<QuranSessionEntity> = emptyList(),
    val sessionsToDeleteIds: List<String> = emptyList(),
    val zakatToUpsert: List<ZakatSnapshotEntity> = emptyList(),
    val zakatToDeleteIds: List<String> = emptyList(),
    val tombstonesToUpsertLocal: List<SyncTombstoneEntity> = emptyList(),
    val tombstonesToDeleteLocalIds: List<String> = emptyList(),
    val remoteOps: List<RemoteOp> = emptyList(),
    val customAudioNeedsReplacement: Boolean = false
)
