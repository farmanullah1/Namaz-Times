package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.QuickActionGrid
import com.example.core.design.StatusBanner
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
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
import java.time.LocalDate

@Composable
internal fun TodayWideTwoPane(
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
                .weight(0.46f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(bottom = outerBottom + AppLayout.BottomClearance),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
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
            state.activeErrorBanner?.let { err ->
                ErrorBanner(
                    title = err.title,
                    message = err.message,
                    actionLabel = err.actionLabel,
                    onAction = err.onRetry?.let { { actions.onRetryErrorBanner() } },
                    onDismiss = actions.onDismissErrorBanner
                )
            }
            NextPrayerHero(state = state, today = today, clockTickFlow = clockTickFlow, onOpenMosques = actions.onOpenMosques)
            if (state.qasrStatus.isTraveling) {
                TodayQasrCard(status = state.qasrStatus, onOpenPlaces = actions.onOpenPlaces)
            }
            if (banner != null) {
                StatusBanner(
                    message = banner.message,
                    actionLabel = banner.actionLabel,
                    onAction = banner.onAction,
                    icon = banner.icon,
                    secondaryNote = if (banner.extraIssueCount > 0) "+ ${banner.extraIssueCount} more · Reliability" else null,
                    onSecondaryClick = if (banner.extraIssueCount > 0) actions.onOpenReliability else null
                )
            }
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
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(bottom = outerBottom + AppLayout.BottomClearance),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            SetupChecklistCard(
                state = state,
                onOpenMosques = actions.onOpenMosques,
                onOpenPlaces = actions.onOpenPlaces,
                onOpenNotifications = actions.onChecklistNotifications,
                onDismiss = actions.onDismissChecklist
            )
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
            if (showFastingBanner) {
                FastingCompanionCard(
                    today = today,
                    state = state,
                    reasonLabel = fastingReason,
                    onToggleFastedToday = actions.onToggleFastedToday,
                    onHideFastingMode = if (state.settings.fastingModeEnabled) actions.onToggleFastingMode else null,
                    clockTickFlow = clockTickFlow
                )
            }
            if (isFriday) {
                JumuahChecklistCard(
                    dateIso = dateIso,
                    checkedIds = jumuahCheckedForDate,
                    onToggleItem = actions.onToggleJumuahItem
                )
            }
            if (toolsExpanded) {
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

@Composable
internal fun TodayInsightsStack(
    state: AppUiState,
    today: TodayContext?,
    date: LocalDate,
    markedPrayers: Set<PrayerName>,
    enabledMosques: List<MosqueProfile>,
    clockTickFlow: StateFlow<ClockTick>?,
    actions: TodayContentActions
) {
    DailyPrayerRhythmCard(
        today = today,
        markedPrayers = markedPrayers,
        nowMillis = state.nowMillis,
        streakDays = computePrayerLoggingStreak(state.recentHistory, date),
        weeklyCounts = computeWeeklyPrayerCounts(state.recentHistory, date),
        colorBlindSafe = state.settings.colorBlindSafeMarkers,
        clockTickFlow = clockTickFlow
    )
    if (enabledMosques.size >= 2) {
        MultiMosqueComparisonStrip(
            mosques = enabledMosques,
            activeMosqueId = today?.mosque?.id,
            nextPrayer = today?.next?.prayer,
            entries = state.snapshot.entries,
            schedules = state.snapshot.schedules,
            onSelectMosque = actions.onSelectComparisonMosque
        )
    }
    SunnahWindowsCard(
        today = today,
        nowMillis = state.nowMillis,
        tahajjudReminderEnabled = state.settings.tahajjudReminderEnabled,
        tahajjudMinutesBeforeFajr = state.settings.tahajjudMinutesBeforeFajr,
        onToggleTahajjudReminder = actions.onToggleTahajjudReminder,
        clockTickFlow = clockTickFlow
    )
}
