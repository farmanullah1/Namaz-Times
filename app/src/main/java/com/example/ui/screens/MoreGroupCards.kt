package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.FrostedCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSwitchRow
import com.example.core.design.LocalAppColors
import com.example.core.design.NavigationRow
import com.example.core.design.SectionTitle
import com.example.core.design.ThemeMode
import com.example.data.cloud.CloudAuthState
import com.example.navigation.DetailRoutes
import com.example.ui.AppUiState

internal enum class MoreCategory(val label: String) {
    ALL("All"),
    WORSHIP("Worship"),
    REMINDERS("Reminders"),
    DISPLAY("Display")
}

internal data class PinnedShortcutMeta(
    val route: String,
    val label: String
)

internal val moreShortcutCatalog = listOf(
    PinnedShortcutMeta(DetailRoutes.ADHKAR, "Daily Adhkar"),
    PinnedShortcutMeta(DetailRoutes.ROUTINES, "Routines"),
    PinnedShortcutMeta(DetailRoutes.RAMADAN, "Ramadan"),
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
    PinnedShortcutMeta(DetailRoutes.BACKUP, "Backup"),
    PinnedShortcutMeta(DetailRoutes.PRIVACY, "Privacy & Lock")
)

@Composable
internal fun MoreSearchAndFiltersBar(
    searchQuery: String,
    selectedCategory: MoreCategory,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (MoreCategory) -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassOutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.common_clear_search), tint = c.textSecondary)
                    }
                }
            } else null,
            label = { Text(stringResource(R.string.more_search_label)) },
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
                    onClick = { onSelectCategory(cat) }
                )
            }
        }
    }
}

@Composable
internal fun MorePinnedShortcutsCard(
    activePinnedShortcuts: List<PinnedShortcutMeta>,
    onNavigateRoute: (String) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.more_pinned_shortcuts),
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

@Composable
internal fun MorePrayerGroupCard(
    state: AppUiState,
    pinnedRoutes: Set<String>,
    matches: (Array<out String>) -> Boolean,
    onTogglePin: (String) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    FrostedCard {
        Column {
            SectionTitle(stringResource(R.string.more_group_prayer_tools), modifier = Modifier.padding(top = 0.dp))
            if (matches(arrayOf("Adhkar", "Sabah", "Masa", "Remembrance", "Dua"))) {
                PinnableMoreRow(
                    title = "Daily Adhkar · الأذكار",
                    subtitle = "Morning, evening & post-prayer remembrances with tap counter",
                    pinned = DetailRoutes.ADHKAR in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.ADHKAR) },
                    onClick = { onNavigateRoute(DetailRoutes.ADHKAR) }
                )
            }
            if (matches(arrayOf("99 Names", "Asma", "Allah", "Flashcards", "Study"))) {
                PinnableMoreRow(
                    title = "99 Names of Allah · أسماء الله الحسنى",
                    subtitle = "Study flashcards, Arabic script & meanings",
                    trailing = "${state.settings.studiedAsmaNumbers.size}/99",
                    pinned = DetailRoutes.NAMES_99 in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.NAMES_99) },
                    onClick = { onNavigateRoute(DetailRoutes.NAMES_99) }
                )
            }
            if (matches(arrayOf("Tasbih", "Dhikr", "Counter", "Preset"))) {
                PinnableMoreRow(
                    title = "Digital Tasbih · تسبيح",
                    subtitle = "Custom dhikr presets, haptics & round goals",
                    trailing = "${state.settings.tasbihCount}",
                    pinned = DetailRoutes.TASBIH in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.TASBIH) },
                    onClick = { onNavigateRoute(DetailRoutes.TASBIH) }
                )
            }
            if (matches(arrayOf("Ramadan", "Suhoor", "Iftar", "Taraweeh", "Fasting", "Qadr"))) {
                PinnableMoreRow(
                    title = "Ramadan Companion · رمضان",
                    subtitle = "Suhoor & Iftar countdowns, Taraweeh & Last 10 Nights log",
                    trailing = if (state.settings.fastingDates.isNotEmpty()) "${state.settings.fastingDates.size} fasts" else null,
                    pinned = DetailRoutes.RAMADAN in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.RAMADAN) },
                    onClick = { onNavigateRoute(DetailRoutes.RAMADAN) }
                )
            }
            if (matches(arrayOf("Routines", "Checklist", "Morning", "Evening", "After Salah", "Wird"))) {
                PinnableMoreRow(
                    title = "Devotional Routines · الأوراد",
                    subtitle = "Custom daily checklists stored privately on device",
                    trailing = if (state.settings.devotionalRoutines.isNotEmpty()) "${state.settings.devotionalRoutines.size}" else null,
                    pinned = DetailRoutes.ROUTINES in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.ROUTINES) },
                    onClick = { onNavigateRoute(DetailRoutes.ROUTINES) }
                )
            }
            if (matches(arrayOf("Zakat", "Fidyah", "Charity", "Nisab"))) {
                PinnableMoreRow(
                    title = "Zakat & Fidyah · الزكاة والفدية",
                    subtitle = "Private offline 2.5% Nisab & missed-fast meal calculator",
                    pinned = DetailRoutes.ZAKAT in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.ZAKAT) },
                    onClick = { onNavigateRoute(DetailRoutes.ZAKAT) }
                )
            }
            if (matches(arrayOf("Prayer history", "Qada", "Heatmap", "Charts", "Analytics"))) {
                PinnableMoreRow(
                    title = "Prayer history, charts & Qada",
                    subtitle = "Weekly/monthly consistency charts, heatmap & Qada log",
                    trailing = "${state.recentHistory.size}",
                    pinned = DetailRoutes.HISTORY in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.HISTORY) },
                    onClick = { onNavigateRoute(DetailRoutes.HISTORY) }
                )
            }
            if (matches(arrayOf("Hijri calendar", "Umm al-Qura", "Sunset", "Monthly"))) {
                PinnableMoreRow(
                    title = "Hijri monthly calendar",
                    subtitle = "Full Hijri-Gregorian month view with ±2 day adjustment",
                    pinned = DetailRoutes.HIJRI in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.HIJRI) },
                    onClick = { onNavigateRoute(DetailRoutes.HIJRI) }
                )
            }
            if (matches(arrayOf("Calculation", "Method", "Asr", "Angles"))) {
                PinnableMoreRow(
                    title = "Calculation & Fiqh",
                    subtitle = "Ahl al-Hadith Mithl-1, twilight angles & adjustments",
                    trailing = state.settings.calculation.preset.title,
                    pinned = DetailRoutes.CALCULATION in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.CALCULATION) },
                    onClick = { onNavigateRoute(DetailRoutes.CALCULATION) }
                )
            }
            if (matches(arrayOf("Mosque profiles", "Timetable", "Jumuah"))) {
                PinnableMoreRow(
                    title = "Mosque profiles",
                    subtitle = "Add or update local mosque Adhan & Iqamah schedules",
                    trailing = "${state.snapshot.mosques.size}",
                    pinned = DetailRoutes.MOSQUE_LIST in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.MOSQUE_LIST) },
                    onClick = { onNavigateRoute(DetailRoutes.MOSQUE_LIST) }
                )
            }
        }
    }
}

@Composable
internal fun MoreRemindersGroupCard(
    state: AppUiState,
    pinnedRoutes: Set<String>,
    matches: (Array<out String>) -> Boolean,
    onTogglePin: (String) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    FrostedCard {
        Column {
            SectionTitle(stringResource(R.string.more_group_reminders), modifier = Modifier.padding(top = 0.dp))
            if (matches(arrayOf("Notifications", "Adhan", "Iqamah", "Sound", "Silence", "DND"))) {
                PinnableMoreRow(
                    title = "Notifications & Adhan",
                    subtitle = "Reminders, audio preview, prayer silence & exact alarms",
                    trailing = if (state.settings.remindersEnabled) "On" else "Off",
                    pinned = DetailRoutes.NOTIFICATION in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.NOTIFICATION) },
                    onClick = { onNavigateRoute(DetailRoutes.NOTIFICATION) }
                )
            }
            if (matches(arrayOf("Location", "Automation", "Geofence", "Dwell"))) {
                PinnableMoreRow(
                    title = "Location & automation",
                    subtitle = "Place switching, GPS accuracy and dwell thresholds",
                    trailing = modeLabel(state.settings),
                    pinned = DetailRoutes.LOCATION in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.LOCATION) },
                    onClick = { onNavigateRoute(DetailRoutes.LOCATION) }
                )
            }
            if (matches(arrayOf("Reminder reliability", "Permissions", "Battery", "Alarms", "Diagnostics"))) {
                PinnableMoreRow(
                    title = "Reliability & diagnostics",
                    subtitle = "Permissions, self-check, error log & alarm status",
                    trailing = if (state.reliabilityIssueCount > 0) "${state.reliabilityIssueCount} issue(s)" else "OK",
                    pinned = DetailRoutes.RELIABILITY in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.RELIABILITY) },
                    onClick = { onNavigateRoute(DetailRoutes.RELIABILITY) }
                )
            }
        }
    }
}

@Composable
internal fun MoreAppDisplayGroupCard(
    state: AppUiState,
    pinnedRoutes: Set<String>,
    matches: (Array<out String>) -> Boolean,
    onTogglePin: (String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.more_group_app_display), modifier = Modifier.padding(top = 0.dp))
            if (matches(arrayOf("Appearance", "Theme", "Dark", "Light", "OLED", "Solar", "Scheduled", "24h", "Warm", "Celestial", "Text", "Motion", "Animation", "Haptics"))) {
                PinnableMoreRow(
                    title = "Appearance, text & themes",
                    subtitle = "Scheduled dark, OLED, Warm Night, 24h clock, accents & font size",
                    trailing = ThemeMode.fromPref(state.settings.themeMode).label,
                    pinned = DetailRoutes.APPEARANCE in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.APPEARANCE) },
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
                            onClick = { onSetThemeMode(mode.prefValue) }
                        )
                    }
                }
            }
            if (matches(arrayOf("Backup", "Restore", "Export", "Import", "Cloud", "Sync", "Encrypted"))) {
                PinnableMoreRow(
                    title = "Backup & restore",
                    subtitle = "Encrypted or plain JSON backup & optional Google cloud sync",
                    trailing = if (state.cloudAuthState is CloudAuthState.SignedIn) "Cloud on" else "Local",
                    pinned = DetailRoutes.BACKUP in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.BACKUP) },
                    onClick = { onNavigateRoute(DetailRoutes.BACKUP) }
                )
            }
            if (matches(arrayOf("Privacy", "App Lock", "Security", "FLAG_SECURE", "Delete data", "Redact"))) {
                PinnableMoreRow(
                    title = "Privacy & App Lock",
                    subtitle = "Device lock, screenshot privacy, notification redaction & erase data",
                    trailing = if (state.settings.appLockEnabled) "Locked" else "Off",
                    pinned = DetailRoutes.PRIVACY in pinnedRoutes,
                    onTogglePin = { onTogglePin(DetailRoutes.PRIVACY) },
                    onClick = { onNavigateRoute(DetailRoutes.PRIVACY) }
                )
            }
            if (matches(arrayOf("About", "Sources", "Adhan library", "Credits"))) {
                NavigationRow(
                    title = "About & time honesty",
                    subtitle = "Prayer calculation sources, credits & local-first commitment",
                    onClick = { onNavigateRoute(DetailRoutes.ABOUT) }
                )
            }
        }
    }
}

@Composable
internal fun MoreWidgetsGroupCard(
    showIqamah: Boolean,
    showHijri: Boolean,
    onSetWidgetDisplay: (Boolean, Boolean) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.more_group_widgets),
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
            GlassSwitchRow(
                title = "Widget: Show Iqamah time",
                subtitle = "Displays entered mosque Iqamah alongside Adhan on Today & Combined widgets.",
                checked = showIqamah,
                onCheckedChange = { onSetWidgetDisplay(it, showHijri) },
                modifier = Modifier.testTag("widget_show_iqamah_toggle")
            )
            GlassSwitchRow(
                title = "Widget: Show Hijri date",
                subtitle = "Shows current Hijri date below the active mosque on Today & Combined widgets.",
                checked = showHijri,
                onCheckedChange = { onSetWidgetDisplay(showIqamah, it) },
                modifier = Modifier.testTag("widget_show_hijri_toggle")
            )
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
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePin,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (pinned) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (pinned) "Unpin $title" else "Pin $title",
                tint = if (pinned) c.accentInk else c.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            NavigationRow(
                title = title,
                subtitle = subtitle,
                trailing = trailing,
                onClick = onClick
            )
        }
    }
}
