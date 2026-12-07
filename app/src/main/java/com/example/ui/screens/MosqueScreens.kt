package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.core.design.launchSafely
import com.example.domain.model.MosqueProfile
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.duplicateMosque
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var deleteTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var shareTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPasteImport by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    val deleteTarget = deleteTargetId?.let { state.snapshot.mosque(it) }
    val shareTarget = shareTargetId?.let { state.snapshot.mosque(it) }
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
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
            }.onSuccess { raw ->
                if (raw.isNullOrBlank()) message = "The selected file was empty." else viewModel.importMosqueJson(raw)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                message = "The selected file could not be read."
            }
        }
    }

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val controlsBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Add mosque profile", onClick = { onEdit(null) })
            SecondaryButton(
                "Import mosque JSON file",
                onClick = {
                    importLauncher.launchSafely(arrayOf("application/json", "text/plain"))
                        .onFailure { message = "No file picker application is available on this device." }
                }
            )
            SecondaryButton(
                text = "Paste mosque JSON / QR",
                onClick = { showPasteImport = true },
                modifier = Modifier.testTag("mosque_paste_import_button")
            )
            GlassOutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search mosque profiles") },
                placeholder = { Text("Name, address or note") },
                trailingIcon = if (search.isNotEmpty()) {
                    {
                        IconButton(onClick = { search = "" }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.common_clear_search), tint = c.textSecondary)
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
            title = stringResource(R.string.screen_mosques_title),
            subtitle = stringResource(R.string.screen_mosques_subtitle),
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
                            actionLabel = stringResource(R.string.common_clear_search),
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
                            onClone = { viewModel.duplicateMosque(mosque.id) },
                            onExport = { shareTargetId = mosque.id },
                            onDelete = { deleteTargetId = mosque.id },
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
                                actionLabel = stringResource(R.string.common_clear_search),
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
                                onClone = { viewModel.duplicateMosque(mosque.id) },
                                onExport = { shareTargetId = mosque.id },
                                onDelete = { deleteTargetId = mosque.id },
                                onToggleEnabled = { enabled -> viewModel.saveMosque(mosque.copy(isEnabled = enabled)) },
                                onToggleArchived = { archived -> viewModel.saveMosque(mosque.copy(isArchived = archived)) }
                            )
                        }
                    }
                }
            }
        }
    }

    shareTarget?.let { mosque ->
        MosqueQrShareDialog(
            mosqueId = mosque.id,
            mosqueName = mosque.name,
            viewModel = viewModel,
            onDismiss = { shareTargetId = null }
        )
    }

    if (showPasteImport) {
        MosqueJsonPasteImportDialog(
            onDismiss = { showPasteImport = false },
            onImportJson = { raw -> viewModel.importMosqueJson(raw) }
        )
    }

    deleteTarget?.let { mosque ->
        GlassAlertDialog(
            onDismissRequest = { deleteTargetId = null },
            title = { Text("Delete ${mosque.name}?", color = c.textPrimary) },
            text = { Text("Its timetables and overrides are deleted. Saved places are unlinked, and prayer history is kept.", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMosque(mosque.id)
                    deleteTargetId = null
                }) { Text(stringResource(R.string.common_delete), color = c.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTargetId = null }) { Text(stringResource(R.string.common_cancel), color = c.textSecondary) } }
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
    onClone: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleArchived: (Boolean) -> Unit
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
            LabeledValue("Timetables", scheduleSummary)
            LabeledValue("Linked places", "$linkedPlacesCount")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onEdit, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Timetable", color = c.accentInk) }
                TextButton(onClick = onUse, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Use", color = c.accentInk) }
                TextButton(
                    onClick = onClone,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mosque_clone_${mosque.id}")
                ) { Text(stringResource(R.string.mosque_action_clone), color = c.accentInk) }
                TextButton(onClick = onExport, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Export", color = c.accentInk) }
                TextButton(onClick = onDelete, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.common_delete), color = c.error) }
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

