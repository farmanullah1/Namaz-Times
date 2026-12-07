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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.design.AmiriFontFamily
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.SecondaryGlassButton
import com.example.core.time.formatClock
import com.example.core.time.formatDuration
import com.example.domain.model.DevotionalCatalog
import com.example.domain.model.PrayerName
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.ClockTick
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.ZoneId

@Composable
fun FastingCompanionCard(
    today: TodayContext?,
    state: AppUiState,
    reasonLabel: String,
    onToggleFastedToday: () -> Unit,
    onHideFastingMode: (() -> Unit)? = null,
    clockTickFlow: StateFlow<ClockTick>? = null
) {
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    val zone = today?.zone ?: ZoneId.systemDefault()
    val dateIso = (today?.today ?: java.time.LocalDate.now()).toString()
    val fastedToday = state.settings.fastingDates.contains(dateIso)
    val liveNowMillis = clockTickFlow?.collectAsStateWithLifecycle()?.value?.nowMillis ?: state.nowMillis
    val nowInstant = Instant.ofEpochMilli(liveNowMillis)

    val fajr = today?.resolved?.get(PrayerName.FAJR)?.adhan
    val maghrib = today?.resolved?.get(PrayerName.MAGHRIB)?.adhan

    val countdownText = when {
        fajr != null && nowInstant.isBefore(fajr) -> {
            val ms = java.time.Duration.between(nowInstant, fajr).toMillis().coerceAtLeast(0)
            "Suhoor ends in ${formatDuration(ms)}"
        }
        maghrib != null && nowInstant.isBefore(maghrib) -> {
            val ms = java.time.Duration.between(nowInstant, maghrib).toMillis().coerceAtLeast(0)
            "Iftar in ${formatDuration(ms)}"
        }
        maghrib != null -> "Iftar time has entered"
        else -> "Enter location or Fajr/Maghrib for countdown"
    }

    val suhoorLabel = fajr?.let { formatClock(it, zone, use24Hour) } ?: "Not entered"
    val iftarLabel = maghrib?.let { formatClock(it, zone, use24Hour) } ?: "Not entered"

    GlassCard(
        strong = true,
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fasting_companion_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "Fasting · الصيام",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            text = reasonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
                Pill(
                    text = "${state.settings.fastingDates.size} logged",
                    color = c.accentInk,
                    background = c.accentSoft
                )
            }

            Text(
                text = countdownText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = c.accentInk
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.glassSurfaceStrong)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Suhoor · السحور", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    Text(
                        text = suhoorLabel,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.glassSurfaceStrong)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Iftar · الإفطار", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                    Text(
                        text = iftarLabel,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (fastedToday) c.success.copy(alpha = 0.16f) else c.accentSoft,
                    border = BorderStroke(1.dp, if (fastedToday) c.success else c.accent),
                    onClick = onToggleFastedToday,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("fasting_log_today_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (fastedToday) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (fastedToday) c.success else c.accentInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (fastedToday) "Fasted today" else "Mark today's fast",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (fastedToday) c.success else c.accentInk
                        )
                    }
                }
                if (onHideFastingMode != null) {
                    SecondaryGlassButton(
                        text = "Hide",
                        onClick = onHideFastingMode
                    )
                }
            }
        }
    }
}

@Composable
fun JumuahChecklistCard(
    dateIso: String,
    checkedIds: Set<String>,
    onToggleItem: (String) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    var expanded by rememberSaveable { mutableStateOf(true) }
    val items = DevotionalCatalog.jumuahChecklist
    val doneCount = items.count { checkedIds.contains(it.id) }

    FrostedCard(
        modifier = Modifier.testTag("jumuah_checklist_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Friday Jumu'ah Checklist · الجمعة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Blessed weekly Sunnah reminders & Surah Al-Kahf",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Pill(
                        text = "$doneCount / ${items.size}",
                        color = if (doneCount >= items.size) c.success else c.accentInk,
                        background = if (doneCount >= items.size) c.success.copy(alpha = 0.16f) else c.accentSoft
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = c.textSecondary
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.reduced) fadeIn(tween(0)) else fadeIn() + expandVertically(),
                exit = if (motion.reduced) fadeOut(tween(0)) else fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.forEach { item ->
                        val checked = checkedIds.contains(item.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (checked) c.success.copy(alpha = 0.10f) else c.glassSurfaceStrong)
                                .clickable(role = Role.Checkbox) { onToggleItem(item.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) c.success else c.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = item.hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            Text(
                                text = item.arabicTerm,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = AmiriFontFamily),
                                color = c.accentInk
                            )
                        }
                    }
                }
            }
        }
    }
}


