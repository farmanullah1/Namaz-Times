package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.data.cloud.CloudAuthState
import com.example.core.design.FrostedCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.NavigationRow
import com.example.core.design.SectionTitle
import com.example.core.design.TabHeader
import com.example.core.design.ThemeMode
import com.example.navigation.DetailRoutes
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

private enum class MoreCategory(val label: String) {
    ALL("All"),
    WORSHIP("Worship"),
    REMINDERS("Reminders"),
    DISPLAY("Display")
}

private data class PinnedShortcutMeta(
    val route: String,
    val label: String
)

private val moreShortcutCatalog = listOf(
    PinnedShortcutMeta(DetailRoutes.ADHKAR, "Daily Adhkar"),
    PinnedShortcutMeta(DetailRoutes.NAMES_99, "99 Names"),
    PinnedShortcutMeta(DetailRoutes.TASBIH, "Tasbih"),
    PinnedShortcutMeta(DetailRoutes.ZAKAT, "Zakat & Fidyah"),
    PinnedShortcutMeta(DetailRoutes.HISTORY, "Prayer History"),
    PinnedShortcutMeta(DetailRoutes.HIJRI, "Hijri Calendar"),
    PinnedShortcutMeta(DetailRoutes.CALCULATION, "Calculation"),
    PinnedShortcutMeta(DetailRoutes.MOSQUE_LIST, "Mosques"),
    PinnedShortcutMeta(DetailRoutes.NOTIFICATION, "Notifications"),
    PinnedShortcutMeta(DetailRoutes.LOCATION, "Location"),
    PinnedShortcutMeta(DetailRoutes.RELIABILITY, "Reliability"),
    PinnedShortcutMeta(DetailRoutes.APPEARANCE, "Appearance"),
    PinnedShortcutMeta(DetailRoutes.BACKUP, "Backup")
)

@Composable
fun MoreScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onNavigateRoute: (String) -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MoreCategory.ALL) }
    val needle = searchQuery.trim()
    fun matches(vararg texts: String): Boolean =
        needle.isEmpty() || texts.any { it.contains(needle, ignoreCase = true) }

    val pinnedRoutes = state.settings.pinnedMoreRoutes
    val activePinnedShortcuts = remember(pinnedRoutes) {
        moreShortcutCatalog.filter { it.route in pinnedRoutes }
    }

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val showPrayerGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.WORSHIP) && matches(
        "Prayer history", "Qada", "Calculation", "Method", "Asr", "Hijri calendar",
        "Mosque profiles", "Tasbih", "Dhikr", "Adhkar", "99 Names", "Asma ul-Husna", "Fasting",
        "Zakat", "Fidyah", "Charity", "Nisab"
    )
    val showRemindersGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.REMINDERS) && matches(
        "Notifications", "Adhan", "Iqamah", "Audio", "Location", "Automation", "Geofence", "Reliability", "Diagnostics"
    )
    val showAppGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.DISPLAY) && matches(
        "Appearance", "Theme", "Dark", "Light", "OLED", "Solar", "Scheduled", "24h", "Warm", "Celestial",
        "Text", "Motion", "Haptics", "Backup", "Restore", "Widgets", "Privacy", "About"
    )
    val showWidgetsGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.DISPLAY) && matches(
        "Home screen widgets", "Widgets"
    )
    val anyVisible = showPrayerGroup || showRemindersGroup || showAppGroup || showWidgetsGroup

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    val searchAndFiltersCard: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassOutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = c.textSecondary)
                        }
                    }
                } else null,
                label = { Text("Search settings & tools") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("more_search_field")
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoreCategory.entries.forEach { cat ->
                    GlassFilterChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
        }
    }

    val pinnedShortcutsCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pinned shortcuts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                if (activePinnedShortcuts.isEmpty()) {
                    Text(
                        text = "Tap the bookmark icon beside any tool below to pin quick shortcuts here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activePinnedShortcuts.forEach { item ->
                            GlassChip(
                                label = item.label,
                                icon = Icons.Filled.Bookmark,
                                selected = true,
                                onClick = { onNavigateRoute(item.route) }
                            )
                        }
                    }
                }
            }
        }
    }

    val prayerGroupCard: @Composable () -> Unit = {
        FrostedCard {
            Column {
                SectionTitle("Prayer & tools", modifier = Modifier.padding(top = 0.dp))
                if (matches("Adhkar", "Sabah", "Masa", "Remembrance", "Dua")) {
                    PinnableMoreRow(
                        title = "Daily Adhkar · الأذكار",
                        subtitle = "Morning, evening & post-prayer remembrances with tap counter",
                        pinned = DetailRoutes.ADHKAR in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.ADHKAR) },
                        onClick = { onNavigateRoute(DetailRoutes.ADHKAR) }
                    )
                }
                if (matches("99 Names", "Asma", "Allah", "Flashcards", "Study")) {
                    PinnableMoreRow(
                        title = "99 Names of Allah · أسماء الله الحسنى",
                        subtitle = "Study flashcards, Arabic script & meanings",
                        trailing = "${state.settings.studiedAsmaNumbers.size}/99",
                        pinned = DetailRoutes.NAMES_99 in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.NAMES_99) },
                        onClick = { onNavigateRoute(DetailRoutes.NAMES_99) }
                    )
                }
                if (matches("Tasbih", "Dhikr", "Counter", "Preset")) {
                    PinnableMoreRow(
                        title = "Digital Tasbih · تسبيح",
                        subtitle = "Custom dhikr presets, haptics & round goals",
                        trailing = "${state.settings.tasbihCount}",
                        pinned = DetailRoutes.TASBIH in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.TASBIH) },
                        onClick = { onNavigateRoute(DetailRoutes.TASBIH) }
                    )
                }
                if (matches("Zakat", "Fidyah", "Charity", "Nisab")) {
                    PinnableMoreRow(
                        title = "Zakat & Fidyah · الزكاة والفدية",
                        subtitle = "Private offline 2.5% Nisab & missed-fast meal calculator",
                        pinned = DetailRoutes.ZAKAT in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.ZAKAT) },
                        onClick = { onNavigateRoute(DetailRoutes.ZAKAT) }
                    )
                }
                if (matches("Prayer history", "Qada", "Heatmap", "Charts", "Analytics")) {
                    PinnableMoreRow(
                        title = "Prayer history, charts & Qada",
                        subtitle = "Weekly/monthly consistency charts, heatmap & Qada log",
                        trailing = "${state.recentHistory.size}",
                        pinned = DetailRoutes.HISTORY in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.HISTORY) },
                        onClick = { onNavigateRoute(DetailRoutes.HISTORY) }
                    )
                }
                if (matches("Hijri calendar", "Umm al-Qura", "Sunset", "Monthly")) {
                    PinnableMoreRow(
                        title = "Hijri monthly calendar",
                        subtitle = "Full Hijri-Gregorian month view with ±2 day adjustment",
                        pinned = DetailRoutes.HIJRI in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.HIJRI) },
                        onClick = { onNavigateRoute(DetailRoutes.HIJRI) }
                    )
                }
                if (matches("Calculation", "Method", "Asr", "Angles")) {
                    PinnableMoreRow(
                        title = "Calculation & Fiqh",
                        subtitle = "Ahl al-Hadith Mithl-1, twilight angles & adjustments",
                        trailing = state.settings.calculation.preset.title,
                        pinned = DetailRoutes.CALCULATION in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.CALCULATION) },
                        onClick = { onNavigateRoute(DetailRoutes.CALCULATION) }
                    )
                }
                if (matches("Mosque profiles", "Timetable", "Jumuah")) {
                    PinnableMoreRow(
                        title = "Mosque profiles",
                        subtitle = "Add or update local mosque Adhan & Iqamah schedules",
                        trailing = "${state.snapshot.mosques.size}",
                        pinned = DetailRoutes.MOSQUE_LIST in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.MOSQUE_LIST) },
                        onClick = { onNavigateRoute(DetailRoutes.MOSQUE_LIST) }
                    )
                }
            }
        }
    }

    val remindersGroupCard: @Composable () -> Unit = {
        FrostedCard {
            Column {
                SectionTitle("Reminders & diagnostics", modifier = Modifier.padding(top = 0.dp))
                if (matches("Notifications", "Adhan", "Iqamah", "Sound", "Silence", "DND")) {
                    PinnableMoreRow(
                        title = "Notifications & Adhan",
                        subtitle = "Reminders, audio preview, prayer silence & exact alarms",
                        trailing = if (state.settings.remindersEnabled) "On" else "Off",
                        pinned = DetailRoutes.NOTIFICATION in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.NOTIFICATION) },
                        onClick = { onNavigateRoute(DetailRoutes.NOTIFICATION) }
                    )
                }
                if (matches("Location", "Automation", "Geofence", "Dwell")) {
                    PinnableMoreRow(
                        title = "Location & automation",
                        subtitle = "Place switching, GPS accuracy and dwell thresholds",
                        trailing = modeLabel(state.settings),
                        pinned = DetailRoutes.LOCATION in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.LOCATION) },
                        onClick = { onNavigateRoute(DetailRoutes.LOCATION) }
                    )
                }
                if (matches("Reminder reliability", "Permissions", "Battery", "Alarms", "Diagnostics")) {
                    PinnableMoreRow(
                        title = "Reliability & diagnostics",
                        subtitle = "Permissions, self-check, error log & alarm status",
                        trailing = if (state.reliabilityIssueCount > 0) "${state.reliabilityIssueCount} issue(s)" else "OK",
                        pinned = DetailRoutes.RELIABILITY in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.RELIABILITY) },
                        onClick = { onNavigateRoute(DetailRoutes.RELIABILITY) }
                    )
                }
            }
        }
    }

    val appGroupCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("App & display", modifier = Modifier.padding(top = 0.dp))
                if (matches("Appearance", "Theme", "Dark", "Light", "OLED", "Solar", "Scheduled", "24h", "Warm", "Celestial", "Text", "Motion", "Animation", "Haptics")) {
                    PinnableMoreRow(
                        title = "Appearance, text & themes",
                        subtitle = "Scheduled dark, OLED, Warm Night, 24h clock, accents & font size",
                        trailing = ThemeMode.fromPref(state.settings.themeMode).label,
                        pinned = DetailRoutes.APPEARANCE in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.APPEARANCE) },
                        onClick = { onNavigateRoute(DetailRoutes.APPEARANCE) }
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            GlassFilterChip(
                                label = mode.label,
                                selected = state.settings.themeMode == mode.prefValue,
                                onClick = { viewModel.setThemeMode(mode.prefValue) }
                            )
                        }
                    }
                }
                if (matches("Backup", "Restore", "Export", "Import", "Cloud", "Sync", "Encrypted")) {
                    PinnableMoreRow(
                        title = "Backup & restore",
                        subtitle = "Encrypted or plain JSON backup & optional Google cloud sync",
                        trailing = if (state.cloudAuthState is CloudAuthState.SignedIn) "Cloud on" else "Local",
                        pinned = DetailRoutes.BACKUP in pinnedRoutes,
                        onTogglePin = { viewModel.togglePinnedMoreRoute(DetailRoutes.BACKUP) },
                        onClick = { onNavigateRoute(DetailRoutes.BACKUP) }
                    )
                }
                if (matches("Privacy", "About", "Sources", "Adhan library")) {
                    NavigationRow(
                        title = "Privacy & About",
                        subtitle = "Local-first storage, prayer sources & credits",
                        onClick = { onNavigateRoute(DetailRoutes.ABOUT) }
                    )
                }
            }
        }
    }

    val widgetsGroupCard: @Composable () -> Unit = {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Home screen widgets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    "Includes six widgets: Next prayer, Full Schedule, Compact, Qibla, Hijri, and Combined. " +
                        "Long-press your home screen, open Widgets, and add Namaz Times.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                com.example.core.design.GlassSwitchRow(
                    title = "Widget: Show Iqamah time",
                    subtitle = "Displays entered mosque Iqamah alongside Adhan on Today & Combined widgets.",
                    checked = state.settings.widgetShowIqamah,
                    onCheckedChange = { showIqamah ->
                        viewModel.setWidgetDisplayOptions(showIqamah, state.settings.widgetShowHijri)
                    },
                    modifier = Modifier.testTag("widget_show_iqamah_toggle")
                )
                com.example.core.design.GlassSwitchRow(
                    title = "Widget: Show Hijri date",
                    subtitle = "Shows current Hijri date below the active mosque on Today & Combined widgets.",
                    checked = state.settings.widgetShowHijri,
                    onCheckedChange = { showHijri ->
                        viewModel.setWidgetDisplayOptions(state.settings.widgetShowIqamah, showHijri)
                    },
                    modifier = Modifier.testTag("widget_show_hijri_toggle")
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
                TabHeader(
                    title = "More",
                    arabicTitle = "المزيد",
                    subtitle = "Settings, history and diagnostics" + (versionName?.let { " · v$it" } ?: "")
                )
            }
            item { searchAndFiltersCard() }
            if (needle.isEmpty() && selectedCategory == MoreCategory.ALL) {
                item { pinnedShortcutsCard() }
            }
            if (!anyVisible) {
                item {
                    FrostedCard {
                        EmptyState(
                            icon = Icons.Outlined.Search,
                            message = "No matching tools or settings found.",
                            actionLabel = "Clear filters",
                            onAction = {
                                searchQuery = ""
                                selectedCategory = MoreCategory.ALL
                            }
                        )
                    }
                }
            }
            if (showPrayerGroup) item { prayerGroupCard() }
            if (showRemindersGroup) item { remindersGroupCard() }
            if (showAppGroup) item { appGroupCard() }
            if (showWidgetsGroup) item { widgetsGroupCard() }
            item {
                InfoBanner(
                    "Your mosque's entered times always take priority. Calculated times are clearly labelled estimates, and empty Iqamah fields always say \"Not entered\"."
                )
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
                TabHeader(
                    title = "More",
                    arabicTitle = "المزيد",
                    subtitle = "Settings, history and diagnostics" + (versionName?.let { " · v$it" } ?: "")
                )
                searchAndFiltersCard()
                if (needle.isEmpty() && selectedCategory == MoreCategory.ALL) {
                    pinnedShortcutsCard()
                }
                InfoBanner(
                    "Your mosque's entered times always take priority. Calculated times are clearly labelled estimates, and empty Iqamah fields always say \"Not entered\"."
                )
            }
            LazyColumn(
                modifier = Modifier
                    .weight(0.60f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                if (!anyVisible) {
                    item {
                        FrostedCard {
                            EmptyState(
                                icon = Icons.Outlined.Search,
                                message = "No matching tools or settings found.",
                                actionLabel = "Clear filters",
                                onAction = {
                                    searchQuery = ""
                                    selectedCategory = MoreCategory.ALL
                                }
                            )
                        }
                    }
                }
                if (showPrayerGroup) item { prayerGroupCard() }
                if (showRemindersGroup) item { remindersGroupCard() }
                if (showAppGroup) item { appGroupCard() }
                if (showWidgetsGroup) item { widgetsGroupCard() }
            }
        }
    }
}

@Composable
private fun PinnableMoreRow(
    title: String,
    subtitle: String,
    pinned: Boolean,
    onTogglePin: () -> Unit,
    onClick: () -> Unit,
    trailing: String? = null
) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePin,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (pinned) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (pinned) "Unpin $title" else "Pin $title",
                tint = if (pinned) c.accent else c.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        NavigationRow(
            title = title,
            subtitle = subtitle,
            trailing = trailing,
            onClick = onClick
        )
    }
}
