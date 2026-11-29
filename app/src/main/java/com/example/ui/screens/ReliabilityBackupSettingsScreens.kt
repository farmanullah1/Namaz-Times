package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.core.time.formatClock
import com.example.data.repository.BackupPreview
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReliabilityScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val settings = state.settings
    val lastRebuild = settings.lastSuccessfulRebuildMillis?.let { millis ->
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault()))
    }
    val zone = state.today?.zone ?: ZoneId.systemDefault()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Reminder reliability",
            subtitle = "What Android allows and what it does not",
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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Checklist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textPrimary)
                        ChecklistRow("Notifications allowed", state.notificationsAllowed)
                        ChecklistRow("Prayer channel enabled", state.adhanChannelEnabled)
                        ChecklistRow("Exact alarms allowed", state.exactAlarmAvailable)
                        ChecklistRow("Battery unrestricted", state.batteryOptimizationIgnored)
                        ChecklistRow("Background location allowed", state.backgroundLocationGranted)
                        ChecklistRow("Reminders need repair", !settings.remindersNeedRepair)
                        ChecklistRow("Boot receiver registered", true)
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Latest schedule check", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textPrimary)
                        LabeledValue("Result", if (settings.lastRebuildSucceeded) "Succeeded" else "Failed")
                        LabeledValue("Reason", settings.lastRebuildReason.ifBlank { "Not recorded" })
                        LabeledValue("When", lastRebuild ?: "Not yet")
                        LabeledValue("Schedule update #", "${state.today?.scheduleRevision ?: 0}")
                        LabeledValue("Active mosque", state.today?.mosque?.name ?: "Calculated fallback")
                        LabeledValue("Next prayer", state.today?.next?.prayer?.title ?: "None")
                        val next = state.today?.next
                        val use24Hour = LocalUse24HourClock.current
                        if (next != null) {
                            LabeledValue(
                                "Next instant",
                                formatClock(next.instant, zone, use24Hour)
                            )
                        }
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textPrimary)
                        SecondaryButton(
                            "Send 5-second test alert",
                            onClick = { viewModel.sendTestAlarm() },
                            modifier = Modifier.testTag("reliability_test_alarm_button")
                        )
                        SecondaryButton("Rebuild reminders now", onClick = { viewModel.rebuildReminders() })
                        SecondaryButton("Allow exact alarms", onClick = permissions.openExactAlarmSettings)
                        SecondaryButton("Battery optimisation settings", onClick = permissions.openBatterySettings)
                        SecondaryButton("App notification settings", onClick = permissions.openAppNotificationSettings)
                        SecondaryButton("Request background location", onClick = permissions.requestBackgroundLocation)
                    }
                }
            }
            item {
                val c = LocalAppColors.current
                val diagTimeFormat = remember { DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault()) }
                FrostedCard(modifier = Modifier.testTag("diagnostics_log_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Diagnostics & error log",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Check storage, schedule calculation, and alert health.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            Pill(
                                text = "${state.diagnosticEvents.count { it.isError }} errors",
                                color = if (state.diagnosticEvents.any { it.isError }) c.error else c.accent,
                                background = if (state.diagnosticEvents.any { it.isError }) c.error.copy(alpha = 0.14f) else c.accentSoft
                            )
                        }
                        state.activeErrorBanner?.let { activeErr ->
                            ErrorBanner(
                                title = activeErr.title,
                                message = activeErr.message,
                                actionLabel = activeErr.actionLabel,
                                onAction = if (activeErr.onRetry != null) {
                                    { viewModel.triggerErrorBannerRetry() }
                                } else null,
                                onDismiss = { viewModel.clearErrorBanner() }
                            )
                        }
                        SecondaryButton(
                            "Run self-check",
                            onClick = { viewModel.runDiagnosticsSelfCheck() },
                            modifier = Modifier.testTag("diagnostics_run_self_check")
                        )
                        if (state.diagnosticEvents.isEmpty()) {
                            Text(
                                "No errors or self-check events recorded in this session yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        } else {
                            state.diagnosticEvents.take(8).forEach { event ->
                                val stamp = Instant.ofEpochMilli(event.timestampMillis)
                                    .atZone(zone)
                                    .format(diagTimeFormat)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (event.isError) c.error.copy(alpha = 0.08f) else c.glassSurfaceStrong
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stamp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = c.textSecondary
                                    )
                                    Text(
                                        text = event.area,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (event.isError) c.error else c.accent
                                    )
                                    Text(
                                        text = event.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (event.isError) c.error else c.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                OemBatteryGuideCard(onOpenBatterySettings = permissions.openBatterySettings)
            }
            item {
                InfoBanner(
                    "If Android restricts background apps on your phone, allowing exact alarms and removing battery limits keeps prayer notifications arriving on time."
                )
            }
        }
    }
}

@Composable
private fun OemBatteryGuideCard(
    onOpenBatterySettings: () -> Unit
) {
    val c = LocalAppColors.current
    val manufacturer = remember { (Build.MANUFACTURER ?: "Android").trim() }
    val normalized = manufacturer.lowercase(Locale.US)
    val guideSteps = remember(normalized) {
        when {
            "samsung" in normalized -> listOf(
                "Open Settings → Apps → Namaz Times → Battery and choose Unrestricted.",
                "In Device Care → Battery → Background usage limits, add Namaz Times to Never sleeping apps."
            )
            "xiaomi" in normalized || "redmi" in normalized || "poco" in normalized -> listOf(
                "Enable Autostart for Namaz Times under Security → Permissions → Autostart.",
                "Set Battery saver to No restrictions in App Info → Battery saver."
            )
            "oneplus" in normalized || "oppo" in normalized || "realme" in normalized -> listOf(
                "App Info → Battery usage → Allow background activity and Allow auto launch.",
                "Lock Namaz Times in Recents if aggressive cleanup is enabled."
            )
            "vivo" in normalized || "iqoo" in normalized -> listOf(
                "Settings → Battery → Background power consumption management → Allow high background usage for Namaz Times."
            )
            "huawei" in normalized || "honor" in normalized -> listOf(
                "Settings → Battery → App launch → Disable Manage automatically for Namaz Times and enable all three manual toggles."
            )
            else -> listOf(
                "Open App Info → App battery usage → Choose Unrestricted so Doze never delays scheduled prayer alarms.",
                "Keep Alarms & reminders allowed on Android 12+ devices."
            )
        }
    }

    FrostedCard(modifier = Modifier.testTag("oem_battery_guide_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "OEM Battery Survival Guide",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Pill(manufacturer.ifBlank { "Android" }, color = c.accent, background = c.accentSoft)
            }
            guideSteps.forEachIndexed { idx, step ->
                Text(
                    "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            SecondaryButton(
                "Open battery optimization settings",
                onClick = onOpenBatterySettings
            )
        }
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LocalAppColors.current.textPrimary, modifier = Modifier.weight(1f))
        Pill(if (ok) "OK" else "Action needed")
    }
}

@Composable
fun BackupScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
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
    var localMessage by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var autoSnapshots by remember { mutableStateOf(viewModel.listAutoBackups()) }
    val settings = state.settings
    val snapDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault()) }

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
            title = "Backup & restore",
            subtitle = "Your data stays in a file you choose",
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
                    onSignIn = { actCtx -> viewModel.signInWithGoogle(actCtx) },
                    onSignOut = { viewModel.signOutGoogle() },
                    onSyncNow = { viewModel.syncCloudNow() }
                )
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Export", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Saves your places, mosques, timetables, overrides, reminder preferences, prayer history, Qada entries, Zakat snapshots, Quran ledger, and display settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        SecondaryButton(
                            "Export encrypted (.namaz.enc.json)",
                            onClick = { showEncryptPassphraseDialog = true },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("export_encrypted_backup_button")
                        )
                        SecondaryButton(
                            "Export plain JSON backup",
                            onClick = {
                                pendingEncryptPassphrase = null
                                exportLauncher.launch("namaz-times-backup.json")
                            },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("export_plain_backup_button")
                        )
                        SecondaryButton(
                            "Export 30-day timetable (CSV)",
                            onClick = { csvExportLauncher.launch("namaz-times-30-days.csv") },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("export_30day_csv_button")
                        )
                    }
                }
            }
            item {
                FrostedCard(modifier = Modifier.testTag("auto_backup_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Automatic local backups", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        SettingSwitchRow(
                            title = "Keep rolling snapshots",
                            subtitle = "Automatically retains up to 3 offline JSON snapshots in private storage.",
                            checked = settings.autoBackupEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setAutoBackupConfig(enabled, settings.autoBackupIntervalDays)
                            }
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to "Daily", 3 to "Every 3 days", 7 to "Weekly").forEach { (days, label) ->
                                GlassFilterChip(
                                    label = label,
                                    selected = settings.autoBackupIntervalDays == days,
                                    onClick = { viewModel.setAutoBackupConfig(true, days) }
                                )
                            }
                        }
                        SecondaryButton(
                            "Snapshot now",
                            onClick = {
                                viewModel.createAutoBackupNow {
                                    autoSnapshots = viewModel.listAutoBackups()
                                }
                            },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("auto_backup_snapshot_now_button")
                        )
                        if (autoSnapshots.isEmpty()) {
                            Text(
                                "No local snapshots saved yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        } else {
                            autoSnapshots.forEach { snap ->
                                val stamp = Instant.ofEpochMilli(snap.timestampMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(snapDateFmt)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.glassSurfaceStrong)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(stamp, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                        Text(
                                            "${snap.fileName} · ${(snap.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                    }
                                    TextButton(onClick = {
                                        val raw = viewModel.readAutoBackupSnapshot(snap.fileName)
                                        if (raw.isNullOrBlank()) {
                                            localError = "Snapshot could not be read."
                                        } else {
                                            pendingRaw = raw
                                            preview = viewModel.previewBackup(raw)
                                        }
                                    }) { Text("Restore", color = c.accent) }
                                    TextButton(onClick = {
                                        viewModel.deleteAutoBackupSnapshot(snap.fileName) {
                                            autoSnapshots = viewModel.listAutoBackups()
                                        }
                                    }) { Text("Delete", color = c.error) }
                                }
                            }
                        }
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Merge adds imported records beside your existing ones. Replace clears existing data first after creating an automatic local safety backup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        SecondaryButton(
                            "Choose a backup file",
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            enabled = !state.busy
                        )
                    }
                }
            }
            localError?.let { err ->
                item {
                    ErrorBanner(
                        title = "Backup error",
                        message = err,
                        onDismiss = { localError = null }
                    )
                }
            }
            localMessage?.let { item { InfoBanner(it) } }
            item {
                InfoBanner(
                    "Backups are plain JSON stored strictly where you save them; Namaz Times never uploads your files."
                )
            }
        }
    }

    preview?.let { result ->
        GlassAlertDialog(
            onDismissRequest = {
                if (!state.busy) {
                    preview = null
                    pendingRaw = null
                }
            },
            title = { Text(if (result.valid) "Import preview" else "This file cannot be imported", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (result.valid) {
                        LabeledValue("Places", "${result.places}")
                        LabeledValue("Mosques", "${result.mosques}")
                        LabeledValue("Timetables", "${result.schedules}")
                        LabeledValue("Timetable entries", "${result.entries}")
                        LabeledValue("Overrides", "${result.overrides}")
                        LabeledValue("Prayer history", "${result.history}")
                        LabeledValue("Qada records", "${result.qada}")
                        LabeledValue("Quran entries", "${result.quranSessions}")
                        LabeledValue("Zakat snapshots", "${result.zakatSnapshots}")
                        LabeledValue("Settings included", if (result.hasSettings) "Yes" else "No")
                        Text(
                            "Merge keeps existing records. Replace removes them after writing a safety backup.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    } else {
                        result.errors.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = c.textSecondary) }
                    }
                }
            },
            confirmButton = {
                if (result.valid) {
                    TextButton(
                        enabled = !state.busy,
                        onClick = {
                            val raw = pendingRaw ?: return@TextButton
                            viewModel.importBackup(raw, replace = false) { imported ->
                                if (imported.isSuccess) {
                                    preview = null
                                    pendingRaw = null
                                    localError = null
                                    localMessage = "Backup merged."
                                } else {
                                    localMessage = null
                                    localError = imported.exceptionOrNull()?.message ?: "Could not merge backup."
                                }
                            }
                        }
                    ) { Text("Merge", color = c.accent) }
                } else {
                    TextButton(onClick = { preview = null; pendingRaw = null }) { Text("Close", color = c.accent) }
                }
            },
            dismissButton = {
                if (result.valid) {
                    TextButton(
                        enabled = !state.busy,
                        onClick = {
                            val raw = pendingRaw ?: return@TextButton
                            viewModel.importBackup(raw, replace = true) { imported ->
                                if (imported.isSuccess) {
                                    preview = null
                                    pendingRaw = null
                                    localError = null
                                    localMessage = "Backup replaced current records."
                                } else {
                                    localMessage = null
                                    localError = imported.exceptionOrNull()?.message ?: "Could not replace records."
                                }
                            }
                        }
                    ) { Text("Replace", color = c.error) }
                } else {
                    TextButton(onClick = { preview = null; pendingRaw = null }) { Text("Close", color = c.textSecondary) }
                }
            }
        )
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
            onDismiss = {
                pendingEncryptedRaw = null
                decryptError = null
            },
            onConfirm = { passphrase ->
                viewModel.decryptBackup(encryptedRaw, passphrase).fold(
                    onSuccess = { plain ->
                        pendingEncryptedRaw = null
                        decryptError = null
                        pendingRaw = plain
                        preview = viewModel.previewBackup(plain)
                    },
                    onFailure = { err ->
                        decryptError = err.message ?: "Incorrect passphrase or corrupted backup."
                    }
                )
            }
        )
    }
}
