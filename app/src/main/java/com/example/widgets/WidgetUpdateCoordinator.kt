package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.R
import com.example.core.design.ThemeMode
import com.example.core.design.isPostIshaNightNow
import com.example.core.design.resolveAppColors
import com.example.core.design.resolveEffectiveTheme
import com.example.core.time.formatClock
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.PrayerHistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.HijriSettings
import com.example.domain.model.PrayerName
import com.example.hijri.HijriDateProvider
import com.example.prayer.AdhanPrayerCalculator
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.NotificationActionReceiver
import com.example.prayer.PrayerOccurrenceFactory
import com.example.prayer.PrayerScheduleService
import com.example.qibla.QiblaCalculator
import java.time.Instant
import java.time.LocalTime
import kotlin.math.roundToInt

data class WidgetPalette(
    @param:DrawableRes val backgroundRes: Int,
    val primaryColor: Int,
    val secondaryColor: Int,
    val accentColor: Int
)

data class WidgetPrayerRow(
    val prayer: PrayerName,
    val title: String,
    val timeSummary: String,
    val isNext: Boolean
)

data class WidgetSnapshot(
    val mosqueName: String,
    val nextPrayerTitle: String,
    val nextPrayerArabic: String,
    val timeLabel: String,
    val iqamahLabel: String?,
    val countdownLabel: String,
    val countdownMillis: Long,
    val isTomorrow: Boolean,
    val activePrayerKey: String,
    val activePrayerTitle: String,
    val trackingDateIso: String,
    val mosqueId: String?,
    val alreadyMarkedActivePrayer: Boolean,
    val showIqamah: Boolean,
    val showHijri: Boolean,
    val sourceLabel: String,
    val hijriLabel: String,
    val qiblaLabel: String,
    val qiblaDetail: String,
    val stale: Boolean,
    val palette: WidgetPalette,
    val fullScheduleRows: List<WidgetPrayerRow>
)

/**
 * Classic RemoteViews widgets synced with in-app Light, Dark, OLED Black, Auto Solar, Scheduled,
 * Warm Night Tint, Accent Preset, and 12h/24h clock settings.
 */
class WidgetUpdateCoordinator(private val context: Context) {

    private val database = NamazDatabase.get(context)
    private val settingsRepository = SettingsRepository(context)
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
        val snapshot = computeSnapshot(settings, systemDark) ?: run {
            val fallbackPalette = resolveWidgetPalette(settings = settings, systemDark = systemDark)
            renderSetup(providerClass, ids, fallbackPalette)
            return
        }
        val palette = snapshot.palette
        val manager = AppWidgetManager.getInstance(context)
        val layout = layoutFor(providerClass)
        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, layout)
            views.setInt(R.id.widget_root, "setBackgroundResource", palette.backgroundRes)
            when (layout) {
                R.layout.widget_compact -> {
                    views.setTextViewText(R.id.widget_prayer, snapshot.nextPrayerTitle)
                    views.setTextViewText(R.id.widget_time, snapshot.timeLabel)
                    views.setTextColor(R.id.widget_prayer, palette.primaryColor)
                    views.setTextColor(R.id.widget_time, palette.accentColor)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }

                R.layout.widget_qibla -> {
                    views.setTextViewText(R.id.widget_qibla_bearing, snapshot.qiblaLabel)
                    views.setTextViewText(R.id.widget_qibla_status, snapshot.qiblaDetail)
                    views.setTextColor(R.id.widget_qibla_heading, palette.secondaryColor)
                    views.setTextColor(R.id.widget_qibla_bearing, palette.accentColor)
                    views.setTextColor(R.id.widget_qibla_status, palette.secondaryColor)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_QIBLA, 9001))
                }

                R.layout.widget_hijri -> {
                    views.setTextViewText(R.id.widget_hijri_date, snapshot.hijriLabel)
                    views.setTextViewText(R.id.widget_status, snapshot.mosqueName)
                    views.setTextColor(R.id.widget_hijri_heading, palette.secondaryColor)
                    views.setTextColor(R.id.widget_hijri_date, palette.primaryColor)
                    views.setTextColor(R.id.widget_status, palette.secondaryColor)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }

                R.layout.widget_full_schedule -> {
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
                    views.setOnClickPendingIntent(
                        R.id.widget_refresh,
                        refreshWidgetIntent(providerClass, 9105)
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }

                else -> {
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
                    views.setOnClickPendingIntent(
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

                    views.setOnClickPendingIntent(
                        R.id.widget_refresh,
                        refreshWidgetIntent(
                            providerClass,
                            if (layout == R.layout.widget_combined) 9101 else 9100
                        )
                    )
                    if (layout == R.layout.widget_combined) {
                        views.setViewVisibility(R.id.widget_hijri, if (snapshot.showHijri) View.VISIBLE else View.GONE)
                        views.setTextViewText(R.id.widget_hijri, snapshot.hijriLabel)
                        views.setTextColor(R.id.widget_hijri, palette.secondaryColor)
                        views.setTextColor(R.id.widget_qibla, palette.accentColor)
                        views.setOnClickPendingIntent(R.id.widget_qibla, openAppIntent(MainActivity.DESTINATION_QIBLA, 9001))
                    }
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun renderSetup(providerClass: Class<*>, ids: IntArray, palette: WidgetPalette) {
        val manager = AppWidgetManager.getInstance(context)
        val layout = layoutFor(providerClass)
        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, layout)
            views.setInt(R.id.widget_root, "setBackgroundResource", palette.backgroundRes)
            when (layout) {
                R.layout.widget_compact -> {
                    views.setTextViewText(R.id.widget_prayer, "Namaz Times")
                    views.setTextViewText(R.id.widget_time, "—")
                    views.setTextColor(R.id.widget_prayer, palette.primaryColor)
                    views.setTextColor(R.id.widget_time, palette.accentColor)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }

                R.layout.widget_qibla -> {
                    views.setTextViewText(R.id.widget_qibla_bearing, "—")
                    views.setTextViewText(R.id.widget_qibla_status, "Add a place to find Qibla")
                    views.setTextColor(R.id.widget_qibla_heading, palette.secondaryColor)
                    views.setTextColor(R.id.widget_qibla_bearing, palette.accentColor)
                    views.setTextColor(R.id.widget_qibla_status, palette.secondaryColor)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_QIBLA, 9001))
                }

                R.layout.widget_hijri -> {
                    views.setTextViewText(R.id.widget_hijri_date, "Hijri date")
                    views.setTextViewText(R.id.widget_status, "Open the app to set up")
                    views.setTextColor(R.id.widget_hijri_heading, palette.secondaryColor)
                    views.setTextColor(R.id.widget_hijri_date, palette.primaryColor)
                    views.setTextColor(R.id.widget_status, palette.secondaryColor)
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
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
                    views.setOnClickPendingIntent(R.id.widget_refresh, refreshWidgetIntent(providerClass, 9105))
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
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
                    views.setOnClickPendingIntent(
                        R.id.widget_refresh,
                        refreshWidgetIntent(
                            providerClass,
                            if (layout == R.layout.widget_combined) 9101 else 9100
                        )
                    )
                    if (layout == R.layout.widget_combined) {
                        views.setTextViewText(R.id.widget_hijri, "")
                        views.setTextColor(R.id.widget_qibla, palette.accentColor)
                    }
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(MainActivity.DESTINATION_TODAY, 9000))
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    private suspend fun computeSnapshot(settings: AppSettings, systemDark: Boolean): WidgetSnapshot? {
        val snapshot = MosqueRepository(database).snapshot()
        val now = Instant.now()
        val today = scheduleService.buildToday(settings, snapshot, now)
        val next = today.next ?: return null

        val zone = today.zone
        val timeLabel = formatClock(next.instant, zone, settings.use24HourClock)
        val iqamahLabel = next.iqamah?.let { formatClock(it, zone, settings.use24HourClock) }
        val countdownMillis = next.instant.toEpochMilli() - now.toEpochMilli()
        val countdown = when {
            next.isTomorrow -> "Tomorrow · ${formatCountdown(countdownMillis)}"
            else -> formatCountdown(countdownMillis)
        }
        val fajr = today.resolved[PrayerName.FAJR]?.adhan
        val maghrib = today.resolved[PrayerName.MAGHRIB]?.adhan
        val isha = today.resolved[PrayerName.ISHA]?.adhan
        val maghribPassed = maghrib != null && now.isAfter(maghrib)
        val hijri = hijriProvider.hijriFor(
            date = today.today,
            settings = HijriSettings(
                adjustmentDays = settings.hijriAdjustmentDays,
                sunsetBoundary = settings.hijriSunsetBoundary
            ),
            maghribPassed = maghribPassed
        )
        val stale = settings.lastSuccessfulRebuildMillis == null ||
            now.toEpochMilli() - settings.lastSuccessfulRebuildMillis > 24 * 60 * 60 * 1000L
        val coordinates = today.place?.let { place ->
            place.latitude?.let { lat -> place.longitude?.let { lon -> lat to lon } }
        } ?: today.mosque?.let { mosque ->
            mosque.latitude?.let { lat -> mosque.longitude?.let { lon -> lat to lon } }
        }
        val qiblaLabel = coordinates?.let { (lat, lon) ->
            "${QiblaCalculator.bearingFromTrueNorth(lat, lon).roundToInt()}°"
        } ?: "—"
        val qiblaDetail = if (coordinates != null) {
            "From true north · tap to open"
        } else {
            "Add a place to find Qibla"
        }

        val palette = resolveWidgetPalette(
            settings = settings,
            systemDark = systemDark,
            todayFajr = fajr,
            todayMaghrib = maghrib,
            todayIsha = isha,
            now = now
        )

        val currentEnteredPrayer = PrayerName.obligatories.lastOrNull { p ->
            val adhan = today.resolved[p]?.adhan
            adhan != null && !adhan.isAfter(now)
        } ?: next.prayer
        val todayHistory = runCatching { PrayerHistoryRepository(database).historyForDate(today.today) }
            .getOrDefault(emptyList())
        val alreadyMarkedActivePrayer = todayHistory.any { it.prayer == currentEnteredPrayer }

        val fullRows = PrayerName.obligatories.map { prayer ->
            val resolved = today.resolved[prayer]
            val adhanText = resolved?.adhan?.let { formatClock(it, zone, settings.use24HourClock) } ?: "—"
            val iqamahText = if (settings.widgetShowIqamah) {
                resolved?.iqamah?.let { " / ${formatClock(it, zone, settings.use24HourClock)}" } ?: ""
            } else {
                ""
            }
            WidgetPrayerRow(
                prayer = prayer,
                title = prayer.title,
                timeSummary = "$adhanText$iqamahText",
                isNext = !next.isTomorrow && next.prayer == prayer
            )
        }

        return WidgetSnapshot(
            mosqueName = today.mosque?.name ?: "Calculated — travel mode",
            nextPrayerTitle = next.prayer.title,
            nextPrayerArabic = next.prayer.arabicTitle,
            timeLabel = timeLabel,
            iqamahLabel = iqamahLabel,
            countdownLabel = countdown,
            countdownMillis = countdownMillis.coerceAtLeast(0L),
            isTomorrow = next.isTomorrow,
            activePrayerKey = currentEnteredPrayer.name,
            activePrayerTitle = currentEnteredPrayer.title,
            trackingDateIso = today.today.toString(),
            mosqueId = today.mosque?.id,
            alreadyMarkedActivePrayer = alreadyMarkedActivePrayer,
            showIqamah = settings.widgetShowIqamah,
            showHijri = settings.widgetShowHijri,
            sourceLabel = if (stale) {
                "${next.source.label} · last updated earlier"
            } else {
                "${next.source.label} · ${today.calculationLabel}"
            },
            hijriLabel = hijri.formatted + if (hijri.isAdjusted) " (adjusted)" else "",
            qiblaLabel = qiblaLabel,
            qiblaDetail = qiblaDetail,
            stale = stale,
            palette = palette,
            fullScheduleRows = fullRows
        )
    }

    private fun formatCountdown(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 24 -> "in ${hours / 24}d ${hours % 24}h"
            hours > 0 -> "in ${hours}h ${minutes}m"
            else -> "in ${minutes}m"
        }
    }

    private fun openAppIntent(destination: String, requestCode: Int): android.app.PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = Uri.parse("namaz-times://open/$destination")
            putExtra(MainActivity.EXTRA_DESTINATION, destination)
        }
        return android.app.PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun refreshWidgetIntent(providerClass: Class<*>, requestCode: Int): android.app.PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_WIDGET_REFRESH
        }
        return android.app.PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun markPrayedIntent(
        prayerKey: String,
        trackingDate: String,
        mosqueId: String?,
        requestCode: Int
    ): android.app.PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_MARK_PRAYED
            data = Uri.parse("namaz-times://widget-mark/$prayerKey/$trackingDate")
            putExtra(NotificationActionReceiver.EXTRA_PRAYER, prayerKey)
            putExtra(NotificationActionReceiver.EXTRA_TRACKING_DATE, trackingDate)
            putExtra(NotificationActionReceiver.EXTRA_MOSQUE_ID, mosqueId)
        }
        return android.app.PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun layoutFor(providerClass: Class<*>): Int = when (providerClass) {
        CombinedWidgetProvider::class.java -> R.layout.widget_combined
        CompactWidgetProvider::class.java -> R.layout.widget_compact
        QiblaWidgetProvider::class.java -> R.layout.widget_qibla
        HijriWidgetProvider::class.java -> R.layout.widget_hijri
        FullScheduleWidgetProvider::class.java -> R.layout.widget_full_schedule
        else -> R.layout.widget_today
    }

    private fun widgetIds(providerClass: Class<*>): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, providerClass))

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.widgets.ACTION_WIDGET_REFRESH"

        fun resolveWidgetPalette(
            settings: AppSettings,
            systemDark: Boolean,
            todayFajr: Instant? = null,
            todayMaghrib: Instant? = null,
            todayIsha: Instant? = null,
            now: Instant = Instant.now(),
            fallbackLocalTime: LocalTime = LocalTime.now()
        ): WidgetPalette {
            val mode = ThemeMode.fromPref(settings.themeMode)
            val (dark, amoled) = resolveEffectiveTheme(
                mode = mode,
                systemDark = systemDark,
                todayFajr = todayFajr,
                todayMaghrib = todayMaghrib,
                now = now,
                fallbackLocalTime = fallbackLocalTime,
                scheduledStartMinutes = settings.scheduledDarkStartMinutes,
                scheduledEndMinutes = settings.scheduledDarkEndMinutes
            )
            val warmNight = settings.warmNightTintEnabled &&
                isPostIshaNightNow(todayFajr, todayIsha, now, fallbackLocalTime)
            val colors = resolveAppColors(
                isDark = dark,
                isAmoled = amoled,
                accentPreset = settings.accentPreset,
                highContrast = settings.highContrastGlass,
                warmNightTint = warmNight
            )
            val bgRes = when {
                amoled -> R.drawable.widget_bg_amoled
                dark && warmNight -> R.drawable.widget_bg_warm_night
                dark -> R.drawable.widget_bg_dark
                else -> R.drawable.widget_bg_light
            }
            return WidgetPalette(
                backgroundRes = bgRes,
                primaryColor = colors.textPrimary.toArgb(),
                secondaryColor = colors.textSecondary.toArgb(),
                accentColor = colors.accent.toArgb()
            )
        }
    }
}
