package com.example.data.cloud

import com.example.data.local.entity.ManualOverrideEntity
import com.example.data.local.entity.MosqueProfileEntity
import com.example.data.local.entity.ReminderPreferenceEntity
import com.example.data.local.entity.SavedPlaceEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.TombstoneIds
import com.example.domain.model.ReminderSoundMode

internal data class TombstoneKey(val type: SyncEntityType, val docId: String)
internal data class RemoteTombstoneEntry(val tombstoneDocId: String, val deletedAtMillis: Long)
internal enum class TombstoneDecision { NONE, DELETE, REVIVED_BY_NEWER_EDIT }

internal typealias TombstoneResolver = (
    type: SyncEntityType,
    docId: String,
    localDeletedAt: Long?,
    localActiveTs: Long?,
    remoteActiveTs: Long?
) -> TombstoneDecision

internal data class MosqueDomainDiff(
    val survivingMosqueIds: Set<String>,
    val mosquesToUpsert: List<MosqueProfileEntity>,
    val mosquesToDeleteIds: List<String>,
    val placesToUpsert: List<SavedPlaceEntity>,
    val placesToDeleteIds: List<String>,
    val schedulesToUpsert: List<ScheduleWithEntriesLocal>,
    val schedulesToDeleteIds: List<String>,
    val overridesToUpsert: List<ManualOverrideEntity>,
    val overridesToDeleteKeys: List<OverrideKeyLocal>,
    val prefsToUpsert: List<ReminderPreferenceEntity>,
    val prefsToDeleteKeys: List<Pair<String, String>>,
    val customAudioNeedsReplacement: Boolean
)

internal object CloudSyncMosqueReconcilers {

    fun reconcileMosqueDomain(
        uid: String,
        local: LocalSyncSnapshot,
        remote: RemoteSyncSnapshot,
        localTombstoneByKey: Map<TombstoneKey, SyncTombstoneEntity>,
        remoteTombstoneParsed: Map<TombstoneKey, RemoteTombstoneEntry>,
        remoteOps: MutableList<RemoteOp>,
        resolveTombstone: TombstoneResolver
    ): MosqueDomainDiff {
        var customAudioNeedsReplacement = false

        val localMosqueById = local.mosqueSnapshot.mosques.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remoteMosqueById = remote.mosques.associateBy { it.id }
        val allMosqueIds = (localMosqueById.keys + remoteMosqueById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.MOSQUE }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.MOSQUE }.map { it.docId }).toSet()

        val mosquesToUpsert = mutableListOf<MosqueProfileEntity>()
        val mosquesToDeleteIds = mutableListOf<String>()
        val survivingMosqueIds = mutableSetOf<String>()

        allMosqueIds.forEach { docId ->
            val localMosque = localMosqueById[docId]
            val remoteDoc = remoteMosqueById[docId]
            val remoteMosque = remoteDoc?.let { FirestoreSyncModels.mosqueFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.MOSQUE, docId)]
            when (resolveTombstone(SyncEntityType.MOSQUE, docId, localTomb?.deletedAtMillis, localMosque?.updatedAt, remoteMosque?.updatedAt)) {
                TombstoneDecision.DELETE -> {
                    if (localMosque != null) mosquesToDeleteIds += localMosque.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("mosques", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    when {
                        localMosque == null && remoteMosque != null -> {
                            mosquesToUpsert += remoteMosque; survivingMosqueIds += remoteMosque.id
                        }
                        localMosque != null && remoteMosque == null -> {
                            survivingMosqueIds += localMosque.id
                            remoteOps += RemoteOp.Set("mosques", docId, FirestoreSyncModels.mosqueMap(uid, localMosque, true, null))
                        }
                        localMosque != null && remoteMosque != null -> {
                            if (remoteMosque.updatedAt > localMosque.updatedAt) {
                                mosquesToUpsert += remoteMosque; survivingMosqueIds += remoteMosque.id
                            } else {
                                survivingMosqueIds += localMosque.id
                                if (localMosque.updatedAt > remoteMosque.updatedAt) {
                                    remoteOps += RemoteOp.Update("mosques", docId, FirestoreSyncModels.mosqueMap(uid, localMosque, false, remoteDoc.data))
                                }
                            }
                        }
                    }
                }
            }
        }

        val localPlaceById = local.mosqueSnapshot.places.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remotePlaceById = remote.places.associateBy { it.id }
        val allPlaceIds = (localPlaceById.keys + remotePlaceById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.PLACE }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.PLACE }.map { it.docId }).toSet()

        val placesToUpsert = mutableListOf<SavedPlaceEntity>()
        val placesToDeleteIds = mutableListOf<String>()

        allPlaceIds.forEach { docId ->
            val localPlace = localPlaceById[docId]
            val remoteDoc = remotePlaceById[docId]
            val remotePlace = remoteDoc?.let { FirestoreSyncModels.placeFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.PLACE, docId)]
            when (resolveTombstone(SyncEntityType.PLACE, docId, localTomb?.deletedAtMillis, localPlace?.updatedAt, remotePlace?.updatedAt)) {
                TombstoneDecision.DELETE -> {
                    if (localPlace != null) placesToDeleteIds += localPlace.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("places", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    when {
                        localPlace == null && remotePlace != null -> {
                            placesToUpsert += remotePlace.copy(mosqueProfileId = remotePlace.mosqueProfileId?.takeIf { it in survivingMosqueIds })
                        }
                        localPlace != null && remotePlace == null -> {
                            remoteOps += RemoteOp.Set("places", docId, FirestoreSyncModels.placeMap(uid, localPlace, true, null))
                        }
                        localPlace != null && remotePlace != null -> {
                            if (remotePlace.updatedAt > localPlace.updatedAt) {
                                placesToUpsert += remotePlace.copy(mosqueProfileId = remotePlace.mosqueProfileId?.takeIf { it in survivingMosqueIds })
                            } else if (localPlace.updatedAt > remotePlace.updatedAt) {
                                remoteOps += RemoteOp.Update("places", docId, FirestoreSyncModels.placeMap(uid, localPlace, false, remoteDoc.data))
                            }
                        }
                    }
                }
            }
        }

        val localSchedById = local.mosqueSnapshot.schedules.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
        val remoteSchedById = remote.schedules.associateBy { it.id }
        val allSchedIds = (localSchedById.keys + remoteSchedById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.SCHEDULE }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.SCHEDULE }.map { it.docId }).toSet()

        val schedulesToUpsert = mutableListOf<ScheduleWithEntriesLocal>()
        val schedulesToDeleteIds = mutableListOf<String>()

        allSchedIds.forEach { docId ->
            val localSched = localSchedById[docId]
            val remoteDoc = remoteSchedById[docId]
            val remotePair = remoteDoc?.let { FirestoreSyncModels.scheduleFromRemote(it.id, it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.SCHEDULE, docId)]
            when (resolveTombstone(SyncEntityType.SCHEDULE, docId, localTomb?.deletedAtMillis, localSched?.updatedAt, remotePair?.first?.updatedAt)) {
                TombstoneDecision.DELETE -> {
                    if (localSched != null) schedulesToDeleteIds += localSched.id
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("mosqueSchedules", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    when {
                        localSched == null && remotePair != null -> {
                            if (remotePair.first.mosqueId in survivingMosqueIds) {
                                schedulesToUpsert += ScheduleWithEntriesLocal(remotePair.first, remotePair.second)
                            }
                        }
                        localSched != null && remotePair == null -> {
                            if (localSched.mosqueId in survivingMosqueIds) {
                                remoteOps += RemoteOp.Set(
                                    "mosqueSchedules", docId,
                                    FirestoreSyncModels.scheduleMap(uid, localSched, local.mosqueSnapshot.entriesFor(localSched.id), true, null)
                                )
                            }
                        }
                        localSched != null && remotePair != null -> {
                            if (remotePair.first.updatedAt > localSched.updatedAt) {
                                if (remotePair.first.mosqueId in survivingMosqueIds) {
                                    schedulesToUpsert += ScheduleWithEntriesLocal(remotePair.first, remotePair.second)
                                }
                            } else if (localSched.updatedAt > remotePair.first.updatedAt && localSched.mosqueId in survivingMosqueIds) {
                                remoteOps += RemoteOp.Update(
                                    "mosqueSchedules", docId,
                                    FirestoreSyncModels.scheduleMap(uid, localSched, local.mosqueSnapshot.entriesFor(localSched.id), false, remoteDoc.data)
                                )
                            }
                        }
                    }
                }
            }
        }

        val localOvById = local.mosqueSnapshot.overrides.associateBy {
            TombstoneIds.docId(SyncEntityType.OVERRIDE, TombstoneIds.overrideRawKey(it.mosqueId, it.date.toString(), it.prayer.name))
        }
        val remoteOvById = remote.overrides.associateBy { it.id }
        val allOvIds = (localOvById.keys + remoteOvById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.OVERRIDE }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.OVERRIDE }.map { it.docId }).toSet()

        val overridesToUpsert = mutableListOf<ManualOverrideEntity>()
        val overridesToDeleteKeys = mutableListOf<OverrideKeyLocal>()

        allOvIds.forEach { docId ->
            val localOv = localOvById[docId]
            val remoteDoc = remoteOvById[docId]
            val remoteOv = remoteDoc?.let { FirestoreSyncModels.overrideFromRemote(it.data) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.OVERRIDE, docId)]
            when (resolveTombstone(SyncEntityType.OVERRIDE, docId, localTomb?.deletedAtMillis, localOv?.updatedAt, remoteOv?.updatedAt)) {
                TombstoneDecision.DELETE -> {
                    if (localOv != null) overridesToDeleteKeys += OverrideKeyLocal(localOv.mosqueId, localOv.date.toString(), localOv.prayer.name)
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("mosqueOverrides", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    when {
                        localOv == null && remoteOv != null -> if (remoteOv.mosqueId in survivingMosqueIds) overridesToUpsert += remoteOv
                        localOv != null && remoteOv == null -> if (localOv.mosqueId in survivingMosqueIds) {
                            remoteOps += RemoteOp.Set("mosqueOverrides", docId, FirestoreSyncModels.overrideMap(uid, localOv, true, null))
                        }
                        localOv != null && remoteOv != null -> {
                            if (remoteOv.updatedAt > localOv.updatedAt) {
                                if (remoteOv.mosqueId in survivingMosqueIds) overridesToUpsert += remoteOv
                            } else if ((localOv.updatedAt > remoteOv.updatedAt || localOv.adhan != remoteOv.adhan || localOv.iqamah != remoteOv.iqamah) &&
                                localOv.mosqueId in survivingMosqueIds
                            ) {
                                remoteOps += RemoteOp.Update("mosqueOverrides", docId, FirestoreSyncModels.overrideMap(uid, localOv, false, remoteDoc.data))
                            }
                        }
                    }
                }
            }
        }

        val localPrefById = local.mosqueSnapshot.reminderPreferences.associateBy {
            TombstoneIds.docId(SyncEntityType.REMINDER_PREF, TombstoneIds.reminderPrefRawKey(it.mosqueId, it.prayer.name))
        }
        val remotePrefById = remote.reminderPrefs.associateBy { it.id }
        val allPrefIds = (localPrefById.keys + remotePrefById.keys +
            localTombstoneByKey.keys.filter { it.type == SyncEntityType.REMINDER_PREF }.map { it.docId } +
            remoteTombstoneParsed.keys.filter { it.type == SyncEntityType.REMINDER_PREF }.map { it.docId }).toSet()

        val prefsToUpsert = mutableListOf<ReminderPreferenceEntity>()
        val prefsToDeleteKeys = mutableListOf<Pair<String, String>>()

        allPrefIds.forEach { docId ->
            val localPref = localPrefById[docId]
            val remoteDoc = remotePrefById[docId]
            val remotePref = remoteDoc?.let { FirestoreSyncModels.reminderPrefFromRemote(it.data, localPref?.customSoundUri) }
            val localTomb = localTombstoneByKey[TombstoneKey(SyncEntityType.REMINDER_PREF, docId)]
            when (resolveTombstone(SyncEntityType.REMINDER_PREF, docId, localTomb?.deletedAtMillis, localPref?.updatedAt, remotePref?.updatedAt)) {
                TombstoneDecision.DELETE -> {
                    if (localPref != null) prefsToDeleteKeys += (localPref.mosqueId to localPref.prayer.name)
                    if (remoteDoc != null) remoteOps += RemoteOp.Delete("reminderPrefs", docId)
                }
                TombstoneDecision.NONE, TombstoneDecision.REVIVED_BY_NEWER_EDIT -> {
                    when {
                        localPref == null && remotePref != null -> if (remotePref.mosqueId in survivingMosqueIds) {
                            prefsToUpsert += remotePref
                            if (remotePref.soundMode == ReminderSoundMode.CUSTOM_AUDIO.name && remotePref.customSoundUri.isNullOrBlank()) {
                                customAudioNeedsReplacement = true
                            }
                        }
                        localPref != null && remotePref == null -> {
                            if (localPref.mosqueId in survivingMosqueIds) {
                                remoteOps += RemoteOp.Set("reminderPrefs", docId, FirestoreSyncModels.reminderPrefMap(uid, localPref, true, null))
                            }
                            if (localPref.soundMode == ReminderSoundMode.CUSTOM_AUDIO && localPref.customSoundUri.isNullOrBlank()) {
                                customAudioNeedsReplacement = true
                            }
                        }
                        localPref != null && remotePref != null -> {
                            val fieldsDiffer = localPref.adhanEnabled != remotePref.adhanEnabled ||
                                localPref.iqamahEnabled != remotePref.iqamahEnabled ||
                                localPref.preAdhanMinutes != remotePref.preAdhanMinutes ||
                                localPref.preIqamahMinutes != remotePref.preIqamahMinutes ||
                                localPref.soundMode.name != remotePref.soundMode
                            if (remotePref.updatedAt > localPref.updatedAt) {
                                if (remotePref.mosqueId in survivingMosqueIds) {
                                    prefsToUpsert += remotePref
                                    if (remotePref.soundMode == ReminderSoundMode.CUSTOM_AUDIO.name && remotePref.customSoundUri.isNullOrBlank()) {
                                        customAudioNeedsReplacement = true
                                    }
                                }
                            } else if ((localPref.updatedAt > remotePref.updatedAt || fieldsDiffer) && localPref.mosqueId in survivingMosqueIds) {
                                remoteOps += RemoteOp.Update("reminderPrefs", docId, FirestoreSyncModels.reminderPrefMap(uid, localPref, false, remoteDoc.data))
                                if (localPref.soundMode == ReminderSoundMode.CUSTOM_AUDIO && localPref.customSoundUri.isNullOrBlank()) {
                                    customAudioNeedsReplacement = true
                                }
                            } else if (localPref.soundMode == ReminderSoundMode.CUSTOM_AUDIO && localPref.customSoundUri.isNullOrBlank()) {
                                customAudioNeedsReplacement = true
                            }
                        }
                    }
                }
            }
        }

        return MosqueDomainDiff(
            survivingMosqueIds = survivingMosqueIds,
            mosquesToUpsert = mosquesToUpsert,
            mosquesToDeleteIds = mosquesToDeleteIds,
            placesToUpsert = placesToUpsert,
            placesToDeleteIds = placesToDeleteIds,
            schedulesToUpsert = schedulesToUpsert,
            schedulesToDeleteIds = schedulesToDeleteIds,
            overridesToUpsert = overridesToUpsert,
            overridesToDeleteKeys = overridesToDeleteKeys,
            prefsToUpsert = prefsToUpsert,
            prefsToDeleteKeys = prefsToDeleteKeys,
            customAudioNeedsReplacement = customAudioNeedsReplacement
        )
    }
}
