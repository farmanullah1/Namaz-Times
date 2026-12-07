package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.TimeEntryField
import java.util.Locale
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import com.example.domain.model.WallClock
import com.example.prayer.MonthlyWorshipSummary
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun MonthlySummaryDialog(
    summary: MonthlyWorshipSummary,
    onExportCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${summary.monthLabel} Summary", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledValue("Prayers", "${summary.totalLoggedPrayers}")
                    LabeledValue("Overall", "${summary.overallPercent}%")
                    LabeledValue("5/5 days", "${summary.perfectFiveCount}")
                }
                if (summary.qadaLoggedInMonth > 0) {
                    LabeledValue("Qada logged", "${summary.qadaLoggedInMonth}")
                }
                summary.breakdown.forEach { row ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = c.glassSurfaceStrong,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    row.prayer.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "${row.loggedDays} of ${row.totalDays} days" +
                                        if (row.qadaCount > 0) " · ${row.qadaCount} Qada" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            Pill("${row.percent}%", color = c.accentInk, background = c.accentSoft)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onExportCsv) { Text("Export CSV", color = c.accentInk) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = c.textSecondary) }
        }
    )
}

@Composable
internal fun EditHistoryDialog(
    record: PrayerHistoryRecord,
    onDismiss: () -> Unit,
    onSave: (PrayerHistoryRecord) -> Unit
) {
    val c = LocalAppColors.current
    val zone = remember { ZoneId.systemDefault() }
    var timeText by rememberSaveable(record.id) {
        mutableStateOf(WallClock.format(record.completedAt.atZone(zone).toLocalTime()).orEmpty())
    }
    var context by rememberSaveable(record.id) { mutableStateOf(record.context) }
    var tags by rememberSaveable(record.id) { mutableStateOf(record.tags) }
    var note by rememberSaveable(record.id) { mutableStateOf(record.note) }
    var error by rememberSaveable(record.id) { mutableStateOf<String?>(null) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit prayer record", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "${record.prayer.title} · ${record.trackingDate}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                TimeEntryField(
                    label = "Completed at",
                    value = timeText,
                    onValueChange = {
                        timeText = it.orEmpty()
                        error = null
                    }
                )
                GlassOutlinedTextField(
                    value = context,
                    onValueChange = { context = it },
                    label = { Text("Context") },
                    placeholder = { Text("Mosque, home, travel…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags") },
                    placeholder = { Text("Comma-separated") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Prayer and date are locked here. Undo and log again if you need a different date.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
                error?.let {
                    ErrorBanner(
                        title = "Invalid completion time",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val time = WallClock.parse(timeText)
                if (time == null) {
                    error = "Enter the completion time as HH:mm."
                } else {
                    onSave(
                        record.copy(
                            completedAt = record.trackingDate.atTime(time).atZone(zone).toInstant(),
                            context = context.trim(),
                            tags = tags.trim(),
                            note = note.trim()
                        )
                    )
                }
            }) { Text("Save", color = c.accentInk) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

@Composable
internal fun BulkMarkPrayersDialog(
    anchorDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Set<PrayerName>, String, String) -> Unit
) {
    val c = LocalAppColors.current
    var dateText by rememberSaveable { mutableStateOf(anchorDate.toString()) }
    var selectedPrayerKeys by rememberSaveable {
        mutableStateOf(PrayerName.obligatories.joinToString(",") { it.name })
    }
    val selectedPrayers = remember(selectedPrayerKeys) {
        selectedPrayerKeys.split(',')
            .filter { it.isNotBlank() }
            .mapNotNull { name -> runCatching { PrayerName.valueOf(name) }.getOrNull() }
            .toSet()
    }
    var context by rememberSaveable { mutableStateOf("Mosque") }
    var note by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedDate = remember(dateText) { runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() }
    val dateInvalid = dateText.isNotBlank() && parsedDate == null
    val contexts = listOf("Mosque", "Congregation", "Home", "Alone")

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark prayers for a date", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassFilterChip(
                        label = "Today",
                        selected = dateText == anchorDate.toString(),
                        onClick = {
                            dateText = anchorDate.toString()
                            error = null
                        }
                    )
                    GlassFilterChip(
                        label = "Yesterday",
                        selected = dateText == anchorDate.minusDays(1).toString(),
                        onClick = {
                            dateText = anchorDate.minusDays(1).toString()
                            error = null
                        }
                    )
                }
                GlassOutlinedTextField(
                    value = dateText,
                    onValueChange = {
                        dateText = it
                        error = null
                    },
                    label = { Text("Date") },
                    placeholder = { Text("yyyy-MM-dd") },
                    isError = dateInvalid,
                    supportingText = if (dateInvalid) { { Text("Format must be yyyy-MM-dd") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_mark_date_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Prayers",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            selectedPrayerKeys = if (selectedPrayers.size == PrayerName.obligatories.size) {
                                ""
                            } else {
                                PrayerName.obligatories.joinToString(",") { it.name }
                            }
                            error = null
                        }
                    ) {
                        Text(
                            if (selectedPrayers.size == PrayerName.obligatories.size) "Clear all" else "Select all 5",
                            color = c.accentInk
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerName.obligatories.forEach { option ->
                        val isChecked = option in selectedPrayers
                        GlassFilterChip(
                            label = option.title,
                            selected = isChecked,
                            onClick = {
                                val next = if (isChecked) selectedPrayers - option else selectedPrayers + option
                                selectedPrayerKeys = next.joinToString(",") { it.name }
                                error = null
                            },
                            modifier = Modifier.testTag("bulk_mark_prayer_${option.name.lowercase(Locale.ROOT)}")
                        )
                    }
                }
                Text("Where / how did you pray?", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contexts.forEach { option ->
                        GlassFilterChip(
                            label = option,
                            selected = context == option,
                            onClick = { context = option }
                        )
                    }
                }
                GlassOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    ErrorBanner(
                        title = "Check selection",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val date = parsedDate
                    if (date == null) {
                        error = "Enter a valid date as yyyy-MM-dd."
                        return@TextButton
                    }
                    if (selectedPrayers.isEmpty()) {
                        error = "Select at least one prayer to mark."
                        return@TextButton
                    }
                    onSave(date, selectedPrayers, context, note.trim())
                },
                modifier = Modifier.testTag("bulk_mark_save_button")
            ) { Text("Mark ${selectedPrayers.size}", color = c.accentInk) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}

@Composable
internal fun QadaDialog(
    onDismiss: () -> Unit,
    onSave: (PrayerName, LocalDate, String) -> Unit
) {
    val c = LocalAppColors.current
    var prayer by rememberSaveable { mutableStateOf(PrayerName.FAJR) }
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var note by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val parsedDate = remember(dateText) { runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() }
    val dateInvalid = dateText.isNotBlank() && parsedDate == null

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a Qada record", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Prayer", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerName.obligatories.forEach { option ->
                        GlassFilterChip(
                            label = option.title,
                            selected = prayer == option,
                            onClick = { prayer = option }
                        )
                    }
                }
                GlassOutlinedTextField(
                    value = dateText,
                    onValueChange = {
                        dateText = it
                        error = null
                    },
                    label = { Text("Date performed") },
                    placeholder = { Text("yyyy-MM-dd") },
                    isError = dateInvalid || (error != null && parsedDate == null),
                    supportingText = if (dateInvalid) { { Text("Format must be yyyy-MM-dd") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    ErrorBanner(
                        title = "Invalid date",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val date = parsedDate
                if (date == null) {
                    error = "Enter the date as yyyy-MM-dd."
                } else {
                    onSave(prayer, date, note.trim())
                }
            }) { Text("Save", color = c.accentInk) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}


