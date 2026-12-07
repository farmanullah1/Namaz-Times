package com.example.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassChip
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.SectionTitle
import com.example.core.design.TabHeader
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun QuranScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val snapshot = state.quran
    val settings = state.settings.quran
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showCorrectDialog by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var showSurplusConfirm by rememberSaveable { mutableStateOf(false) }
    var showKhatamCalculator by rememberSaveable { mutableStateOf(false) }
    var selectedJuzNumber by rememberSaveable { mutableIntStateOf(1) }
    var surahQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(QuranRukuFilter.ALL) }
    var expandedSurahNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var showJuzMatrix by rememberSaveable { mutableStateOf(false) }
    var showSavedNotesCard by rememberSaveable { mutableStateOf(false) }
    var showSurahJuzJump by rememberSaveable { mutableStateOf(false) }
    var editingNoteKey by rememberSaveable { mutableStateOf<String?>(null) }
    val editingNoteTarget = remember(editingNoteKey) {
        editingNoteKey?.let { key ->
            val surahName = key.substringBefore(':')
            val rukuNum = key.substringAfter(':', "").toIntOrNull()
            val surah = QuranStructureData.surahs.firstOrNull { it.nameEnglish == surahName }
            if (surah != null && rukuNum != null) Triple(key, surah, rukuNum) else null
        }
    }

    PredictiveBackHandler(enabled = surahQuery.isNotBlank()) { progress ->
        try {
            progress.collect { }
            surahQuery = ""
        } catch (_: kotlinx.coroutines.CancellationException) {
        }
    }

    val compactListState = rememberLazyListState()
    val tabletListState = rememberLazyListState()
    var pendingScrollSurahNumber by remember { mutableStateOf<Int?>(null) }

    val bookmarkedKeys = state.settings.bookmarkedRukuKeys
    val rukuNotes = state.settings.rukuNotes

    val juzProgressList = remember(state.markedRukuKeys) {
        QuranStructureData.computeJuzProgress(state.markedRukuKeys)
    }
    val nextUnreadTarget = remember(state.markedRukuKeys) {
        QuranStructureData.findFirstUnreadRuku(state.markedRukuKeys)
    }
    val visibleSurahs = remember(selectedJuzNumber, surahQuery, activeFilter, bookmarkedKeys, rukuNotes) {
        QuranScrollHelper.computeVisibleSurahs(
            selectedJuzNumber = selectedJuzNumber,
            surahQuery = surahQuery,
            activeFilter = activeFilter,
            bookmarkedKeys = bookmarkedKeys,
            rukuNotes = rukuNotes
        )
    }

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    LaunchedEffect(pendingScrollSurahNumber, visibleSurahs, isCompact) {
        val targetNumber = pendingScrollSurahNumber ?: return@LaunchedEffect
        val index = QuranScrollHelper.computeTargetIndex(isCompact, visibleSurahs, targetNumber) ?: return@LaunchedEffect
        pendingScrollSurahNumber = null
        if (isCompact) compactListState.animateScrollToItem(index)
        else tabletListState.animateScrollToItem(index)
    }

    fun jumpToSurahAndRuku(surahName: String) {
        val surah = QuranStructureData.surahs.firstOrNull { it.nameEnglish == surahName } ?: return
        surahQuery = ""
        activeFilter = QuranRukuFilter.ALL
        selectedJuzNumber = surah.juzNumber
        expandedSurahNumber = surah.number
        pendingScrollSurahNumber = surah.number
    }

    fun jumpToNextUnread() {
        val target = nextUnreadTarget ?: return
        val targetJuz = QuranStructureData.juzForGlobalRuku(target.globalRukuIndex)
        surahQuery = ""
        activeFilter = QuranRukuFilter.ALL
        selectedJuzNumber = targetJuz
        expandedSurahNumber = target.surah.number
        pendingScrollSurahNumber = target.surah.number
    }

    if (isCompact) {
        LazyColumn(
            state = compactListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                top = topStatus + AppLayout.TopHeaderGap,
                bottom = outerBottom + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                TabHeader(
                    title = stringResource(R.string.nav_quran),
                    arabicTitle = "القرآن",
                    subtitle = stringResource(R.string.tab_quran_subtitle)
                )
            }
            item {
                QuranHeroRingCard(
                    snapshot = snapshot,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onQuickAdd = viewModel::quickAddRukus,
                    onUndoLast = viewModel::undoLastRuku,
                    onOpenCustomAdd = { showAddDialog = true },
                    onOpenKhatamCalculator = { showKhatamCalculator = true },
                    onOpenCorrectTotal = { showCorrectDialog = it }
                )
            }
            item {
                QuranPaceTrendCard(
                    recentDays = snapshot.recentDays,
                    dailyGoal = settings.dailyGoal,
                    colorBlindSafe = state.settings.colorBlindSafeMarkers
                )
            }
            item {
                QuranChecklistSummaryHeader(
                    totalCompleted = snapshot.totalCompleted,
                    juzProgressList = juzProgressList,
                    selectedJuzNumber = selectedJuzNumber,
                    showJuzMatrix = showJuzMatrix,
                    colorBlindSafe = state.settings.colorBlindSafeMarkers,
                    nextUnreadTarget = nextUnreadTarget,
                    bookmarkedKeys = bookmarkedKeys,
                    rukuNotes = rukuNotes,
                    showSavedNotesCard = showSavedNotesCard,
                    quickJumpTag = "quran_quick_jump_button",
                    titleTopZero = false,
                    onOpenQuickJump = { showSurahJuzJump = true },
                    onToggleJuzMatrix = { showJuzMatrix = !showJuzMatrix },
                    onSelectJuz = { juz ->
                        selectedJuzNumber = juz
                        surahQuery = ""
                    },
                    onJumpNextUnread = ::jumpToNextUnread,
                    onToggleSavedNotes = { showSavedNotesCard = !showSavedNotesCard },
                    onJumpToRukuKey = { key -> jumpToSurahAndRuku(key.substringBefore(':')) }
                )
            }
            item {
                QuranSearchFilterControls(
                    surahQuery = surahQuery,
                    activeFilter = activeFilter,
                    selectedJuzNumber = selectedJuzNumber,
                    resultCount = visibleSurahs.size,
                    searchTag = "quran_surah_search",
                    onQueryChange = { surahQuery = it },
                    onFilterChange = { activeFilter = it },
                    onSelectJuz = { selectedJuzNumber = it }
                )
            }
            if (visibleSurahs.isEmpty()) {
                item {
                    QuranEmptyFilterCard(
                        surahQuery = surahQuery,
                        activeFilter = activeFilter,
                        onReset = {
                            surahQuery = ""
                            activeFilter = QuranRukuFilter.ALL
                        }
                    )
                }
            } else {
                items(visibleSurahs, key = { it.number }) { surah ->
                    SurahRukuCard(
                        surah = surah,
                        markedKeys = state.markedRukuKeys,
                        bookmarkedKeys = bookmarkedKeys,
                        rukuNotes = rukuNotes,
                        hapticsEnabled = state.settings.hapticsEnabled,
                        expanded = expandedSurahNumber == surah.number,
                        onToggleExpand = {
                            expandedSurahNumber = if (expandedSurahNumber == surah.number) null else surah.number
                        },
                        onToggleRuku = { rukuNumber, isChecked ->
                            viewModel.toggleRukuCheckoff(surah.nameEnglish, rukuNumber, isChecked)
                        },
                        onToggleBookmark = { key -> viewModel.toggleBookmarkedRuku(key) },
                        onEditNote = { rukuNum ->
                            editingNoteKey = "${surah.nameEnglish}:$rukuNum"
                        }
                    )
                }
            }
            if (state.quranSessionsToday.isNotEmpty()) {
                item { SectionTitle("Today's recorded sessions") }
                items(state.quranSessionsToday, key = { it.id }) { session ->
                    FrostedCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${session.rukus} Ruku" + (session.surah?.let { " · $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    buildList {
                                        session.rukuNumber?.let { add("Ruku $it") }
                                        if (session.note.isNotBlank()) add(session.note)
                                        session.correctionReason?.let { add("Correction: $it") }
                                    }.joinToString(" · ").ifBlank { "Recorded reading" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            if (session.isCorrection) Pill("Correction")
                        }
                    }
                }
            }
            item { SectionTitle("Goal & reading day settings") }
            item {
                QuranLedgerSettingsCard(
                    settings = settings,
                    onUpdateSettings = viewModel::updateQuranSettings,
                    onRequestSurplusConfirm = { showSurplusConfirm = true },
                    onDisableSurplus = { viewModel.setQuranSurplus(false) },
                    onApplyCustomResetTime = viewModel::setQuranCustomResetTime
                )
            }
            if (snapshot.recentDays.isNotEmpty()) {
                item { SectionTitle("Recent reading days") }
                items(snapshot.recentDays, key = { it.dateKey.toString() }) { day ->
                    FrostedCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    day.dateKey.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "${day.completedRukus} read · target ${day.requiredTarget}" +
                                        if (day.backlogAfterClose > 0) " · backlog ${day.backlogAfterClose}" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                            }
                            if (day.targetSatisfied) Pill("Met", color = c.accentInk) else Pill("Missed")
                            TextButton(
                                onClick = { showCorrectDialog = day.dateKey },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Correct", color = c.accentInk) }
                        }
                    }
                }
            }
            item {
                InfoBanner("Every Ruku and reading session you check off stays saved here. Missed days add to backlog, and reading ahead carries forward when surplus credit is enabled.")
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    top = topStatus + AppLayout.TopHeaderGap
                ),
            horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                TabHeader(
                    title = stringResource(R.string.nav_quran),
                    arabicTitle = "القرآن",
                    subtitle = stringResource(R.string.tab_quran_subtitle)
                )
                QuranHeroRingCard(
                    snapshot = snapshot,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onQuickAdd = viewModel::quickAddRukus,
                    onUndoLast = viewModel::undoLastRuku,
                    onOpenCustomAdd = { showAddDialog = true },
                    onOpenKhatamCalculator = { showKhatamCalculator = true },
                    onOpenCorrectTotal = { showCorrectDialog = it }
                )
                QuranPaceTrendCard(
                    recentDays = snapshot.recentDays,
                    dailyGoal = settings.dailyGoal,
                    colorBlindSafe = state.settings.colorBlindSafeMarkers
                )
                QuranLedgerSettingsCard(
                    settings = settings,
                    onUpdateSettings = viewModel::updateQuranSettings,
                    onRequestSurplusConfirm = { showSurplusConfirm = true },
                    onDisableSurplus = { viewModel.setQuranSurplus(false) },
                    onApplyCustomResetTime = viewModel::setQuranCustomResetTime
                )
            }
            LazyColumn(
                state = tabletListState,
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                item {
                    QuranChecklistSummaryHeader(
                        totalCompleted = snapshot.totalCompleted,
                        juzProgressList = juzProgressList,
                        selectedJuzNumber = selectedJuzNumber,
                        showJuzMatrix = showJuzMatrix,
                        colorBlindSafe = state.settings.colorBlindSafeMarkers,
                        nextUnreadTarget = nextUnreadTarget,
                        bookmarkedKeys = bookmarkedKeys,
                        rukuNotes = rukuNotes,
                        showSavedNotesCard = showSavedNotesCard,
                        quickJumpTag = "quran_quick_jump_button_wide",
                        titleTopZero = true,
                        onOpenQuickJump = { showSurahJuzJump = true },
                        onToggleJuzMatrix = { showJuzMatrix = !showJuzMatrix },
                        onSelectJuz = { juz ->
                            selectedJuzNumber = juz
                            surahQuery = ""
                        },
                        onJumpNextUnread = ::jumpToNextUnread,
                        onToggleSavedNotes = { showSavedNotesCard = !showSavedNotesCard },
                        onJumpToRukuKey = { key -> jumpToSurahAndRuku(key.substringBefore(':')) }
                    )
                }
                item {
                    QuranSearchFilterControls(
                        surahQuery = surahQuery,
                        activeFilter = activeFilter,
                        selectedJuzNumber = selectedJuzNumber,
                        resultCount = visibleSurahs.size,
                        searchTag = "quran_surah_search_wide",
                        onQueryChange = { surahQuery = it },
                        onFilterChange = { activeFilter = it },
                        onSelectJuz = { selectedJuzNumber = it }
                    )
                }
                if (visibleSurahs.isEmpty()) {
                    item {
                        QuranEmptyFilterCard(
                            surahQuery = surahQuery,
                            activeFilter = activeFilter,
                            onReset = {
                                surahQuery = ""
                                activeFilter = QuranRukuFilter.ALL
                            }
                        )
                    }
                } else {
                    items(visibleSurahs, key = { it.number }) { surah ->
                        SurahRukuCard(
                            surah = surah,
                            markedKeys = state.markedRukuKeys,
                            bookmarkedKeys = bookmarkedKeys,
                            rukuNotes = rukuNotes,
                            hapticsEnabled = state.settings.hapticsEnabled,
                            expanded = expandedSurahNumber == surah.number,
                            onToggleExpand = {
                                expandedSurahNumber = if (expandedSurahNumber == surah.number) null else surah.number
                            },
                            onToggleRuku = { rukuNumber, isChecked ->
                                viewModel.toggleRukuCheckoff(surah.nameEnglish, rukuNumber, isChecked)
                            },
                            onToggleBookmark = { key -> viewModel.toggleBookmarkedRuku(key) },
                            onEditNote = { rukuNum ->
                                editingNoteKey = "${surah.nameEnglish}:$rukuNum"
                            }
                        )
                    }
                }
            }
        }
    }

    QuranModalsHost(
        snapshot = snapshot,
        dailyGoal = settings.dailyGoal,
        selectedJuzNumber = selectedJuzNumber,
        rukuNotes = rukuNotes,
        showKhatamCalculator = showKhatamCalculator,
        showAddDialog = showAddDialog,
        showCorrectDialog = showCorrectDialog,
        showSurplusConfirm = showSurplusConfirm,
        editingNoteTarget = editingNoteTarget,
        showSurahJuzJump = showSurahJuzJump,
        viewModel = viewModel,
        onDismissKhatam = { showKhatamCalculator = false },
        onDismissAdd = { showAddDialog = false },
        onDismissCorrect = { showCorrectDialog = null },
        onDismissSurplus = { showSurplusConfirm = false },
        onDismissNote = { editingNoteKey = null },
        onDismissJump = { showSurahJuzJump = false },
        onSelectJuzFromJump = { juz ->
            selectedJuzNumber = juz
            surahQuery = ""
            showSurahJuzJump = false
        },
        onSelectSurahFromJump = { surah ->
            jumpToSurahAndRuku(surah.nameEnglish)
            showSurahJuzJump = false
        }
    )
}
