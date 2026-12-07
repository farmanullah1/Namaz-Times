package com.example.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.NamazTimesApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SilenceRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult: PendingResult? = goAsync()
        val application = context.applicationContext as? NamazTimesApplication
        if (application == null) {
            runCatching { pendingResult?.finish() }
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_500L) {
                    application.graph.silenceManager.restoreIfDue(force = true)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                android.util.Log.e("SilenceRestoreReceiver", "Silence restore failed", error)
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }
}
