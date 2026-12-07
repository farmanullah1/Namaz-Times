package com.example.widgets

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import com.example.R
import com.example.core.design.ThemeMode
import com.example.core.design.isPostIshaNightNow
import com.example.core.design.resolveAppColors
import com.example.core.design.resolveEffectiveTheme
import com.example.core.time.formatClock
import com.example.core.time.safeRoundToInt
import com.example.data.local.NamazDatabase
import com.example.data.repository.MosqueRepository
import com.example.data.repository.PrayerHistoryRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.GeoMath
import com.example.domain.model.HijriSettings
import com.example.domain.model.PrayerName
import com.example.hijri.HijriDateProvider
import com.example.prayer.PrayerScheduleService
import com.example.qibla.QiblaCalculator
import java.time.Instant
import java.time.LocalTime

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

internal object WidgetSnapshotBuilder {

    suspend fun computeSnapshot(
        database: NamazDatabase,
        scheduleService: PrayerScheduleService,
        hijriProvider: HijriDateProvider,
        settings: AppSettings,
        systemDark: Boolean
    ): WidgetSnapshot? {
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
        val coordinates = listOfNotNull(
            today.place?.let { place ->
                place.latitude?.let { lat -> place.longitude?.let { lon -> lat to lon } }
            },
            today.mosque?.let { mosque ->
                mosque.latitude?.let { lat -> mosque.longitude?.let { lon -> lat to lon } }
            },
            settings.lastLocation?.let { loc -> loc.latitude to loc.longitude }
        ).firstOrNull { (lat, lon) -> GeoMath.isValidLatitude(lat) && GeoMath.isValidLongitude(lon) }

        val qiblaLabel = coordinates?.let { (lat, lon) ->
            "${QiblaCalculator.bearingFromTrueNorth(lat, lon).safeRoundToInt()}°"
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

    fun formatCountdown(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 24 -> "in ${hours / 24}d ${hours % 24}h"
            hours > 0 -> "in ${hours}h ${minutes}m"
            else -> "in ${minutes}m"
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
            accentColor = colors.accentInk.toArgb()
        )
    }
}
