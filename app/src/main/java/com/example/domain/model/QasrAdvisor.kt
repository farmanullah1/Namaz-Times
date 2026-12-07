package com.example.domain.model

import androidx.compose.runtime.Immutable
import com.example.core.time.safeRoundToInt

@Immutable
data class QasrStatus(
    val isTraveling: Boolean,
    val isManualOverride: Boolean,
    val distanceKm: Double?,
    val thresholdKm: Double,
    val homeLabel: String?,
    val currentLabel: String?,
    val advisoryTitle: String,
    val advisoryBody: String
)

/**
 * Computes an advisory Qasr travel indicator from the distance between the user's configured
 * Home Place (or primary priority place) and the current active location/place/mosque.
 * Never makes a binding religious ruling; reminds users to confirm with a trusted scholar.
 */
object QasrAdvisor {

    fun evaluate(
        settings: AppSettings,
        places: List<SavedPlace>,
        activePlace: SavedPlace?,
        activeMosque: MosqueProfile?
    ): QasrStatus {
        val homePlace = settings.homePlaceId?.let { id -> places.firstOrNull { it.id == id } }
            ?: places.firstOrNull { it.isPriorityLocation && it.latitude != null && it.longitude != null }

        val currentCoords: Pair<Double, Double>? = when {
            activePlace?.latitude != null && activePlace.longitude != null ->
                activePlace.latitude to activePlace.longitude
            activeMosque?.latitude != null && activeMosque.longitude != null ->
                activeMosque.latitude to activeMosque.longitude
            settings.lastLocation != null ->
                settings.lastLocation.latitude to settings.lastLocation.longitude
            else -> null
        }

        val currentLabel = activePlace?.displayName
            ?: activeMosque?.name
            ?: if (settings.lastLocation != null) "Current GPS area" else null

        val distanceKm: Double? = if (
            homePlace?.latitude != null &&
            homePlace.longitude != null &&
            currentCoords != null
        ) {
            if (activePlace?.id == homePlace.id) {
                0.0
            } else {
                GeoMath.distanceMeters(
                    homePlace.latitude,
                    homePlace.longitude,
                    currentCoords.first,
                    currentCoords.second
                ) / 1000.0
            }
        } else {
            null
        }

        val threshold = (if (settings.qasrThresholdKm.isFinite()) settings.qasrThresholdKm else 77.0).coerceIn(10.0, 500.0)
        val finiteDistance = distanceKm?.takeIf { it.isFinite() }
        val distanceTriggersQasr = finiteDistance != null && finiteDistance >= threshold
        val isTraveling = settings.manualTravelMode || distanceTriggersQasr
        val roundedDist = finiteDistance?.let { (it * 10.0).safeRoundToInt() / 10.0 }

        val title = when {
            settings.manualTravelMode -> "Qasr travel mode (manual)"
            distanceTriggersQasr && roundedDist != null -> "Qasr travel advisory (~${roundedDist} km from home)"
            homePlace == null -> "Set a Home place for Qasr distance"
            roundedDist != null -> "At home range (${roundedDist} km)"
            else -> "Home place: ${homePlace.displayName}"
        }

        val body = when {
            isTraveling ->
                "Advisory: If you are on a qualifying journey, 4-rak'ah obligatory prayers (Dhuhr, Asr, Isha) shorten to 2 rak'ahs. Follow your trusted scholar's ruling."
            homePlace == null ->
                "Assign a Home place in Places or Location settings to calculate distance automatically."
            distanceTriggersQasr.not() && roundedDist != null ->
                "Within ${threshold.safeRoundToInt()} km of ${homePlace.displayName}. You can still toggle manual Qasr mode in Location settings."
            else ->
                "Threshold set to ${threshold.safeRoundToInt()} km from ${homePlace.displayName}."
        }

        return QasrStatus(
            isTraveling = isTraveling,
            isManualOverride = settings.manualTravelMode,
            distanceKm = roundedDist,
            thresholdKm = threshold,
            homeLabel = homePlace?.displayName,
            currentLabel = currentLabel,
            advisoryTitle = title,
            advisoryBody = body
        )
    }
}
