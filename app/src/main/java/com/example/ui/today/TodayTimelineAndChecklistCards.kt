package com.example.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalCompactPrayerRows
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.SectionTitle
import com.example.core.design.SimpleProgressBar
import com.example.core.time.formatClock
import com.example.domain.model.PrayerName
import com.example.prayer.TodayContext
import com.example.ui.ClockTick
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DailyPrayerRhythmCard(
    today: TodayContext?,
    markedPrayers: Set<PrayerName>,
    nowMillis: Long,
    streakDays: Int = 0,
    weeklyCounts: List<Pair<LocalDate, Int>> = emptyList(),
    colorBlindSafe: Boolean = true,
    clockTickFlow: StateFlow<ClockTick>? = null
) {
    val c = LocalAppColors.current
    val markedCount = markedPrayers.size.coerceIn(0, 5)
    val liveNowMillis = clockTickFlow?.collectAsStateWithLifecycle()?.value?.nowMillis ?: nowMillis
    val fajrMillis = today?.resolved?.get(PrayerName.FAJR)?.adhan?.toEpochMilli()
    val ishaMillis = today?.resolved?.get(PrayerName.ISHA)?.adhan?.toEpochMilli()
    val solarFraction = if (fajrMillis != null && ishaMillis != null && ishaMillis > fajrMillis) {
        ((liveNowMillis - fajrMillis).toFloat() / (ishaMillis - fajrMillis).toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Daily prayer rhythm",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (streakDays > 0) {
                        Pill(
                            text = "${streakDays}d streak",
                            color = c.accentInk,
                            background = c.accentSoft
                        )
                    }
                }
                Text(
                    "$markedCount of 5 marked",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (markedCount == 5) c.success else c.accentInk
                )
            }

            SimpleProgressBar(progress = markedCount / 5f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrayerName.obligatories.forEach { prayer ->
                    val done = prayer in markedPrayers
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (done) c.accentSoft else c.glassSurfaceStrong,
                        border = BorderStroke(1.dp, if (done) c.accent else c.glassBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (colorBlindSafe && done) "✓ ${prayer.title.take(3)}" else prayer.title.take(3),
                            modifier = Modifier.padding(vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (done) c.accentInk else c.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            if (weeklyCounts.isNotEmpty()) {
                val weeklyTotal = weeklyCounts.sumOf { it.second }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "7-day overview",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "$weeklyTotal / 35 prayers logged",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weeklyCounts.forEachIndexed { idx, (dayDate, count) ->
                            val isTodayDay = idx == weeklyCounts.lastIndex
                            val fullDay = count == 5
                            val anyDay = count > 0
                            val dayInitial = dayDate.dayOfWeek.name.take(1)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Surface(
                                    shape = if (colorBlindSafe && fullDay) RoundedCornerShape(8.dp) else CircleShape,
                                    color = when {
                                        fullDay -> c.success.copy(alpha = 0.20f)
                                        anyDay -> c.accentSoft
                                        else -> c.glassSurfaceStrong
                                    },
                                    border = BorderStroke(
                                        width = if (isTodayDay) 1.4.dp else 1.dp,
                                        color = when {
                                            fullDay -> c.success
                                            anyDay || isTodayDay -> c.accent
                                            else -> c.glassBorder
                                        }
                                    ),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (colorBlindSafe && fullDay) "✓" else "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = if (anyDay) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                fullDay -> c.success
                                                anyDay -> c.accentInk
                                                else -> c.textSecondary
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = if (isTodayDay) "Today" else dayInitial,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTodayDay) c.accentInk else c.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (solarFraction != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Fajr · Dawn", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Text("Dhuhr · Noon", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Text("Isha · Night", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    }
                    SimpleProgressBar(progress = solarFraction)
                }
            }
        }
    }
}

internal fun buildShareTimetableText(
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    hijriFormatted: String?
): String {
    val header = today?.mosque?.name ?: "Calculated Prayer Schedule"
    val dateLine = (today?.today ?: LocalDate.now())
        .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
    return buildString {
        appendLine("Namaz Times · $header")
        append(dateLine)
        if (!hijriFormatted.isNullOrBlank()) append(" ($hijriFormatted)")
        appendLine()
        appendLine()
        prayerRows.forEach { row ->
            val adhan = row.adhanFormatted ?: "Not entered"
            val iqamah = row.iqamahFormatted?.let { "Iqamah $it" } ?: "Iqamah Not entered"
            appendLine("${row.name}: $adhan · $iqamah")
        }
    }.trim()
}

@Composable
internal fun PrayerTimelineCard(
    today: TodayContext?,
    prayerRows: List<PrayerRowUi>,
    markedPrayers: Set<PrayerName>,
    hapticsEnabled: Boolean,
    onPrayerRowClick: (PrayerRowUi) -> Unit,
    onTogglePrayed: (PrayerName, Boolean) -> Unit,
    onToggleCompactRows: () -> Unit,
    onOpenMonthlyTimetable: () -> Unit
) {
    val c = LocalAppColors.current
    val compact = LocalCompactPrayerRows.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_timeline_card"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Today's prayer timeline", modifier = Modifier.padding(top = 0.dp).weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassChip(
                    label = "30-Day",
                    onClick = onOpenMonthlyTimetable,
                    modifier = Modifier.testTag("timeline_monthly_button")
                )
                GlassChip(
                    label = if (compact) "Compact" else "Detailed",
                    selected = compact,
                    onClick = onToggleCompactRows,
                    modifier = Modifier.testTag("prayer_rows_density_chip")
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
            prayerRows.forEachIndexed { index, row ->
                PrayerRow(
                    row = row,
                    isMarked = row.prayer in markedPrayers,
                    hapticsEnabled = hapticsEnabled,
                    compact = compact,
                    onRowClick = { onPrayerRowClick(row) },
                    onTogglePrayed = { mark -> onTogglePrayed(row.prayer, mark) }
                )
                if (index < prayerRows.lastIndex) {
                    HorizontalDivider(
                        color = c.glassBorder.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
        if (today?.sunrise != null) {
            val use24Hour = LocalUse24HourClock.current
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Sunrise (informational)",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formatClock(today.sunrise, today.zone, use24Hour),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.textSecondary
                )
            }
        }
    }
}


