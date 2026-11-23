package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.OfflineCityPickerDialog
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.SecondaryButton
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.core.design.TabHeader
import com.example.domain.model.GeoMath
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.SavedPlace
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.UUID

private enum class PlacesSegment(val title: String) {
    PLACES("Places"),
    MOSQUES("Mosques")
}

@Composable
fun PlacesScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onOpenMosqueEditor: (String?) -> Unit,
    onOpenMosqueList: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var segment by remember { mutableStateOf(PlacesSegment.PLACES) }
    var search by remember { mutableStateOf("") }

    var editorTarget by remember { mutableStateOf<SavedPlace?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showTemporaryDialog by remember { mutableStateOf(false) }
    var deletePlaceTarget by remember { mutableStateOf<SavedPlace?>(null) }
    var deleteMosqueTarget by remember { mutableStateOf<MosqueProfile?>(null) }
    var showBackgroundExplanation by remember { mutableStateOf(false) }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    val importMosqueLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { raw ->
            if (raw.isNullOrBlank()) importFeedback = "The selected file was empty."
            else {
                viewModel.importMosqueJson(raw)
                importFeedback = null
            }
        }.onFailure { importFeedback = "The selected file could not be read." }
    }

    val filteredPlaces = remember(state.snapshot.places, search) {
        val needle = search.trim()
        if (needle.isEmpty()) state.snapshot.places
        else state.snapshot.places.filter { place ->
            place.displayName.contains(needle, ignoreCase = true) ||
                state.snapshot.mosque(place.mosqueProfileId)?.name?.contains(needle, ignoreCase = true) == true
        }
    }
    val filteredMosques = remember(state.snapshot.mosques, search) {
        val needle = search.trim()
        if (needle.isEmpty()) state.snapshot.mosques
        else state.snapshot.mosques.filter { mosque ->
            mosque.name.contains(needle, ignoreCase = true) ||
                mosque.addressLabel.contains(needle, ignoreCase = true) ||
                mosque.notes.contains(needle, ignoreCase = true)
        }
    }

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val headerBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            TabHeader(
                title = "Places & Mosques",
                arabicTitle = "الأماكن",
                subtitle = "Saved areas, mosque timetables and switching rules"
            )
            state.activeErrorBanner?.let { err ->
                ErrorBanner(
                    title = err.title,
                    message = err.message,
                    actionLabel = err.actionLabel,
                    onAction = err.onRetry?.let { { viewModel.triggerErrorBannerRetry() } },
                    onDismiss = { viewModel.clearErrorBanner() }
                )
            }
            GlassSegmentedTabs(
                items = PlacesSegment.entries.map { tab ->
                    GlassTabItem(
                        value = tab,
                        label = tab.title,
                        icon = if (tab == PlacesSegment.PLACES) Icons.Outlined.Place else Icons.Outlined.Mosque,
                        testTag = "places_segment_${tab.name.lowercase()}"
                    )
                },
                selected = segment,
                onSelect = { segment = it }
            )
            GlassOutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
                trailingIcon = if (search.isNotEmpty()) {
                    {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = c.textSecondary)
                        }
                    }
                } else null,
                label = { Text(if (segment == PlacesSegment.PLACES) "Search saved places" else "Search mosque profiles") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    val activeSelectionCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Active selection",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.weight(1f))
                    Pill(modeLabel(state.settings))
                }
                LabeledValue("Mosque", state.today?.mosque?.name ?: "Calculated times")
                LabeledValue("Place", state.today?.place?.displayName ?: "No saved place matched")
                if (state.settings.lastSelectionReason.isNotBlank()) {
                    LabeledValue("Reason", state.settings.lastSelectionReason)
                }
                state.settings.lastDecision?.let { decision ->
                    LabeledValue(
                        "Last location decision",
                        "${decision.reason} · ${decision.confidence.lowercase()} confidence"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Manual", onClick = { viewModel.setConvenienceMode(LocationMode.MANUAL) }, modifier = Modifier.weight(1f))
                    SecondaryButton("Temporary", onClick = { showTemporaryDialog = true }, modifier = Modifier.weight(1f))
                }
                SecondaryButton(
                    "Use automatic switching",
                    onClick = {
                        if (!state.locationPermissionGranted) {
                            permissions.requestForegroundLocation()
                        } else if (!state.backgroundLocationGranted) {
                            showBackgroundExplanation = true
                        } else {
                            viewModel.enableAutomaticSwitching()
                        }
                    }
                )
                SecondaryButton("Refresh current location", onClick = { viewModel.refreshLocation() })
                Text(
                    if (!state.locationPermissionGranted) {
                        "Location permission is not granted. Manual selection and saved places still work."
                    } else if (!state.locationServicesEnabled) {
                        "Location services are turned off on this device."
                    } else {
                        "GPS accuracy ${state.settings.lastLocation?.accuracyMeters?.toInt() ?: 0} m · " +
                            "threshold ${state.settings.accuracyThresholdMeters.toInt()} m"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
        }
    }

    val placeActionsBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryGlassButton(
                    "Add place",
                    onClick = { editorTarget = null; showEditor = true },
                    modifier = Modifier.weight(1f)
                )
                SecondaryGlassButton(
                    "Manage all mosques",
                    onClick = onOpenMosqueList,
                    modifier = Modifier.weight(1f)
                )
            }
            SecondaryButton(
                "Use calculated times for current location",
                onClick = { viewModel.useCalculatedForCurrentLocation() }
            )
        }
    }

    val automaticSwitchingCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Automatic switching", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                SettingSwitchRow(
                    title = "Enable automatic place switching",
                    subtitle = "Uses saved geofence boundaries and requires background location. Never runs a continuous GPS service.",
                    checked = state.settings.automaticLocationEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (!state.locationPermissionGranted) {
                                permissions.requestForegroundLocation()
                            } else if (!state.backgroundLocationGranted) {
                                showBackgroundExplanation = true
                            } else {
                                viewModel.enableAutomaticSwitching()
                            }
                        } else {
                            viewModel.setConvenienceMode(LocationMode.MANUAL)
                        }
                    }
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
                    SecondaryButton("Grant background location", onClick = { showBackgroundExplanation = true })
                }
                if (state.backgroundLocationGranted) {
                    SecondaryButton("Re-register boundaries", onClick = { viewModel.syncGeofences() })
                }
            }
        }
    }

    val mosqueActionsBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryGlassButton(
                    "Add mosque",
                    onClick = { onOpenMosqueEditor(null) },
                    modifier = Modifier.weight(1f)
                )
                SecondaryGlassButton(
                    "Import JSON",
                    onClick = { importMosqueLauncher.launch(arrayOf("application/json", "text/plain")) },
                    modifier = Modifier.weight(1f)
                )
            }
            importFeedback?.let { msg ->
                ErrorBanner(
                    title = "Import notice",
                    message = msg,
                    onDismiss = { importFeedback = null }
                )
            }
            InfoBanner(
                "Entered mosque timetables are authoritative. Blank prayer or Iqamah fields remain marked «Not entered»."
            )
        }
    }

    if (isCompact) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                top = topStatus + AppLayout.TopHeaderGap,
                bottom = outerBottom + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item { headerBlock() }
            if (segment == PlacesSegment.PLACES) {
                item { activeSelectionCard() }
                item { placeActionsBlock() }
                item { SectionTitle("Saved places") }
                if (state.snapshot.places.isEmpty()) {
                    item {
                        FrostedCard {
                            EmptyState(
                                title = "No saved places",
                                body = "Add Defence, Clifton, Hala New City, Home or Office. Link any area to a mosque profile with its own timetable.",
                                actionLabel = "Add your first place",
                                onAction = { showEditor = true }
                            )
                        }
                    }
                } else if (filteredPlaces.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No matching places",
                            body = "No saved place or linked mosque matches \"$search\".",
                            actionLabel = "Clear search",
                            onAction = { search = "" }
                        )
                    }
                } else {
                    items(filteredPlaces, key = { it.id }) { place ->
                        PlaceCard(
                            place = place,
                            mosqueName = state.snapshot.mosque(place.mosqueProfileId)?.name,
                            onEdit = { editorTarget = place; showEditor = true },
                            onDelete = { deletePlaceTarget = place },
                            onSelect = { viewModel.selectManual(place.mosqueProfileId, place.id) },
                            onToggle = { enabled -> viewModel.savePlace(place.copy(isEnabled = enabled)) },
                            onEditMosque = { place.mosqueProfileId?.let(onOpenMosqueEditor) }
                        )
                    }
                }
                item { automaticSwitchingCard() }
                item {
                    InfoBanner(
                        "When you are outside every saved place, the app shows calculated times instead of guessing a nearby mosque."
                    )
                }
            } else {
                item { mosqueActionsBlock() }
                if (state.snapshot.mosques.isEmpty()) {
                    item {
                        FrostedCard {
                            EmptyState(
                                title = "No mosques yet",
                                body = "Add Defence Mosque, Clifton Mosque or your local masjid, then enter its Adhan and Iqamah timetable.",
                                actionLabel = "Add mosque",
                                onAction = { onOpenMosqueEditor(null) }
                            )
                        }
                    }
                } else if (filteredMosques.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No matching mosques",
                            body = "No profile name, address or note matches \"$search\".",
                            actionLabel = "Clear search",
                            onAction = { search = "" }
                        )
                    }
                } else {
                    items(filteredMosques, key = { it.id }) { mosque ->
                        val schedules = state.snapshot.schedulesFor(mosque.id)
                        FrostedCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(mosque.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    if (!mosque.isEnabled) Pill("Disabled")
                                    if (mosque.isArchived) Pill("Archived")
                                    Spacer(Modifier.weight(1f))
                                    Text("v${mosque.scheduleRevision}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                }
                                if (mosque.addressLabel.isNotBlank()) {
                                    Text(mosque.addressLabel, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                }
                                LabeledValue("Timetables", if (schedules.isEmpty()) "None entered" else schedules.joinToString(", ") { it.kind.title })
                                LabeledValue("Linked places", "${state.snapshot.places.count { it.mosqueProfileId == mosque.id }}")
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onOpenMosqueEditor(mosque.id) }) { Text("Timetable", color = c.accent) }
                                    TextButton(onClick = { viewModel.selectManual(mosque.id, null) }) { Text("Use", color = c.accent) }
                                    TextButton(onClick = {
                                        scope.launch {
                                            val json = viewModel.exportMosqueJson(mosque.id)
                                            if (json == null) {
                                                importFeedback = "That mosque could not be exported."
                                            } else {
                                                val intent = Intent(Intent.ACTION_SEND)
                                                    .setType("text/plain")
                                                    .putExtra(Intent.EXTRA_SUBJECT, "${mosque.name} timetable")
                                                    .putExtra(Intent.EXTRA_TEXT, json)
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(intent, "Export mosque profile"))
                                                }.onFailure { err ->
                                                    viewModel.reportError(
                                                        area = "Export",
                                                        message = err.message ?: "No app available to export this mosque profile."
                                                    )
                                                }
                                            }
                                        }
                                    }) { Text("Export", color = c.accent) }
                                    TextButton(onClick = { deleteMosqueTarget = mosque }) { Text("Delete", color = c.error) }
                                }
                                SettingSwitchRow(
                                    title = "Enabled",
                                    subtitle = "Disabled mosques stop reminders while keeping saved data.",
                                    checked = mosque.isEnabled,
                                    onCheckedChange = { enabled -> viewModel.saveMosque(mosque.copy(isEnabled = enabled)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    top = topStatus + AppLayout.TopHeaderGap
                ),
            horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                headerBlock()
                if (segment == PlacesSegment.PLACES) {
                    activeSelectionCard()
                    placeActionsBlock()
                    automaticSwitchingCard()
                    InfoBanner(
                        "When you are outside every saved place, the app shows calculated times instead of guessing a nearby mosque."
                    )
                } else {
                    mosqueActionsBlock()
                }
            }
            LazyColumn(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                if (segment == PlacesSegment.PLACES) {
                    item { SectionTitle("Saved places", Modifier.padding(top = 0.dp)) }
                    if (state.snapshot.places.isEmpty()) {
                        item {
                            FrostedCard {
                                EmptyState(
                                    title = "No saved places",
                                    body = "Add Defence, Clifton, Hala New City, Home or Office. Link any area to a mosque profile with its own timetable.",
                                    actionLabel = "Add your first place",
                                    onAction = { showEditor = true }
                                )
                            }
                        }
                    } else if (filteredPlaces.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No matching places",
                                body = "No saved place or linked mosque matches \"$search\".",
                                actionLabel = "Clear search",
                                onAction = { search = "" }
                            )
                        }
                    } else {
                        items(filteredPlaces, key = { it.id }) { place ->
                            PlaceCard(
                                place = place,
                                mosqueName = state.snapshot.mosque(place.mosqueProfileId)?.name,
                                onEdit = { editorTarget = place; showEditor = true },
                                onDelete = { deletePlaceTarget = place },
                                onSelect = { viewModel.selectManual(place.mosqueProfileId, place.id) },
                                onToggle = { enabled -> viewModel.savePlace(place.copy(isEnabled = enabled)) },
                                onEditMosque = { place.mosqueProfileId?.let(onOpenMosqueEditor) }
                            )
                        }
                    }
                } else {
                    item { SectionTitle("Mosque profiles", Modifier.padding(top = 0.dp)) }
                    if (state.snapshot.mosques.isEmpty()) {
                        item {
                            FrostedCard {
                                EmptyState(
                                    title = "No mosques yet",
                                    body = "Add Defence Mosque, Clifton Mosque or your local masjid, then enter its Adhan and Iqamah timetable.",
                                    actionLabel = "Add mosque",
                                    onAction = { onOpenMosqueEditor(null) }
                                )
                            }
                        }
                    } else if (filteredMosques.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No matching mosques",
                                body = "No profile name, address or note matches \"$search\".",
                                actionLabel = "Clear search",
                                onAction = { search = "" }
                            )
                        }
                    } else {
                        items(filteredMosques, key = { it.id }) { mosque ->
                            val schedules = state.snapshot.schedulesFor(mosque.id)
                            FrostedCard {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(mosque.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                        Spacer(Modifier.width(8.dp))
                                        if (!mosque.isEnabled) Pill("Disabled")
                                        if (mosque.isArchived) Pill("Archived")
                                        Spacer(Modifier.weight(1f))
                                        Text("v${mosque.scheduleRevision}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                    }
                                    if (mosque.addressLabel.isNotBlank()) {
                                        Text(mosque.addressLabel, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                    }
                                    LabeledValue("Timetables", if (schedules.isEmpty()) "None entered" else schedules.joinToString(", ") { it.kind.title })
                                    LabeledValue("Linked places", "${state.snapshot.places.count { it.mosqueProfileId == mosque.id }}")
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = { onOpenMosqueEditor(mosque.id) }) { Text("Timetable", color = c.accent) }
                                        TextButton(onClick = { viewModel.selectManual(mosque.id, null) }) { Text("Use", color = c.accent) }
                                        TextButton(onClick = {
                                            scope.launch {
                                                val json = viewModel.exportMosqueJson(mosque.id)
                                                if (json == null) {
                                                    importFeedback = "That mosque could not be exported."
                                                } else {
                                                    val intent = Intent(Intent.ACTION_SEND)
                                                        .setType("text/plain")
                                                        .putExtra(Intent.EXTRA_SUBJECT, "${mosque.name} timetable")
                                                        .putExtra(Intent.EXTRA_TEXT, json)
                                                    runCatching {
                                                        context.startActivity(Intent.createChooser(intent, "Export mosque profile"))
                                                    }.onFailure { err ->
                                                        viewModel.reportError(
                                                            area = "Export",
                                                            message = err.message ?: "No app available to export this mosque profile."
                                                        )
                                                    }
                                                }
                                            }
                                        }) { Text("Export", color = c.accent) }
                                        TextButton(onClick = { deleteMosqueTarget = mosque }) { Text("Delete", color = c.error) }
                                    }
                                    SettingSwitchRow(
                                        title = "Enabled",
                                        subtitle = "Disabled mosques stop reminders while keeping saved data.",
                                        checked = mosque.isEnabled,
                                        onCheckedChange = { enabled -> viewModel.saveMosque(mosque.copy(isEnabled = enabled)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PlaceEditorDialog(
            initial = editorTarget,
            mosques = state.snapshot.mosques.filter { !it.isArchived },
            lastLocation = state.settings.lastLocation,
            onDismiss = { showEditor = false },
            onRequestLocation = { permissions.requestForegroundLocation() },
            onSave = { place ->
                viewModel.savePlace(place)
                showEditor = false
            }
        )
    }

    if (showTemporaryDialog) {
        TemporarySelectionDialog(
            mosques = state.snapshot.mosques.filter { it.isEnabled && !it.isArchived },
            places = state.snapshot.places,
            onDismiss = { showTemporaryDialog = false },
            onConfirm = { mosqueId, placeId, hours ->
                viewModel.selectTemporary(mosqueId, placeId, hours)
                showTemporaryDialog = false
            }
        )
    }

    deletePlaceTarget?.let { place ->
        GlassAlertDialog(
            onDismissRequest = { deletePlaceTarget = null },
            title = { Text("Delete ${place.displayName}?", color = c.textPrimary) },
            text = { Text("This removes the saved place. Prayer history and mosque timetables are kept (and you can Undo).", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlace(place.id)
                    deletePlaceTarget = null
                }) { Text("Delete", color = c.error) }
            },
            dismissButton = { TextButton(onClick = { deletePlaceTarget = null }) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    deleteMosqueTarget?.let { mosque ->
        GlassAlertDialog(
            onDismissRequest = { deleteMosqueTarget = null },
            title = { Text("Delete ${mosque.name}?", color = c.textPrimary) },
            text = { Text("Its timetables and overrides are deleted. Saved places are unlinked, and prayer history is kept.", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMosque(mosque.id)
                    deleteMosqueTarget = null
                }) { Text("Delete", color = c.error) }
            },
            dismissButton = { TextButton(onClick = { deleteMosqueTarget = null }) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    if (showBackgroundExplanation) {
        GlassAlertDialog(
            onDismissRequest = { showBackgroundExplanation = false },
            title = { Text("Why background location is needed", color = c.textPrimary) },
            text = {
                Text(
                    "Automatic mosque switching needs background location so Android can notify the app when you enter or leave a saved place boundary. " +
                        "The app keeps only your latest selection decision, never a location history trail. Manual selection works fully without it.",
                    color = c.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showBackgroundExplanation = false
                    permissions.requestBackgroundLocation()
                }) { Text("Continue", color = c.accent) }
            },
            dismissButton = { TextButton(onClick = { showBackgroundExplanation = false }) { Text("Not now", color = c.textSecondary) } }
        )
    }
}

@Composable
private fun PlaceCard(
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(place.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                Spacer(Modifier.width(8.dp))
                if (place.isPriorityLocation) Pill("Priority")
                if (!place.isEnabled) Pill("Disabled")
                Spacer(Modifier.weight(1f))
                Text("Rank ${place.priorityRank}", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
            LabeledValue(
                "Coordinates",
                if (place.latitude != null && place.longitude != null) {
                    String.format("%.5f, %.5f", place.latitude, place.longitude)
                } else {
                    "Not set"
                }
            )
            LabeledValue("Boundary", "${place.geofenceRadiusMeters} m · ${place.timezoneId}")
            LabeledValue("Mosque", mosqueName ?: "Not linked — calculated fallback")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onEdit) { Text("Edit", color = c.accent) }
                TextButton(onClick = onSelect, enabled = place.mosqueProfileId != null) {
                    Text("Select", color = if (place.mosqueProfileId != null) c.accent else c.textSecondary)
                }
                if (mosqueName != null) TextButton(onClick = onEditMosque) { Text("Timetable", color = c.accent) }
                TextButton(onClick = onDelete) { Text("Delete", color = c.error) }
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
private fun PlaceEditorDialog(
    initial: SavedPlace?,
    mosques: List<MosqueProfile>,
    lastLocation: com.example.domain.model.LastLocation?,
    onDismiss: () -> Unit,
    onRequestLocation: () -> Unit,
    onSave: (SavedPlace) -> Unit
) {
    val c = LocalAppColors.current
    var name by remember { mutableStateOf(initial?.displayName ?: "") }
    var latitude by remember { mutableStateOf(initial?.latitude?.toString() ?: "") }
    var longitude by remember { mutableStateOf(initial?.longitude?.toString() ?: "") }
    var radius by remember { mutableStateOf((initial?.geofenceRadiusMeters ?: 250).toString()) }
    var timezone by remember { mutableStateOf(initial?.timezoneId ?: ZoneId.systemDefault().id) }
    var priority by remember { mutableStateOf((initial?.priorityRank ?: 100).toString()) }
    var isPriority by remember { mutableStateOf(initial?.isPriorityLocation ?: false) }
    var enabled by remember { mutableStateOf(initial?.isEnabled ?: true) }
    var linkedMosqueId by remember { mutableStateOf(initial?.mosqueProfileId) }
    var mosqueMenu by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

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
                lastLocation?.let {
                    Text(
                        "Last fix: ${String.format("%.5f, %.5f", it.latitude, it.longitude)} (±${it.accuracyMeters.toInt()} m)",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                    TextButton(onClick = {
                        latitude = it.latitude.toString()
                        longitude = it.longitude.toString()
                        error = null
                    }) { Text("Copy last fix into this place", color = c.accent) }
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
            }) { Text("Save", color = c.accent) }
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
                error = null
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun TemporarySelectionDialog(
    mosques: List<MosqueProfile>,
    places: List<SavedPlace>,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, Int) -> Unit
) {
    val c = LocalAppColors.current
    var selectedMosqueId by remember { mutableStateOf(mosques.firstOrNull()?.id) }
    var hours by remember { mutableIntStateOf(2) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Temporary mosque", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Hold this mosque for a chosen time, then return to your normal mode.", color = c.textSecondary)
                if (mosques.isEmpty()) {
                    Text("Add a mosque profile first.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                mosques.forEach { mosque ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selectedMosqueId == mosque.id) c.accentSoft else c.glassSurface,
                        border = BorderStroke(1.dp, if (selectedMosqueId == mosque.id) c.accent else c.glassBorder),
                        onClick = { selectedMosqueId = mosque.id }
                    ) {
                        Text(
                            mosque.name,
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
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
            ) { Text("Start override", color = c.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}
