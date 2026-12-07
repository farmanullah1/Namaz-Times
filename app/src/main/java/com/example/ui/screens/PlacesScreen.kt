package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.SecondaryButton
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SectionTitle
import com.example.core.design.TabHeader
import com.example.core.design.findActivity
import com.example.core.design.launchSafely
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.SavedPlace
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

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

    var segment by rememberSaveable { mutableStateOf(PlacesSegment.PLACES) }
    var search by rememberSaveable { mutableStateOf("") }

    var editorTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var showTemporaryDialog by rememberSaveable { mutableStateOf(false) }
    var deletePlaceTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteMosqueTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showBackgroundExplanation by rememberSaveable { mutableStateOf(false) }
    var importFeedback by rememberSaveable { mutableStateOf<String?>(null) }
    val editorTarget = editorTargetId?.let { id -> state.snapshot.places.firstOrNull { it.id == id } }
    val deletePlaceTarget = deletePlaceTargetId?.let { id -> state.snapshot.places.firstOrNull { it.id == id } }
    val deleteMosqueTarget = deleteMosqueTargetId?.let { id -> state.snapshot.mosque(id) }

    val importMosqueLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
            }.onSuccess { raw ->
                if (raw.isNullOrBlank()) importFeedback = "The selected file was empty."
                else {
                    viewModel.importMosqueJson(raw)
                    importFeedback = null
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                importFeedback = "The selected file could not be read."
            }
        }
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

    fun requestAutomaticSwitching() {
        if (!state.locationPermissionGranted) {
            permissions.requestForegroundLocation()
        } else if (!state.backgroundLocationGranted) {
            showBackgroundExplanation = true
        } else {
            viewModel.enableAutomaticSwitching()
        }
    }

    fun exportMosque(mosque: MosqueProfile) {
        scope.launch {
            val json = viewModel.exportMosqueJson(mosque.id)
            if (json == null) {
                importFeedback = "That mosque could not be exported."
            } else {
                val intent = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, "${mosque.name} timetable")
                    .putExtra(Intent.EXTRA_TEXT, json)
                val chooser = Intent.createChooser(intent, "Export mosque profile").apply {
                    if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(chooser)
                }.onFailure { err ->
                    viewModel.reportError(
                        area = "Export",
                        message = err.message ?: "No app available to export this mosque profile."
                    )
                }
            }
        }
    }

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
                        testTag = "places_segment_${tab.name.lowercase(Locale.US)}"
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
                        IconButton(onClick = { search = "" }, modifier = Modifier.size(48.dp)) {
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

    val placeActionsBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryGlassButton(
                    "Add place",
                    onClick = { editorTargetId = null; showEditor = true },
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
                    onClick = {
                        importMosqueLauncher.launchSafely(arrayOf("application/json", "text/plain"))
                            .onFailure { importFeedback = "No file picker application is available on this device." }
                    },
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

    fun LazyListScope.placeItems() {
        if (state.snapshot.places.isEmpty()) {
            item {
                FrostedCard {
                    EmptyState(
                        title = "No saved places",
                        body = "Add Defence, Clifton, Hala New City, Home or Office. Link any area to a mosque profile with its own timetable.",
                        actionLabel = "Add your first place",
                        onAction = { editorTargetId = null; showEditor = true }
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
                    onEdit = { editorTargetId = place.id; showEditor = true },
                    onDelete = { deletePlaceTargetId = place.id },
                    onSelect = { viewModel.selectManual(place.mosqueProfileId, place.id) },
                    onToggle = { enabled -> viewModel.savePlace(place.copy(isEnabled = enabled)) },
                    onEditMosque = { place.mosqueProfileId?.let(onOpenMosqueEditor) }
                )
            }
        }
    }

    fun LazyListScope.mosqueItems() {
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
                PlacesMosqueProfileCard(
                    mosque = mosque,
                    schedules = state.snapshot.schedulesFor(mosque.id),
                    linkedPlaceCount = state.snapshot.places.count { it.mosqueProfileId == mosque.id },
                    onOpenTimetable = { onOpenMosqueEditor(mosque.id) },
                    onUseMosque = { viewModel.selectManual(mosque.id, null) },
                    onExportMosque = { exportMosque(mosque) },
                    onDeleteMosque = { deleteMosqueTargetId = mosque.id },
                    onToggleEnabled = { enabled -> viewModel.saveMosque(mosque.copy(isEnabled = enabled)) }
                )
            }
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
                item {
                    PlacesActiveSelectionCard(
                        state = state,
                        onSelectManualMode = { viewModel.setConvenienceMode(LocationMode.MANUAL) },
                        onOpenTemporaryDialog = { showTemporaryDialog = true },
                        onUseAutomaticSwitching = ::requestAutomaticSwitching,
                        onRefreshLocation = { viewModel.refreshLocation() },
                        onExtendTemporary = { hours -> viewModel.extendTemporarySelection(hours) },
                        onClearTemporary = { viewModel.clearTemporarySelection() }
                    )
                }
                item { placeActionsBlock() }
                item { SectionTitle("Saved places") }
                placeItems()
                item {
                    PlacesAutomaticSwitchingCard(
                        state = state,
                        onToggleAutomatic = { enabled ->
                            if (enabled) requestAutomaticSwitching() else viewModel.setConvenienceMode(LocationMode.MANUAL)
                        },
                        onRequestBackground = { showBackgroundExplanation = true },
                        onSyncGeofences = { viewModel.syncGeofences() }
                    )
                }
                item {
                    InfoBanner(
                        "When you are outside every saved place, the app shows calculated times instead of guessing a nearby mosque."
                    )
                }
            } else {
                item { mosqueActionsBlock() }
                mosqueItems()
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
                    PlacesActiveSelectionCard(
                        state = state,
                        onSelectManualMode = { viewModel.setConvenienceMode(LocationMode.MANUAL) },
                        onOpenTemporaryDialog = { showTemporaryDialog = true },
                        onUseAutomaticSwitching = ::requestAutomaticSwitching,
                        onRefreshLocation = { viewModel.refreshLocation() },
                        onExtendTemporary = { hours -> viewModel.extendTemporarySelection(hours) },
                        onClearTemporary = { viewModel.clearTemporarySelection() }
                    )
                    placeActionsBlock()
                    PlacesAutomaticSwitchingCard(
                        state = state,
                        onToggleAutomatic = { enabled ->
                            if (enabled) requestAutomaticSwitching() else viewModel.setConvenienceMode(LocationMode.MANUAL)
                        },
                        onRequestBackground = { showBackgroundExplanation = true },
                        onSyncGeofences = { viewModel.syncGeofences() }
                    )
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
                    placeItems()
                } else {
                    item { SectionTitle("Mosque profiles", Modifier.padding(top = 0.dp)) }
                    mosqueItems()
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
            onApplySuggestedCalculation = { preset, asr ->
                viewModel.applySuggestedCalculationPreset(preset, asr)
            },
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

    PlacesConfirmationDialogs(
        deletePlaceTarget = deletePlaceTarget,
        deleteMosqueTarget = deleteMosqueTarget,
        showBackgroundExplanation = showBackgroundExplanation,
        onConfirmDeletePlace = { place ->
            viewModel.deletePlace(place.id)
            deletePlaceTargetId = null
        },
        onDismissDeletePlace = { deletePlaceTargetId = null },
        onConfirmDeleteMosque = { mosque ->
            viewModel.deleteMosque(mosque.id)
            deleteMosqueTargetId = null
        },
        onDismissDeleteMosque = { deleteMosqueTargetId = null },
        onConfirmBackgroundLocation = {
            showBackgroundExplanation = false
            permissions.requestBackgroundLocation()
        },
        onDismissBackgroundExplanation = { showBackgroundExplanation = false }
    )
}
