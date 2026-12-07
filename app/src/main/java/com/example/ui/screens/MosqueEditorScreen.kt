package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.InfoBanner
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryGlassButton
import com.example.domain.model.GeoMath
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleKind
import com.example.navigation.LocalContentPadding
import com.example.prayer.MosqueScheduleDiffCalculator
import com.example.prayer.validatePrayerEntries
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.clearPastManualOverrides
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Composable
fun MosqueEditorScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    mosqueId: String?,
    onBack: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val existing = state.snapshot.mosque(mosqueId)
    val newId = rememberSaveable { UUID.randomUUID().toString() }
    var savedId by rememberSaveable(mosqueId) { mutableStateOf(mosqueId) }
    var profileError by rememberSaveable { mutableStateOf<String?>(null) }

    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var address by rememberSaveable(existing?.id) { mutableStateOf(existing?.addressLabel ?: "") }
    var latitude by rememberSaveable(existing?.id) { mutableStateOf(existing?.latitude?.toString() ?: "") }
    var longitude by rememberSaveable(existing?.id) { mutableStateOf(existing?.longitude?.toString() ?: "") }
    var timezone by rememberSaveable(existing?.id) { mutableStateOf(existing?.timezoneId ?: ZoneId.systemDefault().id) }
    var notes by rememberSaveable(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var priority by rememberSaveable(existing?.id) { mutableStateOf((existing?.userPriority ?: 100).toString()) }
    var enabled by rememberSaveable(existing?.id) { mutableStateOf(existing?.isEnabled ?: true) }
    var archived by rememberSaveable(existing?.id) { mutableStateOf(existing?.isArchived ?: false) }

    val schedules = state.snapshot.schedulesFor(savedId.orEmpty())
    var selectedScheduleId by rememberSaveable { mutableStateOf<String?>(null) }
    var draftKind by rememberSaveable { mutableStateOf(ScheduleKind.FIXED) }
    var draftLabel by rememberSaveable { mutableStateOf("") }
    var draftWeekday by rememberSaveable { mutableStateOf<Int?>(null) }
    var draftFrom by rememberSaveable { mutableStateOf("") }
    var draftUntil by rememberSaveable { mutableStateOf("") }
    var entries by remember { mutableStateOf(blankEntries("")) }
    var showNewScheduleDialog by rememberSaveable { mutableStateOf(false) }
    var saveError by rememberSaveable { mutableStateOf<String?>(null) }
    var showIqamahWarning by rememberSaveable { mutableStateOf(false) }
    var deleteScheduleTarget by remember { mutableStateOf<MosqueSchedule?>(null) }
    var previewSchedule by remember { mutableStateOf<MosqueSchedule?>(null) }
    var showIqamahOffsetDialog by rememberSaveable { mutableStateOf(false) }
    var showCopyFixedDialog by rememberSaveable { mutableStateOf(false) }
    var showCsvImportDialog by rememberSaveable { mutableStateOf(false) }
    var showShareQrDialog by rememberSaveable { mutableStateOf(false) }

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

    fun saveMosqueProfile() {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            profileError = "Enter the mosque name."
            return
        }
        val lat = latitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val lon = longitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if (latitude.isNotBlank() && lat == null || longitude.isNotBlank() && lon == null) {
            profileError = "Coordinates must be valid numbers."
            return
        }
        if ((lat == null) != (lon == null)) {
            profileError = "Enter both coordinates or leave both empty."
            return
        }
        if (lat != null && lon != null && (!GeoMath.isValidLatitude(lat) || !GeoMath.isValidLongitude(lon))) {
            profileError = "Latitude must be -90..90 and longitude -180..180."
            return
        }
        val zone = runCatching { ZoneId.of(timezone.trim()) }.getOrNull() ?: run {
            profileError = "Enter a valid timezone such as Asia/Karachi."
            return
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
    }

    fun saveScheduleDraft() {
        val mosque = savedId?.let { state.snapshot.mosque(it) }
        if (mosque == null) {
            saveError = "Save the mosque profile first."
            return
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
            return
        }
        if (draftKind == ScheduleKind.DATE_RANGE && until == null) {
            saveError = "Enter the end date as yyyy-MM-dd."
            return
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
            return
        }
        if (validation.warnings.isNotEmpty()) {
            showIqamahWarning = true
            return
        }
        viewModel.saveSchedule(mosque.id, schedule, normalized, confirmIqamahBeforeAdhan = true)
        selectedScheduleId = scheduleId
        saveError = null
    }

    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val profileCardBlock: @Composable () -> Unit = {
        MosqueProfileCard(
            name = name,
            address = address,
            latitude = latitude,
            longitude = longitude,
            timezone = timezone,
            notes = notes,
            priority = priority,
            enabled = enabled,
            archived = archived,
            profileError = profileError,
            onNameChange = { name = it; profileError = null },
            onAddressChange = { address = it },
            onLatitudeChange = { latitude = it; profileError = null },
            onLongitudeChange = { longitude = it; profileError = null },
            onTimezoneChange = { timezone = it; profileError = null },
            onNotesChange = { notes = it },
            onPriorityChange = { priority = it },
            onEnabledChange = { enabled = it },
            onArchivedChange = { archived = it },
            onDismissError = { profileError = null },
            onSaveProfile = ::saveMosqueProfile
        )
    }

    val timetablesOverviewBlock: @Composable () -> Unit = {
        MosqueTimetablesOverviewCard(
            savedId = savedId,
            schedules = schedules,
            selectedScheduleId = selectedScheduleId,
            onSelectSchedule = ::loadSchedule,
            onPreviewSchedule = { previewSchedule = it },
            onNewSchedule = { showNewScheduleDialog = true; startNewSchedule() },
            onOpenCsvImport = { showCsvImportDialog = true },
            onRequestDeleteSchedule = { deleteScheduleTarget = it }
        )
    }

    val draftDiffReport = remember(selectedScheduleId, entries, state.snapshot.entries) {
        val id = selectedScheduleId ?: return@remember null
        val savedEntries = state.snapshot.entriesFor(id)
        MosqueScheduleDiffCalculator.diffScheduleEntries(savedEntries, entries)
    }

    val scheduleEditorCardBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            MosqueScheduleEditorCard(
                selectedScheduleId = selectedScheduleId,
                draftKind = draftKind,
                draftLabel = draftLabel,
                draftWeekday = draftWeekday,
                draftFrom = draftFrom,
                draftUntil = draftUntil,
                entries = entries,
                hasFixedSchedule = schedules.any { it.kind == ScheduleKind.FIXED },
                saveError = saveError,
                onDraftKindChange = { draftKind = it },
                onDraftLabelChange = { draftLabel = it },
                onDraftWeekdayChange = { draftWeekday = it },
                onDraftFromChange = { draftFrom = it; saveError = null },
                onDraftUntilChange = { draftUntil = it; saveError = null },
                onEntriesChange = { entries = it },
                onOpenIqamahOffset = { showIqamahOffsetDialog = true },
                onOpenCopyFixed = { showCopyFixedDialog = true },
                onDismissSaveError = { saveError = null },
                onSaveSchedule = ::saveScheduleDraft
            )
            if (draftDiffReport != null && draftDiffReport.hasChanges) {
                MosqueDiffPreviewCard(
                    report = draftDiffReport,
                    modifier = Modifier.testTag("editor_unsaved_diff_preview")
                )
            }
        }
    }

    val mosqueOverrides = remember(savedId, state.snapshot.overrides) {
        val id = savedId ?: return@remember emptyList()
        state.snapshot.overrides.filter { it.mosqueId == id }
    }
    val editorToday = state.today?.today ?: LocalDate.now()
    var overrideDate by remember(savedId, editorToday) { mutableStateOf(editorToday) }
    var overridePrayer by rememberSaveable(savedId) { mutableStateOf(PrayerName.FAJR) }

    val manualOverrideBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
            MosqueManualOverrideCard(
                savedId = savedId,
                today = editorToday,
                selectedDate = overrideDate,
                selectedPrayer = overridePrayer,
                existingOverrides = mosqueOverrides,
                onSelectDate = { overrideDate = it },
                onSelectPrayer = { overridePrayer = it },
                onSaveOverride = viewModel::saveManualOverride
            )
            val activeMosqueId = savedId
            if (activeMosqueId != null && mosqueOverrides.isNotEmpty()) {
                MosqueOverridesCard(
                    overrides = mosqueOverrides,
                    today = editorToday,
                    onDeleteOverride = { ov ->
                        viewModel.saveManualOverride(ov.copy(adhan = null, iqamah = null))
                    },
                    onClearPastOverrides = {
                        viewModel.clearPastManualOverrides(activeMosqueId, editorToday)
                    },
                    onSelectOverride = { ov ->
                        overrideDate = ov.date
                        overridePrayer = ov.prayer
                    }
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (existing == null && savedId == null) "New mosque" else (name.ifBlank { "Mosque" }),
            subtitle = stringResource(R.string.mosque_editor_subtitle),
            onBack = onBack
        )
        if (isCompact) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mosque_editor_list"),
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
                    item {
                        SecondaryGlassButton(
                            text = stringResource(R.string.mosque_share_qr_btn),
                            icon = Icons.Outlined.QrCode2,
                            onClick = { showShareQrDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_share_qr_button")
                        )
                    }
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
                    if (savedId != null) {
                        SecondaryGlassButton(
                            text = stringResource(R.string.mosque_share_qr_btn),
                            icon = Icons.Outlined.QrCode2,
                            onClick = { showShareQrDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_share_qr_button")
                        )
                    }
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

    MosqueEditorDialogsHost(
        state = state,
        viewModel = viewModel,
        savedId = savedId,
        schedules = schedules,
        selectedScheduleId = selectedScheduleId,
        draftKind = draftKind,
        draftLabel = draftLabel,
        draftWeekday = draftWeekday,
        draftFrom = draftFrom,
        draftUntil = draftUntil,
        entries = entries,
        showCsvImportDialog = showCsvImportDialog,
        showNewScheduleDialog = showNewScheduleDialog,
        showIqamahWarning = showIqamahWarning,
        deleteScheduleTarget = deleteScheduleTarget,
        previewSchedule = previewSchedule,
        showIqamahOffsetDialog = showIqamahOffsetDialog,
        showCopyFixedDialog = showCopyFixedDialog,
        onDismissCsvImport = { showCsvImportDialog = false },
        onDismissNewSchedule = { showNewScheduleDialog = false },
        onCreateNewSchedule = { kind ->
            startNewSchedule()
            draftKind = kind
            showNewScheduleDialog = false
        },
        onDismissIqamahWarning = { showIqamahWarning = false },
        onSelectScheduleId = { selectedScheduleId = it },
        onDismissDeleteSchedule = { deleteScheduleTarget = null },
        onDeletedCurrentSchedule = ::startNewSchedule,
        onDismissPreviewSchedule = { previewSchedule = null },
        onDismissIqamahOffset = { showIqamahOffsetDialog = false },
        onDismissCopyFixed = { showCopyFixedDialog = false },
        onUpdateEntries = { entries = it }
    )

    val shareMosqueId = savedId
    if (showShareQrDialog && shareMosqueId != null) {
        MosqueQrShareDialog(
            mosqueId = shareMosqueId,
            mosqueName = name.ifBlank { "Mosque" },
            viewModel = viewModel,
            onDismiss = { showShareQrDialog = false }
        )
    }
}
