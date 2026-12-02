# Namaz Times — Data & Cloud Synchronization Policy

> Accurately documents what is stored on-device, what is included in backups, and what is synchronized with Cloud Firestore when a user explicitly signs in with Google.

---

## 1. Local-First Core Guarantee
- **Offline-first:** All prayer schedules, mosque timetables, overrides, location modes, Qibla, Quran progress, prayer logs, Qada, Adhkar, Tasbih, 99 Names, Ramadan/Fasting logs, Devotional Routines, Zakat calculators, PDF exports, and QR mosque bundles work with **zero network access** and **no Google account**.
- **Optional Cloud Sync:** Cloud synchronization is strictly opt-in via Google Sign-In (`CredentialManager` + Firebase Auth) scoped under `/users/{uid}/...` in Firestore (`firestore.rules` enforces owner-only reads/writes and strict field whitelists).

---

## 2. Field-by-Field Synchronization & Backup Matrix

| Data Category | Local Storage | Cloud Sync (Opt-in Google Sign-In) | Encrypted / JSON Backup | User Control & Notes |
|---|---|---|---|---|
| **Mosque Profiles** (`mosques`) | Room (`mosque_profiles`) | **Synced** | **Included** | User-created timetables & notes; tombstoned on delete |
| **Mosque Schedules & Entries** (`mosqueSchedules`) | Room (`mosque_schedules`, `mosque_schedule_entries`) | **Synced** | **Included** | Fixed, weekday, date-range & Jumu'ah times; blank times remain `Not entered` |
| **Date-Specific Overrides** (`mosqueOverrides`) | Room (`manual_overrides`) | **Synced** | **Included** | Includes `updatedAt` & tombstones |
| **Reminder Preferences** (`reminderPrefs`) | Room (`reminder_preferences`) | **Synced** | **Included** | Syncs `adhanEnabled`, `iqamahEnabled`, `preAdhanMinutes`, `preIqamahMinutes`, `soundMode` |
| **Custom Notification Audio URI** (`customSoundUri` / `customAdhanUri`) | Local URI / Settings | **Device-local ONLY** | Metadata only | File/content URIs are not portable across devices. Receiving device preserves its local URI or prompts user to pick a replacement sound if `CUSTOM_AUDIO` is selected without a local URI |
| **Saved Places** (`places`) | Room (`saved_places`) | **Synced** | **Included** | Geofence metadata, radius, timezone, linked mosque ID |
| **Prayer Completion Logs** (`prayerLogs`) | Room (`prayer_history`) | **Synced** | **Included** | Explicit user logs only; never inferred from clock |
| **Qada Makeup Records** (`qadaRecords`) | Room (`qada_records`) | **Synced** | **Included** | Separate makeup ledger |
| **Quran Ruku Sessions & Corrections** (`quranSessions`) | Room (`quran_sessions`) | **Synced** | **Included** | Includes correction ledger records & reasons |
| **Quran Ruku Bookmarks & Notes** (`quranBookmarks`) | DataStore (`AppSettings`) | **Synced** | **Included** | Tombstoned when both bookmark and note are cleared |
| **Personal Du'a Journal** (`duaJournal`) | DataStore (`AppSettings`) | **Synced** | **Included** | Includes `isFavorite` edits with updated timestamps & tombstones |
| **Zakat Snapshots** (`zakatSnapshots`) | Room (`zakat_snapshots`) | **Synced** | **Included** | Historical annual snapshots preserved verbatim |
| **Core Preferences** (`profile/settings`) | DataStore (`AppSettings`) | **Synced (subset)** | **Included (all)** | Syncs `themeMode`, `use24HourClock`, calculation preset/Asr/high-lat, Hijri source/offset, `snoozeMinutes`, `qasrThresholdKm`, `manualTravelMode`, `homePlaceId`, Zakat/Fidyah defaults, `remindersEnabled` |
| **Appearance Studio Extensions** | DataStore (`AppSettings`) | **Device-local ONLY** | **Included** | Accent preset, OLED/scheduled dark/warm night, glass depth, sky backdrop, text scale, reduce motion, colorblind markers |
| **Tasbih Counters & Custom Presets** | DataStore (`AppSettings`) | **Device-local ONLY** | **Included** | Active counter, rounds, 30-day counts, lifetime count, custom presets |
| **Adhkar Daily Progress** | DataStore (`AppSettings`) | **Device-local ONLY** | **Included** | Daily morning/evening/after-Salah counts |
| **99 Names Flashcard Progress** | DataStore (`AppSettings`) | **Device-local ONLY** | **Included** | Studied names set |
| **Fasting, Taraweeh, Last-10 & Jumu'ah Logs** | DataStore (`AppSettings`) | **Device-local ONLY** | **Included** | `fastingDates`, `ramadanTaraweehDates`, `ramadanTaraweehRakaat`, `ramadanLastTenDeeds`, `jumuahCheckedIds` |
| **Custom Devotional Routines** | DataStore (`AppSettings`) | **Device-local ONLY** | **Included** | `devotionalRoutines` definitions and daily `routineCompletedSteps` |
| **Active GPS / Last Coordinates / Diagnostics** | DataStore (`AppSettings`) | **Device-local ONLY** | Active mode prefs only | Raw GPS fix coordinates and diagnostic counters are never uploaded unless explicitly saved in a Place |
| **Deletion Tombstones** (`tombstones`) | Room (`sync_tombstones`) + DataStore maps | **Synced** | Not needed | Propagates deletes across devices without resurrection |

---

## 3. Deletion Tombstones & Conflict Resolution Rules

### Supported Tombstoned Record Types
`PLACE`, `MOSQUE`, `SCHEDULE`, `OVERRIDE`, `REMINDER_PREF`, `PRAYER_LOG`, `QADA`, `QURAN_SESSION`, `QURAN_BOOKMARK`, `DUA`, `ZAKAT_SNAPSHOT`.

### How Deletions Survive Offline & Propagate Across Devices
1. **Local Delete Offline/Online:** Deleting any supported record inside its repository runs inside an atomic transaction (Room `withTransaction` or DataStore `edit`), recording a `SyncTombstoneEntity` (or DataStore tombstone map entry for Du'as & Quran Bookmarks) with `deletedAtMillis = now` and `syncedAtMillis = null`.
   - Deleting a **Mosque** records tombstones for the Mosque **and** its child `SCHEDULE`, `OVERRIDE`, and `REMINDER_PREF` rows before cascade deletion.
   - Deleting a **Quran Surah Ruku** records tombstones for all matching `QuranSessionEntity` IDs before removing them.
2. **Tombstone vs Edit Precedence (Deterministic LWW):**
   - If an active record's `updatedAt` / edit timestamp is **strictly newer** than the tombstone (`activeTs > deletedAtMillis`), the edit revives the record and removes the obsolete tombstone.
   - If `deletedAtMillis >= activeTs` (the deletion happened after or simultaneously with the last edit), the record is **deleted locally and remotely**, and the tombstone stays active.
3. **Batch Commits & Retention:**
   - Cloud writes and deletes execute in Firestore batches (`<= 400` operations per batch).
   - Local tombstones are marked `syncedAtMillis = now` **only after** the Firestore batch containing them commits successfully.
   - Synced Room tombstones are retained for **90 days** (`TOMBSTONE_RETENTION_MILLIS`) so offline secondary devices can receive deletions, then pruned locally.
4. **Foreign-Key Integrity:**
   - Reconciliation runs **Mosques** before **Schedules**, **Manual Overrides**, **Reminder Preferences**, and **Saved Places**, ensuring orphaned remote child records whose parent Mosque was deleted are never inserted into Room.

---

## 4. Custom Notification Audio & Mosque Share Non-Contamination
- Android `content://` and `file://` audio URIs granted via the system file picker are scoped to the originating device/package permissions. `FirestoreSyncModels` preserves an existing local URI on the target device and flags `customAudioNeedsReplacement` when a synced `CUSTOM_AUDIO` mode lacks a local URI.
- Offline Mosque QR/JSON exports (`MosqueRepository.exportMosqueJson`) contain **only** the public mosque profile, schedule rules, and entered prayer entries—never personal prayer history, bookmarks, du'as, or device coordinates outside the mosque form.
