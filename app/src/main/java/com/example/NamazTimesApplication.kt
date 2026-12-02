package com.example

import android.app.Application
import com.example.backup.AutoBackupScheduler
import com.example.core.notifications.NotificationChannels
import com.example.prayer.ScheduleMaintenanceScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NamazTimesApplication : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureChannels(this)
        graph = AppGraph(this)
        ScheduleMaintenanceScheduler.ensureScheduled(this)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val s = graph.settingsRepository.current()
                AutoBackupScheduler.sync(this@NamazTimesApplication, s.autoBackupEnabled, s.autoBackupIntervalDays)
            }
        }
    }
}
