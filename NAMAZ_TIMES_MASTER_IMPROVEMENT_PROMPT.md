# NAMAZ TIMES — MASTER CODEBASE IMPROVEMENT, FEATURE EXPANSION & UI/UX REDESIGN PROMPT

> **Purpose:** This document is the master implementation brief for improving the existing **Namaz Times** Android application in Google AI Studio Build mode, Antigravity, or another capable coding agent.
>
> **Primary objective:** Improve the real application—its reliability, correctness, privacy, performance, architecture, usability and visual quality—without rebuilding it from scratch or removing existing working functionality.
>
> **Execution rule:** Inspect the current repository before making changes. Implement the work in controlled phases, verify each change, and never report a feature as complete unless its implementation and tests support that claim.

---

# 0. MASTER INSTRUCTIONS — READ BEFORE TOUCHING THE CODE

You are working on an existing native Android application named **Namaz Times**. You are not starting a new project. You must understand the current implementation and preserve the existing product, data and architecture wherever they are sound.

Your responsibilities are to:

1. Audit the actual repository and identify real defects, incomplete behaviour, risks, technical debt and opportunities for improvement.
2. Fix confirmed bugs before expanding the product unnecessarily.
3. Improve prayer-time, location, alarm, synchronization, backup and privacy reliability.
4. Improve performance and maintainability without introducing needless architectural complexity.
5. Redesign and standardize the user interface around a refined **Apple-inspired iOS 27-style glass aesthetic**, implemented appropriately with native Android and Jetpack Compose.
6. Improve existing features and add carefully selected new features that genuinely benefit the application.
7. Test every meaningful change and verify that existing functionality has not regressed.
8. Update project documentation, including `agent.md`, so that it accurately describes the implementation after the work is complete.

## 0.1 Non-negotiable rules

- **Do not rebuild the app from scratch.** Extend and improve the existing application.
- **Do not remove existing working features** merely to simplify the project.
- Do not replace the current architecture without demonstrating a concrete need and a safe migration plan.
- Do not introduce dummy data, fake buttons, decorative controls that do nothing, sample records presented as real user data, placeholder screens, unfinished TODO-based implementations, or simulated success messages.
- Do not claim that a feature works simply because its screen exists or because the project compiles.
- Do not silently change prayer-time calculations, mosque timetable precedence, religious assumptions, historical records, or user settings.
- Do not fill blank mosque-entered prayer times with calculated values. Preserve the application's **time-honesty** rule: missing user-entered Adhan or Iqamah values must remain explicitly marked as `Not entered` unless the user intentionally changes the data source.
- Do not infer that a prayer was performed or missed. Prayer completion records must remain explicit user actions.
- Keep core functionality local-first and offline-capable. Google Sign-In and cloud synchronization must remain optional.
- Do not make background location access mandatory for features that can work using a manually selected or saved location.
- Do not add analytics, advertising, tracking SDKs, unnecessary network calls, or remote AI dependencies.
- Do not upload personal prayer history, location, notes, Du'as, Quran progress or financial information without a clear user-controlled opt-in and an accurately explained data policy.
- Do not delete user data during refactoring, migration, sync repair, backup changes or testing.
- Never use destructive Room migrations to make a build pass.
- Preserve existing Room migration history and add new migrations for schema changes.
- Do not change `signingConfigs`, `debug.keystore.base64`, or introduce a `local.properties` file. Follow the existing project's build/signing conventions.
- Do not remove, rename or alter package IDs, app identity, Firebase project configuration, database IDs, manifest components, deep links, widgets, receivers or shortcuts without proving the change is necessary and handling compatibility.
- Do not introduce large dependencies for functionality that can be implemented safely with the existing stack.
- Do not overuse blur, animations, gradients or expensive drawing effects. The interface must remain smooth on ordinary Android hardware.
- Preserve accessibility, Android system navigation, edge-to-edge behaviour, predictive back and reduced-motion preferences.
- Work in small, reviewable phases. Never make a large collection of unrelated changes in one uncontrolled edit.
- When a requirement is blocked by missing credentials, unavailable hardware, unavailable Play Services, or an external environment, implement what can safely be implemented, document the blocker, and do not fake the outcome.

## 0.2 Required working method

For every phase:

1. Inspect the relevant source files, callers, data models, database schema, tests and manifest declarations before editing.
2. Explain the confirmed issue and its user impact in a concise implementation note.
3. Record the files that will be changed and the compatibility risks.
4. Implement the smallest complete fix that solves the problem.
5. Add or update unit, integration, UI or security-rule tests as appropriate.
6. Run the relevant tests and build checks available in the environment.
7. Inspect the diff for accidental deletions, unrelated changes, hardcoded secrets, unsafe permissions or data-loss risks.
8. Verify the user-facing behaviour, not just compilation.
9. Update `agent.md` and other relevant documentation.
10. Report what changed, what was tested, what passed, what failed, and what still requires manual device verification.

If the repository differs from this brief, the current source code and actual runtime behaviour take precedence over assumptions in this document. Do not force an outdated description onto the codebase.

---

# 1. PROJECT CONTEXT AND EXISTING PRODUCT

Use this section as an initial orientation. Verify every item against the current repository before relying on it.

## 1.1 Product identity and purpose

- **Application name:** Namaz Times.
- **Android application ID:** `com.aistudio.noorsalah.aznkh`.
- **Kotlin/Android namespace documented in the current reference:** `com.example`.
- **Product type:** Native Android prayer companion.
- **Primary principle:** Local-first, offline-capable, transparent prayer scheduling.
- **Core differentiator:** User-entered mosque Adhan/Iqamah timetables and date-specific manual overrides take priority over astronomical calculations. Empty mosque time fields must be identified honestly rather than silently populated by calculations.
- **Intended users:** Muslims who rely on a local mosque's congregational timetable as well as users who need calculated prayer times, Qibla, Quran progress and devotional tools. The documented project includes Ahl al-Hadith and broader Sunni calculation presets and Karachi/global city defaults.
- **Cloud behaviour:** Optional Google Sign-In and user-scoped Firestore synchronization. Core features must work without signing in.
- **Privacy direction:** No advertising or tracking; keep user information on-device unless the user deliberately enables an optional cloud feature.

## 1.2 Existing technology stack documented in `agent.md`

Verify actual dependency versions before changing any of them.

- Kotlin `2.2.10`.
- Jetpack Compose, Material 3 and `material3-window-size-class`.
- Compose BOM documented as `2024.09.00`.
- Navigation Compose documented as `2.8.9`.
- Lifecycle, `StateFlow`, coroutines and `collectAsStateWithLifecycle`.
- Manual constructor dependency injection through `AppGraph`.
- Room database with KSP and explicit migrations; documented schema version 3.
- DataStore Preferences; settings are currently documented as one serialized JSON object.
- Batoulapps Adhan2 for calculation fallback.
- `java.time.chrono.HijrahDate` for the documented Umm al-Qura-based Hijri calendar support.
- Android `SensorManager` and `GeomagneticField` for compass behaviour.
- Google Play Services Location for fused location and geofencing.
- Android cryptography using PBKDF2-HMAC-SHA256 and AES-GCM for encrypted backups.
- Jetpack Credential Manager, Google ID, Firebase Authentication and Cloud Firestore for optional synchronization.
- Android Gradle Plugin documented as `9.1.1`, compile SDK documented as `36.1`, min SDK `26`, target SDK `36`.
- JUnit, Robolectric, Compose UI tests and Firebase Emulator security-rule tests.

Do not blindly upgrade all versions. First check compatibility, build stability, Android Studio/AI Studio tooling and the dependency graph.

## 1.3 Existing architecture documented in the reference

- Single application module `:app` and single activity.
- MVVM with coordinator classes and a manually constructed dependency graph.
- `AppViewModel` exposes UI state, theme/shell state and an isolated clock tick.
- UI is built with Jetpack Compose.
- `AppShell` and `AppNavHost` control navigation and adaptive application chrome.
- Domain logic is separated into prayer, location, Qibla, Hijri and other domain packages.
- Repositories isolate Room, DataStore, backups and optional cloud access.
- Android system receivers and services handle boot, prayer alarms, notification actions, geofences, widgets and Quick Settings interactions.

Retain this separation unless repository inspection reveals a concrete architectural defect that cannot be solved with a smaller change.

## 1.4 Existing main destinations

The documented five primary destinations are:

1. **Today** — next prayer, countdown, five-prayer timetable and companion information.
2. **Qibla** — compass, Kaaba bearing and distance, level indicator, calibration and celestial references.
3. **Quran** — Ruku progress, daily goals, Juz and Surah tracking, bookmarks, notes and Khatam planner.
4. **Places** — saved places, mosque profiles, manual/temporary/automatic selection.
5. **More** — searchable and categorized feature hub, shortcuts and reliability status.

Preserve these core destinations unless usability research and implementation evidence justify a carefully managed change.

## 1.5 Existing features to preserve

The reference describes the following functionality. Audit each feature and preserve it unless there is a verified defect or an explicit replacement plan:

### Prayer and mosque management

- Daily prayer schedule and next-prayer countdown.
- Mosque profiles and user-entered Adhan/Iqamah schedules.
- Fixed, weekly, date-range and date-specific override schedules.
- Jumu'ah/Friday timetable information.
- CSV/JSON mosque timetable import and export.
- Saved places and offline city selection.
- Manual, temporary and GPS/geofence-based location switching.
- Qasr travel advisory.
- Prayer history, completion context, tags and notes.
- Streaks, heatmap, weekly chart and monthly summary.
- Separate Qada makeup ledger.

### Notifications and Android integration

- Adhan and Iqamah reminders.
- Per-prayer and per-mosque reminder preferences.
- Pre-prayer offsets and snooze.
- Custom audio, vibration, silent mode and optional TTS announcements.
- Ongoing next-prayer countdown notification.
- Optional prayer-time DND silence and restoration.
- Boot/time/timezone-related alarm recovery.
- Reliability diagnostics and test alert.
- Six documented home-screen widgets.
- Quick Settings tile and launcher shortcuts.

### Qibla and astronomy

- Compass based on supported Android sensors.
- Geomagnetic declination handling.
- Phone-level indicator and calibration guidance.
- Sun/Moon azimuth reference features.
- Manual coordinate fallback.
- Full-screen compass and external map handoff.

### Quran and devotional tools

- Daily Quran Ruku ledger and configurable goal.
- Historical goal changes and carryover/surplus calculations.
- 114-Surah and 30-Juz tracking.
- Bookmarks, personal study notes, search and filters.
- Khatam planner.
- Morning, evening and after-Salah Adhkar.
- Personal Du'a journal.
- Digital Tasbih with custom phrases, targets, haptics and optional volume-key input.
- 99 Names flashcards and learning progress.

### Calendar and charity

- Hijri calendar with documented adjustment and sunset-boundary options.
- Sunnah fasting tracking.
- Tahajjud/night-third calculations.
- Zakat and Fidyah/Kaffarah calculation features.
- Historical Zakat snapshots.

### Data and customization

- Plain JSON backups.
- AES-256-GCM encrypted backups.
- Rolling local auto-backups.
- Optional Google/Firestore synchronization.
- Nine-step onboarding.
- Appearance studio with light, dark, OLED, solar/scheduled theme options, accents, glass depth, text scale and motion preferences.

---

# 2. PHASE ZERO — BASELINE AUDIT BEFORE IMPLEMENTATION

Do not start redesigning screens before understanding the current codebase.

## 2.1 Repository inventory

Inspect and document:

- Root project structure and all Gradle modules.
- Manifest, permissions, receivers, services, providers and app shortcuts.
- Navigation graph and every registered route.
- Main ViewModel, UI state types and coordinators.
- All Room entities, DAOs, converters, schema versions and migration files.
- DataStore preferences and JSON serialization/deserialization.
- Prayer calculation and timetable resolution services.
- Alarm and notification pipeline.
- Location and geofence code.
- Backup and restore implementation.
- Firebase authentication, Firestore models, sync code and rules.
- Widgets and Quick Settings integration.
- Design system, screen components, colors, typography and motion.
- Existing unit, Robolectric, Compose UI and Firestore security-rule tests.
- Build configuration, signing configuration and release settings.

## 2.2 Establish a baseline

- Build the existing debug target before changing code.
- Run the existing unit/Robolectric/Compose test suite.
- Run the Firestore rules test suite if the emulator and dependencies are available.
- Run Android lint if practical and record existing warnings.
- Record build failures that already existed before changes.
- Record performance-sensitive code paths, particularly the one-second countdown and state collection.
- Record the current app version, schema version, manifest permissions and important package/component identifiers.

Do not claim a new regression was introduced if the failure was already present. Keep a baseline report.

## 2.3 Audit classification

For each finding, assign one status:

- **Confirmed bug:** Reproduced or directly proven by code and tests.
- **Documented issue:** Explicitly described in the current `agent.md`, but not yet independently reproduced.
- **Potential risk:** Plausible concern requiring code review or device verification.
- **Improvement:** A beneficial change rather than a defect.
- **Blocked verification:** Requires physical hardware, Firebase credentials, Play Services, OEM behaviour or another unavailable environment.

Create `docs/IMPROVEMENT_AUDIT.md` (or the repository's existing documentation equivalent) with severity, impact, evidence, affected files, proposed fix and verification method. Do not pad the report with generic observations.

---

# 3. PHASE ONE — CRITICAL DATA AND CLOUD SYNCHRONIZATION FIXES

**Priority: P0. Implement and test before optional feature expansion.**

## 3.1 Fix cloud deletion resurrection

The project reference documents a Firestore sync gap: synchronization performs additive/newer-timestamp merging without deletion tombstones. Some records deleted locally can be downloaded again and appear to be resurrected.

Implement a robust deletion model:

- Define which synchronized record types support deletion.
- Use stable record IDs and explicit deletion metadata.
- Store tombstones locally before attempting cloud deletion/synchronization.
- Include deletion timestamps, record type, record ID and sync state.
- Ensure deletion survives application restarts and offline periods.
- Upload tombstones when the device reconnects.
- Apply remote tombstones to local storage transactionally.
- Ensure an old active record cannot override a newer tombstone.
- Handle simultaneous deletion and modification deterministically.
- Define safe tombstone retention/cleanup rules so devices that have been offline for a long time do not resurrect stale data.
- Update Firestore rules with strict field whitelists and ownership validation for tombstone documents.
- Prevent users from deleting or modifying another user's data.
- Do not physically purge local tombstone metadata until its retention policy is satisfied.

Add tests for:

- Delete locally while offline, then reconnect.
- Delete on device A and sync to device B.
- Device B remains offline while device A deletes a record.
- Old active cloud record versus newer tombstone.
- Modify a record on one device while deleting it on another.
- Duplicate synchronization and retry.
- Failed partial batch and recovery.
- User A cannot read or write user B's tombstones.

## 3.2 Fix reminder offset dirty checking

The reference identifies a likely missing dirty-check comparison for `preAdhanMinutes` and `preIqamahMinutes` in reminder preference synchronization.

- Inspect the current implementation rather than applying a blind textual patch.
- Compare every synchronized field that can change.
- Include both pre-Adhan and pre-Iqamah offsets in dirty checking.
- Verify the serialization and Firestore whitelist include the fields.
- Test changing only the Adhan offset.
- Test changing only the Iqamah offset.
- Test changing both offsets.
- Verify unchanged preferences are not needlessly uploaded.

## 3.3 Complete synchronization policy

Create a clearly documented field-by-field synchronization matrix:

| Data category | Local storage | Cloud sync | Backup | User control |
|---|---|---|---|---|
| Mosque profiles and schedules | Required | Verify current support | Required | Per account opt-in |
| Saved places | Required | Verify current support | Required | Per account opt-in |
| Prayer history and Qada | Required | Verify current support | Required | Explicit opt-in |
| Quran sessions and bookmarks | Required | Verify current support | Required | Explicit opt-in |
| Personal Du'as | Required | Verify current support | Required | Explicit opt-in |
| Tasbih counters and presets | Required | Define and implement or clearly label local-only | Required | User-controlled |
| Adhkar progress | Required | Define and implement or clearly label local-only | Required | User-controlled |
| 99 Names progress | Required | Define and implement or clearly label local-only | Required | User-controlled |
| Fasting dates | Required | Define and implement or clearly label local-only | Required | User-controlled |
| Appearance settings | Required | Decide whether to sync; document accurately | Required | User-controlled |
| Custom notification sound URI | Required locally where valid | Do not assume a URI is portable across devices | Required only as metadata where appropriate | User-controlled |

Important:

- A file URI or Android content URI from one device may not resolve on another device. Do not sync a URI and assume the underlying audio file exists elsewhere.
- Allow the receiving device to ask the user to select a replacement sound when the media is unavailable.
- Distinguish sync-enabled, local-only and backup-only information in the UI.
- Do not imply that all app data is synchronized when it is not.

## 3.4 Conflict handling and sync observability

- Define deterministic conflict rules for every data type.
- Do not rely only on wall-clock timestamps from different devices.
- Consider server timestamps, logical revisions or comparable version metadata where appropriate.
- Preserve immutable creation metadata where existing security rules require it.
- Display last successful sync time.
- Display pending changes.
- Display failures and retry controls.
- Provide a per-category synchronization summary.
- Make synchronization idempotent.
- Prevent repeated sync from duplicating records.
- Handle partial failures without losing successful local edits.
- Provide useful error messages without exposing private record content.

**Acceptance criteria:** A deletion remains deleted across supported devices; offset-only changes synchronize; repeated synchronization is safe; ownership tests pass; offline edits are preserved; and the UI accurately reports what is and is not synchronized.

---

# 4. PHASE TWO — PRAYER ALARM, NOTIFICATION AND LOCATION RELIABILITY

**Priority: P0. Prayer reminders must be trustworthy.**

## 4.1 Verify the current three-day scheduling horizon

The project reference says `ScheduleRebuildCoordinator` materializes a three-day window. It also flags uncertainty about whether a daily rollover check always replenishes it.

Do not assume that a three-day horizon is automatically broken. Inspect and prove the complete lifecycle:

- Where the next occurrences are materialized.
- Which receiver or event triggers a rebuild.
- Whether an alarm receiver safely causes replenishment.
- Whether the replenishment trigger can disappear when reminders are disabled or snoozed.
- What happens after reboot, time change, timezone change, daylight-saving transition, app update, data restore or travel.
- What happens when the app is not opened for longer than three days.
- Whether a device can remain idle in Doze or battery saver long enough to expose a gap.

If the horizon is not self-perpetuating, implement a reliable replenishment strategy. Prefer a suitable exact/idle-safe system trigger for time-sensitive alarms and use WorkManager only for work whose scheduling guarantees are appropriate. Do not assume periodic WorkManager execution is an exact prayer-time alarm.

Requirements:

- Replenish future prayer occurrences before the current window expires.
- Avoid duplicate alarms.
- Use stable `PendingIntent` identities and request codes.
- Handle stale schedule revisions and cancel obsolete alarms.
- Make rebuilding idempotent.
- Keep the schedule correct after timezone and clock changes.
- Preserve manual mosque schedules and date overrides.
- Keep reminders user-configurable.
- Document Android exact-alarm permission behaviour and fallback limitations.

## 4.2 Alarm lifecycle verification

Test the actual system flow for:

- Device reboot.
- Application update/replacement.
- Manual time change.
- Automatic time and timezone change.
- Date rollover.
- Long idle/Doze period.
- Battery saver.
- Exact alarm permission denied or revoked.
- Notification permission denied or revoked.
- App force-stop and subsequent relaunch.
- Reminder toggled off and back on.
- Mosque timetable edited.
- Place or active mosque changed.
- Temporary location override expiry.
- User changes pre-prayer offsets.
- Custom sound URI becomes unavailable.
- DND access revoked while silence is active.

Do not promise that Android can deliver exact reminders under every user-controlled restriction. Show truthful status and clear recovery steps.

## 4.3 Improve reliability diagnostics

The Reliability screen should show:

- Notification permission state.
- Exact alarm permission state.
- Relevant background/battery restriction guidance.
- DND access state if the user enabled automatic silence.
- Last successful schedule rebuild.
- Last rebuild reason.
- Next scheduled prayer reminder and event type.
- Current scheduling horizon.
- Missing or stale alarm warnings.
- Last test-alert result.
- Clear buttons for test alert and rebuild/reschedule all reminders where safe.

Never display a green "All working" status when a required system permission or scheduling verification is missing.

## 4.4 Improve Auto-DND restoration

- Save the previous DND/interruption state before the app changes it.
- Restore it at the intended end time.
- Restore safely after reboot.
- Detect if the user manually changes DND during the active period.
- Do not overwrite a more recent intentional user setting.
- Handle permission revocation.
- Provide a prominent manual restore action.
- Record diagnostic events without logging personal data.

## 4.5 Location and geofence reliability

- Preserve manual location selection as a first-class mode.
- Make temporary overrides easy to create, inspect, extend and clear.
- Show the active place and mosque, not just an opaque automation status.
- Show why the system selected that place: manual, temporary, geofence, nearest eligible place or calculated fallback.
- Show location freshness and accuracy.
- Respect configured accuracy, age, dwell and boundary hysteresis thresholds.
- Avoid rapid mosque switching at boundaries.
- Verify permissions on Android versions that require separate foreground/background location consent.
- If location is denied, keep manually selected place and saved coordinates usable.
- When location is unavailable or uncertain, do not guess a mosque timetable.
- Provide a clear fallback to calculation based on a saved/manual place.
- Keep background location optional and explain its benefit before requesting it.

**Acceptance criteria:** Prayer reminders rebuild correctly under tested lifecycle events; the app never hides permission limitations; DND restores safely; location switching is explainable and does not silently override a user's explicit choice.

---

# 5. PHASE THREE — BACKUP, RESTORE, PRIVACY AND SECURITY

**Priority: P0. Protect user data before expanding storage or sync.**

## 5.1 Reliable automatic backup

The current reference describes automatic backup as a foreground cold-start check. Improve this so that periodic backups do not depend solely on the user opening the application.

- Inspect current backup semantics, retention policy and concurrency controls.
- Use WorkManager for suitable periodic best-effort backup work, with `ExistingPeriodicWorkPolicy.KEEP` or an equivalent safe unique-work policy where appropriate.
- Do not claim an exact execution time for periodic background work.
- Preserve the existing rolling snapshot behaviour unless there is a proven reason to change it.
- Prevent backup jobs from running simultaneously.
- Ensure a backup does not capture a partially written database or inconsistent state.
- Use a consistent snapshot/transaction strategy.
- Handle low storage and I/O failures.
- Do not delete the last known-good backup before a new backup is verified.
- Keep a meaningful retention policy and show retained snapshots to the user.

## 5.2 Backup and restore workflow

Before import:

- Validate file structure and schema version.
- Validate required fields, data types and record identifiers.
- Check cryptographic envelope metadata for encrypted backups.
- Verify the password before attempting data import.
- Detect duplicates and invalid references.
- Show an import preview with record counts by category.
- Explain Merge versus Replace clearly.
- Warn before replacing existing data.

During import:

- Use a transactional or staged import process.
- Create a verified pre-restore safety backup before Replace.
- Preserve user data if parsing or validation fails.
- Prevent partial writes from leaving the database inconsistent.
- Report individual category outcomes.

After import:

- Rebuild prayer occurrences and alarms when applicable.
- Refresh widgets.
- Reconcile preferences and active location references.
- Verify database integrity.
- Show exactly what was restored, skipped, merged or failed.

## 5.3 Encryption improvements

- Preserve AES-GCM authenticated encryption for encrypted backup files.
- Review password-based key derivation parameters against the app's compatibility and security requirements.
- Use unique random salts and IVs/nonces for each encrypted backup.
- Never reuse a GCM nonce with the same key.
- Version the encrypted backup envelope.
- Validate authentication tags before importing plaintext.
- Handle wrong passwords and tampering without exposing sensitive information.
- Consider Android Keystore protection for device-local encryption keys where suitable.
- Explain that a lost backup password may make an encrypted backup unrecoverable.
- Do not hardcode cryptographic keys or passwords.

## 5.4 Local application privacy

Add or improve a Privacy section with:

- Optional biometric/device-credential app lock.
- Optional privacy screen when the app moves to the background or recent-apps overview.
- Optional hiding of sensitive information in notifications.
- Clear local-data deletion controls with confirmation and backup guidance.
- Clear cache management where safe.
- Explanation of location usage.
- Explanation of what information is stored locally.
- Explanation of which data is sent to Firestore when the user enables sync.
- Account disconnect and cloud-data deletion flow.
- No sensitive values in logcat, analytics, crash diagnostics or error messages.

Use Android Keystore appropriately. Do not invent a custom encryption scheme for the entire database without evaluating migration, performance, backup and recovery implications.

## 5.5 Cloud security

- Preserve user-scoped Firestore paths.
- Keep strict owner-only security rules.
- Keep field whitelists and validation.
- Test unauthenticated access denial.
- Test cross-user access denial.
- Test forbidden fields and malformed values.
- Test immutable fields and timestamp validation.
- Test tombstone ownership and retention behaviour.
- Keep secrets out of source control.
- Review `google-services.json` as client configuration, not as a substitute for server security.
- Provide an explicit account sign-out flow.
- Explain that cloud deletion and local deletion are separate operations if the product supports that distinction.

**Acceptance criteria:** Backup jobs are not limited to app launches; invalid imports cannot corrupt user data; restore is recoverable; encrypted backup validation works; and privacy/sync controls are honest and understandable.

---

# 6. PHASE FOUR — PERFORMANCE, STATE MANAGEMENT AND CODE QUALITY

**Priority: P1. Improve measured bottlenecks, not code purely for appearance.**

## 6.1 Split monolithic UI state

The reference identifies a broad `AppUiState` collection in `AppNavHost` that can invalidate the navigation composition scope when unrelated data changes.

Inspect actual subscriptions, screen parameters and recomposition behaviour. Where justified:

- Introduce screen/domain-scoped state models such as `TodayUiState`, `QiblaUiState`, `QuranUiState`, `PlacesUiState`, `HistoryUiState` and `ZakatUiState`.
- Keep only genuinely shared state in the shell.
- Collect state close to the composable that consumes it.
- Avoid passing the complete global state into every route.
- Ensure state ownership and lifecycle are clear.
- Avoid duplicate sources of truth.
- Keep mutations behind ViewModel/repository/domain APIs.
- Ensure navigation does not lose important user input unexpectedly.
- Add recomposition/performance measurements for representative screens.

## 6.2 Countdown and ticker

- Keep the one-second countdown isolated from unrelated tabs.
- Ensure the ticker is not needlessly active when no visible UI or system surface needs second-by-second updates.
- Use the appropriate clock source for countdown calculations and handle time changes.
- Avoid recomputing the entire prayer schedule on every tick.
- Do not trigger widget updates every second if Android's widget system does not require them.
- Prefer system countdown mechanisms where they provide equivalent user-visible accuracy.
- Verify countdown behaviour when the app returns from background or the system clock changes.

## 6.3 Database and settings architecture

- Enable Room schema export and version-controlled schema snapshots.
- Keep explicit migrations and tests.
- Do not introduce destructive fallback migrations.
- Review the serialized DataStore settings object for growth, serialization cost and failure handling.
- Consider moving growing relational/history collections into Room rather than indefinitely expanding one JSON preference document.
- Keep small user preferences in DataStore.
- Make settings serialization tolerant of missing older fields while preserving defaults.
- Version any persisted JSON format that requires compatibility handling.
- Add tests for old settings payloads and unknown/optional fields.

## 6.4 Refactor oversized files responsibly

The reference flags these files as large:

- `SettingsRepository.kt`.
- `GlassComponents.kt`.
- `BackupRepository.kt`.
- `Components.kt`.
- `WidgetUpdateCoordinator.kt`.
- `FirestoreSyncModels.kt`.

Split by cohesive responsibility, not arbitrary line count. Examples:

- Appearance/settings codecs and preference groups.
- Glass card, field, dialog, navigation and feedback components.
- Backup export, import, validation, encryption and restore orchestration.
- Widget data mapping and widget-specific presentation.
- Cloud models, serializers, field mappings and sync conflict handling.

Do not create excessive abstraction or move code without improving testability or comprehension.

## 6.5 Build and release optimization

- Inspect actual AGP/Kotlin/Gradle compatibility before changing dependencies.
- Remove unused version-catalog entries only after searching all source and build references.
- Enable Room schema export.
- Evaluate R8 minification and resource shrinking for release builds.
- Add/verify keep rules before enabling shrinking.
- Test Firebase, Room/KSP, Compose and serialization in a minified release build.
- Measure APK/AAB size before and after.
- Preserve signing configuration and existing secure build practices.
- Keep debug and release configurations distinct.
- Do not bundle unused large dependencies.

**Acceptance criteria:** Measured recomposition scope is reduced where expected, countdown remains accurate, database upgrades remain safe, and release optimization does not break reflection/generated-code-dependent functionality.

---

# 7. PHASE FIVE — APPLE-INSPIRED iOS 27-STYLE GLASS UI/UX REDESIGN

**Priority: P1. Redesign consistently, not screen by screen with unrelated styles.**

The application already has a custom Compose frosted-glass design system. Improve and standardize it rather than replacing it with a disconnected theme.

## 7.1 Visual direction

Create a premium, restrained, modern interface inspired by Apple's translucent glass design language, while remaining native Android and respectful of the application's Islamic purpose.

Desired qualities:

- Soft translucent layers.
- Carefully controlled background blur.
- Subtle edge highlights and thin translucent borders.
- Depth created through surface layering, not excessive shadows.
- Generous but efficient spacing.
- Large, refined corner radii.
- Clear type hierarchy.
- Calm neutral backgrounds.
- Restrained accent colours.
- Elegant Arabic typography.
- Smooth, purposeful transitions.
- Strong contrast and excellent readability.

Do not copy proprietary Apple assets, icons, system UI or exact layouts. Build an original Android design with a similar visual mood.

## 7.2 Glass materials

Standardize three reusable glass levels:

1. **Soft Mist:** Light translucency for regular cards, secondary surfaces and list groupings.
2. **Balanced Frost:** More visible blur and definition for hero cards, selected sections and navigation.
3. **Deep Crystal:** Stronger opacity and contrast for dialogs, bottom sheets, overlays and important actions.

For each material define:

- Light-mode surface and border.
- Dark-mode surface and border.
- OLED surface and border.
- Opacity range.
- Blur behaviour and fallback.
- Text/icon contrast requirements.
- Shadow/elevation treatment.
- Disabled and pressed states.

Do not assume all screens need live blur. Use static translucent surfaces when that is cheaper and visually sufficient. Support low-performance devices with a reduced-effects fallback.

## 7.3 Preserve and refine theme choices

Preserve the existing documented choices where they remain functional:

- System.
- Light.
- Dark.
- OLED black.
- Auto Solar.
- Scheduled dark mode.
- Warm Night tint.
- Warm Gold, Mosque Emerald and Night Sapphire accents.
- Android Dynamic Color where appropriate.
- Glass depth settings.
- Text scale settings.
- Reduced/off/full motion settings.
- High-contrast glass and colorblind-safe indicators.

Improve consistency. Do not create so many independent appearance controls that ordinary users cannot understand them. Provide sensible defaults and a live preview.

## 7.4 Colour and surface rules

- Keep backgrounds calm and unobtrusive.
- Use a neutral palette and one primary accent at a time.
- Preserve the application's warm, celestial character without allowing decorative gradients to obscure prayer times.
- Use accent colour for selection, key actions and meaningful status—not every icon or card.
- Use semantic success, warning and error colours with readable contrast.
- Support OLED black without turning all content into indistinguishable dark surfaces.
- Ensure translucent text has a reliable contrast backdrop.
- Avoid neon effects, heavy glow, excessive gold and oversaturated gradients.

## 7.5 Typography and icons

- Preserve Plus Jakarta Sans for general UI where appropriate.
- Preserve Amiri for Arabic headings and devotional Arabic content where its rendering is correct.
- Preserve JetBrains Mono/tabular numerals for clocks and counters where useful.
- Establish consistent title, section, body, label and caption scales.
- Improve Arabic line height and shaping; never squeeze Arabic text into unsuitable Latin metrics.
- Audit icon size, stroke weight, alignment and semantic meaning.
- Use one coherent icon family/style.
- Avoid emoji as primary navigation or action icons.
- Add useful accessibility descriptions.

## 7.6 Navigation and shell

Keep the five primary areas unless the audit justifies a change:

- Today.
- Qibla.
- Quran.
- Places.
- More.

Improve the navigation shell:

- Floating/translucent bottom navigation on compact widths.
- Refined navigation rail on larger widths.
- Clear selected state, label and icon.
- Smooth but restrained selection animation.
- Safe insets and gesture-navigation compatibility.
- No content hidden behind the bottom bar.
- Preserve Android Back and predictive Back.
- Prevent tab selection from unexpectedly resetting a user's scroll position or unfinished entry.
- Keep More searchable and organized instead of adding a new bottom tab for every feature.

## 7.7 Today dashboard redesign

Make Today the most polished and immediately useful screen.

### Header

- Show the current local date and clearly formatted Hijri date.
- Show active place/mosque.
- Provide a discreet way to change the active location.
- Add settings/access to dashboard customization without overcrowding the header.

### Next-prayer hero card

Display:

- Next prayer name in Arabic and the selected UI language.
- Large, high-legibility countdown.
- Adhan time.
- Iqamah time where available.
- Source badge: mosque timetable, manual override or calculated source.
- Active mosque/place.
- Clear `Not entered` state when a mosque time has not been supplied.
- A subtle progress indicator toward the next event.
- No misleading live countdown when schedule data is unavailable or stale.

### Five-prayer timeline

- Show all five obligatory prayers in chronological order.
- Clearly distinguish past, current/upcoming and next prayer.
- Show Adhan and Iqamah without confusing the two.
- Keep each row compact and touch-friendly.
- Expand for details and prayer action.
- Use icons/status labels that do not depend on colour alone.

### Supporting dashboard cards

Group and collapse relevant sections:

- Sunrise.
- Jumu'ah/Friday information.
- Suhoor/Iftar when applicable.
- Qasr travel advisory.
- Tahajjud and night thirds.
- Shortcuts to Qibla, Quran, Adhkar and Tasbih.
- Optional personal dashboard widgets.

Allow users to reorder, hide or collapse secondary cards. Keep the next prayer and main timetable prominent.

## 7.8 Qibla screen redesign

- Make the compass the focal point.
- Use a clean, well-calibrated dial with clear north and Qibla bearings.
- Display the Qibla angle and distance to the Kaaba.
- Show sensor confidence/calibration state.
- Make magnetic interference guidance easy to understand.
- Keep the level indicator visible but secondary.
- Make fullscreen mode immersive and readable.
- Ensure Sun/Moon overlays are clearly optional reference aids and do not imply sensor accuracy.
- Add camera AR guidance only if it can be implemented and tested using real device hardware; otherwise do not create a fake camera feature.

## 7.9 Quran screen redesign

- Present daily goal and current progress first.
- Make backlog and carryover understandable.
- Provide a clear Continue Reading action.
- Fix Continue Reading navigation so it selects the correct Juz, clears conflicting filters, expands the target Surah and scrolls to the target item.
- Keep search, Juz filters, Surah filters, bookmarks and notes accessible.
- Make large Surah/Ruku lists efficient with lazy rendering.
- Preserve historical ledger corrections and explain them.
- Distinguish tracking completion from actual Quran text display.
- Do not claim a Quran reader exists unless verified Arabic text is actually included and rendered.

## 7.10 Places and mosque management redesign

- Separate Saved Places and Mosques clearly.
- Show the active selection prominently.
- Explain manual, temporary and automatic selection modes.
- Display temporary override expiration.
- Improve mosque timetable editing with grouped forms and clear validation.
- Use a structured weekly/date-range/override editor.
- Provide a preview before saving/importing.
- Keep advanced options behind progressive disclosure.
- On tablets/expanded widths, consider a master-detail mosque list/editor layout.

## 7.11 More screen redesign

Organize features into clear groups:

- Prayer and mosque.
- Quran.
- Devotional tools.
- Calendar and fasting.
- Zakat and charity.
- Notifications and system integration.
- Data, backup and privacy.
- Appearance and application settings.

Requirements:

- Searchable tool list.
- Pinned favourites.
- Clear descriptions.
- Consistent icons.
- No duplicate shortcuts.
- Show important reliability warnings without making the entire screen feel alarming.

## 7.12 Dialogs, sheets, buttons and forms

- Standardize primary, secondary and destructive button styles.
- Make primary actions obvious.
- Use bottom sheets for quick, contextual actions.
- Use dialogs for genuinely important decisions.
- Show loading, success and failure states.
- Validate forms inline with specific explanations.
- Preserve entered text when validation fails.
- Make destructive actions require clear confirmation and provide Undo where practical.
- Avoid unnecessary confirmation for harmless actions.
- Keep all touch targets at least 48dp.

## 7.13 Motion and performance

- Use motion to clarify state changes, not decorate every interaction.
- Use short, consistent transitions.
- Add tasteful card expansion and selection feedback.
- Keep countdown updates visually calm.
- Respect system animation scale and app Reduce Motion settings.
- Avoid animating expensive blur layers every frame.
- Stop unnecessary animations when screens are not visible.
- Test on lower-performance devices.

## 7.14 Accessibility and responsive layouts

- Verify TalkBack announcements and focus order.
- Respect Android font scaling; do not rely only on a few fixed presets.
- Test large text without clipping.
- Maintain high contrast on all glass surfaces.
- Support colorblind-safe states.
- Preserve RTL and verify actual Arabic/Urdu alignment.
- Use semantic headings, labels and descriptions.
- Ensure keyboard/focus interactions where applicable.
- Test compact phones, larger phones, tablets and landscape layouts.
- Avoid stretching a phone layout across a tablet width.

**Acceptance criteria:** Screens share a coherent design system; Today prioritizes the next prayer and schedule; text remains readable in every theme; reduced effects work; accessibility and responsive layouts pass; and glass effects do not cause noticeable performance regression.

---

# 8. PHASE SIX — NAVIGATION, ONBOARDING AND FEATURE DISCOVERABILITY

## 8.1 Onboarding improvements

Keep the existing guided onboarding but make it simpler and more resilient.

- Explain the app's core promise: mosque schedules take priority when configured; calculated timings are an explicit fallback.
- Let the user choose manual location or offline city before asking for GPS access.
- Explain why location permission is useful before requesting it.
- Let users skip optional features such as background location, cloud sync and Auto-DND.
- Allow mosque timetable setup to be completed later.
- Show a summary of calculation settings and selected mosque/location.
- Provide a clear way to review or change choices later.
- Add a restore entry point near the beginning for users moving to a new device.
- Allow local backup restore before requiring cloud sign-in.
- If Google restore is offered, explain that it requires signing in and enabling cloud data.
- Do not block use of the core app because onboarding steps were skipped.

## 8.2 Universal search

Consider a global search entry point for:

- App settings.
- Mosque profiles.
- Saved places.
- Prayer history entries.
- Quran Surahs/Juz/Ruku/bookmarks.
- Personal Du'as.
- Devotional tools.

Requirements:

- Search local data only unless the user explicitly invokes an external feature.
- Respect the user's language and Arabic text.
- Do not expose private records to cloud services.
- Provide clear empty and no-result states.
- Navigate to the correct record/screen when selected.

## 8.3 Feature discovery

- Add first-use tips only where genuinely useful.
- Let users dismiss tips permanently.
- Provide contextual help for advanced calculation, geofence and backup options.
- Avoid repeated onboarding pop-ups.
- Explain advanced settings in simple language.

---

# 9. PHASE SEVEN — LOCALIZATION AND INTERNATIONALIZATION

The project reference states that only a limited number of strings are currently extracted and that much of the UI remains hardcoded English. Fix this systematically.

## 9.1 Resource extraction

- Move user-visible hardcoded strings into Android string resources.
- Include screens, dialogs, menu items, snackbars, notifications, widgets, errors, onboarding and accessibility labels.
- Use plurals for counts where appropriate.
- Use formatted resources safely.
- Do not concatenate translated fragments in ways that break grammar.
- Keep developer-only logs separate from user-visible strings.

## 9.2 Languages

Prepare complete resource sets for:

- English.
- Urdu.
- Arabic.

Do not deliver a partially translated interface while claiming full localization. Identify untranslated strings and provide an accurate completion status.

## 9.3 RTL and formatting

- Verify layout direction for Urdu and Arabic.
- Use start/end rather than left/right layout assumptions.
- Verify Arabic shaping and line wrapping.
- Support appropriate numeral preferences.
- Keep time formatting consistent with 12/24-hour settings.
- Ensure Hijri and Gregorian date labels remain unambiguous.
- Test mixed Arabic/Latin text and numerals.
- Verify widget RTL layouts as well as in-app screens.

---

# 10. PHASE EIGHT — EXISTING FEATURE ENHANCEMENTS

Do not implement these until P0 issues and core redesign work are stable.

## 10.1 Prayer history and reflection

- Improve weekly and monthly summaries.
- Add gentle, non-judgmental reflections based only on records the user chose to enter.
- Avoid shaming language, guilt-based notifications or assumptions about missed prayers.
- Let users understand how streaks are calculated.
- Let users correct historical records safely.
- Keep Qada as a separate concept from normal prayer completion history.
- Add export and privacy controls.

## 10.2 Mosque timetable tools

- Add timetable revision history.
- Compare two versions before applying changes.
- Duplicate an existing mosque profile.
- Add bulk editing for repeated schedules.
- Improve CSV column mapping and preview.
- Validate time formats and date ranges.
- Warn about missing or expired schedule entries.
- Add QR sharing/import for mosque profiles using a versioned, validated file payload.
- Never overwrite an existing mosque profile without explicit user approval.

## 10.3 Quran tracker usability

- Fix Continue Reading navigation.
- Improve search auto-expand and scroll-to-target behaviour.
- Add clear reading-position information.
- Improve Ruku correction history visibility.
- Add more useful Khatam planning summaries.
- Keep tracking functionality distinct from a full Quran reader.

## 10.4 Zakat and Fidyah

- Add a currency code to saved snapshots if multi-currency support is implemented.
- Support the user's chosen currency formatting.
- Allow duplicating last year's snapshot as an editable starting point.
- Show the entered Gold/Silver price and the date it was recorded.
- Explain Nisab selection and calculation assumptions.
- Show all calculation steps and arithmetic.
- Preserve old snapshots as historical values rather than silently recalculating them using new prices.
- Clearly describe the calculator as a tool based on configurable assumptions, not a substitute for a qualified religious ruling.
- Verify jurisdiction- and methodology-specific assumptions before adding them.

## 10.5 Offline city catalogue

- Expand coverage where reliable coordinates and timezones are available.
- Add city aliases and alternate spellings.
- Support country and region filtering.
- Handle timezone mismatch warnings.
- Keep manual coordinates as a fallback.
- Do not add unverified coordinates or imply an offline catalogue is complete worldwide.

## 10.6 Widgets and notifications

- Add optional per-widget configuration.
- Let users choose active mosque/place where appropriate.
- Let users choose compact/full schedule, Hijri display and Iqamah display where supported.
- Match widget accent/theme to the user's preferences while respecting Android RemoteViews limitations.
- Improve ongoing countdown progress and quick actions where the Android API permits.
- Keep notification actions accessible and reliable.
- Do not update widgets excessively.

## 10.7 Jumu'ah and Friday workflow

- Surface a Friday checklist from the Friday/Jumu'ah card.
- Use the existing persisted checklist data if it is still valid.
- Clearly reset or scope checklist items by the correct Friday date.
- Offer optional reminders.
- Do not present personal checklist items as universally obligatory religious requirements.

---

# 11. PHASE NINE — NEW FEATURE ROADMAP

These are optional product expansions. Prioritize them by user benefit, offline feasibility, maintenance cost and religious-content verification.

## 11.1 High-value additions

### A. Ramadan dashboard

- Dedicated Ramadan mode that can be enabled automatically or manually.
- Current Ramadan day, using the selected Hijri source and offset.
- Suhoor and Iftar countdowns based on the correct local timetable.
- Clear source labels for calculated versus mosque-provided information.
- Full-month Ramadan timetable.
- Printable/exportable schedule.
- Planned/completed fasting journal.
- Separate Qada fasting records.
- Optional last-ten-nights personal goals and reminders.
- Clear warnings when local moon-sighting conventions differ.

### B. Monthly timetable PDF

- Generate printable monthly prayer schedules using the existing timetable resolution rules.
- Include mosque name, place, timezone, source and date range.
- Support calculated schedules and user-provided mosque schedules.
- Support Ramadan Suhoor/Iftar details where configured.
- Provide a preview before saving/sharing.
- Generate PDFs locally using an Android-supported document-generation mechanism.
- Do not fabricate missing mosque times.

### C. Mosque QR sharing

- Generate a QR code or share package for an individual mosque profile and selected schedule.
- Include schema version and export metadata.
- Validate imported fields and ranges.
- Show a preview before import.
- Import as a new profile by default.
- Ask explicitly before merging or replacing.
- Do not embed personal prayer history or private user data in a public mosque QR payload.

### D. Full Quran reading mode — optional major feature

The current documented application is a Ruku progress tracker and does not currently store/render the full Quran text. Treat a full Quran reader as a separate, carefully scoped feature.

- Use verified, complete Arabic Quran text from a trustworthy source with suitable licensing/usage permissions.
- Record source and edition attribution.
- Do not generate or paraphrase Quran text using an LLM.
- Validate verse ordering, surah names, verse counts and text integrity.
- Support offline reading after content is included/downloaded.
- Keep Arabic typography, line spacing and reading navigation excellent.
- Add translation and Tafsir only from verified, properly attributed resources.
- Add bookmarks at Ayah level.
- Remember reading position.
- Keep Quran text and translation versions distinguishable.
- Add optional audio only from appropriately licensed/attributed content.
- Make audio availability and storage size explicit.
- Do not make core tracking depend on downloading Quran content.

### E. Devotional routine builder

- Create custom multi-step Dhikr routines.
- Support custom phrases, target counts and optional interval reminders.
- Allow users to reorder routine steps.
- Track progress locally.
- Provide quiet haptic feedback options.
- Preserve user-created routines in backup/restore.
- Keep citations/references attached to catalog Dhikr where verified.

### F. Wear OS companion — separate optional expansion

- Consider a separate Wear OS module only after the phone application is stable.
- Reuse pure Kotlin domain calculations where possible.
- Display next prayer and countdown.
- Provide a supported Qibla summary where watch hardware allows.
- Make data freshness clear.
- Avoid promising exact alarm behaviour that the watch platform cannot guarantee.
- Do not destabilize the phone app to add watch support.

## 11.2 Additional optional improvements

- Custom dashboard editor.
- Favourite tools and pinned shortcuts.
- Prayer schedule comparison.
- Mosque favourites.
- Personal prayer reminder profiles.
- Prayer time change alerts.
- Fasting journal and Qada fast tracker.
- Du'a collections and search.
- Optional offline pronunciation audio for devotional text.
- Custom Tasbih appearance and multi-step routines.
- Annual Zakat review reminder.
- Optional biometric app lock.
- Sensitive-content privacy mode.
- Backup reminder.
- More flexible theme presets.
- Additional widget configuration.

For every new feature, define its data model, persistence, backup/sync behaviour, offline behaviour, permission needs, UI states, accessibility, tests and deletion behaviour before implementation.

---

# 12. RELIGIOUS CONTENT AND CALCULATION INTEGRITY

This application serves a religious use case. Accuracy and transparency are more important than adding impressive-looking functionality.

- Never fabricate prayer times, Quran text, Hadith, Adhkar, Du'a references, religious event dates or jurisprudential claims.
- Verify any newly introduced religious content against a reliable source and preserve its attribution.
- Distinguish calculation conventions from mosque-entered timetables.
- Explain calculation settings in accessible language.
- Do not imply that one Sunni calculation preset is universally accepted.
- Keep user-configured Asr shadow factor and other calculation preferences visible.
- Clearly identify the Hijri calendar source and local adjustment.
- Treat moon-sighting dates and calculated dates as potentially different conventions.
- Keep Qasr advisory logic configurable and avoid presenting an advisory banner as a binding ruling.
- Explain assumptions behind Zakat, Nisab, Fidyah and Kaffarah calculations.
- Do not invent a universal rule where recognized differences exist.
- Do not label a fasting day as completed unless the user records it.
- Do not automatically infer a missed or performed prayer from the passage of time.
- Use respectful, non-judgmental language.
- When content is uncertain or source material is missing, say so and do not present it as verified.

---

# 13. TESTING AND QUALITY ASSURANCE REQUIREMENTS

A feature is not complete merely because it compiles. Add meaningful tests at the correct level.

## 13.1 Prayer calculation tests

- All supported calculation presets.
- Fajr/Isha angles and intervals.
- Asr shadow factors.
- High-latitude rules.
- Prayer offsets and rounding.
- Multiple geographic locations.
- Timezone changes.
- Daylight-saving transitions where relevant.
- Midnight and date-boundary behaviour.
- Sunrise and Maghrib boundaries.
- Mosque schedule precedence.
- Manual override precedence.
- Missing Adhan/Iqamah values.
- Expired or overlapping date ranges.
- Travel-calculated fallback.

## 13.2 Location tests

- No permission.
- Approximate permission.
- Precise permission.
- Stale location fix.
- Poor accuracy.
- Geofence entry/exit.
- Boundary hysteresis.
- Dwell requirements.
- Multiple nearby mosques.
- Temporary override expiration.
- Manual selection precedence.
- Timezone mismatch.
- Offline city fallback.

## 13.3 Alarm/notification tests

- All prayer reminder event types.
- Adhan and Iqamah toggles.
- Per-prayer and per-mosque settings.
- Pre-prayer offsets.
- Snooze.
- Custom audio missing/revoked.
- DND save and restore.
- Reboot recovery.
- Time/timezone change.
- Long idle and schedule horizon replenishment.
- Exact alarm permission unavailable.
- Notification permission unavailable.
- Alarm cancellation and revision changes.
- Duplicate scheduling prevention.

## 13.4 Backup and database tests

- Every Room migration from every supported old schema.
- Older DataStore settings payloads.
- Plain JSON export/import.
- Encrypted backup export/import.
- Incorrect password.
- Corrupt JSON.
- Corrupt authentication tag.
- Unsupported schema version.
- Large backup.
- Duplicate records.
- Merge and Replace.
- Restore rollback after failure.
- Low-storage and file-I/O failure.
- Auto-backup concurrency and retention.

## 13.5 Cloud/security tests

- Authentication state transitions.
- Sign-out.
- Owner-only reads and writes.
- Cross-user denial.
- Field whitelist.
- Timestamp validation.
- Deletion tombstone propagation.
- Offset-only preference update.
- Offline edits and reconnect.
- Conflict resolution.
- Partial failure/retry.
- Idempotent repeated sync.

## 13.6 UI/UX and accessibility tests

- Light/dark/OLED/warm-night themes.
- All accent presets.
- Reduced transparency/high-contrast glass.
- Reduce Motion and system animation scale zero.
- Compact phone, large phone and tablet.
- Portrait and landscape where supported.
- Large Android font sizes.
- TalkBack labels and focus order.
- Urdu/Arabic RTL.
- Long localized strings.
- Dialog and sheet keyboard/focus behaviour.
- Bottom navigation and gesture insets.
- Empty, loading, error and success states.
- No content obscured by system bars or navigation.

## 13.7 Physical-device verification

The code reference explicitly notes that some features need manual/emulator/physical-device verification. Maintain a device verification checklist for:

- Live Play Services geofences.
- Credential Manager Google Sign-In UI.
- Firebase synchronization.
- OEM alarm delivery and battery restrictions.
- Exact alarm access behaviour.
- Notification sound and TTS playback.
- DND permission and restoration.
- Sensor behaviour and Qibla calibration.
- Widgets and Quick Settings tile.
- App update and reboot behaviour.

Clearly label tests that were not possible in the current environment. Do not claim a physical-device test was completed when only a JVM test ran.

---

# 14. IMPLEMENTATION ORDER AND PHASE GATES

Follow this order. Do not jump to optional features while P0 data/reliability issues remain unresolved.

| Phase | Scope | Priority | Exit condition |
|---|---|---|---|
| 0 | Repository audit and baseline | Required first | Baseline report, build/test status and confirmed issue list |
| 1 | Firestore deletion, dirty checking and conflict safety | P0 | Deletions/offset updates tested and no record resurrection |
| 2 | Prayer alarm lifecycle, location and DND reliability | P0 | Scheduling lifecycle verified; system limitations explained |
| 3 | Backup, restore, encryption and privacy | P0 | Safe imports, restore rollback and verified backup workflow |
| 4 | Compose state/performance and architecture | P1 | Measured improvements without regressions |
| 5 | Glass design system and core navigation redesign | P1 | Consistent design applied to primary screens |
| 6 | Onboarding, search, localization and accessibility | P1 | Core flows usable and localization status documented |
| 7 | Improvements to existing features | P2 | Selected enhancements tested and documented |
| 8 | New feature expansions | P2/P3 | Each feature has complete data, UI, offline and test coverage |
| 9 | Release readiness and final audit | Required | Verified release build, regression results and known-limitations report |

### Gate rule

Do not mark a phase complete if its exit condition is not met. If the environment prevents verification, mark the phase **implemented but not fully verified** and list the exact manual checks required.

---

# 15. REQUIRED DELIVERABLES

Maintain or create the following documentation in the existing repository's preferred location. Do not duplicate files if equivalent maintained documents already exist.

1. **`agent.md`** — Updated codebase reference with current architecture, features, routes, data models and build/test instructions.
2. **`docs/IMPROVEMENT_AUDIT.md`** — Confirmed issues, risks, severity, evidence, affected files and resolution status.
3. **`docs/IMPLEMENTATION_CHANGELOG.md`** — Phase-by-phase summary of important changes.
4. **`docs/TESTING_MATRIX.md`** — Automated and physical-device testing status.
5. **`docs/DATA_SYNC_POLICY.md`** — What is local, synchronized, backup-only and how deletion/conflicts work.
6. **`docs/BACKUP_RESTORE_FORMAT.md`** — Backup schema, encryption envelope, compatibility and recovery behaviour.
7. **`docs/PRAYER_TIME_BEHAVIOUR.md`** — Source precedence, calculation fallback, mosque schedule semantics and time-honesty rules.
8. **`docs/PRIVACY_AND_PERMISSIONS.md`** — Permission rationale, local/cloud data boundaries and privacy controls.
9. **Screenshots or screen recordings** of the redesigned core flows if the environment supports them. Do not fabricate screenshots.

Update the documentation as the implementation changes. Do not write documentation that claims unimplemented functionality exists.

---

# 16. FINAL ACCEPTANCE CHECKLIST

The project is ready for release review only when the following have been addressed or explicitly documented as unverified.

## Product correctness

- [ ] Existing core features remain available.
- [ ] Mosque timetable precedence is preserved.
- [ ] Blank mosque times remain `Not entered`.
- [ ] Prayer completion is never inferred.
- [ ] Calculation source is visible and understandable.
- [ ] Hijri source and offset are transparent.
- [ ] Religious content has reliable attribution where applicable.

## Data and cloud

- [ ] Firestore deletion resurrection is fixed.
- [ ] Reminder offset-only edits synchronize.
- [ ] Sync conflicts have deterministic handling.
- [ ] Sync is idempotent.
- [ ] Local-only and cloud-synced data are clearly distinguished.
- [ ] Cross-user Firestore access is denied.
- [ ] Sign-out and cloud deletion behaviour are tested.

## Alarms and location

- [ ] Three-day scheduling horizon has been verified and safely replenishes, or a tested replacement has been implemented.
- [ ] Reboot and time/timezone changes are handled.
- [ ] Exact-alarm and notification permission limitations are visible.
- [ ] DND restoration is safe.
- [ ] Location switching is explainable and respects manual overrides.
- [ ] Offline/manual location still works.

## Backup and privacy

- [ ] Automatic backup does not depend only on app opening.
- [ ] Backup integrity is validated.
- [ ] Encrypted backup round-trip is tested.
- [ ] Replace creates a safety backup.
- [ ] Failed restore cannot leave partial/corrupt data.
- [ ] Local and cloud deletion controls are clear.
- [ ] Sensitive data is excluded from logs.

## Performance and maintainability

- [ ] Global state subscriptions have been reviewed and scoped appropriately.
- [ ] Countdown updates do not needlessly recompose unrelated screens.
- [ ] Room schemas are exported and migrations tested.
- [ ] Release shrinking is tested if enabled.
- [ ] Unused dependencies are removed only after verification.
- [ ] No unintended secrets or signing changes exist.

## UI/UX and accessibility

- [ ] Today dashboard is clear and useful at a glance.
- [ ] Glass surfaces have readable contrast.
- [ ] Light, dark and OLED modes work.
- [ ] Reduce Motion and reduced-effects modes work.
- [ ] Navigation is consistent and responsive.
- [ ] Arabic/Urdu RTL has been tested.
- [ ] Large text and TalkBack have been tested.
- [ ] No controls are decorative or non-functional.

## Release and documentation

- [ ] Debug build passes.
- [ ] Relevant automated tests pass.
- [ ] Release build has been tested.
- [ ] Physical-device checks are clearly recorded.
- [ ] `agent.md` reflects the actual current project.
- [ ] Known limitations and unverified behaviours are documented.

---

# 17. REQUIRED FINAL REPORT FROM THE CODING AGENT

At the end of the work, return a structured report containing:

1. **Executive summary:** What materially improved.
2. **Issues fixed:** Each confirmed defect, its cause and the fix.
3. **Files changed:** Grouped by feature/phase, with a short reason.
4. **Features added or improved:** Only actual implemented functionality.
5. **UI/UX changes:** Screens and shared components redesigned.
6. **Data and migration changes:** Database schema versions, migrations and compatibility notes.
7. **Cloud changes:** Firestore schema/rules changes and sync behaviour.
8. **Security/privacy changes:** Permissions, encryption, logging and user controls.
9. **Tests run:** Exact commands/test suites and actual pass/fail results.
10. **Build status:** Debug/release status and any warnings.
11. **Manual device checks:** What was verified physically and what remains unverified.
12. **Known limitations:** Honest list of incomplete or blocked work.
13. **Next recommended phase:** The next highest-value task, based on remaining risk.

Never say "everything is working perfectly" without evidence. Report failures honestly.

---

# 18. EXECUTION COMMAND — START WORK NOW

Start with **Phase Zero: Repository Audit and Baseline**.

Do not respond with only a plan or a list of suggestions. Inspect the existing project, identify the actual relevant files, build and test the current baseline where possible, and create the audit report. Then proceed to the highest-priority confirmed P0 fixes in the order defined above.

Work directly in the existing repository. Preserve the user's data, package identity, signing setup, offline-first behaviour, mosque timetable precedence and all existing working functionality. Make changes incrementally, test them, update documentation and report the actual results.

When a phase is too large for one safe implementation pass, complete the highest-priority self-contained part, record the remaining work precisely and continue with the next safe task. Do not substitute fake functionality, placeholders or unsupported claims for implementation.

**The goal is a dependable, polished, privacy-conscious and genuinely useful Namaz Times application—not merely a larger codebase or a visually attractive prototype.**
