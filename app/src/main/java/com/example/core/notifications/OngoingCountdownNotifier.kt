package com.example.core.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.core.time.formatClock
import com.example.domain.model.AppSettings
import com.example.prayer.TodayContext

data class OngoingCountdownCopy(
    val title: String,
    val body: String,
    val subText: String
)

/**
 * Posts or cancels a silent, low-importance ongoing countdown notification in the status shade
 * synced to the user's active prayer schedule and 12h/24h preference.
 */
class OngoingCountdownNotifier(private val context: Context) {

    fun sync(today: TodayContext?, settings: AppSettings) {
        val manager = NotificationManagerCompat.from(context)
        val notificationsEnabled = runCatching { manager.areNotificationsEnabled() }.getOrDefault(false)
        if (!settings.ongoingCountdownEnabled ||
            today?.next == null ||
            !NotificationChannels.canPostNotifications(context) ||
            !notificationsEnabled
        ) {
            runCatching { manager.cancel(NOTIFICATION_ID) }
            return
        }
        runCatching { NotificationChannels.ensureChannels(context) }
        val next = today.next
        val copy = buildCopy(today, settings.use24HourClock, settings.redactNotificationDetails) ?: run {
            runCatching { manager.cancel(NOTIFICATION_ID) }
            return
        }

        val contentIntent = runCatching {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_TODAY)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }.getOrNull()

        val builder = NotificationCompat.Builder(context, PrayerChannel.LIVE_COUNTDOWN.id)
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setColor(Color.parseColor("#0D4E38"))
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setSubText(copy.subText)
            .setWhen(next.instant.toEpochMilli())
            .setUsesChronometer(true)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(
                if (settings.redactNotificationDetails) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
        contentIntent?.let { builder.setContentIntent(it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setChronometerCountDown(true)
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked concurrently on Android 13+.
        } catch (_: Throwable) {
            // Ignore transient NotificationManager failures.
        }
    }

    fun cancel() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }

    companion object {
        const val NOTIFICATION_ID = 4107

        fun buildCopy(
            today: TodayContext,
            use24Hour: Boolean,
            redactDetails: Boolean = false
        ): OngoingCountdownCopy? {
            val next = today.next ?: return null
            val adhan = formatClock(next.instant, today.zone, use24Hour)
            if (redactDetails) {
                return OngoingCountdownCopy(
                    title = "Namaz Times",
                    body = "Next reminder · $adhan",
                    subText = "Private mode"
                )
            }
            val iqamah = next.iqamah?.let { formatClock(it, today.zone, use24Hour) }
            val iqamahText = iqamah?.let { "Iqamah $it" } ?: "Iqamah not entered"
            val tomorrowPrefix = if (next.isTomorrow) "Tomorrow · " else ""
            val title = "$tomorrowPrefix${next.prayer.title} · ${next.prayer.arabicTitle}"
            val body = "Adhan $adhan · $iqamahText"
            val subText = next.mosqueName ?: next.source.label
            return OngoingCountdownCopy(
                title = title,
                body = body,
                subText = subText
            )
        }
    }
}
