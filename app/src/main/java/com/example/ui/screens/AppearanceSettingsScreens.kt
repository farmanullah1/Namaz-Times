package com.example.ui.screens

import android.app.TimePickerDialog
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AccentPreset
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AnimationSetting
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassDepthPreset
import com.example.core.design.GlassSwitchRow
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.TextScalePreset
import com.example.core.design.ThemeMode
import com.example.core.time.formatClock
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

@Composable
fun AppearanceScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val use24Hour = LocalUse24HourClock.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val currentTheme = ThemeMode.fromPref(state.settings.themeMode)
    val currentAnim = state.settings.animationSetting
    val currentAccent = state.settings.accentPreset
    val currentTextScale = state.settings.textScalePreset
    val startMin = state.settings.scheduledDarkStartMinutes
    val endMin = state.settings.scheduledDarkEndMinutes

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Appearance, text & themes",
            subtitle = "Day/night modes, clock format, accent color & readability",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Live preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accent
                            )
                            Pill(
                                text = "${currentTheme.label} · ${currentTextScale.label} · ${if (use24Hour) "24h" else "12h"}",
                                color = c.accent,
                                background = c.accentSoft
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Fajr · الفجر",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Mosque timetable sample",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    formatClock(5, 18, use24Hour),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary
                                )
                                Pill(
                                    text = "Iqamah ${formatClock(5, 45, use24Hour)}",
                                    color = c.onAccent,
                                    background = c.accent
                                )
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = currentTheme == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setThemeMode(mode.prefValue) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                        .testTag("theme_option_${mode.prefValue}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            currentTheme.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        AnimatedVisibility(visible = currentTheme == ThemeMode.SCHEDULED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, c.glassBorder),
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                viewModel.setScheduledDarkHours(h * 60 + m, endMin)
                                            },
                                            startMin / 60,
                                            startMin % 60,
                                            use24Hour
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("scheduled_dark_start_button")
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text("Dark starts", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                        Text(
                                            formatClock(startMin / 60, startMin % 60, use24Hour),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.accent
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, c.glassBorder),
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                viewModel.setScheduledDarkHours(startMin, h * 60 + m)
                                            },
                                            endMin / 60,
                                            endMin % 60,
                                            use24Hour
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("scheduled_dark_end_button")
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text("Dark ends", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                        Text(
                                            formatClock(endMin / 60, endMin % 60, use24Hour),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Accent color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = currentAccent == preset && !state.settings.dynamicColorEnabled
                                val swatchColor = if (c.isDark) preset.darkAccent else preset.lightAccent
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) swatchColor else c.glassBorder),
                                    onClick = {
                                        if (state.settings.dynamicColorEnabled) viewModel.setDynamicColor(false)
                                        viewModel.setAccentPreset(preset)
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                        .testTag("accent_swatch_${preset.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                        Text(
                                            text = preset.label.substringAfter(' '),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) swatchColor else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val dynamicSelected = state.settings.dynamicColorEnabled
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (dynamicSelected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (dynamicSelected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setDynamicColor(true) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 108.dp, minHeight = 48.dp)
                                        .testTag("accent_swatch_wallpaper")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(c.accent)
                                        )
                                        Text(
                                            text = "Wallpaper",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (dynamicSelected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (state.settings.dynamicColorEnabled) {
                            Text(
                                "Material You wallpaper accent is active. Tapping a curated preset switches back cleanly.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Glass depth", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassDepthPreset.entries.forEach { depth ->
                                val selected = state.settings.glassDepthPreset == depth
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setGlassDepthPreset(depth) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("glass_depth_${depth.key}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            depth.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            state.settings.glassDepthPreset.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Text size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextScalePreset.entries.forEach { scale ->
                                val selected = currentTextScale == scale
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setTextScalePreset(scale) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("text_scale_${scale.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            scale.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            currentTextScale.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GlassSwitchRow(
                            title = "24-hour clock",
                            subtitle = "Show prayer times across the app, home widgets, notifications, and shared schedules in 24-hour format.",
                            checked = state.settings.use24HourClock,
                            onCheckedChange = { viewModel.setUse24HourClock(it) },
                            modifier = Modifier.testTag("toggle_24h_clock")
                        )
                        GlassSwitchRow(
                            title = "Color-blind safe shape markers",
                            subtitle = "Adds distinct icons and geometric markers alongside colors on heatmaps, charts, Quran pace, and Hijri calendars.",
                            checked = state.settings.colorBlindSafeMarkers,
                            onCheckedChange = { viewModel.setColorBlindSafeMarkers(it) },
                            modifier = Modifier.testTag("toggle_color_blind_safe")
                        )
                        GlassSwitchRow(
                            title = "Compact prayer cards",
                            subtitle = "Tighter single-glance rows on Today so all five prayers fit cleanly together.",
                            checked = state.settings.compactPrayerRows,
                            onCheckedChange = { viewModel.setCompactPrayerRows(it) },
                            modifier = Modifier.testTag("toggle_compact_rows")
                        )
                        GlassSwitchRow(
                            title = "Sky-phase ambient gradient",
                            subtitle = "Shifts the backdrop tint gently with Fajr dawn, Dhuhr daylight, Maghrib dusk, and night.",
                            checked = state.settings.skyPhaseBackdropEnabled,
                            onCheckedChange = { viewModel.setSkyPhaseBackdropEnabled(it) },
                            modifier = Modifier.testTag("toggle_sky_phase")
                        )
                        GlassSwitchRow(
                            title = "Islamic geometric header accents",
                            subtitle = "Adds subtle 8-point star filigree ornaments behind screen headers.",
                            checked = state.settings.geometricAccentsEnabled,
                            onCheckedChange = { viewModel.setGeometricAccentsEnabled(it) },
                            modifier = Modifier.testTag("toggle_geometric_accents")
                        )
                        GlassSwitchRow(
                            title = "Warm night tint after Isha",
                            subtitle = "Softens glass surfaces with a warmer low-blue-light tone after Isha until Fajr.",
                            checked = state.settings.warmNightTintEnabled,
                            onCheckedChange = { viewModel.setWarmNightTint(it) },
                            modifier = Modifier.testTag("toggle_warm_night")
                        )
                        GlassSwitchRow(
                            title = "Celestial glass backdrop",
                            subtitle = "Shows subtle orbital arcs and drifting stars behind cards. Turn off for clean flat frost.",
                            checked = state.settings.celestialBackdropEnabled,
                            onCheckedChange = { viewModel.setCelestialBackdrop(it) },
                            modifier = Modifier.testTag("toggle_celestial_backdrop")
                        )
                        GlassSwitchRow(
                            title = "High-contrast sunlight glass",
                            subtitle = "Boosts card opacity, crisp borders, and text contrast for bright outdoor glare.",
                            checked = state.settings.highContrastGlass,
                            onCheckedChange = { viewModel.setHighContrastGlass(it) }
                        )
                        GlassSwitchRow(
                            title = "Haptics",
                            subtitle = "Subtle tactile confirmation when logging a prayer, tapping Tasbih, adding a Ruku, or aligning Qibla.",
                            checked = state.settings.hapticsEnabled,
                            onCheckedChange = { viewModel.setHapticsEnabled(it) }
                        )
                        GlassSwitchRow(
                            title = "Material You dynamic accent",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Optional. Uses your Android wallpaper palette instead of curated presets."
                            } else {
                                "Available on Android 12 and newer."
                            },
                            checked = state.settings.dynamicColorEnabled,
                            onCheckedChange = { viewModel.setDynamicColor(it) },
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Motion & animations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        AnimationSetting.entries.forEach { setting ->
                            val selected = currentAnim == setting
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(role = Role.RadioButton) { viewModel.setAnimationSetting(setting) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { viewModel.setAnimationSetting(setting) },
                                    colors = RadioButtonDefaults.colors(selectedColor = c.accent)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        setting.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        setting.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
