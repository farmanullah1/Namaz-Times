package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.ErrorBanner
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.SecondaryButton
import com.example.core.design.launchSafely
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.prayer.CsvImportPreview
import com.example.prayer.MosqueCsvParser
import com.example.prayer.MosqueScheduleDiffCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
internal fun NewScheduleDialog(onDismiss: () -> Unit, onCreate: (ScheduleKind) -> Unit) {
    val c = LocalAppColors.current
    var kind by rememberSaveable { mutableStateOf(ScheduleKind.FIXED) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mosque_dialog_new_layer_title), color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScheduleKind.entries.forEach { option ->
                    GlassFilterChip(
                        label = option.title,
                        selected = kind == option,
                        onClick = { kind = option },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    when (kind) {
                        ScheduleKind.FIXED -> "One normal daily timetable. A mosque can have only one fixed layer."
                        ScheduleKind.WEEKLY -> "Different times for a chosen weekday, such as Friday."
                        ScheduleKind.DATE_RANGE -> "Seasonal times between two dates, such as Ramadan."
                        ScheduleKind.DATE_OVERRIDE -> "One specific date that beats every other layer."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(kind) }) { Text(stringResource(R.string.mosque_dialog_continue), color = c.accentInk) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) } }
    )
}

internal fun blankEntries(scheduleId: String): List<ScheduleEntry> =
    PrayerName.obligatories.map { ScheduleEntry(scheduleId = scheduleId, prayer = it) }

internal fun upsertEntry(entries: List<ScheduleEntry>, entry: ScheduleEntry): List<ScheduleEntry> {
    val others = entries.filter { it.prayer != entry.prayer }
    return (others + entry).sortedBy { it.prayer.ordinal }
}

internal fun dayName(isoDay: Int): String = when (isoDay) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    else -> "Sun"
}

@Composable
internal fun MosqueCsvImportDialog(
    mosqueId: String,
    targetSchedule: MosqueSchedule?,
    onDismiss: () -> Unit,
    onImport: (CsvImportPreview) -> Unit,
    existingEntries: List<ScheduleEntry> = emptyList(),
    existingOverrides: List<ManualOverride> = emptyList()
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rawText by rememberSaveable { mutableStateOf("") }
    var fileError by rememberSaveable { mutableStateOf<String?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
            }.onSuccess { content ->
                if (content.isNullOrBlank()) {
                    fileError = "The selected CSV file was empty."
                } else {
                    rawText = content
                    fileError = null
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                fileError = "Could not read the selected file."
            }
        }
    }

    val scheduleId = remember(targetSchedule?.id) { targetSchedule?.id ?: UUID.randomUUID().toString() }
    val preview = remember(rawText, mosqueId, scheduleId) {
        if (rawText.isBlank()) null
        else MosqueCsvParser.parse(rawText = rawText, mosqueId = mosqueId, scheduleId = scheduleId)
    }
    val diffReport = remember(preview, existingEntries, existingOverrides) {
        if (preview == null || preview.isEmpty) null
        else MosqueScheduleDiffCalculator.combine(
            entryReport = MosqueScheduleDiffCalculator.diffScheduleEntries(existingEntries, preview.entries),
            overrideReport = MosqueScheduleDiffCalculator.diffOverrides(existingOverrides, preview.overrides)
        )
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mosque_dialog_csv_title), color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Paste or pick a CSV/TSV spreadsheet. Supports daily rows (Prayer,Adhan,Iqamah) or dated rows (Date,Fajr,Dhuhr,Asr,Maghrib,Isha). Blank cells remain «Not entered».",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                SecondaryButton(
                    text = stringResource(R.string.mosque_dialog_csv_pick),
                    onClick = {
                        fileLauncher.launchSafely(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "text/tab-separated-values",
                                "text/plain"
                            )
                        ).onFailure {
                            fileError = "No file picker application is available on this device."
                        }
                    }
                )
                GlassOutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it; fileError = null },
                    label = { Text("CSV / TSV contents") },
                    placeholder = { Text("Prayer,Adhan,Iqamah\nFajr,05:15,05:45\n...") },
                    minLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csv_import_input")
                )
                fileError?.let { msg ->
                    ErrorBanner(
                        title = "File read error",
                        message = msg,
                        onDismiss = { fileError = null }
                    )
                }
                if (preview != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (preview.isEmpty) c.error.copy(alpha = 0.08f) else c.glassSurfaceStrong,
                        border = BorderStroke(1.dp, if (preview.isEmpty) c.error else c.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                preview.summary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (preview.isEmpty) c.error else c.textPrimary
                            )
                            preview.entries.filter { it.adhan != null || it.iqamah != null }.forEach { entry ->
                                Text(
                                    "${entry.prayer.title}: Adhan ${entry.adhan ?: "Not entered"} · Iqamah ${entry.iqamah ?: "Not entered"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                            }
                            preview.overrides.take(5).forEach { ov ->
                                Text(
                                    "${ov.date} · ${ov.prayer.title}: ${ov.adhan ?: "—"} / ${ov.iqamah ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                            }
                            if (preview.overrides.size > 5) {
                                Text(
                                    "+${preview.overrides.size - 5} more dated entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            preview.skippedLines.take(3).forEach { warn ->
                                Text(
                                    "• $warn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.warning
                                )
                            }
                        }
                    }
                    if (diffReport != null) {
                        MosqueDiffPreviewCard(
                            report = diffReport,
                            modifier = Modifier.testTag("csv_diff_preview")
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = preview != null && !preview.isEmpty,
                onClick = { if (preview != null && !preview.isEmpty) onImport(preview) },
                modifier = Modifier.testTag("csv_import_confirm_button")
            ) {
                Text(stringResource(R.string.mosque_dialog_csv_import), color = if (preview != null && !preview.isEmpty) c.accentInk else c.textSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) }
        }
    )
}
