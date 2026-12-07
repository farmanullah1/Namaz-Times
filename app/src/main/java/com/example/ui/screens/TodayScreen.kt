package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.launchSafely
import com.example.core.time.formatClock
import com.example.domain.model.AppSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.navigation.PermissionActions
import com.example.prayer.IcsCalendarScope
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.ClockTick
import com.example.ui.exportTimetablePdf
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.PriorityBanner
import com.example.ui.today.buildPriorityBanner
import com.example.ui.today.iconForPrayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    onOpenNames99: () -> Unit = {},
    onOpenSearch: () -> Unit = {}
) {
    val context = LocalContext.current
    val today = state.today
    val completed = remember(state.history) { state.history.associateBy { it.prayer } }
    var showMarkDialog by rememberSaveable { mutableStateOf(false) }
    var showSoundSheet by rememberSaveable { mutableStateOf(false) }
    var showFiqhGuide by rememberSaveable { mutableStateOf(false) }
    var showQuickSwitch by rememberSaveable { mutableStateOf(false) }
    var showShareSheet by rememberSaveable { mutableStateOf(false) }
    var showMonthlyTimetable by rememberSaveable { mutableStateOf(false) }
    var detailPrayer by rememberSaveable { mutableStateOf<PrayerName?>(null) }
    var pendingIcsScope by rememberSaveable { mutableStateOf(IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH) }

    val zone = today?.zone ?: ZoneId.systemDefault()
    val use24Hour = LocalUse24HourClock.current
    val dateIso = (today?.today ?: LocalDate.now()).toString()
    val scope = rememberCoroutineScope()
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val csv = viewModel.exportTimetableCsv(days = 30)
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("Android did not provide write access to this location.")
                    stream.bufferedWriter().use { it.write(csv) }
                }
            }.onSuccess {
                viewModel.reportInfo("30-day timetable CSV exported.")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                viewModel.reportError("CSV Export", err.message ?: "Could not write CSV file.")
            }
        }
    }
    val icsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val exportScope = pendingIcsScope
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val ics = viewModel.exportTimetableIcs(days = 30, scope = exportScope)
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("Android did not provide write access to this location.")
                    stream.bufferedWriter().use { it.write(ics) }
                }
            }.onSuccess {
                val scopeText = if (exportScope == IcsCalendarScope.JUMUAH_ONLY) "Jumu'ah calendar" else "Prayer calendar"
                viewModel.reportInfo("$scopeText (.ics) exported.")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                viewModel.reportError("Calendar Export", err.message ?: "Could not write .ics calendar file.")
            }
        }
    }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("Android did not provide write access to this location.")
                    stream.use { out -> viewModel.exportTimetablePdf(out, days = 30) }
                }
            }.onSuccess {
                viewModel.reportInfo("30-day timetable PDF exported.")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                viewModel.reportError("PDF Export", err.message ?: "Could not generate PDF timetable.")
            }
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

    val bannerModel = remember(
        state.settings.remindersEnabled,
        state.notificationsAllowed,
        state.adhanChannelEnabled,
        state.exactAlarmAvailable,
        state.settings.remindersNeedRepair,
        state.reliabilityIssueCount,
        today
    ) {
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
        onOpenSearch = onOpenSearch,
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

    TodayScreenModalsHost(
        state = state,
        viewModel = viewModel,
        today = today,
        zone = zone,
        prayerRows = prayerRows,
        completed = completed,
        showMonthlyTimetable = showMonthlyTimetable,
        showShareSheet = showShareSheet,
        showQuickSwitch = showQuickSwitch,
        showMarkDialog = showMarkDialog,
        detailPrayer = detailPrayer,
        showSoundSheet = showSoundSheet,
        showFiqhGuide = showFiqhGuide,
        onDismissMonthlyTimetable = { showMonthlyTimetable = false },
        onDismissShareSheet = { showShareSheet = false },
        onDismissQuickSwitch = { showQuickSwitch = false },
        onDismissMarkDialog = { showMarkDialog = false },
        onDismissDetailPrayer = { detailPrayer = null },
        onDismissSoundSheet = { showSoundSheet = false },
        onDismissFiqhGuide = { showFiqhGuide = false },
        onExportCsv = {
            showMonthlyTimetable = false
            showShareSheet = false
            csvExportLauncher.launchSafely("namaz-times-30-days.csv")
                .onFailure { viewModel.reportError("CSV Export", "No file manager is available to save CSV files.") }
        },
        onExportIcs = { scope ->
            showMonthlyTimetable = false
            showShareSheet = false
            pendingIcsScope = scope
            val file = if (scope == IcsCalendarScope.JUMUAH_ONLY) "namaz-times-jumuah.ics" else "namaz-times-30-days.ics"
            icsExportLauncher.launchSafely(file)
                .onFailure { viewModel.reportError("Calendar Export", "No file manager is available to save calendar files.") }
        },
        onExportPdf = {
            showMonthlyTimetable = false
            showShareSheet = false
            pdfExportLauncher.launchSafely("namaz-times-30-days.pdf")
                .onFailure { viewModel.reportError("PDF Export", "No file manager is available to save PDF files.") }
        },
        onOpenPlaces = onOpenPlaces
    )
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
    onToggleTahajjudReminder: (Boolean) -> Unit = {},
    onOpenSearch: () -> Unit = {}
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
    onOpenSearch = onOpenSearch,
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
    onOpenSearch: () -> Unit,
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
    val actions = remember(
        onOpenPlaces, onOpenQuickSwitch, onOpenMosques, onOpenQibla, onOpenQuran,
        onOpenMarkDialog, onQuickAddRuku, onOpenSoundSheet, onOpenFiqhGuide,
        onOpenReliability, onDismissChecklist, onChecklistNotifications,
        onPrayerRowClick, onTogglePrayed, onCycleTheme, onOpenHijri, onOpenTasbih,
        onShareTimetable, onOpenMonthlyTimetable, onOpenAdhkar, onOpenNames99, onOpenSearch,
        onToggleFastingMode, onToggleFastedToday, onToggleJumuahItem,
        onToggleCompactRows, onToggleTahajjudReminder, onSelectComparisonMosque,
        onToggleToolsDrawer, onRetryErrorBanner, onDismissErrorBanner
    ) {
        TodayContentActions(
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
            onOpenSearch = onOpenSearch,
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
    }

    TodayResponsiveColumns(
        state = state,
        today = today,
        prayerRows = prayerRows,
        markedPrayers = markedPrayers,
        banner = banner,
        clockTickFlow = clockTickFlow,
        isCompact = widthSizeClass == WindowWidthSizeClass.Compact,
        actions = actions
    )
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
