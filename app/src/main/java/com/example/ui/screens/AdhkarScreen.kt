package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SimpleProgressBar
import com.example.domain.model.AdhkarCategory
import com.example.domain.model.AdhkarItem
import com.example.domain.model.DevotionalCatalog
import com.example.domain.model.PersonalDuaEntry
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate
import java.util.UUID

private enum class AdhkarTab(
    val title: String,
    val arabicTitle: String,
    val key: String,
    val category: AdhkarCategory?
) {
    SABAH("Morning", "الصباح", "sabah", AdhkarCategory.SABAH),
    MASA("Evening", "المساء", "masa", AdhkarCategory.MASA),
    AFTER_SALAH("Salah", "الصلاة", "after_salah", AdhkarCategory.AFTER_SALAH),
    MY_DUAS("My Du‘as", "أدعيتي", "my_duas", null)
}

private val PERSONAL_DUA_TAGS = listOf("Personal", "Family", "Travel", "Seeking")

@Composable
fun AdhkarScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val todayKey = (state.today?.today ?: LocalDate.now()).toString()
    val countsForDay = remember(state.settings.adhkarProgressDate, state.settings.adhkarCounts, todayKey) {
        if (state.settings.adhkarProgressDate == todayKey) state.settings.adhkarCounts else emptyMap()
    }

    var selectedTab by remember { mutableStateOf(AdhkarTab.SABAH) }
    var duaTagFilter by remember { mutableStateOf("All") }
    var editingDua by remember { mutableStateOf<PersonalDuaEntry?>(null) }
    var showDuaDialog by remember { mutableStateOf(false) }

    val activeCategory = selectedTab.category
    val itemsInTab = remember(activeCategory) {
        if (activeCategory == null) emptyList()
        else DevotionalCatalog.adhkarItems.filter { it.category == activeCategory }
    }
    val completedInTab = itemsInTab.count { (countsForDay[it.id] ?: 0) >= it.targetCount }

    val filteredDuas = remember(state.settings.personalDuas, duaTagFilter) {
        val sorted = state.settings.personalDuas.sortedWith(
            compareByDescending<PersonalDuaEntry> { it.isFavorite }.thenByDescending { it.updatedAtMillis }
        )
        when (duaTagFilter) {
            "All" -> sorted
            "Favorites" -> sorted.filter { it.isFavorite }
            else -> sorted.filter { it.tag.equals(duaTagFilter, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Daily Adhkar · الأذكار",
            subtitle = "Morning, evening, after-prayer & personal du‘as",
            onBack = onBack,
            trailing = {
                if (selectedTab != AdhkarTab.MY_DUAS) {
                    IconButton(
                        onClick = { viewModel.resetAdhkarDay(todayKey) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("adhkar_reset_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Reset today's Adhkar", tint = c.textSecondary)
                    }
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                val tabItems = remember {
                    AdhkarTab.entries.map { tab ->
                        GlassTabItem(
                            value = tab,
                            label = tab.title,
                            subLabel = tab.arabicTitle,
                            testTag = "adhkar_tab_${tab.key}"
                        )
                    }
                }
                GlassSegmentedTabs(
                    items = tabItems,
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            if (activeCategory != null) {
                item {
                    FrostedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${activeCategory.title} progress",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        activeCategory.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Pill(
                                    text = "$completedInTab / ${itemsInTab.size}",
                                    color = if (completedInTab >= itemsInTab.size && itemsInTab.isNotEmpty()) c.success else c.accent,
                                    background = if (completedInTab >= itemsInTab.size && itemsInTab.isNotEmpty()) {
                                        c.success.copy(alpha = 0.16f)
                                    } else {
                                        c.accentSoft
                                    }
                                )
                            }
                            val progressFraction = if (itemsInTab.isEmpty()) 0f else completedInTab.toFloat() / itemsInTab.size.toFloat()
                            SimpleProgressBar(progress = progressFraction)
                        }
                    }
                }

                items(itemsInTab, key = { it.id }) { item ->
                    val count = countsForDay[item.id] ?: 0
                    AdhkarCard(
                        item = item,
                        currentCount = count,
                        onTap = {
                            if (state.settings.hapticsEnabled) {
                                val finishing = count + 1 >= item.targetCount
                                haptic.performHapticFeedback(
                                    if (finishing) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                            }
                            viewModel.incrementAdhkar(todayKey, item.id, item.targetCount)
                        }
                    )
                }

                item {
                    InfoBanner("Tap any Adhkar card each time you recite it. Counters reset automatically on the next day.")
                }
            } else {
                item {
                    FrostedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Personal Du‘a Journal",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        "Private, offline remembrances included in your local backups.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Pill("${state.settings.personalDuas.size}", color = c.accent, background = c.accentSoft)
                            }
                            PrimaryGlassButton(
                                text = "+ Add Personal Du‘a",
                                onClick = {
                                    editingDua = null
                                    showDuaDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_personal_dua_button")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (listOf("All", "Favorites") + PERSONAL_DUA_TAGS).forEach { tag ->
                                    GlassFilterChip(
                                        label = tag,
                                        selected = duaTagFilter == tag,
                                        onClick = { duaTagFilter = tag }
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredDuas.isEmpty()) {
                    item {
                        FrostedCard {
                            EmptyState(
                                title = if (state.settings.personalDuas.isEmpty()) "No personal du‘as yet" else "No matching du‘as",
                                body = if (state.settings.personalDuas.isEmpty()) {
                                    "Save your own heartfelt prayers for family, travel, or personal needs."
                                } else {
                                    "No entries match the \"$duaTagFilter\" filter."
                                },
                                actionLabel = if (state.settings.personalDuas.isEmpty()) "Add your first du‘a" else "Show all",
                                onAction = {
                                    if (state.settings.personalDuas.isEmpty()) {
                                        editingDua = null
                                        showDuaDialog = true
                                    } else {
                                        duaTagFilter = "All"
                                    }
                                }
                            )
                        }
                    }
                } else {
                    items(filteredDuas, key = { it.id }) { dua ->
                        PersonalDuaCard(
                            entry = dua,
                            onToggleFavorite = { viewModel.togglePersonalDuaFavorite(dua.id) },
                            onCopy = {
                                val text = buildString {
                                    appendLine(dua.title)
                                    if (dua.arabic.isNotBlank()) appendLine(dua.arabic)
                                    if (dua.notes.isNotBlank()) append(dua.notes)
                                }.trim()
                                clipboard.setText(AnnotatedString(text))
                                viewModel.reportInfo("Copied du‘a to clipboard")
                            },
                            onEdit = {
                                editingDua = dua
                                showDuaDialog = true
                            },
                            onDelete = { viewModel.deletePersonalDua(dua.id) }
                        )
                    }
                }
            }
        }
    }

    if (showDuaDialog) {
        PersonalDuaEditorDialog(
            initial = editingDua,
            onDismiss = {
                showDuaDialog = false
                editingDua = null
            },
            onSave = { entry ->
                viewModel.savePersonalDua(entry)
                showDuaDialog = false
                editingDua = null
            }
        )
    }
}

@Composable
private fun PersonalDuaCard(
    entry: PersonalDuaEntry,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = LocalAppColors.current
    GlassCard(
        strong = entry.isFavorite,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_dua_card_${entry.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Pill(entry.tag, color = c.accent, background = c.accentSoft)
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (entry.isFavorite) "Remove favorite" else "Mark favorite",
                        tint = if (entry.isFavorite) c.accent else c.textSecondary
                    )
                }
            }

            if (entry.arabic.isNotBlank()) {
                Text(
                    text = entry.arabic,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        lineHeight = 36.sp
                    ),
                    color = c.textPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(onClick = onCopy) { Text("Copy", color = c.accent) }
                TextButton(onClick = onEdit) { Text("Edit", color = c.accent) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text("Delete", color = c.error) }
            }
        }
    }
}

@Composable
private fun PersonalDuaEditorDialog(
    initial: PersonalDuaEntry?,
    onDismiss: () -> Unit,
    onSave: (PersonalDuaEntry) -> Unit
) {
    val c = LocalAppColors.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var arabic by remember { mutableStateOf(initial?.arabic ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var tag by remember { mutableStateOf(initial?.tag ?: "Personal") }
    var error by remember { mutableStateOf<String?>(null) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "Add Personal Du‘a" else "Edit Personal Du‘a",
                color = c.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassOutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Title") },
                    placeholder = { Text("Guidance, health, parents…") },
                    isError = error != null && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_dua_title_input")
                )
                GlassOutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text("Arabic text (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_dua_arabic_input")
                )
                GlassOutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Meaning or personal notes (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_dua_notes_input")
                )
                Text("Tag", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PERSONAL_DUA_TAGS.forEach { option ->
                        GlassFilterChip(
                            label = option,
                            selected = tag == option,
                            onClick = { tag = option }
                        )
                    }
                }
                error?.let { msg ->
                    ErrorBanner(
                        title = "Title required",
                        message = msg,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        error = "Enter a short title for this du‘a."
                        return@TextButton
                    }
                    onSave(
                        PersonalDuaEntry(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            title = cleanTitle,
                            arabic = arabic.trim(),
                            notes = notes.trim(),
                            tag = tag,
                            isFavorite = initial?.isFavorite ?: false,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.testTag("personal_dua_save_button")
            ) {
                Text("Save", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.textSecondary)
            }
        }
    )
}

@Composable
private fun AdhkarCard(
    item: AdhkarItem,
    currentCount: Int,
    onTap: () -> Unit
) {
    val c = LocalAppColors.current
    val done = currentCount >= item.targetCount
    GlassCard(
        strong = !done,
        onClick = onTap,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adhkar_card_${item.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.titleEnglish,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (done) c.success else c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Completed",
                            tint = c.success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Pill(
                        text = "$currentCount / ${item.targetCount}",
                        color = if (done) c.success else c.accent,
                        background = if (done) c.success.copy(alpha = 0.16f) else c.accentSoft
                    )
                }
            }

            Text(
                text = item.arabic,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = AmiriFontFamily,
                    lineHeight = 36.sp
                ),
                color = c.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = item.transliteration,
                style = MaterialTheme.typography.bodySmall,
                color = c.accent
            )

            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = c.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(if (done) c.success.copy(alpha = 0.14f) else c.glassSurfaceStrong)
                        .clickable(role = Role.Button, onClick = onTap)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (done) "Done · Tap to reset" else "+1 Tap",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (done) c.success else c.textPrimary
                    )
                }
            }
        }
    }
}
