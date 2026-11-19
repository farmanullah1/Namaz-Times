package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SimpleProgressBar
import com.example.domain.model.AdhkarCategory
import com.example.domain.model.AdhkarItem
import com.example.domain.model.DevotionalCatalog
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate

@Composable
fun AdhkarScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val todayKey = (state.today?.today ?: LocalDate.now()).toString()
    val countsForDay = remember(state.settings.adhkarProgressDate, state.settings.adhkarCounts, todayKey) {
        if (state.settings.adhkarProgressDate == todayKey) state.settings.adhkarCounts else emptyMap()
    }
    var selectedCategory by remember { mutableStateOf(AdhkarCategory.SABAH) }
    val itemsInTab = remember(selectedCategory) {
        DevotionalCatalog.adhkarItems.filter { it.category == selectedCategory }
    }
    val completedInTab = itemsInTab.count { (countsForDay[it.id] ?: 0) >= it.targetCount }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Daily Adhkar · الأذكار",
            subtitle = "Morning, evening & after-prayer remembrances",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { viewModel.resetAdhkarDay(todayKey) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("adhkar_reset_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reset today's Adhkar", tint = c.textSecondary)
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
                    AdhkarCategory.entries.map { category ->
                        GlassTabItem(
                            value = category,
                            label = category.title,
                            subLabel = category.arabicTitle,
                            testTag = "adhkar_tab_${category.key}"
                        )
                    }
                }
                GlassSegmentedTabs(
                    items = tabItems,
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it }
                )
            }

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
                                    "${selectedCategory.title} progress",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    selectedCategory.hint,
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
        }
    }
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
