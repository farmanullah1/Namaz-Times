package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.NamazDatabase
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.PrayerName
import com.example.hijri.HijriDateProvider
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.NotificationActionReceiver
import com.example.prayer.PrayerOccurrenceFactory
import com.example.prayer.PrayerScheduleService
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Classic RemoteViews widgets synced with in-app Light, Dark, OLED Black, Auto Solar, Scheduled,
 * Warm Night Tint, Accent Preset, and 12h/24h clock settings.
 */
class WidgetUpdateCoordinator(context: Context) {

    private val context = context.applicationContext ?: context
    private val database = NamazDatabase.get(this.context)
    private val settingsRepository = SettingsRepository(this.context)
    private val factory = PrayerOccurrenceFactory(AdhanPrayerCalculator(), MosqueScheduleResolver())
    private val scheduleService = PrayerScheduleService(factory)
    private val hijriProvider = HijriDateProvider()

    suspend fun refreshAll() {
        refreshIds(TodayWidgetProvider::class.java, widgetIds(TodayWidgetProvider::class.java))
        refreshIds(CompactWidgetProvider::class.java, widgetIds(CompactWidgetProvider::class.java))
        refreshIds(CombinedWidgetProvider::class.java, widgetIds(CombinedWidgetProvider::class.java))
        refreshIds(QiblaWidgetProvider::class.java, widgetIds(QiblaWidgetProvider::class.java))
        refreshIds(HijriWidgetProvider::class.java, widgetIds(HijriWidgetProvider::class.java))
        refreshIds(FullScheduleWidgetProvider::class.java, widgetIds(FullScheduleWidgetProvider::class.java))
    }

    suspend fun refreshIds(providerClass: Class<*>, ids: IntArray) {
        if (ids.isEmpty()) return
        val settings = settingsRepository.current()
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val snapshot = WidgetSnapshotBuilder.computeSnapshot(
            database = database,
            scheduleService = scheduleService,
            hijriProvider = hijriProvider,
            settings = settings,
            systemDark = systemDark
        ) ?: run {
            val fallbackPalette = resolveWidgetPalette(settings = settings, systemDark = systemDark)
            renderSetup(providerClass, ids, fallbackPalette)
            return
        }
        val palette = snapshot.palette
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
        val layout = layoutFor(providerClass)
        ids.forEach { widgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, layout)
                views.setInt(R.id.widget_root, "setBackgroundResource", palette.backgroundRes)
                when (layout) {
                    R.layout.widget_compact -> {
                        views.setTextViewText(R.id.widget_prayer, snapshot.nextPrayerTitle)
                        views.setTextViewText(R.id.widget_time, snapshot.timeLabel)
                        views.setTextColor(R.id.widget_prayer, palette.primaryColor)
                        views.setTextColor(R.id.widget_time, palette.accentColor)
                        bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                    }

                    R.layout.widget_qibla -> {
                        views.setTextViewText(R.id.widget_qibla_bearing, snapshot.qiblaLabel)
                        views.setTextViewText(R.id.widget_qibla_status, snapshot.qiblaDetail)
                        views.setTextColor(R.id.widget_qibla_heading, palette.secondaryColor)
                        views.setTextColor(R.id.widget_qibla_bearing, palette.accentColor)
                        views.setTextColor(R.id.widget_qibla_status, palette.secondaryColor)
                        bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_QIBLA, 9001))
                    }

                    R.layout.widget_hijri -> {
                        views.setTextViewText(R.id.widget_hijri_date, snapshot.hijriLabel)
                        views.setTextViewText(R.id.widget_status, snapshot.mosqueName)
                        views.setTextColor(R.id.widget_hijri_heading, palette.secondaryColor)
                        views.setTextColor(R.id.widget_hijri_date, palette.primaryColor)
                        views.setTextColor(R.id.widget_status, palette.secondaryColor)
                        bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                    }

                    R.layout.widget_full_schedule -> bindFullScheduleWidget(views, providerClass, snapshot, palette)

                    else -> bindStandardWidget(views, layout, providerClass, snapshot, palette)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }

    private fun bindFullScheduleWidget(
        views: RemoteViews,
        providerClass: Class<*>,
        snapshot: WidgetSnapshot,
        palette: WidgetPalette
    ) {
        views.setTextViewText(R.id.widget_mosque, snapshot.mosqueName)
        views.setViewVisibility(R.id.widget_hijri, if (snapshot.showHijri) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.widget_hijri, snapshot.hijriLabel)
        views.setTextViewText(R.id.widget_status, snapshot.sourceLabel)
        views.setTextColor(R.id.widget_mosque, palette.primaryColor)
        views.setTextColor(R.id.widget_refresh, palette.accentColor)
        views.setTextColor(R.id.widget_hijri, palette.secondaryColor)
        views.setTextColor(R.id.widget_status, palette.secondaryColor)
        val rowPairs = listOf(
            PrayerName.FAJR to (R.id.widget_row_fajr_name to R.id.widget_row_fajr_time),
            PrayerName.DHUHR to (R.id.widget_row_dhuhr_name to R.id.widget_row_dhuhr_time),
            PrayerName.ASR to (R.id.widget_row_asr_name to R.id.widget_row_asr_time),
            PrayerName.MAGHRIB to (R.id.widget_row_maghrib_name to R.id.widget_row_maghrib_time),
            PrayerName.ISHA to (R.id.widget_row_isha_name to R.id.widget_row_isha_time)
        )
        rowPairs.forEach { (prayer, viewIds) ->
            val row = snapshot.fullScheduleRows.firstOrNull { it.prayer == prayer }
            val nameText = if (row?.isNext == true) "▸ ${prayer.title}" else prayer.title
            val color = if (row?.isNext == true) palette.accentColor else palette.primaryColor
            views.setTextViewText(viewIds.first, nameText)
            views.setTextViewText(viewIds.second, row?.timeSummary ?: "—")
            views.setTextColor(viewIds.first, color)
            views.setTextColor(viewIds.second, color)
        }
        bindClickIntent(views, R.id.widget_refresh, refreshWidgetIntent(providerClass, 9105))
        bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
    }

    private fun bindStandardWidget(
        views: RemoteViews,
        layout: Int,
        providerClass: Class<*>,
        snapshot: WidgetSnapshot,
        palette: WidgetPalette
    ) {
        views.setTextViewText(R.id.widget_mosque, snapshot.mosqueName)
        views.setTextViewText(R.id.widget_prayer, snapshot.nextPrayerTitle)
        views.setTextViewText(R.id.widget_prayer_arabic, snapshot.nextPrayerArabic)
        views.setTextViewText(R.id.widget_time, snapshot.timeLabel)
        views.setTextViewText(R.id.widget_countdown, snapshot.countdownLabel)
        views.setTextViewText(R.id.widget_status, snapshot.sourceLabel)
        views.setViewVisibility(R.id.widget_iqamah, if (snapshot.showIqamah) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.widget_iqamah, snapshot.iqamahLabel?.let { "Iqamah $it" } ?: "Iqamah not entered")

        val useLiveChronometer = !snapshot.isTomorrow &&
            snapshot.countdownMillis in 1_000L until 24L * 60 * 60 * 1000L
        if (useLiveChronometer) {
            views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
            views.setChronometer(
                R.id.widget_chronometer,
                SystemClock.elapsedRealtime() + snapshot.countdownMillis,
                "in %s",
                true
            )
            views.setChronometerCountDown(R.id.widget_chronometer, true)
            views.setTextColor(R.id.widget_chronometer, palette.primaryColor)
            views.setViewVisibility(R.id.widget_countdown, View.INVISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_chronometer, View.GONE)
            views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
        }

        val markLabel = if (snapshot.alreadyMarkedActivePrayer) {
            "✓ ${snapshot.activePrayerTitle} Logged"
        } else {
            "✓ Prayed (${snapshot.activePrayerTitle})"
        }
        views.setViewVisibility(R.id.widget_mark_prayed, View.VISIBLE)
        views.setTextViewText(R.id.widget_mark_prayed, markLabel)
        views.setTextColor(
            R.id.widget_mark_prayed,
            if (snapshot.alreadyMarkedActivePrayer) palette.secondaryColor else palette.accentColor
        )
        bindClickIntent(
            views,
            R.id.widget_mark_prayed,
            markPrayedIntent(
                prayerKey = snapshot.activePrayerKey,
                trackingDate = snapshot.trackingDateIso,
                mosqueId = snapshot.mosqueId,
                requestCode = if (layout == R.layout.widget_combined) 9201 else 9200
            )
        )

        views.setTextColor(R.id.widget_mosque, palette.secondaryColor)
        views.setTextColor(R.id.widget_refresh, palette.accentColor)
        views.setTextColor(R.id.widget_prayer, palette.primaryColor)
        views.setTextColor(R.id.widget_prayer_arabic, palette.secondaryColor)
        views.setTextColor(R.id.widget_time, palette.accentColor)
        views.setTextColor(R.id.widget_iqamah, palette.secondaryColor)
        views.setTextColor(R.id.widget_countdown, palette.primaryColor)
        views.setTextColor(R.id.widget_status, palette.secondaryColor)

        bindClickIntent(
            views,
            R.id.widget_refresh,
            refreshWidgetIntent(providerClass, if (layout == R.layout.widget_combined) 9101 else 9100)
        )
        if (layout == R.layout.widget_combined) {
            views.setViewVisibility(R.id.widget_hijri, if (snapshot.showHijri) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.widget_hijri, snapshot.hijriLabel)
            views.setTextColor(R.id.widget_hijri, palette.secondaryColor)
            views.setTextColor(R.id.widget_qibla, palette.accentColor)
            bindClickIntent(views, R.id.widget_qibla, openAppIntent(MainActivity.DESTINATION_QIBLA, 9001))
        }
        bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
    }

    private fun renderSetup(providerClass: Class<*>, ids: IntArray, palette: WidgetPalette) {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
        val layout = layoutFor(providerClass)
        ids.forEach { widgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, layout)
                views.setInt(R.id.widget_root, "setBackgroundResource", palette.backgroundRes)
            when (layout) {
                R.layout.widget_compact -> {
                    views.setTextViewText(R.id.widget_prayer, "Namaz Times")
                    views.setTextViewText(R.id.widget_time, "—")
                    views.setTextColor(R.id.widget_prayer, palette.primaryColor)
                    views.setTextColor(R.id.widget_time, palette.accentColor)
                    bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }
                R.layout.widget_qibla -> {
                    views.setTextViewText(R.id.widget_qibla_bearing, "—")
                    views.setTextViewText(R.id.widget_qibla_status, "Add a place to find Qibla")
                    views.setTextColor(R.id.widget_qibla_heading, palette.secondaryColor)
                    views.setTextColor(R.id.widget_qibla_bearing, palette.accentColor)
                    views.setTextColor(R.id.widget_qibla_status, palette.secondaryColor)
                    bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_QIBLA, 9001))
                }
                R.layout.widget_hijri -> {
                    views.setTextViewText(R.id.widget_hijri_date, "Hijri date")
                    views.setTextViewText(R.id.widget_status, "Open the app to set up")
                    views.setTextColor(R.id.widget_hijri_heading, palette.secondaryColor)
                    views.setTextColor(R.id.widget_hijri_date, palette.primaryColor)
                    views.setTextColor(R.id.widget_status, palette.secondaryColor)
                    bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }
                R.layout.widget_full_schedule -> {
                    views.setTextViewText(R.id.widget_mosque, "Namaz Times")
                    views.setTextViewText(R.id.widget_hijri, "Open app to configure a place")
                    views.setTextViewText(R.id.widget_status, "Tap to set up")
                    views.setTextColor(R.id.widget_mosque, palette.primaryColor)
                    views.setTextColor(R.id.widget_refresh, palette.accentColor)
                    views.setTextColor(R.id.widget_hijri, palette.secondaryColor)
                    views.setTextColor(R.id.widget_status, palette.secondaryColor)
                    listOf(
                        R.id.widget_row_fajr_name to R.id.widget_row_fajr_time,
                        R.id.widget_row_dhuhr_name to R.id.widget_row_dhuhr_time,
                        R.id.widget_row_asr_name to R.id.widget_row_asr_time,
                        R.id.widget_row_maghrib_name to R.id.widget_row_maghrib_time,
                        R.id.widget_row_isha_name to R.id.widget_row_isha_time
                    ).forEach { (nameId, timeId) ->
                        views.setTextColor(nameId, palette.primaryColor)
                        views.setTextViewText(timeId, "—")
                        views.setTextColor(timeId, palette.secondaryColor)
                    }
                    bindClickIntent(views, R.id.widget_refresh, refreshWidgetIntent(providerClass, 9105))
                    bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }
                else -> {
                    views.setTextViewText(R.id.widget_mosque, "Namaz Times")
                    views.setTextViewText(R.id.widget_prayer, "Set up your mosque")
                    views.setTextViewText(R.id.widget_prayer_arabic, "")
                    views.setTextViewText(R.id.widget_time, "—")
                    views.setTextViewText(R.id.widget_iqamah, "Iqamah not entered")
                    views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                    views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                    views.setTextViewText(R.id.widget_countdown, "Open the app to add a place and mosque.")
                    views.setViewVisibility(R.id.widget_mark_prayed, View.GONE)
                    views.setTextViewText(R.id.widget_status, "Tap to set up")
                    views.setTextColor(R.id.widget_mosque, palette.secondaryColor)
                    views.setTextColor(R.id.widget_refresh, palette.accentColor)
                    views.setTextColor(R.id.widget_prayer, palette.primaryColor)
                    views.setTextColor(R.id.widget_time, palette.accentColor)
                    views.setTextColor(R.id.widget_iqamah, palette.secondaryColor)
                    views.setTextColor(R.id.widget_countdown, palette.primaryColor)
                    views.setTextColor(R.id.widget_status, palette.secondaryColor)
                    bindClickIntent(
                        views,
                        R.id.widget_refresh,
                        refreshWidgetIntent(providerClass, if (layout == R.layout.widget_combined) 9101 else 9100)
                    )
                    if (layout == R.layout.widget_combined) {
                        views.setTextViewText(R.id.widget_hijri, "")
                        views.setTextColor(R.id.widget_qibla, palette.accentColor)
                    }
                    bindClickIntent(views, R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }
            }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }

    private fun bindClickIntent(views: RemoteViews, viewId: Int, pendingIntent: android.app.PendingIntent?) {
        pendingIntent?.let { views.setOnClickPendingIntent(viewId, it) }
    }

    private fun openAppIntent(destination: String, requestCode: Int): android.app.PendingIntent? = runCatching {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = Uri.parse("namaz-times://open/$destination")
            putExtra(MainActivity.EXTRA_DESTINATION, destination)
        }
        android.app.PendingIntent.getActivity(
            context, requestCode, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
    }.getOrNull()

    private fun refreshWidgetIntent(providerClass: Class<*>, requestCode: Int): android.app.PendingIntent? = runCatching {
        val intent = Intent(context, providerClass).apply { action = ACTION_WIDGET_REFRESH }
        android.app.PendingIntent.getBroadcast(
            context, requestCode, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
    }.getOrNull()

    private fun markPrayedIntent(
        prayerKey: String,
        trackingDate: String,
        mosqueId: String?,
        requestCode: Int
    ): android.app.PendingIntent? = runCatching {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_MARK_PRAYED
            data = Uri.parse("namaz-times://widget-mark/$prayerKey/$trackingDate")
            putExtra(NotificationActionReceiver.EXTRA_PRAYER, prayerKey)
            putExtra(NotificationActionReceiver.EXTRA_TRACKING_DATE, trackingDate)
            putExtra(NotificationActionReceiver.EXTRA_MOSQUE_ID, mosqueId)
        }
        android.app.PendingIntent.getBroadcast(
            context, requestCode, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
    }.getOrNull()

    private fun layoutFor(providerClass: Class<*>): Int = when (providerClass) {
        CombinedWidgetProvider::class.java -> R.layout.widget_combined
        CompactWidgetProvider::class.java -> R.layout.widget_compact
        QiblaWidgetProvider::class.java -> R.layout.widget_qibla
        HijriWidgetProvider::class.java -> R.layout.widget_hijri
        FullScheduleWidgetProvider::class.java -> R.layout.widget_full_schedule
        else -> R.layout.widget_today
    }

    private fun widgetIds(providerClass: Class<*>): IntArray =
        runCatching {
            AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, providerClass))
        }.getOrNull() ?: intArrayOf()

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.widgets.ACTION_WIDGET_REFRESH"

        internal fun dispatchWidgetRefresh(
            context: Context,
            providerClass: Class<*>,
            ids: IntArray,
            pendingResult: BroadcastReceiver.PendingResult?,
            tag: String
        ) {
            val appContext = context.applicationContext ?: context
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    withTimeout(8_500L) {
                        val targetIds = if (ids.isEmpty()) {
                            runCatching {
                                AppWidgetManager.getInstance(appContext)
                                    ?.getAppWidgetIds(ComponentName(appContext, providerClass))
                            }.getOrNull() ?: intArrayOf()
                        } else {
                            ids
                        }
                        WidgetUpdateCoordinator(appContext).refreshIds(providerClass, targetIds)
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (error: Throwable) {
                    Log.e(tag, "Widget refresh failed", error)
                } finally {
                    runCatching { pendingResult?.finish() }
                }
            }
        }

        fun resolveWidgetPalette(
            settings: AppSettings,
            systemDark: Boolean,
            todayFajr: Instant? = null,
            todayMaghrib: Instant? = null,
            todayIsha: Instant? = null,
            now: Instant = Instant.now(),
            fallbackLocalTime: LocalTime = LocalTime.now()
        ): WidgetPalette = WidgetSnapshotBuilder.resolveWidgetPalette(
            settings = settings,
            systemDark = systemDark,
            todayFajr = todayFajr,
            todayMaghrib = todayMaghrib,
            todayIsha = todayIsha,
            now = now,
            fallbackLocalTime = fallbackLocalTime
        )
    }
}
