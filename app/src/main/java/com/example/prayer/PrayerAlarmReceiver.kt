package com.example.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.NamazTimesApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isTestAlarm = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_TEST_ALARM, false)
        val eventId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_EVENT_ID)
        if (!isTestAlarm && eventId == null) return
        val pendingResult: PendingResult? = goAsync()
        val application = context.applicationContext as? NamazTimesApplication
        if (application == null) {
            runCatching { pendingResult?.finish() }
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_500L) {
                    if (isTestAlarm || eventId == PrayerAlarmScheduler.TEST_ALARM_EVENT_ID) {
                        application.graph.prayerNotificationDispatcher.deliverTestAlert()
                    } else if (eventId != null) {
                        application.graph.prayerNotificationDispatcher.deliver(eventId)
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                Log.e("PrayerAlarmReceiver", "Alarm handling failed for $eventId", error)
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}
