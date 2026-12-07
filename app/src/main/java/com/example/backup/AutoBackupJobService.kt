package com.example.backup

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import android.util.Log
import com.example.NamazTimesApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Periodic local auto-backup maintenance using native JobScheduler (persisted across reboots)
 * so rolling snapshots still update even if the user does not open the UI for days.
 */
class AutoBackupJobService : JobService() {

    private var activeScope: CoroutineScope? = null
    private var activeJob: Job? = null

    @Volatile
    private var stopped = false

    override fun onStartJob(params: JobParameters): Boolean {
        val application = applicationContext as? NamazTimesApplication ?: return false
        stopped = false
        activeJob?.cancel()
        activeScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        activeScope = scope
        activeJob = scope.launch {
            var shouldRetry = false
            try {
                val settings = application.graph.settingsRepository.current()
                val outcome = application.graph.autoBackupManager.maybeRunPeriodicBackup(
                    backupRepository = application.graph.backupRepository,
                    enabled = settings.autoBackupEnabled,
                    intervalDays = settings.autoBackupIntervalDays,
                    lastBackupMillis = settings.lastAutoBackupMillis
                )
                outcome.fold(
                    onSuccess = { meta ->
                        if (meta != null) {
                            application.graph.settingsRepository.recordAutoBackupOutcome(
                                timestampMillis = meta.timestampMillis,
                                errorMessage = ""
                            )
                        }
                    },
                    onFailure = { err ->
                        shouldRetry = true
                        application.graph.settingsRepository.recordAutoBackupOutcome(
                            timestampMillis = null,
                            errorMessage = err.message ?: "Periodic auto-backup failed."
                        )
                    }
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                shouldRetry = true
                Log.e(TAG, "Periodic auto-backup job failed", error)
            } finally {
                if (!stopped) {
                    runCatching { jobFinished(params, shouldRetry) }
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        stopped = true
        activeJob?.cancel()
        activeScope?.cancel()
        activeJob = null
        activeScope = null
        return true
    }

    companion object {
        private const val TAG = "AutoBackupJob"
    }
}

object AutoBackupScheduler {

    const val JOB_ID_AUTO_BACKUP = 7102
    private const val EXTRA_INTERVAL_DAYS = "interval_days"

    /**
     * Synchronizes periodic auto-backup scheduling using KEEP semantics when already armed for
     * the same interval, or cancels the job cleanly when disabled.
     */
    fun sync(context: Context, enabled: Boolean, intervalDays: Int): Boolean = runCatching {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
        val cleanDays = intervalDays.coerceIn(1, 30)
        if (!enabled) {
            scheduler.cancel(JOB_ID_AUTO_BACKUP)
            return true
        }
        val existing = scheduler.getPendingJob(JOB_ID_AUTO_BACKUP)
        if (existing != null && existing.extras.getInt(EXTRA_INTERVAL_DAYS, -1) == cleanDays) {
            return true
        }
        val periodMillis = cleanDays * 24L * 60L * 60L * 1000L
        val component = ComponentName(context, AutoBackupJobService::class.java)
        val extras = PersistableBundle().apply { putInt(EXTRA_INTERVAL_DAYS, cleanDays) }
        val info = JobInfo.Builder(JOB_ID_AUTO_BACKUP, component)
            .setPeriodic(periodMillis)
            .setPersisted(true)
            .setRequiresBatteryNotLow(true)
            .setExtras(extras)
            .build()
        scheduler.schedule(info) == JobScheduler.RESULT_SUCCESS
    }.getOrDefault(false)
}
