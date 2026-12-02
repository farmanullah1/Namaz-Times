package com.example.core.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.PrayerEventType
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderSoundMode
import com.example.prayer.NotificationActionReceiver
import com.example.prayer.PrayerAlarmScheduler

data class ReminderCopy(
    val title: String,
    val body: String,
    val bigText: String,
    val channelId: String
)

/** Builds notifications with explicit, validated PendingIntents and no stale payload trust. */
class PrayerNotificationFactory(private val context: Context) {

    fun copyFor(
        prayer: PrayerName,
        eventType: PrayerEventType,
        timeLabel: String,
        mosqueName: String?,
        sourceLabel: String,
        iqamahLabel: String?,
        offsetMinutes: Int,
        inexact: Boolean,
        redactDetails: Boolean = false,
        routineTitle: String? = null,
        routineAnchorLabel: String? = null
    ): ReminderCopy {
        if (redactDetails) {
            val precision = if (inexact) {
                "\nAndroid may delay this reminder because exact alarm access is unavailable."
            } else {
                ""
            }
            val neutralBody = "Scheduled reminder · $timeLabel"
            return ReminderCopy(
                title = "Namaz Times",
                body = neutralBody,
                bigText = "$neutralBody$precision",
                channelId = NotificationChannels.channelIdFor(eventType.name)
            )
        }
        val arabic = prayer.arabicTitle
        val title = when (eventType) {
            PrayerEventType.ADHAN -> "${prayer.title} — Adhan"
            PrayerEventType.IQAMAH -> "${prayer.title} — Iqamah"
            PrayerEventType.PRE_ADHAN -> "${prayer.title} in $offsetMinutes minutes"
            PrayerEventType.PRE_IQAMAH -> "${prayer.title} Iqamah in $offsetMinutes minutes"
            PrayerEventType.KHUTBAH -> "Friday Khutbah"
            PrayerEventType.JUMUAH -> "Jumuah"
            PrayerEventType.TAHAJJUD -> "Last Third of Night — Tahajjud"
            PrayerEventType.SUHOOR -> "Suhoor Ends Soon"
            PrayerEventType.IFTAR -> "Iftar Time — Maghrib"
            PrayerEventType.ADHKAR_MORNING -> "Morning Adhkar"
            PrayerEventType.ADHKAR_EVENING -> "Evening Adhkar"
            PrayerEventType.DEVOTIONAL_ROUTINE -> routineTitle?.takeIf { it.isNotBlank() } ?: "Devotional Routine"
        }
        val place = mosqueName ?: "Calculated times"
        val body = when (eventType) {
            PrayerEventType.ADHAN -> "$timeLabel · $place · $sourceLabel"
            PrayerEventType.IQAMAH -> "$timeLabel · $place" + (iqamahLabel?.let { " · Adhan $it" } ?: "")
            PrayerEventType.PRE_ADHAN -> "Adhan at $timeLabel · $place"
            PrayerEventType.PRE_IQAMAH -> "Iqamah at $timeLabel · $place"
            PrayerEventType.KHUTBAH -> "Khutbah starts $timeLabel · $place"
            PrayerEventType.JUMUAH -> "Jumuah begins $timeLabel · $place"
            PrayerEventType.TAHAJJUD -> if (offsetMinutes > 0) {
                "Night window active ($offsetMinutes min before Fajr) · $timeLabel"
            } else {
                "Tahajjud window opens $timeLabel · $place"
            }
            PrayerEventType.SUHOOR -> "Fajr is in $offsetMinutes minutes · $timeLabel · $place"
            PrayerEventType.IFTAR -> "Maghrib has entered · $timeLabel · $place"
            PrayerEventType.ADHKAR_MORNING -> "Morning remembrance ($offsetMinutes min after Fajr) · $timeLabel"
            PrayerEventType.ADHKAR_EVENING -> "Evening remembrance ($offsetMinutes min after Asr) · $timeLabel"
            PrayerEventType.DEVOTIONAL_ROUTINE -> if (!routineAnchorLabel.isNullOrBlank()) {
                "$routineAnchorLabel ($offsetMinutes min) · $timeLabel"
            } else {
                "Devotional routine window · $timeLabel"
            }
        }
        val precision = if (inexact) "\nAndroid may delay this reminder because exact alarm access is unavailable." else ""
        val footerArabic = when (eventType) {
            PrayerEventType.TAHAJJUD -> "قيام الليل"
            PrayerEventType.SUHOOR -> "السحور"
            PrayerEventType.IFTAR -> "الإفطار"
            PrayerEventType.ADHKAR_MORNING -> "أذكار الصباح"
            PrayerEventType.ADHKAR_EVENING -> "أذكار المساء"
            PrayerEventType.DEVOTIONAL_ROUTINE -> "الورد اليومي"
            else -> arabic
        }
        return ReminderCopy(
            title = title,
            body = body,
            bigText = "$body\n$footerArabic$precision",
            channelId = NotificationChannels.channelIdFor(eventType.name)
        )
    }

    fun build(
        occurrenceId: String,
        prayer: PrayerName,
        trackingDate: String,
        mosqueId: String?,
        copy: ReminderCopy,
        soundMode: ReminderSoundMode,
        includeMarkPrayed: Boolean = true,
        eventType: PrayerEventType = PrayerEventType.ADHAN,
        snoozeMinutes: Int = 10,
        redactDetails: Boolean = false
    ): android.app.Notification {
        val notificationId = PrayerAlarmScheduler.stableRequestCode("notification|$occurrenceId")
        val destination = when (eventType) {
            PrayerEventType.ADHKAR_MORNING, PrayerEventType.ADHKAR_EVENING -> MainActivity.DESTINATION_ADHKAR
            PrayerEventType.DEVOTIONAL_ROUTINE -> MainActivity.DESTINATION_ROUTINES
            else -> MainActivity.DESTINATION_TODAY
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_DESTINATION, destination)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subTextLabel = if (redactDetails) {
            null
        } else {
            when (eventType) {
                PrayerEventType.TAHAJJUD -> "قيام الليل"
                PrayerEventType.SUHOOR -> "السحور"
                PrayerEventType.IFTAR -> "الإفطار"
                PrayerEventType.ADHKAR_MORNING -> "أذكار الصباح"
                PrayerEventType.ADHKAR_EVENING -> "أذكار المساء"
                PrayerEventType.DEVOTIONAL_ROUTINE -> "الورد اليومي"
                else -> prayer.arabicTitle
            }
        }

        val builder = NotificationCompat.Builder(context, copy.channelId)
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setColor(Color.parseColor("#0D4E38"))
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .apply { if (subTextLabel != null) setSubText(subTextLabel) }
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.bigText))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)

        if (includeMarkPrayed && !redactDetails) {
            builder.addAction(
                0,
                "Mark as prayed",
                actionPendingIntent(
                    action = NotificationActionReceiver.ACTION_MARK_PRAYED,
                    requestCode = PrayerAlarmScheduler.stableRequestCode("mark|$occurrenceId"),
                    occurrenceId = occurrenceId,
                    prayer = prayer.name,
                    trackingDate = trackingDate,
                    mosqueId = mosqueId
                )
            )
        }
        val showPrayerActions = eventType != PrayerEventType.ADHKAR_MORNING &&
            eventType != PrayerEventType.ADHKAR_EVENING &&
            eventType != PrayerEventType.SUHOOR &&
            eventType != PrayerEventType.IFTAR &&
            eventType != PrayerEventType.DEVOTIONAL_ROUTINE
        if (showPrayerActions) {
            val cleanSnooze = snoozeMinutes.coerceIn(1, 60)
            builder.addAction(
                0,
                "Snooze ${cleanSnooze}m",
                actionPendingIntent(
                    action = NotificationActionReceiver.ACTION_SNOOZE,
                    requestCode = PrayerAlarmScheduler.stableRequestCode("snooze|$occurrenceId"),
                    occurrenceId = occurrenceId,
                    prayer = prayer.name,
                    trackingDate = trackingDate,
                    mosqueId = mosqueId
                )
            )
            if (!redactDetails) {
                builder.addAction(
                    0,
                    "Open Qibla",
                    PendingIntent.getActivity(
                        context,
                        PrayerAlarmScheduler.stableRequestCode("qibla|$occurrenceId"),
                        Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_QIBLA)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
        } else if (!redactDetails && (eventType == PrayerEventType.ADHKAR_MORNING || eventType == PrayerEventType.ADHKAR_EVENING)) {
            builder.addAction(
                0,
                "Open Adhkar",
                contentIntent
            )
        } else if (!redactDetails && eventType == PrayerEventType.DEVOTIONAL_ROUTINE) {
            builder.addAction(
                0,
                "Open Routines",
                contentIntent
            )
        }

        when (soundMode) {
            ReminderSoundMode.SILENT -> builder.setSilent(true).setVibrate(null)
            ReminderSoundMode.VIBRATE -> builder
                .setSound(null)
                .setVibrate(longArrayOf(0, 350, 250, 350))
            ReminderSoundMode.SHORT_TONE -> builder.setVibrate(longArrayOf(0, 250))
            ReminderSoundMode.CUSTOM_AUDIO -> builder.setVibrate(longArrayOf(0, 250))
            ReminderSoundMode.SYSTEM -> Unit
        }
        return builder.build()
    }

    fun buildTestAlertNotification(soundMode: ReminderSoundMode, inexact: Boolean): android.app.Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            PrayerAlarmScheduler.TEST_ALARM_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_TODAY)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (inexact) {
            "End-to-end alarm path succeeded using Android's inexact fallback."
        } else {
            "End-to-end exact alarm and notification pipeline verified."
        }
        val builder = NotificationCompat.Builder(context, PrayerChannel.ADHAN.id)
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setColor(Color.parseColor("#0D4E38"))
            .setContentTitle("Namaz Times — Test Alarm Delivered")
            .setContentText(body)
            .setSubText("Alarm test")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        when (soundMode) {
            ReminderSoundMode.SILENT -> builder.setSilent(true).setVibrate(null)
            ReminderSoundMode.VIBRATE -> builder.setSound(null).setVibrate(longArrayOf(0, 250, 200, 250))
            else -> builder.setVibrate(longArrayOf(0, 200))
        }
        return builder.build()
    }

    private fun actionPendingIntent(
        action: String,
        requestCode: Int,
        occurrenceId: String,
        prayer: String,
        trackingDate: String,
        mosqueId: String?
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("namaz-times://action/$action/$occurrenceId")
            putExtra(NotificationActionReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
            putExtra(NotificationActionReceiver.EXTRA_PRAYER, prayer)
            putExtra(NotificationActionReceiver.EXTRA_TRACKING_DATE, trackingDate)
            putExtra(NotificationActionReceiver.EXTRA_MOSQUE_ID, mosqueId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
