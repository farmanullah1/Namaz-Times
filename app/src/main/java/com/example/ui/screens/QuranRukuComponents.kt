package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AnimatedCheck
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Pill
import com.example.domain.model.QuranDayResult
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo
import androidx.compose.ui.res.stringResource
import com.example.R
import java.util.Locale

@Composable
fun QuranPaceTrendCard(
    recentDays: List<QuranDayResult>,
    dailyGoal: Int,
    colorBlindSafe: Boolean = true
) {
    val c = LocalAppColors.current
    val window = remember(recentDays) { recentDays.take(14).reversed() }
    val sevenDayAvg = remember(recentDays) {
        val sample = recentDays.take(7)
        if (sample.isEmpty()) 0.0 else sample.sumOf { it.completedRukus }.toDouble() / sample.size
    }
    val goalLine = dailyGoal.coerceAtLeast(1)
    val maxVal = remember(window, goalLine) {
        maxOf(goalLine, window.maxOfOrNull { it.completedRukus } ?: 1)
    }

    FrostedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_pace_trend_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "14-Day Reading Pace",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        if (window.isEmpty()) "No past reading days logged yet"
                        else "Dashed line marks daily goal ($goalLine Ruku${if (goalLine == 1) "" else "s"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                Pill(
                    text = String.format(Locale.US, "7d avg %.1f", sevenDayAvg),
                    color = c.accentInk,
                    background = c.accentSoft
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                if (size.minDimension <= 1f) return@Canvas
                val count = 14
                val topReserve = if (colorBlindSafe) 12.dp.toPx() else 2.dp.toPx()
                val usableHeight = (size.height - topReserve).coerceAtLeast(12f)
                val gap = 6.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
                val targetY = topReserve + usableHeight * (1f - (goalLine.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f))
                drawLine(
                    color = c.textSecondary.copy(alpha = 0.45f),
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )

                val padded = List((count - window.size).coerceAtLeast(0)) { null } + window
                padded.forEachIndexed { idx, day ->
                    val x = idx * (barW + gap)
                    val ratio = day?.let { (it.completedRukus.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) } ?: 0f
                    val barH = if (day == null || day.completedRukus == 0) 4.dp.toPx() else (usableHeight * ratio).coerceAtLeast(6.dp.toPx())
                    val topY = size.height - barH
                    val color = when {
                        day == null -> c.glassBorder.copy(alpha = 0.4f)
                        day.targetSatisfied -> c.success
                        day.completedRukus > 0 -> c.accent
                        else -> c.glassBorder
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (colorBlindSafe && day != null && day.completedRukus > 0) {
                        val centerX = x + barW / 2f
                        val capY = (topY - 6.dp.toPx()).coerceAtLeast(4.dp.toPx())
                        if (day.targetSatisfied) {
                            val r = 3.5.dp.toPx()
                            val diamond = Path().apply {
                                moveTo(centerX, capY - r)
                                lineTo(centerX + r, capY)
                                lineTo(centerX, capY + r)
                                lineTo(centerX - r, capY)
                                close()
                            }
                            drawPath(diamond, color = c.success)
                        } else {
                            drawCircle(
                                color = c.accent,
                                radius = 2.8.dp.toPx(),
                                center = Offset(centerX, capY),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }
                }
            }

            if (colorBlindSafe) {
                Text(
                    text = "Shape key: ◆ Goal met · ○ Partial reading · ── Daily target",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    modifier = Modifier.testTag("quran_pace_shape_legend")
                )
            }
        }
    }
}

@Composable
internal fun NextUnreadBar(
    target: QuranStructureData.UnreadRukuTarget?,
    onJump: () -> Unit
) {
    val c = LocalAppColors.current
    GlassCard(
        onClick = { if (target != null) onJump() },
        contentPadding = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_jump_next_unread")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (target != null) c.accentSoft else c.success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (target != null) Icons.Filled.PlayArrow else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (target != null) c.accentInk else c.success,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (target != null) "Jump to next unread" else "Complete Khatam achieved",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    text = if (target != null) {
                        val targetJuz = QuranStructureData.juzForGlobalRuku(target.globalRukuIndex)
                        "Juz $targetJuz · ${target.surah.nameEnglish} · Ruku ${target.rukuInSurah}"
                    } else {
                        "All 558 Rukus are checked off."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.textSecondary
                )
            }
            if (target != null) {
                Pill("Go", color = c.accentInk, background = c.accentSoft)
            }
        }
    }
}

@Composable
internal fun JuzProgressGridCard(
    juzProgress: List<QuranStructureData.JuzProgress>,
    selectedJuzNumber: Int,
    expanded: Boolean,
    colorBlindSafe: Boolean = true,
    onToggleExpanded: () -> Unit,
    onSelectJuz: (Int) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val completedJuzCount = remember(juzProgress) { juzProgress.count { it.isComplete } }
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpanded() }
                    .testTag("quran_juz_grid_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "30-Juz progress overview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        "$completedJuzCount / 30 Juz complete · tap any cell to jump",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = c.textSecondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse Juz grid" else "Expand Juz grid",
                    tint = c.textSecondary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    juzProgress.chunked(6).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { entry ->
                                val isSelected = entry.juz.number == selectedJuzNumber
                                val bgColor = when {
                                    entry.isComplete -> c.success.copy(alpha = 0.22f)
                                    isSelected -> c.accentSoft
                                    entry.completedRukus > 0 -> c.accent.copy(alpha = 0.08f)
                                    else -> c.glassSurfaceStrong
                                }
                                val borderColor = when {
                                    isSelected -> c.accent
                                    entry.isComplete -> c.success.copy(alpha = 0.5f)
                                    else -> c.glassBorder
                                }
                                val marker = when {
                                    !colorBlindSafe -> ""
                                    entry.isComplete -> " ✓"
                                    entry.completedRukus > 0 -> " ◐"
                                    else -> ""
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bgColor,
                                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                                    onClick = { onSelectJuz(entry.juz.number) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${entry.juz.number}$marker",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = when {
                                                entry.isComplete -> c.success
                                                isSelected -> c.accentInk
                                                else -> c.textPrimary
                                            },
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${entry.completedRukus}/${entry.totalRukus}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = c.textSecondary,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 3.dp)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(c.glassBorder)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(if (entry.fraction.isFinite()) entry.fraction.coerceIn(0f, 1f) else 0f)
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (entry.isComplete) c.success else c.accent)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (colorBlindSafe) {
                        Text(
                            text = "Markers: ✓ Complete Juz · ◐ In progress",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }
    }
}


