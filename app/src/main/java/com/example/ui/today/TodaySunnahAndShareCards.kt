package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassSwitchRow
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.PrimaryGlassButton
import com.example.core.design.SecondaryGlassButton
import com.example.core.time.formatClock
import com.example.domain.model.MosqueProfile
import com.example.domain.model.MosqueSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.SunnahWindows
import com.example.domain.model.WallClock
import com.example.prayer.IcsCalendarScope
import com.example.prayer.TodayContext
import com.example.ui.ClockTick
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.ZoneId

@Composable
fun SunnahWindowsCard(
    today: TodayContext?,
    nowMillis: Long,
    tahajjudReminderEnabled: Boolean = false,
    tahajjudMinutesBeforeFajr: Int = 0,
    onToggleTahajjudReminder: ((Boolean) -> Unit)? = null,
    clockTickFlow: StateFlow<ClockTick>? = null
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val use24Hour = LocalUse24HourClock.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val zone = today?.zone ?: ZoneId.systemDefault()
    val liveNowMillis = clockTickFlow?.collectAsStateWithLifecycle()?.value?.nowMillis ?: nowMillis
    val windows = remember(today, liveNowMillis) {
        SunnahWindows.calculate(
            maghrib = today?.resolved?.get(PrayerName.MAGHRIB)?.adhan,
            fajr = today?.resolved?.get(PrayerName.FAJR)?.adhan,
            nextFajr = if (today?.next?.prayer == PrayerName.FAJR && today.next.isTomorrow) today.next.instant else null,
            sunrise = today?.sunrise,
            dhuhr = today?.resolved?.get(PrayerName.DHUHR)?.adhan,
            now = Instant.ofEpochMilli(liveNowMillis)
        )
    }

    FrostedCard(
        modifier = Modifier.testTag("sunnah_windows_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("sunnah_windows_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.WbTwilight, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Sunnah & Night Windows · النوافل",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            text = "Calculated Tahajjud (last third), Ishraq & Duha ranges",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = c.textSecondary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!windows.hasAnyWindow) {
                        Text(
                            text = "Set your coordinates or select a mosque with Fajr, Sunrise, Dhuhr, and Maghrib to view calculated Sunnah windows.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    } else {
                        SunnahWindowRow(
                            title = "Tahajjud (Last Third) · التهجد",
                            hint = "Final third of the night before Fajr",
                            start = windows.tahajjudStart,
                            end = windows.tahajjudEnd,
                            zone = zone,
                            use24Hour = use24Hour
                        )
                        SunnahWindowRow(
                            title = "Ishraq · الإشراق",
                            hint = "Starts ~15 min after sunrise",
                            start = windows.ishraqStart,
                            end = windows.ishraqEnd,
                            zone = zone,
                            use24Hour = use24Hour
                        )
                        SunnahWindowRow(
                            title = "Duha (Forenoon) · الضحى",
                            hint = "Post-sunrise until ~10 min before Dhuhr zenith",
                            start = windows.duhaStart,
                            end = windows.duhaEnd,
                            zone = zone,
                            use24Hour = use24Hour
                        )
                    }
                    if (onToggleTahajjudReminder != null) {
                        GlassSwitchRow(
                            title = "Last-Third-of-Night Reminder",
                            subtitle = if (tahajjudMinutesBeforeFajr <= 0) {
                                "Remind when the final third of the night enters"
                            } else {
                                "Remind $tahajjudMinutesBeforeFajr min before Fajr"
                            },
                            checked = tahajjudReminderEnabled,
                            onCheckedChange = onToggleTahajjudReminder,
                            modifier = Modifier.testTag("tahajjud_reminder_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SunnahWindowRow(
    title: String,
    hint: String,
    start: Instant?,
    end: Instant?,
    zone: ZoneId,
    use24Hour: Boolean
) {
    val c = LocalAppColors.current
    val rangeLabel = if (start != null && end != null) {
        "${formatClock(start, zone, use24Hour)} – ${formatClock(end, zone, use24Hour)}"
    } else {
        "Not available"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.glassSurfaceStrong)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = c.accentInk
            )
            Text(
                text = "Calculated",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
        }
    }
}

@Composable
fun MultiMosqueComparisonStrip(
    mosques: List<MosqueProfile>,
    activeMosqueId: String?,
    nextPrayer: PrayerName?,
    entries: List<ScheduleEntry>,
    schedules: List<MosqueSchedule>,
    onSelectMosque: (MosqueProfile) -> Unit
) {
    if (mosques.size < 2) return
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    val targetPrayer = nextPrayer ?: PrayerName.FAJR
    val scheduleIdsByMosque = remember(schedules) {
        schedules.filter { it.isActive }.groupBy { it.mosqueId }
    }
    val entryMap = remember(entries) {
        entries.groupBy { it.scheduleId }
    }

    Column(
        modifier = Modifier.testTag("multi_mosque_comparison_strip"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Compare saved mosques (${targetPrayer.title})",
            style = MaterialTheme.typography.labelMedium,
            color = c.textSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            mosques.forEach { mosque ->
                val isSelected = mosque.id == activeMosqueId
                val mSchedule = scheduleIdsByMosque[mosque.id]
                    ?.minByOrNull { it.kind.ordinal }
                val entry = mSchedule?.let { sch ->
                    entryMap[sch.id]?.firstOrNull { it.prayer == targetPrayer }
                }
                val adhanParsed = WallClock.parse(entry?.adhan)
                val iqamahParsed = WallClock.parse(entry?.iqamah)
                val adhanStr = adhanParsed?.let { formatClock(it.hour, it.minute, use24Hour) }
                    ?: entry?.adhan?.takeIf { it.isNotBlank() }
                    ?: "Not entered"
                val iqamahStr = iqamahParsed?.let { formatClock(it.hour, it.minute, use24Hour) }
                    ?: entry?.iqamah?.takeIf { it.isNotBlank() }
                    ?: "Not entered"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) c.accentSoft else c.glassSurfaceStrong,
                    border = BorderStroke(1.dp, if (isSelected) c.accent else c.glassBorder),
                    onClick = { onSelectMosque(mosque) },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 156.dp, minHeight = 48.dp)
                        .testTag("mosque_compare_${mosque.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Mosque, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(14.dp))
                            Text(
                                text = mosque.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) c.accentInk else c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Adhan $adhanStr",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.textPrimary
                        )
                        Text(
                            text = "Iqamah $iqamahStr",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareTimetableSheet(
    onDismiss: () -> Unit,
    onShareImage: () -> Unit,
    onShareText: () -> Unit,
    onExportCsv: (() -> Unit)? = null,
    onExportIcs: ((IcsCalendarScope) -> Unit)? = null,
    onExportPdf: (() -> Unit)? = null
) {
    val c = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.glassSurfaceStrong
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    bottom = AppLayout.BottomClearance + 8.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Share today's timetable",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            Text(
                text = "Send as a styled card matching your theme, share plain text, or export CSV / Calendar (.ics) files.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            PrimaryGlassButton(
                text = "Share as styled image card",
                icon = Icons.Outlined.Image,
                onClick = onShareImage,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_as_image_button")
            )
            SecondaryGlassButton(
                text = "Share as plain text",
                icon = Icons.Outlined.Description,
                onClick = onShareText,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_as_text_button")
            )
            if (onExportPdf != null) {
                SecondaryGlassButton(
                    text = "Export 30-day PDF",
                    icon = Icons.Outlined.Description,
                    onClick = onExportPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_export_pdf_button")
                )
            }
            if (onExportCsv != null) {
                SecondaryGlassButton(
                    text = "Export 30-day CSV",
                    icon = Icons.Outlined.Description,
                    onClick = onExportCsv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_export_csv_button")
                )
            }
            if (onExportIcs != null) {
                SecondaryGlassButton(
                    text = "Export Calendar (.ics)",
                    icon = Icons.Outlined.Mosque,
                    onClick = { onExportIcs(IcsCalendarScope.ALL_PRAYERS_AND_JUMUAH) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_export_ics_button")
                )
                SecondaryGlassButton(
                    text = "Export Jumu'ah only (.ics)",
                    icon = Icons.Outlined.Mosque,
                    onClick = { onExportIcs(IcsCalendarScope.JUMUAH_ONLY) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_export_jumuah_ics_button")
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
