package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.NavigationRow
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.data.repository.BackupPreview
import com.example.data.repository.BackupRestoreOutcome
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun BackupScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit = {}
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRaw by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedRaw by remember { mutableStateOf<String?>(null) }
    var pendingEncryptPassphrase by remember { mutableStateOf<String?>(null) }
    var showEncryptPassphraseDialog by remember { mutableStateOf(false) }
    var decryptError by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var restoreOutcome by remember { mutableStateOf<BackupRestoreOutcome?>(null) }
    var localMessage by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var autoSnapshots by remember { mutableStateOf(viewModel.listAutoBackups()) }
    val settings = state.settings

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val passphrase = pendingEncryptPassphrase
        pendingEncryptPassphrase = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val content = if (!passphrase.isNullOrEmpty()) {
                    viewModel.exportEncryptedBackup(passphrase).getOrThrow()
                } else {
                    viewModel.exportBackup()
                }
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: error("Android did not provide write access to this location.")
                stream.bufferedWriter().use { it.write(content) }
            }.onSuccess {
                localError = null
                localMessage = if (!passphrase.isNullOrEmpty()) {
                    "Encrypted backup written to the selected file."
                } else {
                    "Backup written to the selected file."
                }
            }.onFailure { err ->
                localMessage = null
                val reason = err.message ?: "The backup file could not be written."
                localError = reason
                viewModel.reportError("Backup", reason)
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val csv = viewModel.exportTimetableCsv(days = 30)
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: error("Android did not provide write access to this location.")
                stream.bufferedWriter().use { it.write(csv) }
            }.onSuccess {
                localError = null
                localMessage = "30-day timetable CSV exported."
            }.onFailure { err ->
                localMessage = null
                val reason = err.message ?: "The CSV file could not be written."
                localError = reason
                viewModel.reportError("CSV Export", reason)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { raw ->
            if (raw.isNullOrBlank()) {
                localMessage = null
                localError = "The selected file was empty."
                viewModel.reportError("Backup", "The selected backup file was empty.")
            } else if (viewModel.isEncryptedBackup(raw)) {
                localError = null
                decryptError = null
                pendingEncryptedRaw = raw
            } else {
                localError = null
                pendingRaw = raw
                preview = viewModel.previewBackup(raw)
            }
        }.onFailure { err ->
            localMessage = null
            val reason = err.message ?: "The selected file could not be read."
            localError = reason
            viewModel.reportError("Backup", reason)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_backup_title),
            subtitle = stringResource(R.string.screen_backup_subtitle),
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
                CloudSyncCard(
                    authState = state.cloudAuthState,
                    lastCloudSyncMillis = settings.lastCloudSyncMillis,
                    busy = state.cloudSyncBusy,
                    statusMessage = state.lastCloudSyncStatus,
                    syncFailed = state.cloudSyncFailed,
                    pendingDeletesCount = state.pendingCloudDeletesCount,
                    customAudioNeedsReplacement = state.cloudCustomAudioNotice,
                    onSignIn = { actCtx -> viewModel.signInWithGoogle(actCtx) },
                    onSignOut = { viewModel.signOutGoogle() },
                    onSyncNow = { viewModel.syncCloudNow() }
                )
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.backup_export_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Saves your places, mosques, timetables, overrides, reminder preferences, prayer history, Qada entries, Zakat snapshots, Quran ledger, and display settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        SecondaryButton(
                            stringResource(R.string.backup_encrypted_export),
                            onClick = { showEncryptPassphraseDialog = true },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("export_encrypted_backup_button")
                        )
                        SecondaryButton(
                            stringResource(R.string.backup_export_plain_btn),
                            onClick = {
                                pendingEncryptPassphrase = null
                                exportLauncher.launch("namaz-times-backup.json")
                            },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("export_plain_backup_button")
                        )
                        SecondaryButton(
                            stringResource(R.string.backup_export_csv_btn),
                            onClick = { csvExportLauncher.launch("namaz-times-30-days.csv") },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("export_30day_csv_button")
                        )
                    }
                }
            }
            item {
                AutoBackupSectionCard(
                    autoBackupEnabled = settings.autoBackupEnabled,
                    autoBackupIntervalDays = settings.autoBackupIntervalDays,
                    lastAutoBackupError = settings.lastAutoBackupError,
                    autoSnapshots = autoSnapshots,
                    busy = state.busy,
                    onToggleAutoBackup = { enabled -> viewModel.setAutoBackupConfig(enabled, settings.autoBackupIntervalDays) },
                    onSelectInterval = { days -> viewModel.setAutoBackupConfig(true, days) },
                    onCreateSnapshotNow = { viewModel.createAutoBackupNow { autoSnapshots = viewModel.listAutoBackups() } },
                    onRestoreSnapshot = { fileName ->
                        val raw = viewModel.readAutoBackupSnapshot(fileName)
                        if (raw.isNullOrBlank()) localError = "Snapshot could not be read."
                        else {
                            pendingRaw = raw
                            preview = viewModel.previewBackup(raw)
                        }
                    },
                    onDeleteSnapshot = { fileName ->
                        viewModel.deleteAutoBackupSnapshot(fileName) { autoSnapshots = viewModel.listAutoBackups() }
                    }
                )
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.backup_restore_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Merge adds imported records beside your existing ones. Replace clears existing data first after creating an automatic local safety backup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        SecondaryButton(
                            stringResource(R.string.backup_restore_choose_btn),
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            enabled = !state.busy
                        )
                    }
                }
            }
            localError?.let { err -> item { ErrorBanner(title = "Backup error", message = err, onDismiss = { localError = null }) } }
            localMessage?.let { item { InfoBanner(it) } }
            item {
                FrostedCard {
                    NavigationRow(
                        title = stringResource(R.string.backup_privacy_row_title),
                        subtitle = "Manage biometric/screen lock, screenshot protection, or erase local/cloud data separately",
                        onClick = onOpenPrivacy
                    )
                }
            }
            item {
                InfoBanner("Backups are plain JSON stored strictly where you save them; Namaz Times never uploads your files.")
            }
        }
    }

    preview?.let { result ->
        BackupImportPreviewDialog(
            result = result,
            busy = state.busy,
            onDismiss = { preview = null; pendingRaw = null },
            onMerge = {
                val raw = pendingRaw ?: return@BackupImportPreviewDialog
                viewModel.importBackupWithOutcome(raw, replace = false) { imported ->
                    imported.fold(
                        onSuccess = { outcome ->
                            preview = null; pendingRaw = null; localError = null; restoreOutcome = outcome
                            localMessage = "Backup merged (${outcome.preview.totalRecords} records)."
                        },
                        onFailure = { err -> localMessage = null; localError = err.message ?: "Could not merge backup." }
                    )
                }
            },
            onReplace = {
                val raw = pendingRaw ?: return@BackupImportPreviewDialog
                viewModel.importBackupWithOutcome(raw, replace = true) { imported ->
                    imported.fold(
                        onSuccess = { outcome ->
                            preview = null; pendingRaw = null; localError = null; restoreOutcome = outcome
                            localMessage = "Backup replaced current records."
                        },
                        onFailure = { err -> localMessage = null; localError = err.message ?: "Could not replace records." }
                    )
                }
            }
        )
    }

    restoreOutcome?.let { outcome ->
        BackupRestoreOutcomeDialog(outcome = outcome, onDismiss = { restoreOutcome = null })
    }

    if (showEncryptPassphraseDialog) {
        BackupPassphraseDialog(
            mode = EncryptedBackupMode.ENCRYPT_EXPORT,
            errorText = null,
            onDismiss = { showEncryptPassphraseDialog = false },
            onConfirm = { passphrase ->
                showEncryptPassphraseDialog = false
                pendingEncryptPassphrase = passphrase
                exportLauncher.launch("namaz-times-backup.namaz.enc.json")
            }
        )
    }

    pendingEncryptedRaw?.let { encryptedRaw ->
        BackupPassphraseDialog(
            mode = EncryptedBackupMode.DECRYPT_IMPORT,
            errorText = decryptError,
            onDismiss = { pendingEncryptedRaw = null; decryptError = null },
            onConfirm = { passphrase ->
                viewModel.decryptBackup(encryptedRaw, passphrase).fold(
                    onSuccess = { plain ->
                        pendingEncryptedRaw = null; decryptError = null; pendingRaw = plain
                        preview = viewModel.previewBackup(plain)
                    },
                    onFailure = { err -> decryptError = err.message ?: "Incorrect passphrase or corrupted backup." }
                )
            }
        )
    }
}
