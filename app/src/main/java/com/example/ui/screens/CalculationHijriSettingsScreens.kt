package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSwitch
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.PrimaryButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SettingSwitchRow
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.HighLatitudeRuleOption
import com.example.domain.model.HijriSettings
import com.example.domain.model.PerPrayerAdjustments
import com.example.navigation.LocalContentPadding
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.components.HijriCalendarCard

@Composable
fun CalculationSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val calculation = state.settings.calculation
    var preset by rememberSaveable(calculation) { mutableStateOf(calculation.preset) }
    var fajrAngle by rememberSaveable(calculation) { mutableStateOf(calculation.fajrAngle.toString()) }
    var ishaAngle by rememberSaveable(calculation) { mutableStateOf(calculation.ishaAngle.toString()) }
    var ishaInterval by rememberSaveable(calculation) { mutableStateOf(calculation.ishaIntervalMinutes?.toString() ?: "") }
    var asr by rememberSaveable(calculation) { mutableStateOf(calculation.asr) }
    var highLatitude by rememberSaveable(calculation) { mutableStateOf(calculation.highLatitude) }
    var fajrAdjust by rememberSaveable(calculation) { mutableStateOf(calculation.adjustments.fajr.toString()) }
    var dhuhrAdjust by rememberSaveable(calculation) { mutableStateOf(calculation.adjustments.dhuhr.toString()) }
    var asrAdjust by rememberSaveable(calculation) { mutableStateOf(calculation.adjustments.asr.toString()) }
    var maghribAdjust by rememberSaveable(calculation) { mutableStateOf(calculation.adjustments.maghrib.toString()) }
    var ishaAdjust by rememberSaveable(calculation) { mutableStateOf(calculation.adjustments.isha.toString()) }
    var rounding by rememberSaveable(calculation) { mutableStateOf(calculation.roundingToNearestMinute) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_calculation_title),
            subtitle = stringResource(R.string.screen_calculation_subtitle),
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                InfoBanner(CalculationSettings.described())
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.calc_method_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CalculationPreset.entries.forEach { option ->
                                GlassFilterChip(
                                    label = option.title,
                                    selected = preset == option,
                                    onClick = {
                                        preset = option
                                        fajrAngle = option.defaultFajrAngle.toString()
                                        ishaAngle = option.defaultIshaAngle.toString()
                                        ishaInterval = option.defaultIshaIntervalMinutes?.toString() ?: ""
                                    }
                                )
                            }
                        }
                        Text(
                            "Active convention: ${state.today?.calculationLabel ?: preset.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        val fajrVal = fajrAngle.trim().toDoubleOrNull()
                        val ishaVal = ishaAngle.trim().toDoubleOrNull()
                        val fajrInvalid = fajrAngle.isNotBlank() && (fajrVal == null || fajrVal !in 0.0..30.0)
                        val ishaInvalid = ishaAngle.isNotBlank() && (ishaVal == null || ishaVal !in 0.0..30.0)
                        val intervalVal = ishaInterval.trim().toIntOrNull()
                        val intervalInvalid = ishaInterval.trim().isNotEmpty() && (intervalVal == null || intervalVal !in 1..180)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOutlinedTextField(
                                value = fajrAngle,
                                onValueChange = { fajrAngle = it; error = null },
                                label = { Text("Fajr angle") },
                                isError = fajrInvalid || (error != null && fajrAngle.isBlank()),
                                supportingText = if (fajrInvalid) { { Text("0–30°") } } else null,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = ishaAngle,
                                onValueChange = { ishaAngle = it; error = null },
                                label = { Text("Isha angle") },
                                isError = ishaInvalid || (error != null && ishaAngle.isBlank()),
                                supportingText = if (ishaInvalid) { { Text("0–30°") } } else null,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        GlassOutlinedTextField(
                            value = ishaInterval,
                            onValueChange = { ishaInterval = it; error = null },
                            label = { Text("Isha interval (minutes, blank = use angle)") },
                            isError = intervalInvalid,
                            supportingText = if (intervalInvalid) { { Text("1–180 min or blank") } } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "If set, this minute offset after Maghrib replaces the angle rule (such as 90 min in Umm al-Qura).",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.calc_asr_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        AsrShadowFactor.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Switch) { asr = option }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(option.title, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                                    Text(
                                        option.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                                GlassSwitch(checked = asr == option, onCheckedChange = { if (it) asr = option })
                            }
                        }
                        Text(stringResource(R.string.calc_high_lat_title), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HighLatitudeRuleOption.entries.forEach { option ->
                                GlassFilterChip(
                                    label = option.title,
                                    selected = highLatitude == option,
                                    onClick = { highLatitude = option }
                                )
                            }
                        }
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.calc_adjustments_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Positive numbers nudge times later; negative earlier. Applies only to calculated fallbacks.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        val fajrAdjInvalid = fajrAdjust.trim().toIntOrNull()?.let { it !in -60..60 } ?: true
                        val dhuhrAdjInvalid = dhuhrAdjust.trim().toIntOrNull()?.let { it !in -60..60 } ?: true
                        val asrAdjInvalid = asrAdjust.trim().toIntOrNull()?.let { it !in -60..60 } ?: true
                        val maghribAdjInvalid = maghribAdjust.trim().toIntOrNull()?.let { it !in -60..60 } ?: true
                        val ishaAdjInvalid = ishaAdjust.trim().toIntOrNull()?.let { it !in -60..60 } ?: true
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GlassOutlinedTextField(value = fajrAdjust, onValueChange = { fajrAdjust = it; error = null }, label = { Text("Fajr") }, isError = fajrAdjInvalid, singleLine = true, modifier = Modifier.width(92.dp))
                            GlassOutlinedTextField(value = dhuhrAdjust, onValueChange = { dhuhrAdjust = it; error = null }, label = { Text("Dhuhr") }, isError = dhuhrAdjInvalid, singleLine = true, modifier = Modifier.width(92.dp))
                            GlassOutlinedTextField(value = asrAdjust, onValueChange = { asrAdjust = it; error = null }, label = { Text("Asr") }, isError = asrAdjInvalid, singleLine = true, modifier = Modifier.width(92.dp))
                            GlassOutlinedTextField(value = maghribAdjust, onValueChange = { maghribAdjust = it; error = null }, label = { Text("Maghrib") }, isError = maghribAdjInvalid, singleLine = true, modifier = Modifier.width(92.dp))
                            GlassOutlinedTextField(value = ishaAdjust, onValueChange = { ishaAdjust = it; error = null }, label = { Text("Isha") }, isError = ishaAdjInvalid, singleLine = true, modifier = Modifier.width(92.dp))
                        }
                        SettingSwitchRow(
                            title = stringResource(R.string.calc_round_title),
                            subtitle = "Disable to keep the calculator's seconds for display.",
                            checked = rounding,
                            onCheckedChange = { rounding = it }
                        )
                        error?.let {
                            ErrorBanner(
                                title = "Check calculation input",
                                message = it,
                                onDismiss = { error = null }
                            )
                        }
                        PrimaryButton(stringResource(R.string.calc_save_btn), onClick = {
                            val fajr = fajrAngle.trim().toDoubleOrNull()
                            val isha = ishaAngle.trim().toDoubleOrNull()
                            if (fajr == null || fajr !in 0.0..30.0) {
                                error = "Fajr angle must be between 0 and 30 degrees."
                                return@PrimaryButton
                            }
                            if (isha == null || isha !in 0.0..30.0) {
                                error = "Isha angle must be between 0 and 30 degrees."
                                return@PrimaryButton
                            }
                            val interval = ishaInterval.trim().let { raw ->
                                if (raw.isEmpty()) null else raw.toIntOrNull()?.takeIf { it in 1..180 }
                            }
                            if (ishaInterval.trim().isNotEmpty() && interval == null) {
                                error = "Isha interval must be between 1 and 180 minutes, or blank."
                                return@PrimaryButton
                            }
                            val adjustments = listOf(fajrAdjust, dhuhrAdjust, asrAdjust, maghribAdjust, ishaAdjust)
                                .map { it.trim().toIntOrNull() }
                            if (adjustments.any { it == null || it !in -60..60 }) {
                                error = "Each adjustment must be between -60 and 60 minutes."
                                return@PrimaryButton
                            }
                            viewModel.setCalculation(
                                CalculationSettings(
                                    preset = preset,
                                    fajrAngle = fajr,
                                    ishaAngle = isha,
                                    ishaIntervalMinutes = interval,
                                    asr = asr,
                                    highLatitude = highLatitude,
                                    adjustments = PerPrayerAdjustments(
                                        fajr = adjustments[0] ?: 0,
                                        dhuhr = adjustments[1] ?: 0,
                                        asr = adjustments[2] ?: 0,
                                        maghrib = adjustments[3] ?: 0,
                                        isha = adjustments[4] ?: 0
                                    ),
                                    roundingToNearestMinute = rounding
                                )
                            )
                            error = null
                        })
                    }
                }
            }
            item {
                InfoBanner(
                    "Presets are calculation conventions, not religious rulings. Verify against your mosque or the " +
                        "scholar you follow; the app does not decide which practice is correct."
                )
            }
        }
    }
}

@Composable
fun HijriSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val settings = state.settings
    var adjustment by rememberSaveable(settings.hijriAdjustmentDays) { mutableStateOf(settings.hijriAdjustmentDays) }
    var sunset by rememberSaveable(settings.hijriSunsetBoundary) { mutableStateOf(settings.hijriSunsetBoundary) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_hijri_title),
            subtitle = stringResource(R.string.screen_hijri_subtitle),
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            state.hijri?.formatted ?: "Hijri date unavailable",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        state.hijri?.let { hijri ->
                            Text(
                                hijri.formattedArabic,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                color = c.accentInk
                            )
                            Text(
                                hijri.sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            LabeledValue("Gregorian", hijri.originalGregorianDate.toString())
                            if (hijri.usedSunsetBoundary) LabeledValue("Sunset boundary", "After Maghrib — showing next Hijri day")
                        }
                    }
                }
            }
            item {
                HijriCalendarCard(
                    settings = HijriSettings(
                        adjustmentDays = adjustment,
                        sunsetBoundary = sunset
                    ),
                    maghribPassed = state.hijri?.usedSunsetBoundary == true,
                    fastingDates = settings.fastingDates,
                    colorBlindSafe = settings.colorBlindSafeMarkers,
                    onToggleFastDate = { dateIso -> viewModel.toggleFastingDate(dateIso) }
                )
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.hijri_adjustment_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (-2..2).forEach { days ->
                                GlassFilterChip(
                                    label = if (days > 0) "+$days" else "$days",
                                    selected = adjustment == days,
                                    onClick = { adjustment = days }
                                )
                            }
                        }
                        Text(
                            "Shifts only the displayed Hijri calendar date to match your local crescent sighting; prayer times never shift.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.hijri_sunset_title),
                            subtitle = "Advances the Hijri day at sunset instead of midnight.",
                            checked = sunset,
                            onCheckedChange = { sunset = it }
                        )
                        PrimaryButton(stringResource(R.string.hijri_save_btn), onClick = {
                            viewModel.setHijri(adjustment, sunset)
                        })
                    }
                }
            }
            item {
                InfoBanner(
                    "Uses the Umm al-Qura tabular calendar as an estimate. Local Hilal sighting can differ by ±1–2 days; use the adjustment above to align."
                )
            }
        }
    }
}
