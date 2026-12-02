package com.example.ui

import android.app.Application
import com.example.core.notifications.ReminderAudioPlayer
import com.example.AppGraph
import com.example.hijri.HijriDateProvider
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class AppCoordinatorContext(
    val application: Application,
    val graph: AppGraph,
    val hijriProvider: HijriDateProvider,
    val audioPlayer: ReminderAudioPlayer,
    val scope: CoroutineScope,
    val exceptionGuard: CoroutineExceptionHandler,
    val uiState: MutableStateFlow<AppUiState>,
    val refreshFromStorage: suspend () -> Unit,
    val action: (block: suspend () -> Unit) -> Unit,
    val lightweightAction: (refreshWidgets: Boolean, block: suspend () -> Unit) -> Unit,
    val postMessage: (message: String, isError: Boolean, actionLabel: String?, onUndo: (suspend () -> Unit)?) -> Unit,
    val reportError: (area: String, message: String, showBanner: Boolean, title: String, actionLabel: String?, onRetry: (suspend () -> Unit)?) -> Unit,
    val recordDiagnostic: (area: String, message: String, isError: Boolean) -> Unit,
    val refreshWidgetsSafely: suspend () -> Unit
) {
    inline fun updateState(crossinline transform: (AppUiState) -> AppUiState) {
        uiState.update { transform(it) }
    }
}
