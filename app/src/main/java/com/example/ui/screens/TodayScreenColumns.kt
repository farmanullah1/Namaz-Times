package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.QuickActionGrid
import com.example.core.design.StatusBanner
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.navigation.LocalContentPadding
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.ClockTick
import com.example.ui.computePrayerLoggingStreak
import com.example.ui.computeWeeklyPrayerCounts
import com.example.ui.today.DailyPrayerRhythmCard
import com.example.ui.today.DailyToolsDrawerCard
import com.example.ui.today.DevotionalQuickRow
import com.example.ui.today.FastingCompanionCard
import com.example.ui.today.JumuahChecklistCard
import com.example.ui.today.MultiMosqueComparisonStrip
import com.example.ui.today.NextPrayerHero
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.PrayerTimelineCard
import com.example.ui.today.PriorityBanner
import com.example.ui.today.SetupChecklistCard
import com.example.ui.today.SunnahWindowsCard
import com.example.ui.today.TodayHeader
import com.example.ui.today.TodayQasrCard
import kotlinx.coroutines.flow.StateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

internal class TodayContentActions(
    val onOpenPlaces: () -> Unit,
    val onOpenQuickSwitch: () -> Unit,
    val onOpenMosques: () -> Unit,
    val onOpenQibla: () -> Unit,
    val onOpenQuran: () -> Unit,
    val onOpenMarkDialog: () -> Unit,
    val onQuickAddRuku: () -> Unit,
    val onOpenSoundSheet: () -> Unit,
    val onOpenFiqhGuide: () -> Unit,
    val onOpenReliability: () -> Unit,
    val onDismissChecklist: () -> Unit,
    val onChecklistNotifications: () -> Unit,
    val onPrayerRowClick: (PrayerRowUi) -> Unit,
    val onTogglePrayed: (PrayerName, Boolean) -> Unit,
    val onCycleTheme: () -> Unit,
    val onOpenHijri: () -> Unit,
    val onOpenTasbih: () -> Unit,
    val onShareTimetable: () -> Unit,
    val onOpenMonthlyTimetable: () -> Unit,
    val onOpenAdhkar: () -> Unit,
    val onOpenNames99: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onToggleFastingMode: () -> Unit,
    val onToggleFastedToday: () -> Unit,
    val onToggleJumuahItem: (String) -> Unit,
    val onToggleCompactRows: () -> Unit,
    val onToggleTahajjudReminder: (Boolean) -> Unit,
    val onSelectComparisonMosque: (MosqueProfile) -> Unit,
    val onToggleToolsDrawer: () -> Unit,
    val onRetryErrorBanner: () -> Unit,
    val onDismissErrorBanner: () -> Unit
)

@Composable
internal fun TodayResponsiveColumns(
    state: AppUiState,
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    markedPrayers: Set<PrayerName>,
    banner: PriorityBanner?,
    clockTickFlow: StateFlow<ClockTick>?,
    isCompact: Boolean,
    actions: TodayContentActions
) {
    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val date = today?.today ?: LocalDate.now()
    val dateIso = date.toString()
    val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
    val showFridayHighlight = isFriday && state.settings.fridayModeHighlightEnabled
    val isRamadan = state.hijri?.month == 9
    val isMonThu = date.dayOfWeek == DayOfWeek.MONDAY || date.dayOfWeek == DayOfWeek.THURSDAY
    val isWhiteDays = state.hijri?.day in 13..15
    val fastingReason = when {
        isRamadan -> "Ramadan Mubarak · الشهر المبارك"
        isWhiteDays -> "Ayyam al-Beed (White Days)"
        isMonThu -> "Sunnah Fast · ${date.dayOfWeek.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase(Locale.ROOT) }}"
        else -> "Suhoor & Iftar tracker"
    }
    val showFastingBanner = state.settings.fastingModeEnabled || isRamadan || isMonThu || isWhiteDays
    val enabledMosques = remember(state.snapshot.mosques) {
        state.snapshot.mosques.filter { it.isEnabled && !it.isArchived }
    }
    val jumuahCheckedForDate = remember(state.settings.jumuahCheckedDate, state.settings.jumuahCheckedIds, dateIso) {
        if (state.settings.jumuahCheckedDate == dateIso) state.settings.jumuahCheckedIds else emptySet()
    }
    val toolsExpanded = state.settings.todayToolsExpanded

    if (isCompact) {
        TodayCompactList(
            state = state,
            today = today,
            date = date,
            dateIso = dateIso,
            prayerRows = prayerRows,
            markedPrayers = markedPrayers,
            banner = banner,
            clockTickFlow = clockTickFlow,
            showFridayHighlight = showFridayHighlight,
            showFastingBanner = showFastingBanner,
            fastingReason = fastingReason,
            isFriday = isFriday,
            jumuahCheckedForDate = jumuahCheckedForDate,
            toolsExpanded = toolsExpanded,
            enabledMosques = enabledMosques,
            topStatus = topStatus,
            outerBottom = outerBottom,
            actions = actions
        )
    } else {
        TodayWideTwoPane(
            state = state,
            today = today,
            date = date,
            dateIso = dateIso,
            prayerRows = prayerRows,
            markedPrayers = markedPrayers,
            banner = banner,
            clockTickFlow = clockTickFlow,
            showFridayHighlight = showFridayHighlight,
            showFastingBanner = showFastingBanner,
            fastingReason = fastingReason,
            isFriday = isFriday,
            jumuahCheckedForDate = jumuahCheckedForDate,
            toolsExpanded = toolsExpanded,
            enabledMosques = enabledMosques,
            topStatus = topStatus,
            outerBottom = outerBottom,
            actions = actions
        )
    }
}

@Composable
private fun TodayCompactList(
    state: AppUiState,
    today: TodayContext?,
    date: LocalDate,
    dateIso: String,
    prayerRows: List<PrayerRowUi>,
    markedPrayers: Set<PrayerName>,
    banner: PriorityBanner?,
    clockTickFlow: StateFlow<ClockTick>?,
    showFridayHighlight: Boolean,
    showFastingBanner: Boolean,
    fastingReason: String,
    isFriday: Boolean,
    jumuahCheckedForDate: Set<String>,
    toolsExpanded: Boolean,
    enabledMosques: List<MosqueProfile>,
    topStatus: Dp,
    outerBottom: Dp,
    actions: TodayContentActions
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("today_list"),
        contentPadding = PaddingValues(
            start = AppLayout.ScreenMargin,
            end = AppLayout.ScreenMargin,
            top = topStatus + AppLayout.TopHeaderGap,
            bottom = outerBottom + AppLayout.BottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
    ) {
        item {
            TodayHeader(
                state = state,
                today = today,
                showFridayHighlight = showFridayHighlight,
                onOpenQuickSwitch = actions.onOpenQuickSwitch,
                onOpenSoundSheet = actions.onOpenSoundSheet,
                onOpenFiqhGuide = actions.onOpenFiqhGuide,
                onCycleTheme = actions.onCycleTheme,
                onOpenHijri = actions.onOpenHijri,
                onShareTimetable = actions.onShareTimetable,
                onOpenMonthlyTimetable = actions.onOpenMonthlyTimetable,
                onToggleFastingMode = actions.onToggleFastingMode,
                onOpenSearch = actions.onOpenSearch
            )
        }
        state.activeErrorBanner?.let { err ->
            item {
                ErrorBanner(
                    title = err.title,
                    message = err.message,
                    actionLabel = err.actionLabel,
                    onAction = err.onRetry?.let { { actions.onRetryErrorBanner() } },
                    onDismiss = actions.onDismissErrorBanner
                )
            }
        }
        if (banner != null) {
            item {
                StatusBanner(
                    message = banner.message,
                    actionLabel = banner.actionLabel,
                    onAction = banner.onAction,
                    icon = banner.icon,
                    secondaryNote = if (banner.extraIssueCount > 0) "+ ${banner.extraIssueCount} more · Reliability" else null,
                    onSecondaryClick = if (banner.extraIssueCount > 0) actions.onOpenReliability else null
                )
            }
        }
        item {
            NextPrayerHero(
                state = state,
                today = today,
                clockTickFlow = clockTickFlow,
                onOpenMosques = actions.onOpenMosques
            )
        }
        if (state.qasrStatus.isTraveling) {
            item { TodayQasrCard(status = state.qasrStatus, onOpenPlaces = actions.onOpenPlaces) }
        }
        item {
            SetupChecklistCard(
                state = state,
                onOpenMosques = actions.onOpenMosques,
                onOpenPlaces = actions.onOpenPlaces,
                onOpenNotifications = actions.onChecklistNotifications,
                onDismiss = actions.onDismissChecklist
            )
        }
        item {
            PrayerTimelineCard(
                today = today,
                prayerRows = prayerRows,
                markedPrayers = markedPrayers,
                hapticsEnabled = state.settings.hapticsEnabled,
                onPrayerRowClick = actions.onPrayerRowClick,
                onTogglePrayed = actions.onTogglePrayed,
                onToggleCompactRows = actions.onToggleCompactRows,
                onOpenMonthlyTimetable = actions.onOpenMonthlyTimetable
            )
        }
        if (showFastingBanner) {
            item {
                FastingCompanionCard(
                    today = today,
                    state = state,
                    reasonLabel = fastingReason,
                    onToggleFastedToday = actions.onToggleFastedToday,
                    onHideFastingMode = if (state.settings.fastingModeEnabled) actions.onToggleFastingMode else null,
                    clockTickFlow = clockTickFlow
                )
            }
        }
        if (isFriday) {
            item {
                JumuahChecklistCard(
                    dateIso = dateIso,
                    checkedIds = jumuahCheckedForDate,
                    onToggleItem = actions.onToggleJumuahItem
                )
            }
        }
        item {
            DailyToolsDrawerCard(
                expanded = toolsExpanded,
                onToggle = actions.onToggleToolsDrawer,
                markedCount = markedPrayers.size
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
                    QuickActionGrid(
                        actions = listOf(
                            Triple(Icons.Filled.CheckCircle, "Mark prayed", actions.onOpenMarkDialog),
                            Triple(Icons.Filled.Explore, "Qibla", actions.onOpenQibla),
                            Triple(Icons.AutoMirrored.Filled.MenuBook, "Add Ruku", actions.onQuickAddRuku),
                            Triple(Icons.Filled.TouchApp, "Tasbih", actions.onOpenTasbih)
                        )
                    )
                    DevotionalQuickRow(onOpenAdhkar = actions.onOpenAdhkar, onOpenNames99 = actions.onOpenNames99)
                    TodayInsightsStack(
                        state = state,
                        today = today,
                        date = date,
                        markedPrayers = markedPrayers,
                        enabledMosques = enabledMosques,
                        clockTickFlow = clockTickFlow,
                        actions = actions
                    )
                }
            }
        }
    }
}


