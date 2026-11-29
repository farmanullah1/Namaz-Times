package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.HighLatitudeRuleOption
import com.example.domain.model.HijriSettings
import com.example.domain.model.PerPrayerAdjustments
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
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
    var preset by remember(calculation) { mutableStateOf(calculation.preset) }
    var fajrAngle by remember(calculation) { mutableStateOf(calculation.fajrAngle.toString()) }
    var ishaAngle by remember(calculation) { mutableStateOf(calculation.ishaAngle.toString()) }
    var ishaInterval by remember(calculation) { mutableStateOf(calculation.ishaIntervalMinutes?.toString() ?: "") }
    var asr by remember(calculation) { mutableStateOf(calculation.asr) }
    var highLatitude by remember(calculation) { mutableStateOf(calculation.highLatitude) }
    var fajrAdjust by remember(calculation) { mutableStateOf(calculation.adjustments.fajr.toString()) }
    var dhuhrAdjust by remember(calculation) { mutableStateOf(calculation.adjustments.dhuhr.toString()) }
    var asrAdjust by remember(calculation) { mutableStateOf(calculation.adjustments.asr.toString()) }
    var maghribAdjust by remember(calculation) { mutableStateOf(calculation.adjustments.maghrib.toString()) }
    var ishaAdjust by remember(calculation) { mutableStateOf(calculation.adjustments.isha.toString()) }
    var rounding by remember(calculation) { mutableStateOf(calculation.roundingToNearestMinute) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Calculation settings",
            subtitle = "Fallback estimates only — mosque times always win",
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
                        Text("Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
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
                        Text("Asr shadow factor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        AsrShadowFactor.entries.forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                        Text("High-latitude rule", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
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
                        Text("Minute adjustments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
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
                            title = "Round to the nearest minute",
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
                        PrimaryButton("Save calculation settings", onClick = {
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
    var adjustment by remember(settings.hijriAdjustmentDays) { mutableStateOf(settings.hijriAdjustmentDays) }
    var sunset by remember(settings.hijriSunsetBoundary) { mutableStateOf(settings.hijriSunsetBoundary) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Hijri calendar",
            subtitle = "Monthly Hijri grid, Sunnah fasting & ±2 day crescent adjustment",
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
                                color = c.accent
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
                        Text("Adjustment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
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
                            title = "Start the Hijri day after Maghrib",
                            subtitle = "Advances the Hijri day at sunset instead of midnight.",
                            checked = sunset,
                            onCheckedChange = { sunset = it }
                        )
                        PrimaryButton("Save Hijri settings", onClick = {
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

@Composable
fun LocationSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val settings = state.settings
    var maxDistance by remember(settings.maximumNearestDistanceMeters) { mutableStateOf(settings.maximumNearestDistanceMeters.toInt().toString()) }
    var accuracy by remember(settings.accuracyThresholdMeters) { mutableStateOf(settings.accuracyThresholdMeters.toInt().toString()) }
    var dwell by remember(settings.dwellSeconds) { mutableStateOf(settings.dwellSeconds.toString()) }
    var margin by remember(settings.boundaryMarginMeters) { mutableStateOf(settings.boundaryMarginMeters.toInt().toString()) }
    var fixAge by remember(settings.maxFixAgeSeconds) { mutableStateOf(settings.maxFixAgeSeconds.toString()) }
    var selectedHomePlaceId by remember(settings.homePlaceId) { mutableStateOf(settings.homePlaceId) }
    var qasrThresholdText by remember(settings.qasrThresholdKm) { mutableStateOf(settings.qasrThresholdKm.toString()) }
    var manualTravel by remember(settings.manualTravelMode) { mutableStateOf(settings.manualTravelMode) }
    var qasrError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Location & automation",
            subtitle = "Selection confidence and boundary thresholds",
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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        LabeledValue("Location", if (state.locationPermissionGranted) "Allowed" else "Not granted")
                        LabeledValue("Background location", if (state.backgroundLocationGranted) "Allowed" else "Not granted")
                        LabeledValue("Location services", if (state.locationServicesEnabled) "On" else "Off")
                        SecondaryButton("Request location permission", onClick = permissions.requestForegroundLocation)
                        WhyNeededCard(
                            title = "Why background location is needed",
                            explanation = "Needed only if you turn on automatic mosque switching when entering saved places. Never logs or stores a movement trail."
                        )
                        SecondaryButton("Request background location", onClick = permissions.requestBackgroundLocation)
                        SecondaryButton("Re-register place boundaries", onClick = { viewModel.syncGeofences() })
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Selection thresholds", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        val distInvalid = maxDistance.toDoubleOrNull()?.let { it <= 0.0 } ?: true
                        val accInvalid = accuracy.toFloatOrNull()?.let { it <= 0f } ?: true
                        val dwellInvalid = dwell.toLongOrNull()?.let { it < 0L } ?: true
                        val marginInvalid = margin.toDoubleOrNull()?.let { it < 0.0 } ?: true
                        val fixAgeInvalid = fixAge.toLongOrNull()?.let { it <= 0L } ?: true
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOutlinedTextField(
                                value = maxDistance,
                                onValueChange = { maxDistance = it.filter { ch -> ch.isDigit() }.take(6); error = null },
                                label = { Text("Max nearest distance (m)") },
                                isError = distInvalid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = accuracy,
                                onValueChange = { accuracy = it.filter { ch -> ch.isDigit() }.take(5); error = null },
                                label = { Text("GPS accuracy limit (m)") },
                                isError = accInvalid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassOutlinedTextField(
                                value = dwell,
                                onValueChange = { dwell = it.filter { ch -> ch.isDigit() }.take(3); error = null },
                                label = { Text("Dwell (seconds)") },
                                isError = dwellInvalid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = margin,
                                onValueChange = { margin = it.filter { ch -> ch.isDigit() }.take(4); error = null },
                                label = { Text("Boundary margin (m)") },
                                isError = marginInvalid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassOutlinedTextField(
                                value = fixAge,
                                onValueChange = { fixAge = it.filter { ch -> ch.isDigit() }.take(3); error = null },
                                label = { Text("Max fix age (s)") },
                                isError = fixAgeInvalid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            "Fixes older than the max age are ignored as stale, and boundary switching waits for your dwell window so driving past never flips mosques prematurely.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        error?.let {
                            ErrorBanner(
                                title = "Check threshold input",
                                message = it,
                                onDismiss = { error = null }
                            )
                        }
                        PrimaryButton("Save thresholds", onClick = {
                            val distance = maxDistance.toDoubleOrNull()
                            val accuracyValue = accuracy.toFloatOrNull()
                            val dwellValue = dwell.toLongOrNull()
                            val marginValue = margin.toDoubleOrNull()
                            val fixAgeValue = fixAge.toLongOrNull()
                            if (distance == null || accuracyValue == null || dwellValue == null ||
                                marginValue == null || fixAgeValue == null
                            ) {
                                error = "Fill every threshold with a number."
                                return@PrimaryButton
                            }
                            viewModel.setSelectionThresholds(
                                maxDistanceMeters = distance,
                                accuracyMeters = accuracyValue,
                                dwellSeconds = dwellValue,
                                marginMeters = marginValue,
                                maxFixAgeSeconds = fixAgeValue
                            )
                            error = null
                        })
                    }
                }
            }
            item {
                FrostedCard(modifier = Modifier.testTag("location_qasr_card")) {
                    val qasrStatus = state.qasrStatus
                    val parsedKm = qasrThresholdText.trim().toDoubleOrNull()
                    val thresholdInvalid = parsedKm == null || parsedKm !in 10.0..500.0
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.qasr_travel_heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = qasrStatus.advisoryTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (qasrStatus.isTraveling) c.accent else c.textPrimary
                        )
                        Text(
                            text = qasrStatus.advisoryBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Text(
                            text = "Home reference place",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassFilterChip(
                                label = "Auto (first priority)",
                                selected = selectedHomePlaceId == null,
                                onClick = { selectedHomePlaceId = null },
                                modifier = Modifier.testTag("qasr_home_auto")
                            )
                            state.snapshot.places.filter { it.latitude != null && it.longitude != null }.forEach { place ->
                                GlassFilterChip(
                                    label = place.displayName,
                                    selected = selectedHomePlaceId == place.id,
                                    onClick = { selectedHomePlaceId = place.id },
                                    modifier = Modifier.testTag("qasr_home_${place.id}")
                                )
                            }
                        }
                        GlassOutlinedTextField(
                            value = qasrThresholdText,
                            onValueChange = { qasrThresholdText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6); qasrError = null },
                            label = { Text("Qasr distance threshold (km)") },
                            isError = thresholdInvalid,
                            supportingText = if (thresholdInvalid) { { Text("Enter 10–500 km (default 77.7)") } } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qasr_threshold_input")
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.qasr_manual_toggle_title),
                            subtitle = "Always show the Qasr travel advisory card on Today until turned off.",
                            checked = manualTravel,
                            onCheckedChange = { manualTravel = it }
                        )
                        qasrError?.let {
                            ErrorBanner(
                                title = "Check Qasr threshold",
                                message = it,
                                onDismiss = { qasrError = null }
                            )
                        }
                        PrimaryButton(
                            text = "Save travel settings",
                            onClick = {
                                val km = parsedKm
                                if (km == null || km !in 10.0..500.0) {
                                    qasrError = "Distance threshold must be between 10 and 500 km."
                                    return@PrimaryButton
                                }
                                qasrError = null
                                viewModel.setTravelQasrConfig(
                                    homePlaceId = selectedHomePlaceId,
                                    thresholdKm = km,
                                    manualTravelMode = manualTravel
                                )
                            },
                            modifier = Modifier.testTag("qasr_save_button")
                        )
                    }
                }
            }
            item {
                InfoBanner(
                    "Selection order: temporary override, then manual lock, then the active saved-place boundary, then a " +
                        "priority place, then the nearest saved mosque within the maximum distance. Otherwise the app uses " +
                        "calculated times instead of guessing a mosque."
                )
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    }
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "About Namaz Times", onBack = onBack)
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
                        Text("Namaz Times", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Version ${versionName ?: "unknown"} · Android · Kotlin & Jetpack Compose",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Text(
                            "An offline, calm prayer companion. No account, no ads, no analytics, and zero background tracking.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Time honesty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Mosque-entered schedules always take priority. Calculated times are clearly labelled fallback estimates, and any missing Iqamah or Adhan field stays marked «Not entered».",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Your places, timetables, history, Quran ledger, Tasbih count, and backups stay strictly on this device. Location is only checked when updating active places — never stored as a history trail.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Sources & attribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Astronomical fallback times use Batoulapps Adhan (MIT). Hijri dates use an Umm al-Qura tabular estimate, adjustable ±2 days. All prayer, Tasbih, and Ruku counts reflect only what you record.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
            }
            item {
                InfoBanner(
                    "Follow your local mosque and trusted scholars for official congregation times and rulings."
                )
            }
        }
    }
}

@Composable
internal fun WhyNeededCard(title: String, explanation: String) {
    val c = LocalAppColors.current
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        Text(
            text = if (expanded) "Hide: $title" else "Why this is needed: $title",
            style = MaterialTheme.typography.labelMedium,
            color = c.accent
        )
        AnimatedVisibility(visible = expanded) {
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
