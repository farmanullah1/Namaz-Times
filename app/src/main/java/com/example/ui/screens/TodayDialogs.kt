package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.SecondaryGlassButton
import com.example.core.time.formatClock
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.domain.model.ResolvedPrayerTime
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableDay
import com.example.ui.AppUiState
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SmartQuickSwitchSheet(
    state: AppUiState,
    mosques: List<MosqueProfile>,
    onSelectMosque: (MosqueProfile) -> Unit,
    onSelectTemporary: (MosqueProfile, Int) -> Unit,
    onReturnToAutomatic: () -> Unit,
    onUseCalculated: () -> Unit,
    onManagePlaces: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tempHours by rememberSaveable { mutableIntStateOf(2) }
    val activeMosqueId = state.today?.mosque?.id

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.glassSurfaceStrong,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppLayout.ScreenMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Switch mosque or mode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryGlassButton(
                    text = "Automatic",
                    icon = Icons.Outlined.GpsFixed,
                    onClick = onReturnToAutomatic,
                    modifier = Modifier.weight(1f)
                )
                SecondaryGlassButton(
                    text = "Travel / Calculated",
                    icon = Icons.Filled.LocationOn,
                    onClick = onUseCalculated,
                    modifier = Modifier.weight(1f)
                )
            }

            if (mosques.isNotEmpty()) {
                Text(
                    "Temporary override duration",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 4, 8).forEach { hrs ->
                        GlassChip(
                            label = "${hrs}h",
                            selected = tempHours == hrs,
                            onClick = { tempHours = hrs }
                        )
                    }
                }
                HorizontalDivider(color = c.glassBorder)
                mosques.forEach { mosque ->
                    val selected = mosque.id == activeMosqueId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) c.accentSoft else c.glassSurface,
                        border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    mosque.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (mosque.addressLabel.isNotBlank()) {
                                    Text(
                                        mosque.addressLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            TextButton(onClick = { onSelectTemporary(mosque, tempHours) }) {
                                Text("${tempHours}h temp", color = c.textSecondary)
                            }
                            TextButton(onClick = { onSelectMosque(mosque) }) {
                                Text(if (selected) "Active" else "Select", color = c.accentInk)
                            }
                        }
                    }
                }
            } else {
                Text(
                    "No mosque profiles saved yet. Add a mosque in Places to assign its timetable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }

            PrimaryGlassButton(
                text = "Manage places & mosques",
                onClick = onManagePlaces,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun PrayerDetailDialog(
    prayer: PrayerName,
    resolved: ResolvedPrayerTime?,
    record: PrayerHistoryRecord?,
    zone: ZoneId,
    mosqueName: String?,
    onDismiss: () -> Unit,
    onMarkPrayed: () -> Unit,
    onUndo: (PrayerHistoryRecord?) -> Unit
) {
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(prayer.title, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text(
                    prayer.arabicTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                    color = c.accentInk
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabeledValue("Adhan", resolved?.adhan?.let { formatClock(it, zone, use24Hour) } ?: "Not entered")
                LabeledValue("Iqamah", resolved?.iqamah?.let { formatClock(it, zone, use24Hour) } ?: "Iqamah not entered")
                LabeledValue("Source", resolved?.adhanSource?.label ?: "Not available")
                LabeledValue("Mosque", mosqueName ?: "Calculated fallback")
                if (resolved?.note?.isNotBlank() == true) {
                    LabeledValue("Note", resolved.note)
                }
                if (record != null) {
                    LabeledValue(
                        "Marked",
                        formatClock(record.completedAt.atZone(zone).toLocalTime(), use24Hour) +
                            " · ${record.context.ifBlank { "No context" }}"
                    )
                    if (record.note.isNotBlank()) LabeledValue("Record note", record.note)
                }
                Text(
                    "Prayer completion is only recorded when you mark it. The app never infers it.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
        },
        confirmButton = {
            if (record == null) {
                TextButton(onClick = onMarkPrayed) { Text("Mark as prayed", color = c.accentInk) }
            } else {
                TextButton(onClick = { onUndo(record) }) { Text("Undo", color = c.accentInk) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = c.textSecondary) } }
    )
}

@Composable
internal fun MarkPrayedDialog(
    defaultPrayer: PrayerName,
    onDismiss: () -> Unit,
    onSave: (PrayerName, String, String, String) -> Unit
) {
    val c = LocalAppColors.current
    var prayer by rememberSaveable { mutableStateOf(defaultPrayer) }
    var context by rememberSaveable { mutableStateOf("Mosque") }
    var tags by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val contexts = listOf("Mosque", "Congregation", "Alone", "Travelling", "Other")

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark a prayer as prayed", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Prayer", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerName.obligatories.forEach { option ->
                        GlassFilterChip(
                            label = option.title,
                            selected = prayer == option,
                            onClick = { prayer = option }
                        )
                    }
                }
                Text("How did you pray?", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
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
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (optional)") },
                    placeholder = { Text("Home, Work, Travel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(prayer, context, tags, note) }) {
                Text("Save", color = c.accentInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.textSecondary)
            }
        }
    )
}

@Composable
internal fun MonthlyTimetableDialog(
    days: List<MonthlyTimetableDay>,
    mosqueName: String,
    zone: ZoneId,
    use24Hour: Boolean,
    onShare: () -> Unit,
    onExportCsv: (() -> Unit)? = null,
    onExportIcs: ((IcsCalendarScope) -> Unit)? = null,
    onExportPdf: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("30-Day Timetable", color = c.textPrimary)
                    Text(
                        mosqueName,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share 30-day timetable", tint = c.accentInk)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Derived from your entered mosque schedules, overrides, and astronomical coordinates. Missing Iqamah remains hidden.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
                if (onExportCsv != null || onExportIcs != null || onExportPdf != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onExportPdf != null) {
                            SecondaryGlassButton(
                                text = "Export 30-day PDF",
                                onClick = onExportPdf,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monthly_export_pdf_button")
                            )
                        }
                        if (onExportCsv != null) {
                            SecondaryGlassButton(
                                text = "Export 30-day CSV",
                                onClick = onExportCsv,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monthly_export_csv_button")
                            )
                        }
                        if (onExportIcs != null) {
                            SecondaryGlassButton(
                                text = "Export Calendar (.ics)",
                                icon = Icons.Outlined.CalendarMonth,
                                onClick = { onExportIcs(IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monthly_export_ics_button")
                            )
                        }
                    }
                }
                days.forEach { day ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (day.isFriday) c.accentSoft else c.glassSurface,
                        border = BorderStroke(1.dp, if (day.isFriday) c.accent.copy(alpha = 0.55f) else c.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = day.date.format(dateFmt),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (day.isFriday) c.accentInk else c.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (day.isFriday) "${day.hijriLabel} · Jumu'ah" else day.hijriLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (day.isFriday) c.accentInk else c.textSecondary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PrayerName.obligatories.forEach { prayer ->
                                    val resolved = day.resolved[prayer]
                                    val adhan = resolved?.adhan?.let { formatClock(it, zone, use24Hour) } ?: "—"
                                    val iqamah = resolved?.iqamah?.let { formatClock(it, zone, use24Hour) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = prayer.title.take(3),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                        Text(
                                            text = adhan,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Medium,
                                            color = c.textPrimary
                                        )
                                        if (iqamah != null) {
                                            Text(
                                                text = iqamah,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = c.accentInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onShare) { Text("Share text", color = c.accentInk) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = c.textSecondary) }
        }
    )
}
