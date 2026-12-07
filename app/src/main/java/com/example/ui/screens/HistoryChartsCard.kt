package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.FrostedCard
import com.example.core.design.GlassSegmentedTabs
import com.example.core.design.GlassTabItem
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import java.time.LocalDate

@Composable
internal fun PrayerConsistencyChartsCard(
    history: List<PrayerHistoryRecord>,
    anchorDate: LocalDate,
    colorBlindSafe: Boolean = true
) {
    val c = LocalAppColors.current
    var chartTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Weekly (7d), 1 = By Prayer (30d)

    val last7Days = remember(anchorDate, history) {
        val grouped = history.groupBy { it.trackingDate }
        (6 downTo 0).map { offset ->
            val d = anchorDate.minusDays(offset.toLong())
            val count = grouped[d]?.map { it.prayer }?.distinct()?.size ?: 0
            d to count.coerceIn(0, 5)
        }
    }

    val perPrayer30d = remember(anchorDate, history) {
        val cutoff = anchorDate.minusDays(29)
        val filtered = history.filter { !it.trackingDate.isBefore(cutoff) }
        PrayerName.obligatories.map { prayer ->
            val daysMarked = filtered.filter { it.prayer == prayer }
                .map { it.trackingDate }
                .distinct()
                .size
                .coerceIn(0, 30)
            prayer to daysMarked
        }
    }

    FrostedCard(modifier = Modifier.testTag("history_consistency_charts")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Consistency charts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            GlassSegmentedTabs(
                items = listOf(
                    GlassTabItem(0, "7 days"),
                    GlassTabItem(1, "30d prayer")
                ),
                selected = chartTab,
                onSelect = { chartTab = it }
            )

            if (chartTab == 0) {
                val trackColor = c.glassBorder
                val barColor = c.accent
                val fullColor = c.success
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    val maxH = size.height - 10.dp.toPx()
                    if (size.minDimension <= 1f || maxH <= 1f) return@Canvas
                    val slotWidth = size.width / last7Days.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.44f).coerceAtLeast(10.dp.toPx())
                    last7Days.forEachIndexed { idx, (_, count) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 6.dp.toPx()),
                            size = Size(barWidth, maxH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        val fillH = (count / 5f) * maxH
                        val capCenterY = (6.dp.toPx() + (maxH - fillH) - 4.dp.toPx()).coerceAtLeast(3.dp.toPx())
                        if (fillH > 0f) {
                            drawRoundRect(
                                color = if (count == 5) fullColor else barColor,
                                topLeft = Offset(left, 6.dp.toPx() + (maxH - fillH)),
                                size = Size(barWidth, fillH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                        if (colorBlindSafe && count > 0) {
                            val cx = left + barWidth / 2f
                            if (count == 5) {
                                val r = 3.dp.toPx()
                                val path = Path().apply {
                                    moveTo(cx, capCenterY - r)
                                    lineTo(cx + r, capCenterY)
                                    lineTo(cx, capCenterY + r)
                                    lineTo(cx - r, capCenterY)
                                    close()
                                }
                                drawPath(path = path, color = fullColor)
                            } else {
                                drawCircle(
                                    color = barColor,
                                    radius = 2.5.dp.toPx(),
                                    center = Offset(cx, capCenterY),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    last7Days.forEach { (d, count) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = d.dayOfWeek.name.take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            Text(
                                text = "$count/5",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (count == 5) c.success else c.textPrimary
                            )
                        }
                    }
                }
            } else {
                val trackColor = c.glassBorder
                val barColor = c.accent
                val fullColor = c.success
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    val maxH = size.height - 10.dp.toPx()
                    if (size.minDimension <= 1f || maxH <= 1f) return@Canvas
                    val slotWidth = size.width / perPrayer30d.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.46f).coerceAtLeast(14.dp.toPx())
                    perPrayer30d.forEachIndexed { idx, (_, daysMarked) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 6.dp.toPx()),
                            size = Size(barWidth, maxH),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        val fillH = (daysMarked / 30f).coerceIn(0f, 1f) * maxH
                        val capCenterY = (6.dp.toPx() + (maxH - fillH) - 4.dp.toPx()).coerceAtLeast(3.dp.toPx())
                        if (fillH > 0f) {
                            drawRoundRect(
                                color = if (daysMarked >= 28) fullColor else barColor,
                                topLeft = Offset(left, 6.dp.toPx() + (maxH - fillH)),
                                size = Size(barWidth, fillH),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                        if (colorBlindSafe && daysMarked > 0) {
                            val cx = left + barWidth / 2f
                            if (daysMarked >= 28) {
                                val r = 3.dp.toPx()
                                val path = Path().apply {
                                    moveTo(cx, capCenterY - r)
                                    lineTo(cx + r, capCenterY)
                                    lineTo(cx, capCenterY + r)
                                    lineTo(cx - r, capCenterY)
                                    close()
                                }
                                drawPath(path = path, color = fullColor)
                            } else {
                                drawCircle(
                                    color = barColor,
                                    radius = 2.5.dp.toPx(),
                                    center = Offset(cx, capCenterY),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    perPrayer30d.forEach { (prayer, daysMarked) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = prayer.title.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            Text(
                                text = "$daysMarked/30",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = c.textPrimary
                            )
                        }
                    }
                }
            }
            if (colorBlindSafe) {
                Text(
                    "Shape key: ◆ Full target (5/5 or ≥28d) · ○ Partial",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
            Text(
                "Charts reflect only prayers you explicitly marked.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
        }
    }
}
