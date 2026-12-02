# Backup & Restore Format

Namaz Times uses a portable JSON backup format and an optional AES-256-GCM passphrase-encrypted wrapper.

## Plain JSON Format (`schemaVersion = 1`)

- `schemaVersion`: integer `1`
- `app`: string `"Namaz Times"`
- `exportedAt`: ISO-8601 UTC timestamp
- `settings`: JSON object serialized by `SettingsRepository.encode(...)`
- Entity arrays:
  - `places` (`SavedPlaceEntity`)
  - `mosques` (`MosqueProfileEntity`)
  - `schedules` (`MosqueScheduleEntity`)
  - `entries` (`ScheduleEntryEntity`)
  - `overrides` (`ManualOverrideEntity`)
  - `reminderPreferences` (`ReminderPreferenceEntity`)
  - `history` (`PrayerHistoryEntity`)
  - `qada` (`QadaRecordEntity`)
  - `quranSessions` (`QuranSessionEntity`)
  - `quranGoals` (`QuranGoalEntity`)
  - `zakatSnapshots` (`ZakatSnapshotEntity`)

No audio binaries, API secrets, or executable code are ever exported or imported.

## Encrypted Envelope (`.namaz.enc.json`)

Implemented in `com.example.data.repository.BackupCrypto`:
- `format`: `"namaz-times-encrypted-backup"`
- `version`: `1`
- `kdf`: `"PBKDF2WithHmacSHA256"` (`iterations`: `120000`, 256-bit AES key)
- `cipher`: `"AES/GCM/NoPadding"` (16-byte random salt, 12-byte random IV, 128-bit GCM auth tag)
- `salt`, `iv`, `ciphertext`: Base64-encoded payloads

Wrong passphrases or modified ciphertext fail GCM tag authentication cleanly with no partial write.

## Import Modes, Safety Snapshots & Rollback

Implemented in `com.example.data.repository.BackupRepository.importWithOutcome(...)`:

1. **Validation**: Structural JSON validation (`preview(...)`) and—for Replace mode—`settingsRepository.validateEncoded(...)` run **before** any safety backup or database write.
2. **Pre-Replace Safety Snapshot**: Replace mode exports current state into `files/safety_backups/namaz-times-safety-<timestamp>.json` via a `.tmp` staging write + readback verification + atomic move (retaining the latest 3). Replace aborts immediately without modifying live tables if writing/verifying the safety snapshot fails.
3. **Transactional Write & Compensating Rollback**: All Room inserts/deletes run inside `database.withTransaction`. On Replace, if applying DataStore settings fails after Room commits, `BackupRepository` runs a compensating rollback restoring both Room (from the pre-Replace JSON snapshot) and previous `AppSettings`.
4. **Structured Outcome (`BackupRestoreOutcome`)**:
   - **Merge**: Keeps existing local records beside imported ones and skips overwriting `AppSettings` (explicitly listed in `skippedCategories`).
   - **Replace**: Clears existing Room tables before importing and applies validated `AppSettings`.

## Automatic Rolling Snapshots & Periodic Job

- Storage location: app-private `files/auto_backups/auto-backup-<timestamp>.json` (up to 3 retained).
- Atomic staging (`AutoBackupManager`): writes to `.tmp`, verifies JSON with `BackupRepository.preview(...)`, moves atomically (`ATOMIC_MOVE` with `renameTo` fallback), and prunes older snapshots **only after verification succeeds**. Failed snapshots never corrupt or delete existing snapshots.
- Scheduling (`com.example.backup.AutoBackupJobService` / `AutoBackupScheduler`): Android `JobScheduler` (`JOB_ID_AUTO_BACKUP = 7102`, persisted across reboots, requires battery not low, `KEEP` reschedule check unless interval changed; canceled cleanly when disabled).
- Error surfacing: `AppSettings.lastAutoBackupError` records failure reasons and displays an inline warning banner in `BackupScreen`.
