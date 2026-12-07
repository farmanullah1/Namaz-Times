package com.example.ui

import android.content.Context
import com.example.backup.AutoBackupScheduler
import com.example.core.notifications.OngoingCountdownNotifier
import com.example.data.repository.AutoBackupSnapshotMeta
import com.example.data.repository.BackupPreview
import com.example.data.repository.BackupRestoreOutcome
import com.example.domain.model.ZakatSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class AppBackupCloudCoordinator(private val ctx: AppCoordinatorContext) {

    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        ctx.graph.backupRepository.exportJson()
    }

    suspend fun exportEncryptedBackup(passphrase: String): Result<String> = withContext(Dispatchers.IO) {
        ctx.graph.backupRepository.exportEncryptedJson(passphrase)
    }

    fun isEncryptedBackup(raw: String): Boolean = ctx.graph.backupRepository.isEncryptedBackup(raw)

    fun decryptBackup(raw: String, passphrase: String): Result<String> =
        ctx.graph.backupRepository.decryptBackup(raw, passphrase)

    fun setAutoBackupConfig(enabled: Boolean, intervalDays: Int) = ctx.lightweightAction(false) {
        ctx.graph.settingsRepository.setAutoBackupConfig(enabled, intervalDays)
        AutoBackupScheduler.sync(ctx.application, enabled, intervalDays)
        ctx.postMessage(
            if (enabled) "Auto-backup set to every $intervalDays day(s)." else "Automatic local backups paused.",
            false, null, null
        )
    }

    fun createAutoBackupNow(onDone: () -> Unit = {}) = ctx.action {
        val result = withContext(Dispatchers.IO) {
            ctx.graph.autoBackupManager.createSnapshotNow(ctx.graph.backupRepository)
        }
        result.fold(
            onSuccess = { meta ->
                ctx.graph.settingsRepository.recordAutoBackupOutcome(meta.timestampMillis, "")
                ctx.recordDiagnostic("Auto-Backup", "Saved snapshot ${meta.fileName}.", false)
                ctx.postMessage("Local snapshot saved (${meta.fileName}).", false, null, null)
            },
            onFailure = { err ->
                val msg = err.message ?: "Could not save local auto-backup snapshot."
                ctx.graph.settingsRepository.recordAutoBackupOutcome(null, msg)
                ctx.reportError("Auto-Backup", msg, false, "Auto-backup issue", null, null)
            }
        )
        withContext(Dispatchers.Main) { onDone() }
    }

    fun listAutoBackups(): List<AutoBackupSnapshotMeta> =
        ctx.graph.autoBackupManager.listSnapshots()

    fun readAutoBackupSnapshot(fileName: String): String? =
        ctx.graph.autoBackupManager.readSnapshot(fileName)

    fun deleteAutoBackupSnapshot(fileName: String, onDone: () -> Unit = {}) {
        ctx.scope.launch(ctx.exceptionGuard) {
            val removed = withContext(Dispatchers.IO) { ctx.graph.autoBackupManager.deleteSnapshot(fileName) }
            if (removed) {
                ctx.postMessage("Deleted snapshot $fileName.", false, null, null)
                onDone()
            }
        }
    }

    fun previewBackup(raw: String): BackupPreview = ctx.graph.backupRepository.preview(raw)

    fun importBackup(raw: String, replace: Boolean, onDone: (Result<BackupPreview>) -> Unit) {
        importBackupWithOutcome(raw, replace) { outcomeResult ->
            onDone(outcomeResult.map { it.preview })
        }
    }

    fun importBackupWithOutcome(
        raw: String,
        replace: Boolean,
        onDone: (Result<BackupRestoreOutcome>) -> Unit
    ) {
        ctx.scope.launch(ctx.exceptionGuard) {
            ctx.updateState { it.copy(busy = true) }
            val result = withContext(Dispatchers.IO) {
                ctx.graph.backupRepository.importWithOutcome(raw, replace)
            }
            result.fold(
                onSuccess = { outcome ->
                    runCatching {
                        val snapshot = ctx.graph.mosqueRepository.snapshot()
                        val bgGranted = ctx.graph.locationRepository.hasBackgroundLocationPermission()
                        if (bgGranted) {
                            ctx.graph.geofenceManager.sync(snapshot.places, true)
                        } else {
                            ctx.graph.geofenceManager.removeAll()
                        }
                    }
                    ctx.graph.rebuildCoordinator.rebuild("Backup imported")
                    ctx.refreshFromStorage()
                    val modeLabel = if (replace) "Replaced" else "Merged"
                    val summaryMsg = "$modeLabel ${outcome.preview.totalRecords} record(s)."
                    ctx.recordDiagnostic("Backup", summaryMsg, false)
                    ctx.postMessage(summaryMsg, false, null, null)
                },
                onFailure = {
                    val msg = it.message ?: "The backup could not be imported."
                    ctx.reportError("Backup", msg, false, "Backup issue", null, null)
                }
            )
            ctx.updateState { it.copy(busy = false) }
            onDone(result)
        }
    }

    fun deleteAllLocalData(onDone: () -> Unit = {}) = ctx.action {
        withContext(Dispatchers.IO) {
            val alarms = ctx.graph.database.prayerDao().getScheduledAlarms()
            alarms.forEach { alarm ->
                ctx.graph.alarmScheduler.cancel(alarm.eventId, alarm.requestCode)
            }
            runCatching { ctx.graph.silenceManager.restoreNow() }
            runCatching { OngoingCountdownNotifier(ctx.application).cancel() }
            runCatching { ctx.graph.geofenceManager.removeAll() }
            ctx.graph.backupRepository.clearAllLocalData(ctx.graph.autoBackupManager).getOrThrow()
            AutoBackupScheduler.sync(ctx.application, enabled = false, intervalDays = 7)
        }
        ctx.graph.rebuildCoordinator.rebuild("Local data erased")
        ctx.refreshWidgetsSafely()
        ctx.recordDiagnostic("Privacy", "All local data erased; cloud backup untouched.", false)
        ctx.postMessage("All local data on this device was deleted.", false, null, null)
        withContext(Dispatchers.Main) { onDone() }
    }

    fun deleteAllCloudData(onDone: () -> Unit = {}) {
        ctx.scope.launch(ctx.exceptionGuard) {
            ctx.updateState {
                it.copy(cloudSyncBusy = true, lastCloudSyncStatus = null, cloudSyncFailed = false)
            }
            val result = withContext(Dispatchers.IO) {
                ctx.graph.firestoreSyncRepository.deleteAllCloudData()
            }
            result.fold(
                onSuccess = { deletedDocs ->
                    val msg = "Deleted $deletedDocs cloud backup document(s). Local device data stays intact."
                    ctx.recordDiagnostic("Cloud Privacy", msg, false)
                    ctx.updateState {
                        it.copy(
                            cloudSyncBusy = false,
                            cloudSyncFailed = false,
                            lastCloudSyncStatus = msg
                        )
                    }
                    ctx.postMessage(msg, false, null, null)
                    onDone()
                },
                onFailure = { err ->
                    val msg = err.message ?: "Could not delete Google Cloud backup data."
                    ctx.updateState {
                        it.copy(cloudSyncBusy = false, cloudSyncFailed = true, lastCloudSyncStatus = msg)
                    }
                    ctx.reportError("Cloud Privacy", msg, false, "Cloud deletion issue", null, null)
                }
            )
        }
    }

    fun saveZakatSnapshot(snapshot: ZakatSnapshot) = ctx.action {
        ctx.graph.zakatRepository.saveSnapshot(snapshot)
        ctx.postMessage("Zakat snapshot \"${snapshot.label}\" saved on device.", false, null, null)
    }

    fun deleteZakatSnapshot(id: String) = ctx.action {
        ctx.graph.zakatRepository.deleteSnapshot(id)
        ctx.postMessage("Zakat snapshot deleted.", false, null, null)
    }

    fun signInWithGoogle(activityContext: Context) {
        ctx.scope.launch(ctx.exceptionGuard) {
            ctx.updateState {
                it.copy(cloudSyncBusy = true, lastCloudSyncStatus = null, cloudSyncFailed = false)
            }
            val result = ctx.graph.googleAuthRepository.signInWithGoogle(activityContext)
            result.fold(
                onSuccess = { signedIn ->
                    val label = signedIn.email.ifBlank { signedIn.displayName }
                    ctx.recordDiagnostic("Cloud Auth", "Signed in to optional Google Cloud sync.", false)
                    ctx.updateState {
                        it.copy(
                            cloudSyncBusy = false,
                            cloudSyncFailed = false,
                            lastCloudSyncStatus = if (label.isNotBlank()) "Signed in as $label." else "Signed in."
                        )
                    }
                    ctx.postMessage("Signed in to optional cloud sync.", false, null, null)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Google Sign-In failed."
                    ctx.updateState {
                        it.copy(cloudSyncBusy = false, cloudSyncFailed = true, lastCloudSyncStatus = msg)
                    }
                    ctx.reportError("Cloud Auth", msg, false, "Cloud Auth issue", null, null)
                }
            )
        }
    }

    fun signOutGoogle() {
        ctx.scope.launch(ctx.exceptionGuard) {
            ctx.updateState { it.copy(cloudSyncBusy = true) }
            ctx.graph.googleAuthRepository.signOut()
            ctx.updateState {
                it.copy(
                    cloudSyncBusy = false,
                    cloudSyncFailed = false,
                    cloudCustomAudioNotice = false,
                    lastCloudSyncStatus = "Signed out. Offline mode active."
                )
            }
            ctx.postMessage("Signed out of cloud sync. Local data stays on this device.", false, null, null)
        }
    }

    fun syncCloudNow() {
        ctx.scope.launch(ctx.exceptionGuard) {
            ctx.updateState {
                it.copy(cloudSyncBusy = true, lastCloudSyncStatus = null, cloudSyncFailed = false)
            }
            val result = withContext(Dispatchers.IO) {
                ctx.graph.firestoreSyncRepository.syncNow()
            }
            result.fold(
                onSuccess = { summary ->
                    ctx.graph.rebuildCoordinator.rebuild("Cloud sync completed")
                    ctx.refreshFromStorage()
                    val deleteNote = if (summary.deletedLocallyCount > 0 || summary.deletedRemotelyCount > 0) {
                        ", ${summary.deletedLocallyCount + summary.deletedRemotelyCount} deleted"
                    } else {
                        ""
                    }
                    val msg = "Synced ${summary.uploadedCount} uploaded, ${summary.downloadedCount} downloaded$deleteNote."
                    ctx.recordDiagnostic("Cloud Sync", msg, false)
                    ctx.updateState {
                        it.copy(
                            cloudSyncBusy = false,
                            cloudSyncFailed = false,
                            cloudCustomAudioNotice = summary.customAudioNeedsReplacement,
                            lastCloudSyncStatus = msg
                        )
                    }
                    ctx.postMessage(msg, false, null, null)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Cloud sync failed."
                    ctx.updateState {
                        it.copy(cloudSyncBusy = false, cloudSyncFailed = true, lastCloudSyncStatus = msg)
                    }
                    ctx.reportError("Cloud Sync", msg, false, "Cloud Sync issue", "Retry") {
                        syncCloudNow()
                    }
                }
            )
        }
    }
}
