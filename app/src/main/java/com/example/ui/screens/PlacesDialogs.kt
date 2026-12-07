package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.core.time.safeRoundToInt
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.GeoMath
import com.example.domain.model.LastLocation
import com.example.domain.model.MosqueProfile
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.SavedPlace
import com.example.domain.model.SuggestedCalculation
import com.example.ui.components.OfflineCityPickerDialog
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

@Composable
internal fun PlaceCard(
    place: SavedPlace,
    mosqueName: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onEditMosque: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        place.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (place.isPriorityLocation) Pill("Priority")
                    if (!place.isEnabled) Pill("Disabled")
                }
                Text("Rank ${place.priorityRank}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
            LabeledValue(
                "Coordinates",
                if (place.latitude != null && place.longitude != null) {
                    String.format(Locale.US, "%.5f, %.5f", place.latitude, place.longitude)
                } else {
                    "Not set"
                }
            )
            LabeledValue("Boundary", "${place.geofenceRadiusMeters} m · ${place.timezoneId}")
            LabeledValue("Mosque", mosqueName ?: "Not linked — calculated fallback")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(onClick = onEdit, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Edit", color = c.accentInk) }
                TextButton(
                    onClick = onSelect,
                    enabled = place.mosqueProfileId != null,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Select", color = if (place.mosqueProfileId != null) c.accentInk else c.textSecondary)
                }
                if (mosqueName != null) {
                    TextButton(onClick = onEditMosque, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Timetable", color = c.accentInk)
                    }
                }
                TextButton(onClick = onDelete, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Delete", color = c.error) }
            }
            SettingSwitchRow(
                title = "Enabled",
                subtitle = "Disabled places never participate in automatic selection.",
                checked = place.isEnabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
internal fun PlaceEditorDialog(
    initial: SavedPlace?,
    mosques: List<MosqueProfile>,
    lastLocation: LastLocation?,
    onDismiss: () -> Unit,
    onRequestLocation: () -> Unit,
    onApplySuggestedCalculation: (CalculationPreset, AsrShadowFactor) -> Unit = { _, _ -> },
    onSave: (SavedPlace) -> Unit
) {
    val c = LocalAppColors.current
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.displayName ?: "") }
    var latitude by rememberSaveable(initial?.id) { mutableStateOf(initial?.latitude?.toString() ?: "") }
    var longitude by rememberSaveable(initial?.id) { mutableStateOf(initial?.longitude?.toString() ?: "") }
    var radius by rememberSaveable(initial?.id) { mutableStateOf((initial?.geofenceRadiusMeters ?: 250).toString()) }
    var timezone by rememberSaveable(initial?.id) { mutableStateOf(initial?.timezoneId ?: ZoneId.systemDefault().id) }
    var priority by rememberSaveable(initial?.id) { mutableStateOf((initial?.priorityRank ?: 100).toString()) }
    var isPriority by rememberSaveable(initial?.id) { mutableStateOf(initial?.isPriorityLocation ?: false) }
    var enabled by rememberSaveable(initial?.id) { mutableStateOf(initial?.isEnabled ?: true) }
    var linkedMosqueId by rememberSaveable(initial?.id) { mutableStateOf(initial?.mosqueProfileId) }
    var mosqueMenu by rememberSaveable { mutableStateOf(false) }
    var showCityPicker by rememberSaveable { mutableStateOf(false) }
    var pickedSuggestion by remember { mutableStateOf<SuggestedCalculation?>(null) }
    var suggestionApplied by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedLat = latitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val parsedLon = longitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val latInvalid = latitude.isNotBlank() && (parsedLat == null || !GeoMath.isValidLatitude(parsedLat))
    val lonInvalid = longitude.isNotBlank() && (parsedLon == null || !GeoMath.isValidLongitude(parsedLon))
    val radiusParsed = radius.trim().toIntOrNull()
    val radiusInvalid = radius.isNotBlank() && (radiusParsed == null || radiusParsed < 100)
    val zoneInvalid = timezone.isNotBlank() && runCatching { ZoneId.of(timezone.trim()) }.isFailure
    val nameInvalid = error != null && name.trim().isEmpty()

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add a saved place" else "Edit saved place", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassOutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Place name") },
                    placeholder = { Text("Defence, Karachi") },
                    isError = nameInvalid,
                    supportingText = if (nameInvalid) { { Text("Required") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = latitude,
                        onValueChange = { latitude = it; error = null },
                        label = { Text("Latitude") },
                        isError = latInvalid,
                        supportingText = if (latInvalid) { { Text("-90..90") } } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    GlassOutlinedTextField(
                        value = longitude,
                        onValueChange = { longitude = it; error = null },
                        label = { Text("Longitude") },
                        isError = lonInvalid,
                        supportingText = if (lonInvalid) { { Text("-180..180") } } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                SecondaryButton("Use last known location", onClick = onRequestLocation)
                SecondaryButton(
                    text = "Pick offline city",
                    onClick = { showCityPicker = true },
                    modifier = Modifier.testTag("place_editor_pick_city_button")
                )
                pickedSuggestion?.let { suggestion ->
                    if (!suggestionApplied) {
                        InfoBanner(
                            "${stringResource(R.string.city_suggested_method_title)}: ${suggestion.preset.title}. ${suggestion.reason}"
                        )
                        SecondaryButton(
                            text = "Apply ${suggestion.preset.title}",
                            onClick = {
                                onApplySuggestedCalculation(suggestion.preset, suggestion.asr)
                                suggestionApplied = true
                            },
                            modifier = Modifier.testTag("place_apply_suggested_method_button")
                        )
                    } else {
                        InfoBanner("Applied ${suggestion.preset.title} calculation method.")
                    }
                }
                lastLocation?.let {
                    Text(
                        "Last fix: ${String.format(Locale.US, "%.5f, %.5f", it.latitude, it.longitude)} (±${it.accuracyMeters.safeRoundToInt()} m)",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                    TextButton(onClick = {
                        latitude = it.latitude.toString()
                        longitude = it.longitude.toString()
                        error = null
                    }) { Text("Copy last fix into this place", color = c.accentInk) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = radius,
                        onValueChange = { radius = it.filter { ch -> ch.isDigit() }.take(5); error = null },
                        label = { Text("Boundary (m)") },
                        isError = radiusInvalid,
                        supportingText = if (radiusInvalid) { { Text("Min 100 m") } } else null,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    GlassOutlinedTextField(
                        value = priority,
                        onValueChange = { priority = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Priority rank") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                GlassOutlinedTextField(
                    value = timezone,
                    onValueChange = { timezone = it; error = null },
                    label = { Text("Timezone (IANA)") },
                    placeholder = { Text("Asia/Karachi") },
                    isError = zoneInvalid || (error != null && timezone.isBlank()),
                    supportingText = if (zoneInvalid) { { Text("e.g. Asia/Karachi") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    SecondaryButton(
                        text = "Mosque: ${mosques.firstOrNull { it.id == linkedMosqueId }?.name ?: "Calculated fallback"}",
                        onClick = { mosqueMenu = true }
                    )
                    DropdownMenu(
                        expanded = mosqueMenu,
                        onDismissRequest = { mosqueMenu = false },
                        containerColor = c.glassSurfaceStrong
                    ) {
                        DropdownMenuItem(
                            text = { Text("Calculated fallback", color = c.textPrimary) },
                            onClick = { linkedMosqueId = null; mosqueMenu = false }
                        )
                        mosques.forEach { mosque ->
                            DropdownMenuItem(
                                text = { Text(mosque.name, color = c.textPrimary) },
                                onClick = { linkedMosqueId = mosque.id; mosqueMenu = false }
                            )
                        }
                    }
                }
                SettingSwitchRow(
                    title = "Priority place",
                    subtitle = "Priority places beat nearest-mosque matching when you are outside boundaries.",
                    checked = isPriority,
                    onCheckedChange = { isPriority = it }
                )
                SettingSwitchRow(
                    title = "Enabled",
                    subtitle = "Disabled places are excluded from automatic selection.",
                    checked = enabled,
                    onCheckedChange = { enabled = it }
                )
                error?.let {
                    ErrorBanner(
                        title = "Check place details",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmedName = name.trim()
                if (trimmedName.isEmpty()) {
                    error = "Enter a name for this place."
                    return@TextButton
                }
                val lat = latitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                val lon = longitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                if ((latitude.isNotBlank() && lat == null) || (longitude.isNotBlank() && lon == null)) {
                    error = "Coordinates must be valid numbers."
                    return@TextButton
                }
                if ((lat == null) != (lon == null)) {
                    error = "Enter both latitude and longitude, or leave both empty."
                    return@TextButton
                }
                if (lat != null && !GeoMath.isValidLatitude(lat)) {
                    error = "Latitude must be between -90 and 90."
                    return@TextButton
                }
                if (lon != null && !GeoMath.isValidLongitude(lon)) {
                    error = "Longitude must be between -180 and 180."
                    return@TextButton
                }
                val radiusValue = radius.trim().toIntOrNull()
                if (radiusValue == null || radiusValue < 100) {
                    error = "Boundary radius must be at least 100 meters."
                    return@TextButton
                }
                val priorityValue = priority.toIntOrNull()?.coerceIn(0, 9999) ?: 100
                val resolvedZone = runCatching { ZoneId.of(timezone.trim()) }.getOrElse {
                    error = "Timezone must be a valid IANA zone such as Asia/Karachi."
                    return@TextButton
                }
                onSave(
                    SavedPlace(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        displayName = trimmedName,
                        latitude = lat,
                        longitude = lon,
                        geofenceRadiusMeters = radiusValue,
                        timezoneId = resolvedZone.id,
                        mosqueProfileId = linkedMosqueId,
                        priorityRank = priorityValue,
                        isEnabled = enabled,
                        isPriorityLocation = isPriority,
                        createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }) { Text("Save", color = c.accentInk) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )

    if (showCityPicker) {
        OfflineCityPickerDialog(
            onSelect = { city ->
                name = city.displayLabel
                latitude = city.latitude.toString()
                longitude = city.longitude.toString()
                timezone = city.timezoneId
                pickedSuggestion = OfflineCityCatalog.suggestedCalculationFor(city)
                suggestionApplied = false
                error = null
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
internal fun TemporarySelectionDialog(
    mosques: List<MosqueProfile>,
    places: List<SavedPlace>,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, Int) -> Unit
) {
    val c = LocalAppColors.current
    var selectedMosqueId by rememberSaveable { mutableStateOf(mosques.firstOrNull()?.id) }
    var hours by rememberSaveable { mutableIntStateOf(2) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Temporary mosque", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Hold this mosque for a chosen time, then return to your normal mode.", color = c.textSecondary)
                if (mosques.isEmpty()) {
                    Text("Add a mosque profile first.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                mosques.forEach { mosque ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedMosqueId == mosque.id) c.accentSoft else c.glassSurface,
                        border = BorderStroke(1.dp, if (selectedMosqueId == mosque.id) c.accent else c.glassBorder),
                        onClick = { selectedMosqueId = mosque.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            mosque.name,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }
                }
                Text("Duration", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 4, 8).forEach { option ->
                        GlassFilterChip(
                            label = "${option}h",
                            selected = hours == option,
                            onClick = { hours = option }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedMosqueId != null,
                onClick = {
                    val mosqueId = selectedMosqueId ?: return@TextButton
                    val linkedPlace = places.firstOrNull { it.mosqueProfileId == mosqueId }
                    onConfirm(mosqueId, linkedPlace?.id, hours)
                }
            ) { Text("Start override", color = c.accentInk) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}
