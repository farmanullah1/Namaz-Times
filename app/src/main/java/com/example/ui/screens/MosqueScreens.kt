package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.foundation.BorderStroke
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.NumberEntryField
import com.example.core.design.Pill
import com.example.core.design.PrimaryButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.core.design.TimeEntryField
import com.example.domain.model.GeoMath
import com.example.domain.model.ManualOverride
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.ScheduleKind
import com.example.domain.model.WallClock
import com.example.domain.model.plusMinutesSafe
import com.example.navigation.LocalContentPadding
import com.example.prayer.MosqueCsvParser
import com.example.prayer.MosqueScheduleResolver
import com.example.prayer.validatePrayerEntries
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Composable
fun MosqueListScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onEdit: (String?) -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var deleteTarget by remember { mutableStateOf<MosqueProfile?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    val visibleMosques = remember(state.snapshot.mosques, search) {
        val needle = search.trim()
        if (needle.isEmpty()) {
            state.snapshot.mosques
        } else {
            state.snapshot.mosques.filter { mosque ->
                mosque.name.contains(needle, ignoreCase = true) ||
                    mosque.addressLabel.contains(needle, ignoreCase = true) ||
                    mosque.notes.contains(needle, ignoreCase = true)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { raw ->
            if (raw.isNullOrBlank()) message = "The selected file was empty." else viewModel.importMosqueJson(raw)
        }.onFailure { message = "The selected file could not be read." }
    }

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val controlsBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Add mosque profile", onClick = { onEdit(null) })
            SecondaryButton("Import mosque profile", onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) })
            GlassOutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search mosque profiles") },
                placeholder = { Text("Name, address or note") },
                trailingIcon = if (search.isNotEmpty()) {
                    {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = c.textSecondary)
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (search.isNotBlank()) {
                Text(
                    "${visibleMosques.size} of ${state.snapshot.mosques.size} profiles match.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
            InfoBanner(
                "The app never invents mosque times. Any prayer field you leave empty stays missing and is labelled " +
                    "«Not entered», even when calculated times are available as a fallback."
            )
        }
    }

    val exportInfoBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            message?.let { msg ->
                ErrorBanner(
                    title = "Mosque action error",
                    message = msg,
                    onDismiss = { message = null }
                )
            }
            InfoBanner(
                "Export writes this profile's timetables as JSON text that you can save or send. " +
                    "Imported profiles always arrive as a new mosque, never overwriting an existing one."
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Mosque profiles",
            subtitle = "Entered timetables are authoritative",
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        if (isCompact) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    bottom = bottomPad + AppLayout.BottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                item { controlsBlock() }
                if (state.snapshot.mosques.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No mosques yet",
                            body = "Add your mosque once, then enter its Adhan and Iqamah times. You can link saved places to it.",
                            actionLabel = "Add mosque",
                            onAction = { onEdit(null) }
                        )
                    }
                } else if (visibleMosques.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No matching mosques",
                            body = "No profile name, address or note matches this search.",
                            actionLabel = "Clear search",
                            onAction = { search = "" }
                        )
                    }
                } else {
                    items(visibleMosques, key = { it.id }) { mosque ->
                        val schedules = state.snapshot.schedulesFor(mosque.id)
                        MosqueProfileCard(
                            mosque = mosque,
                            scheduleSummary = if (schedules.isEmpty()) "None entered" else schedules.joinToString(", ") { it.kind.title },
                            linkedPlacesCount = state.snapshot.places.count { it.mosqueProfileId == mosque.id },
                            onEdit = { onEdit(mosque.id) },
                            onUse = { viewModel.selectManual(mosque.id, null) },
                            onExport = {
                                scope.launch {
                                    val json = viewModel.exportMosqueJson(mosque.id)
                                    if (json == null) {
                                        message = "That mosque could not be exported."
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
                                                message = err.message ?: "No app available to share this mosque profile."
                                            )
                                        }
                                    }
                                }
                            },
                            onDelete = { deleteTarget = mosque },
                            onToggleEnabled = { enabled -> viewModel.saveMosque(mosque.copy(isEnabled = enabled)) },
                            onToggleArchived = { archived -> viewModel.saveMosque(mosque.copy(isArchived = archived)) }
                        )
                    }
                }
                item { exportInfoBlock() }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppLayout.ScreenMargin),
                horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    controlsBlock()
                    exportInfoBlock()
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    if (state.snapshot.mosques.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No mosques yet",
                                body = "Add your mosque once, then enter its Adhan and Iqamah times. You can link saved places to it.",
                                actionLabel = "Add mosque",
                                onAction = { onEdit(null) }
                            )
                        }
                    } else if (visibleMosques.isEmpty()) {
                        item {
                            EmptyState(
                                title = "No matching mosques",
                                body = "No profile name, address or note matches this search.",
                                actionLabel = "Clear search",
                                onAction = { search = "" }
                            )
                        }
                    } else {
                        items(visibleMosques, key = { it.id }) { mosque ->
                            val schedules = state.snapshot.schedulesFor(mosque.id)
                            MosqueProfileCard(
                                mosque = mosque,
                                scheduleSummary = if (schedules.isEmpty()) "None entered" else schedules.joinToString(", ") { it.kind.title },
                                linkedPlacesCount = state.snapshot.places.count { it.mosqueProfileId == mosque.id },
                                onEdit = { onEdit(mosque.id) },
                                onUse = { viewModel.selectManual(mosque.id, null) },
                                onExport = {
                                    scope.launch {
                                        val json = viewModel.exportMosqueJson(mosque.id)
                                        if (json == null) {
                                            message = "That mosque could not be exported."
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
                                                    message = err.message ?: "No app available to share this mosque profile."
                                                )
                                            }
                                        }
                                    }
                                },
                                onDelete = { deleteTarget = mosque },
                                onToggleEnabled = { enabled -> viewModel.saveMosque(mosque.copy(isEnabled = enabled)) },
                                onToggleArchived = { archived -> viewModel.saveMosque(mosque.copy(isArchived = archived)) }
                            )
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { mosque ->
        GlassAlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${mosque.name}?", color = c.textPrimary) },
            text = { Text("Its timetables and overrides are deleted. Saved places are unlinked, and prayer history is kept.", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMosque(mosque.id)
                    deleteTarget = null
                }) { Text("Delete", color = c.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
private fun MosqueProfileCard(
    mosque: MosqueProfile,
    scheduleSummary: String,
    linkedPlacesCount: Int,
    onEdit: () -> Unit,
    onUse: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleArchived: (Boolean) -> Unit
) {
    val c = LocalAppColors.current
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
            LabeledValue("Timetables", scheduleSummary)
            LabeledValue("Linked places", "$linkedPlacesCount")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onEdit) { Text("Timetable", color = c.accent) }
                TextButton(onClick = onUse) { Text("Use", color = c.accent) }
                TextButton(onClick = onExport) { Text("Export", color = c.accent) }
                TextButton(onClick = onDelete) { Text("Delete", color = c.error) }
            }
            SettingSwitchRow(
                title = "Enabled",
                subtitle = "Disabled mosques stop sending reminders but keep their timetable.",
                checked = mosque.isEnabled,
                onCheckedChange = onToggleEnabled
            )
            SettingSwitchRow(
                title = "Archived",
                subtitle = "Archived mosques are hidden from selection but kept for history.",
                checked = mosque.isArchived,
                onCheckedChange = onToggleArchived
            )
        }
    }
}

@Composable
fun MosqueEditorScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    mosqueId: String?,
    onBack: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val existing = state.snapshot.mosque(mosqueId)
    val newId = remember { UUID.randomUUID().toString() }
    var savedId by remember(mosqueId) { mutableStateOf(mosqueId) }
    var profileError by remember { mutableStateOf<String?>(null) }

    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var address by remember(existing?.id) { mutableStateOf(existing?.addressLabel ?: "") }
    var latitude by remember(existing?.id) { mutableStateOf(existing?.latitude?.toString() ?: "") }
    var longitude by remember(existing?.id) { mutableStateOf(existing?.longitude?.toString() ?: "") }
    var timezone by remember(existing?.id) { mutableStateOf(existing?.timezoneId ?: ZoneId.systemDefault().id) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var priority by remember(existing?.id) { mutableStateOf((existing?.userPriority ?: 100).toString()) }
    var enabled by remember(existing?.id) { mutableStateOf(existing?.isEnabled ?: true) }
    var archived by remember(existing?.id) { mutableStateOf(existing?.isArchived ?: false) }

    val schedules = state.snapshot.schedulesFor(savedId.orEmpty())
    var selectedScheduleId by remember { mutableStateOf<String?>(null) }
    var draftKind by remember { mutableStateOf(ScheduleKind.FIXED) }
    var draftLabel by remember { mutableStateOf("") }
    var draftWeekday by remember { mutableStateOf<Int?>(null) }
    var draftFrom by remember { mutableStateOf("") }
    var draftUntil by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(blankEntries("")) }
    var showNewScheduleDialog by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showIqamahWarning by remember { mutableStateOf(false) }
    var deleteScheduleTarget by remember { mutableStateOf<MosqueSchedule?>(null) }
    var previewSchedule by remember { mutableStateOf<MosqueSchedule?>(null) }
    var showIqamahOffsetDialog by remember { mutableStateOf(false) }
    var showCopyFixedDialog by remember { mutableStateOf(false) }
    var showCsvImportDialog by remember { mutableStateOf(false) }

    fun loadSchedule(schedule: MosqueSchedule) {
        selectedScheduleId = schedule.id
        draftKind = schedule.kind
        draftLabel = schedule.label
        draftWeekday = schedule.weekday
        draftFrom = schedule.effectiveFrom?.toString().orEmpty()
        draftUntil = schedule.effectiveUntil?.toString().orEmpty()
        entries = state.snapshot.entriesFor(schedule.id).ifEmpty { blankEntries(schedule.id) }
        saveError = null
    }

    fun startNewSchedule() {
        selectedScheduleId = null
        draftKind = ScheduleKind.FIXED
        draftLabel = ""
        draftWeekday = null
        draftFrom = ""
        draftUntil = ""
        entries = blankEntries("")
        saveError = null
    }

    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val profileCardBlock: @Composable () -> Unit = {
                FrostedCard {
                    val parsedLat = latitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val parsedLon = longitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val latInvalid = latitude.isNotBlank() && (parsedLat == null || !GeoMath.isValidLatitude(parsedLat))
                    val lonInvalid = longitude.isNotBlank() && (parsedLon == null || !GeoMath.isValidLongitude(parsedLon))
                    val pairMissing = (parsedLat == null) != (parsedLon == null) && profileError != null
                    val zoneInvalid = timezone.isNotBlank() && runCatching { ZoneId.of(timezone.trim()) }.isFailure
                    val nameInvalid = profileError != null && name.trim().isEmpty()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Mosque profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        GlassOutlinedTextField(
                            value = name,
                            onValueChange = { name = it; profileError = null },
                            label = { Text("Mosque name") },
                            isError = nameInvalid,
                            supportingText = if (nameInvalid) { { Text("Required") } } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GlassOutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / area") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOutlinedTextField(
                                value = latitude,
                                onValueChange = { latitude = it; profileError = null },
                                label = { Text("Latitude (optional)") },
                                isError = latInvalid || (pairMissing && latitude.isBlank()),
                                supportingText = if (latInvalid) { { Text("-90..90") } } else null,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = longitude,
                                onValueChange = { longitude = it; profileError = null },
                                label = { Text("Longitude (optional)") },
                                isError = lonInvalid || (pairMissing && longitude.isBlank()),
                                supportingText = if (lonInvalid) { { Text("-180..180") } } else null,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        GlassOutlinedTextField(
                            value = timezone,
                            onValueChange = { timezone = it; profileError = null },
                            label = { Text("Timezone (IANA)") },
                            isError = zoneInvalid || (profileError != null && timezone.isBlank()),
                            supportingText = if (zoneInvalid) { { Text("e.g. Asia/Karachi") } } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GlassOutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberEntryField("Priority", priority, { priority = it }, Modifier.weight(1f))
                        }
                        SettingSwitchRow("Enabled", "Disabled mosques stop reminders but keep their data.", enabled, { enabled = it })
                        SettingSwitchRow("Archived", "Hidden from selection, retained with history.", archived, { archived = it })
                        profileError?.let { msg ->
                            ErrorBanner(
                                title = "Check mosque profile",
                                message = msg,
                                onDismiss = { profileError = null }
                            )
                        }
                        PrimaryButton("Save mosque profile", onClick = {
                            val trimmed = name.trim()
                            if (trimmed.isEmpty()) {
                                profileError = "Enter the mosque name."
                                return@PrimaryButton
                            }
                            val lat = latitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                            val lon = longitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                            if (latitude.isNotBlank() && lat == null || longitude.isNotBlank() && lon == null) {
                                profileError = "Coordinates must be valid numbers."
                                return@PrimaryButton
                            }
                            if ((lat == null) != (lon == null)) {
                                profileError = "Enter both coordinates or leave both empty."
                                return@PrimaryButton
                            }
                            if (lat != null && (!GeoMath.isValidLatitude(lat) || !GeoMath.isValidLongitude(lon!!))) {
                                profileError = "Latitude must be -90..90 and longitude -180..180."
                                return@PrimaryButton
                            }
                            val zone = runCatching { ZoneId.of(timezone.trim()) }.getOrNull() ?: run {
                                profileError = "Enter a valid timezone such as Asia/Karachi."
                                return@PrimaryButton
                            }
                            val id = savedId ?: newId
                            val profile = MosqueProfile(
                                id = id,
                                name = trimmed,
                                addressLabel = address.trim(),
                                latitude = lat,
                                longitude = lon,
                                timezoneId = zone.id,
                                isEnabled = enabled,
                                isArchived = archived,
                                userPriority = priority.toIntOrNull()?.coerceIn(0, 9999) ?: 100,
                                notes = notes.trim(),
                                scheduleRevision = existing?.scheduleRevision ?: 0L,
                                createdAt = existing?.createdAt ?: 0L,
                                updatedAt = System.currentTimeMillis()
                            )
                            viewModel.saveMosque(profile)
                            savedId = id
                            profileError = null
                        })
                    }
                }
    }

    val timetablesOverviewBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Timetables", modifier = Modifier.padding(top = 0.dp))
            if (savedId == null) {
                InfoBanner("Save the mosque profile first, then enter its Adhan and Iqamah times.")
            } else {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (schedules.isEmpty()) {
                            Text(
                                "No timetable yet. Fields you leave blank stay missing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        schedules.forEach { schedule ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SecondaryButton(
                                    text = "${schedule.label.ifBlank { schedule.kind.title }}${if (schedule.id == selectedScheduleId) " · editing" else ""}",
                                    onClick = { loadSchedule(schedule) },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                TextButton(onClick = { previewSchedule = schedule }) { Text("Preview", color = c.accent) }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = { showNewScheduleDialog = true; startNewSchedule() }) {
                                Text("New timetable", color = c.accent)
                            }
                            TextButton(
                                onClick = { showCsvImportDialog = true },
                                modifier = Modifier.testTag("mosque_import_csv_button")
                            ) {
                                Text("Import CSV / Table", color = c.accent)
                            }
                            if (selectedScheduleId != null) {
                                TextButton(onClick = {
                                    schedules.firstOrNull { it.id == selectedScheduleId }?.let { deleteScheduleTarget = it }
                                }) { Text("Delete timetable", color = c.error) }
                            }
                        }
                        InfoBanner(
                            "Precedence on any date: one-date override → date range → weekly → fixed daily. " +
                                "Adhan and Iqamah resolve independently; a blank field falls through without being invented."
                        )
                    }
                }
            }
        }
    }

    val scheduleEditorCardBlock: @Composable () -> Unit = {
        FrostedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                if (selectedScheduleId == null) "New timetable entries" else "Edit timetable",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScheduleKind.entries.forEach { kind ->
                                    GlassFilterChip(
                                        label = kind.title,
                                        selected = draftKind == kind,
                                        onClick = { draftKind = kind }
                                    )
                                }
                            }
                            if (draftKind == ScheduleKind.WEEKLY) {
                                Text("Weekday", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..7).forEach { day ->
                                        GlassFilterChip(
                                            label = dayName(day),
                                            selected = draftWeekday == day,
                                            onClick = { draftWeekday = day }
                                        )
                                    }
                                }
                            }
                            if (draftKind == ScheduleKind.DATE_RANGE || draftKind == ScheduleKind.DATE_OVERRIDE) {
                                val fromInvalid = draftFrom.isNotBlank() && runCatching { LocalDate.parse(draftFrom.trim()) }.isFailure
                                val untilInvalid = draftUntil.isNotBlank() && runCatching { LocalDate.parse(draftUntil.trim()) }.isFailure
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassOutlinedTextField(
                                        value = draftFrom,
                                        onValueChange = { draftFrom = it; saveError = null },
                                        label = { Text(if (draftKind == ScheduleKind.DATE_OVERRIDE) "Date" else "From") },
                                        placeholder = { Text("yyyy-MM-dd") },
                                        isError = fromInvalid || (saveError != null && draftFrom.isBlank()),
                                        supportingText = if (fromInvalid) { { Text("yyyy-MM-dd") } } else null,
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (draftKind == ScheduleKind.DATE_RANGE) {
                                        GlassOutlinedTextField(
                                            value = draftUntil,
                                            onValueChange = { draftUntil = it; saveError = null },
                                            label = { Text("Until") },
                                            placeholder = { Text("yyyy-MM-dd") },
                                            isError = untilInvalid || (saveError != null && draftUntil.isBlank()),
                                            supportingText = if (untilInvalid) { { Text("yyyy-MM-dd") } } else null,
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            GlassOutlinedTextField(value = draftLabel, onValueChange = { draftLabel = it }, label = { Text("Label (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(onClick = { showIqamahOffsetDialog = true }) {
                                    Text("Set +N min Iqamah from Adhan", color = c.accent)
                                }
                                val fixedSchedule = schedules.firstOrNull { it.kind == ScheduleKind.FIXED }
                                if (draftKind != ScheduleKind.FIXED && fixedSchedule != null) {
                                    TextButton(onClick = { showCopyFixedDialog = true }) {
                                        Text("Copy Adhans from Fixed layer", color = c.accent)
                                    }
                                }
                            }

                            PrayerName.obligatories.forEach { prayer ->
                                val entry = entries.firstOrNull { it.prayer == prayer }
                                    ?: ScheduleEntry(scheduleId = selectedScheduleId.orEmpty(), prayer = prayer)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(prayer.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            prayer.arabicTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                                            color = c.accent
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TimeEntryField(
                                            label = "Adhan",
                                            value = entry.adhan,
                                            onValueChange = { value -> entries = upsertEntry(entries, entry.copy(adhan = value)) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        TimeEntryField(
                                            label = "Iqamah",
                                            value = entry.iqamah,
                                            onValueChange = { value -> entries = upsertEntry(entries, entry.copy(iqamah = value)) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GlassFilterChip(
                                            label = "Adhan alert",
                                            selected = entry.adhanReminder,
                                            onClick = { entries = upsertEntry(entries, entry.copy(adhanReminder = !entry.adhanReminder)) }
                                        )
                                        GlassFilterChip(
                                            label = "Iqamah alert",
                                            selected = entry.iqamahReminder,
                                            onClick = { entries = upsertEntry(entries, entry.copy(iqamahReminder = !entry.iqamahReminder)) }
                                        )
                                    }
                                    if (prayer == PrayerName.DHUHR) {
                                        Text("Friday / Jumuah fields", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TimeEntryField(
                                                label = "Khutbah",
                                                value = entry.khutbah,
                                                onValueChange = { value -> entries = upsertEntry(entries, entry.copy(khutbah = value)) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            TimeEntryField(
                                                label = "Jumuah",
                                                value = entry.jumuah,
                                                onValueChange = { value -> entries = upsertEntry(entries, entry.copy(jumuah = value)) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TimeEntryField(
                                                label = "Second Jumuah",
                                                value = entry.secondJumuah,
                                                onValueChange = { value -> entries = upsertEntry(entries, entry.copy(secondJumuah = value)) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            GlassOutlinedTextField(
                                                value = entry.fridayNote,
                                                onValueChange = { value -> entries = upsertEntry(entries, entry.copy(fridayNote = value)) },
                                                label = { Text("Friday note") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            saveError?.let { msg ->
                                ErrorBanner(
                                    title = "Check timetable times",
                                    message = msg,
                                    onDismiss = { saveError = null }
                                )
                            }
                            PrimaryButton("Save timetable revision", onClick = {
                                val mosque = savedId?.let { state.snapshot.mosque(it) }
                                if (mosque == null) {
                                    saveError = "Save the mosque profile first."
                                    return@PrimaryButton
                                }
                                val scheduleId = selectedScheduleId ?: UUID.randomUUID().toString()
                                val from = draftFrom.trim().takeIf { it.isNotEmpty() }?.let { raw ->
                                    runCatching { LocalDate.parse(raw) }.getOrNull()
                                }
                                val until = draftUntil.trim().takeIf { it.isNotEmpty() }?.let { raw ->
                                    runCatching { LocalDate.parse(raw) }.getOrNull()
                                }
                                if ((draftKind == ScheduleKind.DATE_RANGE || draftKind == ScheduleKind.DATE_OVERRIDE) && from == null) {
                                    saveError = "Enter the start date as yyyy-MM-dd."
                                    return@PrimaryButton
                                }
                                if (draftKind == ScheduleKind.DATE_RANGE && until == null) {
                                    saveError = "Enter the end date as yyyy-MM-dd."
                                    return@PrimaryButton
                                }
                                val schedule = MosqueSchedule(
                                    id = scheduleId,
                                    mosqueId = mosque.id,
                                    kind = draftKind,
                                    label = draftLabel.trim(),
                                    weekday = if (draftKind == ScheduleKind.WEEKLY) draftWeekday else null,
                                    effectiveFrom = from,
                                    effectiveUntil = if (draftKind == ScheduleKind.DATE_RANGE) until else null,
                                    revision = schedules.firstOrNull { it.id == scheduleId }?.revision ?: 0L,
                                    isActive = true,
                                    createdAt = schedules.firstOrNull { it.id == scheduleId }?.createdAt ?: 0L,
                                    updatedAt = System.currentTimeMillis()
                                )
                                val normalized = entries.map { it.copy(scheduleId = scheduleId) }
                                val validation = validatePrayerEntries(normalized, confirmIqamahBeforeAdhan = true)
                                if (!validation.ok) {
                                    saveError = validation.errors.first()
                                    return@PrimaryButton
                                }
                                if (validation.warnings.isNotEmpty()) {
                                    showIqamahWarning = true
                                    return@PrimaryButton
                                }
                                viewModel.saveSchedule(mosque.id, schedule, normalized, confirmIqamahBeforeAdhan = true)
                                selectedScheduleId = scheduleId
                                saveError = null
                            })
                        }
                    }
    }

    val manualOverrideBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle("Today's manual override", modifier = Modifier.padding(top = 0.dp))
            FrostedCard {
                var overridePrayer by remember { mutableStateOf(PrayerName.FAJR) }
                var overrideAdhan by remember { mutableStateOf<String?>(null) }
                var overrideIqamah by remember { mutableStateOf<String?>(null) }
                var overrideError by remember { mutableStateOf<String?>(null) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "A one-date override wins over every timetable layer for that prayer. Clearing both fields removes it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrayerName.obligatories.forEach { prayer ->
                            GlassFilterChip(
                                label = prayer.title,
                                selected = overridePrayer == prayer,
                                onClick = { overridePrayer = prayer }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimeEntryField("Adhan", overrideAdhan, { overrideAdhan = it; overrideError = null }, true, modifier = Modifier.weight(1f))
                        TimeEntryField("Iqamah", overrideIqamah, { overrideIqamah = it; overrideError = null }, true, modifier = Modifier.weight(1f))
                    }
                    overrideError?.let {
                        ErrorBanner(
                            title = "Check override time",
                            message = it,
                            onDismiss = { overrideError = null }
                        )
                    }
                    SecondaryButton(
                        text = "Save today's override",
                        enabled = savedId != null,
                        onClick = {
                            val id = savedId ?: return@SecondaryButton
                            val badAdhan = !overrideAdhan.isNullOrBlank() && WallClock.parse(overrideAdhan) == null
                            val badIqamah = !overrideIqamah.isNullOrBlank() && WallClock.parse(overrideIqamah) == null
                            if (badAdhan || badIqamah) {
                                overrideError = "Enter valid HH:mm times or leave blank."
                                return@SecondaryButton
                            }
                            overrideError = null
                            viewModel.saveManualOverride(
                                ManualOverride(
                                    mosqueId = id,
                                    date = LocalDate.now(),
                                    prayer = overridePrayer,
                                    adhan = overrideAdhan,
                                    iqamah = overrideIqamah
                                )
                            )
                        }
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (existing == null && savedId == null) "New mosque" else (name.ifBlank { "Mosque" }),
            subtitle = "Profile, timetables and today's overrides",
            onBack = onBack
        )
        if (isCompact) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    bottom = bottomPad + AppLayout.BottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                item { profileCardBlock() }
                item { timetablesOverviewBlock() }
                if (savedId != null) {
                    item { scheduleEditorCardBlock() }
                    item { manualOverrideBlock() }
                }
                item {
                    InfoBanner(
                        "Fajr 05:30 → 05:20 replaces only the current and future occurrences from today and re-arms the reminders " +
                            "for the new revision. Earlier occurrences are left untouched."
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppLayout.ScreenMargin),
                horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    profileCardBlock()
                    timetablesOverviewBlock()
                    InfoBanner(
                        "Fajr 05:30 → 05:20 replaces only the current and future occurrences from today and re-arms the reminders " +
                            "for the new revision. Earlier occurrences are left untouched."
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomPad + AppLayout.BottomClearance),
                    verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
                ) {
                    if (savedId == null) {
                        item {
                            FrostedCard {
                                EmptyState(
                                    title = "Timetable editor ready",
                                    body = "Save the mosque profile on the left first, then enter or CSV-import its Adhan and Iqamah timetable here."
                                )
                            }
                        }
                    } else {
                        item { scheduleEditorCardBlock() }
                        item { manualOverrideBlock() }
                    }
                }
            }
        }
    }

    if (showCsvImportDialog && savedId != null) {
        val currentMosqueId = savedId!!
        val selectedSchedule = schedules.firstOrNull { it.id == selectedScheduleId }
            ?: schedules.firstOrNull { it.kind == ScheduleKind.FIXED }
        MosqueCsvImportDialog(
            mosqueId = currentMosqueId,
            targetSchedule = selectedSchedule,
            onDismiss = { showCsvImportDialog = false },
            onImport = { preview ->
                viewModel.importMosqueCsv(
                    mosqueId = currentMosqueId,
                    targetSchedule = selectedSchedule,
                    preview = preview,
                    confirmIqamahBeforeAdhan = true
                )
                showCsvImportDialog = false
            }
        )
    }

    if (showNewScheduleDialog) {
        NewScheduleDialog(
            onDismiss = { showNewScheduleDialog = false },
            onCreate = { kind ->
                startNewSchedule()
                draftKind = kind
                showNewScheduleDialog = false
            }
        )
    }

    if (showIqamahWarning) {
        val warnings = validatePrayerEntries(entries, confirmIqamahBeforeAdhan = true).warnings
        GlassAlertDialog(
            onDismissRequest = { showIqamahWarning = false },
            title = { Text("Confirm unusual times", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = c.warning) }
                    Text(
                        "This is an explicit exception, not an automatic correction. If these times are intentional, save anyway.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showIqamahWarning = false
                    val mosque = savedId?.let { state.snapshot.mosque(it) }
                    if (mosque != null) {
                        val scheduleId = selectedScheduleId ?: UUID.randomUUID().toString()
                        val schedule = MosqueSchedule(
                            id = scheduleId,
                            mosqueId = mosque.id,
                            kind = draftKind,
                            label = draftLabel.trim(),
                            weekday = if (draftKind == ScheduleKind.WEEKLY) draftWeekday else null,
                            effectiveFrom = draftFrom.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                            effectiveUntil = draftUntil.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                            revision = schedules.firstOrNull { it.id == scheduleId }?.revision ?: 0L,
                            createdAt = schedules.firstOrNull { it.id == scheduleId }?.createdAt ?: 0L,
                            updatedAt = System.currentTimeMillis()
                        )
                        viewModel.saveSchedule(
                            mosque.id,
                            schedule,
                            entries.map { it.copy(scheduleId = scheduleId) },
                            confirmIqamahBeforeAdhan = true
                        )
                        selectedScheduleId = scheduleId
                    }
                }) { Text("Save anyway", color = c.accent) }
            },
            dismissButton = { TextButton(onClick = { showIqamahWarning = false }) { Text("Review", color = c.textSecondary) } }
        )
    }

    deleteScheduleTarget?.let { schedule ->
        GlassAlertDialog(
            onDismissRequest = { deleteScheduleTarget = null },
            title = { Text("Delete this timetable?", color = c.textPrimary) },
            text = { Text("The timetable entries are removed and the mosque's revision is bumped so stale alarms are cancelled.", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSchedule(schedule)
                    if (selectedScheduleId == schedule.id) startNewSchedule()
                    deleteScheduleTarget = null
                }) { Text("Delete", color = c.error) }
            },
            dismissButton = { TextButton(onClick = { deleteScheduleTarget = null }) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    previewSchedule?.let { schedule ->
        val mosque = savedId?.let { state.snapshot.mosque(it) }
        if (mosque != null) {
            val resolved = remember(schedule.id, state.snapshot.entries, state.snapshot.overrides) {
                MosqueScheduleResolver().resolve(
                    LocalDate.now(),
                    mosque,
                    state.snapshot.schedulesFor(mosque.id),
                    state.snapshot.entries,
                    state.snapshot.overrides
                )
            }
            GlassAlertDialog(
                onDismissRequest = { previewSchedule = null },
                title = { Text("Today · ${schedule.label.ifBlank { schedule.kind.title }}", color = c.textPrimary) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PrayerName.obligatories.forEach { prayer ->
                            val slot = resolved.slots[prayer]
                            LabeledValue(
                                prayer.title,
                                "Adhan ${WallClock.format(slot?.adhan) ?: "Not entered"} · Iqamah ${WallClock.format(slot?.iqamah) ?: "Not entered"}"
                            )
                        }
                        Text(
                            "Saved timetable only. Unsaved edits are not shown.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { previewSchedule = null }) { Text("Close", color = c.accent) } }
            )
        }
    }

    if (showIqamahOffsetDialog) {
        var offsetText by remember { mutableStateOf("15") }
        val offsetParsed = offsetText.toIntOrNull()
        val offsetInvalid = offsetParsed == null || offsetParsed !in 1..180
        GlassAlertDialog(
            onDismissRequest = { showIqamahOffsetDialog = false },
            title = { Text("Apply Iqamah offset", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Adds a fixed minute offset to each prayer that already has an entered Adhan. " +
                            "Blank Adhan fields are never modified.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 15, 20, 30).forEach { preset ->
                            GlassFilterChip(
                                label = "+$preset m",
                                selected = offsetText == preset.toString(),
                                onClick = { offsetText = preset.toString() }
                            )
                        }
                    }
                    NumberEntryField(
                        label = "Offset minutes",
                        value = offsetText,
                        onValueChange = { offsetText = it.filter { ch -> ch.isDigit() }.take(3) },
                        isError = offsetInvalid,
                        supportingText = if (offsetInvalid) "Enter 1–180 minutes" else null
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !offsetInvalid,
                    onClick = {
                        val minutes = offsetParsed?.coerceIn(1, 180) ?: return@TextButton
                        entries = entries.map { entry ->
                            val parsedAdhan = WallClock.parse(entry.adhan)
                            if (parsedAdhan != null) {
                                entry.copy(iqamah = WallClock.format(parsedAdhan.plusMinutesSafe(minutes)))
                            } else entry
                        }
                        showIqamahOffsetDialog = false
                    }
                ) { Text("Apply", color = c.accent) }
            },
            dismissButton = { TextButton(onClick = { showIqamahOffsetDialog = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }

    if (showCopyFixedDialog) {
        val fixedSchedule = schedules.firstOrNull { it.kind == ScheduleKind.FIXED }
        GlassAlertDialog(
            onDismissRequest = { showCopyFixedDialog = false },
            title = { Text("Copy Adhan times from Fixed?", color = c.textPrimary) },
            text = {
                Text(
                    "This copies entered Adhan times from your Fixed timetable layer into the current draft so you only adjust exceptions. Missing fields remain empty.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (fixedSchedule != null) {
                        val fixedEntries = state.snapshot.entriesFor(fixedSchedule.id).associateBy { it.prayer }
                        entries = PrayerName.obligatories.map { prayer ->
                            val existingEntry = entries.firstOrNull { it.prayer == prayer }
                                ?: ScheduleEntry(scheduleId = selectedScheduleId.orEmpty(), prayer = prayer)
                            val fixedAdhan = fixedEntries[prayer]?.adhan
                            if (!fixedAdhan.isNullOrBlank()) existingEntry.copy(adhan = fixedAdhan) else existingEntry
                        }
                    }
                    showCopyFixedDialog = false
                }) { Text("Copy Adhans", color = c.accent) }
            },
            dismissButton = { TextButton(onClick = { showCopyFixedDialog = false }) { Text("Cancel", color = c.textSecondary) } }
        )
    }
}

@Composable
private fun NewScheduleDialog(onDismiss: () -> Unit, onCreate: (ScheduleKind) -> Unit) {
    val c = LocalAppColors.current
    var kind by remember { mutableStateOf(ScheduleKind.FIXED) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a timetable layer", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleKind.entries.forEach { option ->
                    GlassFilterChip(
                        label = option.title,
                        selected = kind == option,
                        onClick = { kind = option },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    when (kind) {
                        ScheduleKind.FIXED -> "One normal daily timetable. A mosque can have only one fixed layer."
                        ScheduleKind.WEEKLY -> "Different times for a chosen weekday, such as Friday."
                        ScheduleKind.DATE_RANGE -> "Seasonal times between two dates, such as Ramadan."
                        ScheduleKind.DATE_OVERRIDE -> "One specific date that beats every other layer."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(kind) }) { Text("Continue", color = c.accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

private fun blankEntries(scheduleId: String): List<ScheduleEntry> =
    PrayerName.obligatories.map { ScheduleEntry(scheduleId = scheduleId, prayer = it) }

private fun upsertEntry(entries: List<ScheduleEntry>, entry: ScheduleEntry): List<ScheduleEntry> {
    val others = entries.filter { it.prayer != entry.prayer }
    return (others + entry).sortedBy { it.prayer.ordinal }
}

private fun dayName(isoDay: Int): String = when (isoDay) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    else -> "Sun"
}

@Composable
private fun MosqueCsvImportDialog(
    mosqueId: String,
    targetSchedule: MosqueSchedule?,
    onDismiss: () -> Unit,
    onImport: (com.example.prayer.CsvImportPreview) -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    var rawText by remember { mutableStateOf("") }
    var fileError by remember { mutableStateOf<String?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { content ->
            if (content.isNullOrBlank()) {
                fileError = "The selected CSV file was empty."
            } else {
                rawText = content
                fileError = null
            }
        }.onFailure {
            fileError = "Could not read the selected file."
        }
    }

    val scheduleId = remember(targetSchedule?.id) { targetSchedule?.id ?: UUID.randomUUID().toString() }
    val preview = remember(rawText, mosqueId, scheduleId) {
        if (rawText.isBlank()) null
        else MosqueCsvParser.parse(rawText = rawText, mosqueId = mosqueId, scheduleId = scheduleId)
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import CSV / TSV timetable", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Paste or pick a CSV/TSV spreadsheet. Supports daily rows (Prayer,Adhan,Iqamah) or dated rows (Date,Fajr,Dhuhr,Asr,Maghrib,Isha). Blank cells remain «Not entered».",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                SecondaryButton(
                    text = "Pick .csv / .tsv / .txt file",
                    onClick = {
                        fileLauncher.launch(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "text/tab-separated-values",
                                "text/plain"
                            )
                        )
                    }
                )
                GlassOutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it; fileError = null },
                    label = { Text("CSV / TSV contents") },
                    placeholder = { Text("Prayer,Adhan,Iqamah\nFajr,05:15,05:45\n...") },
                    minLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csv_import_input")
                )
                fileError?.let { msg ->
                    ErrorBanner(
                        title = "File read error",
                        message = msg,
                        onDismiss = { fileError = null }
                    )
                }
                if (preview != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (preview.isEmpty) c.error.copy(alpha = 0.08f) else c.glassSurfaceStrong,
                        border = BorderStroke(1.dp, if (preview.isEmpty) c.error else c.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                preview.summary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (preview.isEmpty) c.error else c.textPrimary
                            )
                            preview.entries.filter { it.adhan != null || it.iqamah != null }.forEach { entry ->
                                Text(
                                    "${entry.prayer.title}: Adhan ${entry.adhan ?: "Not entered"} · Iqamah ${entry.iqamah ?: "Not entered"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                            }
                            preview.overrides.take(5).forEach { ov ->
                                Text(
                                    "${ov.date} · ${ov.prayer.title}: ${ov.adhan ?: "—"} / ${ov.iqamah ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = c.textSecondary
                                )
                            }
                            if (preview.overrides.size > 5) {
                                Text(
                                    "+${preview.overrides.size - 5} more dated entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            preview.skippedLines.take(3).forEach { warn ->
                                Text(
                                    "• $warn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.warning
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = preview != null && !preview.isEmpty,
                onClick = { if (preview != null && !preview.isEmpty) onImport(preview) },
                modifier = Modifier.testTag("csv_import_confirm_button")
            ) {
                Text("Import", color = if (preview != null && !preview.isEmpty) c.accent else c.textSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}

