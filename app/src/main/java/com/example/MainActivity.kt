package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.core.design.AppTheme
import com.example.core.design.resolveEffectiveTheme
import com.example.navigation.AppShell
import com.example.privacy.AppLockAvailability
import com.example.privacy.AppLockManager
import com.example.ui.AppViewModel
import com.example.ui.screens.AppLockGateOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private val viewModel: AppViewModel by viewModels()
    private val destinationRequests = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val shellTheme by viewModel.themeShellState.collectAsStateWithLifecycle()
            ReportDrawnWhen { !shellTheme.loading }

            val windowSizeClass = calculateWindowSizeClass(this)
            val systemDark = isSystemInDarkTheme()
            val (effectiveDark, _) = resolveEffectiveTheme(
                mode = shellTheme.themeMode,
                systemDark = systemDark,
                todayFajr = shellTheme.todayFajr,
                todayMaghrib = shellTheme.todayMaghrib,
                scheduledStartMinutes = shellTheme.scheduledDarkStartMinutes,
                scheduledEndMinutes = shellTheme.scheduledDarkEndMinutes
            )

            val view = LocalView.current
            if (!view.isInEditMode) {
                LaunchedEffect(effectiveDark, shellTheme.flagSecureEnabled) {
                    val barStyle = if (effectiveDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                    val window = this@MainActivity.window
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !effectiveDark
                    controller.isAppearanceLightNavigationBars = !effectiveDark
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                    if (shellTheme.flagSecureEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }

            var prevLoading by rememberSaveable { mutableStateOf(true) }
            var prevLockPref by rememberSaveable { mutableStateOf(false) }
            var isAppLocked by rememberSaveable { mutableStateOf(false) }
            var lockError by remember { mutableStateOf<String?>(null) }
            var promptInFlight by remember { mutableStateOf(false) }
            var autoTriggeredThisLock by remember { mutableStateOf(false) }
            var lockAvailability by remember { mutableStateOf<AppLockAvailability?>(null) }

            LaunchedEffect(shellTheme.loading, shellTheme.appLockEnabled) {
                if (!shellTheme.loading) {
                    if (shellTheme.appLockEnabled && lockAvailability == null) {
                        lockAvailability = withContext(Dispatchers.Default) {
                            runCatching { AppLockManager.checkAvailability(this@MainActivity) }
                                .getOrDefault(AppLockAvailability.NOT_ENROLLED)
                        }
                    }
                    if (prevLoading) {
                        prevLoading = false
                        prevLockPref = shellTheme.appLockEnabled
                        if (shellTheme.appLockEnabled) {
                            isAppLocked = true
                        }
                    } else if (shellTheme.appLockEnabled != prevLockPref) {
                        prevLockPref = shellTheme.appLockEnabled
                        if (!shellTheme.appLockEnabled) {
                            isAppLocked = false
                            lockError = null
                        }
                    }
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, shellTheme.appLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            viewModel.setForegroundActive(true)
                            if (shellTheme.appLockEnabled || isAppLocked) {
                                lifecycleOwner.lifecycleScope.launch {
                                    lockAvailability = withContext(Dispatchers.Default) {
                                        runCatching { AppLockManager.checkAvailability(this@MainActivity) }
                                            .getOrDefault(AppLockAvailability.NOT_ENROLLED)
                                    }
                                }
                            }
                        }
                        Lifecycle.Event.ON_STOP -> {
                            viewModel.setForegroundActive(false)
                            if (shellTheme.appLockEnabled &&
                                !isChangingConfigurations &&
                                !promptInFlight
                            ) {
                                isAppLocked = true
                                autoTriggeredThisLock = false
                                lockError = null
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            fun launchAppLockPrompt() {
                if (promptInFlight) return
                promptInFlight = true
                lockError = null
                AppLockManager.authenticate(
                    activity = this,
                    onSuccess = {
                        promptInFlight = false
                        isAppLocked = false
                        lockError = null
                    },
                    onError = { err ->
                        promptInFlight = false
                        lockError = err
                    }
                )
            }

            LaunchedEffect(isAppLocked, shellTheme.appLockEnabled, shellTheme.loading, lockAvailability) {
                if (isAppLocked && shellTheme.appLockEnabled && !shellTheme.loading &&
                    !autoTriggeredThisLock && lockAvailability == AppLockAvailability.AVAILABLE
                ) {
                    autoTriggeredThisLock = true
                    launchAppLockPrompt()
                }
            }

            AppTheme(
                mode = shellTheme.themeMode,
                animationSetting = shellTheme.animationSetting,
                dynamicColor = shellTheme.dynamicColor,
                accentPreset = shellTheme.accentPreset,
                highContrastGlass = shellTheme.highContrastGlass,
                textScalePreset = shellTheme.textScalePreset,
                warmNightTintEnabled = shellTheme.warmNightTintEnabled,
                celestialBackdropEnabled = shellTheme.celestialBackdropEnabled,
                use24HourClock = shellTheme.use24HourClock,
                glassDepthPreset = shellTheme.glassDepthPreset,
                geometricAccentsEnabled = shellTheme.geometricAccentsEnabled,
                compactPrayerRows = shellTheme.compactPrayerRows,
                skyPhase = shellTheme.skyPhase,
                scheduledDarkStartMinutes = shellTheme.scheduledDarkStartMinutes,
                scheduledDarkEndMinutes = shellTheme.scheduledDarkEndMinutes,
                todayFajr = shellTheme.todayFajr,
                todayMaghrib = shellTheme.todayMaghrib,
                todayIsha = shellTheme.todayIsha
            ) {
                if (isAppLocked && shellTheme.appLockEnabled && !shellTheme.loading) {
                    AppLockGateOverlay(
                        availability = lockAvailability ?: AppLockAvailability.AVAILABLE,
                        errorMessage = lockError,
                        onUnlockClick = { launchAppLockPrompt() },
                        onDisableMissingLock = {
                            viewModel.setPrivacyOptions(
                                appLockEnabled = false,
                                flagSecureEnabled = shellTheme.flagSecureEnabled,
                                redactNotificationDetails = viewModel.uiState.value.settings.redactNotificationDetails
                            )
                            isAppLocked = false
                        }
                    )
                } else {
                    AppShell(
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        viewModel = viewModel,
                        destinationRequests = destinationRequests
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val handler = TasbihVolumeKeyDispatcher.handler
        if (handler != null &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            if ((event?.repeatCount ?: 0) == 0) {
                handler()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (TasbihVolumeKeyDispatcher.handler != null &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun handleIntent(intent: Intent?) {
        val destination = intent?.getStringExtra(EXTRA_DESTINATION) ?: return
        destinationRequests.value = "$destination#${System.currentTimeMillis()}"
    }

    companion object {
        const val EXTRA_DESTINATION = "destination"
        const val DESTINATION_TODAY = "today"
        const val DESTINATION_QIBLA = "qibla"
        const val DESTINATION_QURAN = "quran"
        const val DESTINATION_ADHKAR = "adhkar"
        const val DESTINATION_ZAKAT = "zakat"
        const val DESTINATION_ROUTINES = "routines"
    }
}

object TasbihVolumeKeyDispatcher {
    @Volatile
    var handler: (() -> Unit)? = null
}
