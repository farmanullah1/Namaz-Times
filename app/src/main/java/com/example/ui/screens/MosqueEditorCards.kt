package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.NumberEntryField
import com.example.core.design.PrimaryButton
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
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun MosqueProfileCard(
    name: String,
    address: String,
    latitude: String,
    longitude: String,
    timezone: String,
    notes: String,
    priority: String,
    enabled: Boolean,
    archived: Boolean,
    profileError: String?,
    onNameChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onTimezoneChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onPriorityChange: (String) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onArchivedChange: (Boolean) -> Unit,
    onDismissError: () -> Unit,
    onSaveProfile: () -> Unit
) {
    val c = LocalAppColors.current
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
                onValueChange = onNameChange,
                label = { Text("Mosque name") },
                isError = nameInvalid,
                supportingText = if (nameInvalid) { { Text("Required") } } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            GlassOutlinedTextField(
                value = address,
                onValueChange = onAddressChange,
                label = { Text("Address / area") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassOutlinedTextField(
                    value = latitude,
                    onValueChange = onLatitudeChange,
                    label = { Text("Latitude (optional)") },
                    isError = latInvalid || (pairMissing && latitude.isBlank()),
                    supportingText = if (latInvalid) { { Text("-90..90") } } else null,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                GlassOutlinedTextField(
                    value = longitude,
                    onValueChange = onLongitudeChange,
                    label = { Text("Longitude (optional)") },
                    isError = lonInvalid || (pairMissing && longitude.isBlank()),
                    supportingText = if (lonInvalid) { { Text("-180..180") } } else null,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            GlassOutlinedTextField(
                value = timezone,
                onValueChange = onTimezoneChange,
                label = { Text("Timezone (IANA)") },
                isError = zoneInvalid || (profileError != null && timezone.isBlank()),
                supportingText = if (zoneInvalid) { { Text("e.g. Asia/Karachi") } } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            GlassOutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                label = { Text("Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberEntryField("Priority", priority, onPriorityChange, Modifier.weight(1f))
            }
            SettingSwitchRow("Enabled", "Disabled mosques stop reminders but keep their data.", enabled, onEnabledChange)
            SettingSwitchRow("Archived", "Hidden from selection, retained with history.", archived, onArchivedChange)
            profileError?.let { msg ->
                ErrorBanner(
                    title = "Check mosque profile",
                    message = msg,
                    onDismiss = onDismissError
                )
            }
            PrimaryButton("Save mosque profile", onClick = onSaveProfile)
        }
    }
}

@Composable
internal fun MosqueTimetablesOverviewCard(
    savedId: String?,
    schedules: List<MosqueSchedule>,
    selectedScheduleId: String?,
    onSelectSchedule: (MosqueSchedule) -> Unit,
    onPreviewSchedule: (MosqueSchedule) -> Unit,
    onNewSchedule: () -> Unit,
    onOpenCsvImport: () -> Unit,
    onRequestDeleteSchedule: (MosqueSchedule) -> Unit
) {
    val c = LocalAppColors.current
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
                                onClick = { onSelectSchedule(schedule) },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { onPreviewSchedule(schedule) }) { Text("Preview", color = c.accent) }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = onNewSchedule) {
                            Text("New timetable", color = c.accent)
                        }
                        TextButton(
                            onClick = onOpenCsvImport,
                            modifier = Modifier.testTag("mosque_import_csv_button")
                        ) {
                            Text("Import CSV / Table", color = c.accent)
                        }
                        if (selectedScheduleId != null) {
                            TextButton(onClick = {
                                schedules.firstOrNull { it.id == selectedScheduleId }?.let(onRequestDeleteSchedule)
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

@Composable
internal fun MosqueScheduleEditorCard(
    selectedScheduleId: String?,
    draftKind: ScheduleKind,
    draftLabel: String,
    draftWeekday: Int?,
    draftFrom: String,
    draftUntil: String,
    entries: List<ScheduleEntry>,
    hasFixedSchedule: Boolean,
    saveError: String?,
    onDraftKindChange: (ScheduleKind) -> Unit,
    onDraftLabelChange: (String) -> Unit,
    onDraftWeekdayChange: (Int?) -> Unit,
    onDraftFromChange: (String) -> Unit,
    onDraftUntilChange: (String) -> Unit,
    onEntriesChange: (List<ScheduleEntry>) -> Unit,
    onOpenIqamahOffset: () -> Unit,
    onOpenCopyFixed: () -> Unit,
    onDismissSaveError: () -> Unit,
    onSaveSchedule: () -> Unit
) {
    val c = LocalAppColors.current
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
                        onClick = { onDraftKindChange(kind) }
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
                            onClick = { onDraftWeekdayChange(day) }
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
                        onValueChange = onDraftFromChange,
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
                            onValueChange = onDraftUntilChange,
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
            GlassOutlinedTextField(
                value = draftLabel,
                onValueChange = onDraftLabelChange,
                label = { Text("Label (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onOpenIqamahOffset) {
                    Text("Set +N min Iqamah from Adhan", color = c.accent)
                }
                if (draftKind != ScheduleKind.FIXED && hasFixedSchedule) {
                    TextButton(onClick = onOpenCopyFixed) {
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
                            onValueChange = { value -> onEntriesChange(upsertEntry(entries, entry.copy(adhan = value))) },
                            modifier = Modifier.weight(1f)
                        )
                        TimeEntryField(
                            label = "Iqamah",
                            value = entry.iqamah,
                            onValueChange = { value -> onEntriesChange(upsertEntry(entries, entry.copy(iqamah = value))) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassFilterChip(
                            label = "Adhan alert",
                            selected = entry.adhanReminder,
                            onClick = { onEntriesChange(upsertEntry(entries, entry.copy(adhanReminder = !entry.adhanReminder))) }
                        )
                        GlassFilterChip(
                            label = "Iqamah alert",
                            selected = entry.iqamahReminder,
                            onClick = { onEntriesChange(upsertEntry(entries, entry.copy(iqamahReminder = !entry.iqamahReminder))) }
                        )
                    }
                    if (prayer == PrayerName.DHUHR) {
                        Text("Friday / Jumuah fields", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimeEntryField(
                                label = "Khutbah",
                                value = entry.khutbah,
                                onValueChange = { value -> onEntriesChange(upsertEntry(entries, entry.copy(khutbah = value))) },
                                modifier = Modifier.weight(1f)
                            )
                            TimeEntryField(
                                label = "Jumuah",
                                value = entry.jumuah,
                                onValueChange = { value -> onEntriesChange(upsertEntry(entries, entry.copy(jumuah = value))) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimeEntryField(
                                label = "Second Jumuah",
                                value = entry.secondJumuah,
                                onValueChange = { value -> onEntriesChange(upsertEntry(entries, entry.copy(secondJumuah = value))) },
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = entry.fridayNote,
                                onValueChange = { value -> onEntriesChange(upsertEntry(entries, entry.copy(fridayNote = value))) },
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
                    onDismiss = onDismissSaveError
                )
            }
            PrimaryButton("Save timetable revision", onClick = onSaveSchedule)
        }
    }
}

@Composable
internal fun MosqueManualOverrideCard(
    savedId: String?,
    onSaveOverride: (ManualOverride) -> Unit
) {
    val c = LocalAppColors.current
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
                        onSaveOverride(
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
