package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.ScreenHeader
import com.example.core.design.SectionTitle
import com.example.core.design.launchSafely
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import com.example.navigation.LocalContentPadding
import com.example.prayer.HistoryCsvExporter
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.computePrayerLoggingStreak
import com.example.ui.components.PrayerHistoryHeatmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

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
    var showQadaDialog by rememberSaveable { mutableStateOf(false) }
    var showBulkMarkDialog by rememberSaveable { mutableStateOf(false) }
    var showMonthlySummaryDialog by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var prayerFilter by rememberSaveable { mutableStateOf<PrayerName?>(null) }
    var editingRecordId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingRecord = editingRecordId?.let { id -> state.recentHistory.firstOrNull { it.id == id } }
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
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                        ?: error("Could not open selected CSV destination.")
                }
            }.onSuccess {
                viewModel.reportInfo("Exported prayer history CSV")
            }.onFailure { err ->
                if (err is CancellationException) throw err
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

    fun LazyListScope.groupedHistoryItems(topZero: Boolean) {
        item {
            SectionTitle(
                if (query.isBlank() && prayerFilter == null) "Last 30 days" else "Matching records",
                modifier = if (topZero) Modifier.padding(top = 0.dp) else Modifier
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
                        actionLabel = stringResource(R.string.common_clear_filters),
                        onAction = {
                            query = ""
                            prayerFilter = null
                        }
                    )
                }
            }
        } else {
            items(grouped.keys.toList(), key = { it.toString() }) { date ->
                HistoryDateRecordsCard(
                    date = date,
                    records = grouped[date].orEmpty(),
                    onEditRecord = { editingRecordId = it.id },
                    onUndoRecord = { viewModel.undoPrayed(it) }
                )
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

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_history_title),
            subtitle = stringResource(R.string.screen_history_subtitle),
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
                        anchorDate = anchorDate,
                        colorBlindSafe = state.settings.colorBlindSafeMarkers
                    )
                }
                item {
                    HistoryMonthlySummaryCard(
                        summary = monthlySummary,
                        onOpenSummaryDialog = { showMonthlySummaryDialog = true },
                        onExportCsv = {
                            csvExportLauncher.launchSafely("namaz-history-${anchorDate}.csv")
                                .onFailure { viewModel.reportError("Export", "No file manager is available to save CSV files.") }
                        }
                    )
                }
                item {
                    HistorySearchAndFilterCard(
                        query = query,
                        prayerFilter = prayerFilter,
                        filteredCount = filtered.size,
                        totalCount = state.recentHistory.size,
                        onQueryChange = { query = it },
                        onPrayerFilterChange = { prayerFilter = it }
                    )
                }
                item {
                    HistoryLast30SummaryCard(
                        recentHistory = state.recentHistory,
                        activeDaysCount = allGrouped.size,
                        streak = streak,
                        onOpenBulkMark = { showBulkMarkDialog = true }
                    )
                }
                item {
                    HistoryQadaSwitchCard(
                        qadaEnabled = state.settings.qadaEnabled,
                        onToggleQada = { viewModel.setQadaEnabled(it) }
                    )
                }
                if (state.settings.qadaEnabled) {
                    item {
                        HistoryQadaAdjusterCard(
                            qadaRecords = state.qada,
                            onAdjustQada = { prayer, delta -> viewModel.adjustQadaRemaining(prayer, delta) },
                            onDeleteQada = { viewModel.deleteQada(it) },
                            onOpenAddQada = { showQadaDialog = true }
                        )
                    }
                }
                groupedHistoryItems(topZero = false)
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
                        anchorDate = anchorDate,
                        colorBlindSafe = state.settings.colorBlindSafeMarkers
                    )
                    HistoryMonthlySummaryCard(
                        summary = monthlySummary,
                        onOpenSummaryDialog = { showMonthlySummaryDialog = true },
                        onExportCsv = {
                            csvExportLauncher.launchSafely("namaz-history-${anchorDate}.csv")
                                .onFailure { viewModel.reportError("Export", "No file manager is available to save CSV files.") }
                        }
                    )
                    HistoryLast30SummaryCard(
                        recentHistory = state.recentHistory,
                        activeDaysCount = allGrouped.size,
                        streak = streak,
                        onOpenBulkMark = { showBulkMarkDialog = true }
                    )
                    HistorySearchAndFilterCard(
                        query = query,
                        prayerFilter = prayerFilter,
                        filteredCount = filtered.size,
                        totalCount = state.recentHistory.size,
                        onQueryChange = { query = it },
                        onPrayerFilterChange = { prayerFilter = it }
                    )
                    HistoryQadaSwitchCard(
                        qadaEnabled = state.settings.qadaEnabled,
                        onToggleQada = { viewModel.setQadaEnabled(it) }
                    )
                    if (state.settings.qadaEnabled) {
                        HistoryQadaAdjusterCard(
                            qadaRecords = state.qada,
                            onAdjustQada = { prayer, delta -> viewModel.adjustQadaRemaining(prayer, delta) },
                            onDeleteQada = { viewModel.deleteQada(it) },
                            onOpenAddQada = { showQadaDialog = true }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    groupedHistoryItems(topZero = true)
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
            onSave = { date, prayers, prayContext, note ->
                viewModel.bulkMarkPrayers(date, prayers, prayContext, note)
                showBulkMarkDialog = false
            }
        )
    }

    editingRecord?.let { record ->
        EditHistoryDialog(
            record = record,
            onDismiss = { editingRecordId = null },
            onSave = { updated ->
                viewModel.updateHistoryRecord(updated)
                editingRecordId = null
            }
        )
    }

    if (showMonthlySummaryDialog) {
        MonthlySummaryDialog(
            summary = monthlySummary,
            onExportCsv = {
                showMonthlySummaryDialog = false
                csvExportLauncher.launchSafely("namaz-history-${anchorDate}.csv")
                    .onFailure { viewModel.reportError("Export", "No file manager is available to save CSV files.") }
            },
            onDismiss = { showMonthlySummaryDialog = false }
        )
    }
}
