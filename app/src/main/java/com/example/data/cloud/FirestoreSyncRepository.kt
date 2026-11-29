package com.example.data.cloud

import android.content.Context
import androidx.room.withTransaction
import com.example.R
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.SettingsRepository
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudSyncSummary(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val syncedAtMillis: Long
)

/**
 * Bidirectional sync across all user-scoped Firestore collections using batched creates/updates
 * strictly aligned with firestore.rules. Offline usage continues unaffected when signed out.
 */
class FirestoreSyncRepository(
    context: Context,
    private val database: NamazDatabase,
    private val settingsRepository: SettingsRepository,
    private val authRepository: GoogleAuthRepository
) {
    private val appContext = context.applicationContext
    private val firestore: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    private data class WriteOp(val ref: DocumentReference, val data: Map<String, Any>, val isCreate: Boolean)

    suspend fun syncNow(): Result<CloudSyncSummary> {
        val uid = authRepository.currentUser()?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to sync your cloud backup."))

        val userDoc = firestore.collection("users").document(uid)
        val pendingWrites = mutableListOf<WriteOp>()
        var downloaded = 0

        return try {
            val profileDoc = fetchDoc(userDoc.collection("profile").document("settings"))
            val remotePlaces = fetchCollection(userDoc.collection("places"))
            val remoteMosques = fetchCollection(userDoc.collection("mosques"))
            val remoteSchedules = fetchCollection(userDoc.collection("mosqueSchedules"))
            val remoteOverrides = fetchCollection(userDoc.collection("mosqueOverrides"))
            val remotePrefs = fetchCollection(userDoc.collection("reminderPrefs"))
            val remoteLogs = fetchCollection(userDoc.collection("prayerLogs"))
            val remoteQada = fetchCollection(userDoc.collection("qadaRecords"))
            val remoteSessions = fetchCollection(userDoc.collection("quranSessions"))
            val remoteBookmarks = fetchCollection(userDoc.collection("quranBookmarks"))
            val remoteDuas = fetchCollection(userDoc.collection("duaJournal"))
            val remoteZakat = fetchCollection(userDoc.collection("zakatSnapshots"))

            // 1. Settings + Duas + Bookmarks (DataStore)
            val localSettings = settingsRepository.current()
            val remoteSettingsMap = profileDoc
            var nextSettings = localSettings
            if (remoteSettingsMap != null) {
                val remoteTs = (remoteSettingsMap["deviceUpdatedAtMillis"] as? Number)?.toLong() ?: 0L
                if (remoteTs > localSettings.settingsUpdatedAtMillis) {
                    nextSettings = FirestoreSyncModels.applyRemoteSettings(nextSettings, remoteSettingsMap)
                    downloaded++
                } else {
                    pendingWrites += WriteOp(
                        userDoc.collection("profile").document("settings"),
                        FirestoreSyncModels.settingsUpdateMap(nextSettings, remoteSettingsMap),
                        isCreate = false
                    )
                }
            } else {
                pendingWrites += WriteOp(
                    userDoc.collection("profile").document("settings"),
                    FirestoreSyncModels.settingsCreateMap(uid, nextSettings),
                    isCreate = true
                )
            }

            // Merge Dua Journal
            val remoteDuaById = remoteDuas.associateBy { it.id }
            val mergedDuas = nextSettings.personalDuas.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }.toMutableMap()
            remoteDuas.forEach { doc ->
                val remoteDua = FirestoreSyncModels.duaFromRemote(doc.id, doc.data) ?: return@forEach
                val localDua = mergedDuas[doc.id]
                if (localDua == null || remoteDua.updatedAtMillis > localDua.updatedAtMillis) {
                    mergedDuas[doc.id] = remoteDua
                    downloaded++
                }
            }
            mergedDuas.values.forEach { dua ->
                val docId = FirestoreSyncModels.sanitizeDocId(dua.id)
                val existing = remoteDuaById[docId]?.data
                val remoteTs = (existing?.get("deviceUpdatedAtMillis") as? Number)?.toLong() ?: -1L
                if (existing == null || dua.updatedAtMillis > remoteTs) {
                    pendingWrites += WriteOp(
                        userDoc.collection("duaJournal").document(docId),
                        FirestoreSyncModels.duaMap(uid, dua, isCreate = existing == null),
                        isCreate = existing == null
                    )
                }
            }

            // Merge Quran Bookmarks & Notes
            val remoteBmById = remoteBookmarks.associateBy { it.id }
            val allKeys = (nextSettings.bookmarkedRukuKeys + nextSettings.rukuNotes.keys).toMutableSet()
            val bmSet = nextSettings.bookmarkedRukuKeys.toMutableSet()
            val notesMap = nextSettings.rukuNotes.toMutableMap()
            remoteBookmarks.forEach { doc ->
                val rukuKey = (doc.data["rukuKey"] as? String)?.takeIf { it.length >= 3 } ?: return@forEach
                if (!allKeys.contains(rukuKey)) {
                    val bookmarked = (doc.data["bookmarked"] as? Boolean) ?: false
                    val note = (doc.data["note"] as? String).orEmpty()
                    if (bookmarked) bmSet += rukuKey
                    if (note.isNotBlank()) notesMap[rukuKey] = note
                    downloaded++
                }
            }
            allKeys.filter { it.length in 3..32 }.forEach { rukuKey ->
                val docId = FirestoreSyncModels.sanitizeDocId(rukuKey)
                val existing = remoteBmById[docId]?.data
                val isBookmarked = bmSet.contains(rukuKey)
                val note = notesMap[rukuKey].orEmpty()
                if (existing == null ||
                    existing["bookmarked"] != isBookmarked ||
                    existing["note"] != note
                ) {
                    pendingWrites += WriteOp(
                        userDoc.collection("quranBookmarks").document(docId),
                        FirestoreSyncModels.quranBookmarkMap(uid, rukuKey, isBookmarked, note, isCreate = existing == null),
                        isCreate = existing == null
                    )
                }
            }

            val updatedSettings = nextSettings.copy(
                personalDuas = mergedDuas.values.sortedByDescending { it.updatedAtMillis },
                bookmarkedRukuKeys = bmSet,
                rukuNotes = notesMap
            )
            if (updatedSettings != localSettings) {
                settingsRepository.save(updatedSettings)
            }

            // 2. Room collections merge inside transaction
            val snapshot = MosqueRepository(database).snapshot()
            val prayerDao = database.prayerDao()
            val quranDao = database.quranDao()
            val zakatDao = database.zakatDao()

            val localHistory = prayerDao.getHistoryBetween("0001-01-01", "9999-12-31")
            val localQada = prayerDao.getQada()
            val localSessions = quranDao.getSessions()
            val localZakat = zakatDao.getAll()

            database.withTransaction {
                // Places
                val localPlaceMap = snapshot.places.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
                remotePlaces.forEach { doc ->
                    val remote = FirestoreSyncModels.placeFromRemote(doc.id, doc.data) ?: return@forEach
                    val local = localPlaceMap[doc.id]
                    if (local == null || remote.updatedAt > local.updatedAt) {
                        database.placeDao().upsert(remote)
                        downloaded++
                    }
                }
                val remotePlaceById = remotePlaces.associateBy { it.id }
                snapshot.places.forEach { place ->
                    val docId = FirestoreSyncModels.sanitizeDocId(place.id)
                    val existing = remotePlaceById[docId]?.data
                    val remoteTs = (existing?.get("deviceUpdatedAtMillis") as? Number)?.toLong() ?: -1L
                    if (existing == null || place.updatedAt > remoteTs) {
                        pendingWrites += WriteOp(
                            userDoc.collection("places").document(docId),
                            FirestoreSyncModels.placeMap(uid, place, isCreate = existing == null, existing = existing),
                            isCreate = existing == null
                        )
                    }
                }

                // Mosques
                val localMosqueMap = snapshot.mosques.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
                remoteMosques.forEach { doc ->
                    val remote = FirestoreSyncModels.mosqueFromRemote(doc.id, doc.data) ?: return@forEach
                    val local = localMosqueMap[doc.id]
                    if (local == null || remote.updatedAt > local.updatedAt) {
                        database.mosqueDao().upsertProfile(remote)
                        downloaded++
                    }
                }
                val remoteMosqueById = remoteMosques.associateBy { it.id }
                snapshot.mosques.forEach { mosque ->
                    val docId = FirestoreSyncModels.sanitizeDocId(mosque.id)
                    val existing = remoteMosqueById[docId]?.data
                    val remoteTs = (existing?.get("deviceUpdatedAtMillis") as? Number)?.toLong() ?: -1L
                    if (existing == null || mosque.updatedAt > remoteTs) {
                        pendingWrites += WriteOp(
                            userDoc.collection("mosques").document(docId),
                            FirestoreSyncModels.mosqueMap(uid, mosque, isCreate = existing == null, existing = existing),
                            isCreate = existing == null
                        )
                    }
                }

                // Schedules
                val localScheduleMap = snapshot.schedules.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
                remoteSchedules.forEach { doc ->
                    val (sched, entries) = FirestoreSyncModels.scheduleFromRemote(doc.id, doc.data) ?: return@forEach
                    val local = localScheduleMap[doc.id]
                    if (local == null || sched.updatedAt > local.updatedAt) {
                        database.mosqueDao().upsertSchedule(sched)
                        database.mosqueDao().deleteEntries(sched.id)
                        if (entries.isNotEmpty()) database.mosqueDao().upsertEntries(entries)
                        downloaded++
                    }
                }
                val remoteScheduleById = remoteSchedules.associateBy { it.id }
                snapshot.schedules.forEach { sched ->
                    val docId = FirestoreSyncModels.sanitizeDocId(sched.id)
                    val existing = remoteScheduleById[docId]?.data
                    val remoteTs = (existing?.get("deviceUpdatedAtMillis") as? Number)?.toLong() ?: -1L
                    if (existing == null || sched.updatedAt > remoteTs) {
                        pendingWrites += WriteOp(
                            userDoc.collection("mosqueSchedules").document(docId),
                            FirestoreSyncModels.scheduleMap(uid, sched, snapshot.entriesFor(sched.id), existing == null, existing),
                            isCreate = existing == null
                        )
                    }
                }

                // Manual Overrides
                val localOvIds = snapshot.overrides.map {
                    FirestoreSyncModels.sanitizeDocId("${it.mosqueId}_${it.date}_${it.prayer.name}")
                }.toSet()
                remoteOverrides.forEach { doc ->
                    if (!localOvIds.contains(doc.id)) {
                        FirestoreSyncModels.overrideFromRemote(doc.data)?.let {
                            database.mosqueDao().upsertOverride(it)
                            downloaded++
                        }
                    }
                }
                val remoteOvById = remoteOverrides.associateBy { it.id }
                snapshot.overrides.forEach { ov ->
                    val docId = FirestoreSyncModels.sanitizeDocId("${ov.mosqueId}_${ov.date}_${ov.prayer.name}")
                    val existing = remoteOvById[docId]?.data
                    if (existing == null || existing["adhan"] != ov.adhan || existing["iqamah"] != ov.iqamah) {
                        pendingWrites += WriteOp(
                            userDoc.collection("mosqueOverrides").document(docId),
                            FirestoreSyncModels.overrideMap(uid, ov, existing == null, existing),
                            isCreate = existing == null
                        )
                    }
                }

                // Reminder Prefs
                val localPrefIds = snapshot.reminderPreferences.map {
                    FirestoreSyncModels.sanitizeDocId("${it.mosqueId}_${it.prayer.name}")
                }.toSet()
                remotePrefs.forEach { doc ->
                    if (!localPrefIds.contains(doc.id)) {
                        FirestoreSyncModels.reminderPrefFromRemote(doc.data)?.let {
                            database.mosqueDao().upsertReminderPreferences(listOf(it))
                            downloaded++
                        }
                    }
                }
                val remotePrefById = remotePrefs.associateBy { it.id }
                snapshot.reminderPreferences.forEach { pref ->
                    val docId = FirestoreSyncModels.sanitizeDocId("${pref.mosqueId}_${pref.prayer.name}")
                    val existing = remotePrefById[docId]?.data
                    if (existing == null ||
                        existing["adhanEnabled"] != pref.adhanEnabled ||
                        existing["iqamahEnabled"] != pref.iqamahEnabled ||
                        existing["soundMode"] != pref.soundMode.name
                    ) {
                        pendingWrites += WriteOp(
                            userDoc.collection("reminderPrefs").document(docId),
                            FirestoreSyncModels.reminderPrefMap(uid, pref, existing == null, existing),
                            isCreate = existing == null
                        )
                    }
                }

                // Prayer Logs
                val localLogMap = localHistory.associateBy { FirestoreSyncModels.sanitizeDocId(it.id) }
                remoteLogs.forEach { doc ->
                    val remote = FirestoreSyncModels.prayerLogFromRemote(doc.id, doc.data) ?: return@forEach
                    val local = localLogMap[doc.id]
                    if (local == null || remote.updatedAt > local.updatedAt) {
                        prayerDao.upsertHistory(remote)
                        downloaded++
                    }
                }
                val remoteLogById = remoteLogs.associateBy { it.id }
                localHistory.forEach { row ->
                    val docId = FirestoreSyncModels.sanitizeDocId(row.id)
                    val existing = remoteLogById[docId]?.data
                    val remoteTs = (existing?.get("deviceUpdatedAtMillis") as? Number)?.toLong() ?: -1L
                    if (existing == null || row.updatedAt > remoteTs) {
                        pendingWrites += WriteOp(
                            userDoc.collection("prayerLogs").document(docId),
                            FirestoreSyncModels.prayerLogMap(uid, row, existing == null, existing),
                            isCreate = existing == null
                        )
                    }
                }

                // Qada Records
                val localQadaIds = localQada.map { FirestoreSyncModels.sanitizeDocId(it.id) }.toSet()
                remoteQada.forEach { doc ->
                    if (!localQadaIds.contains(doc.id)) {
                        FirestoreSyncModels.qadaFromRemote(doc.id, doc.data)?.let {
                            prayerDao.upsertQada(it)
                            downloaded++
                        }
                    }
                }
                val remoteQadaById = remoteQada.associateBy { it.id }
                localQada.forEach { row ->
                    val docId = FirestoreSyncModels.sanitizeDocId(row.id)
                    if (!remoteQadaById.containsKey(docId)) {
                        pendingWrites += WriteOp(
                            userDoc.collection("qadaRecords").document(docId),
                            FirestoreSyncModels.qadaMap(uid, row, isCreate = true),
                            isCreate = true
                        )
                    }
                }

                // Quran Sessions
                val localSessionIds = localSessions.map { FirestoreSyncModels.sanitizeDocId(it.id) }.toSet()
                remoteSessions.forEach { doc ->
                    if (!localSessionIds.contains(doc.id)) {
                        FirestoreSyncModels.quranSessionFromRemote(doc.id, doc.data)?.let {
                            quranDao.upsertSession(it)
                            downloaded++
                        }
                    }
                }
                val remoteSessionById = remoteSessions.associateBy { it.id }
                localSessions.filter { it.rukus != 0 && it.rukus in -558..558 }.forEach { row ->
                    val docId = FirestoreSyncModels.sanitizeDocId(row.id)
                    if (!remoteSessionById.containsKey(docId)) {
                        pendingWrites += WriteOp(
                            userDoc.collection("quranSessions").document(docId),
                            FirestoreSyncModels.quranSessionMap(uid, row, isCreate = true, existing = null),
                            isCreate = true
                        )
                    }
                }

                // Zakat Snapshots
                val localZakatIds = localZakat.map { FirestoreSyncModels.sanitizeDocId(it.id) }.toSet()
                remoteZakat.forEach { doc ->
                    if (!localZakatIds.contains(doc.id)) {
                        FirestoreSyncModels.zakatSnapshotFromRemote(doc.id, doc.data)?.let {
                            zakatDao.upsert(it)
                            downloaded++
                        }
                    }
                }
                val remoteZakatById = remoteZakat.associateBy { it.id }
                localZakat.forEach { row ->
                    val docId = FirestoreSyncModels.sanitizeDocId(row.id)
                    val existing = remoteZakatById[docId]?.data
                    if (existing == null) {
                        pendingWrites += WriteOp(
                            userDoc.collection("zakatSnapshots").document(docId),
                            FirestoreSyncModels.zakatSnapshotMap(uid, row, isCreate = true),
                            isCreate = true
                        )
                    }
                }
            }

            // Commit writes in chunks <= 400 per Firestore batch limit
            pendingWrites.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { op ->
                    if (op.isCreate) batch.set(op.ref, op.data) else batch.update(op.ref, op.data)
                }
                try {
                    batch.commit().await()
                } catch (e: Throwable) {
                    throw handleFirestoreError(e, OperationType.WRITE, "users/$uid")
                }
            }

            val now = System.currentTimeMillis()
            settingsRepository.setCloudSyncTimestamp(now)
            Result.success(
                CloudSyncSummary(
                    uploadedCount = pendingWrites.size,
                    downloadedCount = downloaded,
                    syncedAtMillis = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, OperationType.WRITE, "users/$uid"))
        }
    }

    private suspend fun fetchDoc(ref: DocumentReference): Map<String, Any>? = try {
        val snap = ref.get().await()
        if (snap.exists()) snap.data else null
    } catch (e: Throwable) {
        throw handleFirestoreError(e, OperationType.GET, ref.path)
    }

    private suspend fun fetchCollection(query: com.google.firebase.firestore.CollectionReference): List<RemoteDoc> = try {
        val snap: QuerySnapshot = query.get().await()
        snap.documents.mapNotNull { d -> d.data?.let { RemoteDoc(d.id, it) } }
    } catch (e: Throwable) {
        throw handleFirestoreError(e, OperationType.LIST, query.path)
    }

    private data class RemoteDoc(val id: String, val data: Map<String, Any>)
}
