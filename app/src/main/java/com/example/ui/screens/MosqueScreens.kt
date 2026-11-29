package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.domain.model.MosqueProfile
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import kotlinx.coroutines.launch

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

