package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.SavedPlace
import com.example.ui.AppUiState
import java.time.Instant
import java.util.Locale

@Composable
internal fun PlacesActiveSelectionCard(
    state: AppUiState,
    onSelectManualMode: () -> Unit,
    onOpenTemporaryDialog: () -> Unit,
    onUseAutomaticSwitching: () -> Unit,
    onRefreshLocation: () -> Unit,
    onExtendTemporary: (Int) -> Unit = {},
    onClearTemporary: () -> Unit = {}
) {
    val c = LocalAppColors.current
    val nowInstant = Instant.ofEpochMilli(state.nowMillis)
    val tempActive = state.settings.temporaryActiveAt(nowInstant)
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Active selection",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Pill(modeLabel(state.settings))
            }
            LabeledValue("Mosque", state.today?.mosque?.name ?: "Calculated times")
            LabeledValue("Place", state.today?.place?.displayName ?: "No saved place matched")
            if (state.settings.lastSelectionReason.isNotBlank()) {
                LabeledValue("Reason", state.settings.lastSelectionReason)
            }
            if (tempActive) {
                val remainingMs = (state.settings.temporaryExpiresAtMillis ?: state.nowMillis) - state.nowMillis
                val remainingMins = (remainingMs / 60_000L).coerceAtLeast(1L)
                val remainingLabel = if (remainingMins >= 60L) {
                    "${remainingMins / 60L}h ${remainingMins % 60L}m left"
                } else {
                    "${remainingMins}m left"
                }
                LabeledValue("Temporary override", remainingLabel)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        "Extend +2h",
                        onClick = { onExtendTemporary(2) },
                        modifier = Modifier.weight(1f).testTag("places_extend_temporary_button")
                    )
                    SecondaryButton(
                        "Clear override",
                        onClick = onClearTemporary,
                        modifier = Modifier.weight(1f).testTag("places_clear_temporary_button")
                    )
                }
            }
            state.settings.lastDecision?.let { decision ->
                LabeledValue(
                    "Last location decision",
                    "${decision.reason} · ${decision.confidence.lowercase(Locale.ROOT)} confidence"
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Manual", onClick = onSelectManualMode, modifier = Modifier.weight(1f))
                SecondaryButton("Temporary", onClick = onOpenTemporaryDialog, modifier = Modifier.weight(1f))
            }
            SecondaryButton("Use automatic switching", onClick = onUseAutomaticSwitching)
            SecondaryButton("Refresh current location", onClick = onRefreshLocation)
            val fixAgeText = state.settings.lastLocation?.let { loc ->
                val ageSec = ((state.nowMillis - loc.timestampMillis) / 1000L).coerceAtLeast(0L)
                when {
                    ageSec < 60L -> "${ageSec}s ago"
                    ageSec < 3600L -> "${ageSec / 60L}m ago"
                    else -> "${ageSec / 3600L}h ago"
                }
            }
            Text(
                when {
                    !state.locationPermissionGranted ->
                        "Location permission is not granted. Manual selection and saved places still work."
                    !state.locationServicesEnabled ->
                        "Location services are turned off on this device."
                    state.settings.lastLocation != null ->
                        "GPS accuracy ${state.settings.lastLocation.accuracyMeters.toInt()} m · " +
                            "fix $fixAgeText · threshold ${state.settings.accuracyThresholdMeters.toInt()} m"
                    else ->
                        "No GPS fix recorded yet · threshold ${state.settings.accuracyThresholdMeters.toInt()} m"
                },
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
            InfoBanner(
                when {
                    tempActive -> "Selection order: Temporary override -> Manual lock -> Automatic geofences -> Calculated fallback."
                    state.settings.locationMode == LocationMode.MANUAL ->
                        "Manual mode is active and ignores background GPS updates until you switch back to Automatic."
                    else ->
                        "Selection order: Temporary override -> Manual lock -> Automatic geofences -> Calculated fallback."
                }
            )
        }
    }
}

@Composable
internal fun PlacesAutomaticSwitchingCard(
    state: AppUiState,
    onToggleAutomatic: (Boolean) -> Unit,
    onRequestBackground: () -> Unit,
    onSyncGeofences: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Automatic switching",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            SettingSwitchRow(
                title = "Enable automatic place switching",
                subtitle = "Uses saved geofence boundaries and requires background location. Never runs a continuous GPS service.",
                checked = state.settings.automaticLocationEnabled,
                onCheckedChange = onToggleAutomatic
            )
            Text(
                when {
                    state.backgroundLocationGranted -> "Background location granted. Up to 95 highest-priority boundaries are registered."
                    state.locationPermissionGranted -> "Foreground location granted. Background access is needed only for automatic switching."
                    else -> "Location permission not granted. Manual place and mosque selection still work."
                },
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
            if (state.locationPermissionGranted && !state.backgroundLocationGranted) {
                SecondaryButton("Grant background location", onClick = onRequestBackground)
            }
            if (state.backgroundLocationGranted) {
                SecondaryButton("Re-register boundaries", onClick = onSyncGeofences)
            }
        }
    }
}

@Composable
internal fun PlacesMosqueProfileCard(
    mosque: MosqueProfile,
    schedules: List<MosqueSchedule>,
    linkedPlaceCount: Int,
    onOpenTimetable: () -> Unit,
    onUseMosque: () -> Unit,
    onExportMosque: () -> Unit,
    onDeleteMosque: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        mosque.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!mosque.isEnabled) Pill("Disabled")
                    if (mosque.isArchived) Pill("Archived")
                }
                Text("v${mosque.scheduleRevision}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
            if (mosque.addressLabel.isNotBlank()) {
                Text(mosque.addressLabel, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            LabeledValue("Timetables", if (schedules.isEmpty()) "None entered" else schedules.joinToString(", ") { it.kind.title })
            LabeledValue("Linked places", "$linkedPlaceCount")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onOpenTimetable, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Timetable", color = c.accentInk) }
                TextButton(onClick = onUseMosque, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Use", color = c.accentInk) }
                TextButton(onClick = onExportMosque, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Export", color = c.accentInk) }
                TextButton(onClick = onDeleteMosque, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Delete", color = c.error) }
            }
            SettingSwitchRow(
                title = "Enabled",
                subtitle = "Disabled mosques stop reminders while keeping saved data.",
                checked = mosque.isEnabled,
                onCheckedChange = onToggleEnabled
            )
        }
    }
}

@Composable
internal fun PlacesConfirmationDialogs(
    deletePlaceTarget: SavedPlace?,
    deleteMosqueTarget: MosqueProfile?,
    showBackgroundExplanation: Boolean,
    onConfirmDeletePlace: (SavedPlace) -> Unit,
    onDismissDeletePlace: () -> Unit,
    onConfirmDeleteMosque: (MosqueProfile) -> Unit,
    onDismissDeleteMosque: () -> Unit,
    onConfirmBackgroundLocation: () -> Unit,
    onDismissBackgroundExplanation: () -> Unit
) {
    val c = LocalAppColors.current
    deletePlaceTarget?.let { place ->
        GlassAlertDialog(
            onDismissRequest = onDismissDeletePlace,
            title = { Text("Delete ${place.displayName}?", color = c.textPrimary) },
            text = { Text("This removes the saved place. Prayer history and mosque timetables are kept (and you can Undo).", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = { onConfirmDeletePlace(place) }) { Text("Delete", color = c.error) }
            },
            dismissButton = { TextButton(onClick = onDismissDeletePlace) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    deleteMosqueTarget?.let { mosque ->
        GlassAlertDialog(
            onDismissRequest = onDismissDeleteMosque,
            title = { Text("Delete ${mosque.name}?", color = c.textPrimary) },
            text = { Text("Its timetables and overrides are deleted. Saved places are unlinked, and prayer history is kept.", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = { onConfirmDeleteMosque(mosque) }) { Text("Delete", color = c.error) }
            },
            dismissButton = { TextButton(onClick = onDismissDeleteMosque) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    if (showBackgroundExplanation) {
        GlassAlertDialog(
            onDismissRequest = onDismissBackgroundExplanation,
            title = { Text("Why background location is needed", color = c.textPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Automatic mosque switching needs background location so Android can notify the app when you enter or leave a saved place boundary. " +
                            "The app keeps only your latest selection decision, never a location history trail. Manual selection works fully without it.",
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmBackgroundLocation) { Text("Continue", color = c.accentInk) }
            },
            dismissButton = { TextButton(onClick = onDismissBackgroundExplanation) { Text("Not now", color = c.textSecondary) } }
        )
    }
}
