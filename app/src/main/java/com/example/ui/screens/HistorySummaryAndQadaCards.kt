package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.core.time.formatClock
import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.domain.model.PrayerName
import com.example.prayer.MonthlyWorshipSummary
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun HistorySearchAndFilterCard(
    query: String,
    prayerFilter: PrayerName?,
    filteredCount: Int,
    totalCount: Int,
    onQueryChange: (String) -> Unit,
    onPrayerFilterChange: (PrayerName?) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassOutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text("Search records") },
                placeholder = { Text("Note, tag or context") },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = c.textSecondary)
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassFilterChip(
                    label = "All",
                    selected = prayerFilter == null,
                    onClick = { onPrayerFilterChange(null) }
                )
                PrayerName.obligatories.forEach { prayer ->
                    GlassFilterChip(
                        label = prayer.title,
                        selected = prayerFilter == prayer,
                        onClick = { onPrayerFilterChange(if (prayerFilter == prayer) null else prayer) }
                    )
                }
            }
            if (query.isNotBlank() || prayerFilter != null) {
                Text(
                    "$filteredCount of $totalCount entries match across the last 30 days.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
        }
    }
}

@Composable
internal fun HistoryLast30SummaryCard(
    recentHistory: List<PrayerHistoryRecord>,
    activeDaysCount: Int,
    streak: Int,
    onOpenBulkMark: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Last 30 days",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (streak > 0) {
                    Pill(
                        text = "$streak day${if (streak == 1) "" else "s"} streak",
                        color = c.accentInk,
                        background = c.accentSoft
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LabeledValue("Prayers marked", "${recentHistory.size}")
                LabeledValue("Active days", "$activeDaysCount")
                LabeledValue("Current streak", if (streak == 0) "0 days" else "${streak}d")
            }
            Text(
                PrayerName.obligatories.joinToString("  ·  ") { prayer ->
                    "${prayer.title} ${recentHistory.count { it.prayer == prayer }}"
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = c.textPrimary
            )
            SecondaryButton(
                text = "Mark prayers for date",
                onClick = onOpenBulkMark,
                modifier = Modifier.testTag("history_bulk_mark_button")
            )
            Text(
                "Shows only the prayers you logged yourself — never an automatic score or assumption.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
        }
    }
}

@Composable
internal fun HistoryMonthlySummaryCard(
    summary: MonthlyWorshipSummary,
    onOpenSummaryDialog: () -> Unit,
    onExportCsv: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard(modifier = Modifier.testTag("history_monthly_summary_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    summary.monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Pill("${summary.overallPercent}%", color = c.accentInk, background = c.accentSoft)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LabeledValue("Logged", "${summary.totalLoggedPrayers}")
                LabeledValue("5/5 days", "${summary.perfectFiveCount}")
                LabeledValue("Month streak", "${summary.currentPerfectStreak}d")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = "Monthly Summary",
                    onClick = onOpenSummaryDialog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_summary_dialog_button")
                )
                SecondaryButton(
                    text = "Export CSV",
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_export_csv_button")
                )
            }
        }
    }
}

@Composable
internal fun HistoryQadaSwitchCard(
    qadaEnabled: Boolean,
    onToggleQada: (Boolean) -> Unit
) {
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SettingSwitchRow(
                title = "Track Qada separately",
                subtitle = "Optional. Adds a separate Qada list; it never changes today's prayer records.",
                checked = qadaEnabled,
                onCheckedChange = onToggleQada
            )
        }
    }
}

@Composable
internal fun HistoryQadaAdjusterCard(
    qadaRecords: List<QadaRecord>,
    onAdjustQada: (PrayerName, Int) -> Unit,
    onDeleteQada: (String) -> Unit,
    onOpenAddQada: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Qada quick adjuster",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Pill("${qadaRecords.size} logged")
            }
            PrayerName.obligatories.forEach { prayer ->
                val remaining = qadaRecords.count { it.prayer == prayer }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        prayer.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onAdjustQada(prayer, -1) },
                        enabled = remaining > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(c.glassSurfaceStrong)
                            .border(1.dp, c.glassBorder, CircleShape)
                            .testTag("qada_dec_${prayer.name.lowercase(Locale.ROOT)}")
                    ) {
                        Icon(
                            Icons.Outlined.Remove,
                            contentDescription = "Decrease ${prayer.title} Qada",
                            tint = if (remaining > 0) c.textPrimary else c.textSecondary.copy(alpha = 0.4f)
                        )
                    }
                    Text(
                        text = "$remaining",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = c.accentInk,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = { onAdjustQada(prayer, +1) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(c.accentSoft)
                            .border(1.dp, c.accent.copy(alpha = 0.45f), CircleShape)
                            .testTag("qada_inc_${prayer.name.lowercase(Locale.ROOT)}")
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = "Increase ${prayer.title} Qada",
                            tint = c.accentInk
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Qada records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                Pill("${qadaRecords.size}")
            }
            if (qadaRecords.isEmpty()) {
                Text(
                    "No Qada entries yet. Only what you add appears here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            qadaRecords.forEach { record ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${record.prayer.title} · ${record.performedDate}", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        if (record.note.isNotBlank()) {
                            Text(record.note, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                    TextButton(
                        onClick = { onDeleteQada(record.id) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Remove", color = c.error) }
                }
            }
            SecondaryButton("Add Qada record", onClick = onOpenAddQada)
        }
    }
}

@Composable
internal fun HistoryDateRecordsCard(
    date: LocalDate,
    records: List<PrayerHistoryRecord>,
    onEditRecord: (PrayerHistoryRecord) -> Unit,
    onUndoRecord: (String) -> Unit
) {
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            records.sortedBy { it.prayer.ordinal }.forEach { record ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(record.prayer.title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                        Text(
                            buildList {
                                add(
                                    formatClock(
                                        record.completedAt.atZone(ZoneId.systemDefault()).toLocalTime(),
                                        use24Hour
                                    )
                                )
                                if (record.context.isNotBlank()) add(record.context)
                                if (record.tags.isNotBlank()) add(record.tags)
                                if (record.note.isNotBlank()) add(record.note)
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                    TextButton(
                        onClick = { onEditRecord(record) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Edit", color = c.accentInk) }
                    TextButton(
                        onClick = { onUndoRecord(record.id) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("Undo", color = c.textSecondary) }
                }
            }
        }
    }
}
