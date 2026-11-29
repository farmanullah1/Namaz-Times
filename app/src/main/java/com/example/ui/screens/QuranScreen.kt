package com.example.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.DualProgressRing
import com.example.core.design.EmptyState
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

private enum class QuranRukuFilter(val tagKey: String) {
    ALL("all"),
    BOOKMARKED("bookmarked"),
    WITH_NOTES("notes")
}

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
    var activeFilter by remember { mutableStateOf(QuranRukuFilter.ALL) }
    var expandedSurahNumber by remember { mutableStateOf<Int?>(null) }
    var showJuzMatrix by remember { mutableStateOf(false) }
    var showSavedNotesCard by remember { mutableStateOf(false) }
    var showSurahJuzJump by remember { mutableStateOf(false) }
    var editingNoteTarget by remember { mutableStateOf<Triple<String, SurahInfo, Int>?>(null) }

    PredictiveBackHandler(enabled = surahQuery.isNotBlank()) { progress ->
        try {
            progress.collect { }
            surahQuery = ""
        } catch (_: kotlinx.coroutines.CancellationException) {
        }
    }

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
    val visibleSurahs = remember(selectedJuzNumber, surahQuery, activeFilter, bookmarkedKeys, rukuNotes) {
        val needle = surahQuery.trim()
        val baseList = when {
            needle.isNotEmpty() -> {
                val juzMatch = Regex("^juz\\s*(\\d+)$", RegexOption.IGNORE_CASE).matchEntire(needle)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull()
                QuranStructureData.surahs.filter { surah ->
                    surah.nameEnglish.contains(needle, ignoreCase = true) ||
                        surah.nameArabic.contains(needle, ignoreCase = true) ||
                        surah.number.toString() == needle ||
                        (juzMatch != null && surah.juzNumber == juzMatch) ||
                        rukuNotes.entries.any { (key, note) ->
                            key.startsWith("${surah.nameEnglish}:") &&
                                note.contains(needle, ignoreCase = true)
                        }
                }
            }
            activeFilter != QuranRukuFilter.ALL -> QuranStructureData.surahs
            else -> QuranStructureData.surahsForJuz(selectedJuzNumber)
        }
        when (activeFilter) {
            QuranRukuFilter.ALL -> baseList
            QuranRukuFilter.BOOKMARKED -> baseList.filter { surah ->
                bookmarkedKeys.any { it.startsWith("${surah.nameEnglish}:") }
            }
            QuranRukuFilter.WITH_NOTES -> baseList.filter { surah ->
                rukuNotes.entries.any { (key, note) ->
                    key.startsWith("${surah.nameEnglish}:") && note.isNotBlank()
                }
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
                compactListState.animateScrollToItem(index = 5 + surahOffsetInJuz)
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
                compactListState.animateScrollToItem(index = 5 + surahOffsetInJuz)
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, c.glassBorder, RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_quran_hero),
                        contentDescription = "Quran sanctuary lantern and emerald arch illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x48071A13),
                                        Color(0xBA071A13)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAILY TILAWAT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFF6E7B4)
                            )
                            Text(
                                text = snapshot.todayDateKey.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFAF6EB)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (snapshot.streak > 0) Color(0xCC0D4E38) else Color(0x99161B1A),
                            border = BorderStroke(
                                1.dp,
                                if (snapshot.streak > 0) Color(0x88E6B84C) else Color(0x55FFFFFF)
                            )
                        ) {
                            Text(
                                text = "${snapshot.streak} day streak",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFAF6EB)
                            )
                        }
                    }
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
                QuranPaceTrendCard(
                    recentDays = snapshot.recentDays,
                    dailyGoal = settings.dailyGoal,
                    colorBlindSafe = state.settings.colorBlindSafeMarkers
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle(
                            "Ruku checklist · ${snapshot.totalCompleted} of ${QuranStructureData.TOTAL_RUKUS} read",
                            modifier = Modifier.weight(1f)
                        )
                        GlassChip(
                            label = "Jump: Surah / Juz",
                            onClick = { showSurahJuzJump = true },
                            modifier = Modifier.testTag("quran_quick_jump_button")
                        )
                    }
                    JuzProgressGridCard(
                        juzProgress = juzProgressList,
                        selectedJuzNumber = selectedJuzNumber,
                        expanded = showJuzMatrix,
                        colorBlindSafe = state.settings.colorBlindSafeMarkers,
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
                        label = { Text("Search Surah, Juz (e.g. Juz 30), or reflection note") },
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuranRukuFilter.entries.forEach { filter ->
                            val label = when (filter) {
                                QuranRukuFilter.ALL -> stringResource(R.string.quran_filter_all)
                                QuranRukuFilter.BOOKMARKED -> stringResource(R.string.quran_filter_bookmarked)
                                QuranRukuFilter.WITH_NOTES -> stringResource(R.string.quran_filter_notes)
                            }
                            GlassFilterChip(
                                label = label,
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                modifier = Modifier.testTag("quran_filter_${filter.tagKey}")
                            )
                        }
                    }
                    if (surahQuery.isBlank() && activeFilter == QuranRukuFilter.ALL) {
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
                        EmptyState(
                            title = "No matching Surah",
                            body = if (activeFilter != QuranRukuFilter.ALL && surahQuery.isBlank()) {
                                "No Surahs match the active filter yet. Bookmark a Ruku or add a reflection note first."
                            } else {
                                "No Surah, Juz, or reflection note matches \"$surahQuery\"."
                            },
                            actionLabel = "Reset filters",
                            onAction = {
                                surahQuery = ""
                                activeFilter = QuranRukuFilter.ALL
                            },
                            icon = Icons.Outlined.Search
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
                QuranPaceTrendCard(
                    recentDays = snapshot.recentDays,
                    dailyGoal = settings.dailyGoal,
                    colorBlindSafe = state.settings.colorBlindSafeMarkers
                )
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitle(
                                "Ruku checklist · ${snapshot.totalCompleted} of ${QuranStructureData.TOTAL_RUKUS} read",
                                Modifier.padding(top = 0.dp).weight(1f)
                            )
                            GlassChip(
                                label = "Jump: Surah / Juz",
                                onClick = { showSurahJuzJump = true },
                                modifier = Modifier.testTag("quran_quick_jump_button_wide")
                            )
                        }
                        JuzProgressGridCard(
                            juzProgress = juzProgressList,
                            selectedJuzNumber = selectedJuzNumber,
                            expanded = showJuzMatrix,
                            colorBlindSafe = state.settings.colorBlindSafeMarkers,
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
                            label = { Text("Search Surah, Juz (e.g. Juz 30), or reflection note") },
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranRukuFilter.entries.forEach { filter ->
                                val label = when (filter) {
                                    QuranRukuFilter.ALL -> stringResource(R.string.quran_filter_all)
                                    QuranRukuFilter.BOOKMARKED -> stringResource(R.string.quran_filter_bookmarked)
                                    QuranRukuFilter.WITH_NOTES -> stringResource(R.string.quran_filter_notes)
                                }
                                GlassFilterChip(
                                    label = label,
                                    selected = activeFilter == filter,
                                    onClick = { activeFilter = filter },
                                    modifier = Modifier.testTag("quran_filter_${filter.tagKey}")
                                )
                            }
                        }
                        if (surahQuery.isBlank() && activeFilter == QuranRukuFilter.ALL) {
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
                            EmptyState(
                                title = "No matching Surah",
                                body = if (activeFilter != QuranRukuFilter.ALL && surahQuery.isBlank()) {
                                    "No Surahs match the active filter yet. Bookmark a Ruku or add a reflection note first."
                                } else {
                                    "No Surah, Juz, or reflection note matches \"$surahQuery\"."
                                },
                                actionLabel = "Reset filters",
                                onAction = {
                                    surahQuery = ""
                                    activeFilter = QuranRukuFilter.ALL
                                },
                                icon = Icons.Outlined.Search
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
            recentDays = snapshot.recentDays,
            dailyGoal = settings.dailyGoal,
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

    if (showSurahJuzJump) {
        SurahJuzJumpDialog(
            selectedJuzNumber = selectedJuzNumber,
            onSelectJuz = { juz ->
                selectedJuzNumber = juz
                surahQuery = ""
                showSurahJuzJump = false
            },
            onSelectSurah = { surah ->
                jumpToSurahAndRuku(surah.nameEnglish)
                showSurahJuzJump = false
            },
            onDismiss = { showSurahJuzJump = false }
        )
    }
}

