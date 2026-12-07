package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.FrostedCard
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.SecondaryButton
import com.example.core.design.TimeEntryField
import com.example.domain.model.GeoMath
import com.example.domain.model.LastLocation
import com.example.domain.model.OfflineCity
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.SuggestedCalculation
import java.time.ZoneId

@Composable
internal fun OnboardingWelcomeStep() {
    val c = LocalAppColors.current
    Text(
        stringResource(R.string.app_name),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.SemiBold,
        color = c.textPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        stringResource(R.string.onboarding_welcome_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = c.textSecondary
    )
    Spacer(Modifier.height(16.dp))
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("What makes it trustworthy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text("• Your mosque's timetable always takes priority.", color = c.textPrimary)
            Text("• Calculated fallback times are always clearly labelled.", color = c.textPrimary)
            Text("• Unentered Iqamah times stay honestly marked «Not entered».", color = c.textPrimary)
            Text("• Prayers, Qada, and Quran Rukus reflect only what you record.", color = c.textPrimary)
            Text("• Completely private: no account, ads, tracking, or internet needed.", color = c.textPrimary)
        }
    }
    Spacer(Modifier.height(12.dp))
    InfoBanner("Skip any step anytime — everything stays editable in More and Places.")
}

@Composable
internal fun OnboardingPlaceStep(
    placeName: String,
    placeLatitude: String,
    placeLongitude: String,
    lastLocation: LastLocation?,
    locationPermissionGranted: Boolean,
    pickedCity: OfflineCity? = null,
    pickedCitySuggestion: Pair<String, SuggestedCalculation>?,
    suggestionApplied: Boolean,
    onPlaceNameChange: (String) -> Unit,
    onPlaceLatitudeChange: (String) -> Unit,
    onPlaceLongitudeChange: (String) -> Unit,
    onRequestLocation: () -> Unit,
    onPickOfflineCity: () -> Unit,
    onApplySuggestedMethod: (SuggestedCalculation) -> Unit
) {
    val c = LocalAppColors.current
    Text(
        "Your place",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = c.textPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        "Save a home or work neighborhood so you can link it to your local mosque later.",
        style = MaterialTheme.typography.bodySmall,
        color = c.textSecondary
    )
    Spacer(Modifier.height(12.dp))
    GlassOutlinedTextField(
        value = placeName,
        onValueChange = onPlaceNameChange,
        label = { Text("Place name") },
        placeholder = { Text("Home, Defence, Office") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    val placeLatInvalid = placeLatitude.isNotBlank() &&
        (placeLatitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLatitude(it) } ?: true)
    val placeLonInvalid = placeLongitude.isNotBlank() &&
        (placeLongitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLongitude(it) } ?: true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassOutlinedTextField(
            value = placeLatitude,
            onValueChange = onPlaceLatitudeChange,
            label = { Text("Latitude (optional)") },
            isError = placeLatInvalid,
            supportingText = if (placeLatInvalid) { { Text("-90 to 90") } } else null,
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        GlassOutlinedTextField(
            value = placeLongitude,
            onValueChange = onPlaceLongitudeChange,
            label = { Text("Longitude (optional)") },
            isError = placeLonInvalid,
            supportingText = if (placeLonInvalid) { { Text("-180 to 180") } } else null,
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    lastLocation?.let { last ->
        SecondaryButton("Use last known location", onClick = {
            onPlaceLatitudeChange(last.latitude.toString())
            onPlaceLongitudeChange(last.longitude.toString())
        })
        Spacer(Modifier.height(8.dp))
    }
    if (!locationPermissionGranted) {
        SecondaryButton("Allow location", onClick = onRequestLocation)
        Spacer(Modifier.height(8.dp))
    }
    SecondaryButton(
        text = "Pick offline city",
        onClick = onPickOfflineCity,
        modifier = Modifier.testTag("onboarding_pick_city_button")
    )
    pickedCitySuggestion?.let { (cityLabel, suggestion) ->
        Spacer(Modifier.height(8.dp))
        SuggestedMethodPromptCard(
            cityLabel = cityLabel,
            suggestion = suggestion,
            applied = suggestionApplied,
            city = pickedCity,
            onApply = { onApplySuggestedMethod(suggestion) }
        )
    }
    Spacer(Modifier.height(8.dp))
    InfoBanner("Coordinates are optional. Without them, this place is available for manual selection.")
}

@Composable
internal fun OnboardingMosqueStep(
    mosqueName: String,
    mosqueAddress: String,
    mosqueTimezone: String,
    mosqueLatitude: String,
    mosqueLongitude: String,
    lastLocation: LastLocation?,
    pickedCity: OfflineCity? = null,
    pickedCitySuggestion: Pair<String, SuggestedCalculation>?,
    suggestionApplied: Boolean,
    onMosqueNameChange: (String) -> Unit,
    onMosqueAddressChange: (String) -> Unit,
    onMosqueTimezoneChange: (String) -> Unit,
    onMosqueLatitudeChange: (String) -> Unit,
    onMosqueLongitudeChange: (String) -> Unit,
    onPickOfflineCity: () -> Unit,
    onApplySuggestedMethod: (SuggestedCalculation) -> Unit
) {
    val c = LocalAppColors.current
    Text(
        "Your mosque",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = c.textPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        "Add your mosque once, then fill in its Adhan and Iqamah times next.",
        style = MaterialTheme.typography.bodySmall,
        color = c.textSecondary
    )
    Spacer(Modifier.height(12.dp))
    GlassOutlinedTextField(
        value = mosqueName,
        onValueChange = onMosqueNameChange,
        label = { Text("Mosque name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    GlassOutlinedTextField(
        value = mosqueAddress,
        onValueChange = onMosqueAddressChange,
        label = { Text("Address / area") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    val tzInvalid = mosqueTimezone.isNotBlank() && runCatching { ZoneId.of(mosqueTimezone.trim()) }.isFailure
    GlassOutlinedTextField(
        value = mosqueTimezone,
        onValueChange = onMosqueTimezoneChange,
        label = { Text("Timezone (IANA)") },
        placeholder = { Text("Asia/Karachi") },
        isError = tzInvalid,
        supportingText = if (tzInvalid) { { Text("Invalid IANA timezone") } } else null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    val mosqueLatInvalid = mosqueLatitude.isNotBlank() &&
        (mosqueLatitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLatitude(it) } ?: true)
    val mosqueLonInvalid = mosqueLongitude.isNotBlank() &&
        (mosqueLongitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLongitude(it) } ?: true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassOutlinedTextField(
            value = mosqueLatitude,
            onValueChange = onMosqueLatitudeChange,
            label = { Text("Latitude (optional)") },
            isError = mosqueLatInvalid,
            supportingText = if (mosqueLatInvalid) { { Text("-90 to 90") } } else null,
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        GlassOutlinedTextField(
            value = mosqueLongitude,
            onValueChange = onMosqueLongitudeChange,
            label = { Text("Longitude (optional)") },
            isError = mosqueLonInvalid,
            supportingText = if (mosqueLonInvalid) { { Text("-180 to 180") } } else null,
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    if (lastLocation != null && mosqueLatitude.isBlank()) {
        SecondaryButton("Use last known mosque coordinates", onClick = {
            onMosqueLatitudeChange(lastLocation.latitude.toString())
            onMosqueLongitudeChange(lastLocation.longitude.toString())
        })
        Spacer(Modifier.height(8.dp))
    }
    SecondaryButton(
        text = "Pick offline city",
        onClick = onPickOfflineCity,
        modifier = Modifier.testTag("onboarding_pick_mosque_city_button")
    )
    pickedCitySuggestion?.let { (cityLabel, suggestion) ->
        Spacer(Modifier.height(8.dp))
        SuggestedMethodPromptCard(
            cityLabel = cityLabel,
            suggestion = suggestion,
            applied = suggestionApplied,
            city = pickedCity,
            onApply = { onApplySuggestedMethod(suggestion) }
        )
    }
    Spacer(Modifier.height(8.dp))
    InfoBanner("Leave the name empty if you only want calculated times for now.")
}

@Composable
internal fun OnboardingTimetableStep(
    entries: List<ScheduleEntry>,
    onUpdateEntry: (ScheduleEntry) -> Unit
) {
    val c = LocalAppColors.current
    Text(
        "Mosque timetable",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = c.textPrimary,
        modifier = Modifier.semantics { heading() }
    )
    Text(
        "Enter 24-hour times. Leave any field empty if not announced yet — blanks never get invented.",
        style = MaterialTheme.typography.bodySmall,
        color = c.textSecondary
    )
    Spacer(Modifier.height(8.dp))
    PrayerName.obligatories.forEach { prayer ->
        val entry = entries.firstOrNull { it.prayer == prayer } ?: ScheduleEntry(scheduleId = "", prayer = prayer)
        Spacer(Modifier.height(10.dp))
        Text(prayer.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeEntryField(
                label = "Adhan",
                value = entry.adhan,
                onValueChange = { onUpdateEntry(entry.copy(adhan = it)) },
                modifier = Modifier.weight(1f)
            )
            TimeEntryField(
                label = "Iqamah",
                value = entry.iqamah,
                onValueChange = { onUpdateEntry(entry.copy(iqamah = it)) },
                modifier = Modifier.weight(1f)
            )
        }
        if (prayer == PrayerName.DHUHR) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeEntryField(
                    label = "Khutbah",
                    value = entry.khutbah,
                    onValueChange = { onUpdateEntry(entry.copy(khutbah = it)) },
                    modifier = Modifier.weight(1f)
                )
                TimeEntryField(
                    label = "Jumuah",
                    value = entry.jumuah,
                    onValueChange = { onUpdateEntry(entry.copy(jumuah = it)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    InfoBanner("If both Adhan and Iqamah are blank for a prayer, no reminder is created for it.")
}
