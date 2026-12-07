package com.example.ui

import com.example.AppGraph
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.Instant

internal class AppClockTickerCoordinator(
    private val graph: AppGraph,
    private val uiState: MutableStateFlow<AppUiState>,
    private val clockTick: MutableStateFlow<ClockTick>,
    private val isForeground: MutableStateFlow<Boolean>,
    private val refreshLoader: AppRefreshLoader,
    private val reloadAll: () -> Unit,
    private val recordDiagnostic: (area: String, message: String, isError: Boolean) -> Unit
) {

    suspend fun runStartupMaintenance() {
        withContext(Dispatchers.IO) {
            runCatching { graph.silenceManager.restoreIfDue() }
                .onFailure { recordDiagnostic("Silence", it.message ?: "Could not restore DND", true) }
            runCatching { graph.activeSelection.expireTemporaryIfNeeded() }
                .onSuccess { expired ->
                    if (expired) uiState.update { it.copy(message = "The temporary mosque override expired.") }
                }
        }
        reloadAll()
        delay(1500L)
        runCatching {
            withContext(Dispatchers.IO) {
                val s = graph.settingsRepository.current()
                val backupResult = graph.autoBackupManager.maybeRunPeriodicBackup(
                    backupRepository = graph.backupRepository,
                    enabled = s.autoBackupEnabled,
                    intervalDays = s.autoBackupIntervalDays,
                    lastBackupMillis = s.lastAutoBackupMillis
                )
                backupResult.fold(
                    onSuccess = { meta ->
                        if (meta != null) {
                            graph.settingsRepository.recordAutoBackupOutcome(meta.timestampMillis, "")
                        } else if (!s.autoBackupEnabled && s.lastAutoBackupError.isNotEmpty()) {
                            graph.settingsRepository.recordAutoBackupOutcome(null, "")
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Automatic local backup failed."
                        graph.settingsRepository.recordAutoBackupOutcome(null, msg)
                        recordDiagnostic("Auto-Backup", msg, true)
                    }
                )
            }
        }
    }

    suspend fun runTickerLoop() {
        while (true) {
            isForeground.first { it }
            delay(1000)
            if (!isForeground.value) continue
            try {
                evaluateClockAndRollovers()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                recordDiagnostic("Ticker", error.message ?: "Timer tick failed", true)
            }
        }
    }

    @Volatile
    private var lastRolloverTriggerMillis = 0L

    suspend fun evaluateClockAndRollovers() {
        val state = uiState.value
        val next = state.today?.next?.instant?.toEpochMilli()
        val now = System.currentTimeMillis()
        clockTick.value = ClockTick(
            nowMillis = now,
            countdownMillis = next?.minus(now)?.coerceAtLeast(0) ?: 0
        )
        if (state.loading) return
        val today = state.today ?: return
        val localDate = Instant.ofEpochMilli(now).atZone(today.zone).toLocalDate()
        val dateOrNextRollover = localDate != refreshLoader.lastReloadedDate || (next != null && now >= next)
        val tempExpiry = state.settings.temporaryExpiresAtMillis
        val tempExpired = tempExpiry != null && tempExpiry <= now
        if ((dateOrNextRollover || tempExpired) && now - lastRolloverTriggerMillis >= 2_500L) {
            lastRolloverTriggerMillis = now
            if (tempExpired) {
                withContext(Dispatchers.IO) {
                    graph.activeSelection.expireTemporaryIfNeeded()
                }
            }
            reloadAll()
        }
    }
}
