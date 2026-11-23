package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.AppTheme
import com.example.core.design.ThemeMode
import com.example.core.design.resolveEffectiveTheme
import com.example.domain.model.PrayerName
import com.example.navigation.AppShell
import com.example.ui.AppViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()
    private val destinationRequests = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)
            val themeMode = ThemeMode.fromPref(state.settings.themeMode)
            val todayFajr = state.today?.resolved?.get(PrayerName.FAJR)?.adhan
            val todayMaghrib = state.today?.resolved?.get(PrayerName.MAGHRIB)?.adhan
            val todayIsha = state.today?.resolved?.get(PrayerName.ISHA)?.adhan
            val systemDark = isSystemInDarkTheme()
            val (effectiveDark, _) = resolveEffectiveTheme(
                mode = themeMode,
                systemDark = systemDark,
                todayFajr = todayFajr,
                todayMaghrib = todayMaghrib,
                scheduledStartMinutes = state.settings.scheduledDarkStartMinutes,
                scheduledEndMinutes = state.settings.scheduledDarkEndMinutes
            )

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val barStyle = if (effectiveDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !effectiveDark
                    controller.isAppearanceLightNavigationBars = !effectiveDark
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                }
            }

            val skyPhase = if (state.settings.skyPhaseBackdropEnabled) {
                com.example.domain.model.resolveSolarSkyPhase(
                    resolved = state.today?.resolved,
                    sunrise = state.today?.sunrise,
                    zone = state.today?.zone ?: java.time.ZoneId.systemDefault()
                )
            } else {
                null
            }

            AppTheme(
                mode = themeMode,
                animationSetting = state.settings.animationSetting,
                dynamicColor = state.settings.dynamicColorEnabled,
                accentPreset = state.settings.accentPreset,
                highContrastGlass = state.settings.highContrastGlass,
                textScalePreset = state.settings.textScalePreset,
                warmNightTintEnabled = state.settings.warmNightTintEnabled,
                celestialBackdropEnabled = state.settings.celestialBackdropEnabled,
                use24HourClock = state.settings.use24HourClock,
                glassDepthPreset = state.settings.glassDepthPreset,
                geometricAccentsEnabled = state.settings.geometricAccentsEnabled,
                compactPrayerRows = state.settings.compactPrayerRows,
                skyPhase = skyPhase,
                scheduledDarkStartMinutes = state.settings.scheduledDarkStartMinutes,
                scheduledDarkEndMinutes = state.settings.scheduledDarkEndMinutes,
                todayFajr = todayFajr,
                todayMaghrib = todayMaghrib,
                todayIsha = todayIsha
            ) {
                AppShell(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    viewModel = viewModel,
                    destinationRequests = destinationRequests
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val handler = TasbihVolumeKeyDispatcher.handler
        if (handler != null &&
            (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                handler()
            }
            return true
        }
        return super.dispatchKeyEvent(event)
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
    }
}

object TasbihVolumeKeyDispatcher {
    @Volatile
    var handler: (() -> Unit)? = null
}
