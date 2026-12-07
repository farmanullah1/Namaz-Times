package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryButton
import com.example.core.design.SecondaryButton
import com.example.core.design.findActivity
import com.example.data.cloud.CloudAuthState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun CloudSyncCard(
    authState: CloudAuthState,
    lastCloudSyncMillis: Long?,
    busy: Boolean,
    statusMessage: String?,
    syncFailed: Boolean = false,
    pendingDeletesCount: Int = 0,
    customAudioNeedsReplacement: Boolean = false,
    onSignIn: (Context) -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    var showPolicyDetails by rememberSaveable { mutableStateOf(false) }
    val syncFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault()) }
    val formattedLastSync = remember(lastCloudSyncMillis) {
        lastCloudSyncMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(syncFormatter)
        }
    }

    FrostedCard(modifier = Modifier.testTag("cloud_sync_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.cloud_sync_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Pill(
                    text = when {
                        busy -> "Syncing..."
                        syncFailed -> "Sync issue"
                        authState is CloudAuthState.SignedIn -> "Connected"
                        else -> "Local only"
                    },
                    color = when {
                        syncFailed -> c.error
                        authState is CloudAuthState.SignedIn -> c.success
                        else -> c.textSecondary
                    },
                    background = c.glassSurfaceStrong
                )
            }
            Text(
                text = "Everything works completely offline without an account. Sign in with Google only if you want multi-device cloud backup & sync across devices.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            when (authState) {
                is CloudAuthState.SignedOut -> {
                    if (pendingDeletesCount > 0) {
                        LabeledValue("Pending offline deletes", "$pendingDeletesCount queued for next sync")
                    }
                    PrimaryButton(
                        text = if (busy) "Signing in..." else stringResource(R.string.cloud_sync_sign_in),
                        enabled = !busy,
                        onClick = { onSignIn(context.findActivity() ?: context) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cloud_sign_in_button")
                    )
                }
                is CloudAuthState.SignedIn -> {
                    LabeledValue("Account", authState.email.ifBlank { authState.displayName })
                    LabeledValue("Last cloud sync", formattedLastSync ?: "Not synced yet")
                    if (pendingDeletesCount > 0) {
                        LabeledValue("Pending deletions", "$pendingDeletesCount queued to sync")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrimaryButton(
                            text = when {
                                busy -> "Syncing..."
                                syncFailed -> "Retry sync"
                                else -> stringResource(R.string.cloud_sync_now)
                            },
                            enabled = !busy,
                            onClick = onSyncNow,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cloud_sync_now_button")
                        )
                        SecondaryButton(
                            text = stringResource(R.string.cloud_sync_sign_out),
                            enabled = !busy,
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(0.7f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cloud_sign_out_button")
                        )
                    }
                }
            }
            if (customAudioNeedsReplacement) {
                Text(
                    text = "A synced reminder uses Custom Audio, whose sound file is device-local. Choose a local audio file on this device under Notification Settings or Mosque Reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.warning
                )
            }
            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (syncFailed) c.error else c.accentInk,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            TextButton(
                onClick = { showPolicyDetails = !showPolicyDetails },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cloud_sync_policy_toggle")
            ) {
                Text(
                    text = if (showPolicyDetails) "Hide sync policy" else "What syncs vs stays local",
                    color = c.accentInk
                )
            }
            if (showPolicyDetails) {
                Text(
                    text = "Synced when signed in: core prayer/theme/Hijri/Zakat settings, saved places, mosques, schedules, single-date overrides, reminder toggles & offsets, prayer history, Qada records, Quran sessions, bookmarks/notes, Du'a journal, Zakat snapshots, and deletion tombstones.\n" +
                        "Stays on this device only: custom audio file URIs, GPS location history/diagnostics, alarm schedule cache, DND state, daily Tasbih/Adhkar/Asma/Jumu'ah/fasting logs, glass visual presets, and local JSON backup files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        }
    }
}

internal enum class EncryptedBackupMode {
    ENCRYPT_EXPORT,
    DECRYPT_IMPORT
}

@Composable
internal fun BackupPassphraseDialog(
    mode: EncryptedBackupMode,
    errorText: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val c = LocalAppColors.current
    var passphrase by rememberSaveable { mutableStateOf("") }
    var confirmPassphrase by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val displayError = errorText ?: localError

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (mode == EncryptedBackupMode.ENCRYPT_EXPORT) {
                    "Encrypt backup with passphrase"
                } else {
                    "Unlock encrypted backup"
                },
                color = c.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (mode == EncryptedBackupMode.ENCRYPT_EXPORT) {
                        "Uses AES-256-GCM encryption on this device. Remember this passphrase — lost passphrases cannot be recovered."
                    } else {
                        "Enter the passphrase used when this encrypted backup was created."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                GlassOutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it; localError = null },
                    label = { Text("Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_passphrase_input")
                )
                if (mode == EncryptedBackupMode.ENCRYPT_EXPORT) {
                    GlassOutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = { confirmPassphrase = it; localError = null },
                        label = { Text("Confirm passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_passphrase_confirm_input")
                    )
                }
                displayError?.let {
                    ErrorBanner(
                        title = "Passphrase issue",
                        message = it,
                        onDismiss = { localError = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = passphrase
                    if (mode == EncryptedBackupMode.ENCRYPT_EXPORT) {
                        if (trimmed.length < 6) {
                            localError = "Use at least 6 characters for the passphrase."
                            return@TextButton
                        }
                        if (trimmed != confirmPassphrase) {
                            localError = "Passphrases do not match."
                            return@TextButton
                        }
                    } else if (trimmed.isEmpty()) {
                        localError = "Enter your backup passphrase."
                        return@TextButton
                    }
                    onConfirm(trimmed)
                },
                modifier = Modifier.testTag("backup_passphrase_submit_button")
            ) {
                Text(
                    text = if (mode == EncryptedBackupMode.ENCRYPT_EXPORT) "Continue" else "Unlock",
                    color = c.accentInk
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.textSecondary)
            }
        }
    )
}
