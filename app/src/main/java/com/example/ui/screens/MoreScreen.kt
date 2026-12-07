package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
import com.example.core.design.InfoBanner
import com.example.core.design.TabHeader
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

@Composable
fun MoreScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onNavigateRoute: (String) -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(MoreCategory.ALL) }
    val needle = searchQuery.trim()
    fun matches(texts: Array<out String>): Boolean =
        needle.isEmpty() || texts.any { it.contains(needle, ignoreCase = true) }

    val pinnedRoutes = state.settings.pinnedMoreRoutes
    val activePinnedShortcuts = remember(pinnedRoutes) {
        moreShortcutCatalog.filter { it.route in pinnedRoutes }
    }

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val showPrayerGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.WORSHIP) && matches(
        arrayOf(
            "Prayer history", "Qada", "Calculation", "Method", "Asr", "Hijri calendar",
            "Mosque profiles", "Tasbih", "Dhikr", "Adhkar", "99 Names", "Asma ul-Husna", "Fasting",
            "Ramadan", "Suhoor", "Iftar", "Taraweeh", "Routines", "Checklist",
            "Zakat", "Fidyah", "Charity", "Nisab"
        )
    )
    val showRemindersGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.REMINDERS) && matches(
        arrayOf("Notifications", "Adhan", "Iqamah", "Audio", "Location", "Automation", "Geofence", "Reliability", "Diagnostics")
    )
    val showAppGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.DISPLAY) && matches(
        arrayOf(
            "Appearance", "Theme", "Dark", "Light", "OLED", "Solar", "Scheduled", "24h", "Warm", "Celestial",
            "Text", "Motion", "Haptics", "Backup", "Restore", "Widgets", "Privacy", "App Lock", "Security",
            "FLAG_SECURE", "Delete data", "Redact", "About", "Sources"
        )
    )
    val showWidgetsGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.DISPLAY) && matches(
        arrayOf("Home screen widgets", "Widgets")
    )
    val anyVisible = showPrayerGroup || showRemindersGroup || showAppGroup || showWidgetsGroup

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    fun LazyListScope.groupCardsList() {
        if (!anyVisible) {
            item {
                FrostedCard {
                    EmptyState(
                        icon = Icons.Outlined.Search,
                        message = stringResource(R.string.more_empty_search),
                        actionLabel = stringResource(R.string.common_clear_filters),
                        onAction = {
                            searchQuery = ""
                            selectedCategory = MoreCategory.ALL
                        }
                    )
                }
            }
        }
        if (showPrayerGroup) {
            item {
                MorePrayerGroupCard(
                    state = state,
                    pinnedRoutes = pinnedRoutes,
                    matches = ::matches,
                    onTogglePin = { viewModel.togglePinnedMoreRoute(it) },
                    onNavigateRoute = onNavigateRoute
                )
            }
        }
        if (showRemindersGroup) {
            item {
                MoreRemindersGroupCard(
                    state = state,
                    pinnedRoutes = pinnedRoutes,
                    matches = ::matches,
                    onTogglePin = { viewModel.togglePinnedMoreRoute(it) },
                    onNavigateRoute = onNavigateRoute
                )
            }
        }
        if (showAppGroup) {
            item {
                MoreAppDisplayGroupCard(
                    state = state,
                    pinnedRoutes = pinnedRoutes,
                    matches = ::matches,
                    onTogglePin = { viewModel.togglePinnedMoreRoute(it) },
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onNavigateRoute = onNavigateRoute
                )
            }
        }
        if (showWidgetsGroup) {
            item {
                MoreWidgetsGroupCard(
                    showIqamah = state.settings.widgetShowIqamah,
                    showHijri = state.settings.widgetShowHijri,
                    onSetWidgetDisplay = { iqamah, hijri -> viewModel.setWidgetDisplayOptions(iqamah, hijri) }
                )
            }
        }
    }

    if (isCompact) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                top = topStatus + AppLayout.TopHeaderGap,
                bottom = outerBottom + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                val baseSubtitle = stringResource(R.string.tab_more_subtitle)
                TabHeader(
                    title = stringResource(R.string.nav_more),
                    arabicTitle = "المزيد",
                    subtitle = baseSubtitle + (versionName?.let { " · v$it" } ?: ""),
                    trailing = {
                        com.example.core.design.GlassChip(
                            label = stringResource(R.string.more_universal_search),
                            icon = Icons.Outlined.Search,
                            onClick = { onNavigateRoute(com.example.navigation.DetailRoutes.SEARCH) },
                            modifier = Modifier.testTag("more_universal_search_button")
                        )
                    }
                )
            }
            item {
                MoreSearchAndFiltersBar(
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    onSearchChange = { searchQuery = it },
                    onSelectCategory = { selectedCategory = it }
                )
            }
            if (needle.isEmpty() && selectedCategory == MoreCategory.ALL) {
                item {
                    MorePinnedShortcutsCard(
                        activePinnedShortcuts = activePinnedShortcuts,
                        onNavigateRoute = onNavigateRoute
                    )
                }
            }
            groupCardsList()
            item {
                InfoBanner(stringResource(R.string.more_footer_honesty))
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    top = topStatus + AppLayout.TopHeaderGap
                ),
            horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                val baseSubtitle = stringResource(R.string.tab_more_subtitle)
                TabHeader(
                    title = stringResource(R.string.nav_more),
                    arabicTitle = "المزيد",
                    subtitle = baseSubtitle + (versionName?.let { " · v$it" } ?: "")
                )
                MoreSearchAndFiltersBar(
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    onSearchChange = { searchQuery = it },
                    onSelectCategory = { selectedCategory = it }
                )
                if (needle.isEmpty() && selectedCategory == MoreCategory.ALL) {
                    MorePinnedShortcutsCard(
                        activePinnedShortcuts = activePinnedShortcuts,
                        onNavigateRoute = onNavigateRoute
                    )
                }
                InfoBanner(stringResource(R.string.more_footer_honesty))
            }
            LazyColumn(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                groupCardsList()
            }
        }
    }
}
