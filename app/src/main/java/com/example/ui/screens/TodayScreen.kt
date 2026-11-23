package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.Brightness5
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.BreathingIcon
import com.example.core.design.ErrorBanner
import com.example.core.design.GeometricStarOrnament
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalCompactPrayerRows
import com.example.core.design.LocalGeometricAccents
import com.example.core.design.LocalMotion
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Motion
import com.example.core.design.Pill
import com.example.core.design.QuickActionGrid
import com.example.core.design.RollingCountdown
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SectionTitle
import com.example.core.design.SimpleProgressBar
import com.example.core.design.SourceChip
import com.example.core.design.SourceKind
import com.example.core.design.StatusBanner
import com.example.core.design.TabHeader
import com.example.core.design.ThemeMode
import com.example.core.time.formatClock
import com.example.core.time.formatDuration
import com.example.domain.model.AppSettings
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.domain.model.TimeSource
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
import com.example.ui.today.FastingCompanionCard
import com.example.ui.today.JumuahChecklistCard
import com.example.ui.today.MultiMosqueComparisonStrip
import com.example.ui.today.PrayerRow
import com.example.ui.today.PrayerRowState
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.ShareTimetableSheet
import com.example.ui.today.SunnahWindowsCard
import com.example.ui.today.TimetableCardSharer
import kotlinx.coroutines.flow.StateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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

private data class PriorityBanner(
    val message: String,
    val actionLabel: String,
    val icon: ImageVector,
    val extraIssueCount: Int,
    val onAction: () -> Unit
)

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

@Composable
private fun DailyToolsDrawerCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    markedCount: Int,
    content: @Composable () -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
        GlassCard(
            onClick = onToggle,
            contentPadding = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("today_tools_drawer_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (expanded) "Hide daily tools & worship" else "Daily tools & worship",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Rhythm ($markedCount/5) · Adhkar · 99 Names · Sunnah windows",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse daily tools" else "Expand daily tools",
                    tint = c.accent
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            content()
        }
    }
}

@Composable
private fun DevotionalQuickRow(
    onOpenAdhkar: () -> Unit,
    onOpenNames99: () -> Unit
) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.glassSurfaceStrong,
            border = BorderStroke(1.dp, c.glassBorder),
            onClick = onOpenAdhkar,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("quick_open_adhkar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Outlined.WbTwilight, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                Column {
                    Text("Daily Adhkar", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    Text("الأذكار", style = MaterialTheme.typography.labelSmall.copy(fontFamily = AmiriFontFamily), color = c.accent)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.glassSurfaceStrong,
            border = BorderStroke(1.dp, c.glassBorder),
            onClick = onOpenNames99,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("quick_open_names99")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Outlined.StarOutline, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                Column {
                    Text("99 Names", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    Text("الأسماء الحسنى", style = MaterialTheme.typography.labelSmall.copy(fontFamily = AmiriFontFamily), color = c.accent)
                }
            }
        }
    }
}

@Composable
private fun TodayHeader(
    state: AppUiState,
    today: TodayContext?,
    showFridayHighlight: Boolean,
    onOpenQuickSwitch: () -> Unit,
    onOpenSoundSheet: () -> Unit,
    onOpenFiqhGuide: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenHijri: () -> Unit,
    onShareTimetable: () -> Unit,
    onOpenMonthlyTimetable: () -> Unit,
    onToggleFastingMode: () -> Unit
) {
    val c = LocalAppColors.current
    val showGeo = LocalGeometricAccents.current
    val date = today?.today ?: LocalDate.now()
    val dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
    val themeMode = ThemeMode.fromPref(state.settings.themeMode)
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
        ThemeMode.AMOLED -> Icons.Outlined.Contrast
        ThemeMode.SCHEDULED -> Icons.Outlined.Schedule
        ThemeMode.AUTO_SOLAR, ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (showGeo) {
            GeometricStarOrnament(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(64.dp),
                alpha = if (c.isDark) 0.14f else 0.18f
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TabHeader(
                title = if (showFridayHighlight) "Jumu'ah" else "Today",
                arabicTitle = if (showFridayHighlight) "الجمعة" else "اليوم",
                subtitle = if (showFridayHighlight) "Jumu'ah Mubarak · $dateLabel" else dateLabel,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("today_theme_toggle")
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Switch theme (${themeMode.label})",
                                tint = c.accent
                            )
                        }
                        IconButton(
                            onClick = onOpenSoundSheet,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Adhan & reminder sound",
                                tint = c.accent
                            )
                        }
                        IconButton(
                            onClick = onOpenFiqhGuide,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = "Ahl al-Hadith Fiqh guide",
                                tint = c.accent
                            )
                        }
                    }
                }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                GlassChip(
                    label = state.hijri?.formatted ?: "Hijri calendar",
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = onOpenHijri
                )
                GlassChip(
                    label = "30-Day",
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = onOpenMonthlyTimetable,
                    modifier = Modifier.testTag("today_monthly_chip")
                )
                if (state.hijri?.isAdjusted == true) {
                    GlassChip("Adjusted")
                }
                if (state.hijri?.usedSunsetBoundary == true) {
                    GlassChip("After Maghrib")
                }
                if (showFridayHighlight) {
                    GlassChip("Friday mode", selected = true)
                }
                GlassChip(
                    label = "Fasting",
                    icon = Icons.Filled.AutoAwesome,
                    selected = state.settings.fastingModeEnabled,
                    onClick = onToggleFastingMode
                )
                GlassChip(modeLabel(state.settings), selected = state.settings.locationMode == LocationMode.AUTOMATIC)
            }

            val sourceKind = when {
                today?.travelMode == true -> SourceKind.TRAVEL
                today?.mosque != null -> SourceKind.MOSQUE
                state.settings.locationMode == LocationMode.MANUAL -> SourceKind.MANUAL
                else -> SourceKind.CALCULATED
            }
            val sourceChipLabel = when {
                today?.mosque != null -> today.place?.displayName?.let { "${today.mosque.name} · $it" } ?: today.mosque.name
                today?.travelMode == true -> "Travel · Estimated"
                else -> "Calculated times"
            }

            GlassCard(
                onClick = onOpenQuickSwitch,
                contentPadding = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_mosque_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SourceChip(
                        kind = sourceKind,
                        label = sourceChipLabel,
                        icon = if (today?.mosque != null) Icons.Outlined.Mosque else Icons.Filled.LocationOn,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onShareTimetable,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("today_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share today's timetable",
                            tint = c.textSecondary
                        )
                    }
                    Text(
                        "Switch",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accent,
                        modifier = Modifier.padding(end = 6.dp)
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

@Composable
private fun NextPrayerHero(
    state: AppUiState,
    today: TodayContext?,
    clockTickFlow: StateFlow<ClockTick>?,
    onOpenMosques: () -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val liveTick = clockTickFlow?.collectAsStateWithLifecycle()?.value
    val liveNowMillis = liveTick?.nowMillis ?: state.nowMillis
    val liveCountdownMillis = liveTick?.countdownMillis ?: state.countdownMillis
    val next = today?.next

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_prayer_hero"),
        strong = true
    ) {
        if (today == null || next == null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "No upcoming prayer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    "Add a mosque timetable or allow location so times can be resolved. Nothing is invented.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                SecondaryGlassButton("Set up a mosque", onClick = onOpenMosques, modifier = Modifier.fillMaxWidth())
            }
            return@GlassCard
        }

        val currentPrayer = today.currentPrayer
        val start = currentPrayer?.let { today.resolved[it]?.adhan?.toEpochMilli() }
            ?: (next.instant.toEpochMilli() - 3 * 3600 * 1000L)
        val end = next.instant.toEpochMilli()
        val total = (end - start).coerceAtLeast(1L)
        val elapsed = (liveNowMillis - start).coerceIn(0L, total)
        val fractionTarget = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val fraction by animateFloatAsState(
            targetValue = fractionTarget,
            animationSpec = tween(motion.ms(Motion.ELEMENT)),
            label = "nextPrayerElapsed"
        )

        val countdownStr = formatDuration(liveCountdownMillis)
        val sourceKind = when (next.source) {
            TimeSource.MOSQUE_TIMETABLE, TimeSource.MANUAL_OVERRIDE -> SourceKind.MOSQUE
            TimeSource.TRAVEL_CALCULATED -> SourceKind.TRAVEL
            TimeSource.CALCULATED -> SourceKind.CALCULATED
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, c.glassBorder, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_today_hero),
                    contentDescription = "Evening mosque domes sanctuary illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x52071A13),
                                    Color(0xBD071A13)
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
                    Text(
                        text = if (next.isTomorrow) "TOMORROW" else "NEXT PRAYER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFF6E7B4)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC0D4E38),
                        border = BorderStroke(1.dp, Color(0x70E6B84C))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (next.mosqueName != null) Icons.Outlined.Mosque else Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFF3CF6B),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = next.mosqueName ?: next.source.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFAF6EB),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            BreathingIcon(icon = iconForPrayer(next.prayer), size = 44.dp)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = next.prayer.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = next.prayer.arabicTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                    color = c.textSecondary
                )
            }

            RollingCountdown(
                text = countdownStr,
                spokenDescription = "${next.prayer.title} in $countdownStr"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val use24Hour = LocalUse24HourClock.current
                LabeledValue("Adhan", formatClock(next.instant, today.zone, use24Hour))
                LabeledValue(
                    label = "Iqamah",
                    value = next.iqamah?.let { formatClock(it, today.zone, use24Hour) } ?: "Not entered",
                    valueColor = if (next.iqamah == null) c.textSecondary else c.accent
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.glassBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.accent)
                )
            }
        }
    }
}

@Composable
private fun DailyPrayerRhythmCard(
    today: TodayContext?,
    markedPrayers: Set<PrayerName>,
    nowMillis: Long,
    streakDays: Int = 0,
    weeklyCounts: List<Pair<LocalDate, Int>> = emptyList(),
    clockTickFlow: StateFlow<ClockTick>? = null
) {
    val c = LocalAppColors.current
    val markedCount = markedPrayers.size.coerceIn(0, 5)
    val liveNowMillis = clockTickFlow?.collectAsStateWithLifecycle()?.value?.nowMillis ?: nowMillis
    val fajrMillis = today?.resolved?.get(PrayerName.FAJR)?.adhan?.toEpochMilli()
    val ishaMillis = today?.resolved?.get(PrayerName.ISHA)?.adhan?.toEpochMilli()
    val solarFraction = if (fajrMillis != null && ishaMillis != null && ishaMillis > fajrMillis) {
        ((liveNowMillis - fajrMillis).toFloat() / (ishaMillis - fajrMillis).toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Daily prayer rhythm",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    if (streakDays > 0) {
                        Pill(
                            text = "${streakDays}d streak",
                            color = c.accent,
                            background = c.accentSoft
                        )
                    }
                }
                Text(
                    "$markedCount of 5 marked",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (markedCount == 5) c.success else c.accent
                )
            }

            SimpleProgressBar(progress = markedCount / 5f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrayerName.obligatories.forEach { prayer ->
                    val done = prayer in markedPrayers
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (done) c.accentSoft else c.glassSurfaceStrong,
                        border = BorderStroke(1.dp, if (done) c.accent else c.glassBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = prayer.title.take(3),
                            modifier = Modifier.padding(vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (done) c.accent else c.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            if (weeklyCounts.isNotEmpty()) {
                val weeklyTotal = weeklyCounts.sumOf { it.second }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "7-day overview",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        Text(
                            "$weeklyTotal / 35 prayers logged",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weeklyCounts.forEachIndexed { idx, (dayDate, count) ->
                            val isTodayDay = idx == weeklyCounts.lastIndex
                            val fullDay = count == 5
                            val anyDay = count > 0
                            val dayInitial = dayDate.dayOfWeek.name.take(1)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        fullDay -> c.success.copy(alpha = 0.20f)
                                        anyDay -> c.accentSoft
                                        else -> c.glassSurfaceStrong
                                    },
                                    border = BorderStroke(
                                        width = if (isTodayDay) 1.4.dp else 1.dp,
                                        color = when {
                                            fullDay -> c.success
                                            anyDay || isTodayDay -> c.accent
                                            else -> c.glassBorder
                                        }
                                    ),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = if (anyDay) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                fullDay -> c.success
                                                anyDay -> c.accent
                                                else -> c.textSecondary
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = if (isTodayDay) "Today" else dayInitial,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTodayDay) c.accent else c.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (solarFraction != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Fajr · Dawn", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Text("Dhuhr · Noon", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Text("Isha · Night", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    }
                    SimpleProgressBar(progress = solarFraction)
                }
            }
        }
    }
}

private fun buildShareTimetableText(
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    hijriFormatted: String?
): String {
    val header = today?.mosque?.name ?: "Calculated Prayer Schedule"
    val dateLine = (today?.today ?: LocalDate.now())
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
    return buildString {
        appendLine("Namaz Times · $header")
        append(dateLine)
        if (!hijriFormatted.isNullOrBlank()) append(" ($hijriFormatted)")
        appendLine()
        appendLine()
        prayerRows.forEach { row ->
            val adhan = row.adhanFormatted ?: "Not entered"
            val iqamah = row.iqamahFormatted?.let { "Iqamah $it" } ?: "Iqamah Not entered"
            appendLine("${row.name}: $adhan · $iqamah")
        }
    }.trim()
}

@Composable
private fun PrayerTimelineCard(
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    markedPrayers: Set<PrayerName>,
    hapticsEnabled: Boolean,
    onPrayerRowClick: (PrayerRowUi) -> Unit,
    onTogglePrayed: (PrayerName, Boolean) -> Unit,
    onToggleCompactRows: () -> Unit,
    onOpenMonthlyTimetable: () -> Unit
) {
    val c = LocalAppColors.current
    val compact = LocalCompactPrayerRows.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_timeline_card"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Today's prayer timeline", modifier = Modifier.padding(top = 0.dp).weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassChip(
                    label = "30-Day",
                    onClick = onOpenMonthlyTimetable,
                    modifier = Modifier.testTag("timeline_monthly_button")
                )
                GlassChip(
                    label = if (compact) "Compact" else "Detailed",
                    selected = compact,
                    onClick = onToggleCompactRows,
                    modifier = Modifier.testTag("prayer_rows_density_chip")
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
            prayerRows.forEachIndexed { index, row ->
                PrayerRow(
                    row = row,
                    isMarked = row.prayer in markedPrayers,
                    hapticsEnabled = hapticsEnabled,
                    compact = compact,
                    onRowClick = { onPrayerRowClick(row) },
                    onTogglePrayed = { mark -> onTogglePrayed(row.prayer, mark) }
                )
                if (index < prayerRows.lastIndex) {
                    HorizontalDivider(
                        color = c.glassBorder.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
        if (today?.sunrise != null) {
            val use24Hour = LocalUse24HourClock.current
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Sunrise (informational)",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Text(
                    formatClock(today.sunrise, today.zone, use24Hour),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SetupChecklistCard(
    state: AppUiState,
    onOpenMosques: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenNotifications: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    val hasMosque = state.snapshot.mosques.any { it.isEnabled && !it.isArchived }
    val remindersReady = state.settings.remindersEnabled && state.notificationsAllowed
    val locationReady = state.locationPermissionGranted || state.snapshot.places.isNotEmpty()
    val allDone = hasMosque && remindersReady && locationReady

    AnimatedVisibility(visible = !state.settings.setupChecklistDismissed && !allDone) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Finish setup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss setup checklist",
                        tint = c.textSecondary
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChecklistActionRow("Add mosque & timetable", hasMosque, onOpenMosques)
                ChecklistActionRow("Allow Adhan reminders", remindersReady, onOpenNotifications)
                ChecklistActionRow("Save a place or allow location", locationReady, onOpenPlaces)
            }
        }
    }
}

@Composable
private fun ChecklistActionRow(
    title: String,
    done: Boolean,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (done) c.success.copy(alpha = 0.12f) else c.glassSurfaceStrong)
            .clickable(enabled = !done, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) c.success else c.accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) c.textSecondary else c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!done) {
            Text("Set up", style = MaterialTheme.typography.labelMedium, color = c.accent)
        }
    }
}

private fun buildPriorityBanner(
    state: AppUiState,
    today: TodayContext?,
    onEnableReminders: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRepairReminders: () -> Unit,
    onOpenMosques: () -> Unit
): PriorityBanner? {
    val candidates = mutableListOf<PriorityBanner>()
    if (!state.settings.remindersEnabled) {
        candidates += PriorityBanner(
            message = "Prayer reminders are turned off. Prayer times and tracking still work.",
            actionLabel = "Turn on reminders",
            icon = Icons.Outlined.NotificationsOff,
            extraIssueCount = 0,
            onAction = onEnableReminders
        )
    } else {
        if (!state.notificationsAllowed) {
            candidates += PriorityBanner(
                message = "Notifications are blocked by Android, so Adhan alerts cannot appear.",
                actionLabel = "Open notification settings",
                icon = Icons.Outlined.NotificationsOff,
                extraIssueCount = 0,
                onAction = onOpenNotificationSettings
            )
        } else if (!state.adhanChannelEnabled) {
            candidates += PriorityBanner(
                message = "The Prayer Adhan notification channel is turned off.",
                actionLabel = "Open channel settings",
                icon = Icons.Outlined.NotificationsOff,
                extraIssueCount = 0,
                onAction = onOpenNotificationSettings
            )
        }
        if (!state.exactAlarmAvailable) {
            candidates += PriorityBanner(
                message = "Exact alarms are restricted; Android may delay Adhan notifications.",
                actionLabel = "Allow exact alarms",
                icon = Icons.Outlined.WarningAmber,
                extraIssueCount = 0,
                onAction = onOpenExactAlarmSettings
            )
        }
        if (state.settings.remindersNeedRepair) {
            candidates += PriorityBanner(
                message = "Some alarms could not be armed after your last timetable update.",
                actionLabel = "Repair reminders",
                icon = Icons.Outlined.WarningAmber,
                extraIssueCount = 0,
                onAction = onRepairReminders
            )
        }
    }
    if (today == null || today.mosque == null) {
        candidates += PriorityBanner(
            message = "No mosque timetable is active. Showing calculated fallback times.",
            actionLabel = "Choose or add a mosque",
            icon = Icons.Outlined.Mosque,
            extraIssueCount = 0,
            onAction = onOpenMosques
        )
    } else if (!today.travelMode && today.timetable?.hasAnyTime == false) {
        candidates += PriorityBanner(
            message = "${today.mosque.name} has no entered times yet. Calculated estimates are shown.",
            actionLabel = "Enter timetable",
            icon = Icons.Outlined.Mosque,
            extraIssueCount = 0,
            onAction = onOpenMosques
        )
    }

    val top = candidates.firstOrNull() ?: return null
    val extra = (state.reliabilityIssueCount - 1).coerceAtLeast(0).coerceAtLeast(candidates.size - 1)
    return top.copy(extraIssueCount = extra)
}

private fun iconForPrayer(prayer: PrayerName): ImageVector = when (prayer) {
    PrayerName.FAJR -> Icons.Outlined.WbTwilight
    PrayerName.DHUHR -> Icons.Outlined.WbSunny
    PrayerName.ASR -> Icons.Outlined.Brightness5
    PrayerName.MAGHRIB -> Icons.Outlined.NightsStay
    PrayerName.ISHA -> Icons.Outlined.DarkMode
}

