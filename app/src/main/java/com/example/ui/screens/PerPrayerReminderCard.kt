package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.FrostedCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSwitch
import com.example.core.design.LocalAppColors
import com.example.core.design.SecondaryButton
import com.example.domain.model.MosqueProfile
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderPreference

@Composable
internal fun PerPrayerRemindersCard(
    activeMosque: MosqueProfile?,
    preferences: List<ReminderPreference>,
    onApplyAllPreAdhan: (Int?) -> Unit,
    onUpdatePreference: (PrayerName, (ReminderPreference) -> ReminderPreference) -> Unit,
    onSave: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        if (activeMosque == null) {
            Text(
                "Select a mosque first to customize alerts prayer by prayer.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    activeMosque.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    "Quick before-Adhan lead time (apply to all)",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary
                )
                val leadPresets: List<Pair<Int?, String>> = listOf(
                    null to "Off",
                    5 to "5m",
                    10 to "10m",
                    15 to "15m",
                    20 to "20m"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    leadPresets.forEach { (minutes, label) ->
                        val allMatch = preferences.isNotEmpty() && preferences.all { it.preAdhanMinutes == minutes }
                        GlassChip(
                            label = label,
                            selected = allMatch,
                            onClick = { onApplyAllPreAdhan(minutes) }
                        )
                    }
                }
                preferences.forEach { preference ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                preference.prayer.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                preference.prayer.arabicTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AmiriFontFamily),
                                color = c.accentInk
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Adhan", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                            Spacer(Modifier.width(6.dp))
                            GlassSwitch(
                                checked = preference.adhanEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePreference(preference.prayer) { it.copy(adhanEnabled = enabled) }
                                }
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("Iqamah", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                            Spacer(Modifier.width(6.dp))
                            GlassSwitch(
                                checked = preference.iqamahEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdatePreference(preference.prayer) { it.copy(iqamahEnabled = enabled) }
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(null to "Off", 5 to "5m before", 10 to "10m before", 15 to "15m before").forEach { (mins, chipLabel) ->
                                GlassChip(
                                    label = chipLabel,
                                    selected = preference.preAdhanMinutes == mins,
                                    onClick = {
                                        onUpdatePreference(preference.prayer) { it.copy(preAdhanMinutes = mins) }
                                    }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOutlinedTextField(
                                value = preference.preAdhanMinutes?.toString() ?: "",
                                onValueChange = { raw ->
                                    val value = raw.filter { char -> char.isDigit() }.take(3).toIntOrNull()
                                    onUpdatePreference(preference.prayer) { it.copy(preAdhanMinutes = value) }
                                },
                                label = { Text("Before Adhan (min)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = preference.preIqamahMinutes?.toString() ?: "",
                                onValueChange = { raw ->
                                    val value = raw.filter { char -> char.isDigit() }.take(3).toIntOrNull()
                                    onUpdatePreference(preference.prayer) { it.copy(preIqamahMinutes = value) }
                                },
                                label = { Text("Before Iqamah (min)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                SecondaryButton("Save per-prayer reminders", onClick = onSave)
            }
        }
    }
}
