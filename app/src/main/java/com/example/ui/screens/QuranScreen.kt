package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AnimatedCheck
import com.example.core.design.AppLayout
import com.example.core.design.DualProgressRing
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.Pill
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.core.design.TabHeader
import com.example.core.design.TimeEntryField
import com.example.core.design.pressScale
import com.example.domain.model.QuranResetRule
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo
import com.example.domain.model.WallClock
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.launch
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
    val motion = LocalMotion.current
    val haptic = LocalHapticFeedback.current
    val snapshot = state.quran
    val settings = state.settings.quran
    var showAddDialog by remember { mutableStateOf(false) }
    var showCorrectDialog by remember { mutableStateOf<LocalDate?>(null) }
    var showSurplusConfirm by remember { mutableStateOf(false) }
    var showKhatamCalculator by remember { mutableStateOf(false) }
    var selectedJuzNumber by remember { mutableIntStateOf(1) }
    var surahQuery by remember { mutableStateOf("") }
    var expandedSurahNumber by remember { mutableStateOf<Int?>(null) }
    var showJuzMatrix by remember { mutableStateOf(false) }
    var showSavedNotesCard by remember { mutableStateOf(false) }
    var editingNoteTarget by remember { mutableStateOf<Triple<String, SurahInfo, Int>?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val compactListState = rememberLazyListState()
    val tabletListState = rememberLazyListState()

    val bookmarkedKeys = state.settings.bookmarkedRukuKeys
    val rukuNotes = state.settings.rukuNotes

    val juzProgressList = remember(state.markedRukuKeys) {
        QuranStructureData.computeJuzProgress(state.markedRukuKeys)
    }
    val nextUnreadTarget = remember(state.markedRukuKeys) {
        QuranStructureData.findFirstUnreadRuku(state.markedRukuKeys)
    }
    val visibleSurahs = remember(selectedJuzNumber, surahQuery) {
        val needle = surahQuery.trim()
        if (needle.isEmpty()) {
            QuranStructureData.surahsForJuz(selectedJuzNumber)
        } else {
            QuranStructureData.surahs.filter { surah ->
                surah.nameEnglish.contains(needle, ignoreCase = true) ||
                    surah.nameArabic.contains(needle, ignoreCase = true) ||
                    surah.number.toString() == needle
            }
        }
    }

    var goalText by remember(settings.dailyGoal) { mutableStateOf(settings.dailyGoal.toString()) }
    var customResetText by remember(settings.customResetTime) { mutableStateOf(WallClock.format(settings.customResetTime) ?: "00:00") }

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    fun jumpToSurahAndRuku(surahName: String) {
        val surah = QuranStructureData.surahs.firstOrNull { it.nameEnglish == surahName } ?: return
        surahQuery = ""
        selectedJuzNumber = surah.juzNumber
        expandedSurahNumber = surah.number
        val targetList = QuranStructureData.surahsForJuz(surah.juzNumber)
        val surahOffsetInJuz = targetList.indexOfFirst { it.number == surah.number }.coerceAtLeast(0)
        coroutineScope.launch {
            if (isCompact) {
                compactListState.animateScrollToItem(index = 4 + surahOffsetInJuz)
            } else {
                tabletListState.animateScrollToItem(index = 3 + surahOffsetInJuz)
            }
        }
    }

    fun jumpToNextUnread() {
        val target = nextUnreadTarget ?: return
        val targetJuz = QuranStructureData.juzForGlobalRuku(target.globalRukuIndex)
        surahQuery = ""
        selectedJuzNumber = targetJuz
        expandedSurahNumber = target.surah.number
        val targetList = QuranStructureData.surahsForJuz(targetJuz)
        val surahOffsetInJuz = targetList.indexOfFirst { it.number == target.surah.number }.coerceAtLeast(0)
        coroutineScope.launch {
            if (isCompact) {
                compactListState.animateScrollToItem(index = 4 + surahOffsetInJuz)
            } else {
                tabletListState.animateScrollToItem(index = 3 + surahOffsetInJuz)
            }
        }
    }

    @Composable
    fun HeroRingCard() {
        val goalMet = snapshot.target > 0 && snapshot.completedToday >= snapshot.target
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassChip(
                        label = snapshot.todayDateKey.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
                    )
                    GlassChip(
                        label = "${snapshot.streak} day streak",
                        selected = snapshot.streak > 0
                    )
                }

                DualProgressRing(
                    todayCompleted = snapshot.completedToday,
                    todayTarget = snapshot.target,
                    totalCompleted = snapshot.totalCompleted,
                    totalRukus = QuranStructureData.TOTAL_RUKUS,
                    sizeDp = 220.dp
                )

                AnimatedVisibility(
                    visible = goalMet,
                    enter = fadeIn(tween(motion.ms(Motion.ELEMENT))),
                    exit = fadeOut(tween(motion.ms(Motion.MICRO)))
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = c.success.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, c.success.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                            Text(
                                "Today's Ruku goal complete",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.success
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LabeledValue("Remaining", "${snapshot.remainingToday}")
                    LabeledValue("Backlog", "${snapshot.backlog}")
                    LabeledValue("Surplus", "${snapshot.surplusCredit}")
                    LabeledValue("Total Read", "${snapshot.totalCompleted}/${QuranStructureData.TOTAL_RUKUS}")
                }

                val plusOneSource = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(10.dp, CircleShape)
                            .pressScale(plusOneSource)
                            .clip(CircleShape)
                            .background(c.accent)
                            .clickable(
                                interactionSource = plusOneSource,
                                indication = null,
                                role = Role.Button
                            ) {
                                if (state.settings.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                viewModel.quickAddRukus(1)
                            }
                            .testTag("quran_add_one_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Add, contentDescription = "Add 1 Ruku", tint = c.onAccent, modifier = Modifier.size(26.dp))
                            Text("+1 Ruku", style = MaterialTheme.typography.labelSmall, color = c.onAccent, fontWeight = FontWeight.Bold)
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassChip(
                                label = "+2",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.quickAddRukus(2) }
                            )
                            GlassChip(
                                label = "+3",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.quickAddRukus(3) }
                            )
                            GlassChip(
                                label = "+4",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.quickAddRukus(4) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassChip(
                                label = "-1 Undo",
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.undoLastRuku() }
                            )
                            GlassChip(
                                label = "Custom",
                                modifier = Modifier.weight(1f),
                                onClick = { showAddDialog = true }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryGlassButton(
                        text = "Khatam Pace",
                        icon = Icons.Filled.Flag,
                        onClick = { showKhatamCalculator = true },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryGlassButton(
                        text = "Correct Total",
                        onClick = { showCorrectDialog = snapshot.todayDateKey },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (snapshot.resetExplanation.isNotBlank()) {
                    Text(
                        snapshot.resetExplanation,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        }
    }

    @Composable
    fun LedgerSettingsCard() {
        var goalError by remember { mutableStateOf<String?>(null) }
        var resetError by remember { mutableStateOf<String?>(null) }
        val goalParsed = goalText.toIntOrNull()
        val goalInvalid = goalText.isBlank() || goalParsed == null || goalParsed !in 0..50
        val resetInvalid = customResetText.isNotBlank() && WallClock.parse(customResetText) == null

        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Daily Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = goalText,
                        onValueChange = {
                            goalText = it.filter { char -> char.isDigit() }.take(2)
                            goalError = null
                        },
                        label = { Text("Rukus per day") },
                        isError = goalInvalid || goalError != null,
                        supportingText = if (goalInvalid) { { Text("0–50") } } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryGlassButton("Save", onClick = {
                        val goal = goalText.toIntOrNull()
                        if (goal == null || goal !in 0..50) {
                            goalError = "Enter a daily goal between 0 and 50 Rukus."
                            return@SecondaryGlassButton
                        }
                        goalError = null
                        viewModel.updateQuranSettings(settings.copy(dailyGoal = goal))
                    }, modifier = Modifier.weight(0.6f))
                }
                goalError?.let { msg ->
                    ErrorBanner(
                        title = "Invalid daily goal",
                        message = msg,
                        onDismiss = { goalError = null }
                    )
                }
                Text(
                    "Goal updates apply from the next reading day, keeping today's target stable.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )

                SettingSwitchRow(
                    title = "Carry surplus credit",
                    subtitle = "Reading above target reduces future targets. Missed days still accrue backlog.",
                    checked = settings.surplusCreditEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !settings.surplusCreditEnabled) showSurplusConfirm = true
                        else viewModel.setQuranSurplus(false)
                    }
                )

                Text("Reading day starts at", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuranResetRule.entries.forEach { rule ->
                        GlassFilterChip(
                            label = rule.title,
                            selected = settings.resetRule == rule,
                            onClick = { viewModel.updateQuranSettings(settings.copy(resetRule = rule)) }
                        )
                    }
                }
                if (settings.resetRule == QuranResetRule.CUSTOM_TIME) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeEntryField(
                            label = "Reset time",
                            value = customResetText,
                            onValueChange = {
                                customResetText = it ?: ""
                                resetError = null
                            },
                            isError = resetInvalid || resetError != null,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryGlassButton("Apply", onClick = {
                            val parsed = WallClock.parse(customResetText)
                            if (parsed == null) {
                                resetError = "Enter a valid 24-hour time such as 00:00 or 05:30."
                                return@SecondaryGlassButton
                            }
                            resetError = null
                            viewModel.setQuranCustomResetTime(parsed)
                        }, modifier = Modifier.weight(0.5f))
                    }
                    resetError?.let { msg ->
                        ErrorBanner(
                            title = "Invalid reset time",
                            message = msg,
                            onDismiss = { resetError = null }
                        )
                    }
                }
            }
        }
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
                    title = "Quran",
                    arabicTitle = "القرآن",
                    subtitle = "Daily Ruku tracker & Khatam planner"
                )
            }
            item { HeroRingCard() }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Ruku checklist · ${snapshot.totalCompleted} of ${QuranStructureData.TOTAL_RUKUS} read")
                    JuzProgressGridCard(
                        juzProgress = juzProgressList,
                        selectedJuzNumber = selectedJuzNumber,
                        expanded = showJuzMatrix,
                        onToggleExpanded = { showJuzMatrix = !showJuzMatrix },
                        onSelectJuz = { juz ->
                            selectedJuzNumber = juz
                            surahQuery = ""
                        }
                    )
                    NextUnreadBar(
                        target = nextUnreadTarget,
                        onJump = ::jumpToNextUnread
                    )
                    if (bookmarkedKeys.isNotEmpty() || rukuNotes.isNotEmpty()) {
                        SavedBookmarksNotesCard(
                            bookmarkedKeys = bookmarkedKeys,
                            rukuNotes = rukuNotes,
                            expanded = showSavedNotesCard,
                            onToggleExpanded = { showSavedNotesCard = !showSavedNotesCard },
                            onJumpToRukuKey = { key ->
                                val surahName = key.substringBefore(':')
                                jumpToSurahAndRuku(surahName)
                            }
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = surahQuery,
                        onValueChange = { surahQuery = it },
                        label = { Text("Search Surah by name or number") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
                        trailingIcon = {
                            if (surahQuery.isNotEmpty()) {
                                IconButton(onClick = { surahQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear Surah search", tint = c.textSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quran_surah_search")
                    )
                    if (surahQuery.isBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranStructureData.juzList.forEach { juz ->
                                val isSelected = juz.number == selectedJuzNumber
                                GlassFilterChip(
                                    label = "Juz ${juz.number}",
                                    subLabel = juz.nameArabic,
                                    selected = isSelected,
                                    onClick = { selectedJuzNumber = juz.number }
                                )
                            }
                        }
                    }
                }
            }
            if (visibleSurahs.isEmpty()) {
                item {
                    FrostedCard {
                        Text(
                            "No Surah matches \"$surahQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }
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
                            val key = "${surah.nameEnglish}:$rukuNum"
                            editingNoteTarget = Triple(key, surah, rukuNum)
                        }
                    )
                }
            }
            if (state.quranSessionsToday.isNotEmpty()) {
                item { SectionTitle("Today's recorded sessions") }
                items(state.quranSessionsToday, key = { it.id }) { session ->
                    FrostedCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
            item { LedgerSettingsCard() }
            if (snapshot.recentDays.isNotEmpty()) {
                item { SectionTitle("Recent reading days") }
                items(snapshot.recentDays, key = { it.dateKey }) { day ->
                    FrostedCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                            if (day.targetSatisfied) Pill("Met", color = c.accent) else Pill("Missed")
                            TextButton(onClick = { showCorrectDialog = day.dateKey }) { Text("Correct", color = c.accent) }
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
                    title = "Quran",
                    arabicTitle = "القرآن",
                    subtitle = "Daily Ruku tracker & Khatam planner"
                )
                HeroRingCard()
                LedgerSettingsCard()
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle("Ruku checklist · ${snapshot.totalCompleted} of ${QuranStructureData.TOTAL_RUKUS} read", Modifier.padding(top = 0.dp))
                        JuzProgressGridCard(
                            juzProgress = juzProgressList,
                            selectedJuzNumber = selectedJuzNumber,
                            expanded = showJuzMatrix,
                            onToggleExpanded = { showJuzMatrix = !showJuzMatrix },
                            onSelectJuz = { juz ->
                                selectedJuzNumber = juz
                                surahQuery = ""
                            }
                        )
                        NextUnreadBar(
                            target = nextUnreadTarget,
                            onJump = ::jumpToNextUnread
                        )
                        if (bookmarkedKeys.isNotEmpty() || rukuNotes.isNotEmpty()) {
                            SavedBookmarksNotesCard(
                                bookmarkedKeys = bookmarkedKeys,
                                rukuNotes = rukuNotes,
                                expanded = showSavedNotesCard,
                                onToggleExpanded = { showSavedNotesCard = !showSavedNotesCard },
                                onJumpToRukuKey = { key ->
                                    val surahName = key.substringBefore(':')
                                    jumpToSurahAndRuku(surahName)
                                }
                            )
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassOutlinedTextField(
                            value = surahQuery,
                            onValueChange = { surahQuery = it },
                            label = { Text("Search Surah by name or number") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
                            trailingIcon = {
                                if (surahQuery.isNotEmpty()) {
                                    IconButton(onClick = { surahQuery = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear Surah search", tint = c.textSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_surah_search_wide")
                        )
                        if (surahQuery.isBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuranStructureData.juzList.forEach { juz ->
                                    val isSelected = juz.number == selectedJuzNumber
                                    GlassFilterChip(
                                        label = "Juz ${juz.number}",
                                        subLabel = juz.nameArabic,
                                        selected = isSelected,
                                        onClick = { selectedJuzNumber = juz.number }
                                    )
                                }
                            }
                        }
                    }
                }
                if (visibleSurahs.isEmpty()) {
                    item {
                        FrostedCard {
                            Text(
                                "No Surah matches \"$surahQuery\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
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
                                val key = "${surah.nameEnglish}:$rukuNum"
                                editingNoteTarget = Triple(key, surah, rukuNum)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showKhatamCalculator) {
        KhatamPaceDialog(
            totalCompleted = snapshot.totalCompleted,
            onDismiss = { showKhatamCalculator = false },
            onApplyTarget = { targetDate ->
                viewModel.setKhatamTargetDate(targetDate)
                showKhatamCalculator = false
            }
        )
    }

    if (showAddDialog) {
        AddReadingDialog(
            onDismiss = { showAddDialog = false },
            onSave = { count, surah, rukuNumber, note ->
                viewModel.addQuranRukus(count, surah, rukuNumber, note)
                showAddDialog = false
            }
        )
    }

    showCorrectDialog?.let { date ->
        CorrectDayDialog(
            date = date,
            currentTotal = if (date == snapshot.todayDateKey) {
                snapshot.completedToday
            } else {
                snapshot.recentDays.firstOrNull { it.dateKey == date }?.completedRukus ?: 0
            },
            onDismiss = { showCorrectDialog = null },
            onSave = { total, reason ->
                viewModel.correctQuranDay(date, total, reason)
                showCorrectDialog = null
            }
        )
    }

    if (showSurplusConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showSurplusConfirm = false },
            title = { Text("Enable surplus credit?", color = c.textPrimary) },
            text = {
                Text(
                    "Reading above your daily target will reduce the target on later days until the credit is used. " +
                        "Missed days still add backlog. This does not delete any recorded Ruku.",
                    color = c.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setQuranSurplus(true)
                    showSurplusConfirm = false
                }) { Text("Enable", color = c.accent) }
            },
            dismissButton = { TextButton(onClick = { showSurplusConfirm = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    editingNoteTarget?.let { (key, surah, rukuNum) ->
        RukuNoteDialog(
            title = "${surah.nameEnglish} · Ruku $rukuNum",
            initialNote = rukuNotes[key].orEmpty(),
            onDismiss = { editingNoteTarget = null },
            onSave = { updated ->
                viewModel.saveRukuNote(key, updated)
                editingNoteTarget = null
            }
        )
    }
}

@Composable
private fun NextUnreadBar(
    target: QuranStructureData.UnreadRukuTarget?,
    onJump: () -> Unit
) {
    val c = LocalAppColors.current
    GlassCard(
        onClick = { if (target != null) onJump() },
        contentPadding = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_jump_next_unread")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (target != null) c.accentSoft else c.success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (target != null) Icons.Filled.PlayArrow else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (target != null) c.accent else c.success,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (target != null) "Jump to next unread" else "Complete Khatam achieved",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    text = if (target != null) {
                        val targetJuz = QuranStructureData.juzForGlobalRuku(target.globalRukuIndex)
                        "Juz $targetJuz · ${target.surah.nameEnglish} · Ruku ${target.rukuInSurah}"
                    } else {
                        "All 558 Rukus are checked off."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.textSecondary
                )
            }
            if (target != null) {
                Pill("Go", color = c.accent, background = c.accentSoft)
            }
        }
    }
}

@Composable
private fun JuzProgressGridCard(
    juzProgress: List<QuranStructureData.JuzProgress>,
    selectedJuzNumber: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectJuz: (Int) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val completedJuzCount = remember(juzProgress) { juzProgress.count { it.isComplete } }
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpanded() }
                    .testTag("quran_juz_grid_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "30-Juz progress overview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        "$completedJuzCount / 30 Juz complete · tap any cell to jump",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = c.textSecondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse Juz grid" else "Expand Juz grid",
                    tint = c.textSecondary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    juzProgress.chunked(6).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { entry ->
                                val isSelected = entry.juz.number == selectedJuzNumber
                                val bgColor = when {
                                    entry.isComplete -> c.success.copy(alpha = 0.22f)
                                    isSelected -> c.accentSoft
                                    entry.completedRukus > 0 -> c.accent.copy(alpha = 0.08f)
                                    else -> c.glassSurfaceStrong
                                }
                                val borderColor = when {
                                    isSelected -> c.accent
                                    entry.isComplete -> c.success.copy(alpha = 0.5f)
                                    else -> c.glassBorder
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bgColor,
                                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                                    onClick = { onSelectJuz(entry.juz.number) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${entry.juz.number}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = when {
                                                entry.isComplete -> c.success
                                                isSelected -> c.accent
                                                else -> c.textPrimary
                                            },
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${entry.completedRukus}/${entry.totalRukus}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = c.textSecondary,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 3.dp)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(c.glassBorder)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(entry.fraction)
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (entry.isComplete) c.success else c.accent)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedBookmarksNotesCard(
    bookmarkedKeys: Set<String>,
    rukuNotes: Map<String, String>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onJumpToRukuKey: (String) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val combinedKeys = remember(bookmarkedKeys, rukuNotes) {
        (bookmarkedKeys + rukuNotes.keys).distinct().sorted()
    }
    FrostedCard(modifier = Modifier.testTag("quran_saved_notes_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpanded() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Saved bookmarks & reflection notes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        "${bookmarkedKeys.size} bookmark(s) · ${rukuNotes.size} note(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = c.textSecondary
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    combinedKeys.forEach { key ->
                        val note = rukuNotes[key]
                        val bookmarked = bookmarkedKeys.contains(key)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.glassSurfaceStrong,
                            border = BorderStroke(1.dp, c.glassBorder),
                            onClick = { onJumpToRukuKey(key) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (bookmarked) {
                                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = key.replace(":", " · Ruku "),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textPrimary
                                    )
                                    if (!note.isNullOrBlank()) {
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }
                                Pill("Jump", color = c.accent, background = c.accentSoft)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RukuNoteDialog(
    title: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val c = LocalAppColors.current
    var text by remember(initialNote) { mutableStateOf(initialNote) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reflection note", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.accent)
                GlassOutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Your note or tafsir takeaway") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text(if (text.isBlank()) "Clear" else "Save", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}

@Composable
private fun SurahRukuCard(
    surah: SurahInfo,
    markedKeys: Set<String>,
    bookmarkedKeys: Set<String>,
    rukuNotes: Map<String, String>,
    hapticsEnabled: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleRuku: (Int, Boolean) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onEditNote: (Int) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val haptic = LocalHapticFeedback.current
    val completedCount = remember(markedKeys, surah) {
        (1..surah.rukusCount).count { rukuNum ->
            markedKeys.contains("${surah.nameEnglish}:$rukuNum")
        }
    }
    val surahBookmarkCount = remember(bookmarkedKeys, surah) {
        (1..surah.rukusCount).count { rukuNum ->
            bookmarkedKeys.contains("${surah.nameEnglish}:$rukuNum")
        }
    }
    val surahNoteCount = remember(rukuNotes, surah) {
        (1..surah.rukusCount).count { rukuNum ->
            !rukuNotes["${surah.nameEnglish}:$rukuNum"].isNullOrBlank()
        }
    }
    val allDone = completedCount >= surah.rukusCount

    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${surah.number}. ${surah.nameEnglish}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            surah.nameArabic,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = c.accent
                        )
                    }
                    Text(
                        "$completedCount / ${surah.rukusCount} Rukus completed · Juz ${surah.juzNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (allDone) c.success else c.textSecondary
                    )
                }

                if (surahBookmarkCount > 0 || surahNoteCount > 0) {
                    Row(
                        modifier = Modifier.padding(end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (surahBookmarkCount > 0) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = "$surahBookmarkCount bookmarked Ruku",
                                tint = c.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (surahNoteCount > 0) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = "$surahNoteCount reflection notes",
                                tint = c.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onToggleExpand, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = c.textSecondary
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (rukuNum in 1..surah.rukusCount) {
                        val key = "${surah.nameEnglish}:$rukuNum"
                        val isChecked = markedKeys.contains(key)
                        val isBookmarked = bookmarkedKeys.contains(key)
                        val noteText = rukuNotes[key]
                        val globalIndex = surah.startGlobalRuku + rukuNum - 1

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isChecked) c.accentSoft else c.glassSurfaceStrong)
                                .border(
                                    1.dp,
                                    if (isChecked) c.accent.copy(alpha = 0.45f) else c.glassBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(role = Role.Checkbox) {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleRuku(rukuNum, !isChecked)
                                }
                                .semantics {
                                    stateDescription = if (isChecked) "Read" else "Unread"
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedCheck(checked = isChecked, size = 30.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Ruku $rukuNum",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Ruku #$globalIndex of ${QuranStructureData.TOTAL_RUKUS}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                                if (!noteText.isNullOrBlank()) {
                                    Text(
                                        noteText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.accent,
                                        maxLines = 2
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditNote(rukuNum) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = "Edit Ruku reflection note",
                                    tint = if (!noteText.isNullOrBlank()) c.accent else c.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onToggleBookmark(key) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark Ruku",
                                    tint = if (isBookmarked) c.accent else c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KhatamPaceDialog(
    totalCompleted: Int,
    onDismiss: () -> Unit,
    onApplyTarget: (LocalDate) -> Unit
) {
    val c = LocalAppColors.current
    val remaining = (QuranStructureData.TOTAL_RUKUS - totalCompleted).coerceAtLeast(1)
    var selectedDays by remember { mutableIntStateOf(30) }
    val targetDate = remember(selectedDays) { LocalDate.now().plusDays(selectedDays.toLong()) }
    val requiredPace = remember(selectedDays, remaining) {
        QuranStructureData.calculateRequiredPace(remaining, targetDate = targetDate)
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Khatam Target Calculator", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "You have $remaining Rukus remaining out of ${QuranStructureData.TOTAL_RUKUS}. Choose a timeframe to compute your daily pace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )

                Text("Target Duration", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                val presets = listOf(
                    30 to "30 Days (Ramadan)",
                    60 to "60 Days (2 Months)",
                    90 to "90 Days (Quarter)",
                    180 to "180 Days (Half Year)",
                    365 to "365 Days (1 Year)"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { (days, label) ->
                        val selected = selectedDays == days
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) c.accentSoft else c.glassSurface,
                            border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { selectedDays = days }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.textPrimary)
                                Pill("${QuranStructureData.calculateRequiredPace(remaining, targetDate = LocalDate.now().plusDays(days.toLong()))} / day", color = c.accent, background = c.accentSoft)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.accentSoft,
                    border = BorderStroke(1.dp, c.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Required Daily Pace",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        Text(
                            "$requiredPace Rukus / day",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = c.accent,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            "Khatam date: ${targetDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApplyTarget(targetDate) }) {
                Text("Set Goal ($requiredPace/day)", color = c.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

@Composable
private fun AddReadingDialog(
    onDismiss: () -> Unit,
    onSave: (Int, String?, Int?, String) -> Unit
) {
    val c = LocalAppColors.current
    var countText by remember { mutableStateOf("1") }
    var surah by remember { mutableStateOf("") }
    var rukuText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedCount = countText.toIntOrNull()
    val countInvalid = countText.isBlank() || parsedCount == null || parsedCount !in 1..50
    val parsedRuku = rukuText.takeIf { it.isNotBlank() }?.toIntOrNull()
    val rukuInvalid = rukuText.isNotBlank() && (parsedRuku == null || parsedRuku !in 1..QuranStructureData.TOTAL_RUKUS)

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Quran reading", color = c.textPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassOutlinedTextField(
                    value = countText,
                    onValueChange = {
                        countText = it.filter { char -> char.isDigit() }.take(2)
                        error = null
                    },
                    label = { Text("Rukus read") },
                    isError = countInvalid,
                    supportingText = if (countInvalid) { { Text("1 to 50 Rukus") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = surah,
                    onValueChange = { surah = it },
                    label = { Text("Surah (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = rukuText,
                    onValueChange = {
                        rukuText = it.filter { char -> char.isDigit() }.take(3)
                        error = null
                    },
                    label = { Text("Ruku number (optional)") },
                    isError = rukuInvalid,
                    supportingText = if (rukuInvalid) { { Text("1 to ${QuranStructureData.TOTAL_RUKUS}") } } else null,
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
                error?.let { msg ->
                    ErrorBanner(
                        title = "Check reading entry",
                        message = msg,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val count = countText.toIntOrNull()
                if (count == null || count !in 1..50) {
                    error = "Enter between 1 and 50 Rukus."
                    return@TextButton
                }
                if (rukuText.isNotBlank()) {
                    val ruku = rukuText.toIntOrNull()
                    if (ruku == null || ruku !in 1..QuranStructureData.TOTAL_RUKUS) {
                        error = "Ruku number must be between 1 and ${QuranStructureData.TOTAL_RUKUS}."
                        return@TextButton
                    }
                }
                onSave(count, surah.trim().takeIf { it.isNotEmpty() }, rukuText.toIntOrNull(), note.trim())
            }) { Text("Save", color = c.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

@Composable
private fun CorrectDayDialog(
    date: LocalDate,
    currentTotal: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    val c = LocalAppColors.current
    var totalText by remember { mutableStateOf(currentTotal.toString()) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val totalParsed = totalText.toIntOrNull()
    val totalInvalid = totalText.isBlank() || totalParsed == null || totalParsed !in 0..100

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct ${date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))}", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Recorded total: $currentTotal Ruku. Enter the corrected total for this day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                GlassOutlinedTextField(
                    value = totalText,
                    onValueChange = {
                        totalText = it.filter { char -> char.isDigit() }.take(3)
                        error = null
                    },
                    label = { Text("Corrected total") },
                    isError = totalInvalid,
                    supportingText = if (totalInvalid) { { Text("0 to 100") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        error = null
                    },
                    label = { Text("Reason (required)") },
                    isError = error != null && reason.isBlank(),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    ErrorBanner(
                        title = "Check correction",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val total = totalText.toIntOrNull()
                if (total == null || total !in 0..100) {
                    error = "Enter a total between 0 and 100."
                    return@TextButton
                }
                if (reason.isBlank()) {
                    error = "A correction needs a short reason."
                    return@TextButton
                }
                onSave(total, reason.trim())
            }) { Text("Save correction", color = c.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}
