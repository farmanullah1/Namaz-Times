# Privacy & Permissions Policy (Namaz Times)

Namaz Times is local-first by default. All user data, schedules, logs, and backups remain on the device unless the user explicitly triggers Google Cloud Sync or exports a backup file.

## Data Storage & Isolation

- **Structured worship & place data**: Stored locally in Room (`namaz_times.db`).
- **Preferences & devotional tools**: Stored locally in Jetpack DataStore (`namaz_settings`).
- **Automatic & safety backups**: Stored inside private app storage (`files/auto_backups` and `files/safety_backups`); no broad external storage permissions (`READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`) are requested.
- **No analytics, ads, or telemetry**: Zero advertising SDKs, analytics SDKs, or background location history trails.
- **Separate Data Erasure**:
  - **Delete all local data on this device** (`PrivacySettingsScreen` -> `deleteAllLocalData()`): Cancels armed `AlarmManager` prayer alarms, restores any app-owned DND state, cancels live countdown notifications, removes geofences, clears all Room tables, resets local DataStore preferences, deletes local rolling/safety backups, and disables auto-backup scheduling—**leaving optional Google Cloud sync documents untouched**.
  - **Delete Google Cloud backup data** (`PrivacySettingsScreen` -> `deleteAllCloudData()`): Deletes all documents under `users/{uid}/...` in Cloud Firestore—**leaving all local device records untouched**.

## On-Device Privacy Controls

Implemented in `com.example.privacy.AppLockManager`, `MainActivity`, `PrivacySettingsScreen`, `PrayerNotificationFactory`, and `OngoingCountdownNotifier`:

1. **App Lock (`appLockEnabled`)**:
   - Uses AndroidX `BiometricPrompt` (`BIOMETRIC_WEAK or DEVICE_CREDENTIAL`) delegating authentication to OS biometrics or device PIN/pattern/password.
   - Prevents enabling when no system screen lock is enrolled; detects if system screen lock was later removed so the user is never permanently locked out.
   - Re-locks when returning from background (`ON_STOP`) without self-locking while the OS biometric prompt is displayed.
2. **Screen Privacy (`flagSecureEnabled`)**:
   - Applies `WindowManager.LayoutParams.FLAG_SECURE` on `MainActivity` to block screenshots and mask contents in Android Recents.
3. **Notification Redaction (`redactNotificationDetails`)**:
   - Masks prayer names, mosque names, and Arabic titles in prayer alerts and the ongoing countdown notification (`"Namaz Times · Reminder scheduled"` / `"Next reminder · <time>"`), sets `VISIBILITY_PRIVATE`, omits `"Mark as prayed"` / `"Open Qibla"` quick actions on redacted prayer alerts, and suppresses spoken TTS announcements.

## Runtime Permissions Used & Justification

| Permission | Required? | Purpose |
| --- | --- | --- |
| `POST_NOTIFICATIONS` | Optional (Android 13+) | Prayer Adhan, Iqamah, pre-prayer, and live countdown notifications |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Optional | Local Qibla bearing, astronomical prayer calculation, and nearest place detection |
| `ACCESS_BACKGROUND_LOCATION` | Optional | Geofence place switching while app is closed (only requested if automation is turned on) |
| `SCHEDULE_EXACT_ALARM` | Optional (falls back to inexact) | Exact Adhan and Iqamah reminder delivery |
| `ACCESS_NOTIFICATION_POLICY` | Optional | Prayer-time automatic Do Not Disturb silence and restoration |
| `RECEIVE_BOOT_COMPLETED` | Install-time | Re-arm future prayer alarms, DND restore alarms, and auto-backup job after device reboot |
| `INTERNET` | Install-time | Only used when user explicitly signs in for optional Google Cloud Sync |
