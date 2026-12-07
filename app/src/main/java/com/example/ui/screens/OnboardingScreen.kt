package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.PrimaryButton
import com.example.core.design.SecondaryButton
import com.example.core.design.SimpleProgressBar
import com.example.core.design.findActivity
import com.example.domain.model.GeoMath
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.OfflineCity
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.PrayerName
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.SuggestedCalculation
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.completeOnboardingAndThen
import com.example.ui.components.OfflineCityPickerDialog
import com.example.ui.finishOnboardingAndThen
import java.time.ZoneId
import java.util.UUID

private const val ONBOARDING_STEPS = 9

@Composable
fun OnboardingScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onFinish: () -> Unit
) {
    var step by rememberSaveable { mutableStateOf(0) }

    var placeName by rememberSaveable { mutableStateOf("") }
    var placeLatitude by rememberSaveable { mutableStateOf("") }
    var placeLongitude by rememberSaveable { mutableStateOf("") }

    var mosqueName by rememberSaveable { mutableStateOf("") }
    var mosqueAddress by rememberSaveable { mutableStateOf("") }
    var mosqueTimezone by rememberSaveable { mutableStateOf(ZoneId.systemDefault().id) }
    var mosqueLatitude by rememberSaveable { mutableStateOf("") }
    var mosqueLongitude by rememberSaveable { mutableStateOf("") }

    var entries by remember {
        mutableStateOf(PrayerName.obligatories.map { ScheduleEntry(scheduleId = "", prayer = it) })
    }
    var modeChoice by rememberSaveable { mutableStateOf("MOSQUE") }
    var reminders by rememberSaveable { mutableStateOf(false) }
    var automation by rememberSaveable { mutableStateOf(false) }
    var silence by rememberSaveable { mutableStateOf(false) }
    var silenceMinutes by rememberSaveable { mutableStateOf("10") }
    var finishError by rememberSaveable { mutableStateOf<String?>(null) }
    var cityPickerTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedCity by remember { mutableStateOf<OfflineCity?>(null) }
    var pickedCitySuggestion by remember { mutableStateOf<Pair<String, SuggestedCalculation>?>(null) }
    var suggestionApplied by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    BackHandler(enabled = !saving) {
        if (step > 0) {
            step -= 1
        } else {
            context.findActivity()?.moveTaskToBack(true)
        }
    }

    fun skipSetup() {
        if (saving) return
        saving = true
        viewModel.completeOnboardingAndThen {
            saving = false
            onFinish()
        }
    }

    fun finish() {
        if (saving) return
        val latitude = mosqueLatitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val longitude = mosqueLongitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if ((latitude == null) != (longitude == null)) {
            finishError = "Enter both mosque coordinates, or leave both empty."
            return
        }
        if (latitude != null && longitude != null &&
            (!GeoMath.isValidLatitude(latitude) || !GeoMath.isValidLongitude(longitude))
        ) {
            finishError = "Coordinates must be valid latitude and longitude values."
            return
        }
        val placeLat = placeLatitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val placeLon = placeLongitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if ((placeLat == null) != (placeLon == null)) {
            finishError = "Enter both place coordinates, or leave both empty."
            return
        }
        if (placeLat != null && placeLon != null &&
            (!GeoMath.isValidLatitude(placeLat) || !GeoMath.isValidLongitude(placeLon))
        ) {
            finishError = "Place coordinates must be valid latitude and longitude values."
            return
        }
        val zone = runCatching { ZoneId.of(mosqueTimezone.trim()) }.getOrNull()
        if (mosqueName.isNotBlank() && zone == null) {
            finishError = "Enter a valid IANA timezone such as Asia/Karachi."
            return
        }
        val parsedSilence = silenceMinutes.toIntOrNull()
        if (silence && (parsedSilence == null || parsedSilence !in 1..60)) {
            finishError = "Prayer silence duration must be between 1 and 60 minutes."
            return
        }
        val resolvedZone = zone ?: ZoneId.systemDefault()
        val mosque = if (mosqueName.isNotBlank()) {
            MosqueProfile(
                id = UUID.randomUUID().toString(),
                name = mosqueName.trim(),
                addressLabel = mosqueAddress.trim(),
                latitude = latitude,
                longitude = longitude,
                timezoneId = resolvedZone.id,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        } else null
        val place = if (placeName.isNotBlank()) {
            SavedPlace(
                id = UUID.randomUUID().toString(),
                displayName = placeName.trim(),
                latitude = placeLat,
                longitude = placeLon,
                timezoneId = resolvedZone.id,
                mosqueProfileId = mosque?.id,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        } else null
        val mode = if (modeChoice == "AUTO") LocationMode.AUTOMATIC else LocationMode.MANUAL
        val minutes = silenceMinutes.toIntOrNull()?.coerceIn(1, 60) ?: 10
        saving = true
        viewModel.finishOnboardingAndThen(
            mosque = mosque,
            place = place,
            scheduleEntries = entries.map { it.copy(scheduleId = "") },
            mode = mode,
            remindersEnabled = reminders,
            automaticSwitching = automation,
            silenceEnabled = silence,
            silenceMinutes = minutes,
            useCalculatedFallback = modeChoice == "CALCULATED"
        ) {
            saving = false
            onFinish()
        }
    }

    val c = LocalAppColors.current
    val motion = LocalMotion.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = AppLayout.ScreenMargin, vertical = AppLayout.TopHeaderGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.onboarding_quick_setup),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(R.string.onboarding_step_progress, step + 1, ONBOARDING_STEPS),
                style = MaterialTheme.typography.labelMedium,
                color = c.textSecondary
            )
        }
        Spacer(Modifier.height(8.dp))
        SimpleProgressBar(progress = (step + 1).toFloat() / ONBOARDING_STEPS)
        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                fadeIn(tween(motion.ms(Motion.ELEMENT))) togetherWith fadeOut(tween(motion.ms(Motion.MICRO)))
            },
            modifier = Modifier.weight(1f),
            label = "onboardingStep"
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                when (currentStep) {
                    0 -> OnboardingWelcomeStep()
                    1 -> OnboardingPlaceStep(
                        placeName = placeName,
                        placeLatitude = placeLatitude,
                        placeLongitude = placeLongitude,
                        lastLocation = state.settings.lastLocation,
                        locationPermissionGranted = state.locationPermissionGranted,
                        pickedCity = pickedCity,
                        pickedCitySuggestion = pickedCitySuggestion,
                        suggestionApplied = suggestionApplied,
                        onPlaceNameChange = { placeName = it },
                        onPlaceLatitudeChange = { placeLatitude = it; finishError = null },
                        onPlaceLongitudeChange = { placeLongitude = it; finishError = null },
                        onRequestLocation = permissions.requestForegroundLocation,
                        onPickOfflineCity = { cityPickerTarget = "PLACE" },
                        onApplySuggestedMethod = { suggestion ->
                            viewModel.applySuggestedCalculationPreset(suggestion.preset, suggestion.asr)
                            suggestionApplied = true
                        }
                    )
                    2 -> OnboardingMosqueStep(
                        mosqueName = mosqueName,
                        mosqueAddress = mosqueAddress,
                        mosqueTimezone = mosqueTimezone,
                        mosqueLatitude = mosqueLatitude,
                        mosqueLongitude = mosqueLongitude,
                        lastLocation = state.settings.lastLocation,
                        pickedCity = pickedCity,
                        pickedCitySuggestion = pickedCitySuggestion,
                        suggestionApplied = suggestionApplied,
                        onMosqueNameChange = { mosqueName = it },
                        onMosqueAddressChange = { mosqueAddress = it },
                        onMosqueTimezoneChange = { mosqueTimezone = it; finishError = null },
                        onMosqueLatitudeChange = { mosqueLatitude = it; finishError = null },
                        onMosqueLongitudeChange = { mosqueLongitude = it; finishError = null },
                        onPickOfflineCity = { cityPickerTarget = "MOSQUE" },
                        onApplySuggestedMethod = { suggestion ->
                            viewModel.applySuggestedCalculationPreset(suggestion.preset, suggestion.asr)
                            suggestionApplied = true
                        }
                    )
                    3 -> OnboardingTimetableStep(
                        entries = entries,
                        onUpdateEntry = { updated -> entries = entries.replace(updated) }
                    )
                    else -> OnboardingPreferencesSteps(
                        step = currentStep,
                        mosqueName = mosqueName,
                        placeName = placeName,
                        modeChoice = modeChoice,
                        reminders = reminders,
                        automation = automation,
                        silence = silence,
                        silenceMinutes = silenceMinutes,
                        locationPermissionGranted = state.locationPermissionGranted,
                        backgroundLocationGranted = state.backgroundLocationGranted,
                        finishError = finishError,
                        permissions = permissions,
                        onModeChoiceChange = { modeChoice = it },
                        onRemindersChange = { reminders = it },
                        onAutomationChange = { automation = it },
                        onSilenceChange = { silence = it },
                        onSilenceMinutesChange = { silenceMinutes = it.filter { ch -> ch.isDigit() }.take(2); finishError = null },
                        onDismissError = { finishError = null },
                        onSkipFinish = { skipSetup() }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step > 0) {
                SecondaryButton(
                    stringResource(R.string.onboarding_back),
                    enabled = !saving,
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f)
                )
            }
            PrimaryButton(
                text = if (step == ONBOARDING_STEPS - 1) stringResource(R.string.onboarding_finish)
                else stringResource(R.string.onboarding_continue),
                enabled = !saving,
                onClick = { if (step == ONBOARDING_STEPS - 1) finish() else step += 1 },
                modifier = Modifier.weight(1f)
            )
        }
        if (step < ONBOARDING_STEPS - 1) {
            TextButton(
                enabled = !saving,
                onClick = { skipSetup() },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) { Text(stringResource(R.string.onboarding_skip), color = c.textSecondary) }
        }
    }

    cityPickerTarget?.let { target ->
        OfflineCityPickerDialog(
            onSelect = { city ->
                if (target == "PLACE") {
                    placeName = city.displayLabel
                    placeLatitude = city.latitude.toString()
                    placeLongitude = city.longitude.toString()
                    if (mosqueName.isBlank()) mosqueTimezone = city.timezoneId
                } else {
                    mosqueAddress = city.displayLabel
                    mosqueTimezone = city.timezoneId
                    mosqueLatitude = city.latitude.toString()
                    mosqueLongitude = city.longitude.toString()
                }
                pickedCity = city
                pickedCitySuggestion = city.displayLabel to OfflineCityCatalog.suggestedCalculationFor(city)
                suggestionApplied = false
                finishError = null
                cityPickerTarget = null
            },
            onDismiss = { cityPickerTarget = null }
        )
    }
}

private fun List<ScheduleEntry>.replace(entry: ScheduleEntry): List<ScheduleEntry> =
    (filter { it.prayer != entry.prayer } + entry).sortedBy { it.prayer.ordinal }
