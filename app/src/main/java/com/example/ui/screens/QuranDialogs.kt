package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.ErrorBanner
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.domain.model.QuranDayResult
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

@Composable
internal fun SurahJuzJumpDialog(
    selectedJuzNumber: Int,
    onSelectJuz: (Int) -> Unit,
    onSelectSurah: (SurahInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    var filter by remember { mutableStateOf("") }
    val filteredSurahs = remember(filter) {
        val needle = filter.trim()
        if (needle.isEmpty()) QuranStructureData.surahs
        else QuranStructureData.surahs.filter { s ->
            s.nameEnglish.contains(needle, ignoreCase = true) ||
                s.nameArabic.contains(needle, ignoreCase = true) ||
                s.number.toString() == needle
        }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jump to Surah or Juz", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Juz (1–30)", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..30).forEach { juzNum ->
                        GlassFilterChip(
                            label = "Juz $juzNum",
                            selected = juzNum == selectedJuzNumber,
                            onClick = { onSelectJuz(juzNum) }
                        )
                    }
                }
                GlassOutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("Filter 114 Surahs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.glassSurfaceStrong,
                            border = BorderStroke(1.dp, c.glassBorder),
                            onClick = { onSelectSurah(surah) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${surah.number}. ${surah.nameEnglish}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        "Juz ${surah.juzNumber} · ${surah.rukusCount} Ruku(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                                Text(
                                    surah.nameArabic,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                    color = c.accent
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = c.textSecondary) }
        }
    )
}

@Composable
internal fun RukuNoteDialog(
    title: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val c = LocalAppColors.current
    var text by remember(initialNote) { mutableStateOf(initialNote) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reflection note", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.accent)
                GlassOutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Your note or tafsir takeaway") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text(if (text.isBlank()) "Clear" else "Save", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}

@Composable
internal fun KhatamPaceDialog(
    totalCompleted: Int,
    recentDays: List<QuranDayResult> = emptyList(),
    dailyGoal: Int = 2,
    onDismiss: () -> Unit,
    onApplyTarget: (LocalDate) -> Unit
) {
    val c = LocalAppColors.current
    val remaining = (QuranStructureData.TOTAL_RUKUS - totalCompleted).coerceAtLeast(1)
    var selectedDays by remember { mutableIntStateOf(30) }
    val targetDate = remember(selectedDays) { LocalDate.now().plusDays(selectedDays.toLong()) }
    val requiredPace = remember(selectedDays, remaining) {
        QuranStructureData.calculateRequiredPace(remaining, targetDate = targetDate)
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }

    val rollingAvgPace = remember(recentDays, dailyGoal) {
        val sample = recentDays.take(14)
        if (sample.isNotEmpty()) {
            sample.sumOf { it.completedRukus }.toDouble() / sample.size
        } else {
            dailyGoal.coerceAtLeast(1).toDouble()
        }
    }
    val projectedDays = remember(rollingAvgPace, remaining) {
        if (rollingAvgPace >= 0.1) ceil(remaining / rollingAvgPace).toLong().coerceIn(1L, 3650L)
        else null
    }
    val projectedDate = remember(projectedDays) {
        projectedDays?.let { LocalDate.now().plusDays(it) }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Khatam Target Planner", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "You have $remaining Rukus remaining out of ${QuranStructureData.TOTAL_RUKUS}. Choose a timeframe or tune your target days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.glassSurfaceStrong,
                    border = BorderStroke(1.dp, c.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val avgLabel = String.format(Locale.US, "%.1f", rollingAvgPace)
                        Text(
                            "Live Reading Pace · $avgLabel Rukus/day",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            if (projectedDate != null && projectedDays != null) {
                                "At this pace: Khatam projected on ${projectedDate.format(dateFormatter)} ($projectedDays days)"
                            } else {
                                "Record a few reading days to see your projected completion date."
                            },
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
                    Text("Target Duration", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassFilterChip(
                            label = "-5d",
                            selected = false,
                            onClick = { selectedDays = (selectedDays - 5).coerceAtLeast(7) }
                        )
                        GlassFilterChip(
                            label = "+5d",
                            selected = false,
                            onClick = { selectedDays = (selectedDays + 5).coerceAtMost(730) }
                        )
                    }
                }

                val presets = listOf(
                    30 to "30 Days (Ramadan)",
                    60 to "60 Days (2 Months)",
                    90 to "90 Days (Quarter)",
                    180 to "180 Days (Half Year)",
                    365 to "365 Days (1 Year)"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { (days, label) ->
                        val selected = selectedDays == days
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) c.accentSoft else c.glassSurface,
                            border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { selectedDays = days }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.textPrimary)
                                Pill("${QuranStructureData.calculateRequiredPace(remaining, targetDate = LocalDate.now().plusDays(days.toLong()))} / day", color = c.accent, background = c.accentSoft)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.accentSoft,
                    border = BorderStroke(1.dp, c.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Required Daily Pace ($selectedDays days)",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        Text(
                            "$requiredPace Rukus / day",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = c.accent,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            "Khatam date: ${targetDate.format(dateFormatter)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApplyTarget(targetDate) }) {
                Text("Set Goal ($requiredPace/day)", color = c.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

@Composable
internal fun AddReadingDialog(
    onDismiss: () -> Unit,
    onSave: (Int, String?, Int?, String) -> Unit
) {
    val c = LocalAppColors.current
    var countText by remember { mutableStateOf("1") }
    var surah by remember { mutableStateOf("") }
    var rukuText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedCount = countText.toIntOrNull()
    val countInvalid = countText.isBlank() || parsedCount == null || parsedCount !in 1..50
    val parsedRuku = rukuText.takeIf { it.isNotBlank() }?.toIntOrNull()
    val rukuInvalid = rukuText.isNotBlank() && (parsedRuku == null || parsedRuku !in 1..QuranStructureData.TOTAL_RUKUS)

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Quran reading", color = c.textPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassOutlinedTextField(
                    value = countText,
                    onValueChange = {
                        countText = it.filter { char -> char.isDigit() }.take(2)
                        error = null
                    },
                    label = { Text("Rukus read") },
                    isError = countInvalid,
                    supportingText = if (countInvalid) { { Text("1 to 50 Rukus") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = surah,
                    onValueChange = { surah = it },
                    label = { Text("Surah (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = rukuText,
                    onValueChange = {
                        rukuText = it.filter { char -> char.isDigit() }.take(3)
                        error = null
                    },
                    label = { Text("Ruku number (optional)") },
                    isError = rukuInvalid,
                    supportingText = if (rukuInvalid) { { Text("1 to ${QuranStructureData.TOTAL_RUKUS}") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { msg ->
                    ErrorBanner(
                        title = "Check reading entry",
                        message = msg,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val count = countText.toIntOrNull()
                if (count == null || count !in 1..50) {
                    error = "Enter between 1 and 50 Rukus."
                    return@TextButton
                }
                if (rukuText.isNotBlank()) {
                    val ruku = rukuText.toIntOrNull()
                    if (ruku == null || ruku !in 1..QuranStructureData.TOTAL_RUKUS) {
                        error = "Ruku number must be between 1 and ${QuranStructureData.TOTAL_RUKUS}."
                        return@TextButton
                    }
                }
                onSave(count, surah.trim().takeIf { it.isNotEmpty() }, rukuText.toIntOrNull(), note.trim())
            }) { Text("Save", color = c.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}

@Composable
internal fun CorrectDayDialog(
    date: LocalDate,
    currentTotal: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    val c = LocalAppColors.current
    var totalText by remember { mutableStateOf(currentTotal.toString()) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val totalParsed = totalText.toIntOrNull()
    val totalInvalid = totalText.isBlank() || totalParsed == null || totalParsed !in 0..100

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Correct ${date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))}", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Recorded total: $currentTotal Ruku. Enter the corrected total for this day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                GlassOutlinedTextField(
                    value = totalText,
                    onValueChange = {
                        totalText = it.filter { char -> char.isDigit() }.take(3)
                        error = null
                    },
                    label = { Text("Corrected total") },
                    isError = totalInvalid,
                    supportingText = if (totalInvalid) { { Text("0 to 100") } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassOutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        error = null
                    },
                    label = { Text("Reason (required)") },
                    isError = error != null && reason.isBlank(),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    ErrorBanner(
                        title = "Check correction",
                        message = it,
                        onDismiss = { error = null }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val total = totalText.toIntOrNull()
                if (total == null || total !in 0..100) {
                    error = "Enter a total between 0 and 100."
                    return@TextButton
                }
                if (reason.isBlank()) {
                    error = "A correction needs a short reason."
                    return@TextButton
                }
                onSave(total, reason.trim())
            }) { Text("Save correction", color = c.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } }
    )
}
