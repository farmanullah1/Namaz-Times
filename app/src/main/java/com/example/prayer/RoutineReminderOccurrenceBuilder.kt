package com.example.prayer

import com.example.data.local.entity.PrayerOccurrenceEntity
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerEventType
import com.example.domain.model.RoutineReminderAnchor
import com.example.domain.model.SavedPlace
import com.example.domain.model.TimeSource
import java.time.Instant

/** Builds scheduled occurrences for custom devotional routines anchored to resolved prayer windows. */
internal object RoutineReminderOccurrenceBuilder {

    fun appendForDay(
        build: PrayerOccurrenceFactory.DayBuild,
        routines: List<DevotionalRoutine>,
        mosque: MosqueProfile?,
        place: SavedPlace?,
        now: Instant,
        output: MutableList<PrayerOccurrenceEntity>
    ) {
        routines.forEach { routine ->
            val anchor = routine.reminderAnchor
            if (anchor == RoutineReminderAnchor.NONE) return@forEach
            val anchorInstant = build.resolved[anchor.prayer]?.adhan ?: return@forEach
            val cleanOffset = routine.reminderOffsetMinutes.coerceIn(0, 120)
            val signedMinutes = if (anchor.isBefore) -cleanOffset else cleanOffset
            val trigger = anchorInstant.plusSeconds(signedMinutes * 60L)
            if (!trigger.isAfter(now)) return@forEach

            val localDate = trigger.atZone(build.zone).toLocalDate()
            output += PrayerOccurrenceEntity(
                id = "routine|${routine.id}|$localDate|${mosque?.id ?: "calc"}|${anchor.key}|$cleanOffset",
                prayer = anchor.prayer.name,
                eventType = PrayerEventType.DEVOTIONAL_ROUTINE.name,
                instantMillis = trigger.toEpochMilli(),
                localDate = localDate.toString(),
                mosqueId = mosque?.id,
                placeId = place?.id,
                source = if (mosque != null) {
                    TimeSource.MOSQUE_TIMETABLE.name
                } else {
                    TimeSource.CALCULATED.name
                },
                scheduleRevision = mosque?.scheduleRevision ?: 0L,
                isEnabled = true,
                offsetMinutes = cleanOffset,
                deliveredAtMillis = null
            )
        }
    }

    fun extractRoutineId(occurrenceId: String): String? {
        if (!occurrenceId.startsWith("routine|")) return null
        return occurrenceId.removePrefix("routine|").substringBefore("|").takeIf { it.isNotBlank() }
    }
}
