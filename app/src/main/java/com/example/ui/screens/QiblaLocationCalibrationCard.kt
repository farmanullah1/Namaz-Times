package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SourceChip
import com.example.core.design.SourceKind
import com.example.core.time.formatClock
import com.example.core.time.safeRoundToInt
import com.example.domain.model.GeoMath
import com.example.domain.model.LastLocation
import com.example.domain.model.MosqueProfile
import com.example.qibla.CompassAccuracy
import com.example.qibla.QiblaCalculator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun QiblaLocationCalibrationSection(
    sensorAvailable: Boolean,
    accuracy: CompassAccuracy,
    mosque: MosqueProfile?,
    locationSourceKind: SourceKind,
    locationSourceLabel: String,
    latitude: Double?,
    longitude: Double?,
    lastKnown: LastLocation?,
    manualLatitudeText: String,
    manualLongitudeText: String,
    manualError: String?,
    mapsError: String?,
    bearing: Double?,
    onRequestLocation: () -> Unit,
    onManualLatitudeChange: (String) -> Unit,
    onManualLongitudeChange: (String) -> Unit,
    onDismissManualError: () -> Unit,
    onApplyManualCoordinates: () -> Unit,
    onClearManualCoordinates: () -> Unit,
    onMapsErrorChange: (String?) -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val use24Hour = LocalUse24HourClock.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (sensorAvailable && (accuracy == CompassAccuracy.LOW || accuracy == CompassAccuracy.MODERATE)) {
            CalibrationGuidanceCard(accuracy = accuracy)
        }

        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Your location",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        SourceChip(
                            kind = locationSourceKind,
                            label = locationSourceLabel,
                            icon = if (mosque?.latitude != null) Icons.Outlined.Mosque else Icons.Filled.LocationOn
                        )
                    }
                }
                if (latitude != null && longitude != null) {
                    LabeledValue("Coordinates", String.format(Locale.US, "%.5f, %.5f", latitude, longitude))
                }
                if (lastKnown != null) {
                    val localDateTime = Instant.ofEpochMilli(lastKnown.timestampMillis).atZone(ZoneId.systemDefault())
                    val dayStr = localDateTime.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                    val clockStr = formatClock(localDateTime.toLocalTime(), use24Hour)
                    Text(
                        "Last GPS check $dayStr, $clockStr · within ${lastKnown.accuracyMeters.safeRoundToInt()} m",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                SecondaryGlassButton("Update location", onClick = onRequestLocation, modifier = Modifier.fillMaxWidth())

                val latParsed = manualLatitudeText.trim().toDoubleOrNull()
                val lonParsed = manualLongitudeText.trim().toDoubleOrNull()
                val latInvalid = (manualLatitudeText.isNotBlank() && (latParsed == null || !GeoMath.isValidLatitude(latParsed))) ||
                    (manualError != null && manualLatitudeText.isBlank())
                val lonInvalid = (manualLongitudeText.isNotBlank() && (lonParsed == null || !GeoMath.isValidLongitude(lonParsed))) ||
                    (manualError != null && manualLongitudeText.isBlank())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = manualLatitudeText,
                        onValueChange = onManualLatitudeChange,
                        label = { Text("Latitude") },
                        isError = latInvalid,
                        supportingText = if (latInvalid) { { Text("-90 to 90") } } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    GlassOutlinedTextField(
                        value = manualLongitudeText,
                        onValueChange = onManualLongitudeChange,
                        label = { Text("Longitude") },
                        isError = lonInvalid,
                        supportingText = if (lonInvalid) { { Text("-180 to 180") } } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                manualError?.let { msg ->
                    ErrorBanner(
                        title = "Invalid coordinates",
                        message = msg,
                        onDismiss = onDismissManualError
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryGlassButton(
                        text = "Use coordinates",
                        onClick = onApplyManualCoordinates,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qibla_apply_coords_button")
                    )
                    SecondaryGlassButton("Clear", onClick = onClearManualCoordinates, modifier = Modifier.weight(1f))
                }
            }
        }

        if (bearing != null) {
            SecondaryGlassButton(
                text = "Open Kaaba in Maps",
                onClick = {
                    val uri = Uri.parse(
                        "geo:${QiblaCalculator.KAABA_LATITUDE},${QiblaCalculator.KAABA_LONGITUDE}" +
                            "?q=${QiblaCalculator.KAABA_LATITUDE},${QiblaCalculator.KAABA_LONGITUDE}(Holy+Kaaba)"
                    )
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        .onSuccess { onMapsErrorChange(null) }
                        .onFailure {
                            onMapsErrorChange("No maps application is available on this device to open coordinates.")
                        }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qibla_open_maps_button")
            )
            mapsError?.let { msg ->
                ErrorBanner(
                    title = "Could not open Maps",
                    message = msg,
                    onDismiss = { onMapsErrorChange(null) }
                )
            }
        }

        InfoBanner(
            "Lay your phone flat until the center bubble glows, and stay clear of magnets or metal tables for steady direction."
        )
    }
}
