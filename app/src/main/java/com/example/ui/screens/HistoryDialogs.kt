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
                    horizontalArrangement = Arrangement.SpaceBetween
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
                            horizontalArrangement = Arrangement.SpaceBetween,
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
                            Pill("${row.percent}%", color = c.accent, background = c.accentSoft)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onExportCsv) { Text("Export CSV", color = c.accent) }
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
    var timeText by remember(record.id) {
        mutableStateOf(WallClock.format(record.completedAt.atZone(zone).toLocalTime()).orEmpty())
    }
    var context by remember(record.id) { mutableStateOf(record.context) }
    var tags by remember(record.id) { mutableStateOf(record.tags) }
    var note by remember(record.id) { mutableStateOf(record.note) }
    var error by remember(record.id) { mutableStateOf<String?>(null) }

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
            }) { Text("Save", color = c.accent) }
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
    var dateText by remember { mutableStateOf(anchorDate.toString()) }
    var selectedPrayers by remember { mutableStateOf(PrayerName.obligatories.toSet()) }
    var context by remember { mutableStateOf("Mosque") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Prayers", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    TextButton(
                        onClick = {
                            selectedPrayers = if (selectedPrayers.size == PrayerName.obligatories.size) {
                                emptySet()
                            } else {
                                PrayerName.obligatories.toSet()
                            }
                            error = null
                        }
                    ) {
                        Text(
                            if (selectedPrayers.size == PrayerName.obligatories.size) "Clear all" else "Select all 5",
                            color = c.accent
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
                                selectedPrayers = if (isChecked) selectedPrayers - option else selectedPrayers + option
                                error = null
                            },
                            modifier = Modifier.testTag("bulk_mark_prayer_${option.name.lowercase()}")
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
            ) { Text("Mark ${selectedPrayers.size}", color = c.accent) }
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
    var prayer by remember { mutableStateOf(PrayerName.FAJR) }
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val parsedDate = remember(dateText) { runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() }
    val dateInvalid = dateText.isNotBlank() && parsedDate == null

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a Qada record", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }) { Text("Save", color = c.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

@Composable
internal fun PrayerConsistencyChartsCard(
    history: List<PrayerHistoryRecord>,
    anchorDate: LocalDate,
    colorBlindSafe: Boolean = true
) {
    val c = LocalAppColors.current
    var chartTab by remember { mutableIntStateOf(0) } // 0 = Weekly (7d), 1 = By Prayer (30d)

    val last7Days = remember(anchorDate, history) {
        val grouped = history.groupBy { it.trackingDate }
        (6 downTo 0).map { offset ->
            val d = anchorDate.minusDays(offset.toLong())
            val count = grouped[d]?.map { it.prayer }?.distinct()?.size ?: 0
            d to count.coerceIn(0, 5)
        }
    }

    val perPrayer30d = remember(anchorDate, history) {
        val cutoff = anchorDate.minusDays(29)
        val filtered = history.filter { !it.trackingDate.isBefore(cutoff) }
        PrayerName.obligatories.map { prayer ->
            val daysMarked = filtered.filter { it.prayer == prayer }
                .map { it.trackingDate }
                .distinct()
                .size
                .coerceIn(0, 30)
            prayer to daysMarked
        }
    }

    FrostedCard(modifier = Modifier.testTag("history_consistency_charts")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Consistency charts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            GlassSegmentedTabs(
                items = listOf(
                    GlassTabItem(0, "7 days"),
                    GlassTabItem(1, "30d prayer")
                ),
                selected = chartTab,
                onSelect = { chartTab = it }
            )

            if (chartTab == 0) {
                val trackColor = c.glassBorder
                val barColor = c.accent
                val fullColor = c.success
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    val slotWidth = size.width / last7Days.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.44f).coerceAtLeast(10.dp.toPx())
                    val maxH = size.height - 10.dp.toPx()
                    last7Days.forEachIndexed { idx, (_, count) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 6.dp.toPx()),
                            size = Size(barWidth, maxH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        val fillH = (count / 5f) * maxH
                        val capCenterY = (6.dp.toPx() + (maxH - fillH) - 4.dp.toPx()).coerceAtLeast(3.dp.toPx())
                        if (fillH > 0f) {
                            drawRoundRect(
                                color = if (count == 5) fullColor else barColor,
                                topLeft = Offset(left, 6.dp.toPx() + (maxH - fillH)),
                                size = Size(barWidth, fillH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                        if (colorBlindSafe && count > 0) {
                            val cx = left + barWidth / 2f
                            if (count == 5) {
                                val r = 3.dp.toPx()
                                val path = Path().apply {
                                    moveTo(cx, capCenterY - r)
                                    lineTo(cx + r, capCenterY)
                                    lineTo(cx, capCenterY + r)
                                    lineTo(cx - r, capCenterY)
                                    close()
                                }
                                drawPath(path = path, color = fullColor)
                            } else {
                                drawCircle(
                                    color = barColor,
                                    radius = 2.5.dp.toPx(),
                                    center = Offset(cx, capCenterY),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    last7Days.forEach { (d, count) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = d.dayOfWeek.name.take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            Text(
                                text = "$count/5",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (count == 5) c.success else c.textPrimary
                            )
                        }
                    }
                }
            } else {
                val trackColor = c.glassBorder
                val barColor = c.accent
                val fullColor = c.success
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    val slotWidth = size.width / perPrayer30d.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.46f).coerceAtLeast(14.dp.toPx())
                    val maxH = size.height - 10.dp.toPx()
                    perPrayer30d.forEachIndexed { idx, (_, daysMarked) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 6.dp.toPx()),
                            size = Size(barWidth, maxH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        val fillH = (daysMarked / 30f).coerceIn(0f, 1f) * maxH
                        val capCenterY = (6.dp.toPx() + (maxH - fillH) - 4.dp.toPx()).coerceAtLeast(3.dp.toPx())
                        if (fillH > 0f) {
                            drawRoundRect(
                                color = if (daysMarked >= 28) fullColor else barColor,
                                topLeft = Offset(left, 6.dp.toPx() + (maxH - fillH)),
                                size = Size(barWidth, fillH),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                        if (colorBlindSafe && daysMarked > 0) {
                            val cx = left + barWidth / 2f
                            if (daysMarked >= 28) {
                                val r = 3.dp.toPx()
                                val path = Path().apply {
                                    moveTo(cx, capCenterY - r)
                                    lineTo(cx + r, capCenterY)
                                    lineTo(cx, capCenterY + r)
                                    lineTo(cx - r, capCenterY)
                                    close()
                                }
                                drawPath(path = path, color = fullColor)
                            } else {
                                drawCircle(
                                    color = barColor,
                                    radius = 2.5.dp.toPx(),
                                    center = Offset(cx, capCenterY),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    perPrayer30d.forEach { (prayer, daysMarked) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = prayer.title.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            Text(
                                text = "$daysMarked/30",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = c.textPrimary
                            )
                        }
                    }
                }
            }
            if (colorBlindSafe) {
                Text(
                    "Shape key: ◆ Full target (5/5 or ≥28d) · ○ Partial",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
            Text(
                "Charts reflect only prayers you explicitly marked.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
        }
    }
}
