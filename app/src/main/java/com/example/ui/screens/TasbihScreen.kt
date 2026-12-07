package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.TasbihVolumeKeyDispatcher
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.pressScale
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.TasbihHapticMode
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.LocalDate

data class TasbihPhrase(
    val arabic: String,
    val transliteration: String,
    val meaning: String
)

val DefaultTasbihPhrases = listOf(
    TasbihPhrase("سُبْحَانَ اللَّهِ", "SubhanAllah", "Glory be to Allah"),
    TasbihPhrase("الْحَمْدُ لِلَّهِ", "Alhamdulillah", "All praise is for Allah"),
    TasbihPhrase("اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah is the Greatest"),
    TasbihPhrase("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "I seek forgiveness from Allah"),
    TasbihPhrase("لَا إِلَهَ إِلَّا اللَّهُ", "La ilaha illallah", "There is no deity except Allah")
)

@Composable
fun TasbihScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val haptic = LocalHapticFeedback.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()

    val count = state.settings.tasbihCount
    val target = state.settings.tasbihTarget
    val rounds = state.settings.tasbihRounds
    val customPresets = state.settings.customTasbihPresets
    val selectedCustom = customPresets.firstOrNull { it.id == state.settings.selectedTasbihPresetId }
    val phraseIndex = state.settings.tasbihPhraseIndex.coerceIn(0, DefaultTasbihPhrases.lastIndex)
    val activePhrase = selectedCustom?.let {
        TasbihPhrase(
            arabic = it.arabic.ifBlank { it.transliteration },
            transliteration = it.transliteration,
            meaning = it.meaning
        )
    } ?: DefaultTasbihPhrases[phraseIndex]

    var editingPresetId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingPreset = customPresets.firstOrNull { it.id == editingPresetId }
    var showCreatePreset by rememberSaveable { mutableStateOf(false) }

    val progressTarget = if (target > 0) (count.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 1f
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(motion.ms(Motion.MICRO)),
        label = "tasbihRing"
    )
    val interactionSource = remember { MutableInteractionSource() }

    DisposableEffect(state.settings.volumeKeyTasbihEnabled, state.settings.hapticsEnabled) {
        if (state.settings.volumeKeyTasbihEnabled) {
            TasbihVolumeKeyDispatcher.handler = {
                if (state.settings.hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                viewModel.incrementTasbihFromVolumeKey()
            }
        } else {
            TasbihVolumeKeyDispatcher.handler = null
        }
        onDispose { TasbihVolumeKeyDispatcher.handler = null }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Digital Tasbih",
            subtitle = "Private offline dhikr · التسبيح",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DefaultTasbihPhrases.forEachIndexed { idx, item ->
                        GlassFilterChip(
                            label = item.transliteration,
                            selected = selectedCustom == null && idx == phraseIndex,
                            onClick = { viewModel.setTasbihPhraseIndex(idx) }
                        )
                    }
                    customPresets.forEach { preset ->
                        GlassFilterChip(
                            label = preset.transliteration,
                            selected = selectedCustom?.id == preset.id,
                            onClick = { viewModel.selectCustomTasbihPreset(preset.id) }
                        )
                    }
                    GlassFilterChip(
                        label = "Custom",
                        selected = false,
                        onClick = { showCreatePreset = true },
                        leadingIcon = Icons.Filled.Add,
                        modifier = Modifier.testTag("tasbih_add_custom_button")
                    )
                }
            }

            if (selectedCustom != null) {
                item {
                    FrostedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Custom dhikr · ${selectedCustom.transliteration}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = if (selectedCustom.target > 0) "Preset target: ${selectedCustom.target}" else "Preset target: Open",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { editingPresetId = selectedCustom.id },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit custom dhikr", tint = c.accentInk)
                            }
                            IconButton(
                                onClick = { viewModel.deleteCustomTasbihPreset(selectedCustom.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete custom dhikr", tint = c.error)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = activePhrase.arabic,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 32.sp
                            ),
                            color = c.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (activePhrase.meaning.isNotBlank()) {
                                "${activePhrase.transliteration} · ${activePhrase.meaning}"
                            } else {
                                activePhrase.transliteration
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .size(224.dp)
                                .pressScale(interactionSource, pressedScale = 0.94f)
                                .clip(CircleShape)
                                .background(c.glassSurfaceStrong)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(color = c.accent),
                                    role = Role.Button
                                ) {
                                    val nextCount = count + 1
                                    val isMilestone = (target > 0 && nextCount == target) || nextCount % 33 == 0
                                    if (state.settings.hapticsEnabled) {
                                        when (state.settings.tasbihHapticMode) {
                                            TasbihHapticMode.EVERY_TAP -> haptic.performHapticFeedback(
                                                if (isMilestone) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                            )
                                            TasbihHapticMode.MILESTONES_ONLY -> if (isMilestone) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            TasbihHapticMode.SILENT -> Unit
                                        }
                                    }
                                    viewModel.incrementTasbih()
                                }
                                .semantics {
                                    liveRegion = LiveRegionMode.Polite
                                    contentDescription = "Tap to count ${activePhrase.transliteration}, currently $count"
                                }
                                .testTag("tasbih_tap_pad"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                                val stroke = 12.dp.toPx()
                                if (size.minDimension <= stroke + 2f) return@Canvas
                                val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
                                drawArc(
                                    color = c.glassBorder,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (target > 0 && count >= target) c.success else c.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * safeProgress,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = c.textPrimary
                                )
                                Text(
                                    text = if (target > 0) "of $target · Tap anywhere inside" else "Open count · Tap to add",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                Pill(
                                    text = "Rounds completed: $rounds",
                                    color = if (rounds > 0) c.success else c.textSecondary,
                                    background = if (rounds > 0) c.success.copy(alpha = 0.14f) else c.glassSurfaceStrong
                                )
                            }
                            SecondaryGlassButton(
                                text = "Reset",
                                icon = Icons.Outlined.Refresh,
                                onClick = { viewModel.resetTasbih() },
                                enabled = count > 0 || rounds > 0,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            item { TasbihTargetCard(target = target, onSelectTarget = { viewModel.setTasbihTarget(it) }) }
            item {
                TasbihHapticCadenceCard(
                    selectedMode = state.settings.tasbihHapticMode,
                    onSelectMode = { viewModel.setTasbihHapticMode(it) }
                )
            }
            item {
                TasbihVolumeToggleCard(
                    enabled = state.settings.volumeKeyTasbihEnabled,
                    onToggle = { viewModel.setVolumeKeyTasbihEnabled(it) }
                )
            }
            item {
                TasbihHistoryCard(
                    anchorDate = state.today?.today ?: LocalDate.now(),
                    historyMap = state.settings.tasbihDailyHistory,
                    lifetimeCount = state.settings.tasbihLifetimeCount
                )
            }
            item {
                InfoBanner("Your count and custom presets stay saved locally on this device so you can leave and resume anytime.")
            }
        }
    }

    if (showCreatePreset || editingPreset != null) {
        CustomTasbihPresetDialog(
            initial = editingPreset,
            onDismiss = {
                showCreatePreset = false
                editingPresetId = null
            },
            onSave = { preset ->
                viewModel.saveCustomTasbihPreset(preset)
                showCreatePreset = false
                editingPresetId = null
            }
        )
    }
}
