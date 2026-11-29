package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSwitch
import com.example.core.design.GlassSwitchRow
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.NumberEntryField
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.domain.model.PrayerName
import com.example.domain.model.QuickSettingsTileAction
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

@Composable
fun NotificationSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val settings = state.settings
    val activeMosque = state.today?.mosque
    var silenceMinutes by remember(settings.prayerSilenceMinutes) { mutableStateOf(settings.prayerSilenceMinutes.toString()) }
    var silenceError by remember { mutableStateOf<String?>(null) }
    var snoozeMinutes by remember(settings.snoozeMinutes) { mutableStateOf(settings.snoozeMinutes.toString()) }
    var snoozeError by remember { mutableStateOf<String?>(null) }
    var showCustomSoundError by remember { mutableStateOf<String?>(null) }
    var preferences by remember(activeMosque?.id, state.snapshot.reminderPreferences) {
        mutableStateOf(
            PrayerName.obligatories.map { prayer ->
                state.snapshot.reminderPreferences
                    .firstOrNull { it.mosqueId == activeMosque?.id && it.prayer == prayer }
                    ?: ReminderPreference(mosqueId = activeMosque?.id.orEmpty(), prayer = prayer)
            }
        )
    }

    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val persisted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrDefault(false)
        if (persisted) {
            viewModel.setReminderSound(ReminderSoundMode.CUSTOM_AUDIO, uri.toString())
            showCustomSoundError = null
        } else {
            showCustomSoundError = "Android did not grant persistent access to that audio file. Choose a local file again."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Notifications & Adhan",
            subtitle = "Reminders stay local to this device",
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingSwitchRow(
                            title = "Prayer reminders",
                            subtitle = "Adhan and Iqamah notifications for the selected mosque timetable.",
                            checked = settings.remindersEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setRemindersEnabled(enabled)
                                if (enabled) permissions.requestNotifications()
                            }
                        )
                        GlassSwitchRow(
                            title = "Ongoing next-prayer countdown",
                            subtitle = "Keeps a silent status-bar countdown timer to the next prayer time.",
                            checked = settings.ongoingCountdownEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setOngoingCountdownEnabled(enabled)
                                if (enabled) permissions.requestNotifications()
                            },
                            modifier = Modifier.testTag("toggle_ongoing_countdown")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill(if (state.notificationsAllowed) "Notifications allowed" else "Blocked by Android")
                            Spacer(Modifier.width(6.dp))
                            Pill(if (state.adhanChannelEnabled) "Prayer channel on" else "Prayer channel off")
                        }
                        SecondaryButton("Open app notification settings", onClick = permissions.openAppNotificationSettings)
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Reminder sound", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReminderSoundMode.entries.forEach { mode ->
                                GlassFilterChip(
                                    label = mode.title,
                                    selected = settings.reminderSoundMode == mode,
                                    onClick = {
                                        if (mode == ReminderSoundMode.CUSTOM_AUDIO) {
                                            audioLauncher.launch(arrayOf("audio/*"))
                                        } else {
                                            viewModel.setReminderSound(mode, settings.customAdhanUri)
                                        }
                                    }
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
                            TextButton(onClick = { audioLauncher.launch(arrayOf("audio/*")) }) { Text("Choose audio file", color = c.accent) }
                        }
                        showCustomSoundError?.let {
                            ErrorBanner(
                                title = "Audio access issue",
                                message = it,
                                onDismiss = { showCustomSoundError = null }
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
                                        text = if (state.isAudioPreviewPlaying) {
                                            "Playing preview"
                                        } else {
                                            "Adhan & tone preview"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (state.isAudioPreviewPlaying) c.accent else c.textPrimary
                                    )
                                    Text(
                                        text = if (state.isAudioPreviewPlaying) {
                                            state.audioPreviewLabel ?: settings.reminderSoundMode.title
                                        } else {
                                            "Mode: ${settings.reminderSoundMode.title}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                SecondaryGlassButton(
                                    text = if (state.isAudioPreviewPlaying) "Stop" else "Play",
                                    onClick = { viewModel.testReminderSound() },
                                    modifier = Modifier.testTag("audio_preview_button")
                                )
                            }
                        }
                        SettingSwitchRow(
                            title = "Spoken announcement",
                            subtitle = "Android can speak the prayer name over alerts when Text-to-Speech is available.",
                            checked = settings.spokenAnnouncementEnabled,
                            onCheckedChange = { viewModel.setSpokenAnnouncements(it) }
                        )
                        SettingSwitchRow(
                            title = "Friday reminders",
                            subtitle = "Includes Khutbah and Jumuah reminders whenever entered in the timetable.",
                            checked = settings.fridayRemindersEnabled,
                            onCheckedChange = { viewModel.setFridayReminders(it) }
                        )
                        SettingSwitchRow(
                            title = "Friday Jumu'ah mode highlights",
                            subtitle = "Highlights Dhuhr as Jumu'ah on Fridays and displays the Friday sunnah checklist on Today.",
                            checked = settings.fridayModeHighlightEnabled,
                            onCheckedChange = { viewModel.setFridayModeHighlight(it) }
                        )
                    }
                }
            }

            item {
                FrostedCard(modifier = Modifier.testTag("qs_tile_action_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Quick Settings Tile Tap Action",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            "Choose what tapping the Namaz Times Quick Settings tile in Android's shade does.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        QuickSettingsTileAction.entries.forEach { action ->
                            val selected = settings.quickSettingsTileAction == action
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                onClick = { viewModel.setQuickSettingsTileAction(action) },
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
                                        onClick = { viewModel.setQuickSettingsTileAction(action) },
                                        colors = RadioButtonDefaults.colors(selectedColor = c.accent)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = action.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) c.accent else c.textPrimary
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

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Alarm reliability", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        LabeledValue(
                            "Exact alarms",
                            if (state.exactAlarmAvailable) "Allowed" else "Restricted — alerts may arrive late"
                        )
                        LabeledValue(
                            "Battery optimization",
                            if (state.batteryOptimizationIgnored) "Unrestricted for Namaz Times" else "Android may delay background alerts"
                        )
                        WhyNeededCard(
                            title = "Why exact alarms and battery freedom matter",
                            explanation = "Without exact alarm permission or unrestricted battery, Android batches background work and Adhan alerts can arrive minutes late or be silenced while the screen is off."
                        )
                        SecondaryButton("Allow exact alarms", onClick = permissions.openExactAlarmSettings)
                        SecondaryButton("Battery optimisation settings", onClick = permissions.openBatterySettings)
                        InfoBanner(
                            "Some device makers add extra background limits. The Reliability screen reports everything Android lets the app check."
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Silence during prayer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        val parsedSilence = silenceMinutes.toIntOrNull()
                        val silenceInvalid = parsedSilence == null || parsedSilence !in 1..60
                        SettingSwitchRow(
                            title = "Silence for a short window",
                            subtitle = "Uses Do Not Disturb when access is granted, then restores your previous mode afterwards.",
                            checked = settings.prayerSilenceEnabled,
                            onCheckedChange = { enabled ->
                                val minutes = parsedSilence?.coerceIn(1, 60) ?: 10
                                viewModel.setPrayerSilence(enabled, minutes)
                            }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberEntryField(
                                label = "Minutes",
                                value = silenceMinutes,
                                onValueChange = {
                                    silenceMinutes = it.filter { char -> char.isDigit() }.take(2)
                                    silenceError = null
                                },
                                isError = silenceInvalid,
                                supportingText = if (silenceInvalid) "Enter 1–60 min" else null,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton("Save minutes", onClick = {
                                if (parsedSilence == null || parsedSilence !in 1..60) {
                                    silenceError = "Enter a duration between 1 and 60 minutes."
                                    return@SecondaryButton
                                }
                                silenceError = null
                                viewModel.setPrayerSilence(settings.prayerSilenceEnabled, parsedSilence)
                            }, modifier = Modifier.weight(1f))
                        }
                        silenceError?.let {
                            ErrorBanner(
                                title = "Invalid duration",
                                message = it,
                                onDismiss = { silenceError = null }
                            )
                        }
                        WhyNeededCard(
                            title = "Why Do Not Disturb access is needed",
                            explanation = "Android only lets an app silence the ringer automatically if Do Not Disturb access is explicitly granted. The app records your previous mode and restores it after your chosen window."
                        )
                        SecondaryButton("Open Do Not Disturb access", onClick = permissions.openDndSettings)
                        SecondaryButton("Restore silence state now", onClick = { viewModel.restoreSilenceNow() })
                    }
                }
            }

            item {
                FrostedCard(modifier = Modifier.testTag("snooze_duration_card")) {
                    val parsedSnooze = snoozeMinutes.toIntOrNull()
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
                            text = "Choose how long the notification Snooze button postpones an Adhan or Iqamah alert (currently ${settings.snoozeMinutes} min).",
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
                                    selected = settings.snoozeMinutes == mins,
                                    onClick = {
                                        snoozeMinutes = mins.toString()
                                        snoozeError = null
                                        viewModel.setSnoozeMinutes(mins)
                                    },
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
                                value = snoozeMinutes,
                                onValueChange = {
                                    snoozeMinutes = it.filter { ch -> ch.isDigit() }.take(2)
                                    snoozeError = null
                                },
                                isError = snoozeInvalid,
                                supportingText = if (snoozeInvalid) "Enter 1–60 min" else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("snooze_minutes_input")
                            )
                            SecondaryButton(
                                text = "Save snooze",
                                onClick = {
                                    if (parsedSnooze == null || parsedSnooze !in 1..60) {
                                        snoozeError = "Enter a snooze duration between 1 and 60 minutes."
                                        return@SecondaryButton
                                    }
                                    snoozeError = null
                                    viewModel.setSnoozeMinutes(parsedSnooze)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("snooze_save_button")
                            )
                        }
                        snoozeError?.let {
                            ErrorBanner(
                                title = "Invalid snooze duration",
                                message = it,
                                onDismiss = { snoozeError = null }
                            )
                        }
                    }
                }
            }

            item {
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
                            onCheckedChange = { enabled ->
                                viewModel.setTahajjudReminder(enabled, settings.tahajjudMinutesBeforeFajr)
                            }
                        )
                        Text(
                            "Reminder timing",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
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
                                    onClick = { viewModel.setTahajjudReminder(true, mins) }
                                )
                            }
                        }
                    }
                }
            }

            item {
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
                                viewModel.setAdhkarReminders(
                                    morningEnabled = enabled,
                                    morningMinutesAfterFajr = settings.morningAdhkarMinutesAfterFajr,
                                    eveningEnabled = settings.eveningAdhkarReminderEnabled,
                                    eveningMinutesAfterAsr = settings.eveningAdhkarMinutesAfterAsr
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
                                        viewModel.setAdhkarReminders(
                                            morningEnabled = true,
                                            morningMinutesAfterFajr = mins,
                                            eveningEnabled = settings.eveningAdhkarReminderEnabled,
                                            eveningMinutesAfterAsr = settings.eveningAdhkarMinutesAfterAsr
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
                                viewModel.setAdhkarReminders(
                                    morningEnabled = settings.morningAdhkarReminderEnabled,
                                    morningMinutesAfterFajr = settings.morningAdhkarMinutesAfterFajr,
                                    eveningEnabled = enabled,
                                    eveningMinutesAfterAsr = settings.eveningAdhkarMinutesAfterAsr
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
                                        viewModel.setAdhkarReminders(
                                            morningEnabled = settings.morningAdhkarReminderEnabled,
                                            morningMinutesAfterFajr = settings.morningAdhkarMinutesAfterFajr,
                                            eveningEnabled = true,
                                            eveningMinutesAfterAsr = mins
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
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
                            onCheckedChange = { enabled ->
                                viewModel.setFastingReminders(enabled, settings.suhoorMinutesBeforeFajr)
                            }
                        )
                        Text(
                            "Suhoor reminder lead time",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 30, 45, 60).forEach { mins ->
                                GlassFilterChip(
                                    label = "${mins}m before Fajr",
                                    selected = settings.suhoorMinutesBeforeFajr == mins,
                                    onClick = { viewModel.setFastingReminders(true, mins) }
                                )
                            }
                        }
                    }
                }
            }

            item { SectionTitle("Per-prayer reminders") }
            item {
                FrostedCard {
                    if (activeMosque == null) {
                        Text(
                            "Select a mosque first to customize alerts prayer by prayer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                activeMosque.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                "Quick before-Adhan lead time (apply to all)",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textSecondary
                            )
                            val leadPresets: List<Pair<Int?, String>> = listOf(
                                null to "Off",
                                5 to "5m",
                                10 to "10m",
                                15 to "15m",
                                20 to "20m"
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                leadPresets.forEach { (minutes, label) ->
                                    val allMatch = preferences.isNotEmpty() && preferences.all { it.preAdhanMinutes == minutes }
                                    GlassChip(
                                        label = label,
                                        selected = allMatch,
                                        onClick = {
                                            preferences = preferences.map { it.copy(preAdhanMinutes = minutes) }
                                        }
                                    )
                                }
                            }
                            preferences.forEach { preference ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            preference.prayer.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.textPrimary
                                        )
                                        Text(
                                            preference.prayer.arabicTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                                            color = c.accent
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Adhan", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        GlassSwitch(
                                            checked = preference.adhanEnabled,
                                            onCheckedChange = { enabled ->
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(adhanEnabled = enabled) else it
                                                }
                                            }
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text("Iqamah", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        GlassSwitch(
                                            checked = preference.iqamahEnabled,
                                            onCheckedChange = { enabled ->
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(iqamahEnabled = enabled) else it
                                                }
                                            }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(null to "Off", 5 to "5m before", 10 to "10m before", 15 to "15m before").forEach { (mins, chipLabel) ->
                                            GlassChip(
                                                label = chipLabel,
                                                selected = preference.preAdhanMinutes == mins,
                                                onClick = {
                                                    preferences = preferences.map {
                                                        if (it.prayer == preference.prayer) it.copy(preAdhanMinutes = mins) else it
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GlassOutlinedTextField(
                                            value = preference.preAdhanMinutes?.toString() ?: "",
                                            onValueChange = { raw ->
                                                val value = raw.filter { char -> char.isDigit() }.take(3).toIntOrNull()
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(preAdhanMinutes = value) else it
                                                }
                                            },
                                            label = { Text("Before Adhan (min)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassOutlinedTextField(
                                            value = preference.preIqamahMinutes?.toString() ?: "",
                                            onValueChange = { raw ->
                                                val value = raw.filter { char -> char.isDigit() }.take(3).toIntOrNull()
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(preIqamahMinutes = value) else it
                                                }
                                            },
                                            label = { Text("Before Iqamah (min)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            SecondaryButton("Save per-prayer reminders", onClick = {
                                viewModel.saveReminderPreferences(preferences)
                            })
                        }
                    }
                }
            }

            item {
                SecondaryButton("Rebuild all reminders", onClick = { viewModel.rebuildReminders() })
            }
        }
    }
}
