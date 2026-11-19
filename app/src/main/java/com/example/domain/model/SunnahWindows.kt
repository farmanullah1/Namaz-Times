package com.example.domain.model

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Purely astronomy-derived voluntary worship windows calculated from resolved solar instants.
 * Returns null windows whenever underlying real coordinates / prayer instants are unavailable.
 */
data class SunnahWindows(
    val tahajjudStart: Instant?,
    val tahajjudEnd: Instant?,
    val ishraqStart: Instant?,
    val ishraqEnd: Instant?,
    val duhaStart: Instant?,
    val duhaEnd: Instant?
) {
    val hasAnyWindow: Boolean
        get() = (tahajjudStart != null && tahajjudEnd != null) ||
            (ishraqStart != null && ishraqEnd != null) ||
            (duhaStart != null && duhaEnd != null)

    companion object {
        fun calculate(
            maghrib: Instant?,
            fajr: Instant?,
            nextFajr: Instant?,
            sunrise: Instant?,
            dhuhr: Instant?,
            now: Instant = Instant.now()
        ): SunnahWindows {
            // Tahajjud (last third of the night):
            // If we are before today's Fajr, approximate night length using today's Maghrib..Fajr interval duration backwards,
            // or from today's Maghrib to tomorrow's Fajr when viewing evening / planning ahead.
            val (tahajjudStart, tahajjudEnd) = run {
                if (fajr != null && now.isBefore(fajr) && maghrib != null) {
                    // Use the expected night duration symmetrically (24h - daySpan) when previous Maghrib isn't passed
                    val approxNightMillis = Duration.between(fajr, maghrib).let { daySpan ->
                        (Duration.ofHours(24).toMillis() - daySpan.toMillis()).coerceIn(
                            Duration.ofHours(4).toMillis(),
                            Duration.ofHours(16).toMillis()
                        )
                    }
                    val start = fajr.minusMillis(approxNightMillis / 3)
                    start to fajr
                } else if (maghrib != null && nextFajr != null && maghrib.isBefore(nextFajr)) {
                    val nightSpan = Duration.between(maghrib, nextFajr).toMillis()
                    val start = maghrib.plusMillis((nightSpan * 2) / 3)
                    start to nextFajr
                } else if (maghrib != null && fajr != null && fajr.isBefore(maghrib)) {
                    val approxNightMillis = (Duration.ofHours(24).toMillis() - Duration.between(fajr, maghrib).toMillis())
                        .coerceIn(Duration.ofHours(4).toMillis(), Duration.ofHours(16).toMillis())
                    val approxNextFajr = maghrib.plusMillis(approxNightMillis)
                    val start = maghrib.plusMillis((approxNightMillis * 2) / 3)
                    start to approxNextFajr
                } else {
                    null to null
                }
            }

            // Ishraq starts ~15 minutes after true sunrise (once sun clears horizon) for a 20-minute window.
            val ishraqStart = sunrise?.plusSeconds(15 * 60L)
            val ishraqEnd = sunrise?.plusSeconds(35 * 60L)

            // Duha starts ~15 minutes after sunrise and ends 10 minutes before zenith (Dhuhr).
            val duhaStart = ishraqStart
            val duhaEnd = dhuhr?.minusSeconds(10 * 60L)?.takeIf { end ->
                duhaStart != null && end.isAfter(duhaStart)
            }

            return SunnahWindows(
                tahajjudStart = tahajjudStart,
                tahajjudEnd = tahajjudEnd,
                ishraqStart = ishraqStart,
                ishraqEnd = ishraqEnd,
                duhaStart = duhaStart,
                duhaEnd = duhaEnd
            )
        }
    }
}

enum class SolarSkyPhase(val label: String, val arabicLabel: String) {
    PRE_FAJR("Pre-Dawn", "السحر"),
    DAWN("Dawn Twilight", "الفجر"),
    MORNING("Morning Light", "الضحى"),
    SOLAR_NOON("Midday", "الظهر"),
    ASR_GOLDEN("Late Afternoon", "العصر"),
    MAGHRIB_DUSK("Sunset Horizon", "المغرب"),
    NIGHT("Starry Night", "الليل")
}

fun resolveSolarSkyPhase(
    resolved: Map<PrayerName, ResolvedPrayerTime>?,
    sunrise: Instant?,
    now: Instant = Instant.now(),
    zone: ZoneId = ZoneId.systemDefault()
): SolarSkyPhase {
    val fajr = resolved?.get(PrayerName.FAJR)?.adhan
    val dhuhr = resolved?.get(PrayerName.DHUHR)?.adhan
    val asr = resolved?.get(PrayerName.ASR)?.adhan
    val maghrib = resolved?.get(PrayerName.MAGHRIB)?.adhan
    val isha = resolved?.get(PrayerName.ISHA)?.adhan

    if (fajr != null && sunrise != null && dhuhr != null && asr != null && maghrib != null && isha != null) {
        return when {
            now.isBefore(fajr) -> {
                val twoHoursBefore = fajr.minusSeconds(2 * 3600L)
                if (!now.isBefore(twoHoursBefore)) SolarSkyPhase.PRE_FAJR else SolarSkyPhase.NIGHT
            }
            now.isBefore(sunrise) -> SolarSkyPhase.DAWN
            now.isBefore(dhuhr) -> SolarSkyPhase.MORNING
            now.isBefore(asr) -> SolarSkyPhase.SOLAR_NOON
            now.isBefore(maghrib) -> SolarSkyPhase.ASR_GOLDEN
            now.isBefore(isha) -> SolarSkyPhase.MAGHRIB_DUSK
            else -> SolarSkyPhase.NIGHT
        }
    }

    val localTime = now.atZone(zone).toLocalTime()
    return when {
        localTime < LocalTime.of(4, 0) -> SolarSkyPhase.NIGHT
        localTime < LocalTime.of(5, 15) -> SolarSkyPhase.PRE_FAJR
        localTime < LocalTime.of(6, 30) -> SolarSkyPhase.DAWN
        localTime < LocalTime.of(12, 0) -> SolarSkyPhase.MORNING
        localTime < LocalTime.of(15, 30) -> SolarSkyPhase.SOLAR_NOON
        localTime < LocalTime.of(18, 0) -> SolarSkyPhase.ASR_GOLDEN
        localTime < LocalTime.of(19, 30) -> SolarSkyPhase.MAGHRIB_DUSK
        else -> SolarSkyPhase.NIGHT
    }
}
