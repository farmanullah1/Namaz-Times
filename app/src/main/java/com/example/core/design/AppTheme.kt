package com.example.core.design

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import java.time.Instant
import java.time.LocalTime
import java.util.Locale

val LocalUse24HourClock = staticCompositionLocalOf { false }
val LocalCelestialBackdrop = staticCompositionLocalOf { true }
val LocalWarmNightActive = staticCompositionLocalOf { false }
val LocalGeometricAccents = staticCompositionLocalOf { true }
val LocalCompactPrayerRows = staticCompositionLocalOf { false }
val LocalGlassDepth = staticCompositionLocalOf { GlassDepthPreset.BALANCED }
val LocalSkyPhase = staticCompositionLocalOf<com.example.domain.model.SolarSkyPhase?> { null }

enum class ThemeMode(val prefValue: String, val label: String, val description: String) {
    SYSTEM("system", "System", "Follows your Android display setting"),
    LIGHT("light", "Light", "Warm limestone frost for bright daylight"),
    DARK("dark", "Dark", "Deep obsidian glass for evening comfort"),
    AMOLED("amoled", "OLED Black", "Pure pitch black surfaces with zero glare"),
    AUTO_SOLAR("auto_solar", "Auto Solar", "Light by day, Dark from Maghrib to Fajr"),
    SCHEDULED("scheduled", "Scheduled", "Light by day, Dark during your chosen hours");

    fun nextQuickToggle(): ThemeMode = when (this) {
        SYSTEM, LIGHT -> DARK
        DARK -> AMOLED
        AMOLED -> AUTO_SOLAR
        AUTO_SOLAR -> SCHEDULED
        SCHEDULED -> LIGHT
    }

    companion object {
        fun fromPref(value: String?): ThemeMode = when (value?.lowercase(Locale.ROOT)) {
            "light" -> LIGHT
            "dark" -> DARK
            "amoled" -> AMOLED
            "auto_solar" -> AUTO_SOLAR
            "scheduled" -> SCHEDULED
            else -> SYSTEM
        }
    }
}

/**
 * Resolves night vs day cleanly for Auto Solar mode using today's resolved Fajr and Maghrib instants,
 * or local evening clock hours (18:30–05:30) before coordinates are loaded.
 */
fun isSolarNightNow(
    todayFajr: Instant?,
    todayMaghrib: Instant?,
    now: Instant = Instant.now(),
    fallbackLocalTime: LocalTime = LocalTime.now()
): Boolean {
    if (todayFajr != null && todayMaghrib != null && todayFajr.isBefore(todayMaghrib)) {
        return now.isBefore(todayFajr) || !now.isBefore(todayMaghrib)
    }
    return fallbackLocalTime < LocalTime.of(5, 30) || fallbackLocalTime >= LocalTime.of(18, 30)
}

/**
 * Returns true if [nowTime] falls inside the scheduled [startMinutes]..[endMinutes] window.
 * Supports intervals that cross midnight (e.g., 20:00 -> 06:00).
 */
fun isScheduledDarkNow(
    startMinutes: Int,
    endMinutes: Int,
    nowTime: LocalTime = LocalTime.now()
): Boolean {
    val start = startMinutes.coerceIn(0, 1439)
    val end = endMinutes.coerceIn(0, 1439)
    val nowMin = nowTime.hour * 60 + nowTime.minute
    if (start == end) return false
    return if (start < end) {
        nowMin in start until end
    } else {
        nowMin >= start || nowMin < end
    }
}

/**
 * Returns true when warm low-blue-light filtering should engage: after today's Isha until tomorrow/today Fajr,
 * or evening clock fallback (20:00–05:30) if prayer instants aren't resolved yet.
 */
fun isPostIshaNightNow(
    todayFajr: Instant?,
    todayIsha: Instant?,
    now: Instant = Instant.now(),
    fallbackLocalTime: LocalTime = LocalTime.now()
): Boolean {
    if (todayFajr != null && todayIsha != null && todayFajr.isBefore(todayIsha)) {
        return now.isBefore(todayFajr) || !now.isBefore(todayIsha)
    }
    return fallbackLocalTime < LocalTime.of(5, 30) || fallbackLocalTime >= LocalTime.of(20, 0)
}

/** Returns Pair(isDark, isAmoled) for the requested [ThemeMode]. */
fun resolveEffectiveTheme(
    mode: ThemeMode,
    systemDark: Boolean,
    todayFajr: Instant? = null,
    todayMaghrib: Instant? = null,
    now: Instant = Instant.now(),
    fallbackLocalTime: LocalTime = LocalTime.now(),
    scheduledStartMinutes: Int = 20 * 60,
    scheduledEndMinutes: Int = 6 * 60
): Pair<Boolean, Boolean> = when (mode) {
    ThemeMode.SYSTEM -> systemDark to false
    ThemeMode.LIGHT -> false to false
    ThemeMode.DARK -> true to false
    ThemeMode.AMOLED -> true to true
    ThemeMode.AUTO_SOLAR -> isSolarNightNow(todayFajr, todayMaghrib, now, fallbackLocalTime) to false
    ThemeMode.SCHEDULED -> isScheduledDarkNow(scheduledStartMinutes, scheduledEndMinutes, fallbackLocalTime) to false
}

@Composable
fun AppTheme(
    mode: ThemeMode,
    animationSetting: AnimationSetting = AnimationSetting.FOLLOW_SYSTEM,
    dynamicColor: Boolean = false,
    accentPreset: AccentPreset = AccentPreset.GOLD,
    highContrastGlass: Boolean = false,
    textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
    warmNightTintEnabled: Boolean = false,
    celestialBackdropEnabled: Boolean = true,
    use24HourClock: Boolean = false,
    glassDepthPreset: GlassDepthPreset = GlassDepthPreset.BALANCED,
    geometricAccentsEnabled: Boolean = true,
    compactPrayerRows: Boolean = false,
    skyPhase: com.example.domain.model.SolarSkyPhase? = null,
    scheduledDarkStartMinutes: Int = 20 * 60,
    scheduledDarkEndMinutes: Int = 6 * 60,
    todayFajr: Instant? = null,
    todayMaghrib: Instant? = null,
    todayIsha: Instant? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val (dark, amoled) = resolveEffectiveTheme(
        mode = mode,
        systemDark = systemDark,
        todayFajr = todayFajr,
        todayMaghrib = todayMaghrib,
        scheduledStartMinutes = scheduledDarkStartMinutes,
        scheduledEndMinutes = scheduledDarkEndMinutes
    )
    val warmNightActive = warmNightTintEnabled && isPostIshaNightNow(todayFajr, todayIsha)
    val context = LocalContext.current
    val motion = rememberMotion(animationSetting)

    val dynamicAccent = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dyn.primary to dyn.onPrimary
    } else {
        null
    }

    val targetColors = resolveAppColors(
        isDark = dark,
        isAmoled = amoled,
        accentPreset = accentPreset,
        highContrast = highContrastGlass,
        warmNightTint = warmNightActive,
        dynamicAccent = dynamicAccent,
        glassDepth = glassDepthPreset,
        skyPhase = skyPhase
    )

    val colors = animateAppColors(
        target = targetColors,
        durationMillis = motion.ms(Motion.THEME)
    )
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.warning,
            onSecondary = colors.onAccent,
            secondaryContainer = colors.glassSurfaceStrong,
            onSecondaryContainer = colors.textPrimary,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.glassSurfaceStrong,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.glassSurface,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerLowest = colors.background,
            surfaceContainerLow = colors.glassSurface,
            surfaceContainer = colors.glassSurfaceStrong,
            surfaceContainerHigh = colors.glassSurfaceStrong,
            surfaceContainerHighest = colors.glassSurfaceStrong,
            inverseSurface = colors.textPrimary,
            inverseOnSurface = colors.background,
            outline = colors.glassBorder,
            outlineVariant = colors.glassBorder.copy(alpha = 0.55f),
            surfaceTint = colors.accent,
            error = colors.error,
            onError = colors.background,
            errorContainer = colors.error.copy(alpha = 0.18f),
            onErrorContainer = colors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.warning,
            onSecondary = colors.onAccent,
            secondaryContainer = colors.glassSurfaceStrong,
            onSecondaryContainer = colors.textPrimary,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.glassSurfaceStrong,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.glassSurface,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerLowest = colors.background,
            surfaceContainerLow = colors.glassSurface,
            surfaceContainer = colors.glassSurfaceStrong,
            surfaceContainerHigh = colors.glassSurfaceStrong,
            surfaceContainerHighest = colors.glassSurfaceStrong,
            inverseSurface = colors.textPrimary,
            inverseOnSurface = colors.background,
            outline = colors.glassBorder,
            outlineVariant = colors.glassBorder.copy(alpha = 0.55f),
            surfaceTint = colors.accent,
            error = colors.error,
            onError = colors.background,
            errorContainer = colors.error.copy(alpha = 0.14f),
            onErrorContainer = colors.textPrimary
        )
    }
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * textScalePreset.multiplier
    )
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalContentColor provides colors.textPrimary,
        LocalMotion provides motion,
        LocalDensity provides scaledDensity,
        LocalUse24HourClock provides use24HourClock,
        LocalCelestialBackdrop provides celestialBackdropEnabled,
        LocalWarmNightActive provides warmNightActive,
        LocalGeometricAccents provides geometricAccentsEnabled,
        LocalCompactPrayerRows provides compactPrayerRows,
        LocalGlassDepth provides glassDepthPreset,
        LocalSkyPhase provides skyPhase
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content
        )
    }
}

@Composable
fun NamazTimesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    AppTheme(
        mode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        animationSetting = AnimationSetting.FOLLOW_SYSTEM
    ) {
        GlassBackground {
            content()
        }
    }
}
