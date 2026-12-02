package com.example.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.NamazTimesApplication
import com.example.backup.AutoBackupScheduler
import com.example.prayer.ScheduleMaintenanceScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Rebuilds future reminders after reboot, time/timezone change, app update or an exact-alarm
 * permission change, recovers any pending Do Not Disturb silence restore, and ensures periodic
 * horizon maintenance remains scheduled.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val application = context.applicationContext as? NamazTimesApplication ?: return
        val pendingResult: PendingResult? = goAsync()
        ScheduleMaintenanceScheduler.ensureScheduled(context.applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                application.graph.silenceManager.recoverPendingSilenceAfterBoot()
                application.graph.activeSelection.expireTemporaryIfNeeded()
                application.graph.rebuildCoordinator.rebuild(
                    "System trigger: ${intent.action ?: "unknown"}"
                )
                val settings = application.graph.settingsRepository.current()
                AutoBackupScheduler.sync(
                    context.applicationContext,
                    settings.autoBackupEnabled,
                    settings.autoBackupIntervalDays
                )
            } catch (error: Exception) {
                Log.e(TAG, "Rebuild after system event failed", error)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
