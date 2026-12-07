package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryGlassButton
import com.example.domain.model.DevotionalRoutine
import com.example.domain.model.RoutineReminderAnchor
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.adoptRoutineTemplates
import com.example.ui.deleteDevotionalRoutine
import com.example.ui.saveDevotionalRoutine
import com.example.ui.toggleRoutineStep
import java.time.LocalDate
import java.util.UUID

@Composable
fun DevotionalRoutinesScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val dateIso = (state.today?.today ?: LocalDate.now()).toString()
    val routines = state.settings.devotionalRoutines
    val completedToday = state.settings.routineCompletedSteps[dateIso].orEmpty()
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var reminderTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val reminderTarget = routines.firstOrNull { it.id == reminderTargetId }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.routines_title),
            subtitle = stringResource(R.string.routines_subtitle),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("devotional_routines_list"),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryGlassButton(
                        text = stringResource(R.string.routines_new_btn),
                        icon = Icons.Outlined.Add,
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("routines_new_button")
                    )
                    SecondaryGlassButton(
                        text = stringResource(R.string.routines_starter_btn),
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = { viewModel.adoptRoutineTemplates() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("routines_starter_pack_button")
                    )
                }
            }

            if (routines.isEmpty()) {
                item {
                    FrostedCard {
                        EmptyState(
                            icon = Icons.Outlined.AutoAwesome,
                            message = stringResource(R.string.routines_empty_msg),
                            actionLabel = stringResource(R.string.routines_empty_action),
                            onAction = { viewModel.adoptRoutineTemplates() }
                        )
                    }
                }
            } else {
                items(routines, key = { it.id }) { routine ->
                    val doneSteps = routine.steps.indices.count { idx ->
                        "${routine.id}::$idx" in completedToday
                    }
                    val hasReminder = routine.reminderAnchor != RoutineReminderAnchor.NONE
                    FrostedCard(modifier = Modifier.testTag("routine_card_${routine.id}")) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = routine.windowLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                                Pill(
                                    text = "$doneSteps / ${routine.steps.size}",
                                    color = if (doneSteps == routine.steps.size && routine.steps.isNotEmpty()) c.success else c.accentInk,
                                    background = if (doneSteps == routine.steps.size && routine.steps.isNotEmpty()) c.success.copy(alpha = 0.16f) else c.accentSoft
                                )
                                IconButton(
                                    onClick = { reminderTargetId = routine.id },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("routine_reminder_button_${routine.id}")
                                ) {
                                    Icon(
                                        imageVector = if (hasReminder) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
                                        contentDescription = "${routine.title} alarm",
                                        tint = if (hasReminder) c.accentInk else c.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteDevotionalRoutine(routine.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("routine_delete_${routine.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${routine.title}",
                                        tint = c.textSecondary
                                    )
                                }
                            }
                            if (hasReminder) {
                                Box(modifier = Modifier.testTag("routine_reminder_badge_${routine.id}")) {
                                    Pill(
                                        text = "${routine.reminderAnchor.label} · ${routine.reminderOffsetMinutes}m",
                                        color = c.accentInk,
                                        background = c.accentSoft
                                    )
                                }
                            }
                            routine.steps.forEachIndexed { idx, stepLabel ->
                                val key = "${routine.id}::$idx"
                                val checked = key in completedToday
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (checked) c.success.copy(alpha = 0.12f) else c.glassSurfaceStrong)
                                        .clickable(role = Role.Checkbox) {
                                            viewModel.toggleRoutineStep(dateIso, key)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("routine_step_${routine.id}_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (checked) c.success else c.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stepLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!state.settings.remindersEnabled && routines.any { it.reminderAnchor != RoutineReminderAnchor.NONE }) {
                item {
                    InfoBanner(stringResource(R.string.routines_master_reminders_off_hint))
                }
            }

            item {
                InfoBanner(stringResource(R.string.routines_info_banner))
            }
        }
    }

    if (showCreateDialog) {
        CreateRoutineDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { title, window, steps, anchor, offsetMinutes ->
                viewModel.saveDevotionalRoutine(
                    DevotionalRoutine(
                        id = "custom_${UUID.randomUUID().toString().take(8)}",
                        title = title,
                        windowLabel = window,
                        steps = steps,
                        reminderAnchor = anchor,
                        reminderOffsetMinutes = offsetMinutes
                    )
                )
                showCreateDialog = false
            }
        )
    }

    reminderTarget?.let { target ->
        RoutineReminderDialog(
            routine = target,
            remindersMasterEnabled = state.settings.remindersEnabled,
            onDismiss = { reminderTargetId = null },
            onSave = { anchor, offsetMinutes ->
                viewModel.saveDevotionalRoutine(
                    target.copy(
                        reminderAnchor = anchor,
                        reminderOffsetMinutes = offsetMinutes
                    )
                )
                reminderTargetId = null
            }
        )
    }
}

@Composable
private fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, windowLabel: String, steps: List<String>, anchor: RoutineReminderAnchor, offsetMinutes: Int) -> Unit
) {
    val c = LocalAppColors.current
    var title by rememberSaveable { mutableStateOf("") }
    var windowLabel by rememberSaveable { mutableStateOf("After Fajr") }
    var stepsText by rememberSaveable { mutableStateOf("") }
    var anchor by rememberSaveable { mutableStateOf(RoutineReminderAnchor.NONE) }
    var offsetMinutes by rememberSaveable { mutableIntStateOf(15) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    val windows = listOf("After Fajr", "After Fard", "Evening", "Before Sleep", "Anytime")

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.routines_create_title), color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassOutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text(stringResource(R.string.routines_title_label)) },
                    placeholder = { Text("Post-Fajr Focus") },
                    isError = validationError != null && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_title_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    windows.forEach { w ->
                        GlassFilterChip(
                            label = w,
                            selected = windowLabel == w,
                            onClick = { windowLabel = w }
                        )
                    }
                }
                GlassOutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it; validationError = null },
                    label = { Text(stringResource(R.string.routines_steps_label)) },
                    placeholder = { Text("Ayat al-Kursi\n100x Istighfar") },
                    isError = validationError != null && stepsText.lines().none { line -> line.isNotBlank() },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_steps_input")
                )
                RoutineReminderControls(
                    anchor = anchor,
                    offsetMinutes = offsetMinutes,
                    onAnchorChange = { anchor = it },
                    onOffsetChange = { offsetMinutes = it }
                )
                validationError?.let { msg ->
                    ErrorBanner(
                        title = "Complete routine details",
                        message = msg,
                        onDismiss = { validationError = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val steps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    when {
                        title.isBlank() -> validationError = "Enter a title for this routine."
                        steps.isEmpty() -> validationError = "Add at least one step on its own line."
                        else -> {
                            validationError = null
                            onSave(title.trim(), windowLabel, steps, anchor, offsetMinutes)
                        }
                    }
                },
                modifier = Modifier.testTag("routine_save_dialog_button")
            ) {
                Text(stringResource(R.string.action_save), color = c.accentInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) }
        }
    )
}

@Composable
private fun RoutineReminderDialog(
    routine: DevotionalRoutine,
    remindersMasterEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (RoutineReminderAnchor, Int) -> Unit
) {
    val c = LocalAppColors.current
    var anchor by rememberSaveable(routine.id) { mutableStateOf(routine.reminderAnchor) }
    var offsetMinutes by rememberSaveable(routine.id) { mutableIntStateOf(routine.reminderOffsetMinutes) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.routines_reminder_dialog_title), color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                RoutineReminderControls(
                    anchor = anchor,
                    offsetMinutes = offsetMinutes,
                    onAnchorChange = { anchor = it },
                    onOffsetChange = { offsetMinutes = it }
                )
                if (!remindersMasterEnabled && anchor != RoutineReminderAnchor.NONE) {
                    Text(
                        text = stringResource(R.string.routines_master_reminders_off_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.warning
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(anchor, offsetMinutes) },
                modifier = Modifier.testTag("routine_reminder_save_button")
            ) {
                Text(stringResource(R.string.action_save), color = c.accentInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = c.textSecondary) }
        }
    )
}

@Composable
private fun RoutineReminderControls(
    anchor: RoutineReminderAnchor,
    offsetMinutes: Int,
    onAnchorChange: (RoutineReminderAnchor) -> Unit,
    onOffsetChange: (Int) -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.routines_reminder_section),
            style = MaterialTheme.typography.labelLarge,
            color = c.textPrimary
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RoutineReminderAnchor.entries.forEach { option ->
                GlassFilterChip(
                    label = option.label,
                    selected = anchor == option,
                    onClick = { onAnchorChange(option) },
                    modifier = Modifier.testTag("routine_anchor_${option.key}")
                )
            }
        }
        if (anchor != RoutineReminderAnchor.NONE) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(5, 10, 15, 30).forEach { mins ->
                    GlassFilterChip(
                        label = "${mins}m",
                        selected = offsetMinutes == mins,
                        onClick = { onOffsetChange(mins) },
                        modifier = Modifier.testTag("routine_offset_$mins")
                    )
                }
            }
        }
    }
}
