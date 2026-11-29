package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.QuickActionGrid
import com.example.core.design.StatusBanner
import com.example.core.time.formatClock
import com.example.domain.model.AppSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableBuilder
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.ClockTick
import com.example.ui.computePrayerLoggingStreak
import com.example.ui.computeWeeklyPrayerCounts
import com.example.ui.components.FiqhGuideDialog
import com.example.ui.components.SoundSelectorSheet
import com.example.ui.today.DailyPrayerRhythmCard
import com.example.ui.today.DailyToolsDrawerCard
import com.example.ui.today.DevotionalQuickRow
import com.example.ui.today.FastingCompanionCard
import com.example.ui.today.JumuahChecklistCard
import com.example.ui.today.MultiMosqueComparisonStrip
import com.example.ui.today.NextPrayerHero
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.PrayerTimelineCard
import com.example.ui.today.PriorityBanner
import com.example.ui.today.SetupChecklistCard
import com.example.ui.today.ShareTimetableSheet
import com.example.ui.today.SunnahWindowsCard
import com.example.ui.today.TimetableCardSharer
import com.example.ui.today.TodayHeader
import com.example.ui.today.TodayQasrCard
import com.example.ui.today.buildPriorityBanner
import com.example.ui.today.buildShareTimetableText
import com.example.ui.today.iconForPrayer
import kotlinx.coroutines.flow.StateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TodayScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onOpenPlaces: () -> Unit,
    onOpenMosques: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenReliability: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenHijri: () -> Unit = {},
    onOpenTasbih: () -> Unit = {},
    onOpenAdhkar: () -> Unit = {},
    onOpenNames99: () -> Unit = {}
) {
    val context = LocalContext.current
    val c = LocalAppColors.current
    val today = state.today
    val completed = remember(state.history) { state.history.associateBy { it.prayer } }
    var showMarkDialog by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showFiqhGuide by remember { mutableStateOf(false) }
    var showQuickSwitch by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showMonthlyTimetable by remember { mutableStateOf(false) }
    var detailPrayer by remember { mutableStateOf<PrayerName?>(null) }
    var pendingIcsScope by remember { mutableStateOf(IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH) }

    val zone = today?.zone ?: ZoneId.systemDefault()
    val use24Hour = LocalUse24HourClock.current
    val dateIso = (today?.today ?: LocalDate.now()).toString()
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val csv = viewModel.exportTimetableCsv(days = 30)
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Android did not provide write access to this location.")
            stream.bufferedWriter().use { it.write(csv) }
        }.onSuccess {
            viewModel.reportInfo("30-day timetable CSV exported.")
        }.onFailure { err ->
            viewModel.reportError("CSV Export", err.message ?: "Could not write CSV file.")
        }
    }
    val icsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val ics = viewModel.exportTimetableIcs(days = 30, scope = pendingIcsScope)
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Android did not provide write access to this location.")
            stream.bufferedWriter().use { it.write(ics) }
        }.onSuccess {
            val scopeText = if (pendingIcsScope == IcsCalendarScope.JUMUAH_ONLY) "Jumu'ah calendar" else "Prayer calendar"
            viewModel.reportInfo("$scopeText (.ics) exported.")
        }.onFailure { err ->
            viewModel.reportError("Calendar Export", err.message ?: "Could not write .ics calendar file.")
        }
    }
    val prayerRows = remember(today, completed, state.nowMillis, use24Hour) {
        val nextPrayer = today?.next?.prayer
        val isFriday = (today?.today ?: LocalDate.now()).dayOfWeek == DayOfWeek.FRIDAY
        PrayerName.obligatories.map { prayer ->
            val resolved = today?.resolved?.get(prayer)
            val record = completed[prayer]
            val adhanMillis = resolved?.adhan?.toEpochMilli()
            val rowState = when {
                record != null -> PrayerRowState.MARKED
                nextPrayer == prayer -> PrayerRowState.CURRENT
                adhanMillis != null && adhanMillis < state.nowMillis -> PrayerRowState.PASSED
                else -> PrayerRowState.UPCOMING
            }
            PrayerRowUi(
                prayer = prayer,
                name = prayer.title,
                arabicName = prayer.arabicTitle,
                icon = iconForPrayer(prayer),
                adhanFormatted = resolved?.adhan?.let { formatClock(it, zone, use24Hour) },
                iqamahFormatted = resolved?.iqamah?.let { formatClock(it, zone, use24Hour) },
                state = rowState,
                sourceLabel = resolved?.adhanSource?.label,
                isFridayJumuah = isFriday && prayer == PrayerName.DHUHR
            )
        }
    }

    val bannerModel = remember(state, today) {
        buildPriorityBanner(
            state = state,
            today = today,
            onEnableReminders = {
                viewModel.setRemindersEnabled(true)
                permissions.requestNotifications()
            },
            onOpenNotificationSettings = permissions.openAppNotificationSettings,
            onOpenExactAlarmSettings = permissions.openExactAlarmSettings,
            onRepairReminders = { viewModel.rebuildReminders() },
            onOpenMosques = onOpenMosques
        )
    }

    TodayContent(
        state = state,
        today = today,
        prayerRows = prayerRows,
        markedPrayers = completed.keys,
        banner = bannerModel,
        clockTickFlow = viewModel.clockTick,
        widthSizeClass = widthSizeClass,
        onOpenPlaces = onOpenPlaces,
        onOpenQuickSwitch = { showQuickSwitch = true },
        onOpenMosques = onOpenMosques,
        onOpenQibla = onOpenQibla,
        onOpenQuran = onOpenQuran,
        onOpenMarkDialog = { showMarkDialog = true },
        onQuickAddRuku = { viewModel.quickAddRukus(1) },
        onOpenSoundSheet = { showSoundSheet = true },
        onOpenFiqhGuide = { showFiqhGuide = true },
        onOpenReliability = onOpenReliability,
        onDismissChecklist = { viewModel.setSetupChecklistDismissed(true) },
        onChecklistNotifications = onOpenNotificationSettings,
        onPrayerRowClick = { row -> detailPrayer = row.prayer },
        onTogglePrayed = { prayer, mark ->
            if (mark) {
                viewModel.markPrayed(prayer, "Mosque", "", "")
            } else {
                completed[prayer]?.let { viewModel.undoPrayed(it.id) }
            }
        },
        onCycleTheme = { viewModel.cycleThemeMode() },
        onOpenHijri = onOpenHijri,
        onOpenTasbih = onOpenTasbih,
        onShareTimetable = { showShareSheet = true },
        onOpenMonthlyTimetable = { showMonthlyTimetable = true },
        onOpenAdhkar = onOpenAdhkar,
        onOpenNames99 = onOpenNames99,
        onToggleFastingMode = { viewModel.setFastingModeEnabled(!state.settings.fastingModeEnabled) },
        onToggleFastedToday = { viewModel.toggleFastingDate(dateIso) },
        onToggleJumuahItem = { itemId -> viewModel.toggleJumuahItem(dateIso, itemId) },
        onToggleCompactRows = { viewModel.setCompactPrayerRows(!state.settings.compactPrayerRows) },
        onToggleTahajjudReminder = { enabled ->
            viewModel.setTahajjudReminder(enabled, state.settings.tahajjudMinutesBeforeFajr)
        },
        onSelectComparisonMosque = { mosque ->
            val linkedPlace = state.snapshot.places.firstOrNull { it.mosqueProfileId == mosque.id }
            viewModel.selectManual(mosque.id, linkedPlace?.id)
        },
        onToggleToolsDrawer = { viewModel.setTodayToolsExpanded(!state.settings.todayToolsExpanded) },
        onRetryErrorBanner = { viewModel.triggerErrorBannerRetry() },
        onDismissErrorBanner = { viewModel.clearErrorBanner() }
    )

    if (showMonthlyTimetable) {
        val monthlyDays = remember(state.today, state.snapshot, state.settings) {
            viewModel.buildMonthlyTimetable()
        }
        MonthlyTimetableDialog(
            days = monthlyDays,
            mosqueName = today?.mosque?.name ?: "Calculated Prayer Schedule",
            zone = zone,
            use24Hour = use24Hour,
            onShare = {
                val text = MonthlyTimetableBuilder.formatShareText(
                    days = monthlyDays,
                    title = today?.mosque?.name ?: "Calculated Prayer Schedule",
                    zone = zone,
                    use24Hour = use24Hour
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, "Share 30-day timetable"))
                }.onFailure { err ->
                    viewModel.reportError("Share", err.message ?: "No app available to share this 30-day schedule.")
                }
            },
            onExportCsv = {
                showMonthlyTimetable = false
                csvExportLauncher.launch("namaz-times-30-days.csv")
            },
            onExportIcs = { scope ->
                showMonthlyTimetable = false
                pendingIcsScope = scope
                val file = if (scope == IcsCalendarScope.JUMUAH_ONLY) "namaz-times-jumuah.ics" else "namaz-times-30-days.ics"
                icsExportLauncher.launch(file)
            },
            onDismiss = { showMonthlyTimetable = false }
        )
    }

    if (showShareSheet) {
        ShareTimetableSheet(
            onDismiss = { showShareSheet = false },
            onShareImage = {
                showShareSheet = false
                val sunriseLabel = today?.sunrise?.let { formatClock(it, zone, use24Hour) }
                TimetableCardSharer.shareAsImageCard(
                    context = context,
                    colors = c,
                    today = today,
                    prayerRows = prayerRows,
                    hijriFormatted = state.hijri?.formatted,
                    sunriseLabel = sunriseLabel
                ).onFailure { err ->
                    viewModel.reportError(
                        area = "Share",
                        message = err.message ?: "Could not render timetable card for sharing."
                    )
                }
            },
            onShareText = {
                showShareSheet = false
                val text = buildShareTimetableText(today, prayerRows, state.hijri?.formatted)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, "Share prayer schedule"))
                }.onFailure { err ->
                    viewModel.reportError(
                        area = "Share",
                        message = err.message ?: "No app available to share this prayer schedule."
                    )
                }
            },
            onExportCsv = {
                showShareSheet = false
                csvExportLauncher.launch("namaz-times-30-days.csv")
            },
            onExportIcs = { scope ->
                showShareSheet = false
                pendingIcsScope = scope
                val file = if (scope == IcsCalendarScope.JUMUAH_ONLY) "namaz-times-jumuah.ics" else "namaz-times-30-days.ics"
                icsExportLauncher.launch(file)
            }
        )
    }

    if (showQuickSwitch) {
        SmartQuickSwitchSheet(
            state = state,
            mosques = state.snapshot.mosques.filter { it.isEnabled && !it.isArchived },
            onSelectMosque = { mosque ->
                val linkedPlace = state.snapshot.places.firstOrNull { it.mosqueProfileId == mosque.id }
                viewModel.selectManual(mosque.id, linkedPlace?.id)
                showQuickSwitch = false
            },
            onSelectTemporary = { mosque, hours ->
                val linkedPlace = state.snapshot.places.firstOrNull { it.mosqueProfileId == mosque.id }
                viewModel.selectTemporary(mosque.id, linkedPlace?.id, hours)
                showQuickSwitch = false
            },
            onReturnToAutomatic = {
                viewModel.returnToAutomatic()
                showQuickSwitch = false
            },
            onUseCalculated = {
                viewModel.useCalculatedForCurrentLocation()
                showQuickSwitch = false
            },
            onManagePlaces = {
                showQuickSwitch = false
                onOpenPlaces()
            },
            onDismiss = { showQuickSwitch = false }
        )
    }

    if (showMarkDialog) {
        MarkPrayedDialog(
            defaultPrayer = today?.next?.prayer ?: PrayerName.FAJR,
            onDismiss = { showMarkDialog = false },
            onSave = { prayer, context, tags, note ->
                viewModel.markPrayed(prayer, context, tags, note)
                showMarkDialog = false
            }
        )
    }

    detailPrayer?.let { prayer ->
        val resolved = today?.resolved?.get(prayer)
        PrayerDetailDialog(
            prayer = prayer,
            resolved = resolved,
            record = completed[prayer],
            zone = zone,
            mosqueName = today?.mosque?.name,
            onDismiss = { detailPrayer = null },
            onMarkPrayed = {
                viewModel.markPrayed(prayer, "Mosque", "", "")
                detailPrayer = null
            },
            onUndo = { record ->
                record?.let { viewModel.undoPrayed(it.id) }
                detailPrayer = null
            }
        )
    }

    if (showSoundSheet) {
        SoundSelectorSheet(
            settings = state.settings,
            onSetSoundMode = { mode, uri -> viewModel.setReminderSound(mode, uri) },
            onSetSpokenAnnouncement = { enabled -> viewModel.setSpokenAnnouncements(enabled) },
            onTestSound = { viewModel.testReminderSound() },
            onDismiss = { showSoundSheet = false },
            isPlaying = state.isAudioPreviewPlaying
        )
    }

    if (showFiqhGuide) {
        FiqhGuideDialog(onDismiss = { showFiqhGuide = false })
    }
}

@Composable
fun TodayContent(
    state: AppUiState,
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    markedPrayers: Set<PrayerName>,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onOpenPlaces: () -> Unit = {},
    onOpenQuickSwitch: () -> Unit = {},
    onOpenMosques: () -> Unit = {},
    onOpenQibla: () -> Unit = {},
    onOpenQuran: () -> Unit = {},
    onOpenMarkDialog: () -> Unit = {},
    onQuickAddRuku: () -> Unit = {},
    onOpenSoundSheet: () -> Unit = {},
    onOpenFiqhGuide: () -> Unit = {},
    onOpenReliability: () -> Unit = {},
    onDismissChecklist: () -> Unit = {},
    onChecklistNotifications: () -> Unit = {},
    onPrayerRowClick: (PrayerRowUi) -> Unit = {},
    onTogglePrayed: (PrayerName, Boolean) -> Unit = { _, _ -> },
    onCycleTheme: () -> Unit = {},
    onOpenHijri: () -> Unit = {},
    onOpenTasbih: () -> Unit = {},
    onShareTimetable: () -> Unit = {},
    onOpenAdhkar: () -> Unit = {},
    onOpenNames99: () -> Unit = {},
    onToggleFastingMode: () -> Unit = {},
    onToggleFastedToday: () -> Unit = {},
    onToggleJumuahItem: (String) -> Unit = {},
    onToggleCompactRows: () -> Unit = {},
    onSelectComparisonMosque: (MosqueProfile) -> Unit = {},
    onToggleToolsDrawer: () -> Unit = {},
    onRetryErrorBanner: () -> Unit = {},
    onDismissErrorBanner: () -> Unit = {},
    onOpenMonthlyTimetable: () -> Unit = {},
    onToggleTahajjudReminder: (Boolean) -> Unit = {}
) = TodayContent(
    state = state,
    today = today,
    prayerRows = prayerRows,
    markedPrayers = markedPrayers,
    banner = null,
    clockTickFlow = null,
    widthSizeClass = widthSizeClass,
    onOpenPlaces = onOpenPlaces,
    onOpenQuickSwitch = onOpenQuickSwitch,
    onOpenMosques = onOpenMosques,
    onOpenQibla = onOpenQibla,
    onOpenQuran = onOpenQuran,
    onOpenMarkDialog = onOpenMarkDialog,
    onQuickAddRuku = onQuickAddRuku,
    onOpenSoundSheet = onOpenSoundSheet,
    onOpenFiqhGuide = onOpenFiqhGuide,
    onOpenReliability = onOpenReliability,
    onDismissChecklist = onDismissChecklist,
    onChecklistNotifications = onChecklistNotifications,
    onPrayerRowClick = onPrayerRowClick,
    onTogglePrayed = onTogglePrayed,
    onCycleTheme = onCycleTheme,
    onOpenHijri = onOpenHijri,
    onOpenTasbih = onOpenTasbih,
    onShareTimetable = onShareTimetable,
    onOpenMonthlyTimetable = onOpenMonthlyTimetable,
    onOpenAdhkar = onOpenAdhkar,
    onOpenNames99 = onOpenNames99,
    onToggleFastingMode = onToggleFastingMode,
    onToggleFastedToday = onToggleFastedToday,
    onToggleJumuahItem = onToggleJumuahItem,
    onToggleCompactRows = onToggleCompactRows,
    onToggleTahajjudReminder = onToggleTahajjudReminder,
    onSelectComparisonMosque = onSelectComparisonMosque,
    onToggleToolsDrawer = onToggleToolsDrawer,
    onRetryErrorBanner = onRetryErrorBanner,
    onDismissErrorBanner = onDismissErrorBanner
)

@Composable
private fun TodayContent(
    state: AppUiState,
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    markedPrayers: Set<PrayerName>,
    banner: PriorityBanner?,
    clockTickFlow: StateFlow<ClockTick>?,
    widthSizeClass: WindowWidthSizeClass,
    onOpenPlaces: () -> Unit,
    onOpenQuickSwitch: () -> Unit,
    onOpenMosques: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenMarkDialog: () -> Unit,
    onQuickAddRuku: () -> Unit,
    onOpenSoundSheet: () -> Unit,
    onOpenFiqhGuide: () -> Unit,
    onOpenReliability: () -> Unit,
    onDismissChecklist: () -> Unit,
    onChecklistNotifications: () -> Unit,
    onPrayerRowClick: (PrayerRowUi) -> Unit,
    onTogglePrayed: (PrayerName, Boolean) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenHijri: () -> Unit,
    onOpenTasbih: () -> Unit,
    onShareTimetable: () -> Unit,
    onOpenMonthlyTimetable: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenNames99: () -> Unit,
    onToggleFastingMode: () -> Unit,
    onToggleFastedToday: () -> Unit,
    onToggleJumuahItem: (String) -> Unit,
    onToggleCompactRows: () -> Unit,
    onToggleTahajjudReminder: (Boolean) -> Unit,
    onSelectComparisonMosque: (MosqueProfile) -> Unit,
    onToggleToolsDrawer: () -> Unit,
    onRetryErrorBanner: () -> Unit,
    onDismissErrorBanner: () -> Unit
) {
    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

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
        isMonThu -> "Sunnah Fast · ${date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}"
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
                    onOpenQuickSwitch = onOpenQuickSwitch,
                    onOpenSoundSheet = onOpenSoundSheet,
                    onOpenFiqhGuide = onOpenFiqhGuide,
                    onCycleTheme = onCycleTheme,
                    onOpenHijri = onOpenHijri,
                    onShareTimetable = onShareTimetable,
                    onOpenMonthlyTimetable = onOpenMonthlyTimetable,
                    onToggleFastingMode = onToggleFastingMode
                )
            }
            state.activeErrorBanner?.let { err ->
                item {
                    ErrorBanner(
                        title = err.title,
                        message = err.message,
                        actionLabel = err.actionLabel,
                        onAction = err.onRetry?.let { { onRetryErrorBanner() } },
                        onDismiss = onDismissErrorBanner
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
                        onSecondaryClick = if (banner.extraIssueCount > 0) onOpenReliability else null
                    )
                }
            }
            item {
                NextPrayerHero(
                    state = state,
                    today = today,
                    clockTickFlow = clockTickFlow,
                    onOpenMosques = onOpenMosques
                )
            }
            if (state.qasrStatus.isTraveling) {
                item {
                    TodayQasrCard(
                        status = state.qasrStatus,
                        onOpenPlaces = onOpenPlaces
                    )
                }
            }
            item {
                SetupChecklistCard(
                    state = state,
                    onOpenMosques = onOpenMosques,
                    onOpenPlaces = onOpenPlaces,
                    onOpenNotifications = onChecklistNotifications,
                    onDismiss = onDismissChecklist
                )
            }
            item {
                PrayerTimelineCard(
                    today = today,
                    prayerRows = prayerRows,
                    markedPrayers = markedPrayers,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onPrayerRowClick = onPrayerRowClick,
                    onTogglePrayed = onTogglePrayed,
                    onToggleCompactRows = onToggleCompactRows,
                    onOpenMonthlyTimetable = onOpenMonthlyTimetable
                )
            }
            if (showFastingBanner) {
                item {
                    FastingCompanionCard(
                        today = today,
                        state = state,
                        reasonLabel = fastingReason,
                        onToggleFastedToday = onToggleFastedToday,
                        onHideFastingMode = if (state.settings.fastingModeEnabled) onToggleFastingMode else null,
                        clockTickFlow = clockTickFlow
                    )
                }
            }
            if (isFriday) {
                item {
                    JumuahChecklistCard(
                        dateIso = dateIso,
                        checkedIds = jumuahCheckedForDate,
                        onToggleItem = onToggleJumuahItem
                    )
                }
            }
            item {
                DailyToolsDrawerCard(
                    expanded = toolsExpanded,
                    onToggle = onToggleToolsDrawer,
                    markedCount = markedPrayers.size
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
                        QuickActionGrid(
                            actions = listOf(
                                Triple(Icons.Filled.CheckCircle, "Mark prayed", onOpenMarkDialog),
                                Triple(Icons.Filled.Explore, "Qibla", onOpenQibla),
                                Triple(Icons.AutoMirrored.Filled.MenuBook, "Add Ruku", onQuickAddRuku),
                                Triple(Icons.Filled.TouchApp, "Tasbih", onOpenTasbih)
                            )
                        )
                        DevotionalQuickRow(
                            onOpenAdhkar = onOpenAdhkar,
                            onOpenNames99 = onOpenNames99
                        )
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
                                onSelectMosque = onSelectComparisonMosque
                            )
                        }
                        SunnahWindowsCard(
                            today = today,
                            nowMillis = state.nowMillis,
                            tahajjudReminderEnabled = state.settings.tahajjudReminderEnabled,
                            tahajjudMinutesBeforeFajr = state.settings.tahajjudMinutesBeforeFajr,
                            onToggleTahajjudReminder = onToggleTahajjudReminder,
                            clockTickFlow = clockTickFlow
                        )
                    }
                }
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
                    onOpenQuickSwitch = onOpenQuickSwitch,
                    onOpenSoundSheet = onOpenSoundSheet,
                    onOpenFiqhGuide = onOpenFiqhGuide,
                    onCycleTheme = onCycleTheme,
                    onOpenHijri = onOpenHijri,
                    onShareTimetable = onShareTimetable,
                    onOpenMonthlyTimetable = onOpenMonthlyTimetable,
                    onToggleFastingMode = onToggleFastingMode
                )
                state.activeErrorBanner?.let { err ->
                    ErrorBanner(
                        title = err.title,
                        message = err.message,
                        actionLabel = err.actionLabel,
                        onAction = err.onRetry?.let { { onRetryErrorBanner() } },
                        onDismiss = onDismissErrorBanner
                    )
                }
                NextPrayerHero(
                    state = state,
                    today = today,
                    clockTickFlow = clockTickFlow,
                    onOpenMosques = onOpenMosques
                )
                if (state.qasrStatus.isTraveling) {
                    TodayQasrCard(
                        status = state.qasrStatus,
                        onOpenPlaces = onOpenPlaces
                    )
                }
                if (banner != null) {
                    StatusBanner(
                        message = banner.message,
                        actionLabel = banner.actionLabel,
                        onAction = banner.onAction,
                        icon = banner.icon,
                        secondaryNote = if (banner.extraIssueCount > 0) "+ ${banner.extraIssueCount} more · Reliability" else null,
                        onSecondaryClick = if (banner.extraIssueCount > 0) onOpenReliability else null
                    )
                }
                DailyToolsDrawerCard(
                    expanded = toolsExpanded,
                    onToggle = onToggleToolsDrawer,
                    markedCount = markedPrayers.size
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
                        QuickActionGrid(
                            actions = listOf(
                                Triple(Icons.Filled.CheckCircle, "Mark prayed", onOpenMarkDialog),
                                Triple(Icons.Filled.Explore, "Qibla", onOpenQibla),
                                Triple(Icons.AutoMirrored.Filled.MenuBook, "Add Ruku", onQuickAddRuku),
                                Triple(Icons.Filled.TouchApp, "Tasbih", onOpenTasbih)
                            )
                        )
                        DevotionalQuickRow(
                            onOpenAdhkar = onOpenAdhkar,
                            onOpenNames99 = onOpenNames99
                        )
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
                    onOpenMosques = onOpenMosques,
                    onOpenPlaces = onOpenPlaces,
                    onOpenNotifications = onChecklistNotifications,
                    onDismiss = onDismissChecklist
                )
                PrayerTimelineCard(
                    today = today,
                    prayerRows = prayerRows,
                    markedPrayers = markedPrayers,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onPrayerRowClick = onPrayerRowClick,
                    onTogglePrayed = onTogglePrayed,
                    onToggleCompactRows = onToggleCompactRows,
                    onOpenMonthlyTimetable = onOpenMonthlyTimetable
                )
                if (showFastingBanner) {
                    FastingCompanionCard(
                        today = today,
                        state = state,
                        reasonLabel = fastingReason,
                        onToggleFastedToday = onToggleFastedToday,
                        onHideFastingMode = if (state.settings.fastingModeEnabled) onToggleFastingMode else null,
                        clockTickFlow = clockTickFlow
                    )
                }
                if (isFriday) {
                    JumuahChecklistCard(
                        dateIso = dateIso,
                        checkedIds = jumuahCheckedForDate,
                        onToggleItem = onToggleJumuahItem
                    )
                }
                if (toolsExpanded) {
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
                            onSelectMosque = onSelectComparisonMosque
                        )
                    }
                    SunnahWindowsCard(
                        today = today,
                        nowMillis = state.nowMillis,
                        tahajjudReminderEnabled = state.settings.tahajjudReminderEnabled,
                        tahajjudMinutesBeforeFajr = state.settings.tahajjudMinutesBeforeFajr,
                        onToggleTahajjudReminder = onToggleTahajjudReminder,
                        clockTickFlow = clockTickFlow
                    )
                }
            }
        }
    }
}

fun modeLabel(settings: AppSettings): String {
    val temporary = settings.temporaryMosqueId != null &&
        (settings.temporaryExpiresAtMillis ?: 0L) > System.currentTimeMillis()
    return if (temporary) {
        LocationMode.TEMPORARY.title
    } else {
        settings.locationMode.title
    }
}


