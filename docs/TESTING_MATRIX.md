# Namaz Times — Testing & Device Verification Matrix

## 1. Automated Verification Summary

| Suite / Tool | Command | Coverage Scope | Current Status |
|---|---|---|---|
| **JVM Unit + Robolectric SDK 36 + Compose UI** | `(ls -la /root/.m2 >/dev/null 2>&1 \|\| ln -sfn /home/appuser/.m2 /root/.m2) && gradle :app:testDebugUnitTest --offline --no-configuration-cache --rerun-tasks` | Prayer calculation presets, mosque override precedence, Room `1->2->3->4` migrations, cloud tombstone sync, DND recovery, JobScheduler maintenance/auto-backup, AES-GCM backup & rollback, scoped tab states, Glass UI theming, Universal Search, EN/AR/UR strings & RTL, Ramadan companion, 30-day PDF pagination, QR encoder, Routines | **Verified** (see Section 2 for per-file breakdown) |
| **Firestore Security Rules (Emulator)** | `NODE_PATH=/usr/local/lib/node_modules firebase emulators:exec --only firestore --project demo-namaz-times "node --test firestore.test.js"` | Unauthenticated deny, cross-user isolation, field whitelists & immutable `userId`/`createdAt`, all 13 user subcollections including `tombstones` | **5 / 5 Passed** |
| **Debug APK Build** | `gradle :app:assembleDebug --offline --no-configuration-cache` | Full Kotlin, Compose, KSP Room schema generation (`app/schemas/`), resources (`values`, `values-ar`, `values-ur`), APK packaging | **Passed** |
| **Release Build (`assembleRelease`)** | — | Signed upload build with `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` | **Not run** (release keystore env secrets not configured in container) |

---

## 2. Automated Test Inventory (`app/src/test/java/com/example/`)

- `prayer/` — Astronomical calculation presets, Fajr/Isha intervals, Shafi/Hanafi Asr, high-latitude rules, offsets, mosque fixed/weekly/range/override resolution, blank Iqamah honesty, CSV import preview, ICS calendar export.
- `domain/` & `hijri/` & `qibla/` — Qibla bearing & Sun/Moon celestial azimuths, Hijri offset & Maghrib sunset boundary, Zakat/Fidyah math, Sunnah night thirds, Qasr distance thresholds.
- `CloudSyncEngineTest.kt` — Offline tombstone deletion propagation, LWW edit revival, `preAdhanMinutes`/`preIqamahMinutes` dirty checking, `CUSTOM_AUDIO` replacement flagging, idempotent resync.
- `RoomMigrationTest.kt` — Room explicit migrations (`1->2->3->4`) including `zakat_snapshots` and `sync_tombstones` with data preservation.
- `Phase2ReliabilityAndLocationTest.kt` — `LocationConfidenceEvaluator` accuracy/stale-fix/dwell/hysteresis guards, `PrayerSilenceManager` boot recovery & manual DND override respect, `ScheduleMaintenanceJobService` registration.
- `Phase3BackupAndPrivacyTest.kt` — AES-256-GCM encrypted round-trip, tampered auth-tag rejection, wrong password rejection, `.tmp` atomic snapshot staging, pre-Replace safety backup & rollback, notification redaction & `AppLockManager` state.
- `Phase4PerformanceAndScopingTest.kt` — Tab-scoped `StateFlow` slice isolation (`TodayTabState`, `QuranTabState`, etc.), foreground-gated ticker, settings JSON compatibility with unknown/missing fields.
- `Phase5GlassDesignTest.kt` — Light/Dark/AMOLED/Warm-Night palette tokens, semantic badges, Reduce Motion behavior, Compose Glass card contrast/layout checks.
- `Phase6SearchOnboardingRtlTest.kt` — `UniversalSearchEngine`, `UniversalSearchScreen`, `SuggestedMethodPromptCard`, `ErrorBanner` `LiveRegionMode.Polite`, RTL `GlassBottomBar`, Arabic (`ar`) and Urdu (`ur`) string resolution.
- `Phase7And8FeaturesTest.kt` — Ramadan & Routine `AppSettings` JSON round-trip, `RamadanSunnahHelper` Suhoor/Iftar transitions, `MonthlyTimetablePdfExporter.preparePages` pagination & `—` blank slots, `QrMatrixEncoder` ECC-L QR matrix & finder corners, `RamadanDashboardScreen`, `DevotionalRoutinesScreen`, and `MosqueJsonPasteImportDialog`.
- `Phase10LocalizationPolishTest.kt` — `AppDetailUiStates` slice tick-isolation, `MosqueRepository.duplicateMosque` transactional cloning, `QuranScrollHelper` compact/tablet indices & filter logic, `ZakatScreen` currency formatting/persistence & snapshot standard reuse, and EN/AR/UR 122-key localization parity.
- `Phase11DiffAndRoutineRemindersTest.kt` — `MosqueScheduleDiffCalculator` slot diffing (`ADDED`/`CHANGED`/`CLEARED`), `MosqueCsvImportDialog` diff preview UI, `DevotionalRoutine` reminder JSON backward-compatibility, `ScheduleRebuildCoordinator` + `PrayerNotificationFactory` custom routine alarm scheduling/redaction, `DevotionalRoutinesScreen` alarm picker UI, and 144-key EN/AR/UR string parity.
- `Phase12OverridesAndLocalizationTest.kt` — `MosqueOverridesCard` rendering (`Past` tags, `Not entered` blank slots, per-row delete & `Clear past` callbacks), `AppPlacesAndSettingsCoordinator.clearPastManualOverrides` database + tombstone deletion preserving active/future overrides, and 170-key EN/AR/UR parity across Arabic/Urdu contexts.
- `Phase13OverridePickerAndLocalizationTest.kt` — `MosqueManualOverrideCard` quick `Today`/`Tomorrow` selection, Material 3 `DatePickerDialog` arbitrary-date selection, existing-override prefill (`Saved override loaded`), one-tap row selection from `MosqueOverridesCard` into `MosqueManualOverrideCard`, and 205-key EN/AR/UR parity across Arabic/Urdu contexts.
- `Part13UiTests.kt` .. `Part17FeatureAndSyncTests.kt`, `DevotionalAndUiUpgradesTest.kt`, `DarkModeAndValidationTest.kt` — End-to-end screen rendering, widgets, Qada, Quran Ruku ledger, Tasbih, Adhkar, Zakat snapshots.

---

## 3. Physical-Device Verification Checklist (Requires Real Hardware)

Because the cloud container has **no Android Emulator and no ADB**, these OS/hardware integrations are **not verified on live hardware**:

1. **Google Play Services Geofences:** Live `GeofencingClient` entry/exit triggers across device sleep and background location permission (`ACCESS_BACKGROUND_LOCATION`).
2. **Credential Manager Google Sign-In & Live Firestore:** Interactive Google account sheet and live network sync against Firebase project `ai-studio-android-namaztim-48dc813f-5274-4e7b-bf9d-ce97961f72d2`.
3. **OEM Alarm Delivery & Doze:** Real `AlarmManager.setExactAndAllowWhileIdle` wakeup under Xiaomi/Samsung/Pixel battery savers, after `BOOT_COMPLETED`, and across DST transitions.
4. **Audio, TTS & DND Policy Access:** Custom picker audio URI playback, Android `TextToSpeech` Adhan voice, `INTERRUPTION_FILTER_PRIORITY` toggle & automatic restore.
5. **Qibla Hardware Sensors:** Live `TYPE_ROTATION_VECTOR` / magnetometer calibration and true-north azimuth accuracy outdoors.
6. **Home Widgets, QS Tile & Document Pickers:** Pinning all 6 home screen widgets, tapping `NextPrayerTileService`, exporting/opening `.pdf` files in a PDF viewer via `CreateDocument`, and scanning generated Mosque QR codes with another device camera.
7. **Biometric Prompt & Recents Masking:** Fingerprint/PIN prompt via `AppLockManager` and `FLAG_SECURE` screenshot blocking.
