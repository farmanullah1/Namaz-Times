package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.NumberEntryField
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.domain.model.WallClock
import com.example.domain.model.plusMinutesSafe
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.validatePrayerEntries
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Composable
internal fun MosqueEditorDialogsHost(
    state: AppUiState,
    viewModel: AppViewModel,
    savedId: String?,
    schedules: List<MosqueSchedule>,
    selectedScheduleId: String?,
    draftKind: ScheduleKind,
    draftLabel: String,
    draftWeekday: Int?,
    draftFrom: String,
    draftUntil: String,
    entries: List<ScheduleEntry>,
    showCsvImportDialog: Boolean,
    showNewScheduleDialog: Boolean,
    showIqamahWarning: Boolean,
    deleteScheduleTarget: MosqueSchedule?,
    previewSchedule: MosqueSchedule?,
    showIqamahOffsetDialog: Boolean,
    showCopyFixedDialog: Boolean,
    onDismissCsvImport: () -> Unit,
    onDismissNewSchedule: () -> Unit,
    onCreateNewSchedule: (ScheduleKind) -> Unit,
    onDismissIqamahWarning: () -> Unit,
    onSelectScheduleId: (String) -> Unit,
    onDismissDeleteSchedule: () -> Unit,
    onDeletedCurrentSchedule: () -> Unit,
    onDismissPreviewSchedule: () -> Unit,
    onDismissIqamahOffset: () -> Unit,
    onDismissCopyFixed: () -> Unit,
    onUpdateEntries: (List<ScheduleEntry>) -> Unit
) {
    val c = LocalAppColors.current

    if (showCsvImportDialog && savedId != null) {
        val selectedSchedule = schedules.firstOrNull { it.id == selectedScheduleId }
            ?: schedules.firstOrNull { it.kind == ScheduleKind.FIXED }
        val existingEntries = selectedSchedule?.let { state.snapshot.entriesFor(it.id) }.orEmpty()
        val existingOverrides = state.snapshot.overrides.filter { it.mosqueId == savedId }
        MosqueCsvImportDialog(
            mosqueId = savedId,
            targetSchedule = selectedSchedule,
            existingEntries = existingEntries,
            existingOverrides = existingOverrides,
            onDismiss = onDismissCsvImport,
            onImport = { preview ->
                viewModel.importMosqueCsv(
                    mosqueId = savedId,
                    targetSchedule = selectedSchedule,
                    preview = preview,
                    confirmIqamahBeforeAdhan = true
                )
                onDismissCsvImport()
            }
        )
    }

    if (showNewScheduleDialog) {
        NewScheduleDialog(
            onDismiss = onDismissNewSchedule,
            onCreate = onCreateNewSchedule
        )
    }

    if (showIqamahWarning) {
        val warnings = validatePrayerEntries(entries, confirmIqamahBeforeAdhan = true).warnings
        GlassAlertDialog(
            onDismissRequest = onDismissIqamahWarning,
            title = { Text(stringResource(R.string.mosque_dialog_unusual_title), color = c.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = c.warning) }
                    Text(
                        "This is an explicit exception, not an automatic correction. If these times are intentional, save anyway.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDismissIqamahWarning()
                    val mosque = savedId?.let { state.snapshot.mosque(it) }
                    if (mosque != null) {
                        val scheduleId = selectedScheduleId ?: UUID.randomUUID().toString()
                        val schedule = MosqueSchedule(
                            id = scheduleId,
                            mosqueId = mosque.id,
                            kind = draftKind,
                            label = draftLabel.trim(),
                            weekday = if (draftKind == ScheduleKind.WEEKLY) draftWeekday else null,
                            effectiveFrom = draftFrom.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                            effectiveUntil = draftUntil.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                            revision = schedules.firstOrNull { it.id == scheduleId }?.revision ?: 0L,
                            createdAt = schedules.firstOrNull { it.id == scheduleId }?.createdAt ?: 0L,
                            updatedAt = System.currentTimeMillis()
                        )
                        viewModel.saveSchedule(
                            mosque.id,
                            schedule,
                            entries.map { it.copy(scheduleId = scheduleId) },
                            confirmIqamahBeforeAdhan = true
                        )
                        onSelectScheduleId(scheduleId)
                    }
                }) { Text("Save anyway", color = c.accentInk) }
            },
            dismissButton = { TextButton(onClick = onDismissIqamahWarning) { Text("Review", color = c.textSecondary) } }
        )
    }

    deleteScheduleTarget?.let { schedule ->
        GlassAlertDialog(
            onDismissRequest = onDismissDeleteSchedule,
            title = { Text(stringResource(R.string.mosque_dialog_delete_title), color = c.textPrimary) },
            text = { Text("The timetable entries are removed and the mosque's revision is bumped so stale alarms are cancelled.", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSchedule(schedule)
                    if (selectedScheduleId == schedule.id) onDeletedCurrentSchedule()
                    onDismissDeleteSchedule()
                }) { Text(stringResource(R.string.mosque_dialog_delete_btn), color = c.error) }
            },
            dismissButton = { TextButton(onClick = onDismissDeleteSchedule) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) } }
        )
    }

    previewSchedule?.let { schedule ->
        val mosque = savedId?.let { state.snapshot.mosque(it) }
        if (mosque != null) {
            val resolved = remember(schedule.id, mosque.timezoneId, state.snapshot.entries, state.snapshot.overrides) {
                val zone = runCatching { ZoneId.of(mosque.timezoneId) }.getOrNull() ?: ZoneId.systemDefault()
                MosqueScheduleResolver().resolve(
                    LocalDate.now(zone),
                    mosque,
                    state.snapshot.schedulesFor(mosque.id),
                    state.snapshot.entries,
                    state.snapshot.overrides
                )
            }
            GlassAlertDialog(
                onDismissRequest = onDismissPreviewSchedule,
                title = { Text("Today · ${schedule.label.ifBlank { schedule.kind.title }}", color = c.textPrimary) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PrayerName.obligatories.forEach { prayer ->
                            val slot = resolved.slots[prayer]
                            LabeledValue(
                                prayer.title,
                                "Adhan ${WallClock.format(slot?.adhan) ?: "Not entered"} · Iqamah ${WallClock.format(slot?.iqamah) ?: "Not entered"}"
                            )
                        }
                        Text(
                            "Saved timetable only. Unsaved edits are not shown.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                },
                confirmButton = { TextButton(onClick = onDismissPreviewSchedule) { Text(stringResource(R.string.mosque_dialog_close_btn), color = c.accentInk) } }
            )
        }
    }

    if (showIqamahOffsetDialog) {
        var offsetText by rememberSaveable { mutableStateOf("15") }
        val offsetParsed = offsetText.toIntOrNull()
        val offsetInvalid = offsetParsed == null || offsetParsed !in 1..180
        GlassAlertDialog(
            onDismissRequest = onDismissIqamahOffset,
            title = { Text(stringResource(R.string.mosque_dialog_offset_title), color = c.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Adds a fixed minute offset to each prayer that already has an entered Adhan. " +
                            "Blank Adhan fields are never modified.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 15, 20, 30).forEach { preset ->
                            GlassFilterChip(
                                label = "+$preset m",
                                selected = offsetText == preset.toString(),
                                onClick = { offsetText = preset.toString() }
                            )
                        }
                    }
                    NumberEntryField(
                        label = "Offset minutes",
                        value = offsetText,
                        onValueChange = { offsetText = it.filter { ch -> ch.isDigit() }.take(3) },
                        isError = offsetInvalid,
                        supportingText = if (offsetInvalid) "Enter 1–180 minutes" else null
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !offsetInvalid,
                    onClick = {
                        val minutes = offsetParsed?.coerceIn(1, 180) ?: return@TextButton
                        onUpdateEntries(
                            entries.map { entry ->
                                val parsedAdhan = WallClock.parse(entry.adhan)
                                if (parsedAdhan != null) {
                                    entry.copy(iqamah = WallClock.format(parsedAdhan.plusMinutesSafe(minutes)))
                                } else entry
                            }
                        )
                        onDismissIqamahOffset()
                    }
                ) { Text("Apply", color = c.accentInk) }
            },
            dismissButton = { TextButton(onClick = onDismissIqamahOffset) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) } }
        )
    }

    if (showCopyFixedDialog) {
        val fixedSchedule = schedules.firstOrNull { it.kind == ScheduleKind.FIXED }
        GlassAlertDialog(
            onDismissRequest = onDismissCopyFixed,
            title = { Text(stringResource(R.string.mosque_dialog_copy_fixed_title), color = c.textPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "This copies entered Adhan times from your Fixed timetable layer into the current draft so you only adjust exceptions. Missing fields remain empty.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (fixedSchedule != null) {
                        val fixedEntries = state.snapshot.entriesFor(fixedSchedule.id).associateBy { it.prayer }
                        onUpdateEntries(
                            PrayerName.obligatories.map { prayer ->
                                val existingEntry = entries.firstOrNull { it.prayer == prayer }
                                    ?: ScheduleEntry(scheduleId = selectedScheduleId.orEmpty(), prayer = prayer)
                                val fixedAdhan = fixedEntries[prayer]?.adhan
                                if (!fixedAdhan.isNullOrBlank()) existingEntry.copy(adhan = fixedAdhan) else existingEntry
                            }
                        )
                    }
                    onDismissCopyFixed()
                }) { Text("Copy Adhans", color = c.accentInk) }
            },
            dismissButton = { TextButton(onClick = onDismissCopyFixed) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) } }
        )
    }
}
