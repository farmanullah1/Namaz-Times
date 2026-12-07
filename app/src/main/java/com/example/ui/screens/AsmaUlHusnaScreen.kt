package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SimpleProgressBar
import com.example.domain.model.AsmaUlHusnaCatalog
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

@Composable
fun AsmaUlHusnaScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val studied = state.settings.studiedAsmaNumbers
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf("all") } // "all", "unstudied", "studied"

    val allNames = AsmaUlHusnaCatalog.all
    val currentCard = allNames[currentIndex.coerceIn(0, allNames.lastIndex)]
    val isCurrentStudied = studied.contains(currentCard.number)

    val filteredList = remember(searchQuery, filterMode, studied) {
        val needle = searchQuery.trim()
        allNames.filter { item ->
            val modeOk = when (filterMode) {
                "unstudied" -> !studied.contains(item.number)
                "studied" -> studied.contains(item.number)
                else -> true
            }
            val textOk = needle.isEmpty() ||
                item.transliteration.contains(needle, ignoreCase = true) ||
                item.meaning.contains(needle, ignoreCase = true) ||
                item.arabic.contains(needle) ||
                item.number.toString() == needle
            modeOk && textOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "99 Names · أسماء الله الحسنى",
            subtitle = "Study flashcards, reflection notes & meanings",
            onBack = onBack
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
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Study progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Pill(
                                text = "${studied.size} / 99 learned",
                                color = if (studied.size >= 99) c.success else c.accentInk,
                                background = if (studied.size >= 99) c.success.copy(alpha = 0.16f) else c.accentSoft
                            )
                        }
                        SimpleProgressBar(progress = (studied.size / 99f).coerceIn(0f, 1f))
                    }
                }
            }

            item {
                GlassCard(
                    strong = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asma_flashcard")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                Pill(
                                    text = "#${currentCard.number} of 99",
                                    color = c.accentInk,
                                    background = c.accentSoft
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isCurrentStudied) c.success.copy(alpha = 0.16f) else c.glassSurfaceStrong,
                                border = BorderStroke(1.dp, if (isCurrentStudied) c.success else c.glassBorder),
                                onClick = { viewModel.toggleStudiedAsma(currentCard.number) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("asma_mark_studied_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentStudied) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isCurrentStudied) c.success else c.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isCurrentStudied) "Learned" else "Mark learned",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrentStudied) c.success else c.textPrimary
                                    )
                                }
                            }
                        }

                        Text(
                            text = currentCard.arabic,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 44.sp
                            ),
                            color = c.accentInk,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = currentCard.transliteration,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = currentCard.meaning,
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = currentCard.reflection,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryGlassButton(
                                text = "Previous",
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                onClick = {
                                    currentIndex = if (currentIndex <= 0) allNames.lastIndex else currentIndex - 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("asma_prev_button")
                            )
                            PrimaryGlassButton(
                                text = "Next",
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                onClick = {
                                    currentIndex = (currentIndex + 1) % allNames.size
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("asma_next_button")
                            )
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassOutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Clear, contentDescription = "Clear search", tint = c.textSecondary)
                                    }
                                }
                            } else null,
                            label = { Text("Search all 99 Names") },
                            placeholder = { Text("Name, meaning or number (1-99)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("all" to "All (99)", "unstudied" to "To learn", "studied" to "Learned").forEach { (key, label) ->
                                GlassFilterChip(
                                    label = label,
                                    selected = filterMode == key,
                                    onClick = { filterMode = key }
                                )
                            }
                        }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item {
                    FrostedCard {
                        EmptyState(
                            icon = Icons.Outlined.Search,
                            message = "No names matched \"$searchQuery\" with the selected filter.",
                            actionLabel = "Clear filters",
                            onAction = {
                                searchQuery = ""
                                filterMode = "all"
                            }
                        )
                    }
                }
            } else {
                items(filteredList, key = { it.number }) { item ->
                val itemStudied = studied.contains(item.number)
                val isSelected = item.number == currentCard.number
                FrostedCard(
                    onClick = { currentIndex = item.number - 1 }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.number}.",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) c.accentInk else c.textSecondary,
                                modifier = Modifier.width(34.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.transliteration,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) c.accentInk else c.textPrimary
                                )
                                Text(
                                    text = item.meaning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                        Text(
                            text = item.arabic,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = c.accentInk
                        )
                        Icon(
                            imageVector = if (itemStudied) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (itemStudied) "Learned" else "Not yet learned",
                            tint = if (itemStudied) c.success else c.textSecondary.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                }
            }
        }
    }
}
