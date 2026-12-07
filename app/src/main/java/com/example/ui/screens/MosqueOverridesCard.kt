package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.SecondaryButton
import com.example.core.design.SectionTitle
import com.example.core.design.TimeEntryField
import com.example.domain.model.ManualOverride
import com.example.domain.model.PrayerName
import com.example.domain.model.WallClock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MosqueManualOverrideCard(
    savedId: String?,
    today: LocalDate,
    selectedDate: LocalDate,
    selectedPrayer: PrayerName,
    existingOverrides: List<ManualOverride> = emptyList(),
    onSelectDate: (LocalDate) -> Unit,
    onSelectPrayer: (PrayerName) -> Unit,
    onSaveOverride: (ManualOverride) -> Unit
) {
    val c = LocalAppColors.current
    val tomorrow = today.plusDays(1)
    val existingForSelection = existingOverrides.firstOrNull {
        it.date == selectedDate && it.prayer == selectedPrayer
    }
    var overrideAdhan by remember(selectedDate, selectedPrayer, existingForSelection?.adhan) {
        mutableStateOf(existingForSelection?.adhan)
    }
    var overrideIqamah by remember(selectedDate, selectedPrayer, existingForSelection?.iqamah) {
        mutableStateOf(existingForSelection?.iqamah)
    }
    var overrideError by remember(selectedDate, selectedPrayer) {
        mutableStateOf<String?>(null)
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.override_form_title), modifier = Modifier.padding(top = 0.dp))
        FrostedCard(modifier = Modifier.testTag("mosque_manual_override_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.override_form_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassFilterChip(
                        label = stringResource(R.string.override_date_today),
                        selected = selectedDate == today,
                        onClick = { onSelectDate(today) },
                        modifier = Modifier.testTag("override_date_today_chip")
                    )
                    GlassFilterChip(
                        label = stringResource(R.string.override_date_tomorrow),
                        selected = selectedDate == tomorrow,
                        onClick = { onSelectDate(tomorrow) },
                        modifier = Modifier.testTag("override_date_tomorrow_chip")
                    )
                    TextButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.testTag("override_pick_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = stringResource(R.string.override_pick_date),
                            tint = c.accentInk,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp)
                        )
                        Text(stringResource(R.string.override_pick_date), color = c.accentInk)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.override_selected_date, selectedDate.toString()),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = c.textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("override_selected_date_label")
                    )
                    if (existingForSelection != null) {
                        Box(modifier = Modifier.testTag("override_existing_loaded_pill")) {
                            Pill(
                                text = stringResource(R.string.override_existing_loaded),
                                color = c.accentInk,
                                background = c.accentSoft
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerName.obligatories.forEach { prayer ->
                        GlassFilterChip(
                            label = prayer.title,
                            selected = selectedPrayer == prayer,
                            onClick = { onSelectPrayer(prayer) },
                            modifier = Modifier.testTag("override_prayer_chip_${prayer.name}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeEntryField(
                        label = stringResource(R.string.adhan_label),
                        value = overrideAdhan,
                        onValueChange = { overrideAdhan = it; overrideError = null },
                        enabled = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("override_adhan_input")
                    )
                    TimeEntryField(
                        label = stringResource(R.string.iqamah_label),
                        value = overrideIqamah,
                        onValueChange = { overrideIqamah = it; overrideError = null },
                        enabled = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("override_iqamah_input")
                    )
                }
                overrideError?.let {
                    ErrorBanner(
                        title = "Check override time",
                        message = it,
                        onDismiss = { overrideError = null }
                    )
                }
                SecondaryButton(
                    text = stringResource(R.string.override_save_for_date, selectedDate.toString()),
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
                                date = selectedDate,
                                prayer = selectedPrayer,
                                adhan = overrideAdhan,
                                iqamah = overrideIqamah
                            )
                        )
                    },
                    modifier = Modifier.testTag("override_save_button")
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onSelectDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("override_date_picker_confirm")
                ) {
                    Text(stringResource(R.string.action_save), color = c.accentInk)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.testTag("override_date_picker_cancel")
                ) {
                    Text(stringResource(R.string.action_cancel), color = c.textSecondary)
                }
            },
            modifier = Modifier.testTag("override_date_picker_dialog")
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
internal fun MosqueOverridesCard(
    overrides: List<ManualOverride>,
    today: LocalDate,
    onDeleteOverride: (ManualOverride) -> Unit,
    onClearPastOverrides: () -> Unit,
    onSelectOverride: ((ManualOverride) -> Unit)? = null
) {
    val c = LocalAppColors.current
    val sorted = overrides.sortedWith(compareBy<ManualOverride> { it.date }.thenBy { it.prayer.ordinal })
    val pastCount = sorted.count { it.date.isBefore(today) }
    val notEntered = stringResource(R.string.not_entered_label)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle(
                text = stringResource(R.string.overrides_section_title),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 0.dp)
            )
            if (pastCount > 0) {
                TextButton(
                    onClick = onClearPastOverrides,
                    modifier = Modifier.testTag("overrides_clear_past_button")
                ) {
                    Text(
                        "${stringResource(R.string.overrides_clear_past)} ($pastCount)",
                        color = c.warning
                    )
                }
            }
        }
        FrostedCard(modifier = Modifier.testTag("mosque_overrides_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.overrides_section_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                if (sorted.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventBusy,
                            contentDescription = null,
                            tint = c.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.overrides_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            modifier = Modifier.testTag("mosque_overrides_empty")
                        )
                    }
                } else {
                    sorted.forEach { ov ->
                        val isPast = ov.date.isBefore(today)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.glassSurfaceStrong,
                            border = BorderStroke(1.dp, if (isPast) c.warning.copy(alpha = 0.4f) else c.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (onSelectOverride != null) {
                                        Modifier.clickable { onSelectOverride(ov) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("override_row_${ov.date}_${ov.prayer.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${ov.date} · ${ov.prayer.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.textPrimary
                                        )
                                        if (isPast) {
                                            Pill(
                                                text = stringResource(R.string.overrides_past_tag),
                                                color = c.warning,
                                                background = c.warning.copy(alpha = 0.14f)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${stringResource(R.string.adhan_label)} ${ov.adhan ?: notEntered} · " +
                                            "${stringResource(R.string.iqamah_label)} ${ov.iqamah ?: notEntered}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = c.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteOverride(ov) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("override_delete_${ov.date}_${ov.prayer.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete override ${ov.date} ${ov.prayer.title}",
                                        tint = c.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
