package com.example.data.cloud

import android.content.Context
import androidx.room.withTransaction
import com.example.R
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.SettingsRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudSyncSummary(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val deletedLocallyCount: Int = 0,
    val deletedRemotelyCount: Int = 0,
    val customAudioNeedsReplacement: Boolean = false,
    val syncedAtMillis: Long
)

/**
 * Bidirectional sync across all user-scoped Firestore collections using [CloudSyncEngine]
 * and batched writes strictly aligned with firestore.rules. Offline usage continues unaffected
 * when signed out.
 */
class FirestoreSyncRepository(
    context: Context,
    private val database: NamazDatabase,
    private val settingsRepository: SettingsRepository,
    private val authRepository: GoogleAuthRepository
) {
    private val appContext = context.applicationContext

    private fun resolveFirestore(): FirebaseFirestore {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val dbId = appContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    suspend fun syncNow(): Result<CloudSyncSummary> {
        var uid: String? = null
        return try {
            uid = authRepository.currentUser()?.uid
                ?: return Result.failure(IllegalStateException("Sign in with Google to sync your cloud backup."))
            val firestore = resolveFirestore()
            val userDoc = firestore.collection("users").document(uid)
            val remote = RemoteSyncSnapshot(
                profileSettings = fetchDoc(userDoc.collection("profile").document("settings")),
                places = fetchCollection(userDoc.collection("places")),
                mosques = fetchCollection(userDoc.collection("mosques")),
                schedules = fetchCollection(userDoc.collection("mosqueSchedules")),
                overrides = fetchCollection(userDoc.collection("mosqueOverrides")),
                reminderPrefs = fetchCollection(userDoc.collection("reminderPrefs")),
                prayerLogs = fetchCollection(userDoc.collection("prayerLogs")),
                qadaRecords = fetchCollection(userDoc.collection("qadaRecords")),
                quranSessions = fetchCollection(userDoc.collection("quranSessions")),
                quranBookmarks = fetchCollection(userDoc.collection("quranBookmarks")),
                duaJournal = fetchCollection(userDoc.collection("duaJournal")),
                zakatSnapshots = fetchCollection(userDoc.collection("zakatSnapshots")),
                tombstones = fetchCollection(userDoc.collection("tombstones"))
            )

            val localSettings = settingsRepository.current()
            val snapshot = MosqueRepository(database).snapshot()
            val prayerDao = database.prayerDao()
            val quranDao = database.quranDao()
            val zakatDao = database.zakatDao()
            val tombstoneDao = database.tombstoneDao()

            val local = LocalSyncSnapshot(
                settings = localSettings,
                mosqueSnapshot = snapshot,
                prayerHistory = prayerDao.getHistoryBetween("0001-01-01", "9999-12-31"),
                qadaRecords = prayerDao.getQada(),
                quranSessions = quranDao.getSessions(),
                zakatSnapshots = zakatDao.getAll(),
                roomTombstones = tombstoneDao.getAll()
            )

            val now = System.currentTimeMillis()
            val plan = CloudSyncEngine.reconcile(uid = uid, local = local, remote = remote, nowMillis = now)

            if (plan.nextSettings != null) {
                settingsRepository.save(plan.nextSettings)
            }

            database.withTransaction {
                val mosqueDao = database.mosqueDao()
                val placeDao = database.placeDao()

                // Apply remote tombstones / local deletes first in child-safe order
                plan.placesToDeleteIds.forEach { placeDao.deleteById(it) }
                plan.mosquesToDeleteIds.forEach { mosqueId ->
                    placeDao.clearMosqueLinks(mosqueId)
                    mosqueDao.deleteProfile(mosqueId)
                }
                plan.schedulesToDeleteIds.forEach { mosqueDao.deleteSchedule(it) }
                plan.overridesToDeleteKeys.forEach { key ->
                    mosqueDao.deleteOverride(key.mosqueId, key.date, key.prayer)
                }
                plan.prefsToDeleteKeys.forEach { (mosqueId, prayer) ->
                    mosqueDao.deleteReminderPreference(mosqueId, prayer)
                }
                plan.logsToDeleteIds.forEach { prayerDao.deleteHistory(it) }
                plan.qadaToDeleteIds.forEach { prayerDao.deleteQada(it) }
                plan.sessionsToDeleteIds.forEach { quranDao.deleteSession(it) }
                plan.zakatToDeleteIds.forEach { zakatDao.deleteById(it) }

                // Apply upserts in parent-before-child order
                plan.mosquesToUpsert.forEach { mosqueDao.upsertProfile(it) }
                plan.placesToUpsert.forEach { placeDao.upsert(it) }
                plan.schedulesToUpsert.forEach { item ->
                    mosqueDao.upsertSchedule(item.schedule)
                    mosqueDao.deleteEntries(item.schedule.id)
                    if (item.entries.isNotEmpty()) {
                        mosqueDao.upsertEntries(item.entries)
                    }
                }
                plan.overridesToUpsert.forEach { mosqueDao.upsertOverride(it) }
                if (plan.prefsToUpsert.isNotEmpty()) {
                    mosqueDao.upsertReminderPreferences(plan.prefsToUpsert)
                }
                plan.logsToUpsert.forEach { prayerDao.upsertHistory(it) }
                plan.qadaToUpsert.forEach { prayerDao.upsertQada(it) }
                plan.sessionsToUpsert.forEach { quranDao.upsertSession(it) }
                if (plan.zakatToUpsert.isNotEmpty()) {
                    zakatDao.upsertAll(plan.zakatToUpsert)
                }

                // Persist reconciled tombstones
                if (plan.tombstonesToUpsertLocal.isNotEmpty()) {
                    tombstoneDao.upsertAll(plan.tombstonesToUpsertLocal)
                }
                plan.tombstonesToDeleteLocalIds.forEach { tombstoneDao.deleteById(it) }
            }

            // Commit remote writes/deletes in chunks <= 400 per Firestore batch limit,
            // marking each chunk's tombstones as synced immediately upon batch commit.
            var uploadedCount = 0
            var deletedRemotelyCount = 0
            plan.remoteOps.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                val committedRoomTombstoneIds = mutableListOf<String>()
                val committedDuaTombstoneIds = mutableListOf<String>()
                val committedBookmarkTombstoneIds = mutableListOf<String>()

                chunk.forEach { op ->
                    val ref = userDoc.collection(op.collection).document(op.docId)
                    when (op) {
                        is RemoteOp.Set -> {
                            batch.set(ref, op.data)
                            uploadedCount++
                        }
                        is RemoteOp.Update -> {
                            batch.update(ref, op.data)
                            uploadedCount++
                        }
                        is RemoteOp.Delete -> {
                            batch.delete(ref)
                            deletedRemotelyCount++
                        }
                    }
                    op.syncedRoomTombstoneId?.let { committedRoomTombstoneIds += it }
                    op.syncedDuaTombstoneDocId?.let { committedDuaTombstoneIds += it }
                    op.syncedBookmarkTombstoneDocId?.let { committedBookmarkTombstoneIds += it }
                }

                try {
                    batch.commit().await()
                } catch (e: Throwable) {
                    throw handleFirestoreError(e, OperationType.WRITE, "users/$uid")
                }

                if (committedRoomTombstoneIds.isNotEmpty()) {
                    tombstoneDao.markSynced(committedRoomTombstoneIds, now)
                }
                if (committedDuaTombstoneIds.isNotEmpty() || committedBookmarkTombstoneIds.isNotEmpty()) {
                    settingsRepository.update { s ->
                        s.copy(
                            deletedDuaTombstones = s.deletedDuaTombstones - committedDuaTombstoneIds.toSet(),
                            deletedBookmarkTombstones = s.deletedBookmarkTombstones - committedBookmarkTombstoneIds.toSet(),
                            settingsUpdatedAtMillis = s.settingsUpdatedAtMillis
                        )
                    }
                }
            }

            // Prune synced Room tombstones older than 90 days
            tombstoneDao.pruneSyncedBefore(now - TOMBSTONE_RETENTION_MILLIS)

            val downloadedCount = plan.placesToUpsert.size +
                plan.mosquesToUpsert.size +
                plan.schedulesToUpsert.size +
                plan.overridesToUpsert.size +
                plan.prefsToUpsert.size +
                plan.logsToUpsert.size +
                plan.qadaToUpsert.size +
                plan.sessionsToUpsert.size +
                plan.zakatToUpsert.size +
                if (plan.nextSettings != null) 1 else 0

            val deletedLocallyCount = plan.placesToDeleteIds.size +
                plan.mosquesToDeleteIds.size +
                plan.schedulesToDeleteIds.size +
                plan.overridesToDeleteKeys.size +
                plan.prefsToDeleteKeys.size +
                plan.logsToDeleteIds.size +
                plan.qadaToDeleteIds.size +
                plan.sessionsToDeleteIds.size +
                plan.zakatToDeleteIds.size

            settingsRepository.setCloudSyncTimestamp(now)
            Result.success(
                CloudSyncSummary(
                    uploadedCount = uploadedCount,
                    downloadedCount = downloadedCount,
                    deletedLocallyCount = deletedLocallyCount,
                    deletedRemotelyCount = deletedRemotelyCount,
                    customAudioNeedsReplacement = plan.customAudioNeedsReplacement,
                    syncedAtMillis = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(handleFirestoreError(e, OperationType.WRITE, "users/${uid ?: "signed-out"}"))
        }
    }

    /** Deletes all user-scoped Firestore documents without touching local device data. */
    suspend fun deleteAllCloudData(): Result<Int> {
        var uid: String? = null
        val collections = listOf(
            "profile",
            "places",
            "mosques",
            "mosqueSchedules",
            "mosqueOverrides",
            "reminderPrefs",
            "prayerLogs",
            "qadaRecords",
            "quranSessions",
            "quranBookmarks",
            "duaJournal",
            "zakatSnapshots",
            "tombstones"
        )
        return try {
            uid = authRepository.currentUser()?.uid
                ?: return Result.failure(IllegalStateException("Sign in with Google to delete cloud data."))
            val firestore = resolveFirestore()
            val userDoc = firestore.collection("users").document(uid)
            val refsToDelete = mutableListOf<DocumentReference>()
            collections.forEach { name ->
                val snap = try {
                    userDoc.collection(name).get().await()
                } catch (e: Throwable) {
                    throw handleFirestoreError(e, OperationType.LIST, "users/$uid/$name")
                }
                snap.documents.forEach { doc -> refsToDelete += doc.reference }
            }
            refsToDelete.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it) }
                try {
                    batch.commit().await()
                } catch (e: Throwable) {
                    throw handleFirestoreError(e, OperationType.DELETE, "users/$uid")
                }
            }
            settingsRepository.setCloudSyncTimestamp(null)
            Result.success(refsToDelete.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(handleFirestoreError(e, OperationType.DELETE, "users/${uid ?: "signed-out"}"))
        }
    }

    private suspend fun fetchDoc(ref: DocumentReference): Map<String, Any>? = try {
        val snap = ref.get().await()
        if (snap.exists()) snap.data else null
    } catch (e: Throwable) {
        throw handleFirestoreError(e, OperationType.GET, ref.path)
    }

    private suspend fun fetchCollection(query: CollectionReference): List<RemoteSyncDoc> = try {
        val snap: QuerySnapshot = query.get().await()
        snap.documents.mapNotNull { d -> d.data?.let { RemoteSyncDoc(d.id, it) } }
    } catch (e: Throwable) {
        throw handleFirestoreError(e, OperationType.LIST, query.path)
    }

    companion object {
        private const val TOMBSTONE_RETENTION_MILLIS = 90L * 24L * 60L * 60L * 1000L
    }
}
