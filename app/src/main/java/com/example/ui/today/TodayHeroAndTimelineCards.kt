package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.GeometricStarOrnament
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalGeometricAccents
import com.example.core.design.SourceChip
import com.example.core.design.SourceKind
import com.example.core.design.TabHeader
import com.example.core.design.ThemeMode
import com.example.domain.model.LocationMode
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class PriorityBanner(
    val message: String,
    val actionLabel: String,
    val icon: ImageVector,
    val extraIssueCount: Int,
    val onAction: () -> Unit
)

@Composable
internal fun DailyToolsDrawerCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    markedCount: Int,
    content: @Composable () -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)) {
        GlassCard(
            onClick = onToggle,
            contentPadding = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("today_tools_drawer_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (expanded) "Hide daily tools & worship" else "Daily tools & worship",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Rhythm ($markedCount/5) · Adhkar · 99 Names · Sunnah windows",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse daily tools" else "Expand daily tools",
                    tint = c.accent
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            content()
        }
    }
}

@Composable
internal fun DevotionalQuickRow(
    onOpenAdhkar: () -> Unit,
    onOpenNames99: () -> Unit
) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.glassSurfaceStrong,
            border = BorderStroke(1.dp, c.glassBorder),
            onClick = onOpenAdhkar,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("quick_open_adhkar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Outlined.WbTwilight, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                Column {
                    Text("Daily Adhkar", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    Text("الأذكار", style = MaterialTheme.typography.labelSmall.copy(fontFamily = AmiriFontFamily), color = c.accentInk)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.glassSurfaceStrong,
            border = BorderStroke(1.dp, c.glassBorder),
            onClick = onOpenNames99,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("quick_open_names99")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Outlined.StarOutline, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(18.dp))
                Column {
                    Text("99 Names", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    Text("الأسماء الحسنى", style = MaterialTheme.typography.labelSmall.copy(fontFamily = AmiriFontFamily), color = c.accentInk)
                }
            }
        }
    }
}

@Composable
internal fun TodayHeader(
    state: AppUiState,
    today: TodayContext?,
    showFridayHighlight: Boolean,
    onOpenQuickSwitch: () -> Unit,
    onOpenSoundSheet: () -> Unit,
    onOpenFiqhGuide: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenHijri: () -> Unit,
    onShareTimetable: () -> Unit,
    onOpenMonthlyTimetable: () -> Unit,
    onToggleFastingMode: () -> Unit,
    onOpenSearch: () -> Unit = {}
) {
    val c = LocalAppColors.current
    val showGeo = LocalGeometricAccents.current
    val date = today?.today ?: LocalDate.now()
    val dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
    val themeMode = ThemeMode.fromPref(state.settings.themeMode)
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
        ThemeMode.AMOLED -> Icons.Outlined.Contrast
        ThemeMode.SCHEDULED -> Icons.Outlined.Schedule
        ThemeMode.AUTO_SOLAR, ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (showGeo) {
            GeometricStarOrnament(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(64.dp),
                alpha = if (c.isDark) 0.14f else 0.18f
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TabHeader(
                title = if (showFridayHighlight) "Jumu'ah" else "Today",
                arabicTitle = if (showFridayHighlight) "الجمعة" else "اليوم",
                subtitle = if (showFridayHighlight) "Jumu'ah Mubarak · $dateLabel" else dateLabel,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("today_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Universal offline search",
                                tint = c.accentInk
                            )
                        }
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("today_theme_toggle")
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Switch theme (${themeMode.label})",
                                tint = c.accentInk
                            )
                        }
                        IconButton(
                            onClick = onOpenSoundSheet,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Adhan & reminder sound",
                                tint = c.accentInk
                            )
                        }
                        IconButton(
                            onClick = onOpenFiqhGuide,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = "Ahl al-Hadith Fiqh guide",
                                tint = c.accentInk
                            )
                        }
                    }
                }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                GlassChip(
                    label = state.hijri?.formatted ?: "Hijri calendar",
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = onOpenHijri
                )
                GlassChip(
                    label = "30-Day",
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = onOpenMonthlyTimetable,
                    modifier = Modifier.testTag("today_monthly_chip")
                )
                if (state.hijri?.isAdjusted == true) {
                    GlassChip("Adjusted")
                }
                if (state.hijri?.usedSunsetBoundary == true) {
                    GlassChip("After Maghrib")
                }
                if (showFridayHighlight) {
                    GlassChip("Friday mode", selected = true)
                }
                GlassChip(
                    label = "Fasting",
                    icon = Icons.Filled.AutoAwesome,
                    selected = state.settings.fastingModeEnabled,
                    onClick = onToggleFastingMode
                )
                GlassChip(todayModeLabel(state.settings), selected = state.settings.locationMode == LocationMode.AUTOMATIC)
            }

            val sourceKind = when {
                today?.travelMode == true -> SourceKind.TRAVEL
                today?.mosque != null -> SourceKind.MOSQUE
                state.settings.locationMode == LocationMode.MANUAL -> SourceKind.MANUAL
                else -> SourceKind.CALCULATED
            }
            val sourceChipLabel = when {
                today?.mosque != null -> today.place?.displayName?.let { "${today.mosque.name} · $it" } ?: today.mosque.name
                today?.travelMode == true -> "Travel · Estimated"
                else -> "Calculated times"
            }

            GlassCard(
                onClick = onOpenQuickSwitch,
                contentPadding = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_mosque_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SourceChip(
                        kind = sourceKind,
                        label = sourceChipLabel,
                        icon = if (today?.mosque != null) Icons.Outlined.Mosque else Icons.Filled.LocationOn,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onShareTimetable,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("today_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share today's timetable",
                            tint = c.textSecondary
                        )
                    }
                    Text(
                        "Switch",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accentInk,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }
        }
    }
}


