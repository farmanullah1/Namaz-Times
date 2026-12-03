# agent.md — Namaz Times Codebase Reference

## 1. Project Overview

- **App Name:** Namaz Times (`app_name` in `app/src/main/res/values/strings.xml`, `rootProject.name` in `settings.gradle.kts`, and `name` in `metadata.json`)
- **Package / App ID:** `applicationId = "com.aistudio.noorsalah.aznkh"`, Kotlin/Android `namespace = "com.example"` (`app/build.gradle.kts`)
- **One-Line Description:** Local-first native Android prayer companion in Kotlin and Jetpack Compose prioritizing authoritative user-entered mosque Adhan/Iqamah timetables with honest calculated fallback, Qibla compass, Hijri calendar, devotional tools, Ramadan/PDF/QR utilities, encrypted local backups, and optional Google-signed Firestore sync.
- **Long Description:** Namaz Times enforces a strict **time honesty** contract: mosque-entered timetables and date-specific manual overrides always take precedence over astronomical calculations, and unentered Adhan or Iqamah fields remain `null` and display explicitly as `Not entered` (or `—` in 30-day PDF/CSV exports) rather than silently fabricating times. Prayer logs, Qada makeup counts, Quran Ruku sessions, Ramadan fasts, Taraweeh nights, Last-10 deeds, Devotional Routines, Zakat wealth snapshots, personal du'as, and Tasbih counters initialize at zero and persist only explicit user actions. All core features work 100% offline using Room and DataStore; optional Google Sign-In (Credential Manager + Firebase Auth) enables user-scoped bidirectional Firestore sync with deletion tombstones.
- **Problem It Solves & Target Users:** Built for practicing Muslims (with Karachi, ISNA, MWL, Umm al-Qura, and broader Sunni presets) who rely on local mosque congregation schedules rather than generic calculations alone, combined with Qibla, Quran Ruku backlog tracking, Adhkar, Tasbih, 99 Names, Ramadan companion, Zakat calculation, and zero ads/telemetry.
- **Current Stage:** Feature-complete **pre-release / advanced MVP**. Compiles cleanly on debug with all source files under 500 lines, verified by an automated JVM + Robolectric + Compose UI test suite and Firestore Emulator rules tests. Physical-device hardware/Play Services checks remain dependent on a real Android device or interactive emulator.

### Top-Level Repository Layout

```text
.
├── .env.example                                  # Optional BuildConfig secret template (unused; zero AI/LLM calls)
├── .gitignore                                    # Standard Android/Gradle ignores
├── NAMAZ_TIMES_MASTER_IMPROVEMENT_PROMPT.md      # Staged improvement roadmap prompt artifact (not compiled)
├── Namaz_Times_Google_AI_Studio_Master_Prompt.md # Legacy initial prompt artifact (not compiled)
├── agent.md                                      # This codebase architecture & maintenance guide
├── app/                                          # Single Android application module (:app)
│   ├── build.gradle.kts                          # Module Gradle config, signingConfigs, Compose/KSP/Room/Firebase deps
│   ├── google-services.json                      # Firebase client config for com.aistudio.noorsalah.aznkh
│   ├── proguard-rules.pro                        # R8 keep rules for Room, Adhan2, Biometric, Receivers, Firestore
│   ├── schemas/com.example.data.local.NamazDatabase/4.json # Exported Room v4 schema snapshot
│   └── src/
│       ├── main/AndroidManifest.xml              # Permissions, receivers, JobServices, 6 widgets, QS tile, FileProvider
│       ├── main/java/com/example/                # Kotlin source organized by feature/layer (all files < 500 lines)
│       ├── main/res/                             # Drawables, adaptive icons, TTF fonts, EN/AR/UR strings, widget XMLs
│       └── test/java/com/example/                # JUnit4 + Robolectric 4.16.1 + Compose UI test suite
├── build.gradle.kts                              # Top-level plugin declarations (AGP, Kotlin Compose, KSP, Google Services)
├── debug.keystore.base64                         # Base64 debug signing keystore
├── docs/                                         # Architecture, audit, sync policy, backup format, behavior, test docs
├── firebase-blueprint.json                       # Schema blueprint for Firestore collections
├── firebase.json                                 # Named Firestore database ID, rules file, emulator port (8085)
├── firestore.rules                               # Zero-trust owner-only Firestore security rules + whitelists + tombstones
├── firestore.test.js                             # Node test suite (@firebase/rules-unit-testing) for firestore.rules
├── gradle/libs.versions.toml                     # Gradle Version Catalog (contains active + unused optional entries)
├── gradle.properties                             # JVM args (-Xmx4g), build caching & Kotlin style settings
├── metadata.json                                 # AI Studio platform metadata (name, description)
├── minimalist-electric-cyan-portfolio-design.md  # Pre-existing unrelated root doc artifact
└── settings.gradle.kts                           # Repositories & rootProject.name = "Namaz Times"
```

---

## 2. Tech Stack

| Layer | Technology | Exact Version / Source | Notes |
|---|---|---|---|
| **Language** | Kotlin | `2.2.10` (`gradle/libs.versions.toml`) | Pure Kotlin source; Java 11 bytecode target |
| **UI Framework** | Jetpack Compose + Material 3 + `material3-window-size-class` | Compose BOM `2024.09.00`, Activity Compose `1.10.1` | Edge-to-edge UI, custom Frosted Glass system (`AppTheme`, `GlassComponents.kt`, `GlassControls.kt`) |
| **Icons & Fonts** | Material Icons Core & Extended + Local TTF Fonts | BOM `2024.09.00` + `res/font/*.ttf` | `Plus Jakarta Sans`, `Amiri`, `JetBrains Mono` (`tnum`) |
| **Navigation** | Navigation Compose (`NavHost`) | `navigationCompose = "2.8.9"` | 5 main tabs (`AppDestination`) + 20 detail routes (`DetailRoutes`) |
| **State & Lifecycle** | `AndroidViewModel`, `StateFlow`, `collectAsStateWithLifecycle` | Lifecycle `2.8.7`, Coroutines `1.10.2` | `AppViewModel` + scoped tab/detail flows (`AppTabUiStates.kt`, `AppDetailUiStates.kt`) + coordinators |
| **Dependency Injection** | Manual Constructor Injection (`AppGraph`) | `com.example.AppGraph` | Instantiated once in `NamazTimesApplication.onCreate()` |
| **Local Database** | Room (Runtime + KTX + KSP Compiler) | `roomRuntime = "2.7.0"`, KSP `2.3.5` | DB `namaz_times.db`, **schema v4**, **14 tables**, **6 DAOs**, `exportSchema = true`, explicit migrations `1->2->3->4` |
| **Preferences Store** | Jetpack DataStore Preferences | `datastorePreferences = "1.1.7"` | Store `namaz_settings`, JSON-serialized `AppSettings` (`SettingsJsonCodec` / `SettingsJsonParser`) |
| **Prayer Calculation** | Batoulapps Adhan2 | `com.batoulapps.adhan:adhan2:0.0.6` | Astronomical fallback calculations & Shafi/Hanafi Asr shadow factors |
| **Hijri Calendar** | `java.time.chrono.HijrahDate` | JDK `java.time` (API 26+) | Umm al-Qura tabular calendar + Maghrib boundary + ±2 day offset |
| **Qibla & Astronomy** | Android `SensorManager` + `GeomagneticField` + Custom Meeus Engine | Android SDK + `CelestialBearingCalculator.kt` | Rotation-vector + accel/mag fallback + real Sun/Moon azimuths |
| **Location & Geofences** | Google Play Services Location | `play-services-location = "21.3.0"` | `FusedLocationProviderClient` + `GeofencingClient` |
| **Encryption & App Lock** | `javax.crypto` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) + `androidx.biometric` | Android Crypto + `biometric = "1.1.0"` | 120,000 PBKDF2 iterations, 256-bit AES key, random salt/IV + Biometric/Device-Credential app lock |
| **PDF & QR Sharing** | Android `PdfDocument` + Pure Kotlin `QrMatrixEncoder` | Android SDK (`android.graphics.pdf.PdfDocument`) + `QrMatrixEncoder.kt` | Offline A4 30-day timetable PDF & ISO-18004 Byte-mode ECC-L QR codes (v1..v24) |
| **Auth & Cloud Backend** | Jetpack Credential Manager + Google ID + Firebase Auth & Firestore | Credentials `1.5.0`, GoogleID `1.1.1`, Firebase BOM `34.17.0` | Optional Google Sign-In (`GetSignInWithGoogleOption`) + named Firestore DB with tombstones |
| **Build & Toolchain** | Android Gradle Plugin (AGP) + Gradle | AGP `9.1.1`, Google Services `4.5.0`, `compileSdk 36.1`, `minSdk 26`, `targetSdk 36` | `nonTransitiveRClass=true`, `configuration-cache=true`, `caching=true` |
| **Testing & Rules Verification** | JUnit4 + Robolectric + Compose UI Test + Firebase Emulator Node Tests | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2` | JVM unit/Compose tests + `@firebase/rules-unit-testing` in `firestore.test.js` |

> **Version Catalog Hygiene:** `gradle/libs.versions.toml` retains only active app/test dependencies matching `app/build.gradle.kts`.

---

## 3. Architecture

### Module & Dependency Structure

Namaz Times is a **single-module** (`:app`), **single-activity** (`MainActivity`), local-first **MVVM + Coordinator** architecture wired through a manual dependency graph (`AppGraph`) with strict separation between authoritative entered mosque schedules, astronomical fallback calculation, local persistence, Android system schedulers, and optional cloud sync.

```text
+-------------------------------------------------------------------------+
|                           Android System Triggers                        |
| BootReceiver | PrayerAlarmReceiver | NotificationActionReceiver | QS Tile|
| SilenceRestoreReceiver | GeofenceBroadcastReceiver | 6 Widget Providers  |
| ScheduleMaintenanceJobService (7101) | AutoBackupJobService (7102)       |
+------------------------------+------------------------------------------+
                               | reads / triggers
                               v
+-------------------------------------------------------------------------+
|                       NamazTimesApplication / AppGraph                   |
|   AppViewModel (tab-scoped flows + themeShellState + shellState + tick)  |
|   +-- AppRefreshLoader                  +-- AppPrayerQuranCoordinator    |
|   +-- AppPlacesAndSettingsCoordinator   +-- AppPreferencesCoordinator    |
|   +-- AppBackupCloudCoordinator         +-- AppClockTickerCoordinator    |
|   +-- AppViewModelRoutines (Ramadan, Devotional Routines, PDF Export)    |
+------+-------------------------------+-------------------------+--------+
       | observes / mutates            | schedules               | syncs (optional)
       v                               v                         v
+--------------------+    +-------------------------+    +--------------------+
|   Data Layer       |    |   Domain & Engines      |    |   Optional Cloud   |
| - SettingsRepo     |    | - PrayerScheduleService |    | - GoogleAuthRepo   |
|   (Codec + Parser) |    | - AdhanPrayerCalculator |    |   (CredentialMgr + |
| - MosqueRepo (Room)|    | - MosqueScheduleResolver|    |    Firebase Auth)  |
| - PrayerHistoryRepo|    | - QiblaCalculator       |    | - FirestoreSyncRepo|
| - QuranRepository  |    | - HijriDateProvider     |    | - CloudSyncEngine  |
| - ZakatRepository  |    | - QasrAdvisor           |    |   (13 user paths   |
| - BackupRepository |    | - ZakatCalculator       |    |    + tombstones)   |
| - AutoBackupManager|    | - UniversalSearchEngine |    +--------------------+
| - AppLockManager   |    | - RamadanSunnahHelper   |
+--------------------+    | - MonthlyTimetablePdfEx |
                          | - QrMatrixEncoder       |
                          +-------------------------+
```

### Layer Responsibilities

1. **Application Entry & Manual DI (`com.example`):**
   - `NamazTimesApplication.kt`: Initializes notification channels (`NotificationChannels.ensureChannels(this)`) and the singleton `AppGraph`.
   - `AppGraph.kt`: Wires Room database (`NamazDatabase`), DataStore (`SettingsRepository`), repositories, calculation services, alarm/notification dispatchers, geofence/location managers, `AppLockManager`, `AutoBackupScheduler`, and optional Firebase Auth/Firestore sync.
   - `MainActivity.kt`: Configures `enableEdgeToEdge()`, applies `FLAG_SECURE` when `flagSecureEnabled`, enforces biometric/device-credential lock on cold start & foreground resume (`AppLockManager`), routes deep-link `EXTRA_DESTINATION` actions (`today`, `qibla`, `quran`, `adhkar`, `zakat`, `ramadan`, `routines`), forwards volume keys to `TasbihVolumeKeyDispatcher`, and mounts `AppShell`.

2. **Presentation, Tab/Detail Scoping & Coordinators (`com.example.ui` & `com.example.navigation`):**
   - `AppViewModel.kt` + `AppTabUiStates.kt` + `AppDetailUiStates.kt` + `AppViewModelRoutines.kt`: Expose `navGateState`, `themeShellState`, `shellState`, 7 tab slices (`todayTabState`, `qiblaTabState`, `quranTabState`, `placesTabState`, `historyTabState`, `zakatTabState`, `moreTabState`), 4 secondary detail slices (`prayerSettingsDetailState`, `systemDetailState`, `devotionalDetailState`, `searchOnboardingState`), and lifecycle-gated `clockTick`. Coordinators live in sibling files (`AppRefreshLoader`, `AppPrayerQuranCoordinator`, `AppPlacesAndSettingsCoordinator`, `AppPreferencesCoordinator`, `AppBackupCloudCoordinator`, `AppClockTickerCoordinator`) keeping every file `< 500` lines.
   - `AppShell.kt` & `AppNavHost.kt` & `AppNavTransitions.kt`: Provide adaptive `GlassBottomBar` (`Compact`) / `GlassNavigationRail` (`Medium`/`Expanded`), per-tab state collection near each route composable, `detailComposable` transitions gated by `LocalMotion`, global Undo snackbars, and first-launch routing to `DetailRoutes.ONBOARDING`.

3. **Domain Engines (`com.example.domain.model`, `com.example.prayer`, `com.example.qibla`, `com.example.hijri`, `com.example.location`):**
   - `PrayerScheduleService`, `MosqueScheduleResolver`, `AdhanPrayerCalculator`, `PrayerOccurrenceFactory`: Resolve timetables by `DATE_OVERRIDE` / `ManualOverride` > `DATE_RANGE` > `WEEKLY` > `FIXED` mosque schedules (`MOSQUE_TIMETABLE` / `MANUAL_OVERRIDE`) ahead of `CALCULATED` / `TRAVEL_CALCULATED`, preserving blank Iqamah/Adhan as `Not entered`.
   - `ScheduleRebuildCoordinator`, `PrayerAlarmScheduler`, `ScheduleMaintenanceJobService`, `BootReceiver`: Maintain a 3-day future alarm horizon under a `Mutex`, replenished by a persisted 12h `JobScheduler` maintenance job (`JOB_ID = 7101`) and system boot/time/timezone/permission receivers.
   - `UniversalSearchEngine`, `RamadanSunnahHelper`, `QrMatrixEncoder`, `MonthlyTimetablePdfExporter`: Pure-Kotlin offline search, Suhoor/Iftar countdown summarization, ISO-18004 QR matrix generation, and A4 PDF document rendering.

4. **Data, Privacy & Optional Cloud Layer (`com.example.data.*`, `com.example.privacy.*`, `com.example.backup.*`):**
   - **Room (`NamazDatabase.kt`, Schema v4):** 14 `@Entity` tables across 6 DAOs (`MosqueDao`, `PlaceDao`, `PrayerDao`, `QuranDao`, `ZakatDao`, `TombstoneDao`), with `exportSchema = true` (`app/schemas/.../4.json`) and explicit migrations (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`).
   - **DataStore (`SettingsRepository.kt`, `SettingsJsonCodec.kt`, `SettingsJsonParser.kt`, `SettingsMutations.kt`):** Atomic JSON-serialized `AppSettings` under `app_settings_v1` in `namaz_settings`.
   - **Backups (`BackupRepository.kt`, `BackupJsonCodec.kt`, `BackupCrypto.kt`, `AutoBackupManager.kt`, `AutoBackupJobService.kt`):** Plain JSON (`SCHEMA_VERSION = 1`) and PBKDF2+AES-256-GCM encrypted `.namaz.enc.json` backups, transactional import with pre-Replace safety snapshot (`files/safety_backups`) & compensating rollback, and 3-slot atomic rolling auto-backups (`files/auto_backups`, scheduled via `JobScheduler` `JOB_ID = 7102`).
   - **Cloud Sync (`GoogleAuthRepository.kt`, `FirestoreSyncRepository.kt`, `CloudSyncEngine.kt`, `CloudSyncMosqueReconcilers.kt`, `CloudSyncJournalReconcilers.kt`, `FirestoreSyncEntityMappers.kt`):** Optional Google Sign-In + LWW bidirectional sync across 13 `/users/{uid}/...` collections including `tombstones`.

---

## 4. Features (Current)

| Feature | Category | Status |
|---|---|---|
| Daily Prayer Schedule, Hero Countdown & Sunnah/Fasting/Jumu'ah Cards | Core Salah | ✅ Working |
| Authoritative Mosque Timetables, Overrides, CSV Import & QR/JSON Share | Mosques | ✅ Working |
| Monthly 30-Day Printable A4 PDF, CSV & `.ics` Timetable Exports | Planning / Exports | ✅ Working |
| Saved Places, Offline City Method Preview & Geofence Auto-Switching | Location | ⚠️ Hardware-dependent (`Play Services` untested on live GPS) |
| Qasr Travel Advisory | Fiqh / Travel | ✅ Working |
| Prayer History, Streaks, Heatmap & Qada Makeup Ledger | Worship Logs | ✅ Working |
| Alarms, Pre-Prayer Offsets, Snooze, Ongoing Countdown, Auto-DND & TTS | Notifications | ⚠️ Hardware-dependent (JVM verified; live OEM alarm/TTS unverified) |
| Qibla Compass with Declination & Sun/Moon Sky Guide | Qibla | ⚠️ Hardware-dependent (math verified; live magnetometer unverified) |
| Quran Ruku Ledger, 114-Surah Tracker, Juz/Note Filters, Bookmarks & Khatam | Quran | ✅ Working |
| Daily Adhkar, Personal Du'a Journal, Tasbih, 99 Names & Devotional Routines | Devotional | ✅ Working |
| Ramadan Dashboard (Suhoor/Iftar Countdown, Taraweeh & Last 10 Nights) | Ramadan | ✅ Working |
| Annual Zakat & Fidyah Calculator with Wealth Snapshot History | Charity | ✅ Working |
| Hijri Calendar Grid (±2 Day Offset, Sunset Boundary) & Fasting Tracker | Calendar | ✅ Working |
| Universal Local Search (Settings, Mosques, Places, Quran, Devotion, Cities) | Navigation / Search | ✅ Working |
| Plain & AES-256-GCM Backups, Periodic Auto-Backup & Local Privacy Controls | Backup / Security | ✅ Working |
| Optional Google-Signed Firestore Cloud Sync with Deletion Tombstones | Cloud Sync | ⚠️ Hardware-dependent (Emulator/Engine verified; live UI Sign-In unverified) |
| 6 Home Screen Widgets, Quick Settings Tile & App Shortcuts | System Surfaces | ⚠️ Hardware-dependent (builders tested; live launcher pinning unverified) |
| 9-Step Onboarding Wizard, Adaptive Glass Theme Studio & EN/AR/UR UI Strings | UX / Localization | ⚠️ Partial Localization (205 core, dialog & form strings in EN/AR/UR; secondary helper paragraphs still English) |

### 4.1 Daily Prayer Schedule, Countdown & Today Companion Cards
- **User-Facing Behavior:** View next prayer, live 1-second foreground countdown (`TodayNextPrayerHero`), elapsed bar, Arabic/English prayer name, Adhan and Iqamah (`Not entered` when blank), source pill (`Mosque timetable`, `Manual override`, `Calculated`, `Calculated — Travel mode`), Jumu'ah card + checklist, Sunrise card, optional Suhoor/Iftar card, and 1-tap `Prayed` toggle with context/notes + Undo snackbar.
- **Files:** `ui/screens/TodayScreen.kt`, `ui/screens/TodayScreenColumns.kt`, `ui/today/{TodayNextPrayerHero,PrayerRow,TodayHeroAndTimelineCards,TodayCompanionCards,TodayQasrCard,TodaySunnahAndShareCards}.kt`, `ui/screens/TodayModals.kt`, `ui/screens/TodayDialogs.kt`, `prayer/{PrayerScheduleService,AdhanPrayerCalculator}.kt`.
- **Data / APIs:** `ClockTick` (`ProcessLifecycleOwner` foreground-gated), `TodayTabState`, Room, Batoulapps `adhan2`.
- **Status:** ✅ Working

### 4.2 Authoritative Mosque Timetables, Cloning, Overrides & Offline QR/JSON Sharing
- **User-Facing Behavior:** Manage and clone mosque profiles (`MosqueListScreen`, `MosqueEditorScreen`, transactional `MosqueRepository.duplicateMosque`), author `FIXED`, `WEEKLY`, `DATE_RANGE`, and `DATE_OVERRIDE` schedules, manage date-specific `ManualOverride` entries with quick `Today`/`Tomorrow` chips, Material `DatePickerDialog` date picking, existing-override prefill, and past-override cleanup (`MosqueOverridesCard`), configure Friday Jumu'ah (`khutbah`, `jumuah`, `secondJumuah`), bulk-apply Iqamah offsets, copy fixed schedules, CSV-import with slot diff preview (`MosqueDiffPreviewCard`), and share individual mosque bundles offline via scannable QR code (`MosqueQrShareDialog` using pure-Kotlin `QrMatrixEncoder` up to 1,171 UTF-8 bytes), `.json` export, or pasted JSON/QR import (`MosqueJsonPasteImportDialog`, always assigning new UUIDs).
- **Files:** `ui/screens/{MosqueScreens,MosqueEditorScreen,MosqueEditorCards,MosqueOverridesCard,MosqueDiffPreviewCard,MosqueScheduleDialogs,MosqueEditorInlineDialogs,MosqueShareDialogs}.kt`, `domain/model/QrMatrixEncoder.kt`, `data/repository/MosqueRepository.kt`, `prayer/{MosqueScheduleResolver,MosqueScheduleDiff,PrayerValidation}.kt`.
- **Status:** ✅ Working

### 4.3 30-Day Printable A4 PDF, CSV & `.ics` Exports
- **User-Facing Behavior:** Export 30-day timetables from `MonthlyTimetableDialog` or `ShareTimetableSheet` as formatted `.csv`, calendar `.ics` (`ALL_PRAYERS_AND_JUMUAH`, `IQAMAH_ONLY`, `JUMUAH_ONLY`), rendered high-res share bitmap, or multi-page A4 `.pdf` (`MonthlyTimetablePdfExporter`, 16 rows/page, preserving blank fields as `—` and highlighting Fridays).
- **Files:** `prayer/MonthlyTimetablePdfExporter.kt`, `prayer/MonthlyTimetableBuilder.kt`, `prayer/IcsCalendarExporter.kt`, `ui/today/{TodaySunnahAndShareCards,TimetableCardSharer}.kt`, `ui/screens/{TodayScreen,TodayModals,TodayDialogs}.kt`, `ui/AppViewModelRoutines.kt`.
- **Status:** ✅ Working

### 4.4 Saved Places, Offline City Catalog, Geofencing & Qasr Travel Advisory
- **User-Facing Behavior:** Add places via GPS or `OfflineCityCatalog` (auto-suggests regional preset & Asr shadow factor with live Fajr/Maghrib preview), manage manual/temporary/automatic switching (`PlacesScreen`), and view Qasr advisory banner (`TodayQasrCard`) when exceeding configurable `qasrThresholdKm` (default 77.7 km) from `homePlaceId` or when `manualTravelMode` is on.
- **Files:** `ui/screens/{PlacesScreen,PlacesSectionCards,PlacesDialogs,OnboardingPreferencesSteps}.kt`, `ui/components/OfflineCityPickerDialog.kt`, `domain/model/{OfflineCityCatalog,QasrAdvisor}.kt`, `location/{ActiveSelectionCoordinator,LocationRepository,GeofenceManager,GeofenceBroadcastReceiver,LocationConfidenceEvaluator}.kt`.
- **Status:** ⚠️ Hardware-dependent (unit/Robolectric verified; live Play Services geofences require physical device)

### 4.5 Prayer Alarms, Pre-Prayer Offsets, Snooze, Ongoing Countdown & Auto-DND
- **User-Facing Behavior:** Per-mosque/per-prayer Adhan & Iqamah alerts, pre-prayer minute offsets (`preAdhanMinutes`, `preIqamahMinutes`), customizable snooze (`1–60` min), audio modes + `OpenDocument("audio/*")` picker, spoken TTS Adhan, automatic prayer DND silence (`PrayerSilenceManager`, respects user manual DND edits), persistent countdown notification, and `ReliabilityScreen` diagnostics (horizon dates, `ScheduleMaintenanceJobService` health, 5s test alert telemetry).
- **Files:** `prayer/{ScheduleRebuildCoordinator,ScheduleMaintenanceJobService,PrayerAlarmScheduler,PrayerAlarmReceiver,PrayerNotificationDispatcher,NotificationActionReceiver,PrayerSilenceManager,SilenceRestoreReceiver}.kt`, `receivers/BootReceiver.kt`, `core/notifications/*`, `ui/screens/{NotificationSettingsScreen,NotificationSettingsCards,NotificationSilenceCards,PerPrayerReminderCard,ReliabilityScreen}.kt`.
- **Status:** ⚠️ Hardware-dependent (Robolectric/unit verified; OEM battery savers & audio/TTS unverified physically)

### 4.6 Quran Ruku Ledger, Devotional Toolkit, Ramadan Dashboard & Routines
- **User-Facing Behavior:**
  - *Quran (`QuranScreen`):* Ruku goal/carryover debt math, append-only sessions + corrections, 30-Juz filter/matrix, Surah/note/bookmark search & quick filter chips, dynamic jump-to-unread, Khatam planner.
  - *Adhkar, Du'as, Tasbih & 99 Names:* Morning/Evening/After-Salah checklists, personal Du'a CRUD journal, animated 224dp Tasbih counter with custom presets and volume-key tapping, 99 Names flashcards (`0..99` learned).
  - *Ramadan Companion (`RamadanDashboardScreen`, `DetailRoutes.RAMADAN`):* Live Suhoor/Iftar countdown from active mosque/calculated timetable, fast log toggle, Taraweeh rakaat target (`8`/`12`/`20`) & nights tracker, Last 10 Nights (`21..30`, odd nights ★) devotion checklist.
  - *Devotional Routines (`DevotionalRoutinesScreen`, `DetailRoutes.ROUTINES`):* Create custom daily multi-step Dhikr/Ibadah checklists (`After Fajr`, `After Fard`, `Evening`, `Before Sleep`, `Anytime`), adopt optional starter templates, and check off daily steps (reset daily per local date).
- **Files:** `domain/model/{QuranModels,DevotionalCatalog,AsmaUlHusnaCatalog,RamadanAndRoutineModels}.kt`, `ui/screens/{Quran*,Adhkar*,Tasbih*,AsmaUlHusnaScreen,RamadanDashboardScreen,DevotionalRoutinesScreen}.kt`, `ui/AppViewModelRoutines.kt`.
- **Status:** ✅ Working

### 4.7 Zakat, Hijri Calendar, Universal Search, Backups, Privacy & Cloud Sync
- **User-Facing Behavior:** Annual Zakat (Gold 87.48g / Silver 612.36g Nisab) & Fidyah calculator with configurable currency code + quick-apply latest snapshot Nisab standard + multi-year YoY snapshot history (`ZakatScreen`); interactive Hijri grid (`HijriCalendarCard`); local offline `UniversalSearchScreen` (`DetailRoutes.SEARCH`); plain JSON & AES-256-GCM backups + transactional Replace with pre-restore safety snapshot + periodic `AutoBackupJobService`; biometric/PIN app lock (`AppLockManager`), `FLAG_SECURE`, notification redaction, separate local vs cloud data wipe (`PrivacySettingsScreen`); and optional Google-signed Firestore sync with tombstone deletion propagation (`BackupScreen`, `CloudSyncCard`).
- **Files:** `domain/model/{ZakatCalculator,UniversalSearchEngine}.kt`, `hijri/HijriDateProvider.kt`, `data/repository/*`, `data/cloud/*`, `backup/AutoBackupJobService.kt`, `privacy/AppLockManager.kt`, `ui/screens/{Zakat*,UniversalSearchScreen,BackupScreen,CloudSyncCard,PrivacySettingsScreen}.kt`.
- **Status:** ✅ Working locally & in Firestore Emulator; live Credential Manager Sign-In UI unverified on hardware

---

## 5. UI / UX

### Screen-by-Screen Inventory & Navigation Routes (`AppDestination` & `DetailRoutes`)

| Route Constant | Composable | Purpose |
|---|---|---|
| `AppDestination.TODAY` (`"today"`) | `TodayScreen` | Hero countdown, 5-prayer rows, Qasr card, Sunnah night thirds, Jumu'ah/Fasting cards, companion bar |
| `AppDestination.QIBLA` (`"qibla"`) | `QiblaScreen` | Live compass dial, Kaaba bearing/km, level bubble, Sun/Moon azimuth overlay, manual coords |
| `AppDestination.QURAN` (`"quran"`) | `QuranScreen` | Daily Ruku goal/carryover ledger, 30-Juz filter & grid, 114-Surah bookmarks/notes, Khatam planner |
| `AppDestination.PLACES` (`"places"`) | `PlacesScreen` | Places vs Mosques segmented view, active mode banner, manual/temp/geofence selection |
| `AppDestination.MORE` (`"more"`) | `MoreScreen` | Universal search launch, categorized tools hub (`All`, `Worship`, `Reminders`, `Display`), pinned shortcuts |
| `DetailRoutes.MOSQUE_LIST` (`"detail/mosques"`) | `MosqueListScreen` | Searchable mosques list, file/paste JSON import, QR share dialog, enable/archive switches |
| `DetailRoutes.MOSQUE_EDITOR` (`"detail/mosque_editor?mosqueId={mosqueId}"`) | `MosqueEditorScreen` | Mosque profile + Fixed/Weekly/Range/Override timetables, CSV import, Iqamah offsets, QR/JSON share |
| `DetailRoutes.HISTORY` (`"detail/history"`) | `HistoryScreen` | Heatmap, weekly/monthly consistency charts, streaks, search/edit/bulk-backfill, Qada & CSV |
| `DetailRoutes.CALCULATION` (`"detail/calculation"`) | `CalculationSettingsScreen` | Presets, angles, intervals, Asr shadow factor, high-latitude rule, per-prayer minute offsets |
| `DetailRoutes.NOTIFICATION` (`"detail/notification"`) | `NotificationSettingsScreen` | Master/per-prayer toggles, pre-prayer offsets, snooze, sound/TTS, DND silence, Tahajjud/Adhkar |
| `DetailRoutes.HIJRI` (`"detail/hijri"`) | `HijriSettingsScreen` | Monthly Hijri calendar grid, fasting toggles, ±2 day adjustment, sunset boundary toggle |
| `DetailRoutes.LOCATION` (`"detail/location"`) | `LocationSettingsScreen` | Foreground/background location states, geofence confidence thresholds, Qasr home place & km |
| `DetailRoutes.RELIABILITY` (`"detail/reliability"`) | `ReliabilityScreen` | Checklist, horizon & maintenance job telemetry, 5s test alarm status, runtime diagnostics, OEM guide |
| `DetailRoutes.TASBIH` (`"detail/tasbih"`) | `TasbihScreen` | Animated 224dp tap ring, custom presets, haptics, volume-key counting, lifetime stats |
| `DetailRoutes.ADHKAR` (`"detail/adhkar"`) | `AdhkarScreen` | 4 segmented tabs (`Morning`, `Evening`, `After Salah`, `My Du'as` journal) |
| `DetailRoutes.NAMES_99` (`"detail/names_99"`) | `AsmaUlHusnaScreen` | 99 Names flashcards (`#1..#99`), learned progress, search + status filters |
| `DetailRoutes.ZAKAT` (`"detail/zakat"`) | `ZakatScreen` | Annual 2.5% Zakat & Fidyah/Kaffarah calculator + historical snapshot YoY comparison |
| `DetailRoutes.BACKUP` (`"detail/backup"`) | `BackupScreen` | Plain/AES-256-GCM export/import preview (Merge/Replace), 3-slot auto-backup, Google Cloud Sync |
| `DetailRoutes.PRIVACY` (`"detail/privacy"`) | `PrivacySettingsScreen` | Biometric app lock, `FLAG_SECURE`, notification redaction, separate local vs cloud data erasure |
| `DetailRoutes.APPEARANCE` (`"detail/appearance"`) | `AppearanceScreen` | Live Fajr preview, 6 theme modes, 3 accents + Dynamic Color, glass depth, text scale, motion |
| `DetailRoutes.ABOUT` (`"detail/about"`) | `AboutScreen` | App version, time-honesty contract, zero-telemetry disclosure, library/calendar attributions |
| `DetailRoutes.ONBOARDING` (`"detail/onboarding"`) | `OnboardingScreen` | 9-step skippable setup wizard with local backup restore entry point & city method preview |
| `DetailRoutes.SEARCH` (`"detail/search"`) | `UniversalSearchScreen` | Local search across Settings, Mosques/Places, Quran, Devotion & 99 Names, Offline Cities |
| `DetailRoutes.RAMADAN` (`"detail/ramadan"`) | `RamadanDashboardScreen` | Suhoor/Iftar live countdown, fasting toggle, Taraweeh rakaat log, Last 10 Nights checklist |
| `DetailRoutes.ROUTINES` (`"detail/routines"`) | `DevotionalRoutinesScreen` | Custom multi-step daily devotional checklists, starter pack opt-in, daily reset tracking |

### Design System, Palette, Typography & Accessibility
- **Component Library (`core/design/`):** `GlassBackground`, `GlassCard`, `FrostedCard`, `GlassAlertDialog`, `GlassOutlinedTextField`, `GlassSwitch`, `GlassSegmentedTabs`, `GlassFilterChip`, `GlassChip`, `PrimaryGlassButton`, `SecondaryGlassButton`, `Pill`, `InfoBanner`, `ErrorBanner` (with `LiveRegionMode.Polite`), `EmptyState`, `TabHeader`, `ScreenHeader`, `GlassBottomBar`, `GlassNavigationRail`, `GlassSnackbar`, `BreathingIcon`, `RollingCountdown`.
- **Palette (`core/design/AppColors.kt`):**
  - Light (`LIGHT`): bg `#F7F5EF`, `glassSurface #B3FFFFFF`, `glassSurfaceStrong #EBFFFFFF`, Gold `#F5B700` (with high-contrast text-safe `accentInk`), text `#17140A` / `#56503C`
  - Dark (`DARK`): bg `#0B0B0D`, `glassSurface #CC191B20`, `glassSurfaceStrong #F022252C`, Gold `#FFCB2E`, text `#F5F2E8` / `#D0CAB5`
  - OLED (`AMOLED`): bg `#000000`, `glassSurface #FF101216`, `glassSurfaceStrong #FF181B21`
  - Warm Night (`warmNightTintEnabled`): Dark `#120E09`, Light `#F6EFE0` + 7 Solar Sky Phase backdrop gradients
  - Accents: `GOLD` (`#F5B700`/`#FFCB2E`), `EMERALD` (`#0D9464`/`#34D399`), `SAPPHIRE` (`#2563EB`/`#60A5FA`), plus Android 12+ Dynamic Color.
- **Typography (`core/design/Typography.kt`):** `PlusJakartaSansFamily`, `AmiriFontFamily`, `JetBrainsMonoFamily` (`tnum` tabular figures), user text scaling (`0.92x`, `1.0x`, `1.15x`).
- **Accessibility & RTL:** `48.dp` minimum touch targets, `testTag` identifiers, semantic `heading()` roles, `LiveRegionMode.Polite` on live alerts/counters, `colorBlindSafeMarkers`, `highContrastGlass`, `supportsRtl="true"`, and 205 core, dialog, and form strings localized across `values/`, `values-ar/`, and `values-ur/`.

---

## 6. Data & State

### Room Database (`NamazDatabase`, `namaz_times.db`, Schema Version `4`, `exportSchema = true`)

Explicit migrations (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`) with schema JSON snapshot in `app/schemas/com.example.data.local.NamazDatabase/4.json`. Destructive fallback is never enabled.

| Table Name | Entity (`data/local/entity/`) | Key Fields | Purpose / Constraints |
|---|---|---|---|
| `saved_places` | `SavedPlaceEntity` | `id`, `displayName`, `latitude`, `longitude`, `geofenceRadiusMeters`, `timezoneId`, `mosqueProfileId`, `priorityRank`, `isEnabled`, `isPriorityLocation`, `createdAt`, `updatedAt` | Saved geofence/city locations linked to mosques |
| `mosque_profiles` | `MosqueProfileEntity` | `id`, `name`, `addressLabel`, `latitude`, `longitude`, `timezoneId`, `isEnabled`, `isArchived`, `userPriority`, `notes`, `scheduleRevision`, `defaultReminderProfileId`, `createdAt`, `updatedAt` | Authoritative mosque profiles |
| `mosque_schedules` | `MosqueScheduleEntity` | `id`, `mosqueId` (FK), `kind`, `label`, `weekday`, `effectiveFrom`, `effectiveUntil`, `revision`, `isActive`, `createdAt`, `updatedAt` | Cascade on mosque delete |
| `mosque_schedule_entries` | `ScheduleEntryEntity` | `scheduleId`, `prayer`, `adhan`, `iqamah`, `adhanReminder`, `iqamahReminder`, `note`, `khutbah`, `jumuah`, `secondJumuah`, `fridayNote` | Cascade on schedule delete |
| `manual_overrides` | `ManualOverrideEntity` | `mosqueId`, `date`, `prayer`, `adhan`, `iqamah` | Highest-precedence single-day mosque overrides |
| `reminder_preferences` | `ReminderPreferenceEntity` | `mosqueId`, `prayer`, `adhanEnabled`, `iqamahEnabled`, `preAdhanMinutes`, `preIqamahMinutes`, `soundMode`, `customSoundUri` | Per-mosque/prayer alert prefs |
| `prayer_occurrences` | `PrayerOccurrenceEntity` | `id`, `prayer`, `eventType`, `instantMillis`, `localDate`, `mosqueId`, `placeId`, `source`, `scheduleRevision`, `isEnabled`, `offsetMinutes`, `deliveredAtMillis` | Materialized 3-day reminder schedule |
| `scheduled_alarms` | `ScheduledAlarmEntity` | `eventId`, `requestCode`, `scheduledAtMillis`, `revision`, `createdAt` | Armed `AlarmManager` request codes |
| `prayer_history` | `PrayerHistoryEntity` | `id`, `prayer`, `trackingDate`, `scheduledAdhanMillis`, `scheduledIqamahMillis`, `completedAtMillis`, `mosqueId`, `placeId`, `scheduleRevision`, `context`, `tags`, `note`, `createdAt`, `updatedAt` | Unique index `(prayer, trackingDate)` |
| `qada_records` | `QadaRecordEntity` | `id`, `prayer`, `performedDate`, `note`, `createdAt` | Separate makeup prayer log |
| `quran_sessions` | `QuranSessionEntity` | `id`, `dateKey`, `occurredAtMillis`, `rukus`, `surah`, `rukuNumber`, `note`, `isCorrection`, `correctionReason`, `createdAt` | Append-only Ruku ledger |
| `quran_goal_history` | `QuranGoalEntity` | `effectiveFrom`, `dailyGoal` | Effective-dated Ruku target history |
| `zakat_snapshots` | `ZakatSnapshotEntity` | `id`, `label`, `hijriYear`, `gregorianDate`, `nisabStandard`, `nisabThresholdAmount`, `totalAssets`, `totalLiabilities`, `netZakatableWealth`, `zakatDue`, `aboveNisab`, `note`, `savedAtMillis` | Historical annual wealth records |
| `sync_tombstones` | `SyncTombstoneEntity` | `entityType`, `docId`, `deletedAtMillis`, `syncedAtMillis` | Added in **v4** (`MIGRATION_3_4`) for cross-device deletion propagation (90-day retention) |

### DataStore Preferences (`SettingsRepository.kt` + `SettingsJsonCodec.kt` + `SettingsJsonParser.kt`)
Stored in DataStore `namaz_settings` (`app_settings_v1`) as tolerant JSON covering appearance, calculation, Hijri, travel Qasr, geofence confidence, reminders/DND/snooze, app lock/privacy (`appLockEnabled`, `flagSecureEnabled`, `redactNotificationDetails`, `lastAutoBackupError`), Ramadan logs (`ramadanTaraweehDates`, `ramadanTaraweehRakaat`, `ramadanLastTenDeeds`), Devotional Routines (`devotionalRoutines`, `routineCompletedSteps`), Tasbih, Adhkar, 99 Names, Personal Du'as, and bookmark/du'a sync tombstones.

### Cloud Firestore Backend & Security Rules
- **Auth:** Optional Google Sign-In via Credential Manager (`GetSignInWithGoogleOption`) + Firebase Auth (anonymous auth disallowed).
- **Database:** Named Cloud Firestore instance (`ai-studio-android-namaztim-48dc813f-5274-4e7b-bf9d-ce97961f72d2` in `firebase.json` & `firebase_applet_config.xml`).
- **User-Scoped Subcollections (13 total in `firestore.rules`):** `profile/settings`, `places`, `mosques`, `mosqueSchedules`, `mosqueOverrides`, `reminderPrefs`, `prayerLogs`, `qadaRecords`, `quranSessions`, `quranBookmarks`, `duaJournal`, `zakatSnapshots`, `tombstones`. Every document enforces `request.auth.uid == userId`, strict field `hasOnly(...)` whitelists, bounded string/number checks, and immutable `userId` / `createdAt`.

### Scoped State Architecture (`AppTabUiStates.kt` & `AppDetailUiStates.kt`)
`AppViewModel` projects per-tab `StateFlow` slices (`navGateState`, `todayTabState`, `qiblaTabState`, `quranTabState`, `placesTabState`, `historyTabState`, `zakatTabState`, `moreTabState`) and detail-route slices (`prayerSettingsDetailState`, `systemDetailState`, `devotionalDetailState`, `searchOnboardingState`) with equality deduplication so updates or 1-second clock ticks do not invalidate unrelated screens, while `clockTick` updates only visible countdown surfaces when the app is in foreground (`ProcessLifecycleOwner`).

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- **JDK:** Java 17+ runtime for AGP `9.1.1` (compiles Java 11 bytecode target)
- **Android SDK:** `compileSdk 36` (`minorApiLevel = 1`), `ANDROID_SDK_ROOT` environment variable (**never** create `local.properties`)
- **Gradle:** System `gradle` binary on `PATH` (`./gradlew` wrapper is unsupported here)
- **Firestore Emulator (Optional):** Node.js + Firebase CLI (`firebase emulators:exec`) + `@firebase/rules-unit-testing`

### Build & Test Commands
```bash
# Build debug APK offline cleanly
gradle :app:assembleDebug --offline --no-configuration-cache

# Run full JVM unit, Robolectric (SDK 36), and Compose UI test suite
# (Symlink /root/.m2 -> /home/appuser/.m2 if running as root so Robolectric uses cached SDK 36 jars)
(ls -la /root/.m2 >/dev/null 2>&1 || ln -sfn /home/appuser/.m2 /root/.m2) && \
  gradle :app:testDebugUnitTest --offline --no-configuration-cache

# Run Firestore security rules tests against local Firebase Emulator (port 8085)
NODE_PATH=/usr/local/lib/node_modules firebase emulators:exec \
  --only firestore --project demo-namaz-times "node --test firestore.test.js"
```

### Deployment
- **Debug APK Output:** `app/build/outputs/apk/debug/app-debug.apk` (signed with `debug.keystore` via `debugConfig`).
- **Release APK / Bundle:** `gradle assembleRelease` / `bundleRelease` (reads `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` env vars; never modify `signingConfigs` or `debug.keystore.base64`).
- **Firebase Rules Deploy:** `firebase deploy --only firestore:rules` (targets named database in `firebase.json`).

---

## 8. Conventions & Code Style

- **Kotlin & Jetpack Compose:** Official Kotlin style (`gradle.properties`); pure Compose UI (XML restricted to widget layouts, shortcuts, adaptive icons, FileProvider paths, and theme styles).
- **Package Structure:** `core/{design,notifications,time}`, `data/{local,repository,cloud}`, `domain/model`, `prayer`, `qibla`, `hijri`, `location`, `privacy`, `backup`, `receivers`, `widgets`, `navigation`, `ui/{components,screens,today}`.
- **Modularity Threshold:** All production Kotlin files under `app/src/main/java` are kept **strictly under 500 lines**. Continue placing ViewModel helpers, dialog hosts, and card groups in sibling files when adding features.
- **UI Tokens & Accessibility:** Always use `LocalAppColors.current`, `LocalMotion.current`, `LocalUse24HourClock.current`, `AppLayout`, `≥ 48.dp` touch targets, `contentDescription` on interactive icons, and `Modifier.testTag("snake_case_name")`.
- **Time Honesty Contract:** Missing mosque Adhan/Iqamah times must remain `null` and render as `Not entered` (or `—` in 30-day tables/PDFs); prayer completions, Qada counts, fasts, and Taraweeh nights are never auto-completed.

---

## 9. Known Issues, TODOs & Tech Debt

- **Explicit `TODO` / `FIXME` / `HACK` Comments:** **0** found across all Kotlin, XML, JS, and Gradle source files.
- **Residual Gaps & Tech Debt:**

| Category | Location / File | Description & Impact |
|---|---|---|
| **Partial Localization Coverage** | `app/src/main/res/values*/strings.xml`, `ui/screens/*.kt` | 205 navigation, header, search, onboarding, Ramadan, routine, diff preview, dated override picker, mosque form/dialog, calculation/Hijri/location/privacy heading, backup, and notification sound strings are synchronized across EN, AR, and UR. Secondary explanatory helper paragraphs and inner validation text still contain English strings. |
| **Release Shrinking Disabled** | `app/build.gradle.kts:43` | `release { isMinifyEnabled = false }` is preserved to avoid unverified R8 stripping without hardware testing, resulting in a larger release APK. |
| **Root Prompt/Design Artifacts** | `NAMAZ_TIMES_MASTER_IMPROVEMENT_PROMPT.md`, `Namaz_Times_Google_AI_Studio_Master_Prompt.md`, `minimalist-electric-cyan-portfolio-design.md`, `.env.example` | Reference markdown files remain at repo root alongside app code. |
| **Manifest `allowBackup="false"` vs XML Rules** | `app/src/main/AndroidManifest.xml:25-28` | `allowBackup="false"` disables OS cloud auto-backup intentionally (app provides its own encrypted `.namaz.enc.json` & local snapshots), making the `@xml/backup_rules` reference redundant metadata. |
| **Live Hardware Verification Blocked** | Headless Cloud Build Env | Play Services geofences, Credential Manager interactive Google Sign-In, OEM Doze alarm delivery, TTS audio, live magnetometer compass, launcher widgets, QS Tile, and `assembleRelease` with upload keystore have **not** run on physical hardware. |

---

## 10. Open Areas for Improvement

### 🐛 Bug Fixes & Reliability
1. **Externalize Remaining Detail-Screen Explanatory Helper & Validation Copy (`ui/screens/*.kt`, `res/values*/strings.xml`):** Complete EN/AR/UR string extraction for long descriptive helper sentences and inline field error messages inside `MosqueEditorCards`, `NotificationSettingsCards`, `CalculationHijriSettingsScreens`, `SettingsScreens`, and `PrivacySettingsScreen` so Arabic/Urdu have zero mixed-language copy.
2. **Verify R8 Shrinking & Release Mapping (`app/build.gradle.kts`, `app/proguard-rules.pro`):** Test `isMinifyEnabled = true` and `isShrinkResources = true` against Firestore reflection, Room entities, and Compose UI on a real release APK build.

### ⚡ Performance & Code-Quality Wins
3. **Move Growing Devotional Lists (`fastingDates`, `devotionalRoutines`, `routineCompletedSteps`, `personalDuas`) to Room (`NamazDatabase.kt`):** Although currently compact in DataStore JSON, long-term users accumulating years of logs would benefit from indexed Room tables (`MIGRATION_4_5`) instead of parsing a single growing JSON blob.

### 🧭 UX Flow & Existing-Feature Enhancements
4. **Camera QR Scanner Import Companion (`MosqueScreens.kt`, `MosqueShareDialogs.kt`):** Currently `MosqueJsonPasteImportDialog` supports pasting QR-decoded JSON/text cleanly with zero extra permissions; adding an optional ML Kit / CameraX QR scanner button would allow one-tap camera scanning between two phones offline.
5. **Timed Multi-Step Routine Progression Audio/Voice Cues (`DevotionalRoutinesScreen.kt`):** Extend custom devotional routines with optional per-step counters or completion streaks stored in Room.

### 🎨 UI & Ecosystem Expansions
7. **Per-Widget Configuration & Material Accent Sync (`widgets/`, `WidgetConfigurationActivity`):** Let users choose a pinned mosque/place and toggle Hijri/Iqamah visibility per home-screen widget instance at pin time.
8. **Optional Cloud Sync for Ramadan & Devotional Routines (`firestore.rules`, `CloudSyncEngine.kt`):** Currently device-local + JSON-backed; adding user-scoped Firestore subcollections (`routines`, `ramadanLogs`) with tombstones would keep routines synchronized across signed-in devices.
9. **Separate Wear OS Tile / Watch App Module (`wear/`):** Reuse pure-Kotlin `domain/model/` and `prayer/` calculations in a dedicated Wear OS module showing next prayer, countdown, and watch Qibla bearing.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change... | Look at... |
|---|---|
| Theme colors, dark/AMOLED/warm-night/sky-phase tokens | `app/src/main/java/com/example/core/design/AppColors.kt`, `AppTheme.kt` |
| Fonts, typography scale, `tnum` tabular figures | `app/src/main/java/com/example/core/design/Typography.kt`, `app/src/main/res/font/` |
| Shared glass cards, switches, banners, dialogs | `app/src/main/java/com/example/core/design/{GlassComponents,GlassControls,CommonFormComponents,Components}.kt` |
| Motion durations & Reduce Motion behavior | `app/src/main/java/com/example/core/design/MotionSpecs.kt` |
| Bottom bar, navigation rail, routes & transitions | `app/src/main/java/com/example/navigation/{AppDestination,AppShell,AppNavHost,AppNavTransitions}.kt` |
| Dependency wiring & singletons | `app/src/main/java/com/example/AppGraph.kt`, `NamazTimesApplication.kt` |
| State models, tab/detail slices, ViewModel & coordinators | `app/src/main/java/com/example/ui/{AppUiModels,AppTabUiStates,AppDetailUiStates,AppViewModel,AppViewModelRoutines,App*Coordinator}.kt` |
| Mosque priority vs. Adhan calculation merge rules | `app/src/main/java/com/example/prayer/{MosqueScheduleResolver,PrayerScheduleService,AdhanPrayerCalculator}.kt` |
| Alarm scheduling, maintenance job, snooze, silence & boot | `app/src/main/java/com/example/prayer/{ScheduleRebuildCoordinator,ScheduleMaintenanceJobService,PrayerAlarmScheduler,RoutineReminderOccurrenceBuilder,NotificationActionReceiver,PrayerSilenceManager}.kt`, `receivers/BootReceiver.kt` |
| Mosque timetable diff, dated overrides & exports | `app/src/main/java/com/example/prayer/{MosqueScheduleDiff,MonthlyTimetableBuilder,MonthlyTimetablePdfExporter,IcsCalendarExporter,HistoryCsvExporter}.kt`, `ui/screens/{MosqueDiffPreviewCard,MosqueOverridesCard}.kt` |
| Offline Mosque QR matrix & JSON import/export | `app/src/main/java/com/example/domain/model/QrMatrixEncoder.kt`, `ui/screens/MosqueShareDialogs.kt`, `data/repository/MosqueRepository.kt` |
| Ramadan dashboard & Devotional routine builder | `app/src/main/java/com/example/domain/model/RamadanAndRoutineModels.kt`, `ui/screens/{RamadanDashboardScreen,DevotionalRoutinesScreen}.kt` |
| Universal local search | `app/src/main/java/com/example/domain/model/UniversalSearchEngine.kt`, `ui/screens/UniversalSearchScreen.kt` |
| Qibla math, sensor smoothing & Sun/Moon fallback | `app/src/main/java/com/example/qibla/{QiblaCalculator,CompassSensorManager,CelestialBearingCalculator}.kt` |
| Room v4 schema, entities, DAOs, migrations & snapshots | `app/src/main/java/com/example/data/local/{NamazDatabase,entity/*,dao/*}.kt`, `app/schemas/.../4.json` |
| DataStore preferences & JSON serialization | `app/src/main/java/com/example/domain/model/AppSettings.kt`, `data/repository/{SettingsRepository,SettingsJsonCodec,SettingsJsonParser,SettingsMutations}.kt` |
| Plain/AES-GCM backups, safety snapshots & Auto-Backup job | `app/src/main/java/com/example/data/repository/{BackupRepository,BackupJsonCodec,BackupCrypto,AutoBackupManager}.kt`, `backup/AutoBackupJobService.kt` |
| Biometric app lock, `FLAG_SECURE`, privacy policy | `app/src/main/java/com/example/privacy/AppLockManager.kt`, `MainActivity.kt`, `ui/screens/PrivacySettingsScreen.kt` |
| Google Sign-In, Firestore tombstones sync & security rules | `app/src/main/java/com/example/data/cloud/{GoogleAuthRepository,FirestoreSyncRepository,CloudSyncEngine,CloudSync*Reconcilers,FirestoreSync*}.kt`, `firestore.rules`, `firestore.test.js` |
| Home screen widgets & Quick Settings tile | `app/src/main/java/com/example/widgets/*`, `core/notifications/NextPrayerTileService.kt`, `res/layout/widget_*.xml` |
| Localized strings (EN/AR/UR), shortcuts, permissions | `app/src/main/res/values*/strings.xml`, `res/xml/shortcuts.xml`, `AndroidManifest.xml`, `app/build.gradle.kts` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
