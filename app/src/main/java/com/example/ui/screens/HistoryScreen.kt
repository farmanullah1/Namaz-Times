package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.prayer.HistoryCsvExporter
import com.example.prayer.MonthlyWorshipSummary
import kotlinx.coroutines.launch
import java.time.YearMonth
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.core.design.TimeEntryField
import com.example.core.time.formatClock
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import com.example.domain.model.WallClock
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.computePrayerLoggingStreak
import com.example.ui.components.PrayerHistoryHeatmap
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val use24Hour = LocalUse24HourClock.current
    var showQadaDialog by remember { mutableStateOf(false) }
    var showBulkMarkDialog by remember { mutableStateOf(false) }
    var showMonthlySummaryDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var prayerFilter by remember { mutableStateOf<PrayerName?>(null) }
    var editingRecord by remember { mutableStateOf<PrayerHistoryRecord?>(null) }
    val anchorDate = state.today?.today ?: LocalDate.now()
    val streak = remember(state.recentHistory, anchorDate) {
        computePrayerLoggingStreak(state.recentHistory, anchorDate)
    }
    val monthlySummary = remember(state.recentHistory, state.qada, anchorDate) {
        HistoryCsvExporter.buildMonthlySummary(
            month = YearMonth.from(anchorDate),
            today = anchorDate,
            historyRecords = state.recentHistory,
            qadaRecords = state.qada
        )
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val csv = viewModel.exportHistoryCsv()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                    ?: error("Could not open selected CSV destination.")
            }.onSuccess {
                viewModel.reportInfo("Exported prayer history CSV")
            }.onFailure { err ->
                viewModel.reportError("Export", err.message ?: "Could not save CSV file.")
            }
        }
    }

    val filtered = remember(state.recentHistory, query, prayerFilter) {
        val needle = query.trim()
        state.recentHistory.filter { record ->
            val prayerMatches = prayerFilter == null || record.prayer == prayerFilter
            val textMatches = needle.isEmpty() || listOf(
                record.prayer.title,
                record.context,
                record.tags,
                record.note
            ).any { it.contains(needle, ignoreCase = true) }
            prayerMatches && textMatches
        }
    }
    val allGrouped = remember(state.recentHistory) {
        state.recentHistory
            .groupBy { it.trackingDate }
            .toSortedMap(compareByDescending { it })
    }
    val grouped = remember(filtered) {
        filtered
            .groupBy { it.trackingDate }
            .toSortedMap(compareByDescending { it })
    }

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val searchAndFilterCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassOutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search records") },
                    placeholder = { Text("Note, tag or context") },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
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
                        onClick = { prayerFilter = null }
                    )
                    PrayerName.obligatories.forEach { prayer ->
                        GlassFilterChip(
                            label = prayer.title,
                            selected = prayerFilter == prayer,
                            onClick = { prayerFilter = if (prayerFilter == prayer) null else prayer }
                        )
                    }
                }
                if (query.isNotBlank() || prayerFilter != null) {
                    Text(
                        "${filtered.size} of ${state.recentHistory.size} entries match across the last 30 days.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        }
    }

    val last30SummaryCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Last 30 days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    if (streak > 0) {
                        Pill(
                            text = "$streak day${if (streak == 1) "" else "s"} streak",
                            color = c.accent,
                            background = c.accentSoft
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LabeledValue("Prayers marked", "${state.recentHistory.size}")
                    LabeledValue("Active days", "${allGrouped.size}")
                    LabeledValue("Current streak", if (streak == 0) "0 days" else "${streak}d")
                }
                Text(
                    PrayerName.obligatories.joinToString("  ·  ") { prayer ->
                        "${prayer.title} ${state.recentHistory.count { it.prayer == prayer }}"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.textPrimary
                )
                SecondaryButton(
                    text = "Mark prayers for date",
                    onClick = { showBulkMarkDialog = true },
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

    val monthlySummaryCard: @Composable () -> Unit = {
        FrostedCard(modifier = Modifier.testTag("history_monthly_summary_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        monthlySummary.monthLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Pill("${monthlySummary.overallPercent}%", color = c.accent, background = c.accentSoft)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LabeledValue("Logged", "${monthlySummary.totalLoggedPrayers}")
                    LabeledValue("5/5 days", "${monthlySummary.perfectFiveCount}")
                    LabeledValue("Month streak", "${monthlySummary.currentPerfectStreak}d")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = "Monthly Summary",
                        onClick = { showMonthlySummaryDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_summary_dialog_button")
                    )
                    SecondaryButton(
                        text = "Export CSV",
                        onClick = { csvExportLauncher.launch("namaz-history-${anchorDate}.csv") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("history_export_csv_button")
                    )
                }
            }
        }
    }

    val qadaSwitchCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingSwitchRow(
                    title = "Track Qada separately",
                    subtitle = "Optional. Adds a separate Qada list; it never changes today's prayer records.",
                    checked = state.settings.qadaEnabled,
                    onCheckedChange = { viewModel.setQadaEnabled(it) }
                )
            }
        }
    }

    val qadaAdjusterCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Qada quick adjuster", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Spacer(Modifier.width(8.dp))
                    val totalRemaining = state.qada.size
                    Pill("$totalRemaining logged")
                }
                PrayerName.obligatories.forEach { prayer ->
                    val remaining = state.qada.count { it.prayer == prayer }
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
                            onClick = { viewModel.adjustQadaRemaining(prayer, -1) },
                            enabled = remaining > 0,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(c.glassSurfaceStrong)
                                .border(1.dp, c.glassBorder, CircleShape)
                                .testTag("qada_dec_${prayer.name.lowercase()}")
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
                            color = c.accent,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { viewModel.adjustQadaRemaining(prayer, +1) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(c.accentSoft)
                                .border(1.dp, c.accent.copy(alpha = 0.45f), CircleShape)
                                .testTag("qada_inc_${prayer.name.lowercase()}")
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Increase ${prayer.title} Qada",
                                tint = c.accent
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Qada records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Spacer(Modifier.width(8.dp))
                    Pill("${state.qada.size}")
                }
                if (state.qada.isEmpty()) {
                    Text(
                        "No Qada entries yet. Only what you add appears here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
                state.qada.forEach { record ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${record.prayer.title} · ${record.performedDate}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary
                            )
                            if (record.note.isNotBlank()) {
                                Text(
                                    record.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                        TextButton(onClick = { viewModel.deleteQada(record.id) }) { Text("Remove", color = c.error) }
                    }
                }
                SecondaryButton("Add Qada record", onClick = { showQadaDialog = true })
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Prayer history",
            subtitle = "Only prayers you marked yourself",
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        if (isCompact) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    bottom = bottomPad + AppLayout.BottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                item {
                    InfoBanner(
                        "A prayer is recorded only when you mark it. If a prayer is missed, leave it unmarked; " +
                            "nothing is inferred from time passing."
                    )
                }
                item {
                    PrayerHistoryHeatmap(
                        history = state.recentHistory,
                        zone = state.today?.zone ?: ZoneId.systemDefault(),
                        colorBlindSafe = state.settings.colorBlindSafeMarkers
                    )
                }
                item {
                    PrayerConsistencyChartsCard(
                        history = state.recentHistory,
                        anchorDate = state.today?.today ?: LocalDate.now(),
                        colorBlindSafe = state.settings.colorBlindSafeMarkers
                    )
                }
                item { monthlySummaryCard() }
                item { searchAndFilterCard() }
                item { last30SummaryCard() }
                item { qadaSwitchCard() }
                if (state.settings.qadaEnabled) {
                    item { qadaAdjusterCard() }
                }
                item {
                    SectionTitle(
                        if (query.isBlank() && prayerFilter == null) "Last 30 days" else "Matching records"
                    )
                }
                if (grouped.isEmpty()) {
                    item {
                        if (state.recentHistory.isEmpty()) {
                            EmptyState(
                                title = "No prayer records yet",
                                body = "Mark a prayer from Today. It will appear here with its context and note."
                            )
                        } else {
                            EmptyState(
                                title = "No matching records",
                                body = "No marked prayer in the last 30 days matches this search and prayer filter.",
                                actionLabel = "Clear filters",
                                onAction = {
                                    query = ""
                                    prayerFilter = null
                                }
                            )
                        }
                    }
                } else {
                    items(grouped.keys.toList(), key = { it.toString() }) { date ->
                        val records = grouped[date].orEmpty()
                        FrostedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                records.sortedBy { it.prayer.ordinal }.forEach { record ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                        TextButton(onClick = { editingRecord = record }) { Text("Edit", color = c.accent) }
                                        TextButton(onClick = { viewModel.undoPrayed(record.id) }) { Text("Undo", color = c.textSecondary) }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "Stored privately on this device and included in offline JSON backups. Editing updates details; undo removes an entry.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppLayout.ScreenMargin),
                horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    InfoBanner(
                        "A prayer is recorded only when you mark it. If a prayer is missed, leave it unmarked; " +
                            "nothing is inferred from time passing."
                    )
                    PrayerHistoryHeatmap(
                        history = state.recentHistory,
                        zone = state.today?.zone ?: ZoneId.systemDefault(),
                        colorBlindSafe = state.settings.colorBlindSafeMarkers
                    )
                    PrayerConsistencyChartsCard(
                        history = state.recentHistory,
                        anchorDate = state.today?.today ?: LocalDate.now(),
                        colorBlindSafe = state.settings.colorBlindSafeMarkers
                    )
                    monthlySummaryCard()
                    last30SummaryCard()
                    searchAndFilterCard()
                    qadaSwitchCard()
                    if (state.settings.qadaEnabled) {
                        qadaAdjusterCard()
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    item {
                        SectionTitle(
                            if (query.isBlank() && prayerFilter == null) "Last 30 days" else "Matching records",
                            modifier = Modifier.padding(top = 0.dp)
                        )
                    }
                    if (grouped.isEmpty()) {
                        item {
                            if (state.recentHistory.isEmpty()) {
                                EmptyState(
                                    title = "No prayer records yet",
                                    body = "Mark a prayer from Today. It will appear here with its context and note."
                                )
                            } else {
                                EmptyState(
                                    title = "No matching records",
                                    body = "No marked prayer in the last 30 days matches this search and prayer filter.",
                                    actionLabel = "Clear filters",
                                    onAction = {
                                        query = ""
                                        prayerFilter = null
                                    }
                                )
                            }
                        }
                    } else {
                        items(grouped.keys.toList(), key = { it.toString() }) { date ->
                            val records = grouped[date].orEmpty()
                            FrostedCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary
                                    )
                                    records.sortedBy { it.prayer.ordinal }.forEach { record ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                            TextButton(onClick = { editingRecord = record }) { Text("Edit", color = c.accent) }
                                            TextButton(onClick = { viewModel.undoPrayed(record.id) }) { Text("Undo", color = c.textSecondary) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            "Stored privately on this device and included in offline JSON backups. Editing updates details; undo removes an entry.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }
    }

    if (showQadaDialog) {
        QadaDialog(
            onDismiss = { showQadaDialog = false },
            onSave = { prayer, date, note ->
                viewModel.addQada(prayer, date, note)
                showQadaDialog = false
            }
        )
    }

    if (showBulkMarkDialog) {
        BulkMarkPrayersDialog(
            anchorDate = anchorDate,
            onDismiss = { showBulkMarkDialog = false },
            onSave = { date, prayers, context, note ->
                viewModel.bulkMarkPrayers(date, prayers, context, note)
                showBulkMarkDialog = false
            }
        )
    }

    editingRecord?.let { record ->
        EditHistoryDialog(
            record = record,
            onDismiss = { editingRecord = null },
            onSave = { updated ->
                viewModel.updateHistoryRecord(updated)
                editingRecord = null
            }
        )
    }

    if (showMonthlySummaryDialog) {
        MonthlySummaryDialog(
            summary = monthlySummary,
            onExportCsv = {
                showMonthlySummaryDialog = false
                csvExportLauncher.launch("namaz-history-${anchorDate}.csv")
            },
            onDismiss = { showMonthlySummaryDialog = false }
        )
    }
}

@Composable
private fun MonthlySummaryDialog(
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
private fun EditHistoryDialog(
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
private fun QadaDialog(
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
private fun PrayerConsistencyChartsCard(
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
