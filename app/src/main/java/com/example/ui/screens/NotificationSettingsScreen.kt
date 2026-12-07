package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassSwitchRow
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.core.design.launchSafely
import com.example.domain.model.PrayerName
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
    val context = LocalContext.current
    val settings = state.settings
    val activeMosque = state.today?.mosque
    var silenceMinutes by rememberSaveable(settings.prayerSilenceMinutes) { mutableStateOf(settings.prayerSilenceMinutes.toString()) }
    var silenceError by rememberSaveable { mutableStateOf<String?>(null) }
    var snoozeMinutes by rememberSaveable(settings.snoozeMinutes) { mutableStateOf(settings.snoozeMinutes.toString()) }
    var snoozeError by rememberSaveable { mutableStateOf<String?>(null) }
    var showCustomSoundError by rememberSaveable { mutableStateOf<String?>(null) }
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
            title = stringResource(R.string.screen_notifications_title),
            subtitle = stringResource(R.string.screen_notifications_subtitle),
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
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Pill(if (state.notificationsAllowed) "Notifications allowed" else "Blocked by Android")
                            Pill(if (state.adhanChannelEnabled) "Prayer channel on" else "Prayer channel off")
                        }
                        SecondaryButton("Open app notification settings", onClick = permissions.openAppNotificationSettings)
                    }
                }
            }

            item {
                ReminderSoundSectionCard(
                    settings = settings,
                    isAudioPreviewPlaying = state.isAudioPreviewPlaying,
                    audioPreviewLabel = state.audioPreviewLabel,
                    customSoundError = showCustomSoundError,
                    onSelectMode = { mode ->
                        if (mode == ReminderSoundMode.CUSTOM_AUDIO) {
                            audioLauncher.launchSafely(arrayOf("audio/*"))
                                .onFailure { showCustomSoundError = "No audio file picker is available on this device." }
                        } else {
                            viewModel.setReminderSound(mode, settings.customAdhanUri)
                        }
                    },
                    onChooseCustomAudio = {
                        audioLauncher.launchSafely(arrayOf("audio/*"))
                            .onFailure { showCustomSoundError = "No audio file picker is available on this device." }
                    },
                    onDismissCustomSoundError = { showCustomSoundError = null },
                    onTestSound = { viewModel.testReminderSound() },
                    onSetSpokenAnnouncements = { viewModel.setSpokenAnnouncements(it) },
                    onSetFridayReminders = { viewModel.setFridayReminders(it) },
                    onSetFridayModeHighlight = { viewModel.setFridayModeHighlight(it) }
                )
            }

            item {
                QuickSettingsTileActionCard(
                    selectedAction = settings.quickSettingsTileAction,
                    onSelectAction = { viewModel.setQuickSettingsTileAction(it) }
                )
            }

            item {
                AlarmReliabilityAndSilenceCards(
                    exactAlarmAvailable = state.exactAlarmAvailable,
                    batteryOptimizationIgnored = state.batteryOptimizationIgnored,
                    prayerSilenceEnabled = settings.prayerSilenceEnabled,
                    silenceMinutesText = silenceMinutes,
                    silenceError = silenceError,
                    hasDndPolicyAccess = state.dndPolicyAccessGranted,
                    dndSilenceActive = settings.previousDndFilter != null && settings.dndRestoreAtMillis != null,
                    dndRestoreAtMillis = settings.dndRestoreAtMillis,
                    onOpenExactAlarmSettings = permissions.openExactAlarmSettings,
                    onOpenBatterySettings = permissions.openBatterySettings,
                    onOpenDndSettings = permissions.openDndSettings,
                    onToggleSilence = { enabled, mins -> viewModel.setPrayerSilence(enabled, mins) },
                    onSilenceTextChange = {
                        silenceMinutes = it
                        silenceError = null
                    },
                    onSaveSilenceMinutes = { parsed ->
                        if (parsed == null || parsed !in 1..60) {
                            silenceError = "Enter a duration between 1 and 60 minutes."
                        } else {
                            silenceError = null
                            viewModel.setPrayerSilence(settings.prayerSilenceEnabled, parsed)
                        }
                    },
                    onDismissSilenceError = { silenceError = null },
                    onRestoreSilenceNow = { viewModel.restoreSilenceNow() }
                )
            }

            item {
                SnoozeDurationCard(
                    currentSnoozeMinutes = settings.snoozeMinutes,
                    snoozeMinutesText = snoozeMinutes,
                    snoozeError = snoozeError,
                    onSelectPreset = { mins ->
                        snoozeMinutes = mins.toString()
                        snoozeError = null
                        viewModel.setSnoozeMinutes(mins)
                    },
                    onSnoozeTextChange = {
                        snoozeMinutes = it
                        snoozeError = null
                    },
                    onSaveCustomSnooze = { parsed ->
                        if (parsed == null || parsed !in 1..60) {
                            snoozeError = "Enter a snooze duration between 1 and 60 minutes."
                        } else {
                            snoozeError = null
                            viewModel.setSnoozeMinutes(parsed)
                        }
                    },
                    onDismissError = { snoozeError = null }
                )
            }

            item {
                DevotionalNotificationCards(
                    settings = settings,
                    onSetTahajjud = { enabled, mins -> viewModel.setTahajjudReminder(enabled, mins) },
                    onSetAdhkar = { mEn, mMin, eEn, eMin ->
                        viewModel.setAdhkarReminders(mEn, mMin, eEn, eMin)
                    },
                    onSetFasting = { enabled, mins -> viewModel.setFastingReminders(enabled, mins) }
                )
            }

            item { SectionTitle("Per-prayer reminders") }
            item {
                PerPrayerRemindersCard(
                    activeMosque = activeMosque,
                    preferences = preferences,
                    onApplyAllPreAdhan = { minutes ->
                        preferences = preferences.map { it.copy(preAdhanMinutes = minutes) }
                    },
                    onUpdatePreference = { prayer, transform ->
                        preferences = preferences.map { if (it.prayer == prayer) transform(it) else it }
                    },
                    onSave = { viewModel.saveReminderPreferences(preferences) }
                )
            }

            item {
                SecondaryButton("Rebuild all reminders", onClick = { viewModel.rebuildReminders() })
            }
        }
    }
}
