package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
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
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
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
import com.example.core.time.formatClock
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import com.example.navigation.LocalContentPadding
import com.example.prayer.HistoryCsvExporter
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.computePrayerLoggingStreak
import com.example.ui.components.PrayerHistoryHeatmap
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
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

