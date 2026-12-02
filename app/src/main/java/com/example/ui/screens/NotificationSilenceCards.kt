package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.NumberEntryField
import com.example.core.design.Pill
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun AlarmReliabilityAndSilenceCards(
    exactAlarmAvailable: Boolean,
    batteryOptimizationIgnored: Boolean,
    prayerSilenceEnabled: Boolean,
    silenceMinutesText: String,
    silenceError: String?,
    hasDndPolicyAccess: Boolean = true,
    dndSilenceActive: Boolean = false,
    dndRestoreAtMillis: Long? = null,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onToggleSilence: (Boolean, Int) -> Unit,
    onSilenceTextChange: (String) -> Unit,
    onSaveSilenceMinutes: (Int?) -> Unit,
    onDismissSilenceError: () -> Unit,
    onRestoreSilenceNow: () -> Unit
) {
    val c = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Alarm reliability",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                LabeledValue("Exact alarms", if (exactAlarmAvailable) "Allowed" else "Restricted — alerts may arrive late")
                LabeledValue(
                    "Battery optimization",
                    if (batteryOptimizationIgnored) "Unrestricted for Namaz Times" else "Android may delay background alerts"
                )
                WhyNeededCard(
                    title = "Why exact alarms and battery freedom matter",
                    explanation = "Without exact alarm permission or unrestricted battery, Android batches background work and Adhan alerts can arrive minutes late or be silenced while the screen is off."
                )
                SecondaryButton("Allow exact alarms", onClick = onOpenExactAlarmSettings)
                SecondaryButton("Battery optimisation settings", onClick = onOpenBatterySettings)
                InfoBanner("Some device makers add extra background limits. The Reliability screen reports everything Android lets the app check.")
            }
        }

        FrostedCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Silence during prayer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    Pill(
                        text = if (hasDndPolicyAccess) "DND granted" else "DND access missing",
                        color = if (hasDndPolicyAccess) c.success else c.warning,
                        background = (if (hasDndPolicyAccess) c.success else c.warning).copy(alpha = 0.14f)
                    )
                }
                if (dndSilenceActive && dndRestoreAtMillis != null) {
                    val restoreTime = Instant.ofEpochMilli(dndRestoreAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
                    InfoBanner("Prayer silence is currently active and will restore automatically at $restoreTime unless you change Do Not Disturb manually.")
                }
                val parsedSilence = silenceMinutesText.toIntOrNull()
                val silenceInvalid = parsedSilence == null || parsedSilence !in 1..60
                SettingSwitchRow(
                    title = "Silence for a short window",
                    subtitle = "Uses Do Not Disturb when access is granted, then restores your previous mode afterwards.",
                    checked = prayerSilenceEnabled,
                    onCheckedChange = { enabled ->
                        onToggleSilence(enabled, parsedSilence?.coerceIn(1, 60) ?: 10)
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberEntryField(
                        label = "Minutes",
                        value = silenceMinutesText,
                        onValueChange = { raw ->
                            onSilenceTextChange(raw.filter { char -> char.isDigit() }.take(2))
                        },
                        isError = silenceInvalid,
                        supportingText = if (silenceInvalid) "Enter 1–60 min" else null,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        "Save minutes",
                        onClick = { onSaveSilenceMinutes(parsedSilence) },
                        modifier = Modifier.weight(1f)
                    )
                }
                silenceError?.let {
                    ErrorBanner(
                        title = "Invalid duration",
                        message = it,
                        onDismiss = onDismissSilenceError
                    )
                }
                WhyNeededCard(
                    title = "Why Do Not Disturb access is needed",
                    explanation = "Android only lets an app silence the ringer automatically if Do Not Disturb access is explicitly granted. The app records your previous mode and restores it after your chosen window."
                )
                SecondaryButton("Open Do Not Disturb access", onClick = onOpenDndSettings)
                SecondaryButton(
                    if (dndSilenceActive) "Restore ringer now" else "Restore silence state now",
                    onClick = onRestoreSilenceNow
                )
            }
        }
    }
}
