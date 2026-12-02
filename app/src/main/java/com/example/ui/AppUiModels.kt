package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.core.design.AccentPreset
import com.example.core.design.AnimationSetting
import com.example.core.design.GlassDepthPreset
import com.example.core.design.TextScalePreset
import com.example.core.design.ThemeMode
import com.example.data.cloud.CloudAuthState
import com.example.data.local.PrayerHistoryRecord
import com.example.data.local.QadaRecord
import com.example.data.local.QuranSession
import com.example.data.repository.MosqueSnapshot
import com.example.domain.model.AppSettings
import com.example.domain.model.HijriInfo
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.domain.model.QasrAdvisor
import com.example.domain.model.QasrStatus
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.SavedPlace
import com.example.domain.model.SolarSkyPhase
import com.example.domain.model.ZakatSnapshot
import com.example.domain.model.resolveSolarSkyPhase
import com.example.navigation.AppDestination
import com.example.prayer.TodayContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class ClockTick(
    val nowMillis: Long = System.currentTimeMillis(),
    val countdownMillis: Long = 0L
)

@Immutable
data class UiSnackbarEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val isError: Boolean = false,
    val actionLabel: String? = null,
    val onUndo: (suspend () -> Unit)? = null
)

@Immutable
data class UiErrorState(
    val id: Long = System.nanoTime(),
    val title: String,
    val message: String,
    val actionLabel: String? = null,
    val onRetry: (suspend () -> Unit)? = null
)

@Immutable
data class DiagnosticEvent(
    val id: Long = System.nanoTime(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val area: String,
    val message: String,
    val isError: Boolean = false
)

/**
 * Scoped UI state consumed by [com.example.MainActivity] so theme & first-frame readiness updates
 * do not recompose the root theme wrapper on unrelated tab state changes (e.g., Quran or Tasbih).
 */
@Immutable
data class ThemeShellState(
    val loading: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val animationSetting: AnimationSetting = AnimationSetting.FOLLOW_SYSTEM,
    val dynamicColor: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.GOLD,
    val highContrastGlass: Boolean = false,
    val textScalePreset: TextScalePreset = TextScalePreset.STANDARD,
    val warmNightTintEnabled: Boolean = false,
    val celestialBackdropEnabled: Boolean = true,
    val use24HourClock: Boolean = false,
    val glassDepthPreset: GlassDepthPreset = GlassDepthPreset.BALANCED,
    val geometricAccentsEnabled: Boolean = true,
    val compactPrayerRows: Boolean = false,
    val skyPhase: SolarSkyPhase? = null,
    val scheduledDarkStartMinutes: Int = 20 * 60,
    val scheduledDarkEndMinutes: Int = 6 * 60,
    val todayFajr: Instant? = null,
    val todayMaghrib: Instant? = null,
    val todayIsha: Instant? = null,
    val appLockEnabled: Boolean = false,
    val flagSecureEnabled: Boolean = false
)

/**
 * Scoped shell chrome state consumed by [com.example.navigation.AppShell] to isolate snackbar and
 * navigation badge updates from high-frequency content changes.
 */
@Immutable
data class AppShellState(
    val snackbarEvent: UiSnackbarEvent? = null,
    val destinationsNeedingAttention: Set<AppDestination> = emptySet()
)

@Immutable
data class AppUiState(
    val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val snapshot: MosqueSnapshot = MosqueSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val today: TodayContext? = null,
    val history: List<PrayerHistoryRecord> = emptyList(),
    val recentHistory: List<PrayerHistoryRecord> = emptyList(),
    val qada: List<QadaRecord> = emptyList(),
    val quran: QuranSnapshot = QuranSnapshot(),
    val quranSessionsToday: List<QuranSession> = emptyList(),
    val markedRukuKeys: Set<String> = emptySet(),
    val hijri: HijriInfo? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val countdownMillis: Long = 0,
    val message: String? = null,
    val snackbarEvent: UiSnackbarEvent? = null,
    val activeErrorBanner: UiErrorState? = null,
    val diagnosticEvents: List<DiagnosticEvent> = emptyList(),
    val exactAlarmAvailable: Boolean = true,
    val notificationsAllowed: Boolean = true,
    val adhanChannelEnabled: Boolean = true,
    val locationPermissionGranted: Boolean = false,
    val backgroundLocationGranted: Boolean = false,
    val locationServicesEnabled: Boolean = false,
    val batteryOptimizationIgnored: Boolean = true,
    val bootReceiverEnabled: Boolean = true,
    val dndPolicyAccessGranted: Boolean = false,
    val armedAlarmCount: Int = 0,
    val schedulingHorizonStartMillis: Long? = null,
    val schedulingHorizonEndMillis: Long? = null,
    val nextArmedOccurrenceLabel: String? = null,
    val busy: Boolean = false,
    val isAudioPreviewPlaying: Boolean = false,
    val audioPreviewLabel: String? = null,
    val zakatSnapshots: List<ZakatSnapshot> = emptyList(),
    val cloudAuthState: CloudAuthState = CloudAuthState.SignedOut,
    val cloudSyncBusy: Boolean = false,
    val lastCloudSyncStatus: String? = null,
    val cloudSyncFailed: Boolean = false,
    val pendingCloudDeletesCount: Int = 0,
    val cloudCustomAudioNotice: Boolean = false
) {
    val activeMosque: MosqueProfile? get() = today?.mosque
    val activePlace: SavedPlace? get() = today?.place
    val qasrStatus: QasrStatus
        get() = QasrAdvisor.evaluate(settings, snapshot.places, activePlace, activeMosque)
    val reliabilityIssueCount: Int
        get() {
            var count = 0
            if (settings.remindersNeedRepair) count++
            if (settings.remindersEnabled) {
                if (!notificationsAllowed) count++
                if (!adhanChannelEnabled) count++
                if (!exactAlarmAvailable) count++
                if (!batteryOptimizationIgnored) count++
                if (!bootReceiverEnabled) count++
            }
            if (settings.prayerSilenceEnabled && !dndPolicyAccessGranted) count++
            return count
        }
    val destinationsNeedingAttention: Set<AppDestination>
        get() = if (reliabilityIssueCount > 0) setOf(AppDestination.MORE) else emptySet()

    fun toThemeShellState(): ThemeShellState = ThemeShellState(
        loading = loading,
        themeMode = ThemeMode.fromPref(settings.themeMode),
        animationSetting = settings.animationSetting,
        dynamicColor = settings.dynamicColorEnabled,
        accentPreset = settings.accentPreset,
        highContrastGlass = settings.highContrastGlass,
        textScalePreset = settings.textScalePreset,
        warmNightTintEnabled = settings.warmNightTintEnabled,
        celestialBackdropEnabled = settings.celestialBackdropEnabled,
        use24HourClock = settings.use24HourClock,
        glassDepthPreset = settings.glassDepthPreset,
        geometricAccentsEnabled = settings.geometricAccentsEnabled,
        compactPrayerRows = settings.compactPrayerRows,
        skyPhase = if (settings.skyPhaseBackdropEnabled) {
            resolveSolarSkyPhase(
                resolved = today?.resolved,
                sunrise = today?.sunrise,
                zone = today?.zone ?: ZoneId.systemDefault()
            )
        } else {
            null
        },
        scheduledDarkStartMinutes = settings.scheduledDarkStartMinutes,
        scheduledDarkEndMinutes = settings.scheduledDarkEndMinutes,
        todayFajr = today?.resolved?.get(PrayerName.FAJR)?.adhan,
        todayMaghrib = today?.resolved?.get(PrayerName.MAGHRIB)?.adhan,
        todayIsha = today?.resolved?.get(PrayerName.ISHA)?.adhan,
        appLockEnabled = settings.appLockEnabled,
        flagSecureEnabled = settings.flagSecureEnabled
    )

    fun toShellState(): AppShellState = AppShellState(
        snackbarEvent = snackbarEvent,
        destinationsNeedingAttention = destinationsNeedingAttention
    )
}

/**
 * Counts consecutive days with at least one explicitly logged prayer, starting from [anchorDate]
 * (or yesterday if nothing has been logged yet today). Never assumes or invents unmarked days.
 */
fun computePrayerLoggingStreak(
    history: List<PrayerHistoryRecord>,
    anchorDate: LocalDate = LocalDate.now()
): Int {
    if (history.isEmpty()) return 0
    val loggedDates = history.mapTo(HashSet()) { it.trackingDate }
    var cursor = when {
        anchorDate in loggedDates -> anchorDate
        anchorDate.minusDays(1) in loggedDates -> anchorDate.minusDays(1)
        else -> return 0
    }
    var streak = 0
    while (cursor in loggedDates) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}

/**
 * Returns the 7-day window ending at [anchorDate] with the exact count (0..5) of explicitly
 * logged obligatory prayers per date. Unmarked days always report 0.
 */
fun computeWeeklyPrayerCounts(
    history: List<PrayerHistoryRecord>,
    anchorDate: LocalDate = LocalDate.now()
): List<Pair<LocalDate, Int>> {
    val countsByDate = history
        .groupBy { it.trackingDate }
        .mapValues { (_, records) ->
            records.mapTo(HashSet()) { it.prayer }
                .count { it in PrayerName.obligatories }
                .coerceIn(0, 5)
        }
    return (6 downTo 0).map { offset ->
        val date = anchorDate.minusDays(offset.toLong())
        date to (countsByDate[date] ?: 0)
    }
}
