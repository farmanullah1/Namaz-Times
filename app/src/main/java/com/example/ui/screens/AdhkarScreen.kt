package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SimpleProgressBar
import com.example.domain.model.AdhkarCategory
import com.example.domain.model.DevotionalCatalog
import com.example.domain.model.PersonalDuaEntry
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate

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

    var selectedTab by rememberSaveable { mutableStateOf(AdhkarTab.SABAH) }
    var duaTagFilter by rememberSaveable { mutableStateOf("All") }
    var editingDuaId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingDua = state.settings.personalDuas.firstOrNull { it.id == editingDuaId }
    var showDuaDialog by rememberSaveable { mutableStateOf(false) }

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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    color = if (completedInTab >= itemsInTab.size && itemsInTab.isNotEmpty()) c.success else c.accentInk,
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                Pill("${state.settings.personalDuas.size}", color = c.accentInk, background = c.accentSoft)
                            }
                            PrimaryGlassButton(
                                text = "+ Add Personal Du‘a",
                                onClick = {
                                    editingDuaId = null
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
                                        editingDuaId = null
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
                                editingDuaId = dua.id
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
                editingDuaId = null
            },
            onSave = { entry ->
                viewModel.savePersonalDua(entry)
                showDuaDialog = false
                editingDuaId = null
            }
        )
    }
}
