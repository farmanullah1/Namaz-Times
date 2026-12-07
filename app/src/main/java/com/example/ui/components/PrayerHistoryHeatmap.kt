package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.time.formatClock
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PrayerHistoryHeatmap(
    history: List<PrayerHistoryRecord>,
    zone: ZoneId = ZoneId.systemDefault(),
    colorBlindSafe: Boolean = true
) {
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    val today = remember { LocalDate.now() }
    val past28Days = remember(today) {
        (0 until 28).map { today.minusDays((27 - it).toLong()) }
    }
    val groupedByDate = remember(history) {
        history.groupBy { it.trackingDate }
    }

    var selectedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

    val totalCompletedIn28Days = remember(history, today) {
        val cutoff = today.minusDays(27)
        history.count { !it.trackingDate.isBefore(cutoff) }
    }
    val completionPercentage = ((totalCompletedIn28Days.toFloat() / (28 * 5).toFloat()) * 100).toInt()

    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Monthly Prayer Consistency",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Pill("$completionPercentage% · 4 wks", color = c.accentInk, background = c.accentSoft)
            }

            Text(
                "Tap any day to inspect recorded prayers",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                past28Days.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { date ->
                            val records = groupedByDate[date].orEmpty()
                            val count = records.size.coerceIn(0, 5)

                            val cellColor = when (count) {
                                5 -> c.success.copy(alpha = 0.28f)
                                4 -> c.success.copy(alpha = 0.18f)
                                3 -> c.accent.copy(alpha = 0.22f)
                                1, 2 -> c.accent.copy(alpha = 0.12f)
                                else -> c.glassSurfaceStrong
                            }
                            val isFull = count == 5
                            val isToday = date == today

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cellColor,
                                border = when {
                                    isToday -> BorderStroke(1.5.dp, c.accent)
                                    isFull -> BorderStroke(1.dp, c.success.copy(alpha = 0.55f))
                                    else -> BorderStroke(1.dp, c.glassBorder)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { selectedDate = date }
                            ) {
                                Column(
                                    modifier = Modifier.padding(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    val shapeBadge = when {
                                        !colorBlindSafe -> ""
                                        count >= 5 -> "✓"
                                        count > 0 -> "◐"
                                        else -> "·"
                                    }
                                    Text(
                                        if (colorBlindSafe) "${date.dayOfMonth}$shapeBadge" else "${date.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isToday || isFull) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (isFull) c.success else c.textPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        PrayerName.obligatories.forEach { p ->
                                            val prayed = records.any { it.prayer == p }
                                            Box(
                                                modifier = Modifier
                                                    .size(3.5.dp)
                                                    .clip(if (colorBlindSafe && !prayed) RoundedCornerShape(0.dp) else CircleShape)
                                                    .background(
                                                        if (prayed) c.accent
                                                        else c.textSecondary.copy(alpha = 0.25f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (colorBlindSafe) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heatmap_color_blind_legend"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("· 0", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    Text("◐ 1–4", style = MaterialTheme.typography.labelSmall, color = c.accentInk)
                    Text("✓ 5/5 Prayed", style = MaterialTheme.typography.labelSmall, color = c.success)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Less", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                Spacer(Modifier.width(6.dp))
                listOf(
                    c.glassSurfaceStrong,
                    c.accent.copy(alpha = 0.15f),
                    c.success.copy(alpha = 0.20f),
                    c.success.copy(alpha = 0.35f)
                ).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text("5/5 Prayed", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
        }
    }

    selectedDate?.let { date ->
        val records = groupedByDate[date].orEmpty()
        GlassAlertDialog(
            onDismissRequest = { selectedDate = null },
            title = {
                Text(
                    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
                    color = c.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${records.size} of 5 prayers marked",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (records.size == 5) c.success else c.accentInk
                    )
                    PrayerName.obligatories.forEach { prayer ->
                        val record = records.firstOrNull { it.prayer == prayer }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (record != null) c.accentSoft else c.glassSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${prayer.title} · ${prayer.arabicTitle}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary
                                    )
                                    if (record != null) {
                                        Text(
                                            "Marked at ${formatClock(record.completedAt, zone, use24Hour)}" +
                                                if (record.context.isNotBlank()) " · ${record.context}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                    }
                                }
                                if (record != null) {
                                    Pill("Prayed", color = c.accentInk, background = c.accentSoft)
                                } else {
                                    Text(
                                        "Unmarked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDate = null }) { Text("Close", color = c.accentInk) }
            }
        )
    }
}
