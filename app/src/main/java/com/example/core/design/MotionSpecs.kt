package com.example.core.design

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

enum class AnimationSetting(val title: String, val description: String) {
    FOLLOW_SYSTEM("Follow system", "Matches the device Reduce Motion setting."),
    FULL("Full", "Smooth springs, breathing glow, and rolling digits."),
    REDUCED("Reduced", "Stops looping animations and shortens transitions."),
    OFF("Off", "Instant state changes with no motion.");

    companion object {
        fun fromPref(value: String?): AnimationSetting =
            entries.firstOrNull { it.name == value } ?: FOLLOW_SYSTEM
    }
}

@Immutable
data class Motion(val reduced: Boolean) {
    /** Returns 0 when motion is reduced so state changes stay instant and clear. */
    fun ms(base: Int): Int = if (reduced) 0 else base

    companion object {
        const val MICRO = 160
        const val ELEMENT = 300
        const val SCREEN = 340
        const val THEME = 300
    }
}

val LocalMotion = staticCompositionLocalOf { Motion(reduced = false) }

@Composable
fun rememberMotion(setting: AnimationSetting): Motion {
    val context = LocalContext.current
    return remember(setting) {
        val systemOff = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
        Motion(
            reduced = when (setting) {
                AnimationSetting.FOLLOW_SYSTEM -> systemOff
                AnimationSetting.FULL -> false
                AnimationSetting.REDUCED, AnimationSetting.OFF -> true
            }
        )
    }
}
