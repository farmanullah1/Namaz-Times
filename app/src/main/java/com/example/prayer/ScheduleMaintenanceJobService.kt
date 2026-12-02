package com.example.prayer

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.NamazTimesApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight periodic JobScheduler service that keeps the 3-day prayer alarm horizon replenished
 * even if the user does not open the app for several days, and recovers any overdue DND state.
 * Uses native Android JobScheduler (persisted across reboots) with KEEP semantics.
 */
class ScheduleMaintenanceJobService : JobService() {

    private var activeScope: CoroutineScope? = null
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val application = applicationContext as? NamazTimesApplication ?: return false
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        activeScope = scope
        activeJob = scope.launch {
            try {
                application.graph.silenceManager.recoverPendingSilenceAfterBoot()
                application.graph.activeSelection.expireTemporaryIfNeeded()
                application.graph.rebuildCoordinator.rebuild("Periodic horizon maintenance")
                jobFinished(params, false)
            } catch (error: Exception) {
                Log.e(TAG, "Periodic schedule maintenance failed", error)
                jobFinished(params, true)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        activeJob?.cancel()
        activeScope?.cancel()
        activeJob = null
        activeScope = null
        return true
    }

    companion object {
        private const val TAG = "ScheduleMaintenanceJob"
    }
}

object ScheduleMaintenanceScheduler {
    const val JOB_ID_SCHEDULE_MAINTENANCE = 7101
    private const val PERIODIC_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L

    /**
     * Schedules the 12-hour persisted maintenance job only if not already pending (KEEP policy),
     * preventing existing periodic timers from resetting when the app starts repeatedly.
     */
    fun ensureScheduled(context: Context): Boolean {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return false
        if (scheduler.getPendingJob(JOB_ID_SCHEDULE_MAINTENANCE) != null) {
            return true
        }
        val component = ComponentName(context, ScheduleMaintenanceJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID_SCHEDULE_MAINTENANCE, component)
            .setPeriodic(PERIODIC_INTERVAL_MILLIS)
            .setPersisted(true)
            .build()
        return scheduler.schedule(jobInfo) == JobScheduler.RESULT_SUCCESS
    }
}
