package com.example.data.cloud

import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.TombstoneIds
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.ReminderSoundMode

/**
 * Pure, deterministic bidirectional reconciliation engine with tombstone deletion propagation,
 * last-write-wins timestamp resolution (edit > tombstone when strictly newer), foreign-key safety,
 * and strict idempotency when no changes occurred.
 */
object CloudSyncEngine {

    fun reconcile(
        uid: String,
        local: LocalSyncSnapshot,
        remote: RemoteSyncSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): CloudSyncPlan {
        val remoteOps = mutableListOf<RemoteOp>()
        val tombstonesToUpsertLocal = mutableListOf<SyncTombstoneEntity>()
        val tombstonesToDeleteLocalIds = mutableListOf<String>()
        var customAudioNeedsReplacement = false

        val localTombstoneByKey = local.roomTombstones.associateBy {
            TombstoneKey(SyncEntityType.fromName(it.entityType) ?: SyncEntityType.PLACE, it.docId)
        }
        val remoteTombstoneParsed = remote.tombstones.mapNotNull { doc ->
            FirestoreSyncModels.tombstoneFromRemote(doc.id, doc.data)?.let { entity ->
                val type = SyncEntityType.fromName(entity.entityType) ?: return@let null
                TombstoneKey(type, entity.docId) to RemoteTombstoneEntry(doc.id, entity.deletedAtMillis)
            }
        }.toMap()

        val resolveTombstone: TombstoneResolver = { type, docId, localDeletedAt, localActiveTs, remoteActiveTs ->
            val key = TombstoneKey(type, docId)
            val remoteEntry = remoteTombstoneParsed[key]
            val remoteDeletedAt = remoteEntry?.deletedAtMillis
            val effectiveDeletedAt = listOfNotNull(localDeletedAt, remoteDeletedAt).maxOrNull()
            if (effectiveDeletedAt == null) {
                TombstoneDecision.NONE
            } else {
                val localWins = localActiveTs != null && localActiveTs > effectiveDeletedAt &&
                    (remoteActiveTs == null || localActiveTs >= remoteActiveTs)
                val remoteWins = remoteActiveTs != null && remoteActiveTs > effectiveDeletedAt &&
                    (localActiveTs == null || remoteActiveTs > localActiveTs)

                if (localWins || remoteWins) {
                    if (remoteEntry != null) remoteOps += RemoteOp.Delete("tombstones", remoteEntry.tombstoneDocId)
                    localTombstoneByKey[key]?.let { tombstonesToDeleteLocalIds += it.id }
                    TombstoneDecision.REVIVED_BY_NEWER_EDIT
                } else {
                    val tombstoneDocId = remoteEntry?.tombstoneDocId ?: TombstoneIds.tombstoneDocId(type, docId)
                    val needsRemoteTombstoneUpload = remoteEntry == null ||
                        (localDeletedAt != null && localDeletedAt > remoteEntry.deletedAtMillis)

                    if (type != SyncEntityType.DUA && type != SyncEntityType.QURAN_BOOKMARK) {
                        val existingLocal = localTombstoneByKey[key]
                        val targetSyncedAt = if (!needsRemoteTombstoneUpload) existingLocal?.syncedAtMillis ?: nowMillis else null
                        if (existingLocal == null ||
                            existingLocal.deletedAtMillis != effectiveDeletedAt ||
                            existingLocal.syncedAtMillis != targetSyncedAt
                        ) {
                            tombstonesToUpsertLocal += SyncTombstoneEntity(
                                id = tombstoneDocId,
                                entityType = type.name,
                                docId = docId,
                                deletedAtMillis = effectiveDeletedAt,
                                syncedAtMillis = targetSyncedAt
                            )
                        }
                    }

                    if (needsRemoteTombstoneUpload) {
                        val map = FirestoreSyncModels.tombstoneMap(uid, type, docId, effectiveDeletedAt, remoteEntry == null)
                        val syncedRoomId = if (type != SyncEntityType.DUA && type != SyncEntityType.QURAN_BOOKMARK) tombstoneDocId else null
                        val syncedDuaId = if (type == SyncEntityType.DUA) docId else null
                        val syncedBmId = if (type == SyncEntityType.QURAN_BOOKMARK) docId else null
                        remoteOps += if (remoteEntry == null) {
                            RemoteOp.Set("tombstones", tombstoneDocId, map, syncedRoomId, syncedDuaId, syncedBmId)
                        } else {
                            RemoteOp.Update("tombstones", tombstoneDocId, map, syncedRoomId, syncedDuaId, syncedBmId)
                        }
                    }
                    TombstoneDecision.DELETE
                }
            }
        }

        // 1. Profile Settings
        var nextSettings = local.settings
        val remoteSettingsMap = remote.profileSettings
        if (remoteSettingsMap != null) {
            val remoteTs = FirestoreSyncModels.remoteTimestampMillis(remoteSettingsMap)
            val localTs = local.settings.settingsUpdatedAtMillis
            if (remoteTs > localTs) {
                nextSettings = FirestoreSyncModels.applyRemoteSettings(nextSettings, remoteSettingsMap)
            } else if (localTs > remoteTs) {
                remoteOps += RemoteOp.Update("profile", "settings", FirestoreSyncModels.settingsUpdateMap(nextSettings, remoteSettingsMap))
            } else if (localTs == 0L && remoteTs == 0L) {
                val fromRemote = FirestoreSyncModels.applyRemoteSettings(nextSettings, remoteSettingsMap)
                if (fromRemote != nextSettings) {
                    remoteOps += RemoteOp.Update("profile", "settings", FirestoreSyncModels.settingsUpdateMap(nextSettings, remoteSettingsMap))
                }
            }
        } else {
            remoteOps += RemoteOp.Set("profile", "settings", FirestoreSyncModels.settingsCreateMap(uid, nextSettings))
        }
        if (nextSettings.reminderSoundMode == ReminderSoundMode.CUSTOM_AUDIO && nextSettings.customAdhanUri.isNullOrBlank()) {
            customAudioNeedsReplacement = true
        }

        // 2. Personal Duas
        val remoteDuaById = remote.duaJournal.associateBy { it.id }
        val localDuaById = nextSettings.personalDuas.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val allDuaIds = (localDuaById.keys + remoteDuaById.keys + nextSettings.deletedDuaTombstones.keys +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.DUA }.map { it.docId }).toSet()

        val resultingDuas = mutableListOf<PersonalDuaEntry>()
        val remainingDuaTombstones = nextSettings.deletedDuaTombstones.toMutableMap()

        allDuaIds.forEach { docId ->
            val localDua = localDuaById[docId]
            val remoteDoc = remoteDuaById[docId]
            val remoteDua = remoteDoc?.let { FirestoreSyncModels.duaFromRemote(it.id, it.data) }
            val localDeletedAt = nextSettings.deletedDuaTombstones[docId]
            when (resolveTombstone(SyncEntityType.DUA, docId, localDeletedAt, localDua?.updatedAtMillis, remoteDua?.updatedAtMillis)) {
                TombstoneDecision.DELETE -> {
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("duaJournal", docId)
                    val remoteTomb = remoteTombstoneParsed[TombstoneKey(SyncEntityType.DUA, docId)]
                    if (remoteTomb != null && (localDeletedAt == null || remoteTomb.deletedAtMillis >= localDeletedAt)) {
                        remainingDuaTombstones.remove(docId)
                    }
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    remainingDuaTombstones.remove(docId)
                    when {
                        localDua == null && remoteDua != null -> resultingDuas += remoteDua
                        localDua != null && remoteDua == null -> {
                            resultingDuas += localDua
                            remoteOps += RemoteOp.Set("duaJournal", docId, FirestoreSyncModels.duaMap(uid, localDua, true))
                        }
                        localDua != null && remoteDua != null -> {
                            if (remoteDua.updatedAtMillis > localDua.updatedAtMillis) {
                                resultingDuas += remoteDua
                            } else if (localDua.updatedAtMillis > remoteDua.updatedAtMillis ||
                                localDua.isFavorite != remoteDua.isFavorite ||
                                localDua.title != remoteDua.title ||
                                localDua.notes != remoteDua.notes ||
                                localDua.arabic != remoteDua.arabic ||
                                localDua.tag != remoteDua.tag
                            ) {
                                resultingDuas += localDua
                                remoteOps += RemoteOp.Update("duaJournal", docId, FirestoreSyncModels.duaMap(uid, localDua, false))
                            } else {
                                resultingDuas += localDua
                            }
                        }
                    }
                }
            }
        }

        // 3. Quran Bookmarks & Notes
        val remoteBmById = remote.quranBookmarks.associateBy { it.id }
        val localBmDocToKey = (nextSettings.bookmarkedRukuKeys + nextSettings.rukuNotes.keys)
            .filter { it.length in 3..32 }
            .associateBy { FirestoreSyncModels.sanitizeDocId(it) }
        val allBmIds = (localBmDocToKey.keys + remoteBmById.keys + nextSettings.deletedBookmarkTombstones.keys +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.QURAN_BOOKMARK }.map { it.docId }).toSet()

        val resultBmKeys = mutableSetOf<String>()
        val resultNotes = mutableMapOf<String, String>()
        val resultBmUpdatedAt = mutableMapOf<String, Long>()
        val remainingBmTombstones = nextSettings.deletedBookmarkTombstones.toMutableMap()

        allBmIds.forEach { docId ->
            val remoteDoc = remoteBmById[docId]
            val localKey = localBmDocToKey[docId]
            val remoteKey = (remoteDoc?.data?.get("rukuKey") as? String)?.takeIf { it.length in 3..32 }
            val rukuKey = localKey ?: remoteKey
            val localHas = localKey != null &&
                (nextSettings.bookmarkedRukuKeys.contains(localKey) || !nextSettings.rukuNotes[localKey].isNullOrBlank())
            val localTs = if (localHas) nextSettings.rukuBookmarkUpdatedAtMillis[localKey] ?: 0L else null
            val remoteHas = remoteDoc != null && remoteKey != null &&
                ((remoteDoc.data["bookmarked"] as? Boolean) == true || !(remoteDoc.data["note"] as? String).isNullOrBlank())
            val remoteTs = if (remoteHas) FirestoreSyncModels.remoteTimestampMillis(remoteDoc.data).coerceAtLeast(0L) else null
            val localDeletedAt = nextSettings.deletedBookmarkTombstones[docId]

            when (resolveTombstone(SyncEntityType.QURAN_BOOKMARK, docId, localDeletedAt, localTs, remoteTs)) {
                TombstoneDecision.DELETE -> {
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("quranBookmarks", docId)
                    val remoteTomb = remoteTombstoneParsed[TombstoneKey(SyncEntityType.QURAN_BOOKMARK, docId)]
                    if (remoteTomb != null && (localDeletedAt == null || remoteTomb.deletedAtMillis >= localDeletedAt)) {
                        remainingBmTombstones.remove(docId)
                    }
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    remainingBmTombstones.remove(docId)
                    if (rukuKey == null) return@forEach
                    val localBookmarked = nextSettings.bookmarkedRukuKeys.contains(rukuKey)
                    val localNote = nextSettings.rukuNotes[rukuKey].orEmpty()
                    val remoteBookmarked = (remoteDoc?.data?.get("bookmarked") as? Boolean) ?: false
                    val remoteNote = (remoteDoc?.data?.get("note") as? String).orEmpty()
                    when {
                        !localHas && remoteHas -> {
                            if (remoteBookmarked) resultBmKeys += rukuKey
                            if (remoteNote.isNotBlank()) resultNotes[rukuKey] = remoteNote
                            resultBmUpdatedAt[rukuKey] = remoteTs ?: 0L
                        }
                        localHas && !remoteHas -> {
                            if (localBookmarked) resultBmKeys += rukuKey
                            if (localNote.isNotBlank()) resultNotes[rukuKey] = localNote
                            val ts = localTs ?: 0L
                            resultBmUpdatedAt[rukuKey] = ts
                            val map = FirestoreSyncModels.quranBookmarkMap(uid, rukuKey, localBookmarked, localNote, ts, remoteDoc == null)
                            remoteOps += if (remoteDoc == null) RemoteOp.Set("quranBookmarks", docId, map) else RemoteOp.Update("quranBookmarks", docId, map)
                        }
                        localHas && remoteHas -> {
                            val rTs = remoteTs ?: 0L
                            val lTs = localTs ?: 0L
                            if (rTs > lTs) {
                                if (remoteBookmarked) resultBmKeys += rukuKey
                                if (remoteNote.isNotBlank()) resultNotes[rukuKey] = remoteNote
                                resultBmUpdatedAt[rukuKey] = rTs
                            } else {
                                if (localBookmarked) resultBmKeys += rukuKey
                                if (localNote.isNotBlank()) resultNotes[rukuKey] = localNote
                                resultBmUpdatedAt[rukuKey] = lTs
                                if (lTs > rTs || localBookmarked != remoteBookmarked || localNote != remoteNote) {
                                    remoteOps += RemoteOp.Update(
                                        "quranBookmarks", docId,
                                        FirestoreSyncModels.quranBookmarkMap(uid, rukuKey, localBookmarked, localNote, lTs, false)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val finalSettings = nextSettings.copy(
            personalDuas = resultingDuas.sortedByDescending { it.updatedAtMillis },
            bookmarkedRukuKeys = resultBmKeys,
            rukuNotes = resultNotes,
            rukuBookmarkUpdatedAtMillis = resultBmUpdatedAt,
            deletedDuaTombstones = remainingDuaTombstones,
            deletedBookmarkTombstones = remainingBmTombstones
        )
        val settingsChanged = finalSettings != local.settings

        val mosqueDiff = CloudSyncMosqueReconcilers.reconcileMosqueDomain(
            uid, local, remote, localTombstoneByKey, remoteTombstoneParsed, remoteOps, resolveTombstone
        )
        val journalDiff = CloudSyncJournalReconcilers.reconcileJournalDomain(
            uid, local, remote, localTombstoneByKey, remoteTombstoneParsed, remoteOps, resolveTombstone
        )

        return CloudSyncPlan(
            nextSettings = if (settingsChanged) finalSettings else null,
            placesToUpsert = mosqueDiff.placesToUpsert,
            placesToDeleteIds = mosqueDiff.placesToDeleteIds,
            mosquesToUpsert = mosqueDiff.mosquesToUpsert,
            mosquesToDeleteIds = mosqueDiff.mosquesToDeleteIds,
            schedulesToUpsert = mosqueDiff.schedulesToUpsert,
            schedulesToDeleteIds = mosqueDiff.schedulesToDeleteIds,
            overridesToUpsert = mosqueDiff.overridesToUpsert,
            overridesToDeleteKeys = mosqueDiff.overridesToDeleteKeys,
            prefsToUpsert = mosqueDiff.prefsToUpsert,
            prefsToDeleteKeys = mosqueDiff.prefsToDeleteKeys,
            logsToUpsert = journalDiff.logsToUpsert,
            logsToDeleteIds = journalDiff.logsToDeleteIds,
            qadaToUpsert = journalDiff.qadaToUpsert,
            qadaToDeleteIds = journalDiff.qadaToDeleteIds,
            sessionsToUpsert = journalDiff.sessionsToUpsert,
            sessionsToDeleteIds = journalDiff.sessionsToDeleteIds,
            zakatToUpsert = journalDiff.zakatToUpsert,
            zakatToDeleteIds = journalDiff.zakatToDeleteIds,
            tombstonesToUpsertLocal = tombstonesToUpsertLocal,
            tombstonesToDeleteLocalIds = tombstonesToDeleteLocalIds,
            remoteOps = remoteOps,
            customAudioNeedsReplacement = customAudioNeedsReplacement || mosqueDiff.customAudioNeedsReplacement
        )
    }
}
