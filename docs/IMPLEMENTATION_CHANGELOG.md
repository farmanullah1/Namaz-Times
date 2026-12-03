# Namaz Times — Implementation Changelog (Phases 0–12)

## Phase 0 — Repository Audit & Baseline
- Verified debug build and full JVM + Robolectric baseline test suite (`136` tests) and initial Firestore rules emulator tests (`4/4`).
- Created `docs/IMPROVEMENT_AUDIT.md` cataloguing 12 verified issues (`AUD-01` through `AUD-12`).

## Phase 1 — Cloud Deletion Tombstones, Dirty Checking & Room Schema v4
- Added `SyncTombstoneEntity`, `TombstoneDao`, `MIGRATION_3_4`, and exported Room schema snapshots to `app/schemas/.../4.json` (`exportSchema = true`).
- Implemented deterministic tombstone conflict resolution and batch delete propagation in `CloudSyncEngine`, `CloudSyncMosqueReconcilers`, and `CloudSyncJournalReconcilers`.
- Fixed `reminderPrefs` dirty check to include `preAdhanMinutes` and `preIqamahMinutes`, updated `togglePersonalDuaFavorite` timestamp mutation, and flagged cross-device `CUSTOM_AUDIO` replacement needs in `CloudSyncCard`.
- Expanded `firestore.rules` and `firestore.test.js` (`5/5` emulator tests).

## Phase 2 — Alarm Horizon, Boot Recovery, DND Safety & Location Confidence
- Added `ScheduleMaintenanceJobService` (`JOB_ID = 7101`) using persisted 12h `JobScheduler` maintenance to replenish the 3-day horizon even without app opens.
- Enhanced `BootReceiver` and `PrayerSilenceManager` (`recoverPendingSilenceAfterBoot`, manual DND override preservation, `SecurityException` guards).
- Updated `ReliabilityScreen` with real horizon timestamps, boot/maintenance diagnostics, test alarm telemetry (`lastTestAlarmStatus`), and truthful error indicators.

## Phase 3 — Atomic Auto-Backup, Restore Rollback & Privacy Controls
- Added `AutoBackupJobService` (`JOB_ID = 7102`), `.tmp` staging + `preview()` integrity check before snapshot rotation, and durable `files/safety_backups` snapshots with compensating Room/DataStore rollback in `BackupRepository`.
- Added `AppLockManager` (Biometric / Device Credential prompt with lock-removal safety), `FLAG_SECURE` screen-privacy mode in `MainActivity`, notification detail redaction (`redactNotificationDetails`), and separate **Delete local data** vs **Delete cloud data** flows in `PrivacySettingsScreen`.

## Phase 4 — Tab-Scoped State, Lifecycle-Aware Ticker & Modular Splits
- Introduced tab/screen state slices (`NavGateState`, `TodayTabState`, `QiblaTabState`, `QuranTabState`, `PlacesTabState`, `HistoryTabState`, `ZakatTabState`, `MoreTabState`) in `AppTabUiStates.kt` and wired them into `AppNavHost.kt`.
- Extracted `AppClockTickerCoordinator` keyed to `ProcessLifecycleOwner` foreground visibility so the 1s ticker stops when backgrounded.
- Split oversized data/UI files (`SettingsRepository`, `GlassComponents`, `BackupRepository`, `Components`, `WidgetUpdateCoordinator`, `FirestoreSyncModels`, `MosqueEditorCards`, etc.) so every production `.kt` file is strictly `< 500` lines.

## Phase 5 — Frosted Glass Design System Refinement
- Added centralized `semanticBadgeColors`, hairline glass rim strokes, and high-contrast readability improvements across `AppColors`, `AppTheme`, `GlassComponents`, `GlassControls`, and `GlassFeedback`.
- Updated `TodayScreen`, `TodayNextPrayerHero`, `TodayHeroAndTimelineCards`, `PlacesScreen`, `HistoryScreen`, and `QuranScreen` visual hierarchy and navigation helpers.

## Phase 6 — Onboarding, Universal Search, Localization (EN/AR/UR) & Accessibility
- Added offline city method preview (Fajr/Maghrib) during onboarding and city selection (`OnboardingPreferencesSteps.kt`).
- Implemented `UniversalSearchEngine` + `UniversalSearchScreen` (`DetailRoutes.SEARCH`) indexing settings, mosques, places, 114 Quran Surahs/Juz/bookmarks, Devotional tools, Adhkar, and 99 Names strictly locally.
- Extracted 75 core UI strings across `res/values/`, `res/values-ar/`, and `res/values-ur/`, added `LiveRegionMode.Polite` on `ErrorBanner`, semantic `heading()` roles, and RTL verification.

## Phases 7 & 8 — Ramadan Companion, 30-Day PDF Export, Offline Mosque QR Sharing & Devotional Routines
- Built `RamadanDashboardScreen` (`DetailRoutes.RAMADAN`) and `RamadanSunnahHelper` with live Suhoor/Iftar countdowns, Taraweeh rakaat targets/nights log, and Last 10 Nights (21–30 ★) devotion checklist.
- Built `MonthlyTimetablePdfExporter` (pure Kotlin pagination/formatting + Android `PdfDocument` A4 export preserving missing slots as `—`) wired into `TodayScreen`, `TodayDialogs`, and `TodaySunnahAndShareCards`.
- Built zero-dependency ISO-18004 `QrMatrixEncoder` + `MosqueQrShareDialog` / `MosqueJsonPasteImportDialog` wired into `MosqueListScreen` and `MosqueEditorScreen`.
- Built `DevotionalRoutinesScreen` (`DetailRoutes.ROUTINES`) with optional starter pack templates, custom multi-step routine creation, and per-day completion tracking in `AppSettings`.

## Phase 9 — Final Cleanup, Docs & Verification
- Removed redundant null-check compiler warnings in `CloudSyncEngine.kt`.
- Verified `< 500`-line compliance across all production `.kt` files.
- Updated `agent.md` and `docs/` (`IMPROVEMENT_AUDIT.md`, `DATA_SYNC_POLICY.md`, `PRAYER_TIME_BEHAVIOUR.md`, `IMPLEMENTATION_CHANGELOG.md`, `TESTING_MATRIX.md`).

## Phase 10 — Scoped Detail States, Mosque Cloning, Localization (EN/AR/UR) & Polish
- Extracted `@Immutable` `PrayerSettingsSliceKey`, `SystemDetailSliceKey`, `DevotionalDetailSliceKey`, and `SearchOnboardingSliceKey` (`AppDetailUiStates.kt`, `AppViewModel.kt`) and rewired all 15 secondary detail routes in `AppNavHost.kt` off the monolithic `uiState` clock stream while keeping `RamadanDashboardScreen` subscribed to `clockTick`.
- Added transactional `MosqueRepository.duplicateMosque` (copying profile as `"(Copy)"`, fresh UUID schedules, blank-preserving entries, and reminder preferences) exposed via `AppPlacesAndSettingsCoordinator`, `AppViewModelRoutines`, and `MosqueListScreen`.
- Added `QuranScrollHelper` (`COMPACT_HEADER_COUNT = 5`, `TABLET_HEADER_COUNT = 2` fixing off-by-one tablet jumps, plus pure `computeVisibleSurahs`) so `QuranScreen.kt` stays under 500 lines and scrolls cleanly post-recomposition.
- Added optional Zakat currency code persistence/formatting (`AppSettings.zakatCurrencyCode`, preset chips & field in `ZakatFormCards.kt`, formatted amounts & `"Use latest snapshot standard"` shortcut in `ZakatSnapshotSection.kt`).
- Expanded synchronized EN/AR/UR string resources to `122` matching keys (`values`, `values-ar`, `values-ur`) and wired `stringResource` headers/labels across 13+ screen and card files (`Qibla`, `Quran`, `More`, `History`, `Mosques`, `Zakat`, `Calculation/Hijri`, `Location/About`, `Notifications`, `Reliability`, `Appearance`, `Backup`, `Privacy`).
- Removed unused `androidx-core` alias from `gradle/libs.versions.toml` and added `Phase10LocalizationPolishTest.kt`.

## Phase 11 — Timetable Diff Preview, Devotional Routine Reminders & Dialog Localization
- Added `MosqueScheduleDiffCalculator` (`prayer/MosqueScheduleDiff.kt`) and `MosqueDiffPreviewCard` (`ui/screens/MosqueDiffPreviewCard.kt`) to compute and display transparent slot-by-slot `added`, `changed`, and `cleared` (`Not entered`) diffs inside both `MosqueCsvImportDialog` and unsaved timetable drafts in `MosqueEditorScreen`.
- Added optional prayer-window alarm anchors (`RoutineReminderAnchor` + `reminderOffsetMinutes`) to `DevotionalRoutine`, backward-compatible serialization in `SettingsJsonCodec`/`SettingsJsonParser`, and scheduled local delivery via `RoutineReminderOccurrenceBuilder`, `ScheduleRebuildCoordinator`, `PrayerNotificationFactory` (`DEVOTIONAL_ROUTINE` respecting redaction and deep-linking to `DetailRoutes.ROUTINES`), and `PrayerNotificationDispatcher`.
- Updated `DevotionalRoutinesScreen` with routine alarm badges, 48dp bell icon triggers, and create/edit reminder window pickers, backed by alarm rebuilds in `AppPreferencesCoordinator`.
- Expanded synchronized EN/AR/UR string resources to `144` matching keys covering diff preview and devotional routine dialogs, verified with `Phase11DiffAndRoutineRemindersTest.kt`.

## Phase 12 — Dated Overrides Manager & Mosque/Backup/Notification Localization
- Added `MosqueOverridesCard` (`ui/screens/MosqueOverridesCard.kt`) inside `MosqueEditorScreen` (compact and tablet layouts) to display all saved `ManualOverride` entries chronologically with `"Past"` status badges, missing-slot honesty (`Not entered`), per-row `48dp` delete triggers (creating sync tombstones + revision bumps via `saveManualOverride`), and `"Clear past"` batch cleanup (`AppPlacesAndSettingsCoordinator.clearPastManualOverrides`, `AppViewModelRoutines.kt`).
- Distinguished add/update vs. removal toast feedback inside `AppPlacesAndSettingsCoordinator.saveManualOverride`.
- Expanded synchronized EN/AR/UR string resources to `170` matching keys (`values`, `values-ar`, `values-ur`) and localized `MosqueOverridesCard`, `MosqueScheduleDialogs`, `MosqueEditorInlineDialogs`, `BackupScreen`, and `NotificationSettingsCards`, verified with `Phase12OverridesAndLocalizationTest.kt`.

## Phase 13 — Dated Override Calendar Picker & Core Form Localization
- Extracted `MosqueManualOverrideCard` into `ui/screens/MosqueOverridesCard.kt` (keeping `MosqueEditorCards.kt` compact) and added quick `Today` / `Tomorrow` date chips, a Material 3 `DatePickerDialog` (`Pick date`, UTC-safe `LocalDate` conversion), automatic existing-override prefill (`Saved override loaded`), and one-tap row selection from `MosqueOverridesCard` into the editor (`MosqueEditorScreen.kt`).
- Expanded synchronized EN/AR/UR string resources by `35` keys (`205` matching keys total across `values`, `values-ar`, and `values-ur`) and localized `MosqueOverridesCard`, `MosqueEditorCards`, `MosqueEditorScreen`, `CalculationHijriSettingsScreens`, `SettingsScreens`, and `PrivacySettingsScreen`, verified with `Phase13OverridePickerAndLocalizationTest.kt`.

