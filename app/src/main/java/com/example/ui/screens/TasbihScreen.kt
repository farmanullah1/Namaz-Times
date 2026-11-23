package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.TasbihVolumeKeyDispatcher
import com.example.core.design.GlassSwitchRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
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
import java.util.UUID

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

    var editingPreset by remember { mutableStateOf<CustomTasbihPreset?>(null) }
    var showCreatePreset by remember { mutableStateOf(false) }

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
                            horizontalArrangement = Arrangement.SpaceBetween,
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
                            IconButton(onClick = { editingPreset = selectedCustom }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit custom dhikr", tint = c.accent)
                            }
                            IconButton(onClick = { viewModel.deleteCustomTasbihPreset(selectedCustom.id) }) {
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
                        if (activePhrase.meaning.isNotBlank()) {
                            Text(
                                text = "${activePhrase.transliteration} · ${activePhrase.meaning}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = activePhrase.transliteration,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(224.dp)
                                .pressScale(interactionSource, pressedScale = 0.94f)
                                .clip(CircleShape)
                                .background(c.glassSurfaceStrong)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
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
                                    contentDescription = "Tap to count ${activePhrase.transliteration}, currently $count"
                                }
                                .testTag("tasbih_tap_pad"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                                val stroke = 12.dp.toPx()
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
                                    sweepAngle = 360f * progress,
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Pill(
                                text = "Rounds completed: $rounds",
                                color = if (rounds > 0) c.success else c.textSecondary,
                                background = if (rounds > 0) c.success.copy(alpha = 0.14f) else c.glassSurfaceStrong
                            )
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

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Cycle target",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(33 to "33", 99 to "99", 100 to "100", 0 to "Open").forEach { (value, label) ->
                                val selected = target == value
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setTasbihTarget(value) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (selected) c.accent else c.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Haptic cadence",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            "Choose whether vibration cues fire on every bead, at milestones (33 / cycle end), or stay quiet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TasbihHapticMode.entries.forEach { mode ->
                                val selected = state.settings.tasbihHapticMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setTasbihHapticMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("tasbih_haptic_${mode.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    GlassSwitchRow(
                        title = "Count with volume buttons",
                        subtitle = "Press hardware volume up or down while Tasbih is open to increment.",
                        checked = state.settings.volumeKeyTasbihEnabled,
                        onCheckedChange = { viewModel.setVolumeKeyTasbihEnabled(it) },
                        modifier = Modifier.testTag("tasbih_volume_key_toggle")
                    )
                }
            }

            item {
                val anchor = state.today?.today ?: LocalDate.now()
                val historyMap = state.settings.tasbihDailyHistory
                val weekPoints = remember(historyMap, anchor) {
                    (6 downTo 0).map { offset ->
                        val d = anchor.minusDays(offset.toLong())
                        d to (historyMap[d.toString()] ?: 0)
                    }
                }
                val maxDayCount = (weekPoints.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                val dayFmt = remember { DateTimeFormatter.ofPattern("EEE", Locale.getDefault()) }

                FrostedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_history_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "7-Day Dhikr History",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Counts logged on this device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            Pill(
                                text = "Lifetime: ${state.settings.tasbihLifetimeCount}",
                                color = c.accent,
                                background = c.accentSoft
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            weekPoints.forEach { (date, dayTotal) ->
                                val barFraction = (dayTotal.toFloat() / maxDayCount.toFloat()).coerceIn(0f, 1f)
                                val isTodayBar = date == anchor
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        text = if (dayTotal > 0) "$dayTotal" else "0",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (dayTotal > 0) c.accent else c.textSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.6f)
                                            .height((40f * barFraction).coerceAtLeast(4f).dp)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                if (dayTotal > 0) c.accent else c.glassBorder
                                            )
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (isTodayBar) "Today" else date.format(dayFmt).take(3),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isTodayBar) c.accent else c.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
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
                editingPreset = null
            },
            onSave = { preset ->
                viewModel.saveCustomTasbihPreset(preset)
                showCreatePreset = false
                editingPreset = null
            }
        )
    }
}

@Composable
private fun CustomTasbihPresetDialog(
    initial: CustomTasbihPreset?,
    onDismiss: () -> Unit,
    onSave: (CustomTasbihPreset) -> Unit
) {
    val c = LocalAppColors.current
    var transliteration by remember(initial) { mutableStateOf(initial?.transliteration.orEmpty()) }
    var arabic by remember(initial) { mutableStateOf(initial?.arabic.orEmpty()) }
    var meaning by remember(initial) { mutableStateOf(initial?.meaning.orEmpty()) }
    var targetText by remember(initial) { mutableStateOf((initial?.target ?: 33).toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    val targetParsed = targetText.trim().toIntOrNull()
    val targetInvalid = targetText.isBlank() || targetParsed == null || targetParsed !in 0..1000

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add custom dhikr" else "Edit custom dhikr", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassOutlinedTextField(
                    value = transliteration,
                    onValueChange = {
                        transliteration = it
                        error = null
                    },
                    label = { Text("Transliteration / name") },
                    placeholder = { Text("SubhanAllahi wa bihamdihi") },
                    isError = error != null && transliteration.trim().isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = arabic,
                    onValueChange = { arabic = it },
                    label = { Text("Arabic (optional)") },
                    placeholder = { Text("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Meaning (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = targetText,
                    onValueChange = {
                        targetText = it.filter { ch -> ch.isDigit() }.take(4)
                        error = null
                    },
                    label = { Text("Cycle target (0 = Open)") },
                    isError = targetInvalid,
                    supportingText = if (targetInvalid) { { Text("0 to 1000") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    ErrorBanner(
                        title = "Check custom preset",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanName = transliteration.trim()
                if (cleanName.isBlank()) {
                    error = "Enter a name or transliteration."
                    return@TextButton
                }
                val parsedTarget = targetText.trim().toIntOrNull()
                if (parsedTarget == null || parsedTarget !in 0..1000) {
                    error = "Cycle target must be 0 to 1000."
                    return@TextButton
                }
                onSave(
                    CustomTasbihPreset(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        arabic = arabic.trim(),
                        transliteration = cleanName,
                        meaning = meaning.trim(),
                        target = parsedTarget
                    )
                )
            }) { Text("Save", color = c.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}
