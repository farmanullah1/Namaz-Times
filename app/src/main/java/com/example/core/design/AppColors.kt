package com.example.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentPreset(
    val key: String,
    val label: String,
    val lightAccent: Color,
    val lightOnAccent: Color,
    val darkAccent: Color,
    val darkOnAccent: Color,
    val lightAccentInk: Color = lightAccent,
    val darkAccentInk: Color = darkAccent
) {
    GOLD(
        key = "gold",
        label = "Warm Gold",
        lightAccent = Color(0xFFF5B700),
        lightOnAccent = Color(0xFF1C1500),
        darkAccent = Color(0xFFFFCB2E),
        darkOnAccent = Color(0xFF1C1500),
        lightAccentInk = Color(0xFF7D5700),
        darkAccentInk = Color(0xFFFFD55A)
    ),
    EMERALD(
        key = "emerald",
        label = "Mosque Emerald",
        lightAccent = Color(0xFF0A7D53),
        lightOnAccent = Color(0xFFFFFFFF),
        darkAccent = Color(0xFF34D399),
        darkOnAccent = Color(0xFF032317),
        lightAccentInk = Color(0xFF086945),
        darkAccentInk = Color(0xFF5EEAD4)
    ),
    SAPPHIRE(
        key = "sapphire",
        label = "Night Sapphire",
        lightAccent = Color(0xFF2563EB),
        lightOnAccent = Color(0xFFFFFFFF),
        darkAccent = Color(0xFF60A5FA),
        darkOnAccent = Color(0xFF091B3A),
        lightAccentInk = Color(0xFF1D4ED8),
        darkAccentInk = Color(0xFF93C5FD)
    );

    companion object {
        fun fromPref(value: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.name == value } ?: GOLD
    }
}

enum class GlassDepthPreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val surfaceOpacityBoost: Float,
    val rimBoost: Float,
    val sheenAlpha: Float = 0.14f
) {
    SOFT("soft", "Soft Mist", "Lighter translucent frost", -0.10f, 0.78f, 0.08f),
    BALANCED("balanced", "Balanced Frost", "Crisp frosted legibility", 0.0f, 1.0f, 0.14f),
    CRYSTAL("crystal", "Deep Crystal", "Rich frosted card rims", 0.09f, 1.38f, 0.22f);

    companion object {
        fun fromPref(value: String?): GlassDepthPreset =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.name == value } ?: BALANCED
    }
}

@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val glowA: Color,
    val glowB: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val glassHighlight: Color = if (isDark) Color(0x45FFFFFF) else Color(0xE0FFFFFF),
    val accentInk: Color = accent
)

val LightAppColors = AppColors(
    isDark = false,
    background = Color(0xFFF7F5EF),
    glowA = Color(0x8CFFE9A8),
    glowB = Color(0xB3FFF6DA),
    glassSurface = Color(0xB8FFFFFF),
    glassSurfaceStrong = Color(0xEEFFFFFF),
    glassBorder = Color(0x3017140A),
    accent = Color(0xFFF5B700),
    accentSoft = Color(0x2EF5B700),
    onAccent = Color(0xFF1C1500),
    textPrimary = Color(0xFF17140A),
    textSecondary = Color(0xFF56503C),
    success = Color(0xFF1F8A4C),
    warning = Color(0xFFB56A00),
    error = Color(0xFFC93A2E),
    glassHighlight = Color(0xF0FFFFFF),
    accentInk = Color(0xFF8C6200)
)

val DarkAppColors = AppColors(
    isDark = true,
    background = Color(0xFF0B0B0D),
    glowA = Color(0x2EFFC83D),
    glowB = Color(0x387A5B00),
    glassSurface = Color(0xCC191B20),
    glassSurfaceStrong = Color(0xF022252C),
    glassBorder = Color(0x45FFFFFF),
    accent = Color(0xFFFFCB2E),
    accentSoft = Color(0x33FFCB2E),
    onAccent = Color(0xFF1C1500),
    textPrimary = Color(0xFFF5F2E8),
    textSecondary = Color(0xFFD0CAB5),
    success = Color(0xFF4CC983),
    warning = Color(0xFFFFB347),
    error = Color(0xFFFF6B5E),
    glassHighlight = Color(0x52FFFFFF),
    accentInk = Color(0xFFFFD55A)
)

val AmoledAppColors = AppColors(
    isDark = true,
    background = Color(0xFF000000),
    glowA = Color.Transparent,
    glowB = Color.Transparent,
    glassSurface = Color(0xFF101216),
    glassSurfaceStrong = Color(0xFF181B21),
    glassBorder = Color(0x4AFFFFFF),
    accent = Color(0xFFFFCB2E),
    accentSoft = Color(0x33FFCB2E),
    onAccent = Color(0xFF1C1500),
    textPrimary = Color(0xFFFAF8F0),
    textSecondary = Color(0xFFD2CDBA),
    success = Color(0xFF4CC983),
    warning = Color(0xFFFFB347),
    error = Color(0xFFFF6B5E),
    glassHighlight = Color(0x3DFFFFFF),
    accentInk = Color(0xFFFFD55A)
)

fun resolveSkyPhaseGlows(phase: com.example.domain.model.SolarSkyPhase, isDark: Boolean): Pair<Color, Color> =
    when (phase) {
        com.example.domain.model.SolarSkyPhase.PRE_FAJR ->
            if (isDark) Color(0x33475B9E) to Color(0x2A233063) else Color(0x70D4DCF7) to Color(0x60E7E2F8)
        com.example.domain.model.SolarSkyPhase.DAWN ->
            if (isDark) Color(0x38C76D7E) to Color(0x2E5D4777) else Color(0x7FFAD7CC) to Color(0x70FBEAD3)
        com.example.domain.model.SolarSkyPhase.MORNING ->
            if (isDark) Color(0x2A3A7D8C) to Color(0x26D9A54A) else Color(0x78D8EFF7) to Color(0x88FFF0C9)
        com.example.domain.model.SolarSkyPhase.SOLAR_NOON ->
            if (isDark) Color(0x2EFFC83D) to Color(0x243D6A8A) else Color(0x8CFFE9A8) to Color(0x9CE7F3FF)
        com.example.domain.model.SolarSkyPhase.ASR_GOLDEN ->
            if (isDark) Color(0x38D98B32) to Color(0x2C784718) else Color(0x8CFFD79C) to Color(0x7FFFEECA)
        com.example.domain.model.SolarSkyPhase.MAGHRIB_DUSK ->
            if (isDark) Color(0x3DD45E4C) to Color(0x30583A75) else Color(0x80F8C4B4) to Color(0x78E5CCF0)
        com.example.domain.model.SolarSkyPhase.NIGHT ->
            if (isDark) Color(0x2E2E4A80) to Color(0x2C182647) else Color(0x66D9E2F5) to Color(0x66EDE7F8)
    }

fun resolveAppColors(
    isDark: Boolean,
    isAmoled: Boolean,
    accentPreset: AccentPreset = AccentPreset.GOLD,
    highContrast: Boolean = false,
    warmNightTint: Boolean = false,
    dynamicAccent: Pair<Color, Color>? = null,
    glassDepth: GlassDepthPreset = GlassDepthPreset.BALANCED,
    skyPhase: com.example.domain.model.SolarSkyPhase? = null
): AppColors {
    val base = when {
        isDark && isAmoled -> AmoledAppColors
        isDark -> DarkAppColors
        else -> LightAppColors
    }
    val resolvedAccent = dynamicAccent?.first ?: if (isDark) accentPreset.darkAccent else accentPreset.lightAccent
    val resolvedOnAccent = dynamicAccent?.second ?: if (isDark) accentPreset.darkOnAccent else accentPreset.lightOnAccent
    val resolvedAccentInk = if (dynamicAccent != null) {
        dynamicAccent.first
    } else if (isDark) {
        accentPreset.darkAccentInk
    } else {
        accentPreset.lightAccentInk
    }
    val glowAlphaMult = if (isAmoled || highContrast) 0f else 1f
    val withContrast = if (!highContrast) {
        base
    } else if (isDark) {
        base.copy(
            glowA = Color.Transparent,
            glowB = Color.Transparent,
            glassSurface = if (isAmoled) Color(0xFF14141A) else Color(0xFA1B1B22),
            glassSurfaceStrong = if (isAmoled) Color(0xFF1D1D26) else Color(0xFF262630),
            glassBorder = Color(0x66FFFFFF),
            glassHighlight = Color(0x66FFFFFF),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFE3DEC9)
        )
    } else {
        base.copy(
            background = Color(0xFFFDFCF9),
            glowA = Color.Transparent,
            glowB = Color.Transparent,
            glassSurface = Color(0xFAFFFFFF),
            glassSurfaceStrong = Color(0xFFFFFFFF),
            glassBorder = Color(0x6B17140A),
            glassHighlight = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF0A0803),
            textSecondary = Color(0xFF2F2A1C)
        )
    }
    val withWarmNight = if (!warmNightTint) {
        withContrast
    } else if (isDark) {
        withContrast.copy(
            background = if (isAmoled) Color(0xFF000000) else Color(0xFF120E09),
            glowA = if (isAmoled || highContrast) Color.Transparent else Color(0x30FF9E44),
            glowB = if (isAmoled || highContrast) Color.Transparent else Color(0x2E784308),
            glassSurface = if (isAmoled) Color(0xFF120E09) else Color(0xB31F1810),
            glassSurfaceStrong = if (isAmoled) Color(0xFF1C160E) else Color(0xE8281E14),
            glassBorder = Color(0x45FFD39B),
            glassHighlight = Color(0x40FFD39B),
            textPrimary = Color(0xFFFFEBD0),
            textSecondary = Color(0xFFD6B995)
        )
    } else {
        withContrast.copy(
            background = Color(0xFFF6EFE0),
            glassSurface = Color(0xC7FFF7E6),
            glassSurfaceStrong = Color(0xF2FFFDF7),
            glassHighlight = Color(0xEAFFFDF8),
            textPrimary = Color(0xFF221808),
            textSecondary = Color(0xFF634E31)
        )
    }
    val withDepth = if (highContrast) {
        withWarmNight
    } else {
        withWarmNight.copy(
            glassSurface = withWarmNight.glassSurface.copy(
                alpha = (withWarmNight.glassSurface.alpha + glassDepth.surfaceOpacityBoost).coerceIn(0.45f, 0.98f)
            ),
            glassSurfaceStrong = withWarmNight.glassSurfaceStrong.copy(
                alpha = (withWarmNight.glassSurfaceStrong.alpha + glassDepth.surfaceOpacityBoost * 0.6f).coerceIn(0.70f, 0.99f)
            ),
            glassBorder = withWarmNight.glassBorder.copy(
                alpha = (withWarmNight.glassBorder.alpha * glassDepth.rimBoost).coerceIn(0.10f, 0.65f)
            ),
            glassHighlight = withWarmNight.glassHighlight.copy(
                alpha = (withWarmNight.glassHighlight.alpha * glassDepth.rimBoost).coerceIn(0.16f, 0.96f)
            )
        )
    }
    val phaseGlows = if (skyPhase != null && !warmNightTint && glowAlphaMult > 0f) {
        resolveSkyPhaseGlows(skyPhase, isDark)
    } else {
        withDepth.glowA to withDepth.glowB
    }
    val accentTintSoft = resolvedAccent.copy(alpha = if (highContrast) 0.24f else if (isDark) 0.20f else 0.18f)
    val updatedGlowA = if (glowAlphaMult == 0f) Color.Transparent else phaseGlows.first
    val updatedGlowB = if (glowAlphaMult == 0f) Color.Transparent else phaseGlows.second
    return withDepth.copy(
        glowA = updatedGlowA,
        glowB = updatedGlowB,
        accent = resolvedAccent,
        accentSoft = accentTintSoft,
        onAccent = resolvedOnAccent,
        accentInk = resolvedAccentInk
    )
}

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

/** Cross-fades every token when the theme changes (about 300 ms). */
@Composable
fun animateAppColors(target: AppColors, durationMillis: Int): AppColors {
    @Composable
    fun c(color: Color) = animateColorAsState(color, tween(durationMillis), label = "themeColor").value
    return AppColors(
        isDark = target.isDark,
        background = c(target.background),
        glowA = c(target.glowA),
        glowB = c(target.glowB),
        glassSurface = c(target.glassSurface),
        glassSurfaceStrong = c(target.glassSurfaceStrong),
        glassBorder = c(target.glassBorder),
        accent = c(target.accent),
        accentSoft = c(target.accentSoft),
        onAccent = c(target.onAccent),
        textPrimary = c(target.textPrimary),
        textSecondary = c(target.textSecondary),
        success = c(target.success),
        warning = c(target.warning),
        error = c(target.error),
        glassHighlight = c(target.glassHighlight),
        accentInk = c(target.accentInk)
    )
}
