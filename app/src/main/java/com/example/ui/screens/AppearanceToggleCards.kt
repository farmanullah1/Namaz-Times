package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AnimationSetting
import com.example.core.design.FrostedCard
import com.example.core.design.GlassSwitchRow
import com.example.core.design.LocalAppColors
import com.example.domain.model.AppSettings
import com.example.ui.AppViewModel

@Composable
internal fun AppearancePreferencesTogglesCard(
    settings: AppSettings,
    viewModel: AppViewModel
) {
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GlassSwitchRow(
                title = "24-hour clock",
                subtitle = "Show prayer times across the app, home widgets, notifications, and shared schedules in 24-hour format.",
                checked = settings.use24HourClock,
                onCheckedChange = { viewModel.setUse24HourClock(it) },
                modifier = Modifier.testTag("toggle_24h_clock")
            )
            GlassSwitchRow(
                title = "Color-blind safe shape markers",
                subtitle = "Adds distinct icons and geometric markers alongside colors on heatmaps, charts, Quran pace, and Hijri calendars.",
                checked = settings.colorBlindSafeMarkers,
                onCheckedChange = { viewModel.setColorBlindSafeMarkers(it) },
                modifier = Modifier.testTag("toggle_color_blind_safe")
            )
            GlassSwitchRow(
                title = "Compact prayer cards",
                subtitle = "Tighter single-glance rows on Today so all five prayers fit cleanly together.",
                checked = settings.compactPrayerRows,
                onCheckedChange = { viewModel.setCompactPrayerRows(it) },
                modifier = Modifier.testTag("toggle_compact_rows")
            )
            GlassSwitchRow(
                title = "Sky-phase ambient gradient",
                subtitle = "Shifts the backdrop tint gently with Fajr dawn, Dhuhr daylight, Maghrib dusk, and night.",
                checked = settings.skyPhaseBackdropEnabled,
                onCheckedChange = { viewModel.setSkyPhaseBackdropEnabled(it) },
                modifier = Modifier.testTag("toggle_sky_phase")
            )
            GlassSwitchRow(
                title = "Islamic geometric header accents",
                subtitle = "Adds subtle 8-point star filigree ornaments behind screen headers.",
                checked = settings.geometricAccentsEnabled,
                onCheckedChange = { viewModel.setGeometricAccentsEnabled(it) },
                modifier = Modifier.testTag("toggle_geometric_accents")
            )
            GlassSwitchRow(
                title = "Warm night tint after Isha",
                subtitle = "Softens glass surfaces with a warmer low-blue-light tone after Isha until Fajr.",
                checked = settings.warmNightTintEnabled,
                onCheckedChange = { viewModel.setWarmNightTint(it) },
                modifier = Modifier.testTag("toggle_warm_night")
            )
            GlassSwitchRow(
                title = "Celestial glass backdrop",
                subtitle = "Shows subtle orbital arcs and drifting stars behind cards. Turn off for clean flat frost.",
                checked = settings.celestialBackdropEnabled,
                onCheckedChange = { viewModel.setCelestialBackdrop(it) },
                modifier = Modifier.testTag("toggle_celestial_backdrop")
            )
            GlassSwitchRow(
                title = "High-contrast sunlight glass",
                subtitle = "Boosts card opacity, crisp borders, and text contrast for bright outdoor glare.",
                checked = settings.highContrastGlass,
                onCheckedChange = { viewModel.setHighContrastGlass(it) }
            )
            GlassSwitchRow(
                title = "Haptics",
                subtitle = "Subtle tactile confirmation when logging a prayer, tapping Tasbih, adding a Ruku, or aligning Qibla.",
                checked = settings.hapticsEnabled,
                onCheckedChange = { viewModel.setHapticsEnabled(it) }
            )
            GlassSwitchRow(
                title = "Material You dynamic accent",
                subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    "Optional. Uses your Android wallpaper palette instead of curated presets."
                } else {
                    "Available on Android 12 and newer."
                },
                checked = settings.dynamicColorEnabled,
                onCheckedChange = { viewModel.setDynamicColor(it) },
                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            )
        }
    }
}

@Composable
internal fun AppearanceMotionCard(
    currentAnim: AnimationSetting,
    onSelect: (AnimationSetting) -> Unit
) {
    val c = LocalAppColors.current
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
                        .clickable(role = Role.RadioButton) { onSelect(setting) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelect(setting) },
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
