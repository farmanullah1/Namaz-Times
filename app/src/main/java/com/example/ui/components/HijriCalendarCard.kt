package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.FrostedCard
import com.example.core.design.GlassChip
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.SecondaryGlassButton
import com.example.domain.model.HijriSettings
import com.example.hijri.HijriCalendarDay
import com.example.hijri.HijriDateProvider
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HijriCalendarCard(
    settings: HijriSettings,
    maghribPassed: Boolean,
    today: LocalDate = LocalDate.now(),
    fastingDates: Set<String> = emptySet(),
    colorBlindSafe: Boolean = true,
    onToggleFastDate: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val provider = remember { HijriDateProvider() }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val grid = remember(monthOffset, today, settings, maghribPassed) {
        provider.monthGrid(
            monthOffset = monthOffset,
            today = today,
            settings = settings,
            maghribPassed = maghribPassed
        )
    }
    var selectedDay by remember(grid) {
        mutableStateOf(grid.days.firstOrNull { it.isToday } ?: grid.days.firstOrNull())
    }

    FrostedCard(modifier = modifier.testTag("hijri_calendar_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { monthOffset -= 1 },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hijri_prev_month")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Hijri month",
                        tint = c.textPrimary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${grid.monthName} ${grid.year} AH",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = grid.monthNameArabic,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                        color = c.accentInk,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = { monthOffset += 1 },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hijri_next_month")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Hijri month",
                        tint = c.textPrimary
                    )
                }
            }

            if (monthOffset != 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    GlassChip(
                        label = "Jump to current month",
                        selected = true,
                        onClick = { monthOffset = 0 }
                    )
                }
            }

            // Mon..Sun header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == 4 || idx == 0 || idx == 3) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == 4) c.accentInk else c.textSecondary,
                        maxLines = 1
                    )
                }
            }

            // Build 7-column calendar cells including leading blanks
            val totalCells = grid.leadingEmptyCells + grid.days.size
            val trailingEmpty = (7 - (totalCells % 7)) % 7
            val cells: List<HijriCalendarDay?> =
                List(grid.leadingEmptyCells) { null } + grid.days + List(trailingEmpty) { null }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(
                                    Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                )
                            } else {
                                val isSelected = selectedDay?.hijriDay == day.hijriDay
                                val dateIso = day.gregorianDate.toString()
                                val isLoggedFast = dateIso in fastingDates
                                val isSpecialFast = day.isArafah || day.isAshura
                                val bgColor = when {
                                    day.isToday -> c.accent
                                    isLoggedFast -> c.success.copy(alpha = 0.22f)
                                    isSelected -> c.accentSoft
                                    isSpecialFast -> c.accent.copy(alpha = 0.16f)
                                    day.hasSunnahFast -> c.accent.copy(alpha = 0.08f)
                                    else -> c.glassSurfaceStrong
                                }
                                val borderStroke = when {
                                    day.isToday -> BorderStroke(1.5.dp, c.accent)
                                    isSelected -> BorderStroke(1.5.dp, c.accent)
                                    isLoggedFast -> BorderStroke(1.2.dp, c.success)
                                    isSpecialFast -> BorderStroke(1.dp, c.accent)
                                    day.isWhiteDay -> BorderStroke(1.dp, c.accent.copy(alpha = 0.45f))
                                    else -> BorderStroke(1.dp, c.glassBorder)
                                }
                                val shapeGlyph = when {
                                    !colorBlindSafe -> ""
                                    isLoggedFast -> "✓"
                                    isSpecialFast -> "★"
                                    day.isWhiteDay && !day.isRamadan -> "●"
                                    day.isMondayOrThursday && !day.isRamadan -> "◆"
                                    day.isRamadan -> "☾"
                                    else -> ""
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bgColor,
                                    border = borderStroke,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDay = day }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 3.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${day.hijriDay}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = if (day.isToday || day.isFriday || isSpecialFast) FontWeight.Bold else FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = when {
                                                day.isToday -> c.onAccent
                                                isLoggedFast -> c.success
                                                day.isFriday -> c.accentInk
                                                else -> c.textPrimary
                                            },
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${day.gregorianDate.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (day.isToday) c.onAccent.copy(alpha = 0.85f) else c.textSecondary,
                                            maxLines = 1
                                        )
                                        if (shapeGlyph.isNotEmpty()) {
                                            Text(
                                                text = shapeGlyph,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = when {
                                                    day.isToday -> c.onAccent
                                                    isLoggedFast -> c.success
                                                    else -> c.accentInk
                                                },
                                                maxLines = 1
                                            )
                                        } else if (day.isWhiteDay || isSpecialFast || isLoggedFast) {
                                            Box(
                                                Modifier
                                                    .padding(top = 1.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            day.isToday -> c.onAccent
                                                            isLoggedFast -> c.success
                                                            else -> c.accent
                                                        }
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

            selectedDay?.let { sel ->
                val selIso = sel.gregorianDate.toString()
                val selLogged = selIso in fastingDates
                val gregStr = sel.gregorianDate.format(
                    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())
                )
                val notes = buildList {
                    if (sel.isToday) add("Today")
                    if (sel.isFriday) add("Jumu'ah")
                    if (selLogged) add("Fast logged")
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.glassSurfaceStrong,
                    border = BorderStroke(1.dp, c.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sel.hijriDay} ${grid.monthName} ${sel.hijriYear} AH",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (selLogged) {
                                Pill("Fast logged ✓", color = c.success, background = c.success.copy(alpha = 0.16f))
                            }
                        }
                        Text(
                            text = buildString {
                                append(gregStr)
                                if (notes.isNotEmpty()) append(" · ${notes.joinToString(" · ")}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        if (sel.sunnahFastLabels.isNotEmpty()) {
                            Text(
                                text = "Sunnah: ${sel.sunnahFastLabels.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = c.accentInk
                            )
                        }
                        if (onToggleFastDate != null) {
                            SecondaryGlassButton(
                                text = if (selLogged) "Remove Fast" else "Log / Plan Fast",
                                onClick = { onToggleFastDate(selIso) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hijri_toggle_fast_button")
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.glassSurface,
                border = BorderStroke(1.dp, c.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hijri_sunnah_legend")
            ) {
                Text(
                    text = if (colorBlindSafe) {
                        "Fasting markers: ★ Arafah/Ashura · ● White Days (13–15) · ◆ Mon/Thu · ✓ Logged"
                    } else {
                        "Highlights show Arafah, Ashura, Ayyam al-Beed (13th–15th), and Monday/Thursday fasts."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}
