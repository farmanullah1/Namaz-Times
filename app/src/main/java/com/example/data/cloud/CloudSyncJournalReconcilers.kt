package com.example.data.cloud

import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.QadaRecordEntity
import com.example.data.local.entity.QuranSessionEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.ZakatSnapshotEntity

internal data class JournalDomainDiff(
    val logsToUpsert: List<PrayerHistoryEntity>,
    val logsToDeleteIds: List<String>,
    val qadaToUpsert: List<QadaRecordEntity>,
    val qadaToDeleteIds: List<String>,
    val sessionsToUpsert: List<QuranSessionEntity>,
    val sessionsToDeleteIds: List<String>,
    val zakatToUpsert: List<ZakatSnapshotEntity>,
    val zakatToDeleteIds: List<String>
)

internal object CloudSyncJournalReconcilers {

    fun reconcileJournalDomain(
        uid: String,
        local: LocalSyncSnapshot,
        remote: RemoteSyncSnapshot,
        localTombstoneByKey: Map<TombstoneKey, SyncTombstoneEntity>,
        remoteTombstoneParsed: Map<TombstoneKey, RemoteTombstoneEntry>,
        remoteOps: MutableList<RemoteOp>,
        resolveTombstone: TombstoneResolver
    ): JournalDomainDiff {
        val localLogById = local.prayerHistory.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remoteLogById = remote.prayerLogs.associateBy { it.id }
        val allLogIds = (localLogById.keys + remoteLogById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.PRAYER_LOG }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.PRAYER_LOG }.map { it.docId }).toSet()

        val logsToUpsert = mutableListOf<PrayerHistoryEntity>()
        val logsToDeleteIds = mutableListOf<String>()

        allLogIds.forEach { docId ->
            val localLog = localLogById[docId]
            val remoteDoc = remoteLogById[docId]
            val remoteLog = remoteDoc?.let { FirestoreSyncModels.prayerLogFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.PRAYER_LOG, docId)]
            when (resolveTombstone(SyncEntityType.PRAYER_LOG, docId, localTomb?.deletedAtMillis, localLog?.updatedAt, remoteLog?.updatedAt)) {
                TombstoneDecision.DELETE -> {
                    if (localLog != null) logsToDeleteIds += localLog.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("prayerLogs", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    when {
                        localLog == null && remoteLog != null -> logsToUpsert += remoteLog
                        localLog != null && remoteLog == null -> {
                            remoteOps += RemoteOp.Set("prayerLogs", docId, FirestoreSyncModels.prayerLogMap(uid, localLog, true, null))
                        }
                        localLog != null && remoteLog != null -> {
                            if (remoteLog.updatedAt > localLog.updatedAt) {
                                logsToUpsert += remoteLog
                            } else if (localLog.updatedAt > remoteLog.updatedAt) {
                                remoteOps += RemoteOp.Update("prayerLogs", docId, FirestoreSyncModels.prayerLogMap(uid, localLog, false, remoteDoc.data))
                            }
                        }
                    }
                }
            }
        }

        val localQadaById = local.qadaRecords.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remoteQadaById = remote.qadaRecords.associateBy { it.id }
        val allQadaIds = (localQadaById.keys + remoteQadaById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.QADA }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.QADA }.map { it.docId }).toSet()

        val qadaToUpsert = mutableListOf<QadaRecordEntity>()
        val qadaToDeleteIds = mutableListOf<String>()

        allQadaIds.forEach { docId ->
            val localQada = localQadaById[docId]
            val remoteDoc = remoteQadaById[docId]
            val remoteQada = remoteDoc?.let { FirestoreSyncModels.qadaFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.QADA, docId)]
            when (resolveTombstone(SyncEntityType.QADA, docId, localTomb?.deletedAtMillis, localQada?.createdAt, remoteQada?.createdAt)) {
                TombstoneDecision.DELETE -> {
                    if (localQada != null) qadaToDeleteIds += localQada.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("qadaRecords", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    if (localQada == null && remoteQada != null) qadaToUpsert += remoteQada
                    else if (localQada != null && remoteQada == null) {
                        remoteOps += RemoteOp.Set("qadaRecords", docId, FirestoreSyncModels.qadaMap(uid, localQada, true))
                    }
                }
            }
        }

        val localSessionById = local.quranSessions.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remoteSessionById = remote.quranSessions.associateBy { it.id }
        val allSessionIds = (localSessionById.keys + remoteSessionById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.QURAN_SESSION }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.QURAN_SESSION }.map { it.docId }).toSet()

        val sessionsToUpsert = mutableListOf<QuranSessionEntity>()
        val sessionsToDeleteIds = mutableListOf<String>()

        allSessionIds.forEach { docId ->
            val localSession = localSessionById[docId]
            val remoteDoc = remoteSessionById[docId]
            val remoteSession = remoteDoc?.let { FirestoreSyncModels.quranSessionFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.QURAN_SESSION, docId)]
            when (resolveTombstone(SyncEntityType.QURAN_SESSION, docId, localTomb?.deletedAtMillis, localSession?.createdAt, remoteSession?.createdAt)) {
                TombstoneDecision.DELETE -> {
                    if (localSession != null) sessionsToDeleteIds += localSession.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("quranSessions", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    if (localSession == null && remoteSession != null) sessionsToUpsert += remoteSession
                    else if (localSession != null && remoteSession == null && localSession.rukus != 0 && localSession.rukus in -558..558) {
                        remoteOps += RemoteOp.Set("quranSessions", docId, FirestoreSyncModels.quranSessionMap(uid, localSession, true, null))
                    }
                }
            }
        }

        val localZakatById = local.zakatSnapshots.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remoteZakatById = remote.zakatSnapshots.associateBy { it.id }
        val allZakatIds = (localZakatById.keys + remoteZakatById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.ZAKAT_SNAPSHOT }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.ZAKAT_SNAPSHOT }.map { it.docId }).toSet()

        val zakatToUpsert = mutableListOf<ZakatSnapshotEntity>()
        val zakatToDeleteIds = mutableListOf<String>()

        allZakatIds.forEach { docId ->
            val localZakat = localZakatById[docId]
            val remoteDoc = remoteZakatById[docId]
            val remoteZakat = remoteDoc?.let { FirestoreSyncModels.zakatSnapshotFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.ZAKAT_SNAPSHOT, docId)]
            when (resolveTombstone(SyncEntityType.ZAKAT_SNAPSHOT, docId, localTomb?.deletedAtMillis, localZakat?.savedAtMillis, remoteZakat?.savedAtMillis)) {
                TombstoneDecision.DELETE -> {
                    if (localZakat != null) zakatToDeleteIds += localZakat.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("zakatSnapshots", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    if (localZakat == null && remoteZakat != null) zakatToUpsert += remoteZakat
                    else if (localZakat != null && remoteZakat == null) {
                        remoteOps += RemoteOp.Set("zakatSnapshots", docId, FirestoreSyncModels.zakatSnapshotMap(uid, localZakat, true))
                    }
                }
            }
        }

        return JournalDomainDiff(
            logsToUpsert = logsToUpsert,
            logsToDeleteIds = logsToDeleteIds,
            qadaToUpsert = qadaToUpsert,
            qadaToDeleteIds = qadaToDeleteIds,
            sessionsToUpsert = sessionsToUpsert,
            sessionsToDeleteIds = sessionsToDeleteIds,
            zakatToUpsert = zakatToUpsert,
            zakatToDeleteIds = zakatToDeleteIds
        )
    }
}
