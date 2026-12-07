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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LocalAppColors
import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo

@Composable
internal fun SurahJuzJumpDialog(
    selectedJuzNumber: Int,
    onSelectJuz: (Int) -> Unit,
    onSelectSurah: (SurahInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    var filter by rememberSaveable { mutableStateOf("") }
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    color = c.accentInk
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
    var text by rememberSaveable(initialNote) { mutableStateOf(initialNote) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reflection note", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.accentInk)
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
                Text(if (text.isBlank()) "Clear" else "Save", color = c.accentInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}
