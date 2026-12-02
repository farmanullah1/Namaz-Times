package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
    var showCreateDialog by remember { mutableStateOf(false) }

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
                        text = "New routine",
                        icon = Icons.Outlined.Add,
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("routines_new_button")
                    )
                    SecondaryGlassButton(
                        text = "Starter pack",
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
                            message = "No devotional routines created yet. Build your own checklist or adopt the starter pack.",
                            actionLabel = "Add starter routines",
                            onAction = { viewModel.adoptRoutineTemplates() }
                        )
                    }
                }
            } else {
                items(routines, key = { it.id }) { routine ->
                    val doneSteps = routine.steps.indices.count { idx ->
                        "${routine.id}::$idx" in completedToday
                    }
                    FrostedCard(modifier = Modifier.testTag("routine_card_${routine.id}")) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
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

            item {
                InfoBanner(
                    "Routines reset automatically each local day while keeping your checklist definitions backed up in local and optional encrypted exports."
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateRoutineDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { title, window, steps ->
                viewModel.saveDevotionalRoutine(
                    DevotionalRoutine(
                        id = "custom_${UUID.randomUUID().toString().take(8)}",
                        title = title,
                        windowLabel = window,
                        steps = steps
                    )
                )
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, windowLabel: String, steps: List<String>) -> Unit
) {
    val c = LocalAppColors.current
    var title by remember { mutableStateOf("") }
    var windowLabel by remember { mutableStateOf("After Fajr") }
    var stepsText by remember { mutableStateOf("") }
    val windows = listOf("After Fajr", "After Fard", "Evening", "Before Sleep", "Anytime")

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create routine", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Routine title") },
                    placeholder = { Text("Post-Fajr Focus") },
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
                    onValueChange = { stepsText = it },
                    label = { Text("Checklist steps (one per line)") },
                    placeholder = { Text("Ayat al-Kursi\n100x Istighfar") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_steps_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val steps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    if (title.isNotBlank() && steps.isNotEmpty()) {
                        onSave(title.trim(), windowLabel, steps)
                    }
                },
                modifier = Modifier.testTag("routine_save_dialog_button")
            ) {
                Text("Save", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}
