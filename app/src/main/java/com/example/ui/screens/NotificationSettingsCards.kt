package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.NumberEntryField
import com.example.core.design.SecondaryButton
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SettingSwitchRow
import com.example.domain.model.AppSettings
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.ReminderSoundMode

@Composable
internal fun ReminderSoundSectionCard(
    settings: AppSettings,
    isAudioPreviewPlaying: Boolean,
    audioPreviewLabel: String?,
    customSoundError: String?,
    onSelectMode: (ReminderSoundMode) -> Unit,
    onChooseCustomAudio: () -> Unit,
    onDismissCustomSoundError: () -> Unit,
    onTestSound: () -> Unit,
    onSetSpokenAnnouncements: (Boolean) -> Unit,
    onSetFridayReminders: (Boolean) -> Unit,
    onSetFridayModeHighlight: (Boolean) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.notif_sound_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderSoundMode.entries.forEach { mode ->
                    GlassFilterChip(
                        label = mode.title,
                        selected = settings.reminderSoundMode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }
            if (settings.reminderSoundMode == ReminderSoundMode.CUSTOM_AUDIO) {
                Text(
                    if (settings.customAdhanUri == null) {
                        "No audio file selected yet."
                    } else {
                        "Custom Adhan file selected and linked directly from your device."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
                TextButton(
                    onClick = onChooseCustomAudio,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Choose audio file", color = c.accentInk) }
            }
            customSoundError?.let {
                ErrorBanner(
                    title = "Audio access issue",
                    message = it,
                    onDismiss = onDismissCustomSoundError
                )
            }
            GlassCard(strong = true, contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isAudioPreviewPlaying) "Playing preview" else "Adhan & tone preview",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isAudioPreviewPlaying) c.accentInk else c.textPrimary
                        )
                        Text(
                            text = if (isAudioPreviewPlaying) {
                                audioPreviewLabel ?: settings.reminderSoundMode.title
                            } else {
                                "Mode: ${settings.reminderSoundMode.title}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                    SecondaryGlassButton(
                        text = if (isAudioPreviewPlaying) "Stop" else "Play",
                        onClick = onTestSound,
                        modifier = Modifier.testTag("audio_preview_button")
                    )
                }
            }
            SettingSwitchRow(
                title = stringResource(R.string.notif_spoken_title),
                subtitle = "Android can speak the prayer name over alerts when Text-to-Speech is available.",
                checked = settings.spokenAnnouncementEnabled,
                onCheckedChange = onSetSpokenAnnouncements
            )
            SettingSwitchRow(
                title = stringResource(R.string.notif_friday_title),
                subtitle = "Includes Khutbah and Jumuah reminders whenever entered in the timetable.",
                checked = settings.fridayRemindersEnabled,
                onCheckedChange = onSetFridayReminders
            )
            SettingSwitchRow(
                title = stringResource(R.string.notif_friday_highlight_title),
                subtitle = "Highlights Dhuhr as Jumu'ah on Fridays and displays the Friday sunnah checklist on Today.",
                checked = settings.fridayModeHighlightEnabled,
                onCheckedChange = onSetFridayModeHighlight
            )
        }
    }
}

@Composable
internal fun QuickSettingsTileActionCard(
    selectedAction: QuickSettingsTileAction,
    onSelectAction: (QuickSettingsTileAction) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard(modifier = Modifier.testTag("qs_tile_action_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Quick Settings Tile Tap Action",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Choose what tapping the Namaz Times Quick Settings tile in Android's shade does.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            QuickSettingsTileAction.entries.forEach { action ->
                val selected = selectedAction == action
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                    onClick = { onSelectAction(action) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("qs_tile_option_${action.key}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectAction(action) },
                            colors = RadioButtonDefaults.colors(selectedColor = c.accent)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) c.accentInk else c.textPrimary
                            )
                            Text(
                                text = action.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SnoozeDurationCard(
    currentSnoozeMinutes: Int,
    snoozeMinutesText: String,
    snoozeError: String?,
    onSelectPreset: (Int) -> Unit,
    onSnoozeTextChange: (String) -> Unit,
    onSaveCustomSnooze: (Int?) -> Unit,
    onDismissError: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard(modifier = Modifier.testTag("snooze_duration_card")) {
        val parsedSnooze = snoozeMinutesText.toIntOrNull()
        val snoozeInvalid = parsedSnooze == null || parsedSnooze !in 1..60
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.snooze_duration_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Choose how long the notification Snooze button postpones an Adhan or Iqamah alert (currently $currentSnoozeMinutes min).",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 10, 15, 20, 30).forEach { mins ->
                    GlassFilterChip(
                        label = "${mins}m",
                        selected = currentSnoozeMinutes == mins,
                        onClick = { onSelectPreset(mins) },
                        modifier = Modifier.testTag("snooze_chip_${mins}")
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberEntryField(
                    label = "Custom snooze (min)",
                    value = snoozeMinutesText,
                    onValueChange = { raw ->
                        onSnoozeTextChange(raw.filter { ch -> ch.isDigit() }.take(2))
                    },
                    isError = snoozeInvalid,
                    supportingText = if (snoozeInvalid) "Enter 1–60 min" else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("snooze_minutes_input")
                )
                SecondaryButton(
                    text = "Save snooze",
                    onClick = { onSaveCustomSnooze(parsedSnooze) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("snooze_save_button")
                )
            }
            snoozeError?.let {
                ErrorBanner(
                    title = "Invalid snooze duration",
                    message = it,
                    onDismiss = onDismissError
                )
            }
        }
    }
}

@Composable
internal fun DevotionalNotificationCards(
    settings: AppSettings,
    onSetTahajjud: (Boolean, Int) -> Unit,
    onSetAdhkar: (Boolean, Int, Boolean, Int) -> Unit,
    onSetFasting: (Boolean, Int) -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FrostedCard(modifier = Modifier.testTag("tahajjud_settings_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Last-Third-of-Night (Tahajjud)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                SettingSwitchRow(
                    title = "Tahajjud wake reminder",
                    subtitle = "Schedules a quiet reminder during the last third of the night or at your chosen lead time before Fajr.",
                    checked = settings.tahajjudReminderEnabled,
                    onCheckedChange = { enabled -> onSetTahajjud(enabled, settings.tahajjudMinutesBeforeFajr) }
                )
                Text("Reminder timing", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                val tahajjudOptions = listOf(
                    0 to "At last third",
                    30 to "30m before Fajr",
                    45 to "45m before Fajr",
                    60 to "60m before Fajr"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tahajjudOptions.forEach { (mins, label) ->
                        GlassFilterChip(
                            label = label,
                            selected = settings.tahajjudMinutesBeforeFajr == mins,
                            onClick = { onSetTahajjud(true, mins) }
                        )
                    }
                }
            }
        }

        FrostedCard(modifier = Modifier.testTag("adhkar_reminders_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Morning & Evening Adhkar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                SettingSwitchRow(
                    title = "Morning Adhkar reminder",
                    subtitle = "Nudges you ${settings.morningAdhkarMinutesAfterFajr} min after Fajr.",
                    checked = settings.morningAdhkarReminderEnabled,
                    onCheckedChange = { enabled ->
                        onSetAdhkar(
                            enabled,
                            settings.morningAdhkarMinutesAfterFajr,
                            settings.eveningAdhkarReminderEnabled,
                            settings.eveningAdhkarMinutesAfterAsr
                        )
                    }
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10, 20, 30, 45).forEach { mins ->
                        GlassFilterChip(
                            label = "+${mins}m Fajr",
                            selected = settings.morningAdhkarMinutesAfterFajr == mins,
                            onClick = {
                                onSetAdhkar(
                                    true,
                                    mins,
                                    settings.eveningAdhkarReminderEnabled,
                                    settings.eveningAdhkarMinutesAfterAsr
                                )
                            }
                        )
                    }
                }
                SettingSwitchRow(
                    title = "Evening Adhkar reminder",
                    subtitle = "Nudges you ${settings.eveningAdhkarMinutesAfterAsr} min after Asr.",
                    checked = settings.eveningAdhkarReminderEnabled,
                    onCheckedChange = { enabled ->
                        onSetAdhkar(
                            settings.morningAdhkarReminderEnabled,
                            settings.morningAdhkarMinutesAfterFajr,
                            enabled,
                            settings.eveningAdhkarMinutesAfterAsr
                        )
                    }
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10, 15, 30, 45).forEach { mins ->
                        GlassFilterChip(
                            label = "+${mins}m Asr",
                            selected = settings.eveningAdhkarMinutesAfterAsr == mins,
                            onClick = {
                                onSetAdhkar(
                                    settings.morningAdhkarReminderEnabled,
                                    settings.morningAdhkarMinutesAfterFajr,
                                    true,
                                    mins
                                )
                            }
                        )
                    }
                }
            }
        }

        FrostedCard(modifier = Modifier.testTag("fasting_reminders_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Fasting · Suhoor & Iftar Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                SettingSwitchRow(
                    title = "Suhoor & Iftar fasting alerts",
                    subtitle = "Fires ${settings.suhoorMinutesBeforeFajr} min before Fajr and gently notifies at Maghrib for Iftar.",
                    checked = settings.fastingRemindersEnabled,
                    onCheckedChange = { enabled -> onSetFasting(enabled, settings.suhoorMinutesBeforeFajr) }
                )
                Text("Suhoor reminder lead time", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        GlassFilterChip(
                            label = "${mins}m before Fajr",
                            selected = settings.suhoorMinutesBeforeFajr == mins,
                            onClick = { onSetFasting(true, mins) }
                        )
                    }
                }
            }
        }
    }
}


