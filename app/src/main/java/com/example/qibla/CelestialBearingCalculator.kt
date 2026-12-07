package com.example.qibla

import androidx.compose.runtime.Immutable
import com.example.core.time.safeRoundToInt
import java.time.Instant
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class CelestialBodyPosition(
    val name: String,
    val azimuthDegrees: Double,
    val altitudeDegrees: Double,
    val isAboveHorizon: Boolean,
    val relativeToQiblaDegrees: Double
) {
    val directionalCue: String
        get() {
            val rounded = kotlin.math.abs(relativeToQiblaDegrees).safeRoundToInt()
            return when {
                rounded <= 2 -> "Qibla aligns straight toward $name"
                relativeToQiblaDegrees > 0 -> "Turn ${rounded}° right from $name"
                else -> "Turn ${rounded}° left from $name"
            }
        }

    val horizonLabel: String
        get() = if (isAboveHorizon) {
            "Visible · ${altitudeDegrees.safeRoundToInt()}° alt"
        } else {
            "Below horizon (${altitudeDegrees.safeRoundToInt()}°)"
        }
}

@Immutable
data class CelestialSnapshot(
    val sun: CelestialBodyPosition,
    val moon: CelestialBodyPosition,
    val qiblaBearing: Double,
    val computedAtEpochMinute: Long
)

/**
 * Pure offline Jean Meeus solar and lunar horizontal position calculator (~1° accuracy).
 * Drives outdoor/indoor celestial Qibla cross-checking without network APIs or permissions.
 */
object CelestialBearingCalculator {

    fun snapshot(
        latitude: Double,
        longitude: Double,
        qiblaBearing: Double,
        instant: Instant = Instant.now()
    ): CelestialSnapshot {
        val safeLat = if (latitude.isFinite()) latitude.coerceIn(-90.0, 90.0) else 0.0
        val safeLon = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 0.0
        val safeBearing = if (qiblaBearing.isFinite()) qiblaBearing else 0.0
        val jd = julianDate(instant)
        val sunEq = solarEquatorial(jd)
        val moonEq = lunarEquatorial(jd)

        val sunH = equatorialToHorizontal(jd, safeLat, safeLon, sunEq.raDeg, sunEq.decDeg)
        val moonH = equatorialToHorizontal(jd, safeLat, safeLon, moonEq.raDeg, moonEq.decDeg)

        return CelestialSnapshot(
            sun = CelestialBodyPosition(
                name = "Sun",
                azimuthDegrees = sunH.azimuthDeg,
                altitudeDegrees = sunH.altitudeDeg,
                isAboveHorizon = sunH.altitudeDeg > -0.833,
                relativeToQiblaDegrees = signedDelta(fromAzimuth = sunH.azimuthDeg, toAzimuth = safeBearing)
            ),
            moon = CelestialBodyPosition(
                name = "Moon",
                azimuthDegrees = moonH.azimuthDeg,
                altitudeDegrees = moonH.altitudeDeg,
                isAboveHorizon = moonH.altitudeDeg > 0.0,
                relativeToQiblaDegrees = signedDelta(fromAzimuth = moonH.azimuthDeg, toAzimuth = safeBearing)
            ),
            qiblaBearing = normalizeDegrees(safeBearing),
            computedAtEpochMinute = instant.epochSecond / 60L
        )
    }

    /** Signed angle in (-180..+180], positive clockwise from [fromAzimuth] toward [toAzimuth]. */
    fun signedDelta(fromAzimuth: Double, toAzimuth: Double): Double {
        if (!fromAzimuth.isFinite() || !toAzimuth.isFinite()) return 0.0
        return ((toAzimuth - fromAzimuth + 540.0) % 360.0) - 180.0
    }

    private data class Equatorial(val raDeg: Double, val decDeg: Double)
    private data class Horizontal(val azimuthDeg: Double, val altitudeDeg: Double)

    private fun julianDate(instant: Instant): Double =
        (instant.toEpochMilli() / 86_400_000.0) + 2_440_587.5

    private fun solarEquatorial(jd: Double): Equatorial {
        val d = jd - 2_451_545.0
        val g = Math.toRadians(normalizeDegrees(357.529 + 0.98560028 * d))
        val q = normalizeDegrees(280.459 + 0.98564736 * d)
        val lambda = Math.toRadians(normalizeDegrees(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        val epsilon = Math.toRadians(23.439 - 0.00000036 * d)

        val ra = Math.toDegrees(atan2(cos(epsilon) * sin(lambda), cos(lambda)))
        val dec = Math.toDegrees(asin(sin(epsilon) * sin(lambda)))
        return Equatorial(normalizeDegrees(ra), dec)
    }

    private fun lunarEquatorial(jd: Double): Equatorial {
        val d = jd - 2_451_545.0
        val l0 = normalizeDegrees(218.316 + 13.176396 * d)
        val m = Math.toRadians(normalizeDegrees(134.963 + 13.064993 * d))
        val f = Math.toRadians(normalizeDegrees(93.272 + 13.229350 * d))
        val dSun = Math.toRadians(normalizeDegrees(297.850 + 12.190749 * d))

        val lonDeg = l0 +
            6.289 * sin(m) +
            1.274 * sin(2.0 * dSun - m) +
            0.658 * sin(2.0 * dSun)
        val latDeg = 5.128 * sin(f) + 0.280 * sin(m + f)

        val lon = Math.toRadians(normalizeDegrees(lonDeg))
        val lat = Math.toRadians(latDeg)
        val epsilon = Math.toRadians(23.439 - 0.00000036 * d)

        val sinDec = sin(lat) * cos(epsilon) + cos(lat) * sin(epsilon) * sin(lon)
        val dec = Math.toDegrees(asin(sinDec.coerceIn(-1.0, 1.0)))
        val y = sin(lon) * cos(epsilon) - kotlin.math.tan(lat) * sin(epsilon)
        val x = cos(lon)
        val ra = Math.toDegrees(atan2(y, x))
        return Equatorial(normalizeDegrees(ra), dec)
    }

    private fun equatorialToHorizontal(
        jd: Double,
        latitudeDeg: Double,
        longitudeDeg: Double,
        raDeg: Double,
        decDeg: Double
    ): Horizontal {
        val d = jd - 2_451_545.0
        val gmstDeg = normalizeDegrees(280.46061837 + 360.98564736629 * d)
        val lstDeg = normalizeDegrees(gmstDeg + longitudeDeg)
        val ha = Math.toRadians(normalizeDegrees(lstDeg - raDeg))
        val lat = Math.toRadians(latitudeDeg)
        val dec = Math.toRadians(decDeg)

        val sinAlt = sin(dec) * sin(lat) + cos(dec) * cos(lat) * cos(ha)
        val alt = asin(sinAlt.coerceIn(-1.0, 1.0))

        // Azimuth measured clockwise from True North (0°=N, 90°=E, 180°=S, 270°=W)
        val y = -sin(ha) * cos(dec)
        val x = cos(lat) * sin(dec) - sin(lat) * cos(dec) * cos(ha)
        val azDeg = normalizeDegrees(atan2(y, x) * 180.0 / PI)

        return Horizontal(
            azimuthDeg = azDeg,
            altitudeDeg = Math.toDegrees(alt)
        )
    }

    private fun normalizeDegrees(value: Double): Double {
        if (!value.isFinite()) return 0.0
        val mod = value % 360.0
        return if (mod < 0.0) mod + 360.0 else mod
    }
}
