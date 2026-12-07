package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.core.design.SecondaryGlassButton
import com.example.domain.model.ZakatBreakdown
import com.example.domain.model.ZakatNisabStandard
import com.example.domain.model.ZakatSnapshot
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@Composable
internal fun ZakatSnapshotHistoryCard(
    snapshots: List<ZakatSnapshot>,
    breakdown: ZakatBreakdown,
    standard: ZakatNisabStandard,
    currencyCode: String = "",
    currentHijriYear: String,
    gregorianDate: LocalDate,
    onSaveSnapshot: (ZakatSnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onApplySnapshotStandard: (ZakatNisabStandard) -> Unit = {}
) {
    val c = LocalAppColors.current
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }

    FrostedCard(modifier = Modifier.testTag("zakat_snapshot_history_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.zakat_history_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Pill(
                    text = "${snapshots.size} saved",
                    color = c.accentInk,
                    background = c.accentSoft
                )
            }
            Text(
                text = "Record yearly Hawl calculations on this device (also included in local & encrypted backups).",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            SecondaryGlassButton(
                text = stringResource(R.string.zakat_save_snapshot),
                icon = Icons.Outlined.BookmarkAdd,
                onClick = { showSaveDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("zakat_save_snapshot_button")
            )
            val orderedSnapshots = remember(snapshots) {
                snapshots.sortedByDescending { it.savedAtMillis }
            }
            orderedSnapshots.firstOrNull()?.let { latest ->
                SecondaryGlassButton(
                    text = "Use latest snapshot standard (${latest.nisabStandard})",
                    onClick = { onApplySnapshotStandard(ZakatNisabStandard.fromKey(latest.nisabStandard)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("zakat_apply_latest_snapshot_button")
                )
            }
            if (orderedSnapshots.isEmpty()) {
                Text(
                    text = "No annual snapshots saved yet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary
                )
            } else {
                orderedSnapshots.forEachIndexed { index, snap ->
                    val previousSnap = orderedSnapshots.getOrNull(index + 1)
                    FrostedCard(modifier = Modifier.testTag("zakat_snapshot_row_${snap.id}")) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = snap.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = "${snap.hijriYear} · ${snap.gregorianDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                                Pill(
                                    text = if (snap.aboveNisab) "Above Nisab" else "Below Nisab",
                                    color = if (snap.aboveNisab) c.success else c.textSecondary,
                                    background = c.glassSurfaceStrong
                                )
                                IconButton(
                                    onClick = { onDeleteSnapshot(snap.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("zakat_delete_snapshot_${snap.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete Zakat snapshot ${snap.label}",
                                        tint = c.error
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                LabeledValue("Net wealth", formatZakatWithCode(snap.netZakatableWealth, currencyCode))
                                LabeledValue("Zakat due", formatZakatWithCode(snap.zakatDue, currencyCode), c.accentInk)
                                LabeledValue(
                                    stringResource(R.string.zakat_nisab_label),
                                    "${snap.nisabStandard} · ${String.format(Locale.US, "%,.0f", snap.nisabThresholdAmount)}"
                                )
                            }
                            if (previousSnap != null) {
                                val wealthDelta = snap.netZakatableWealth - previousSnap.netZakatableWealth
                                val dueDelta = snap.zakatDue - previousSnap.zakatDue
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("zakat_snapshot_yoy_${snap.id}"),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    LabeledValue(
                                        stringResource(R.string.zakat_yoy_wealth_delta),
                                        formatSignedAmount(wealthDelta),
                                        if (wealthDelta >= 0) c.success else c.warning
                                    )
                                    LabeledValue(
                                        stringResource(R.string.zakat_yoy_due_delta),
                                        formatSignedAmount(dueDelta),
                                        if (dueDelta >= 0) c.accentInk else c.textSecondary
                                    )
                                }
                            }
                            if (snap.note.isNotBlank()) {
                                Text(
                                    text = snap.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveZakatSnapshotDialog(
            defaultHijriYear = currentHijriYear,
            breakdown = breakdown,
            onDismiss = { showSaveDialog = false },
            onConfirm = { label, hijriYear, note ->
                onSaveSnapshot(
                    ZakatSnapshot(
                        id = UUID.randomUUID().toString(),
                        label = label,
                        hijriYear = hijriYear,
                        gregorianDate = gregorianDate.toString(),
                        nisabStandard = standard.name,
                        nisabThresholdAmount = breakdown.nisabThreshold,
                        totalAssets = breakdown.grossWealth,
                        totalLiabilities = breakdown.deductibleLiabilities,
                        netZakatableWealth = breakdown.netWealth,
                        zakatDue = breakdown.zakatDue,
                        aboveNisab = breakdown.eligible,
                        note = note,
                        savedAtMillis = System.currentTimeMillis()
                    )
                )
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun SaveZakatSnapshotDialog(
    defaultHijriYear: String,
    breakdown: ZakatBreakdown,
    onDismiss: () -> Unit,
    onConfirm: (label: String, hijriYear: String, note: String) -> Unit
) {
    val c = LocalAppColors.current
    var label by rememberSaveable { mutableStateOf("Annual Zakat ($defaultHijriYear)") }
    var hijriYear by rememberSaveable { mutableStateOf(defaultHijriYear) }
    var note by rememberSaveable { mutableStateOf("") }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Zakat snapshot", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Due: ${String.format(Locale.US, "%,.2f", breakdown.zakatDue)} · Net: ${String.format(Locale.US, "%,.2f", breakdown.netWealth)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.accentInk
                )
                GlassOutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(80) },
                    label = { Text("Snapshot label") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_snapshot_label_input")
                )
                GlassOutlinedTextField(
                    value = hijriYear,
                    onValueChange = { hijriYear = it.take(24) },
                    label = { Text("Hijri year") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_snapshot_year_input")
                )
                GlassOutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(250) },
                    label = { Text("Note (optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_snapshot_note_input")
                )
                Spacer(Modifier.size(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = label.trim().isNotEmpty(),
                onClick = {
                    onConfirm(
                        label.trim().ifBlank { "Zakat Snapshot" },
                        hijriYear.trim().ifBlank { defaultHijriYear },
                        note.trim()
                    )
                },
                modifier = Modifier.testTag("zakat_snapshot_confirm_button")
            ) {
                Text("Save", color = c.accentInk)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = c.textSecondary)
            }
        }
    )
}

private fun formatZakatWithCode(value: Double, currencyCode: String): String {
    val num = String.format(Locale.US, "%,.2f", value.coerceAtLeast(0.0))
    return if (currencyCode.isBlank()) num else "${currencyCode.trim()} $num"
}

private fun formatSignedAmount(value: Double): String {
    val prefix = if (value > 0.004) "+" else if (value < -0.004) "-" else ""
    return prefix + String.format(Locale.US, "%,.2f", kotlin.math.abs(value))
}
