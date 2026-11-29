package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.OfflineCityPickerDialog
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.core.design.PrimaryButton
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.core.design.SimpleProgressBar
import com.example.core.design.TimeEntryField
import com.example.domain.model.GeoMath
import com.example.domain.model.LocationMode
import com.example.domain.model.MosqueProfile
import com.example.domain.model.OfflineCityCatalog
import com.example.domain.model.PrayerName
import com.example.domain.model.SavedPlace
import com.example.domain.model.ScheduleEntry
import com.example.domain.model.SuggestedCalculation
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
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
    var step by remember { mutableStateOf(0) }

    var placeName by remember { mutableStateOf("") }
    var placeLatitude by remember { mutableStateOf("") }
    var placeLongitude by remember { mutableStateOf("") }

    var mosqueName by remember { mutableStateOf("") }
    var mosqueAddress by remember { mutableStateOf("") }
    var mosqueTimezone by remember { mutableStateOf(ZoneId.systemDefault().id) }
    var mosqueLatitude by remember { mutableStateOf("") }
    var mosqueLongitude by remember { mutableStateOf("") }

    var entries by remember {
        mutableStateOf(PrayerName.obligatories.map { ScheduleEntry(scheduleId = "", prayer = it) })
    }
    var modeChoice by remember { mutableStateOf("MOSQUE") }
    var reminders by remember { mutableStateOf(false) }
    var automation by remember { mutableStateOf(false) }
    var silence by remember { mutableStateOf(false) }
    var silenceMinutes by remember { mutableStateOf("10") }
    var finishError by remember { mutableStateOf<String?>(null) }
    var cityPickerTarget by remember { mutableStateOf<String?>(null) }
    var pickedCitySuggestion by remember { mutableStateOf<Pair<String, SuggestedCalculation>?>(null) }
    var suggestionApplied by remember { mutableStateOf(false) }

    fun finish() {
        val latitude = mosqueLatitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val longitude = mosqueLongitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if ((latitude == null) != (longitude == null)) {
            finishError = "Enter both mosque coordinates, or leave both empty."
            return
        }
        if (latitude != null && (!GeoMath.isValidLatitude(latitude) || !GeoMath.isValidLongitude(longitude!!))) {
            finishError = "Coordinates must be valid latitude and longitude values."
            return
        }
        val placeLat = placeLatitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val placeLon = placeLongitude.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if ((placeLat == null) != (placeLon == null)) {
            finishError = "Enter both place coordinates, or leave both empty."
            return
        }
        if (placeLat != null && (!GeoMath.isValidLatitude(placeLat) || !GeoMath.isValidLongitude(placeLon!!))) {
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
        } else {
            null
        }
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
        } else {
            null
        }
        val mode = if (modeChoice == "AUTO") LocationMode.AUTOMATIC else LocationMode.MANUAL
        val minutes = silenceMinutes.toIntOrNull()?.coerceIn(1, 60) ?: 10
        viewModel.finishOnboarding(
            mosque = mosque,
            place = place,
            scheduleEntries = entries.map { it.copy(scheduleId = "") },
            mode = mode,
            remindersEnabled = reminders,
            automaticSwitching = automation,
            silenceEnabled = silence,
            silenceMinutes = minutes,
            useCalculatedFallback = modeChoice == "CALCULATED"
        )
        onFinish()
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Quick setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Spacer(Modifier.weight(1f))
            Text(
                "Step ${step + 1} of $ONBOARDING_STEPS",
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
                0 -> {
                    Text("Namaz Times", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Text(
                        "A calm, offline prayer companion built around your mosque's own schedule.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                    FrostedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("What makes it trustworthy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                            Text("• Your mosque's timetable always takes priority.", color = c.textPrimary)
                            Text("• Calculated fallback times are always clearly labelled.", color = c.textPrimary)
                            Text("• Unentered Iqamah times stay honestly marked «Not entered».", color = c.textPrimary)
                            Text("• Prayers, Qada, and Quran Rukus reflect only what you record.", color = c.textPrimary)
                            Text("• Completely private: no account, ads, tracking, or internet needed.", color = c.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    InfoBanner(
                        "Skip any step anytime — everything stays editable in More and Places."
                    )
                }

                1 -> {
                    Text("Your place", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Text(
                        "Save a home or work neighborhood so you can link it to your local mosque later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassOutlinedTextField(
                        value = placeName,
                        onValueChange = { placeName = it },
                        label = { Text("Place name") },
                        placeholder = { Text("Home, Defence, Office") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val placeLatInvalid = placeLatitude.isNotBlank() &&
                        (placeLatitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLatitude(it) } ?: true)
                    val placeLonInvalid = placeLongitude.isNotBlank() &&
                        (placeLongitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLongitude(it) } ?: true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassOutlinedTextField(
                            value = placeLatitude,
                            onValueChange = {
                                placeLatitude = it
                                finishError = null
                            },
                            label = { Text("Latitude (optional)") },
                            isError = placeLatInvalid,
                            supportingText = if (placeLatInvalid) { { Text("-90 to 90") } } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GlassOutlinedTextField(
                            value = placeLongitude,
                            onValueChange = {
                                placeLongitude = it
                                finishError = null
                            },
                            label = { Text("Longitude (optional)") },
                            isError = placeLonInvalid,
                            supportingText = if (placeLonInvalid) { { Text("-180 to 180") } } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    state.settings.lastLocation?.let { last ->
                        SecondaryButton("Use last known location", onClick = {
                            placeLatitude = last.latitude.toString()
                            placeLongitude = last.longitude.toString()
                        })
                    }
                    if (!state.locationPermissionGranted) {
                        SecondaryButton("Allow location", onClick = permissions.requestForegroundLocation)
                    }
                    SecondaryButton(
                        text = "Pick offline city",
                        onClick = { cityPickerTarget = "PLACE" },
                        modifier = Modifier.testTag("onboarding_pick_city_button")
                    )
                    pickedCitySuggestion?.let { (cityLabel, suggestion) ->
                        Spacer(Modifier.height(8.dp))
                        SuggestedMethodPromptCard(
                            cityLabel = cityLabel,
                            suggestion = suggestion,
                            applied = suggestionApplied,
                            onApply = {
                                viewModel.applySuggestedCalculationPreset(suggestion.preset, suggestion.asr)
                                suggestionApplied = true
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoBanner("Coordinates are optional. Without them, this place is available for manual selection.")
                }

                2 -> {
                    Text("Your mosque", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Text(
                        "Add your mosque once, then fill in its Adhan and Iqamah times next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassOutlinedTextField(
                        value = mosqueName,
                        onValueChange = { mosqueName = it },
                        label = { Text("Mosque name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassOutlinedTextField(
                        value = mosqueAddress,
                        onValueChange = { mosqueAddress = it },
                        label = { Text("Address / area") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val tzInvalid = mosqueTimezone.isNotBlank() &&
                        runCatching { ZoneId.of(mosqueTimezone.trim()) }.isFailure
                    GlassOutlinedTextField(
                        value = mosqueTimezone,
                        onValueChange = {
                            mosqueTimezone = it
                            finishError = null
                        },
                        label = { Text("Timezone (IANA)") },
                        placeholder = { Text("Asia/Karachi") },
                        isError = tzInvalid,
                        supportingText = if (tzInvalid) { { Text("Invalid IANA timezone") } } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val mosqueLatInvalid = mosqueLatitude.isNotBlank() &&
                        (mosqueLatitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLatitude(it) } ?: true)
                    val mosqueLonInvalid = mosqueLongitude.isNotBlank() &&
                        (mosqueLongitude.trim().toDoubleOrNull()?.let { !GeoMath.isValidLongitude(it) } ?: true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassOutlinedTextField(
                            value = mosqueLatitude,
                            onValueChange = {
                                mosqueLatitude = it
                                finishError = null
                            },
                            label = { Text("Latitude (optional)") },
                            isError = mosqueLatInvalid,
                            supportingText = if (mosqueLatInvalid) { { Text("-90 to 90") } } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GlassOutlinedTextField(
                            value = mosqueLongitude,
                            onValueChange = {
                                mosqueLongitude = it
                                finishError = null
                            },
                            label = { Text("Longitude (optional)") },
                            isError = mosqueLonInvalid,
                            supportingText = if (mosqueLonInvalid) { { Text("-180 to 180") } } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.settings.lastLocation != null && mosqueLatitude.isBlank()) {
                        SecondaryButton("Use last known mosque coordinates", onClick = {
                            val last = state.settings.lastLocation ?: return@SecondaryButton
                            mosqueLatitude = last.latitude.toString()
                            mosqueLongitude = last.longitude.toString()
                        })
                    }
                    SecondaryButton(
                        text = "Pick offline city",
                        onClick = { cityPickerTarget = "MOSQUE" },
                        modifier = Modifier.testTag("onboarding_pick_mosque_city_button")
                    )
                    pickedCitySuggestion?.let { (cityLabel, suggestion) ->
                        Spacer(Modifier.height(8.dp))
                        SuggestedMethodPromptCard(
                            cityLabel = cityLabel,
                            suggestion = suggestion,
                            applied = suggestionApplied,
                            onApply = {
                                viewModel.applySuggestedCalculationPreset(suggestion.preset, suggestion.asr)
                                suggestionApplied = true
                            }
                        )
                    }
                    InfoBanner("Leave the name empty if you only want calculated times for now.")
                }

                3 -> {
                    Text("Mosque timetable", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Text(
                        "Enter 24-hour times. Leave any field empty if not announced yet — blanks never get invented.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    PrayerName.obligatories.forEach { prayer ->
                        val entry = entries.firstOrNull { it.prayer == prayer }
                            ?: ScheduleEntry(scheduleId = "", prayer = prayer)
                        Spacer(Modifier.height(10.dp))
                        Text(prayer.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimeEntryField(
                                label = "Adhan",
                                value = entry.adhan,
                                onValueChange = { value -> entries = entries.replace(entry.copy(adhan = value)) },
                                modifier = Modifier.weight(1f)
                            )
                            TimeEntryField(
                                label = "Iqamah",
                                value = entry.iqamah,
                                onValueChange = { value -> entries = entries.replace(entry.copy(iqamah = value)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (prayer == PrayerName.DHUHR) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimeEntryField(
                                    label = "Khutbah",
                                    value = entry.khutbah,
                                    onValueChange = { value -> entries = entries.replace(entry.copy(khutbah = value)) },
                                    modifier = Modifier.weight(1f)
                                )
                                TimeEntryField(
                                    label = "Jumuah",
                                    value = entry.jumuah,
                                    onValueChange = { value -> entries = entries.replace(entry.copy(jumuah = value)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoBanner("If both Adhan and Iqamah are blank for a prayer, no reminder is created for it.")
                }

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
                        onClick = { modeChoice = "MOSQUE" }
                    )
                    ModeChoiceCard(
                        title = "Automatic place switching",
                        body = "Switch mosques automatically when you arrive inside a saved place boundary. Needs background location.",
                        selected = modeChoice == "AUTO",
                        onClick = { modeChoice = "AUTO" }
                    )
                    ModeChoiceCard(
                        title = "Calculated times (travel)",
                        body = "Show clearly labelled astronomical estimates from your location when away from your local mosque.",
                        selected = modeChoice == "CALCULATED",
                        onClick = { modeChoice = "CALCULATED" }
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
                                reminders = enabled
                                if (enabled) permissions.requestNotifications()
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoBanner(
                        "You can adjust exact alarms, Adhan audio, and battery settings anytime in More."
                    )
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
                                automation = enabled
                                if (enabled) {
                                    if (state.locationPermissionGranted) {
                                        permissions.requestBackgroundLocation()
                                    } else {
                                        permissions.requestForegroundLocation()
                                    }
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LabeledValue("Location permission", if (state.locationPermissionGranted) "Granted" else "Not granted")
                    LabeledValue("Background location", if (state.backgroundLocationGranted) "Granted" else "Not granted")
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
                            onCheckedChange = { silence = it }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val silenceInvalid = silence && (silenceMinutes.toIntOrNull()?.let { it !in 1..60 } ?: true)
                            GlassOutlinedTextField(
                                value = silenceMinutes,
                                onValueChange = {
                                    silenceMinutes = it.filter { ch -> ch.isDigit() }.take(2)
                                    finishError = null
                                },
                                label = { Text("Minutes") },
                                isError = silenceInvalid,
                                supportingText = if (silenceInvalid) { { Text("1–60") } } else null,
                                singleLine = true,
                                modifier = Modifier.width(120.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            SecondaryButton("Open DND access", onClick = permissions.openDndSettings)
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
                    InfoBanner(
                        "The app starts with an empty prayer history and Quran ledger. Both fill only from what you record."
                    )
                    finishError?.let {
                        Spacer(Modifier.height(8.dp))
                        ErrorBanner(
                            title = "Check setup details",
                            message = it,
                            onDismiss = { finishError = null }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { viewModel.completeOnboarding(); onFinish() }) {
                        Text("Skip setup and finish", color = c.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step > 0) {
                SecondaryButton("Back", onClick = { step -= 1 }, modifier = Modifier.weight(1f))
            }
            PrimaryButton(
                text = if (step == ONBOARDING_STEPS - 1) "Finish setup" else "Continue",
                onClick = {
                    if (step == ONBOARDING_STEPS - 1) finish() else step += 1
                },
                modifier = Modifier.weight(1f)
            )
        }
        if (step < ONBOARDING_STEPS - 1) {
            TextButton(
                onClick = { viewModel.completeOnboarding(); onFinish() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Skip for now", color = c.textSecondary) }
        }
    }

    cityPickerTarget?.let { target ->
        OfflineCityPickerDialog(
            onSelect = { city ->
                if (target == "PLACE") {
                    placeName = city.displayLabel
                    placeLatitude = city.latitude.toString()
                    placeLongitude = city.longitude.toString()
                    if (mosqueName.isBlank()) {
                        mosqueTimezone = city.timezoneId
                    }
                } else {
                    mosqueAddress = city.displayLabel
                    mosqueTimezone = city.timezoneId
                    mosqueLatitude = city.latitude.toString()
                    mosqueLongitude = city.longitude.toString()
                }
                pickedCitySuggestion = city.displayLabel to OfflineCityCatalog.suggestedCalculationFor(city)
                suggestionApplied = false
                finishError = null
                cityPickerTarget = null
            },
            onDismiss = { cityPickerTarget = null }
        )
    }
}

@Composable
private fun SuggestedMethodPromptCard(
    cityLabel: String,
    suggestion: SuggestedCalculation,
    applied: Boolean,
    onApply: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${stringResource(R.string.city_suggested_method_title)} · $cityLabel",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            Text(
                text = suggestion.reason,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            if (applied) {
                Text(
                    text = "Applied ${suggestion.preset.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accent,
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
                color = if (selected) c.accent else c.textPrimary
            )
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        }
    }
}

private fun List<ScheduleEntry>.replace(entry: ScheduleEntry): List<ScheduleEntry> =
    (filter { it.prayer != entry.prayer } + entry).sortedBy { it.prayer.ordinal }
