package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.data.cloud.CloudAuthState
import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.data.local.QuranSession
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.HijriInfo
import com.example.domain.model.LastLocation
import com.example.domain.model.MosqueProfile
import com.example.domain.model.QasrStatus
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.SavedPlace
import com.example.domain.model.ZakatSnapshot
import com.example.prayer.TodayContext
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class NavGateState(
    val loading: Boolean = true,
    val onboardingComplete: Boolean = false
)

@Immutable
internal data class TodaySliceKey(
    val loading: Boolean,
    val today: TodayContext?,
    val history: List<PrayerHistoryRecord>,
    val recentHistory: List<PrayerHistoryRecord>,
    val hijri: HijriInfo?,
    val nowMillis: Long,
    val busy: Boolean,
    val activeErrorBanner: UiErrorState?,
    val exactAlarmAvailable: Boolean,
    val notificationsAllowed: Boolean,
    val adhanChannelEnabled: Boolean,
    val locationPermissionGranted: Boolean,
    val locationServicesEnabled: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val dndPolicyAccessGranted: Boolean,
    val isAudioPreviewPlaying: Boolean,
    val audioPreviewLabel: String?,
    val activeMosques: List<MosqueProfile>,
    val activePlaces: List<SavedPlace>,
    val qasrStatus: QasrStatus,
    val reliabilityIssueCount: Int,
    // Relevant settings subset for Today tab
    val setupChecklistDismissed: Boolean,
    val compactPrayerRows: Boolean,
    val todayToolsExpanded: Boolean,
    val use24HourClock: Boolean,
    val fridayModeHighlightEnabled: Boolean,
    val hapticsEnabled: Boolean,
    val colorBlindSafeMarkers: Boolean,
    val remindersEnabled: Boolean,
    val remindersNeedRepair: Boolean,
    val reminderSoundModeName: String,
    val spokenAnnouncementEnabled: Boolean,
    val prayerSilenceEnabled: Boolean,
    val ongoingCountdownEnabled: Boolean,
    val tasbihCount: Int,
    val tasbihTarget: Int,
    val studiedAsmaCount: Int,
    val adhkarProgressDate: String,
    val adhkarCounts: Map<String, Int>,
    val fastingModeEnabled: Boolean,
    val fastingDates: Set<String>,
    val jumuahCheckedDate: String,
    val jumuahCheckedIds: Set<String>,
    val quranTodayRukus: Int,
    val quranDailyGoal: Int
)

@Immutable
internal data class QiblaSliceKey(
    val mosque: MosqueProfile?,
    val place: SavedPlace?,
    val lastLocation: LastLocation?,
    val hapticsEnabled: Boolean
)

@Immutable
internal data class QuranSliceKey(
    val todayDate: LocalDate?,
    val quran: QuranSnapshot,
    val quranSessionsToday: List<QuranSession>,
    val markedRukuKeys: Set<String>,
    val quranSettings: com.example.domain.model.QuranSettings,
    val bookmarkedRukuKeys: Set<String>,
    val rukuNotes: Map<String, String>,
    val hapticsEnabled: Boolean,
    val colorBlindSafeMarkers: Boolean,
    val use24HourClock: Boolean,
    val busy: Boolean
)

@Immutable
internal data class PlacesSliceKey(
    val snapshot: MosqueSnapshot,
    val today: TodayContext?,
    val locationPermissionGranted: Boolean,
    val backgroundLocationGranted: Boolean,
    val locationServicesEnabled: Boolean,
    val activeErrorBanner: UiErrorState?,
    val lastLocation: LastLocation?,
    val locationModeName: String,
    val lastSelectionReason: String,
    val temporaryMosqueId: String?,
    val temporaryExpiresAtMillis: Long?,
    val automaticLocationEnabled: Boolean,
    val manualMosqueId: String?,
    val manualPlaceId: String?,
    val use24HourClock: Boolean,
    val busy: Boolean
)

@Immutable
internal data class HistorySliceKey(
    val todayDate: LocalDate?,
    val zone: ZoneId?,
    val recentHistory: List<PrayerHistoryRecord>,
    val qada: List<QadaRecord>,
    val qadaEnabled: Boolean,
    val colorBlindSafeMarkers: Boolean,
    val use24HourClock: Boolean,
    val busy: Boolean
)

@Immutable
internal data class ZakatSliceKey(
    val todayDate: LocalDate?,
    val hijriYear: Int?,
    val zakatSnapshots: List<ZakatSnapshot>,
    val zakatStandard: String,
    val zakatGoldPricePerGram: String,
    val zakatSilverPricePerGram: String,
    val fidyahMealCost: String,
    val zakatCurrencyCode: String,
    val busy: Boolean
)

@Immutable
internal data class MoreSliceKey(
    val loading: Boolean,
    val pinnedMoreRoutes: Set<String>,
    val studiedAsmaCount: Int,
    val tasbihCount: Int,
    val recentHistoryCount: Int,
    val mosqueCount: Int,
    val presetName: String,
    val remindersEnabled: Boolean,
    val locationModeName: String,
    val automaticLocationEnabled: Boolean,
    val temporaryExpiresAtMillis: Long?,
    val reliabilityIssueCount: Int,
    val themeMode: String,
    val appLockEnabled: Boolean,
    val widgetShowIqamah: Boolean,
    val widgetShowHijri: Boolean,
    val cloudAuthState: CloudAuthState,
    val devotionalRoutinesSize: Int,
    val fastingDaysCount: Int
)

internal fun AppUiState.toTodaySliceKey(): TodaySliceKey = TodaySliceKey(
    loading = loading,
    today = today,
    history = history,
    recentHistory = recentHistory,
    hijri = hijri,
    nowMillis = nowMillis,
    busy = busy,
    activeErrorBanner = activeErrorBanner,
    exactAlarmAvailable = exactAlarmAvailable,
    notificationsAllowed = notificationsAllowed,
    adhanChannelEnabled = adhanChannelEnabled,
    locationPermissionGranted = locationPermissionGranted,
    locationServicesEnabled = locationServicesEnabled,
    batteryOptimizationIgnored = batteryOptimizationIgnored,
    dndPolicyAccessGranted = dndPolicyAccessGranted,
    isAudioPreviewPlaying = isAudioPreviewPlaying,
    audioPreviewLabel = audioPreviewLabel,
    activeMosques = snapshot.mosques,
    activePlaces = snapshot.places,
    qasrStatus = qasrStatus,
    reliabilityIssueCount = reliabilityIssueCount,
    setupChecklistDismissed = settings.setupChecklistDismissed,
    compactPrayerRows = settings.compactPrayerRows,
    todayToolsExpanded = settings.todayToolsExpanded,
    use24HourClock = settings.use24HourClock,
    fridayModeHighlightEnabled = settings.fridayModeHighlightEnabled,
    hapticsEnabled = settings.hapticsEnabled,
    colorBlindSafeMarkers = settings.colorBlindSafeMarkers,
    remindersEnabled = settings.remindersEnabled,
    remindersNeedRepair = settings.remindersNeedRepair,
    reminderSoundModeName = settings.reminderSoundMode.name,
    spokenAnnouncementEnabled = settings.spokenAnnouncementEnabled,
    prayerSilenceEnabled = settings.prayerSilenceEnabled,
    ongoingCountdownEnabled = settings.ongoingCountdownEnabled,
    tasbihCount = settings.tasbihCount,
    tasbihTarget = settings.tasbihTarget,
    studiedAsmaCount = settings.studiedAsmaNumbers.size,
    adhkarProgressDate = settings.adhkarProgressDate,
    adhkarCounts = settings.adhkarCounts,
    fastingModeEnabled = settings.fastingModeEnabled,
    fastingDates = settings.fastingDates,
    jumuahCheckedDate = settings.jumuahCheckedDate,
    jumuahCheckedIds = settings.jumuahCheckedIds,
    quranTodayRukus = quran.completedToday,
    quranDailyGoal = settings.quran.dailyGoal
)

internal fun AppUiState.toQiblaSliceKey(): QiblaSliceKey = QiblaSliceKey(
    mosque = today?.mosque,
    place = today?.place,
    lastLocation = settings.lastLocation,
    hapticsEnabled = settings.hapticsEnabled
)

internal fun AppUiState.toQuranSliceKey(): QuranSliceKey = QuranSliceKey(
    todayDate = today?.today,
    quran = quran,
    quranSessionsToday = quranSessionsToday,
    markedRukuKeys = markedRukuKeys,
    quranSettings = settings.quran,
    bookmarkedRukuKeys = settings.bookmarkedRukuKeys,
    rukuNotes = settings.rukuNotes,
    hapticsEnabled = settings.hapticsEnabled,
    colorBlindSafeMarkers = settings.colorBlindSafeMarkers,
    use24HourClock = settings.use24HourClock,
    busy = busy
)

internal fun AppUiState.toPlacesSliceKey(): PlacesSliceKey = PlacesSliceKey(
    snapshot = snapshot,
    today = today,
    locationPermissionGranted = locationPermissionGranted,
    backgroundLocationGranted = backgroundLocationGranted,
    locationServicesEnabled = locationServicesEnabled,
    activeErrorBanner = activeErrorBanner,
    lastLocation = settings.lastLocation,
    locationModeName = settings.locationMode.name,
    lastSelectionReason = settings.lastSelectionReason,
    temporaryMosqueId = settings.temporaryMosqueId,
    temporaryExpiresAtMillis = settings.temporaryExpiresAtMillis,
    automaticLocationEnabled = settings.automaticLocationEnabled,
    manualMosqueId = settings.manualMosqueId,
    manualPlaceId = settings.manualPlaceId,
    use24HourClock = settings.use24HourClock,
    busy = busy
)

internal fun AppUiState.toHistorySliceKey(): HistorySliceKey = HistorySliceKey(
    todayDate = today?.today,
    zone = today?.zone,
    recentHistory = recentHistory,
    qada = qada,
    qadaEnabled = settings.qadaEnabled,
    colorBlindSafeMarkers = settings.colorBlindSafeMarkers,
    use24HourClock = settings.use24HourClock,
    busy = busy
)

internal fun AppUiState.toZakatSliceKey(): ZakatSliceKey = ZakatSliceKey(
    todayDate = today?.today,
    hijriYear = hijri?.year,
    zakatSnapshots = zakatSnapshots,
    zakatStandard = settings.zakatNisabStandard,
    zakatGoldPricePerGram = settings.zakatGoldPricePerGram,
    zakatSilverPricePerGram = settings.zakatSilverPricePerGram,
    fidyahMealCost = settings.fidyahMealCost,
    zakatCurrencyCode = settings.zakatCurrencyCode,
    busy = busy
)

internal fun AppUiState.toMoreSliceKey(): MoreSliceKey = MoreSliceKey(
    loading = loading,
    pinnedMoreRoutes = settings.pinnedMoreRoutes,
    studiedAsmaCount = settings.studiedAsmaNumbers.size,
    tasbihCount = settings.tasbihCount,
    recentHistoryCount = recentHistory.size,
    mosqueCount = snapshot.mosques.size,
    presetName = settings.calculation.preset.title,
    remindersEnabled = settings.remindersEnabled,
    locationModeName = settings.locationMode.name,
    automaticLocationEnabled = settings.automaticLocationEnabled,
    temporaryExpiresAtMillis = settings.temporaryExpiresAtMillis,
    reliabilityIssueCount = reliabilityIssueCount,
    themeMode = settings.themeMode,
    appLockEnabled = settings.appLockEnabled,
    widgetShowIqamah = settings.widgetShowIqamah,
    widgetShowHijri = settings.widgetShowHijri,
    cloudAuthState = cloudAuthState,
    devotionalRoutinesSize = settings.devotionalRoutines.size,
    fastingDaysCount = settings.fastingDates.size
)
