package com.example.core.notifications

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.NamazTimesApplication
import com.example.core.time.formatClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Android Quick Settings Tile displaying the upcoming prayer name & formatted time.
 * Tapping toggles app-managed Prayer Silence when DND policy access is granted, or opens Today.
 */
class NextPrayerTileService : TileService() {

    private var serviceScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope
        scope.launch {
            refreshTileState()
        }
    }

    override fun onStopListening() {
        serviceScope?.cancel()
        serviceScope = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val app = application as? NamazTimesApplication ?: return@launch
            val graph = app.graph
            val settings = graph.settingsRepository.current()
            if (graph.silenceManager.hasPolicyAccess()) {
                val restored = graph.silenceManager.restoreNow()
                if (!restored) {
                    val toggled = !settings.prayerSilenceEnabled
                    graph.settingsRepository.setSilenceSettings(toggled, settings.prayerSilenceMinutes)
                }
                refreshTileState()
            } else {
                val launchIntent = Intent(this@NextPrayerTileService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_TODAY)
                }
                runCatching {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(launchIntent)
                }
            }
        }
    }

    private suspend fun refreshTileState() {
        val tile = qsTile ?: return
        val app = application as? NamazTimesApplication ?: return
        val graph = app.graph
        val settings = graph.settingsRepository.current()
        val snapshot = graph.mosqueRepository.snapshot()
        val today = graph.prayerScheduleService.buildToday(settings, snapshot, Instant.now())
        val next = today.next
        val timeText = next?.instant?.let { formatClock(it, today.zone, settings.use24HourClock) } ?: "Open"

        tile.label = next?.let { "${it.prayer.title} · $timeText" } ?: "Namaz Times"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val silenceStatus = when {
                settings.dndSilencedAtMillis != null -> "Prayer silence active"
                settings.prayerSilenceEnabled -> "Auto silence on · Tap to toggle"
                else -> today.mosque?.name ?: "Calculated · Tap to open"
            }
            tile.subtitle = silenceStatus
        }
        tile.state = if (settings.dndSilencedAtMillis != null || settings.prayerSilenceEnabled) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, NextPrayerTileService::class.java)
                )
            }
        }
    }
}
