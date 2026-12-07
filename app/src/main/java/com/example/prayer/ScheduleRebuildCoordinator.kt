package com.example.prayer

import android.content.Context
import android.util.Log
import com.example.data.local.NamazDatabase
import com.example.data.local.entity.PrayerOccurrenceEntity
import com.example.data.local.entity.ScheduledAlarmEntity
import com.example.data.repository.MosqueRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Locale

data class RebuildOutcome(
    val succeeded: Boolean,
    val scheduledEvents: Int,
    val inexactFallback: Boolean,
    val message: String
)

/**
 * Single serialized, idempotent schedule update.
 *
 * A rebuild: resolves the active timetable, regenerates bounded occurrences, cancels obsolete
 * alarms, schedules only events from the current revision, and updates the widget. Running it twice
 * with unchanged data schedules nothing new and never creates duplicate reminders.
 */
class ScheduleRebuildCoordinator(
    private val context: Context,
    private val database: NamazDatabase,
    private val settingsRepository: SettingsRepository,
    private val factory: PrayerOccurrenceFactory,
    private val alarmScheduler: PrayerAlarmScheduler
) {

    private val mutex = Mutex()
    private val horizonDays = 3L

    suspend fun rebuild(reason: String): RebuildOutcome = mutex.withLock {
        withContext(Dispatchers.IO) {
            try {
                rebuildLocked(reason)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                Log.e(TAG, "Schedule rebuild failed: $reason", error)
                runCatching {
                    settingsRepository.setRebuildState(
                        successfulAt = null,
                        reason = reason,
                        succeeded = false,
                        needsRepair = true
                    )
                }
                RebuildOutcome(false, 0, alarmScheduler.isUsingInexactFallback(), "Reminders could not be rebuilt.")
            }
        }
    }

    private suspend fun rebuildLocked(reason: String): RebuildOutcome {
        val settings = settingsRepository.current()
        val snapshot = MosqueRepository(database).snapshot()
        val scheduleService = PrayerScheduleService(factory)
        val now = Instant.now()

        val today = scheduleService.buildToday(settings, snapshot, now)
        val mosque = today.mosque
        val place = today.place
        val zone = today.zone

        val dates = (0L until horizonDays).map { today.today.plusDays(it) }
        val builds = dates.map { date ->
            factory.buildDay(
                date = date,
                mosque = mosque,
                place = place,
                schedules = snapshot.schedules,
                entries = snapshot.entries,
                overrides = snapshot.overrides,
                settings = settings,
                travelMode = today.travelMode
            )
        }

        val reminderPrefs = snapshot.reminderPreferences
            .filter { mosque != null && it.mosqueId == mosque.id }
            .associateBy { it.prayer }

        val desiredOccurrences = mutableListOf<PrayerOccurrenceEntity>()
        builds.forEachIndexed { index, build ->
            build.occurrences.forEach { occurrence ->
                val preference = occurrence.mosqueId?.let { reminderPrefs[occurrence.prayer] }
                val allowed = when (occurrence.eventType) {
                    PrayerEventType.ADHAN -> preference?.adhanEnabled ?: true
                    PrayerEventType.IQAMAH -> preference?.iqamahEnabled ?: true
                    PrayerEventType.KHUTBAH, PrayerEventType.JUMUAH -> settings.fridayRemindersEnabled
                    else -> true
                }
                if (!allowed) return@forEach

                if (occurrence.instant.isAfter(now)) {
                    desiredOccurrences += occurrence.toEntity()
                }
            }

            addPreReminders(
                buildOccurrences = build.occurrences,
                preferenceFor = { prayer -> reminderPrefs[prayer] },
                now = now,
                mosque = mosque,
                output = desiredOccurrences
            )

            if (settings.tahajjudReminderEnabled) {
                addTahajjudReminder(
                    build = build,
                    nextBuild = builds.getOrNull(index + 1),
                    mosque = mosque,
                    place = place,
                    leadMinutes = settings.tahajjudMinutesBeforeFajr,
                    now = now,
                    output = desiredOccurrences
                )
            }

            if (settings.morningAdhkarReminderEnabled) {
                addFixedOffsetReminder(
                    build = build,
                    anchorPrayer = PrayerName.FAJR,
                    eventType = PrayerEventType.ADHKAR_MORNING,
                    offsetMinutes = settings.morningAdhkarMinutesAfterFajr,
                    mosque = mosque,
                    place = place,
                    now = now,
                    output = desiredOccurrences
                )
            }

            if (settings.eveningAdhkarReminderEnabled) {
                addFixedOffsetReminder(
                    build = build,
                    anchorPrayer = PrayerName.ASR,
                    eventType = PrayerEventType.ADHKAR_EVENING,
                    offsetMinutes = settings.eveningAdhkarMinutesAfterAsr,
                    mosque = mosque,
                    place = place,
                    now = now,
                    output = desiredOccurrences
                )
            }

            if (settings.fastingRemindersEnabled && (settings.fastingModeEnabled || build.date.toString() in settings.fastingDates)) {
                addFixedOffsetReminder(
                    build = build,
                    anchorPrayer = PrayerName.FAJR,
                    eventType = PrayerEventType.SUHOOR,
                    offsetMinutes = -settings.suhoorMinutesBeforeFajr,
                    displayOffsetMinutes = settings.suhoorMinutesBeforeFajr,
                    mosque = mosque,
                    place = place,
                    now = now,
                    output = desiredOccurrences
                )
                addFixedOffsetReminder(
                    build = build,
                    anchorPrayer = PrayerName.MAGHRIB,
                    eventType = PrayerEventType.IFTAR,
                    offsetMinutes = 0,
                    mosque = mosque,
                    place = place,
                    now = now,
                    output = desiredOccurrences
                )
            }

            if (settings.devotionalRoutines.isNotEmpty()) {
                RoutineReminderOccurrenceBuilder.appendForDay(
                    build = build,
                    routines = settings.devotionalRoutines,
                    mosque = mosque,
                    place = place,
                    now = now,
                    output = desiredOccurrences
                )
            }
        }

        // Occurrences are a derived cache; history and logs are separate and unaffected.
        database.prayerDao().deleteOccurrencesFromDate(today.today.toString())
        if (desiredOccurrences.isNotEmpty()) {
            database.prayerDao().upsertOccurrences(desiredOccurrences)
        }
        database.prayerDao().deleteOccurrencesBefore(now.toEpochMilli() - 7L * 24 * 60 * 60 * 1000)

        val existingAlarms = database.prayerDao().getScheduledAlarms()
        val existingById = existingAlarms.associateBy { it.eventId }
        val schedulingErrors = mutableListOf<String>()
        val newAlarms = mutableListOf<ScheduledAlarmEntity>()
        val futureDesired = desiredOccurrences
            .filter { it.instantMillis > now.toEpochMilli() }
            .sortedBy { it.instantMillis }
        val usedCodes = mutableMapOf(
            PrayerAlarmScheduler.SILENCE_RESTORE_REQUEST_CODE to "__reserved_silence__",
            PrayerAlarmScheduler.TEST_ALARM_REQUEST_CODE to "__reserved_test__"
        )
        futureDesired.forEach { occ ->
            val existing = existingById[occ.id]
            if (existing != null && usedCodes[existing.requestCode] == null) {
                usedCodes[existing.requestCode] = occ.id
            }
        }

        if (settings.remindersEnabled) {
            futureDesired.forEach { occurrence ->
                val existing = existingById[occurrence.id]
                val canReuseExisting = existing != null && usedCodes[existing.requestCode] == occurrence.id
                val requestCode = if (existing != null && canReuseExisting) {
                    existing.requestCode
                } else {
                    allocateRequestCode(occurrence.id, usedCodes).also { usedCodes[it] = occurrence.id }
                }
                if (existing != null &&
                    canReuseExisting &&
                    existing.scheduledAtMillis == occurrence.instantMillis &&
                    existing.revision == occurrence.scheduleRevision
                ) {
                    newAlarms += existing
                    return@forEach
                }

                    if (existing != null) {
                        alarmScheduler.cancel(existing.eventId, existing.requestCode)
                        database.prayerDao().deleteAlarm(existing.eventId)
                    }
                    val result = alarmScheduler.schedule(
                        eventId = occurrence.id,
                        requestCode = requestCode,
                        triggerAtMillis = occurrence.instantMillis
                    )
                    if (result.isSuccess) {
                        val alarm = ScheduledAlarmEntity(
                            eventId = occurrence.id,
                            requestCode = requestCode,
                            scheduledAtMillis = occurrence.instantMillis,
                            revision = occurrence.scheduleRevision,
                            createdAt = System.currentTimeMillis()
                        )
                        database.prayerDao().upsertAlarm(alarm)
                        newAlarms += alarm
                    } else {
                        schedulingErrors += result.exceptionOrNull()?.message ?: "Unknown scheduling error"
                    }
                }
        }

        val desiredIds = newAlarms.map { it.eventId }.toSet()
        existingAlarms.filter { it.eventId !in desiredIds }.forEach { stale ->
            alarmScheduler.cancel(stale.eventId, stale.requestCode)
            database.prayerDao().deleteAlarm(stale.eventId)
        }

        if (schedulingErrors.isNotEmpty()) {
            Log.w(TAG, "Some reminders could not be scheduled: ${schedulingErrors.first()}")
        }

        val needsRepair = schedulingErrors.isNotEmpty()
        settingsRepository.setRebuildState(
            successfulAt = if (needsRepair) null else System.currentTimeMillis(),
            reason = reason,
            succeeded = !needsRepair,
            needsRepair = needsRepair
        )

        runCatching { WidgetUpdateCoordinator(context).refreshAll() }
        runCatching { com.example.core.notifications.OngoingCountdownNotifier(context).sync(today, settings) }
        runCatching { com.example.core.notifications.NextPrayerTileService.requestUpdate(context) }

        val zoneLabel = zone.id
        val message = when {
            !settings.remindersEnabled -> "Schedule updated for $zoneLabel. Reminders are currently off."
            needsRepair -> "Timetable saved, but some reminders need repair. Open Reminder reliability to retry."
            newAlarms.isEmpty() -> "No future reminders are available to schedule."
            else -> "Schedule updated. ${newAlarms.size} future reminder(s) armed."
        }
        return RebuildOutcome(
            succeeded = !needsRepair,
            scheduledEvents = newAlarms.size,
            inexactFallback = alarmScheduler.isUsingInexactFallback(),
            message = message
        )
    }

    private fun addPreReminders(
        buildOccurrences: List<com.example.domain.model.PrayerOccurrence>,
        preferenceFor: (PrayerName) -> ReminderPreference?,
        now: Instant,
        mosque: MosqueProfile?,
        output: MutableList<PrayerOccurrenceEntity>
    ) {
        buildOccurrences
            .filter { it.prayer != PrayerName.DHUHR || it.eventType != PrayerEventType.KHUTBAH }
            .forEach { occurrence ->
                val preference = preferenceFor(occurrence.prayer) ?: return@forEach
                if (occurrence.eventType == PrayerEventType.ADHAN) {
                    val offset = preference.preAdhanMinutes ?: return@forEach
                    if (offset <= 0) return@forEach
                    val trigger = occurrence.instant.minusSeconds(offset * 60L)
                    if (trigger.isAfter(now)) {
                        output += preOccurrence(occurrence, trigger, PrayerEventType.PRE_ADHAN, offset, mosque)
                    }
                }
                if (occurrence.eventType == PrayerEventType.IQAMAH) {
                    val offset = preference.preIqamahMinutes ?: return@forEach
                    if (offset <= 0) return@forEach
                    val trigger = occurrence.instant.minusSeconds(offset * 60L)
                    if (trigger.isAfter(now)) {
                        output += preOccurrence(occurrence, trigger, PrayerEventType.PRE_IQAMAH, offset, mosque)
                    }
                }
            }
    }

    private fun addTahajjudReminder(
        build: PrayerOccurrenceFactory.DayBuild,
        nextBuild: PrayerOccurrenceFactory.DayBuild?,
        mosque: MosqueProfile?,
        place: com.example.domain.model.SavedPlace?,
        leadMinutes: Int,
        now: Instant,
        output: MutableList<PrayerOccurrenceEntity>
    ) {
        val maghrib = build.resolved[PrayerName.MAGHRIB]?.adhan
        val fajr = build.resolved[PrayerName.FAJR]?.adhan
        val nextFajr = nextBuild?.resolved?.get(PrayerName.FAJR)?.adhan
        val windows = com.example.domain.model.SunnahWindows.calculate(
            maghrib = maghrib,
            fajr = fajr,
            nextFajr = nextFajr,
            sunrise = build.sunrise,
            dhuhr = build.resolved[PrayerName.DHUHR]?.adhan,
            now = now
        )
        val nightStart = windows.tahajjudStart ?: return
        val nightEnd = windows.tahajjudEnd ?: return
        val trigger = if (leadMinutes > 0) {
            nightEnd.minusSeconds(leadMinutes * 60L).let { target ->
                if (target.isBefore(nightStart)) nightStart else target
            }
        } else {
            nightStart
        }
        if (!trigger.isAfter(now)) return
        val localDate = trigger.atZone(build.zone).toLocalDate()
        output += PrayerOccurrenceEntity(
            id = "tahajjud|${localDate}|${mosque?.id ?: "calc"}|$leadMinutes",
            prayer = PrayerName.FAJR.name,
            eventType = PrayerEventType.TAHAJJUD.name,
            instantMillis = trigger.toEpochMilli(),
            localDate = localDate.toString(),
            mosqueId = mosque?.id,
            placeId = place?.id,
            source = if (mosque != null) {
                com.example.domain.model.TimeSource.MOSQUE_TIMETABLE.name
            } else {
                com.example.domain.model.TimeSource.CALCULATED.name
            },
            scheduleRevision = mosque?.scheduleRevision ?: 0L,
            isEnabled = true,
            offsetMinutes = leadMinutes,
            deliveredAtMillis = null
        )
    }

    private fun addFixedOffsetReminder(
        build: PrayerOccurrenceFactory.DayBuild,
        anchorPrayer: PrayerName,
        eventType: PrayerEventType,
        offsetMinutes: Int,
        displayOffsetMinutes: Int = offsetMinutes,
        mosque: MosqueProfile?,
        place: com.example.domain.model.SavedPlace?,
        now: Instant,
        output: MutableList<PrayerOccurrenceEntity>
    ) {
        val anchorInstant = build.resolved[anchorPrayer]?.adhan ?: return
        val trigger = anchorInstant.plusSeconds(offsetMinutes * 60L)
        if (!trigger.isAfter(now)) return
        val localDate = trigger.atZone(build.zone).toLocalDate()
        output += PrayerOccurrenceEntity(
            id = "${eventType.name.lowercase(Locale.ROOT)}|$localDate|${mosque?.id ?: "calc"}|$displayOffsetMinutes",
            prayer = anchorPrayer.name,
            eventType = eventType.name,
            instantMillis = trigger.toEpochMilli(),
            localDate = localDate.toString(),
            mosqueId = mosque?.id,
            placeId = place?.id,
            source = if (mosque != null) {
                com.example.domain.model.TimeSource.MOSQUE_TIMETABLE.name
            } else {
                com.example.domain.model.TimeSource.CALCULATED.name
            },
            scheduleRevision = mosque?.scheduleRevision ?: 0L,
            isEnabled = true,
            offsetMinutes = displayOffsetMinutes,
            deliveredAtMillis = null
        )
    }

    private fun preOccurrence(
        base: com.example.domain.model.PrayerOccurrence,
        trigger: Instant,
        type: PrayerEventType,
        offset: Int,
        mosque: MosqueProfile?
    ): PrayerOccurrenceEntity = PrayerOccurrenceEntity(
        id = "${base.id}|${type.name}|$offset",
        prayer = base.prayer.name,
        eventType = type.name,
        instantMillis = trigger.toEpochMilli(),
        localDate = base.localDate.toString(),
        mosqueId = base.mosqueId,
        placeId = base.placeId,
        source = base.source.name,
        scheduleRevision = base.scheduleRevision,
        isEnabled = true,
        offsetMinutes = offset,
        deliveredAtMillis = null
    )

    private fun allocateRequestCode(eventId: String, used: Map<Int, String>): Int {
        var salt = 0
        while (salt < 64) {
            val code = PrayerAlarmScheduler.stableRequestCode(eventId, salt)
            if (used[code] == null || used[code] == eventId) return code
            salt += 1
        }
        return PrayerAlarmScheduler.stableRequestCode(eventId, eventId.length)
    }

    companion object {
        private const val TAG = "ScheduleRebuild"
    }
}

private fun com.example.domain.model.PrayerOccurrence.toEntity(): PrayerOccurrenceEntity =
    PrayerOccurrenceEntity(
        id = id,
        prayer = prayer.name,
        eventType = eventType.name,
        instantMillis = instant.toEpochMilli(),
        localDate = localDate.toString(),
        mosqueId = mosqueId,
        placeId = placeId,
        source = source.name,
        scheduleRevision = scheduleRevision,
        isEnabled = isEnabled,
        offsetMinutes = offsetMinutes,
        deliveredAtMillis = null
    )
