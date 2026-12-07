package com.example.prayer

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.core.notifications.NotificationChannels
import com.example.core.notifications.PrayerNotificationFactory
import com.example.core.notifications.ReminderAudioPlayer
import com.example.data.local.NamazDatabase
import com.example.data.repository.SettingsRepository
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderSoundMode
import com.example.domain.model.WallClock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Resolves a fired alarm from persisted state, rejects stale/duplicate events, posts at most one
 * notification, records delivery, then asks the coordinator to schedule the next event.
 */
class PrayerNotificationDispatcher(
    private val context: Context,
    private val database: NamazDatabase,
    private val settingsRepository: SettingsRepository,
    private val rebuildCoordinator: ScheduleRebuildCoordinator,
    private val silenceManager: PrayerSilenceManager
) {

    private val factory = PrayerNotificationFactory(context)
    private val audioPlayer = ReminderAudioPlayer(context)

    suspend fun deliver(eventId: String) {
        val dao = database.prayerDao()
        val occurrence = dao.occurrenceById(eventId)
        if (occurrence == null) {
            Log.i(TAG, "Ignoring unknown occurrence $eventId")
            return
        }
        if (!occurrence.isEnabled) return
        if (occurrence.deliveredAtMillis != null) {
            Log.i(TAG, "Occurrence $eventId already delivered")
            return
        }

        val settings = settingsRepository.current()
        if (!settings.remindersEnabled) {
            rebuildCoordinator.rebuild("Reminders disabled before delivery")
            return
        }

        val now = Instant.now()
        val maximumLatenessMillis = 2 * 60 * 60 * 1000L
        if (now.toEpochMilli() > occurrence.instantMillis + maximumLatenessMillis) {
            Log.i(TAG, "Occurrence $eventId is stale and will not be shown")
            rebuildCoordinator.rebuild("Stale reminder skipped")
            return
        }

        val prayer = PrayerName.fromKey(occurrence.prayer) ?: return
        val eventType = PrayerEventType.entries.firstOrNull { it.name == occurrence.eventType } ?: return

        if (occurrence.mosqueId != null) {
            val mosque = database.mosqueDao().getProfile(occurrence.mosqueId)
            val stillValid = mosque != null &&
                mosque.isEnabled &&
                !mosque.isArchived &&
                mosque.scheduleRevision == occurrence.scheduleRevision
            if (!stillValid) {
                Log.i(TAG, "Occurrence $eventId belongs to a stale timetable revision")
                rebuildCoordinator.rebuild("Stale timetable revision rejected")
                return
            }
        }

        val enabled = NotificationChannels.canPostNotifications(context) &&
            runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true)
        if (!enabled) {
            dao.markDelivered(occurrence.id, System.currentTimeMillis())
            rebuildCoordinator.rebuild("Notification permission missing")
            return
        }

        val zone = resolveZone(occurrence.mosqueId)
        val timeLabel = formatTime(occurrence.instantMillis, zone, settings.use24HourClock)
        val iqamahLabel = if (eventType == PrayerEventType.ADHAN) {
            findIqamahLabel(occurrence, zone, settings.use24HourClock)
        } else {
            null
        }
        val mosqueName = occurrence.mosqueId?.let { database.mosqueDao().getProfile(it)?.name }
        val sourceLabel = com.example.domain.model.TimeSource.entries
            .firstOrNull { it.name == occurrence.source }?.label ?: occurrence.source

        val routine = if (eventType == PrayerEventType.DEVOTIONAL_ROUTINE) {
            val routineId = RoutineReminderOccurrenceBuilder.extractRoutineId(occurrence.id)
            routineId?.let { id -> settings.devotionalRoutines.firstOrNull { it.id == id } }
        } else {
            null
        }

        val copy = factory.copyFor(
            prayer = prayer,
            eventType = eventType,
            timeLabel = timeLabel,
            mosqueName = mosqueName,
            sourceLabel = sourceLabel,
            iqamahLabel = iqamahLabel,
            offsetMinutes = occurrence.offsetMinutes,
            inexact = !PrayerAlarmScheduler(context).canUseExactAlarms(),
            redactDetails = settings.redactNotificationDetails,
            routineTitle = routine?.title,
            routineAnchorLabel = routine?.reminderAnchor?.label
        )

        val isPrayerEvent = eventType != PrayerEventType.TAHAJJUD &&
            eventType != PrayerEventType.SUHOOR &&
            eventType != PrayerEventType.IFTAR &&
            eventType != PrayerEventType.ADHKAR_MORNING &&
            eventType != PrayerEventType.ADHKAR_EVENING &&
            eventType != PrayerEventType.DEVOTIONAL_ROUTINE

        val soundMode = resolveSoundMode(occurrence.mosqueId, prayer, settings.reminderSoundMode)
        val notification = factory.build(
            occurrenceId = occurrence.id,
            prayer = prayer,
            trackingDate = occurrence.localDate,
            mosqueId = occurrence.mosqueId,
            copy = copy,
            soundMode = soundMode,
            includeMarkPrayed = isPrayerEvent,
            eventType = eventType,
            snoozeMinutes = settings.snoozeMinutes,
            redactDetails = settings.redactNotificationDetails
        )

        val posted = try {
            NotificationManagerCompat.from(context)
                .notify(PrayerAlarmScheduler.stableRequestCode("notification|${occurrence.id}"), notification)
            true
        } catch (err: SecurityException) {
            Log.w(TAG, "Missing notification permission for ${occurrence.id}", err)
            false
        } catch (err: Exception) {
            Log.w(TAG, "Could not post prayer notification for ${occurrence.id}", err)
            false
        }
        dao.markDelivered(occurrence.id, System.currentTimeMillis())
        if (!posted) {
            rebuildCoordinator.rebuild("Notification delivery blocked")
            return
        }

        when (soundMode) {
            ReminderSoundMode.CUSTOM_AUDIO -> {
                val played = audioPlayer.playCustomAudio(settings.customAdhanUri)
                if (!played) {
                    audioPlayer.playShortTone()
                    settingsRepository.update { it.copy(remindersNeedRepair = true) }
                }
            }
            ReminderSoundMode.SHORT_TONE -> audioPlayer.playShortTone()
            else -> Unit
        }

        if (settings.spokenAnnouncementEnabled && !settings.redactNotificationDetails) {
            val spokenText = when (eventType) {
                PrayerEventType.IQAMAH -> "${prayer.title} Iqamah"
                PrayerEventType.SUHOOR -> "Suhoor reminder before Fajr"
                PrayerEventType.IFTAR -> "Iftar time, Maghrib Adhan"
                PrayerEventType.ADHKAR_MORNING -> "Morning Adhkar reminder"
                PrayerEventType.ADHKAR_EVENING -> "Evening Adhkar reminder"
                PrayerEventType.TAHAJJUD -> "Last third of night, Tahajjud window"
                PrayerEventType.DEVOTIONAL_ROUTINE -> "${routine?.title ?: "Devotional routine"} reminder"
                else -> "${prayer.title} Adhan"
            }
            audioPlayer.speak(spokenText)
        }

        if (eventType == PrayerEventType.ADHAN && settings.prayerSilenceEnabled) {
            silenceManager.silenceForPrayer()
        }

        rebuildCoordinator.rebuild("Reminder delivered")
    }

    suspend fun deliverTestAlert() {
        val settings = settingsRepository.current()
        val now = System.currentTimeMillis()
        val testEnabled = NotificationChannels.canPostNotifications(context) &&
            runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true)
        if (!testEnabled) {
            Log.w(TAG, "Test alarm fired, but notifications are disabled by system policy")
            settingsRepository.setTestAlarmState("Blocked: notifications disabled", now)
            return
        }
        val notification = factory.buildTestAlertNotification(
            soundMode = settings.reminderSoundMode,
            inexact = !PrayerAlarmScheduler(context).canUseExactAlarms()
        )
        val posted = try {
            NotificationManagerCompat.from(context)
                .notify(PrayerAlarmScheduler.TEST_ALARM_REQUEST_CODE, notification)
            true
        } catch (err: SecurityException) {
            Log.w(TAG, "Missing permission for test notification", err)
            false
        } catch (err: Exception) {
            Log.w(TAG, "Could not post test notification", err)
            false
        }
        settingsRepository.setTestAlarmState(
            if (posted) "Delivered" else "Blocked: notification failed",
            now
        )
        if (!posted) return
        if (settings.reminderSoundMode == ReminderSoundMode.SHORT_TONE ||
            settings.reminderSoundMode == ReminderSoundMode.CUSTOM_AUDIO
        ) {
            audioPlayer.playShortTone()
        }
    }

    private suspend fun resolveSoundMode(
        mosqueId: String?,
        prayer: PrayerName,
        globalMode: ReminderSoundMode
    ): ReminderSoundMode {
        if (mosqueId == null) return globalMode
        val rows = runCatching { database.mosqueDao().getReminderPreferences(mosqueId) }.getOrNull()
        val stored = rows?.firstOrNull { it.prayer == prayer.name }?.soundMode
        return ReminderSoundMode.entries.firstOrNull { it.name == stored } ?: globalMode
    }

    private suspend fun findIqamahLabel(
        occurrence: com.example.data.local.entity.PrayerOccurrenceEntity,
        zone: ZoneId,
        use24Hour: Boolean
    ): String? {
        val rows = database.prayerDao().occurrencesFrom(occurrence.instantMillis - 6 * 60 * 60 * 1000L)
        val match = rows.firstOrNull {
            it.prayer == occurrence.prayer &&
                it.eventType == PrayerEventType.IQAMAH.name &&
                it.localDate == occurrence.localDate &&
                it.mosqueId == occurrence.mosqueId
        } ?: return null
        return formatTime(match.instantMillis, zone, use24Hour)
    }

    private suspend fun resolveZone(mosqueId: String?): ZoneId {
        val mosque = mosqueId?.let { database.mosqueDao().getProfile(it) }
        return runCatching { ZoneId.of(mosque?.timezoneId ?: ZoneId.systemDefault().id) }
            .getOrDefault(ZoneId.systemDefault())
    }

    private fun formatTime(instantMillis: Long, zone: ZoneId, use24Hour: Boolean): String {
        val local = Instant.ofEpochMilli(instantMillis).atZone(zone).toLocalTime()
        return com.example.core.time.formatClock(local.hour, local.minute, use24Hour)
    }

    companion object {
        private const val TAG = "PrayerNotification"
    }
}
