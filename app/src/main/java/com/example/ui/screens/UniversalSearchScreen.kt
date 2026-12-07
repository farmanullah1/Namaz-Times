package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.domain.model.SearchTarget
import com.example.domain.model.UniversalSearchCategory
import com.example.domain.model.UniversalSearchEngine
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.util.Locale

@Composable
fun UniversalSearchScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenTabRoute: (String) -> Unit,
    onOpenDetailRoute: (String) -> Unit,
    onEditMosque: (String) -> Unit
) {
    val c = LocalAppColors.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(UniversalSearchCategory.ALL) }

    val bookmarkedSurahs = remember(state.settings.bookmarkedRukuKeys) {
        state.settings.bookmarkedRukuKeys.mapNotNull { it.substringBefore(':').toIntOrNull() }.toSet()
    }

    val results = remember(
        query,
        category,
        state.snapshot.mosques,
        state.snapshot.places,
        bookmarkedSurahs
    ) {
        UniversalSearchEngine.search(
            query = query,
            category = category,
            mosques = state.snapshot.mosques,
            places = state.snapshot.places,
            bookmarkedSurahs = bookmarkedSurahs
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.universal_search_title),
            subtitle = stringResource(R.string.universal_search_subtitle),
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("universal_search_list"),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.universal_search_clear),
                                        tint = c.textSecondary
                                    )
                                }
                            }
                        } else null,
                        label = { Text(stringResource(R.string.universal_search_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("universal_search_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UniversalSearchCategory.entries.forEach { cat ->
                            GlassFilterChip(
                                label = cat.label,
                                selected = category == cat,
                                onClick = { category = cat },
                                modifier = Modifier.testTag("search_cat_${cat.name.lowercase(Locale.ROOT)}")
                            )
                        }
                    }
                }
            }

            if (results.isEmpty()) {
                item {
                    FrostedCard {
                        EmptyState(
                            icon = Icons.Outlined.Search,
                            message = stringResource(R.string.universal_search_empty),
                            actionLabel = stringResource(R.string.universal_search_clear),
                            onAction = {
                                query = ""
                                category = UniversalSearchCategory.ALL
                            }
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "${results.size} offline results",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .semantics { heading() }
                    )
                }
                items(results, key = { it.id }) { item ->
                    GlassCard(
                        onClick = {
                            when (val target = item.target) {
                                is SearchTarget.Tab -> onOpenTabRoute(target.route)
                                is SearchTarget.Detail -> onOpenDetailRoute(target.route)
                                is SearchTarget.EditMosque -> onEditMosque(target.mosqueId)
                                is SearchTarget.ApplyCityMethod -> {
                                    viewModel.applySuggestedCalculationPreset(
                                        preset = target.suggestion.preset,
                                        asr = target.suggestion.asr
                                    )
                                    viewModel.reportInfo(
                                        "Applied ${target.suggestion.preset.title} for ${target.city.displayLabel}."
                                    )
                                }
                            }
                        },
                        contentPadding = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_result_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            Pill(
                                text = item.badge,
                                color = c.accentInk,
                                background = c.accentSoft
                            )
                        }
                    }
                }
            }
        }
    }
}
