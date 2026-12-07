package com.example

import android.app.Application
import com.example.backup.AutoBackupScheduler
import com.example.core.notifications.NotificationChannels
import com.example.prayer.ScheduleMaintenanceScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NamazTimesApplication : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching { NotificationChannels.ensureChannels(this) }
        graph = AppGraph(this)
        runCatching { ScheduleMaintenanceScheduler.ensureScheduled(this) }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val s = graph.settingsRepository.current()
                AutoBackupScheduler.sync(this@NamazTimesApplication, s.autoBackupEnabled, s.autoBackupIntervalDays)
            }
        }
    }
}
