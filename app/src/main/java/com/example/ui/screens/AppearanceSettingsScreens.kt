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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.core.design.findActivity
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
            title = stringResource(R.string.screen_appearance_title),
            subtitle = stringResource(R.string.screen_appearance_subtitle),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Live preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accentInk,
                                modifier = Modifier.weight(1f)
                            )
                            Pill(
                                text = "${currentTheme.label} · ${currentTextScale.label} · ${if (use24Hour) "24h" else "12h"}",
                                color = c.accentInk,
                                background = c.accentSoft
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                                            color = if (selected) c.accentInk else c.textPrimary,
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
                                        runCatching {
                                            TimePickerDialog(
                                                context.findActivity() ?: context,
                                                { _, h, m ->
                                                    viewModel.setScheduledDarkHours(h * 60 + m, endMin)
                                                },
                                                startMin / 60,
                                                startMin % 60,
                                                use24Hour
                                            ).show()
                                        }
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
                                            color = c.accentInk
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, c.glassBorder),
                                    onClick = {
                                        runCatching {
                                            TimePickerDialog(
                                                context.findActivity() ?: context,
                                                { _, h, m ->
                                                    viewModel.setScheduledDarkHours(startMin, h * 60 + m)
                                                },
                                                endMin / 60,
                                                endMin % 60,
                                                use24Hour
                                            ).show()
                                        }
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
                                            color = c.accentInk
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
                                            color = if (selected) c.accentInk else c.textPrimary,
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
                                            color = if (dynamicSelected) c.accentInk else c.textPrimary,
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
                                            color = if (selected) c.accentInk else c.textPrimary,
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
                                            color = if (selected) c.accentInk else c.textPrimary,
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
                AppearancePreferencesTogglesCard(
                    settings = state.settings,
                    viewModel = viewModel
                )
            }

            item {
                AppearanceMotionCard(
                    currentAnim = currentAnim,
                    onSelect = { viewModel.setAnimationSetting(it) }
                )
            }
        }
    }
}

