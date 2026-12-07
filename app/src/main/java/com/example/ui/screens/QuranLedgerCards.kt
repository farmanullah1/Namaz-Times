package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.DualProgressRing
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SettingSwitchRow
import com.example.core.design.TimeEntryField
import com.example.core.design.pressScale
import com.example.domain.model.QuranResetRule
import com.example.domain.model.QuranSettings
import com.example.domain.model.QuranSnapshot
import com.example.domain.model.QuranStructureData
import com.example.domain.model.WallClock
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class QuranRukuFilter(val tagKey: String) {
    ALL("all"),
    BOOKMARKED("bookmarked"),
    WITH_NOTES("notes"),
    MAKKI("makki"),
    MADANI("madani")
}

@Composable
internal fun QuranHeroRingCard(
    snapshot: QuranSnapshot,
    hapticsEnabled: Boolean,
    onQuickAdd: (Int) -> Unit,
    onUndoLast: () -> Unit,
    onOpenCustomAdd: () -> Unit,
    onOpenKhatamCalculator: () -> Unit,
    onOpenCorrectTotal: (LocalDate) -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val haptic = LocalHapticFeedback.current
    val goalMet = snapshot.target > 0 && snapshot.completedToday >= snapshot.target

    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, c.glassBorder, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_quran_hero),
                    contentDescription = "Quran sanctuary lantern and emerald arch illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                val heroInk = Color(0xFFFAF6EB)
                val heroAccent = lerp(heroInk, c.accent, 0.50f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.quran_daily_tilawat),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = heroAccent
                        )
                        Text(
                            text = snapshot.todayDateKey.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())),
                            style = MaterialTheme.typography.bodySmall,
                            color = heroInk
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.56f),
                        border = BorderStroke(
                            1.dp,
                            if (snapshot.streak > 0) c.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.quran_day_streak, snapshot.streak),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = heroInk
                        )
                    }
                }
            }

            DualProgressRing(
                todayCompleted = snapshot.completedToday,
                todayTarget = snapshot.target,
                totalCompleted = snapshot.totalCompleted,
                totalRukus = QuranStructureData.TOTAL_RUKUS,
                sizeDp = 220.dp
            )

            AnimatedVisibility(
                visible = goalMet,
                enter = fadeIn(tween(motion.ms(Motion.ELEMENT))),
                exit = fadeOut(tween(motion.ms(Motion.MICRO)))
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = c.success.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, c.success.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                        Text(
                            "Today's Ruku goal complete",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.success
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LabeledValue("Remaining", "${snapshot.remainingToday}")
                LabeledValue("Backlog", "${snapshot.backlog}")
                LabeledValue("Surplus", "${snapshot.surplusCredit}")
                LabeledValue("Total Read", "${snapshot.totalCompleted}/${QuranStructureData.TOTAL_RUKUS}")
            }

            val plusOneSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(10.dp, CircleShape)
                        .pressScale(plusOneSource)
                        .clip(CircleShape)
                        .background(c.accent)
                        .clickable(
                            interactionSource = plusOneSource,
                            indication = ripple(color = c.onAccent),
                            role = Role.Button
                        ) {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onQuickAdd(1)
                        }
                        .testTag("quran_add_one_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Add, contentDescription = "Add 1 Ruku", tint = c.onAccent, modifier = Modifier.size(26.dp))
                        Text("+1 Ruku", style = MaterialTheme.typography.labelSmall, color = c.onAccent, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassChip(label = "+2", modifier = Modifier.weight(1f), onClick = { onQuickAdd(2) })
                        GlassChip(label = "+3", modifier = Modifier.weight(1f), onClick = { onQuickAdd(3) })
                        GlassChip(label = "+4", modifier = Modifier.weight(1f), onClick = { onQuickAdd(4) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassChip(label = "-1 Undo", modifier = Modifier.weight(1f), onClick = onUndoLast)
                        GlassChip(label = "Custom", modifier = Modifier.weight(1f), onClick = onOpenCustomAdd)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryGlassButton(
                    text = "Khatam Pace",
                    icon = Icons.Filled.Flag,
                    onClick = onOpenKhatamCalculator,
                    modifier = Modifier.weight(1f)
                )
                SecondaryGlassButton(
                    text = "Correct Total",
                    onClick = { onOpenCorrectTotal(snapshot.todayDateKey) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (snapshot.resetExplanation.isNotBlank()) {
                Text(
                    snapshot.resetExplanation,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            }
        }
    }
}

@Composable
internal fun QuranLedgerSettingsCard(
    settings: QuranSettings,
    onUpdateSettings: (QuranSettings) -> Unit,
    onRequestSurplusConfirm: () -> Unit,
    onDisableSurplus: () -> Unit,
    onApplyCustomResetTime: (LocalTime) -> Unit
) {
    val c = LocalAppColors.current
    var goalText by rememberSaveable(settings.dailyGoal) { mutableStateOf(settings.dailyGoal.toString()) }
    var customResetText by rememberSaveable(settings.customResetTime) {
        mutableStateOf(WallClock.format(settings.customResetTime) ?: "00:00")
    }
    var goalError by rememberSaveable { mutableStateOf<String?>(null) }
    var resetError by rememberSaveable { mutableStateOf<String?>(null) }
    val goalParsed = goalText.toIntOrNull()
    val goalInvalid = goalText.isBlank() || goalParsed == null || goalParsed !in 0..50
    val resetInvalid = customResetText.isNotBlank() && WallClock.parse(customResetText) == null

    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassOutlinedTextField(
                    value = goalText,
                    onValueChange = {
                        goalText = it.filter { char -> char.isDigit() }.take(2)
                        goalError = null
                    },
                    label = { Text("Rukus per day") },
                    isError = goalInvalid || goalError != null,
                    supportingText = if (goalInvalid) { { Text("0–50") } } else null,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SecondaryGlassButton("Save", onClick = {
                    val goal = goalText.toIntOrNull()
                    if (goal == null || goal !in 0..50) {
                        goalError = "Enter a daily goal between 0 and 50 Rukus."
                        return@SecondaryGlassButton
                    }
                    goalError = null
                    onUpdateSettings(settings.copy(dailyGoal = goal))
                }, modifier = Modifier.weight(0.6f))
            }
            goalError?.let { msg ->
                ErrorBanner(title = "Invalid daily goal", message = msg, onDismiss = { goalError = null })
            }
            Text(
                "Goal updates apply from the next reading day, keeping today's target stable.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )

            SettingSwitchRow(
                title = "Carry surplus credit",
                subtitle = "Reading above target reduces future targets. Missed days still accrue backlog.",
                checked = settings.surplusCreditEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !settings.surplusCreditEnabled) onRequestSurplusConfirm()
                    else onDisableSurplus()
                }
            )

            Text("Reading day starts at", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranResetRule.entries.forEach { rule ->
                    GlassFilterChip(
                        label = rule.title,
                        selected = settings.resetRule == rule,
                        onClick = { onUpdateSettings(settings.copy(resetRule = rule)) }
                    )
                }
            }
            if (settings.resetRule == QuranResetRule.CUSTOM_TIME) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeEntryField(
                        label = "Reset time",
                        value = customResetText,
                        onValueChange = {
                            customResetText = it ?: ""
                            resetError = null
                        },
                        isError = resetInvalid || resetError != null,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryGlassButton("Apply", onClick = {
                        val parsed = WallClock.parse(customResetText)
                        if (parsed == null) {
                            resetError = "Enter a valid 24-hour time such as 00:00 or 05:30."
                            return@SecondaryGlassButton
                        }
                        resetError = null
                        onApplyCustomResetTime(parsed)
                    }, modifier = Modifier.weight(0.5f))
                }
                resetError?.let { msg ->
                    ErrorBanner(title = "Invalid reset time", message = msg, onDismiss = { resetError = null })
                }
            }
        }
    }
}

@Composable
internal fun QuranSearchFilterControls(
    surahQuery: String,
    activeFilter: QuranRukuFilter,
    selectedJuzNumber: Int,
    resultCount: Int,
    searchTag: String,
    onQueryChange: (String) -> Unit,
    onFilterChange: (QuranRukuFilter) -> Unit,
    onSelectJuz: (Int) -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassOutlinedTextField(
            value = surahQuery,
            onValueChange = onQueryChange,
            label = { Text("Search Surah, Juz (e.g. Juz 30), or reflection note") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textSecondary) },
            trailingIcon = {
                if (surahQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear Surah search", tint = c.textSecondary)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(searchTag)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuranRukuFilter.entries.forEach { filter ->
                val label = when (filter) {
                    QuranRukuFilter.ALL -> stringResource(R.string.quran_filter_all)
                    QuranRukuFilter.BOOKMARKED -> stringResource(R.string.quran_filter_bookmarked)
                    QuranRukuFilter.WITH_NOTES -> stringResource(R.string.quran_filter_notes)
                    QuranRukuFilter.MAKKI -> stringResource(R.string.quran_filter_makki)
                    QuranRukuFilter.MADANI -> stringResource(R.string.quran_filter_madani)
                }
                GlassFilterChip(
                    label = label,
                    selected = activeFilter == filter,
                    onClick = { onFilterChange(filter) },
                    modifier = Modifier.testTag("quran_filter_${filter.tagKey}")
                )
            }
        }
        Text(
            text = stringResource(R.string.quran_surah_count_result, resultCount),
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("quran_surah_count_label")
        )
        if (surahQuery.isBlank() && activeFilter == QuranRukuFilter.ALL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranStructureData.juzList.forEach { juz ->
                    GlassFilterChip(
                        label = "Juz ${juz.number}",
                        subLabel = juz.nameArabic,
                        selected = juz.number == selectedJuzNumber,
                        onClick = { onSelectJuz(juz.number) }
                    )
                }
            }
        }
    }
}
