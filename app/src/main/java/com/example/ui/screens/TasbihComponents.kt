package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSwitchRow
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.TasbihHapticMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@Composable
internal fun TasbihTargetCard(
    target: Int,
    onSelectTarget: (Int) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Cycle target",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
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
                        onClick = { onSelectTarget(value) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (selected) c.accentInk else c.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TasbihHapticCadenceCard(
    selectedMode: TasbihHapticMode,
    onSelectMode: (TasbihHapticMode) -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Haptic cadence",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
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
                    val selected = selectedMode == mode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                        border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tasbih_haptic_${mode.name.lowercase(Locale.ROOT)}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) c.accentInk else c.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TasbihVolumeToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    FrostedCard(modifier = Modifier.fillMaxWidth()) {
        GlassSwitchRow(
            title = "Count with volume buttons",
            subtitle = "Press hardware volume up or down while Tasbih is open to increment.",
            checked = enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag("tasbih_volume_key_toggle")
        )
    }
}

@Composable
internal fun TasbihHistoryCard(
    anchorDate: LocalDate,
    historyMap: Map<String, Int>,
    lifetimeCount: Int
) {
    val c = LocalAppColors.current
    val weekPoints = remember(historyMap, anchorDate) {
        (6 downTo 0).map { offset ->
            val d = anchorDate.minusDays(offset.toLong())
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "7-Day Dhikr History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        "Counts logged on this device",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                Pill(
                    text = "Lifetime: $lifetimeCount",
                    color = c.accentInk,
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
                    val isTodayBar = date == anchorDate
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
                            color = if (dayTotal > 0) c.accentInk else c.textSecondary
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
                            color = if (isTodayBar) c.accentInk else c.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomTasbihPresetDialog(
    initial: CustomTasbihPreset?,
    onDismiss: () -> Unit,
    onSave: (CustomTasbihPreset) -> Unit
) {
    val c = LocalAppColors.current
    var transliteration by rememberSaveable(initial?.id) { mutableStateOf(initial?.transliteration.orEmpty()) }
    var arabic by rememberSaveable(initial?.id) { mutableStateOf(initial?.arabic.orEmpty()) }
    var meaning by rememberSaveable(initial?.id) { mutableStateOf(initial?.meaning.orEmpty()) }
    var targetText by rememberSaveable(initial?.id) { mutableStateOf((initial?.target ?: 33).toString()) }
    var error by rememberSaveable(initial?.id) { mutableStateOf<String?>(null) }

    val targetParsed = targetText.trim().toIntOrNull()
    val targetInvalid = targetText.isBlank() || targetParsed == null || targetParsed !in 0..1000

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add custom dhikr" else "Edit custom dhikr", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
            }) { Text("Save", color = c.accentInk) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}
