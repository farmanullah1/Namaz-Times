package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassChip
import com.example.core.design.LocalAppColors
import com.example.core.design.SectionTitle
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo
import com.example.ui.AppViewModel
import java.time.LocalDate

@Composable
internal fun QuranChecklistSummaryHeader(
    totalCompleted: Int,
    juzProgressList: List<QuranStructureData.JuzProgress>,
    selectedJuzNumber: Int,
    showJuzMatrix: Boolean,
    colorBlindSafe: Boolean,
    nextUnreadTarget: QuranStructureData.UnreadRukuTarget?,
    bookmarkedKeys: Set<String>,
    rukuNotes: Map<String, String>,
    showSavedNotesCard: Boolean,
    quickJumpTag: String,
    titleTopZero: Boolean,
    onOpenQuickJump: () -> Unit,
    onToggleJuzMatrix: () -> Unit,
    onSelectJuz: (Int) -> Unit,
    onJumpNextUnread: () -> Unit,
    onToggleSavedNotes: () -> Unit,
    onJumpToRukuKey: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(
                "Ruku checklist · $totalCompleted of ${QuranStructureData.TOTAL_RUKUS} read",
                modifier = (if (titleTopZero) Modifier.padding(top = 0.dp) else Modifier).weight(1f)
            )
            GlassChip(
                label = "Jump: Surah / Juz",
                onClick = onOpenQuickJump,
                modifier = Modifier.testTag(quickJumpTag)
            )
        }
        JuzProgressGridCard(
            juzProgress = juzProgressList,
            selectedJuzNumber = selectedJuzNumber,
            expanded = showJuzMatrix,
            colorBlindSafe = colorBlindSafe,
            onToggleExpanded = onToggleJuzMatrix,
            onSelectJuz = onSelectJuz
        )
        NextUnreadBar(target = nextUnreadTarget, onJump = onJumpNextUnread)
        if (bookmarkedKeys.isNotEmpty() || rukuNotes.isNotEmpty()) {
            SavedBookmarksNotesCard(
                bookmarkedKeys = bookmarkedKeys,
                rukuNotes = rukuNotes,
                expanded = showSavedNotesCard,
                onToggleExpanded = onToggleSavedNotes,
                onJumpToRukuKey = onJumpToRukuKey
            )
        }
    }
}

@Composable
internal fun QuranEmptyFilterCard(
    surahQuery: String,
    activeFilter: QuranRukuFilter,
    onReset: () -> Unit
) {
    FrostedCard {
        EmptyState(
            title = "No matching Surah",
            body = if (activeFilter != QuranRukuFilter.ALL && surahQuery.isBlank()) {
                "No Surahs match the active filter yet."
            } else {
                "No Surah, Juz, or reflection note matches \"$surahQuery\"."
            },
            actionLabel = "Reset filters",
            onAction = onReset,
            icon = Icons.Outlined.Search
        )
    }
}

@Composable
internal fun QuranModalsHost(
    snapshot: QuranSnapshot,
    dailyGoal: Int,
    selectedJuzNumber: Int,
    rukuNotes: Map<String, String>,
    showKhatamCalculator: Boolean,
    showAddDialog: Boolean,
    showCorrectDialog: LocalDate?,
    showSurplusConfirm: Boolean,
    editingNoteTarget: Triple<String, SurahInfo, Int>?,
    showSurahJuzJump: Boolean,
    viewModel: AppViewModel,
    onDismissKhatam: () -> Unit,
    onDismissAdd: () -> Unit,
    onDismissCorrect: () -> Unit,
    onDismissSurplus: () -> Unit,
    onDismissNote: () -> Unit,
    onDismissJump: () -> Unit,
    onSelectJuzFromJump: (Int) -> Unit,
    onSelectSurahFromJump: (SurahInfo) -> Unit
) {
    val c = LocalAppColors.current

    if (showKhatamCalculator) {
        KhatamPaceDialog(
            totalCompleted = snapshot.totalCompleted,
            recentDays = snapshot.recentDays,
            dailyGoal = dailyGoal,
            onDismiss = onDismissKhatam,
            onApplyTarget = { targetDate ->
                viewModel.setKhatamTargetDate(targetDate)
                onDismissKhatam()
            }
        )
    }
    if (showAddDialog) {
        AddReadingDialog(
            onDismiss = onDismissAdd,
            onSave = { count, surah, rukuNumber, note ->
                viewModel.addQuranRukus(count, surah, rukuNumber, note)
                onDismissAdd()
            }
        )
    }
    showCorrectDialog?.let { date ->
        CorrectDayDialog(
            date = date,
            currentTotal = if (date == snapshot.todayDateKey) snapshot.completedToday
            else snapshot.recentDays.firstOrNull { it.dateKey == date }?.completedRukus ?: 0,
            onDismiss = onDismissCorrect,
            onSave = { total, reason ->
                viewModel.correctQuranDay(date, total, reason)
                onDismissCorrect()
            }
        )
    }
    if (showSurplusConfirm) {
        GlassAlertDialog(
            onDismissRequest = onDismissSurplus,
            title = { Text("Enable surplus credit?", color = c.textPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Reading above your daily target will reduce the target on later days until the credit is used. " +
                            "Missed days still add backlog. This does not delete any recorded Ruku.",
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setQuranSurplus(true)
                    onDismissSurplus()
                }) { Text("Enable", color = c.accentInk) }
            },
            dismissButton = { TextButton(onClick = onDismissSurplus) { Text("Cancel", color = c.textSecondary) } }
        )
    }
    editingNoteTarget?.let { (key, surah, rukuNum) ->
        RukuNoteDialog(
            title = "${surah.nameEnglish} · Ruku $rukuNum",
            initialNote = rukuNotes[key].orEmpty(),
            onDismiss = onDismissNote,
            onSave = { updated ->
                viewModel.saveRukuNote(key, updated)
                onDismissNote()
            }
        )
    }
    if (showSurahJuzJump) {
        SurahJuzJumpDialog(
            selectedJuzNumber = selectedJuzNumber,
            onSelectJuz = onSelectJuzFromJump,
            onSelectSurah = onSelectSurahFromJump,
            onDismiss = onDismissJump
        )
    }
}
