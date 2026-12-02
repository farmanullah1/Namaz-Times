package com.example

import com.example.data.cloud.CloudSyncEngine
import com.example.data.cloud.FirestoreSyncModels
import com.example.data.cloud.LocalSyncSnapshot
import com.example.data.cloud.RemoteOp
import com.example.data.cloud.RemoteSyncDoc
import com.example.data.cloud.RemoteSyncSnapshot
import com.example.data.local.entity.PrayerHistoryEntity
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.TombstoneIds
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.AppSettings
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PersonalDuaEntry
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.SavedPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSyncEngineTest {

    private val uid = "user_abc"

    private fun emptyLocal(settings: AppSettings = AppSettings(settingsUpdatedAtMillis = 1000L)) =
        LocalSyncSnapshot(
            settings = settings,
            mosqueSnapshot = MosqueSnapshot(
                places = emptyList(),
                mosques = emptyList(),
                schedules = emptyList(),
                entries = emptyList(),
                overrides = emptyList(),
                reminderPreferences = emptyList()
            ),
            prayerHistory = emptyList(),
            qadaRecords = emptyList(),
            quranSessions = emptyList(),
            zakatSnapshots = emptyList(),
            roomTombstones = emptyList()
        )

    private fun baseProfileSettingsMap(settings: AppSettings = AppSettings(settingsUpdatedAtMillis = 1000L)): Map<String, Any> =
        FirestoreSyncModels.settingsCreateMap(uid, settings) + ("deviceUpdatedAtMillis" to settings.settingsUpdatedAtMillis)

    private fun mosque(id: String, name: String = "Masjid Noor", updatedAt: Long = 1000L) =
        MosqueProfile(
            id = id,
            name = name,
            addressLabel = "123 Street",
            latitude = 24.86,
            longitude = 67.00,
            timezoneId = "Asia/Karachi",
            isEnabled = true,
            isArchived = false,
            userPriority = 1,
            notes = "",
            scheduleRevision = 1L,
            createdAt = 1000L,
            updatedAt = updatedAt
        )

    @Test
    fun offlineLocalDelete_uploadsTombstoneAndDeletesRemote_noResurrection() {
        val mosqueId = "m1"
        val tomb = SyncTombstoneEntity(
            id = TombstoneIds.tombstoneDocId(SyncEntityType.MOSQUE, mosqueId),
            entityType = SyncEntityType.MOSQUE.name,
            docId = mosqueId,
            deletedAtMillis = 2000L,
            syncedAtMillis = null
        )
        val local = emptyLocal().copy(roomTombstones = listOf(tomb))
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            mosques = listOf(
                RemoteSyncDoc(
                    id = mosqueId,
                    data = FirestoreSyncModels.mosqueMap(
                        uid,
                        mosque(mosqueId, updatedAt = 1000L),
                        isCreate = true,
                        existing = null
                    ) + ("deviceUpdatedAtMillis" to 1000L)
                )
            )
        )

        val plan = CloudSyncEngine.reconcile(uid, local, remote, nowMillis = 3000L)

        assertTrue(plan.mosquesToUpsert.isEmpty())
        assertTrue(plan.remoteOps.any { it is RemoteOp.Delete && it.collection == "mosques" && it.docId == mosqueId })
        assertTrue(plan.remoteOps.any { it is RemoteOp.Set && it.collection == "tombstones" && it.syncedRoomTombstoneId == tomb.id })
    }

    @Test
    fun deviceBReceivesRemoteTombstone_deletesLocalRecord_evenWhenOfflineEarlier() {
        val placeId = "place_1"
        val localPlace = SavedPlace(
            id = placeId,
            displayName = "Office",
            latitude = 24.86,
            longitude = 67.00,
            geofenceRadiusMeters = 200,
            timezoneId = "Asia/Karachi",
            mosqueProfileId = null,
            priorityRank = 1,
            isEnabled = true,
            isPriorityLocation = false,
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val local = emptyLocal().copy(
            mosqueSnapshot = MosqueSnapshot(
                places = listOf(localPlace),
                mosques = emptyList(),
                schedules = emptyList(),
                entries = emptyList(),
                overrides = emptyList(),
                reminderPreferences = emptyList()
            )
        )
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            tombstones = listOf(
                RemoteSyncDoc(
                    id = "PLACE_place_1",
                    data = mapOf(
                        "userId" to uid,
                        "entityType" to "PLACE",
                        "docId" to placeId,
                        "deletedAtMillis" to 5000L
                    )
                )
            )
        )

        val plan = CloudSyncEngine.reconcile(uid, local, remote, nowMillis = 6000L)

        assertEquals(listOf(placeId), plan.placesToDeleteIds)
        assertTrue(plan.placesToUpsert.isEmpty())
        assertTrue(plan.tombstonesToUpsertLocal.any { it.docId == placeId && it.deletedAtMillis == 5000L && it.syncedAtMillis == 6000L })
        assertFalse(plan.remoteOps.any { it.collection == "places" && it is RemoteOp.Set })
    }

    @Test
    fun newerLocalEditAfterRemoteTombstone_revivesRecordAndDeletesObsoleteTombstone() {
        val logId = "log_revive"
        val editedLog = PrayerHistoryEntity(
            id = logId,
            prayer = PrayerName.FAJR.name,
            trackingDate = "2026-11-29",
            scheduledAdhanMillis = null,
            scheduledIqamahMillis = null,
            completedAtMillis = 9000L,
            mosqueId = null,
            placeId = null,
            scheduleRevision = null,
            context = "ALONE",
            tags = "",
            note = "Updated note",
            createdAt = 1000L,
            updatedAt = 9000L
        )
        val local = emptyLocal().copy(prayerHistory = listOf(editedLog))
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            tombstones = listOf(
                RemoteSyncDoc(
                    id = "PRAYER_LOG_log_revive",
                    data = mapOf(
                        "userId" to uid,
                        "entityType" to "PRAYER_LOG",
                        "docId" to logId,
                        "deletedAtMillis" to 4000L
                    )
                )
            )
        )

        val plan = CloudSyncEngine.reconcile(uid, local, remote, nowMillis = 10_000L)

        assertTrue(plan.logsToDeleteIds.isEmpty())
        assertTrue(plan.remoteOps.any { it is RemoteOp.Set && it.collection == "prayerLogs" && it.docId == logId })
        assertTrue(plan.remoteOps.any { it is RemoteOp.Delete && it.collection == "tombstones" && it.docId == "PRAYER_LOG_log_revive" })
    }

    @Test
    fun reminderOffsetOnlyEdits_triggerCloudUpdate_whenAdhanIqamahAndSoundAreUnchanged() {
        val m = mosque("m1", updatedAt = 1000L)
        val localPref = ReminderPreference(
            mosqueId = "m1",
            prayer = PrayerName.FAJR,
            adhanEnabled = true,
            iqamahEnabled = true,
            preAdhanMinutes = 15, // changed from 10 -> 15
            preIqamahMinutes = 5,
            soundMode = ReminderSoundMode.SYSTEM,
            customSoundUri = null,
            updatedAt = 1000L // even with identical updatedAt, field-level dirty check catches offset change
        )
        val local = emptyLocal().copy(
            mosqueSnapshot = MosqueSnapshot(
                places = emptyList(),
                mosques = listOf(m),
                schedules = emptyList(),
                entries = emptyList(),
                overrides = emptyList(),
                reminderPreferences = listOf(localPref)
            )
        )
        val remotePrefDoc = RemoteSyncDoc(
            id = "m1_FAJR",
            data = mapOf(
                "userId" to uid,
                "mosqueId" to "m1",
                "prayer" to "FAJR",
                "adhanEnabled" to true,
                "iqamahEnabled" to true,
                "preAdhanMinutes" to 10,
                "preIqamahMinutes" to 5,
                "soundMode" to "SYSTEM",
                "deviceUpdatedAtMillis" to 1000L
            )
        )
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            mosques = listOf(
                RemoteSyncDoc(
                    "m1",
                    FirestoreSyncModels.mosqueMap(uid, m, true, null) + ("deviceUpdatedAtMillis" to 1000L)
                )
            ),
            reminderPrefs = listOf(remotePrefDoc)
        )

        // Test preAdhanMinutes change
        val planAdhanOffset = CloudSyncEngine.reconcile(uid, local, remote)
        val adhanOp = planAdhanOffset.remoteOps.filterIsInstance<RemoteOp.Update>().firstOrNull { it.collection == "reminderPrefs" }
        assertTrue(adhanOp != null)
        assertEquals(15, adhanOp!!.data["preAdhanMinutes"])

        // Test preIqamahMinutes-only change
        val localIqamahOnly = local.copy(
            mosqueSnapshot = local.mosqueSnapshot.copy(
                reminderPreferences = listOf(localPref.copy(preAdhanMinutes = 10, preIqamahMinutes = 12))
            )
        )
        val planIqamahOffset = CloudSyncEngine.reconcile(uid, localIqamahOnly, remote)
        val iqamahOp = planIqamahOffset.remoteOps.filterIsInstance<RemoteOp.Update>().firstOrNull { it.collection == "reminderPrefs" }
        assertTrue(iqamahOp != null)
        assertEquals(12, iqamahOp!!.data["preIqamahMinutes"])
    }

    @Test
    fun unchangedSyncedState_isStrictlyIdempotent_producesZeroRemoteOpsAndZeroDbWrites() {
        val m = mosque("m1", updatedAt = 1000L)
        val pref = ReminderPreference(
            mosqueId = "m1",
            prayer = PrayerName.DHUHR,
            adhanEnabled = true,
            iqamahEnabled = false,
            preAdhanMinutes = 10,
            preIqamahMinutes = null,
            soundMode = ReminderSoundMode.SYSTEM,
            customSoundUri = null,
            updatedAt = 1000L
        )
        val local = emptyLocal().copy(
            mosqueSnapshot = MosqueSnapshot(
                places = emptyList(),
                mosques = listOf(m),
                schedules = emptyList(),
                entries = emptyList(),
                overrides = emptyList(),
                reminderPreferences = listOf(pref)
            )
        )
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            mosques = listOf(
                RemoteSyncDoc(
                    "m1",
                    mapOf(
                        "userId" to uid,
                        "name" to "Masjid Noor",
                        "addressLabel" to "123 Street",
                        "timezoneId" to "Asia/Karachi",
                        "enabled" to true,
                        "archived" to false,
                        "userPriority" to 1,
                        "notes" to "",
                        "scheduleRevision" to 1L,
                        "deviceUpdatedAtMillis" to 1000L
                    )
                )
            ),
            reminderPrefs = listOf(
                RemoteSyncDoc(
                    "m1_DHUHR",
                    mapOf(
                        "userId" to uid,
                        "mosqueId" to "m1",
                        "prayer" to "DHUHR",
                        "adhanEnabled" to true,
                        "iqamahEnabled" to false,
                        "preAdhanMinutes" to 10,
                        "soundMode" to "SYSTEM",
                        "deviceUpdatedAtMillis" to 1000L
                    )
                )
            )
        )

        val plan = CloudSyncEngine.reconcile(uid, local, remote)
        assertTrue("Expected zero remoteOps, got: ${plan.remoteOps}", plan.remoteOps.isEmpty())
        assertEquals(null, plan.nextSettings)
        assertTrue(plan.mosquesToUpsert.isEmpty())
        assertTrue(plan.prefsToUpsert.isEmpty())
    }

    @Test
    fun customAudioModeSyncedWithoutLocalUri_flagsReplacementAndPreservesExistingLocalUri() {
        val m = mosque("m1", updatedAt = 1000L)
        val remotePrefMissingLocalUri = RemoteSyncDoc(
            id = "m1_MAGHRIB",
            data = mapOf(
                "userId" to uid,
                "mosqueId" to "m1",
                "prayer" to "MAGHRIB",
                "adhanEnabled" to true,
                "iqamahEnabled" to true,
                "soundMode" to "CUSTOM_AUDIO",
                "deviceUpdatedAtMillis" to 2000L
            )
        )
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(
                AppSettings(reminderSoundMode = ReminderSoundMode.CUSTOM_AUDIO, settingsUpdatedAtMillis = 5000L)
            ),
            mosques = listOf(
                RemoteSyncDoc(
                    "m1",
                    mapOf("userId" to uid, "name" to "Masjid Noor", "timezoneId" to "Asia/Karachi", "deviceUpdatedAtMillis" to 1000L)
                )
            ),
            reminderPrefs = listOf(remotePrefMissingLocalUri)
        )

        val planNoLocalUri = CloudSyncEngine.reconcile(uid, emptyLocal(), remote)
        assertTrue(planNoLocalUri.customAudioNeedsReplacement)
        assertEquals(null, planNoLocalUri.prefsToUpsert.single().customSoundUri)

        // When local already had a picked URI on this device, preserve it if remote is newer!
        val localWithUri = emptyLocal(
            AppSettings(
                reminderSoundMode = ReminderSoundMode.CUSTOM_AUDIO,
                customAdhanUri = "content://media/external/audio/42",
                settingsUpdatedAtMillis = 5000L
            )
        ).copy(
            mosqueSnapshot = MosqueSnapshot(
                places = emptyList(),
                mosques = listOf(m),
                schedules = emptyList(),
                entries = emptyList(),
                overrides = emptyList(),
                reminderPreferences = listOf(
                    ReminderPreference(
                        mosqueId = "m1",
                        prayer = PrayerName.MAGHRIB,
                        adhanEnabled = true,
                        iqamahEnabled = true,
                        preAdhanMinutes = null,
                        preIqamahMinutes = null,
                        soundMode = ReminderSoundMode.CUSTOM_AUDIO,
                        customSoundUri = "content://media/external/audio/99",
                        updatedAt = 1000L
                    )
                )
            )
        )
        val planPreserved = CloudSyncEngine.reconcile(uid, localWithUri, remote)
        assertFalse(planPreserved.customAudioNeedsReplacement)
        assertEquals("content://media/external/audio/99", planPreserved.prefsToUpsert.single().customSoundUri)
    }

    @Test
    fun deletedMosque_preventsOrphanedRemoteChildScheduleFromBeingInserted() {
        val mosqueTomb = SyncTombstoneEntity(
            id = "MOSQUE_m_del",
            entityType = SyncEntityType.MOSQUE.name,
            docId = "m_del",
            deletedAtMillis = 5000L,
            syncedAtMillis = null
        )
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            schedules = listOf(
                RemoteSyncDoc(
                    id = "sched_orphan",
                    data = mapOf(
                        "userId" to uid,
                        "mosqueId" to "m_del",
                        "kind" to "FIXED",
                        "label" to "Orphaned",
                        "revision" to 1L,
                        "active" to true,
                        "entries" to emptyList<Map<String, Any>>(),
                        "deviceUpdatedAtMillis" to 2000L
                    )
                )
            )
        )

        val plan = CloudSyncEngine.reconcile(uid, emptyLocal().copy(roomTombstones = listOf(mosqueTomb)), remote)
        assertTrue(plan.schedulesToUpsert.isEmpty())
    }

    @Test
    fun personalDuaAndQuranBookmarkTombstones_deleteRemoteAndSyncCleanly() {
        val duaDocId = TombstoneIds.docId(SyncEntityType.DUA, "dua_1")
        val bmDocId = TombstoneIds.docId(SyncEntityType.QURAN_BOOKMARK, "2:5")
        val local = emptyLocal(
            AppSettings(
                personalDuas = emptyList(),
                deletedDuaTombstones = mapOf(duaDocId to 7000L),
                deletedBookmarkTombstones = mapOf(bmDocId to 8000L),
                settingsUpdatedAtMillis = 9000L
            )
        )
        val remote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(),
            duaJournal = listOf(
                RemoteSyncDoc(
                    duaDocId,
                    mapOf(
                        "userId" to uid,
                        "title" to "Old Dua",
                        "arabic" to "",
                        "notes" to "",
                        "tag" to "",
                        "favorite" to false,
                        "deviceUpdatedAtMillis" to 2000L
                    )
                )
            ),
            quranBookmarks = listOf(
                RemoteSyncDoc(
                    bmDocId,
                    mapOf(
                        "userId" to uid,
                        "rukuKey" to "2:5",
                        "bookmarked" to true,
                        "note" to "Keep me?",
                        "deviceUpdatedAtMillis" to 2000L
                    )
                )
            )
        )

        val plan = CloudSyncEngine.reconcile(uid, local, remote)

        assertTrue(plan.remoteOps.any { it is RemoteOp.Delete && it.collection == "duaJournal" && it.docId == duaDocId })
        assertTrue(plan.remoteOps.any { it is RemoteOp.Delete && it.collection == "quranBookmarks" && it.docId == bmDocId })
        assertTrue(plan.remoteOps.any { it is RemoteOp.Set && it.collection == "tombstones" && it.syncedDuaTombstoneDocId == duaDocId })
        assertTrue(plan.remoteOps.any { it is RemoteOp.Set && it.collection == "tombstones" && it.syncedBookmarkTombstoneDocId == bmDocId })

        val favLocal = emptyLocal(
            AppSettings(
                personalDuas = listOf(
                    PersonalDuaEntry(
                        id = duaDocId,
                        title = "Traveler's Dua",
                        isFavorite = true,
                        updatedAtMillis = 9500L
                    )
                ),
                settingsUpdatedAtMillis = 9500L
            )
        )
        val favRemote = RemoteSyncSnapshot(
            profileSettings = baseProfileSettingsMap(AppSettings(settingsUpdatedAtMillis = 9500L)),
            duaJournal = listOf(
                RemoteSyncDoc(
                    duaDocId,
                    mapOf(
                        "userId" to uid,
                        "title" to "Traveler's Dua",
                        "arabic" to "",
                        "notes" to "",
                        "tag" to "",
                        "favorite" to false,
                        "deviceUpdatedAtMillis" to 5000L
                    )
                )
            )
        )
        val favPlan = CloudSyncEngine.reconcile(uid, favLocal, favRemote)
        val duaUpdate = favPlan.remoteOps.filterIsInstance<RemoteOp.Update>().firstOrNull { it.collection == "duaJournal" }
        assertTrue(duaUpdate != null)
        assertEquals(true, duaUpdate!!.data["favorite"])
    }
}
