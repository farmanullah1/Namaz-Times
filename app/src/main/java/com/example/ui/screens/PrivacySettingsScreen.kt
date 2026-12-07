package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.findFragmentActivity
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassBackground
import com.example.core.design.GlassSwitchRow
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.PrimaryButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.data.cloud.CloudAuthState
import com.example.navigation.LocalContentPadding
import com.example.privacy.AppLockAvailability
import com.example.privacy.AppLockManager
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

@Composable
fun PrivacySettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onOpenBackup: () -> Unit,
    onBack: () -> Unit
) {
    PrivacySettingsContent(
        state = state,
        onSetPrivacyOptions = { appLock, flagSecure, redact ->
            viewModel.setPrivacyOptions(appLock, flagSecure, redact)
        },
        onDeleteLocalData = { onDone -> viewModel.deleteAllLocalData(onDone) },
        onDeleteCloudData = { onDone -> viewModel.deleteAllCloudData(onDone) },
        onOpenBackup = onOpenBackup,
        onBack = onBack
    )
}

@Composable
fun PrivacySettingsContent(
    state: AppUiState,
    onSetPrivacyOptions: (appLockEnabled: Boolean, flagSecureEnabled: Boolean, redactNotificationDetails: Boolean) -> Unit,
    onDeleteLocalData: (() -> Unit) -> Unit,
    onDeleteCloudData: (() -> Unit) -> Unit,
    onOpenBackup: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val settings = state.settings
    val isSignedIn = state.cloudAuthState is CloudAuthState.SignedIn
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteLocalDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteCloudDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_privacy_title),
            subtitle = stringResource(R.string.screen_privacy_subtitle),
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.testTag("privacy_settings_list"),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            localError?.let { err ->
                item {
                    ErrorBanner(
                        title = "App Lock",
                        message = err,
                        onDismiss = { localError = null }
                    )
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.privacy_lock_section),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        GlassSwitchRow(
                            title = stringResource(R.string.privacy_app_lock_title),
                            subtitle = "Locks Namaz Times with your fingerprint, face, or device screen lock when opening or returning from the background.",
                            checked = settings.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    when (AppLockManager.checkAvailability(context)) {
                                        AppLockAvailability.AVAILABLE -> {
                                            localError = null
                                            onSetPrivacyOptions(true, settings.flagSecureEnabled, settings.redactNotificationDetails)
                                        }
                                        AppLockAvailability.NOT_ENROLLED -> {
                                            localError = "Set up a device PIN, pattern, or biometric in Android Settings before enabling App Lock."
                                        }
                                        AppLockAvailability.UNAVAILABLE -> {
                                            localError = "Device authentication is not available on this device."
                                        }
                                    }
                                } else {
                                    val activity = context.findFragmentActivity()
                                    if (activity != null && AppLockManager.checkAvailability(context) == AppLockAvailability.AVAILABLE) {
                                        AppLockManager.authenticate(
                                            activity = activity,
                                            title = "Disable App Lock",
                                            subtitle = "Confirm your device lock to turn off App Lock",
                                            onSuccess = {
                                                localError = null
                                                onSetPrivacyOptions(false, settings.flagSecureEnabled, settings.redactNotificationDetails)
                                            },
                                            onError = { err -> localError = err }
                                        )
                                    } else {
                                        localError = null
                                        onSetPrivacyOptions(false, settings.flagSecureEnabled, settings.redactNotificationDetails)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("privacy_app_lock_switch")
                        )
                        GlassSwitchRow(
                            title = stringResource(R.string.privacy_flag_secure_title),
                            subtitle = "Applies Android FLAG_SECURE so sensitive journals, Zakat balances, and notes stay hidden in Recents.",
                            checked = settings.flagSecureEnabled,
                            onCheckedChange = { flagSecure ->
                                onSetPrivacyOptions(settings.appLockEnabled, flagSecure, settings.redactNotificationDetails)
                            },
                            modifier = Modifier.testTag("privacy_flag_secure_switch")
                        )
                        GlassSwitchRow(
                            title = stringResource(R.string.privacy_redact_title),
                            subtitle = "Uses generic copy (\"Namaz Times · Reminder scheduled\"), marks notifications private, and pauses spoken announcements.",
                            checked = settings.redactNotificationDetails,
                            onCheckedChange = { redact ->
                                onSetPrivacyOptions(settings.appLockEnabled, settings.flagSecureEnabled, redact)
                            },
                            modifier = Modifier.testTag("privacy_redact_notifications_switch")
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.privacy_data_lives_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "All prayer schedules, logged prayers, Qada counts, Quran sessions, Zakat snapshots, personal Duas, and rolling auto-backups stay inside private app storage on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Text(
                            text = "Namaz Times contains zero analytics SDKs, zero ads, and never tracks or uploads your location history. Cloud sync runs only if you explicitly sign in with Google.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
            }

            item {
                FrostedCard(modifier = Modifier.testTag("privacy_erase_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.privacy_delete_separate_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Local device storage and optional Google Cloud backup are isolated. Erasing one never touches the other.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        OutlinedButton(
                            onClick = { showDeleteLocalDialog = true },
                            enabled = !state.busy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("privacy_delete_local_button")
                        ) {
                            Text(stringResource(R.string.privacy_delete_local_btn))
                        }
                        OutlinedButton(
                            onClick = { showDeleteCloudDialog = true },
                            enabled = isSignedIn && !state.cloudSyncBusy && !state.busy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("privacy_delete_cloud_button")
                        ) {
                            Text(
                                if (isSignedIn) stringResource(R.string.privacy_delete_cloud_btn)
                                else "${stringResource(R.string.privacy_delete_cloud_btn)} (sign in first)"
                            )
                        }
                    }
                }
            }

            item {
                InfoBanner(
                    "Need a portable copy before resetting? Export an encrypted or plain JSON backup in Backup & restore."
                )
            }
        }
    }

    if (showDeleteLocalDialog) {
        GlassAlertDialog(
            onDismissRequest = { if (!state.busy) showDeleteLocalDialog = false },
            title = {
                Text(
                    "Delete all local data?",
                    color = c.textPrimary,
                    modifier = Modifier.testTag("confirm_delete_local_dialog")
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "This permanently removes saved places, mosques, timetables, prayer logs, Qada records, Quran sessions, Zakat snapshots, local auto-backups, safety backups, and app settings from this device, and cancels scheduled prayer alarms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Text(
                        "Your Google Cloud backup (if you use Cloud Sync) will NOT be deleted.",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textPrimary
                    )
                    SecondaryButton(
                        text = "Export backup first",
                        onClick = {
                            showDeleteLocalDialog = false
                            onOpenBackup()
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.busy,
                    onClick = {
                        showDeleteLocalDialog = false
                        onDeleteLocalData {}
                    },
                    modifier = Modifier.testTag("confirm_delete_local_button")
                ) {
                    Text("Delete local data", color = c.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.busy,
                    onClick = { showDeleteLocalDialog = false }
                ) {
                    Text(stringResource(R.string.common_cancel), color = c.textSecondary)
                }
            }
        )
    }

    if (showDeleteCloudDialog) {
        GlassAlertDialog(
            onDismissRequest = { if (!state.cloudSyncBusy) showDeleteCloudDialog = false },
            title = {
                Text(
                    "Delete Google Cloud backup?",
                    color = c.textPrimary,
                    modifier = Modifier.testTag("confirm_delete_cloud_dialog")
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "This deletes all synced records stored under your signed-in Google account in Firestore. All data currently saved on this device will stay untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.cloudSyncBusy,
                    onClick = {
                        showDeleteCloudDialog = false
                        onDeleteCloudData {}
                    },
                    modifier = Modifier.testTag("confirm_delete_cloud_button")
                ) {
                    Text("Delete cloud data", color = c.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.cloudSyncBusy,
                    onClick = { showDeleteCloudDialog = false }
                ) {
                    Text(stringResource(R.string.common_cancel), color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
fun AppLockGateOverlay(
    availability: AppLockAvailability,
    errorMessage: String?,
    onUnlockClick: () -> Unit,
    onDisableMissingLock: () -> Unit
) {
    val c = LocalAppColors.current
    GlassBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(AppLayout.ScreenMargin)
                .testTag("app_lock_overlay"),
            contentAlignment = Alignment.Center
        ) {
            FrostedCard(modifier = Modifier.widthIn(max = 420.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "App locked",
                        tint = c.accentInk,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = stringResource(R.string.privacy_app_locked_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = if (availability == AppLockAvailability.AVAILABLE) {
                            "Unlock with your fingerprint, face, or device screen lock to view your schedules and journals."
                        } else {
                            "Your device screen lock was removed or is unavailable. Disable App Lock to continue."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    errorMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.error,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (availability == AppLockAvailability.AVAILABLE) {
                        PrimaryButton(
                            text = stringResource(R.string.privacy_unlock_btn),
                            onClick = onUnlockClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_lock_unlock_button")
                        )
                    } else {
                        SecondaryButton(
                            text = "Disable App Lock & open",
                            onClick = onDisableMissingLock,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_lock_disable_missing_button")
                        )
                    }
                }
            }
        }
    }
}
