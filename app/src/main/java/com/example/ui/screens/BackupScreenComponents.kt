package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.data.repository.AutoBackupSnapshotMeta
import com.example.data.repository.BackupImportMode
import com.example.data.repository.BackupPreview
import com.example.data.repository.BackupRestoreOutcome
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun AutoBackupSectionCard(
    autoBackupEnabled: Boolean,
    autoBackupIntervalDays: Int,
    lastAutoBackupError: String,
    autoSnapshots: List<AutoBackupSnapshotMeta>,
    busy: Boolean,
    onToggleAutoBackup: (Boolean) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onCreateSnapshotNow: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onDeleteSnapshot: (String) -> Unit
) {
    val c = LocalAppColors.current
    val snapDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault()) }

    FrostedCard(modifier = Modifier.testTag("auto_backup_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Automatic local backups", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            SettingSwitchRow(
                title = "Keep rolling snapshots",
                subtitle = "Automatically retains up to 3 offline JSON snapshots in private storage.",
                checked = autoBackupEnabled,
                onCheckedChange = onToggleAutoBackup
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "Daily", 3 to "Every 3 days", 7 to "Weekly").forEach { (days, label) ->
                    GlassFilterChip(
                        label = label,
                        selected = autoBackupIntervalDays == days,
                        onClick = { onSelectInterval(days) }
                    )
                }
            }
            SecondaryButton(
                "Snapshot now",
                onClick = onCreateSnapshotNow,
                enabled = !busy,
                modifier = Modifier.testTag("auto_backup_snapshot_now_button")
            )
            if (lastAutoBackupError.isNotBlank()) {
                ErrorBanner(
                    title = "Last automatic backup failed",
                    message = lastAutoBackupError
                )
            }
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
                        TextButton(
                            onClick = { onRestoreSnapshot(snap.fileName) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Restore", color = c.accentInk) }
                        TextButton(
                            onClick = { onDeleteSnapshot(snap.fileName) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Delete", color = c.error) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackupImportPreviewDialog(
    result: BackupPreview,
    busy: Boolean,
    onDismiss: () -> Unit,
    onMerge: () -> Unit,
    onReplace: () -> Unit
) {
    val c = LocalAppColors.current
    GlassAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (result.valid) "Import preview" else "This file cannot be imported", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
                TextButton(enabled = !busy, onClick = onMerge) { Text("Merge", color = c.accentInk) }
            } else {
                TextButton(onClick = onDismiss) { Text("Close", color = c.accentInk) }
            }
        },
        dismissButton = {
            if (result.valid) {
                TextButton(enabled = !busy, onClick = onReplace) { Text("Replace", color = c.error) }
            } else {
                TextButton(onClick = onDismiss) { Text("Close", color = c.textSecondary) }
            }
        }
    )
}

@Composable
internal fun BackupRestoreOutcomeDialog(
    outcome: BackupRestoreOutcome,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (outcome.mode == BackupImportMode.REPLACE) "Restore completed (Replace)" else "Restore completed (Merge)",
                color = c.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (outcome.restoredCategories.isEmpty()) {
                    Text("No database records needed changes.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                } else {
                    outcome.restoredCategories.forEach { (category, count) ->
                        LabeledValue(category, "$count")
                    }
                }
                if (outcome.settingsApplied) LabeledValue("App settings", "Applied")
                outcome.skippedCategories.forEach { skipped ->
                    Text("• Skipped: $skipped", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
                outcome.safetyBackupPath?.let {
                    Text(
                        "A pre-restore safety snapshot was saved in private storage before replacing records.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = c.accentInk) } }
    )
}
