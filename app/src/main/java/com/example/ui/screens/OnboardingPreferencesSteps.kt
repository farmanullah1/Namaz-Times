package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.core.time.formatClock
import com.example.domain.model.CalculationSettings
import com.example.domain.model.OfflineCity
import com.example.domain.model.SuggestedCalculation
import com.example.navigation.PermissionActions
import com.example.prayer.AdhanPrayerCalculator
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun OnboardingPreferencesSteps(
    step: Int,
    mosqueName: String,
    placeName: String,
    modeChoice: String,
    reminders: Boolean,
    automation: Boolean,
    silence: Boolean,
    silenceMinutes: String,
    locationPermissionGranted: Boolean,
    backgroundLocationGranted: Boolean,
    finishError: String?,
    permissions: PermissionActions,
    onModeChoiceChange: (String) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onAutomationChange: (Boolean) -> Unit,
    onSilenceChange: (Boolean) -> Unit,
    onSilenceMinutesChange: (String) -> Unit,
    onDismissError: () -> Unit,
    onSkipFinish: () -> Unit
) {
    val c = LocalAppColors.current
    when (step) {
        4 -> {
            Text("Timing mode", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text(
                "Choose which prayer schedule should lead by default. You can switch anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            ModeChoiceCard(
                title = "Mosque timetable",
                body = "Use the entered mosque times. Missing fields fall back to calculations while staying labelled as not entered.",
                selected = modeChoice == "MOSQUE",
                onClick = { onModeChoiceChange("MOSQUE") }
            )
            ModeChoiceCard(
                title = "Automatic place switching",
                body = "Switch mosques automatically when you arrive inside a saved place boundary. Needs background location.",
                selected = modeChoice == "AUTO",
                onClick = { onModeChoiceChange("AUTO") }
            )
            ModeChoiceCard(
                title = "Calculated times (travel)",
                body = "Show clearly labelled astronomical estimates from your location when away from your local mosque.",
                selected = modeChoice == "CALCULATED",
                onClick = { onModeChoiceChange("CALCULATED") }
            )
            if (modeChoice == "MOSQUE" && mosqueName.isBlank()) {
                InfoBanner("No mosque added yet — the app will display labelled calculated times until you add one.", isWarning = true)
            }
        }
        5 -> {
            Text("Prayer reminders", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text(
                "Notifications stay 100% on-device. We only ask Android for permission if you switch reminders on.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            FrostedCard {
                SettingSwitchRow(
                    title = "Enable Adhan & Iqamah reminders",
                    subtitle = "Scheduled only for times entered or active on Today. Android may ask permission.",
                    checked = reminders,
                    onCheckedChange = { enabled ->
                        onRemindersChange(enabled)
                        if (enabled) permissions.requestNotifications()
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            InfoBanner("You can adjust exact alarms, Adhan audio, and battery settings anytime in More.")
        }
        6 -> {
            Text("Automatic switching", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text(
                "Optional. Uses saved place boundaries to select the right mosque automatically on arrival.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            FrostedCard {
                SettingSwitchRow(
                    title = "Enable automatic place switching",
                    subtitle = "Without background location, manual place selection stays fast and reliable.",
                    checked = automation,
                    onCheckedChange = { enabled ->
                        onAutomationChange(enabled)
                        if (enabled) {
                            if (locationPermissionGranted) permissions.requestBackgroundLocation()
                            else permissions.requestForegroundLocation()
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            LabeledValue("Location permission", if (locationPermissionGranted) "Granted" else "Not granted")
            LabeledValue("Background location", if (backgroundLocationGranted) "Granted" else "Not granted")
            Spacer(Modifier.height(8.dp))
            InfoBanner("Manual mosque and place switching works completely offline without location access.")
        }
        7 -> {
            Text("Silence during prayer", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text(
                "Optional. With Do Not Disturb access, your phone can silence briefly during prayer and restore automatically afterwards.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            FrostedCard {
                SettingSwitchRow(
                    title = "Silence during prayer",
                    subtitle = "Android requires explicit Do Not Disturb access.",
                    checked = silence,
                    onCheckedChange = onSilenceChange
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val silenceInvalid = silence && (silenceMinutes.toIntOrNull()?.let { it !in 1..60 } ?: true)
                    GlassOutlinedTextField(
                        value = silenceMinutes,
                        onValueChange = onSilenceMinutesChange,
                        label = { Text("Minutes") },
                        isError = silenceInvalid,
                        supportingText = if (silenceInvalid) { { Text("1–60") } } else null,
                        singleLine = true,
                        modifier = Modifier.width(120.dp)
                    )
                    SecondaryButton(
                        text = "Open DND access",
                        onClick = permissions.openDndSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        else -> {
            Text("Ready", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Spacer(Modifier.height(8.dp))
            FrostedCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LabeledValue("Mosque", mosqueName.ifBlank { "Not added — calculated times" })
                    LabeledValue("Place", placeName.ifBlank { "Not added" })
                    LabeledValue(
                        "Mode",
                        when (modeChoice) {
                            "AUTO" -> "Automatic place switching"
                            "CALCULATED" -> "Calculated times (travel)"
                            else -> "Mosque timetable"
                        }
                    )
                    LabeledValue("Reminders", if (reminders) "Enabled" else "Off")
                    LabeledValue("Automatic switching", if (automation) "Enabled" else "Off")
                    LabeledValue("Prayer silence", if (silence) "Enabled" else "Off")
                }
            }
            Spacer(Modifier.height(10.dp))
            InfoBanner("The app starts with an empty prayer history and Quran ledger. Both fill only from what you record.")
            finishError?.let {
                Spacer(Modifier.height(8.dp))
                ErrorBanner(title = "Check setup details", message = it, onDismiss = onDismissError)
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onSkipFinish,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Skip setup and finish", color = c.textSecondary) }
        }
    }
}

@Composable
internal fun SuggestedMethodPromptCard(
    cityLabel: String,
    suggestion: SuggestedCalculation,
    applied: Boolean,
    city: OfflineCity? = null,
    onApply: () -> Unit
) {
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    val sampleLabel = remember(city, suggestion, use24Hour) {
        if (city == null) return@remember null
        runCatching {
            val zone = ZoneId.of(city.timezoneId)
            val times = AdhanPrayerCalculator().calculate(
                latitude = city.latitude,
                longitude = city.longitude,
                date = LocalDate.now(zone),
                settings = CalculationSettings.applyPreset(
                    CalculationSettings(),
                    suggestion.preset
                ).copy(asr = suggestion.asr)
            )
            val fajr = formatClock(times.fajr, zone, use24Hour)
            val maghrib = formatClock(times.maghrib, zone, use24Hour)
            "Today sample (${suggestion.preset.title}): Fajr $fajr · Maghrib $maghrib"
        }.getOrNull()
    }
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${stringResource(R.string.city_suggested_method_title)} · $cityLabel",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(text = suggestion.reason, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            if (sampleLabel != null) {
                Text(
                    text = sampleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.accentInk,
                    fontWeight = FontWeight.Medium
                )
            }
            if (applied) {
                Text(
                    text = "Applied ${suggestion.preset.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accentInk,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                SecondaryButton(
                    text = "Apply ${suggestion.preset.title}",
                    onClick = onApply,
                    modifier = Modifier.testTag("onboarding_apply_suggested_method_button")
                )
            }
        }
    }
}

@Composable
private fun ModeChoiceCard(
    title: String,
    body: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) c.accentSoft else c.glassSurfaceStrong,
        border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) c.accentInk else c.textPrimary
            )
            Text(body, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
    }
}
