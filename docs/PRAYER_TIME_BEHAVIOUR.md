# Prayer Time, Alarm, DND Silence, Export & Ramadan Behaviour

This document defines the authoritative runtime rules implemented in **Namaz Times** so schedule calculation, reminder delivery, Do Not Disturb silencing, place switching, Ramadan countdowns, and timetable exports remain predictable, transparent, and honest.

---

## 1. Selection Mode Precedence (`LocationMode` & `ActiveSelectionCoordinator`)

Active mosque/place selection resolves strictly in this order:
1. **Temporary Override (`LocationMode.TEMPORARY`)**: Active until `temporaryExpiresAtMillis`. Automatically expires on tick, refresh, boot, or periodic maintenance and reverts to `temporaryPreviousMode`. Users can extend (`+2h`) or clear it immediately from the Places card.
2. **Manual Lock (`LocationMode.MANUAL`)**: Ignores background GPS fixes and geofence events completely until the user switches back to Automatic. If no manual mosque is set (`manualMosqueId == null`), calculated fallback times are shown for the selected/current coordinates.
3. **Automatic Switching (`LocationMode.AUTOMATIC`)**: Only active when both `automaticLocationEnabled == true` and location permission is granted. Evaluates fixes through `LocationConfidenceEvaluator`:
   - Rejects stale fixes (`age > maxFixAgeSeconds`) and inaccurate fixes (`accuracyMeters > accuracyThresholdMeters`).
   - Applies boundary hysteresis (`boundaryMarginMeters`) around saved place radii so boundary jitter does not flip mosques.
   - Enforces a dwell window (`dwellSeconds`) before confirming a transition to a new mosque.
   - Outside every saved place (or if location is unavailable), retains safe calculated fallback rather than guessing an unrelated mosque.

---

## 2. Timetable Source & Missing-Field Precedence (`MosqueScheduleResolver` & `PrayerOccurrenceFactory`)

Within an active enabled, non-archived mosque profile:
1. **Dated Manual Override (`ManualOverride`)**: Highest precedence for its `localDate` and `prayer`.
2. **Date-Range Schedule (`ScheduleKind.DATE_RANGE`)**: Matches `startDate..endDate` inclusive.
3. **Weekday Schedule (`ScheduleKind.WEEKDAY`)**: Matches `dayOfWeek` (`1..7`, ISO-8601).
4. **Fixed Daily Schedule (`ScheduleKind.FIXED`)**: Base entered mosque times.
5. **Astronomical Calculation (`AdhanPrayerCalculator` / `adhan2`)**: Used when no mosque is active or when a mosque prayer has no entered Adhan time.

**Honesty invariant (`Not entered`):**
- Missing/blank **Iqamah** (and missing Jumu'ah Khutbah/Iqamah) fields are **never** fabricated or extrapolated from Adhan + offset. They stay `null` and display as `Not entered` across Today, Mosque Editor, and Widgets, or `—` in 30-day CSV/PDF exports.
- Disabled or archived mosques stop generating alarms immediately while keeping saved schedules intact for re-enabling.

---

## 3. Alarm Scheduling, Horizon & System Recovery (`ScheduleRebuildCoordinator`, `BootReceiver`, `ScheduleMaintenanceJobService`)

- **3-Day Rolling Horizon**: `ScheduleRebuildCoordinator` builds occurrences for `[today, today + 1, today + 2]` under a serialized `Mutex`.
- **Idempotency & Revision Gating**: Each `PrayerOccurrenceEntity` carries `mosqueId` and `scheduleRevision`. Unchanged alarms are retained (`keepExisting`), obsolete/disabled alarms are cancelled cleanly by exact `PendingIntent` `(action + data URI + requestCode)` before rescheduling, and `PrayerNotificationDispatcher` validates revision + `isEnabled` + 2-hour max lateness before firing.
- **Periodic Replenishment (`ScheduleMaintenanceJobService`)**: Registered with `JobScheduler` (`JOB_ID_SCHEDULE_MAINTENANCE = 7101`, `12h` period, `setPersisted(true)`) using KEEP semantics (`getPendingJob` check) so the 3-day horizon stays armed even if the user does not open the app for several days.
- **System Triggers (`BootReceiver`)**: Listens for `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`, recovering pending DND silence state, expiring finished temporary overrides, rebuilding alarms, and re-verifying the maintenance job.
- **Exact vs Inexact Alarms**: Uses `AlarmManager.setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` is true, falling back to `setAndAllowWhileIdle` and surfacing `"Action needed"` on the Reliability checklist whenever exact alarms, notifications, channel state, battery optimization, or boot receiver checks fail.

---

## 4. Pre-Prayer Offsets, Snoozing & Test Alerts

- **Pre-Adhan / Pre-Iqamah Offsets**: Generated from `ReminderPreference.preAdhanMinutes` and `preIqamahMinutes` alongside Adhan, Iqamah, Khutbah/Jumu'ah, Tahajjud, Adhkar, and Fasting reminders.
- **Notification Snooze (`NotificationActionReceiver`)**: Creates a one-shot `"snooze|<originId>|<timestamp>"` occurrence using `settings.snoozeMinutes` without mutating the underlying mosque timetable or occurrence cache.
- **Test Alert Telemetry**: `Send 5-second test alert` persists `lastTestAlarmStatus` (`Scheduled`, `Delivered`, `Blocked: notifications disabled`, or `Failed`) and `lastTestAlarmAtMillis` so Reminder Reliability reports real delivery outcomes.

---

## 5. Automatic Prayer Silence / Do Not Disturb (`PrayerSilenceManager`)

- **Opt-In & Explicit Access**: Requires `prayerSilenceEnabled == true` and granted `NotificationManager.isNotificationPolicyAccessGranted`.
- **Preserves User Manual Overrides**: If DND is already active (`PRIORITY` or `NONE`) before prayer starts, Namaz Times leaves the user's setting untouched. During restore, if the user manually changed DND away from `INTERRUPTION_FILTER_PRIORITY`, Namaz Times clears its saved restore state without overwriting the user's newer choice.
- **Reboot & Revocation Safety**:
  - After reboot (`recoverPendingSilenceAfterBoot`), if `now >= dndRestoreAtMillis`, previous filter is restored immediately; if `now < dndRestoreAtMillis`, `SilenceRestoreReceiver` is re-armed and the ongoing silence notification is re-posted with remaining minutes.
  - All `setInterruptionFilter` calls catch `SecurityException` in case system DND policy access is revoked mid-window, clearing saved DND state safely.

---

## 6. Ramadan Companion, 30-Day PDF Export & Offline Mosque QR/JSON Sharing

- **Ramadan Companion (`RamadanSunnahHelper`, `RamadanDashboardScreen`)**: Computes live Suhoor cutoff (Fajr) and Iftar (Maghrib) countdowns directly from today's resolved timetable (`MOSQUE_TIMETABLE` > `MANUAL_OVERRIDE` > `CALCULATED`). Fasting days, Taraweeh nights (`8`/`12`/`20` rakaat target), and Last 10 Nights (21–30, marking odd nights ★) checklists initialize at zero and persist only explicit user taps.
- **30-Day Printable A4 PDF (`MonthlyTimetablePdfExporter`)**: Prepares 16 rows per A4 page using `MonthlyTimetableBuilder` (`—` for missing/unentered Iqamah/Adhan fields, highlighted Friday rows) and renders locally via Android `PdfDocument` (`CreateDocument("application/pdf")`).
- **Offline Mosque QR/JSON Sharing (`QrMatrixEncoder`, `MosqueQrShareDialog`, `MosqueJsonPasteImportDialog`)**: Generates an ISO-18004 ECC-L Byte-mode QR matrix (versions 1..24, up to 1,171 UTF-8 bytes) purely in Kotlin for minified mosque timetable bundles (`schemaVersion = 1`), alongside `.json` file save and pasted JSON/QR payload import that always creates a new UUID mosque profile without overwriting existing mosques.
