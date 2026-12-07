package com.example.core.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.example.MainActivity
import com.example.NamazTimesApplication
import com.example.core.time.formatClock
import kotlinx.coroutines.CancellationException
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
    private var clickScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope
        scope.launch {
            runCatching { refreshTileState() }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w(TAG, "Tile refresh failed", err)
                }
        }
    }

    override fun onStopListening() {
        serviceScope?.cancel()
        serviceScope = null
        super.onStopListening()
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        clickScope?.cancel()
        clickScope = null
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        clickScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        clickScope = scope
        scope.launch {
            try {
                val app = application as? NamazTimesApplication ?: return@launch
            val graph = app.graph
            val settings = graph.settingsRepository.current()
            when (settings.quickSettingsTileAction) {
                com.example.domain.model.QuickSettingsTileAction.TOGGLE_SILENCE -> {
                    if (graph.silenceManager.hasPolicyAccess()) {
                        val restored = graph.silenceManager.restoreNow()
                        if (!restored) {
                            val toggled = !settings.prayerSilenceEnabled
                            graph.settingsRepository.setSilenceSettings(toggled, settings.prayerSilenceMinutes)
                        }
                        runCatching { com.example.widgets.WidgetUpdateCoordinator(applicationContext).refreshAll() }
                        refreshTileState()
                    } else {
                        launchToday()
                    }
                }
                com.example.domain.model.QuickSettingsTileAction.MARK_PRAYED -> {
                    val snapshot = graph.mosqueRepository.snapshot()
                    val now = Instant.now()
                    val today = graph.prayerScheduleService.buildToday(settings, snapshot, now)
                    val targetPrayer = com.example.domain.model.PrayerName.obligatories.lastOrNull { p ->
                        val adhan = today.resolved[p]?.adhan
                        adhan != null && !adhan.isAfter(now)
                    } ?: today.next?.prayer
                    if (targetPrayer != null) {
                        val existing = graph.prayerHistoryRepository.historyForDate(today.today)
                        if (existing.none { it.prayer == targetPrayer }) {
                            val occ = today.occurrences.firstOrNull {
                                it.prayer == targetPrayer && it.eventType == com.example.domain.model.PrayerEventType.ADHAN
                            }
                            graph.prayerHistoryRepository.markPrayed(
                                prayer = targetPrayer,
                                trackingDate = today.today,
                                occurrence = occ,
                                mosqueId = today.mosque?.id,
                                placeId = today.place?.id,
                                context = if (today.mosque != null) "Mosque" else "Home",
                                tags = "Quick Settings Tile",
                                note = "Logged from Quick Settings"
                            )
                        }
                        runCatching { com.example.widgets.WidgetUpdateCoordinator(applicationContext).refreshAll() }
                    }
                    refreshTileState()
                }
                com.example.domain.model.QuickSettingsTileAction.OPEN_TODAY -> {
                    launchToday()
                }
            }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                Log.w(TAG, "Tile click action failed", error)
            }
        }
    }

    private fun launchToday() {
        val launchIntent = Intent(this@NextPrayerTileService, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_TODAY)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                1001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                startActivityAndCollapse(pendingIntent)
            }
        } else {
            launchLegacy(launchIntent)
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launchLegacy(launchIntent: Intent) {
        runCatching {
            startActivityAndCollapse(launchIntent)
        }
    }

    private suspend fun refreshTileState() {
        val tile = qsTile ?: return
        val app = application as? NamazTimesApplication ?: return
        val graph = app.graph
        val settings = graph.settingsRepository.current()
        val snapshot = graph.mosqueRepository.snapshot()
        val now = Instant.now()
        val today = graph.prayerScheduleService.buildToday(settings, snapshot, now)
        val next = today.next
        val timeText = next?.instant?.let { formatClock(it, today.zone, settings.use24HourClock) } ?: "Open"

        val currentPrayer = com.example.domain.model.PrayerName.obligatories.lastOrNull { p ->
            val adhan = today.resolved[p]?.adhan
            adhan != null && !adhan.isAfter(now)
        } ?: next?.prayer
        val todayHistory = runCatching { graph.prayerHistoryRepository.historyForDate(today.today) }
            .getOrDefault(emptyList())
        val alreadyLoggedCurrent = currentPrayer != null && todayHistory.any { it.prayer == currentPrayer }

        tile.label = next?.let { "${it.prayer.title} · $timeText" } ?: "Namaz Times"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val countdownPrefix = next?.let {
                val mins = ((it.instant.toEpochMilli() - now.toEpochMilli()) / 60_000L).coerceAtLeast(0L)
                val h = mins / 60L
                val m = mins % 60L
                when {
                    it.isTomorrow -> "Tomorrow"
                    h > 0 -> "in ${h}h ${m}m"
                    else -> "in ${m}m"
                }
            }
            val actionHint = when (settings.quickSettingsTileAction) {
                com.example.domain.model.QuickSettingsTileAction.TOGGLE_SILENCE -> when {
                    settings.dndSilencedAtMillis != null -> "Prayer silence active"
                    settings.prayerSilenceEnabled -> "Auto silence on"
                    else -> today.mosque?.name ?: "Calculated"
                }
                com.example.domain.model.QuickSettingsTileAction.MARK_PRAYED -> when {
                    currentPrayer == null -> "Tap to log"
                    alreadyLoggedCurrent -> "✓ ${currentPrayer.title} logged"
                    else -> "Tap to log ${currentPrayer.title}"
                }
                com.example.domain.model.QuickSettingsTileAction.OPEN_TODAY -> "Tap to open Today"
            }
            tile.subtitle = listOfNotNull(countdownPrefix, actionHint).joinToString(" · ")
        }
        tile.state = when (settings.quickSettingsTileAction) {
            com.example.domain.model.QuickSettingsTileAction.TOGGLE_SILENCE ->
                if (settings.dndSilencedAtMillis != null || settings.prayerSilenceEnabled) Tile.STATE_ACTIVE
                else Tile.STATE_INACTIVE
            com.example.domain.model.QuickSettingsTileAction.MARK_PRAYED ->
                if (alreadyLoggedCurrent) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            com.example.domain.model.QuickSettingsTileAction.OPEN_TODAY -> Tile.STATE_INACTIVE
        }
        runCatching { tile.updateTile() }
            .onFailure { Log.w(TAG, "Tile update failed", it) }
    }

    companion object {
        private const val TAG = "NextPrayerTileService"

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
