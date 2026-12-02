package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Immutable
data class LastSelectionDecision(
    val timestampMillis: Long,
    val accuracyMeters: Float,
    val mode: LocationMode,
    val selectedMosqueId: String?,
    val selectedPlaceId: String?,
    val reason: String,
    val confidence: String
)

@Immutable
data class PersonalDuaEntry(
    val id: String,
    val title: String,
    val arabic: String = "",
    val notes: String = "",
    val tag: String = "Personal",
    val isFavorite: Boolean = false,
    val updatedAtMillis: Long = 0L
)

enum class QuickSettingsTileAction(
    val key: String,
    val label: String,
    val subtitle: String
) {
    TOGGLE_SILENCE(
        key = "toggle_silence",
        label = "Toggle Prayer Silence",
        subtitle = "Switch prayer DND silencing on or off"
    ),
    MARK_PRAYED(
        key = "mark_prayed",
        label = "Mark Next Prayer Prayed",
        subtitle = "Log active/next obligatory prayer in one tap"
    ),
    OPEN_TODAY(
        key = "open_today",
        label = "Open Today Screen",
        subtitle = "Launch Namaz Times directly from Quick Settings"
    );

    companion object {
        fun fromPref(value: String?): QuickSettingsTileAction =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.name == value }
                ?: TOGGLE_SILENCE
    }
}

@Immutable
data class AppSettings(
    val onboardingComplete: Boolean = false,
    val themeMode: String = "system",
    val scheduledDarkStartMinutes: Int = 20 * 60,
    val scheduledDarkEndMinutes: Int = 6 * 60,
    val warmNightTintEnabled: Boolean = false,
    val celestialBackdropEnabled: Boolean = true,
    val use24HourClock: Boolean = false,
    val ongoingCountdownEnabled: Boolean = false,
    val animationSetting: com.example.core.design.AnimationSetting = com.example.core.design.AnimationSetting.FOLLOW_SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val accentPreset: com.example.core.design.AccentPreset = com.example.core.design.AccentPreset.GOLD,
    val highContrastGlass: Boolean = false,
    val textScalePreset: com.example.core.design.TextScalePreset = com.example.core.design.TextScalePreset.STANDARD,
    val hapticsEnabled: Boolean = true,
    val setupChecklistDismissed: Boolean = false,
    val skyPhaseBackdropEnabled: Boolean = true,
    val glassDepthPreset: com.example.core.design.GlassDepthPreset = com.example.core.design.GlassDepthPreset.BALANCED,
    val geometricAccentsEnabled: Boolean = true,
    val compactPrayerRows: Boolean = false,
    val todayToolsExpanded: Boolean = false,

    val fastingModeEnabled: Boolean = false,
    val fastingDates: Set<String> = emptySet(),
    val jumuahCheckedDate: String = "",
    val jumuahCheckedIds: Set<String> = emptySet(),
    val adhkarProgressDate: String = "",
    val adhkarCounts: Map<String, Int> = emptyMap(),
    val studiedAsmaNumbers: Set<Int> = emptySet(),

    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhraseIndex: Int = 0,
    val tasbihRounds: Int = 0,
    val tasbihHapticMode: TasbihHapticMode = TasbihHapticMode.EVERY_TAP,
    val customTasbihPresets: List<CustomTasbihPreset> = emptyList(),
    val selectedTasbihPresetId: String = "",
    val volumeKeyTasbihEnabled: Boolean = false,
    val tasbihDailyHistory: Map<String, Int> = emptyMap(),
    val tasbihLifetimeCount: Int = 0,

    val bookmarkedRukuKeys: Set<String> = emptySet(),
    val rukuNotes: Map<String, String> = emptyMap(),

    val calculation: CalculationSettings = CalculationSettings(),
    val hijriAdjustmentDays: Int = 0,
    val hijriSunsetBoundary: Boolean = false,
    val hijriSource: String = HijriSettings.SOURCE_UMM_AL_QURA,

    val locationMode: LocationMode = LocationMode.MANUAL,
    val manualMosqueId: String? = null,
    val manualPlaceId: String? = null,
    val temporaryMosqueId: String? = null,
    val temporaryExpiresAtMillis: Long? = null,
    val temporaryPreviousMode: LocationMode = LocationMode.MANUAL,
    val automaticLocationEnabled: Boolean = false,
    val lastAutoMosqueId: String? = null,
    val lastAutoPlaceId: String? = null,
    val lastSelectionReason: String = "",
    val maximumNearestDistanceMeters: Double = 20_000.0,
    val accuracyThresholdMeters: Float = 100f,
    val maxFixAgeSeconds: Long = 120L,
    val dwellSeconds: Long = 120L,
    val boundaryMarginMeters: Double = 50.0,
    val lastLocation: LastLocation? = null,
    val lastDecision: LastSelectionDecision? = null,

    val remindersEnabled: Boolean = false,
    val reminderSoundMode: ReminderSoundMode = ReminderSoundMode.SYSTEM,
    val customAdhanUri: String? = null,
    val spokenAnnouncementEnabled: Boolean = false,
    val fridayRemindersEnabled: Boolean = true,
    val fridayModeHighlightEnabled: Boolean = true,
    val tahajjudReminderEnabled: Boolean = false,
    val tahajjudMinutesBeforeFajr: Int = 0,
    val morningAdhkarReminderEnabled: Boolean = false,
    val morningAdhkarMinutesAfterFajr: Int = 20,
    val eveningAdhkarReminderEnabled: Boolean = false,
    val eveningAdhkarMinutesAfterAsr: Int = 15,
    val fastingRemindersEnabled: Boolean = false,
    val suhoorMinutesBeforeFajr: Int = 30,
    val lastSuccessfulRebuildMillis: Long? = null,
    val lastRebuildReason: String = "",
    val lastRebuildSucceeded: Boolean = true,
    val remindersNeedRepair: Boolean = false,

    val prayerSilenceEnabled: Boolean = false,
    val prayerSilenceMinutes: Int = 10,
    val previousDndFilter: Int? = null,
    val dndSilencedAtMillis: Long? = null,
    val dndRestoreAtMillis: Long? = null,

    val quran: QuranSettings = QuranSettings(),
    val qadaEnabled: Boolean = false,
    val pinnedMoreRoutes: Set<String> = DEFAULT_PINNED_MORE_ROUTES,

    val zakatNisabStandard: String = "GOLD",
    val zakatGoldPricePerGram: String = "",
    val zakatSilverPricePerGram: String = "",
    val fidyahMealCost: String = "",
    val zakatCurrencyCode: String = "",

    val widgetShowIqamah: Boolean = true,
    val widgetShowHijri: Boolean = true,

    val autoBackupEnabled: Boolean = true,
    val autoBackupIntervalDays: Int = 3,
    val lastAutoBackupMillis: Long? = null,

    val personalDuas: List<PersonalDuaEntry> = emptyList(),
    val quickSettingsTileAction: QuickSettingsTileAction = QuickSettingsTileAction.TOGGLE_SILENCE,
    val colorBlindSafeMarkers: Boolean = true,

    val snoozeMinutes: Int = 10,
    val homePlaceId: String? = null,
    val qasrThresholdKm: Double = 77.7,
    val manualTravelMode: Boolean = false,
    val lastCloudSyncMillis: Long? = null,
    val settingsUpdatedAtMillis: Long = 0L,
    val rukuBookmarkUpdatedAtMillis: Map<String, Long> = emptyMap(),
    val deletedDuaTombstones: Map<String, Long> = emptyMap(),
    val deletedBookmarkTombstones: Map<String, Long> = emptyMap(),
    val lastTestAlarmStatus: String = "",
    val lastTestAlarmAtMillis: Long? = null,
    val appLockEnabled: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val redactNotificationDetails: Boolean = false,
    val lastAutoBackupError: String = "",
    val ramadanTaraweehDates: Set<String> = emptySet(),
    val ramadanTaraweehRakaat: Int = 8,
    val ramadanLastTenDeeds: Map<String, Set<String>> = emptyMap(),
    val devotionalRoutines: List<DevotionalRoutine> = emptyList(),
    val routineCompletedSteps: Map<String, Set<String>> = emptyMap()
) {
    val temporaryActiveAt: (Instant) -> Boolean = { now ->
        temporaryMosqueId != null && temporaryExpiresAtMillis != null && temporaryExpiresAtMillis > now.toEpochMilli()
    }

    companion object {
        val DEFAULT_PINNED_MORE_ROUTES = setOf(
            "detail/adhkar",
            "detail/tasbih",
            "detail/history"
        )
    }
}

fun LocalTime.plusMinutesSafe(minutes: Int): LocalTime = this.plusMinutes(minutes.toLong())

fun LocalDate.weekdayIso(): Int = dayOfWeek.value

fun DayOfWeek.isoNumber(): Int = value

fun Instant.localDateIn(zone: ZoneId): LocalDate = atZone(zone).toLocalDate()
