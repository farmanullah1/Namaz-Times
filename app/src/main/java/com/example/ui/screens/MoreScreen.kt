package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AppLayout
import com.example.core.design.EmptyState
import com.example.core.design.FrostedCard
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

@Composable
fun MoreScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onNavigateRoute: (String) -> Unit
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

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val showPrayerGroup = (selectedCategory == MoreCategory.ALL || selectedCategory == MoreCategory.WORSHIP) && matches(
        "Prayer history", "Qada", "Calculation", "Method", "Asr", "Hijri calendar",
        "Mosque profiles", "Tasbih", "Dhikr", "Adhkar", "99 Names", "Asma ul-Husna", "Fasting"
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

        item {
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

        if (showPrayerGroup) {
            item {
                FrostedCard {
                    Column {
                        SectionTitle("Prayer & tools", modifier = Modifier.padding(top = 0.dp))
                        if (matches("Adhkar", "Sabah", "Masa", "Remembrance", "Dua")) {
                            NavigationRow(
                                title = "Daily Adhkar · الأذكار",
                                subtitle = "Morning, evening & post-prayer remembrances with tap counter",
                                onClick = { onNavigateRoute(DetailRoutes.ADHKAR) }
                            )
                        }
                        if (matches("99 Names", "Asma", "Allah", "Flashcards", "Study")) {
                            NavigationRow(
                                title = "99 Names of Allah · أسماء الله الحسنى",
                                subtitle = "Study flashcards, Arabic script & meanings",
                                onClick = { onNavigateRoute(DetailRoutes.NAMES_99) },
                                trailing = "${state.settings.studiedAsmaNumbers.size}/99"
                            )
                        }
                        if (matches("Tasbih", "Dhikr", "Counter", "Preset")) {
                            NavigationRow(
                                title = "Digital Tasbih · تسبيح",
                                subtitle = "Custom dhikr presets, haptics & round goals",
                                onClick = { onNavigateRoute(DetailRoutes.TASBIH) },
                                trailing = "${state.settings.tasbihCount}"
                            )
                        }
                        if (matches("Prayer history", "Qada", "Heatmap", "Charts", "Analytics")) {
                            NavigationRow(
                                title = "Prayer history, charts & Qada",
                                subtitle = "Weekly/monthly consistency charts, heatmap & Qada log",
                                onClick = { onNavigateRoute(DetailRoutes.HISTORY) },
                                trailing = "${state.recentHistory.size}"
                            )
                        }
                        if (matches("Hijri calendar", "Umm al-Qura", "Sunset", "Monthly")) {
                            NavigationRow(
                                title = "Hijri monthly calendar",
                                subtitle = "Full Hijri-Gregorian month view with ±2 day adjustment",
                                onClick = { onNavigateRoute(DetailRoutes.HIJRI) }
                            )
                        }
                        if (matches("Calculation", "Method", "Asr", "Angles")) {
                            NavigationRow(
                                title = "Calculation & Fiqh",
                                subtitle = "Ahl al-Hadith Mithl-1, twilight angles & adjustments",
                                onClick = { onNavigateRoute(DetailRoutes.CALCULATION) },
                                trailing = state.settings.calculation.preset.title
                            )
                        }
                        if (matches("Mosque profiles", "Timetable", "Jumuah")) {
                            NavigationRow(
                                title = "Mosque profiles",
                                subtitle = "Add or update local mosque Adhan & Iqamah schedules",
                                onClick = { onNavigateRoute(DetailRoutes.MOSQUE_LIST) },
                                trailing = "${state.snapshot.mosques.size}"
                            )
                        }
                    }
                }
            }
        }

        if (showRemindersGroup) {
            item {
                FrostedCard {
                    Column {
                        SectionTitle("Reminders & diagnostics", modifier = Modifier.padding(top = 0.dp))
                        if (matches("Notifications", "Adhan", "Iqamah", "Sound", "Silence", "DND")) {
                            NavigationRow(
                                title = "Notifications & Adhan",
                                subtitle = "Reminders, sound, prayer silence and exact alarms",
                                onClick = { onNavigateRoute(DetailRoutes.NOTIFICATION) },
                                trailing = if (state.settings.remindersEnabled) "On" else "Off"
                            )
                        }
                        if (matches("Location", "Automation", "Geofence", "Dwell")) {
                            NavigationRow(
                                title = "Location & automation",
                                subtitle = "Place switching, GPS accuracy and dwell thresholds",
                                onClick = { onNavigateRoute(DetailRoutes.LOCATION) },
                                trailing = modeLabel(state.settings)
                            )
                        }
                        if (matches("Reminder reliability", "Permissions", "Battery", "Alarms", "Diagnostics")) {
                            NavigationRow(
                                title = "Reliability & diagnostics",
                                subtitle = "Permissions, self-check, error log & alarm status",
                                onClick = { onNavigateRoute(DetailRoutes.RELIABILITY) },
                                trailing = if (state.reliabilityIssueCount > 0) "${state.reliabilityIssueCount} issue(s)" else "OK"
                            )
                        }
                    }
                }
            }
        }

        if (showAppGroup) {
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("App & display", modifier = Modifier.padding(top = 0.dp))
                        if (matches("Appearance", "Theme", "Dark", "Light", "OLED", "Solar", "Scheduled", "24h", "Warm", "Celestial", "Text", "Motion", "Animation", "Haptics")) {
                            NavigationRow(
                                title = "Appearance, text & themes",
                                subtitle = "Scheduled dark, OLED, Warm Night, 24h clock, accents & font size",
                                onClick = { onNavigateRoute(DetailRoutes.APPEARANCE) },
                                trailing = ThemeMode.fromPref(state.settings.themeMode).label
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
                        if (matches("Backup", "Restore", "Export", "Import")) {
                            NavigationRow(
                                title = "Backup & restore",
                                subtitle = "Save or restore an offline JSON copy of your records",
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
        }

        if (showWidgetsGroup) {
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Home screen widgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Includes five widgets: Next prayer, Compact, Qibla, Hijri, and Combined. " +
                                "Long-press your home screen, open Widgets, and add Namaz Times.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }

        item {
            InfoBanner(
                "Your mosque's entered times always take priority. Calculated times are clearly labelled estimates, and empty Iqamah fields always say \"Not entered\"."
            )
        }
    }
}
