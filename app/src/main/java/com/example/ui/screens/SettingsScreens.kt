package com.example.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AccentPreset
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AnimationSetting
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.GlassSwitch
import com.example.core.design.GlassSwitchRow
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.NumberEntryField
import com.example.core.design.Pill
import com.example.core.design.PrimaryButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SectionTitle
import com.example.core.design.SettingSwitchRow
import com.example.core.design.TextScalePreset
import com.example.core.design.ThemeMode
import com.example.core.time.formatClock
import com.example.data.repository.BackupPreview
import com.example.domain.model.AsrShadowFactor
import com.example.domain.model.CalculationPreset
import com.example.domain.model.CalculationSettings
import com.example.domain.model.HighLatitudeRuleOption
import com.example.domain.model.HijriSettings
import com.example.domain.model.PerPrayerAdjustments
import com.example.domain.model.PrayerName
import com.example.domain.model.ReminderPreference
import com.example.domain.model.ReminderSoundMode
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.components.HijriCalendarCard
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
fun NotificationSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val settings = state.settings
    val activeMosque = state.today?.mosque
    var silenceMinutes by remember(settings.prayerSilenceMinutes) { mutableStateOf(settings.prayerSilenceMinutes.toString()) }
    var silenceError by remember { mutableStateOf<String?>(null) }
    var showCustomSoundError by remember { mutableStateOf<String?>(null) }
    var preferences by remember(activeMosque?.id, state.snapshot.reminderPreferences) {
        mutableStateOf(
            PrayerName.obligatories.map { prayer ->
                state.snapshot.reminderPreferences
                    .firstOrNull { it.mosqueId == activeMosque?.id && it.prayer == prayer }
                    ?: ReminderPreference(mosqueId = activeMosque?.id.orEmpty(), prayer = prayer)
            }
        )
    }

    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val persisted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrDefault(false)
        if (persisted) {
            viewModel.setReminderSound(ReminderSoundMode.CUSTOM_AUDIO, uri.toString())
            showCustomSoundError = null
        } else {
            showCustomSoundError = "Android did not grant persistent access to that audio file. Choose a local file again."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Notifications & Adhan",
            subtitle = "Reminders stay local to this device",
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
                        SettingSwitchRow(
                            title = "Prayer reminders",
                            subtitle = "Adhan and Iqamah notifications for the selected mosque timetable.",
                            checked = settings.remindersEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setRemindersEnabled(enabled)
                                if (enabled) permissions.requestNotifications()
                            }
                        )
                        GlassSwitchRow(
                            title = "Ongoing next-prayer countdown",
                            subtitle = "Keeps a silent status-bar countdown timer to the next prayer time.",
                            checked = settings.ongoingCountdownEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setOngoingCountdownEnabled(enabled)
                                if (enabled) permissions.requestNotifications()
                            },
                            modifier = Modifier.testTag("toggle_ongoing_countdown")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill(if (state.notificationsAllowed) "Notifications allowed" else "Blocked by Android")
                            Spacer(Modifier.width(6.dp))
                            Pill(if (state.adhanChannelEnabled) "Prayer channel on" else "Prayer channel off")
                        }
                        SecondaryButton("Open app notification settings", onClick = permissions.openAppNotificationSettings)
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Reminder sound", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReminderSoundMode.entries.forEach { mode ->
                                GlassFilterChip(
                                    label = mode.title,
                                    selected = settings.reminderSoundMode == mode,
                                    onClick = {
                                        if (mode == ReminderSoundMode.CUSTOM_AUDIO) {
                                            audioLauncher.launch(arrayOf("audio/*"))
                                        } else {
                                            viewModel.setReminderSound(mode, settings.customAdhanUri)
                                        }
                                    }
                                )
                            }
                        }
                        if (settings.reminderSoundMode == ReminderSoundMode.CUSTOM_AUDIO) {
                            Text(
                                if (settings.customAdhanUri == null) {
                                    "No audio file selected yet."
                                } else {
                                    "Custom Adhan file selected and linked directly from your device."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                            TextButton(onClick = { audioLauncher.launch(arrayOf("audio/*")) }) { Text("Choose audio file", color = c.accent) }
                        }
                        showCustomSoundError?.let {
                            ErrorBanner(
                                title = "Audio access issue",
                                message = it,
                                onDismiss = { showCustomSoundError = null }
                            )
                        }
                        SecondaryButton("Test reminder sound", onClick = { viewModel.testReminderSound() })
                        SettingSwitchRow(
                            title = "Spoken announcement",
                            subtitle = "Android can speak the prayer name over alerts when Text-to-Speech is available.",
                            checked = settings.spokenAnnouncementEnabled,
                            onCheckedChange = { viewModel.setSpokenAnnouncements(it) }
                        )
                        SettingSwitchRow(
                            title = "Friday reminders",
                            subtitle = "Includes Khutbah and Jumuah reminders whenever entered in the timetable.",
                            checked = settings.fridayRemindersEnabled,
                            onCheckedChange = { viewModel.setFridayReminders(it) }
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Alarm reliability", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        LabeledValue(
                            "Exact alarms",
                            if (state.exactAlarmAvailable) "Allowed" else "Restricted — alerts may arrive late"
                        )
                        LabeledValue(
                            "Battery optimization",
                            if (state.batteryOptimizationIgnored) "Unrestricted for Namaz Times" else "Android may delay background alerts"
                        )
                        WhyNeededCard(
                            title = "Why exact alarms and battery freedom matter",
                            explanation = "Without exact alarm permission or unrestricted battery, Android batches background work and Adhan alerts can arrive minutes late or be silenced while the screen is off."
                        )
                        SecondaryButton("Allow exact alarms", onClick = permissions.openExactAlarmSettings)
                        SecondaryButton("Battery optimisation settings", onClick = permissions.openBatterySettings)
                        InfoBanner(
                            "Some device makers add extra background limits. The Reliability screen reports everything Android lets the app check."
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Silence during prayer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        val parsedSilence = silenceMinutes.toIntOrNull()
                        val silenceInvalid = parsedSilence == null || parsedSilence !in 1..60
                        SettingSwitchRow(
                            title = "Silence for a short window",
                            subtitle = "Uses Do Not Disturb when access is granted, then restores your previous mode afterwards.",
                            checked = settings.prayerSilenceEnabled,
                            onCheckedChange = { enabled ->
                                val minutes = parsedSilence?.coerceIn(1, 60) ?: 10
                                viewModel.setPrayerSilence(enabled, minutes)
                            }
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberEntryField(
                                label = "Minutes",
                                value = silenceMinutes,
                                onValueChange = {
                                    silenceMinutes = it.filter { char -> char.isDigit() }.take(2)
                                    silenceError = null
                                },
                                isError = silenceInvalid,
                                supportingText = if (silenceInvalid) "Enter 1–60 min" else null,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton("Save minutes", onClick = {
                                if (parsedSilence == null || parsedSilence !in 1..60) {
                                    silenceError = "Enter a duration between 1 and 60 minutes."
                                    return@SecondaryButton
                                }
                                silenceError = null
                                viewModel.setPrayerSilence(settings.prayerSilenceEnabled, parsedSilence)
                            }, modifier = Modifier.weight(1f))
                        }
                        silenceError?.let {
                            ErrorBanner(
                                title = "Invalid duration",
                                message = it,
                                onDismiss = { silenceError = null }
                            )
                        }
                        WhyNeededCard(
                            title = "Why Do Not Disturb access is needed",
                            explanation = "Android only lets an app silence the ringer automatically if Do Not Disturb access is explicitly granted. The app records your previous mode and restores it after your chosen window."
                        )
                        SecondaryButton("Open Do Not Disturb access", onClick = permissions.openDndSettings)
                        SecondaryButton("Restore silence state now", onClick = { viewModel.restoreSilenceNow() })
                    }
                }
            }

            item { SectionTitle("Per-prayer reminders") }
            item {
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
                                        onClick = {
                                            preferences = preferences.map { it.copy(preAdhanMinutes = minutes) }
                                        }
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
                                            color = c.accent
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Adhan", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        GlassSwitch(
                                            checked = preference.adhanEnabled,
                                            onCheckedChange = { enabled ->
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(adhanEnabled = enabled) else it
                                                }
                                            }
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text("Iqamah", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        GlassSwitch(
                                            checked = preference.iqamahEnabled,
                                            onCheckedChange = { enabled ->
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(iqamahEnabled = enabled) else it
                                                }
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
                                                    preferences = preferences.map {
                                                        if (it.prayer == preference.prayer) it.copy(preAdhanMinutes = mins) else it
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GlassOutlinedTextField(
                                            value = preference.preAdhanMinutes?.toString() ?: "",
                                            onValueChange = { raw ->
                                                val value = raw.filter { char -> char.isDigit() }.take(3).toIntOrNull()
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(preAdhanMinutes = value) else it
                                                }
                                            },
                                            label = { Text("Before Adhan (min)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassOutlinedTextField(
                                            value = preference.preIqamahMinutes?.toString() ?: "",
                                            onValueChange = { raw ->
                                                val value = raw.filter { char -> char.isDigit() }.take(3).toIntOrNull()
                                                preferences = preferences.map {
                                                    if (it.prayer == preference.prayer) it.copy(preIqamahMinutes = value) else it
                                                }
                                            },
                                            label = { Text("Before Iqamah (min)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            SecondaryButton("Save per-prayer reminders", onClick = {
                                viewModel.saveReminderPreferences(preferences)
                            })
                        }
                    }
                }
            }

            item {
                SecondaryButton("Rebuild all reminders", onClick = { viewModel.rebuildReminders() })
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
            subtitle = "Monthly Hijri grid & ±2 day crescent adjustment",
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
                    maghribPassed = state.hijri?.usedSunsetBoundary == true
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
fun ReliabilityScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val settings = state.settings
    val lastRebuild = settings.lastSuccessfulRebuildMillis?.let { millis ->
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault()))
    }
    val zone = state.today?.zone ?: ZoneId.systemDefault()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Reminder reliability",
            subtitle = "What Android allows and what it does not",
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
                        Text("Checklist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textPrimary)
                        ChecklistRow("Notifications allowed", state.notificationsAllowed)
                        ChecklistRow("Prayer channel enabled", state.adhanChannelEnabled)
                        ChecklistRow("Exact alarms allowed", state.exactAlarmAvailable)
                        ChecklistRow("Battery unrestricted", state.batteryOptimizationIgnored)
                        ChecklistRow("Background location allowed", state.backgroundLocationGranted)
                        ChecklistRow("Reminders need repair", !settings.remindersNeedRepair)
                        ChecklistRow("Boot receiver registered", true)
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Latest schedule check", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textPrimary)
                        LabeledValue("Result", if (settings.lastRebuildSucceeded) "Succeeded" else "Failed")
                        LabeledValue("Reason", settings.lastRebuildReason.ifBlank { "Not recorded" })
                        LabeledValue("When", lastRebuild ?: "Not yet")
                        LabeledValue("Schedule update #", "${state.today?.scheduleRevision ?: 0}")
                        LabeledValue("Active mosque", state.today?.mosque?.name ?: "Calculated fallback")
                        LabeledValue("Next prayer", state.today?.next?.prayer?.title ?: "None")
                        val next = state.today?.next
                        val use24Hour = LocalUse24HourClock.current
                        if (next != null) {
                            LabeledValue(
                                "Next instant",
                                formatClock(next.instant, zone, use24Hour)
                            )
                        }
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textPrimary)
                        SecondaryButton("Rebuild reminders now", onClick = { viewModel.rebuildReminders() })
                        SecondaryButton("Allow exact alarms", onClick = permissions.openExactAlarmSettings)
                        SecondaryButton("Battery optimisation settings", onClick = permissions.openBatterySettings)
                        SecondaryButton("App notification settings", onClick = permissions.openAppNotificationSettings)
                        SecondaryButton("Request background location", onClick = permissions.requestBackgroundLocation)
                    }
                }
            }
            item {
                val c = LocalAppColors.current
                val diagTimeFormat = remember { DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault()) }
                FrostedCard(modifier = Modifier.testTag("diagnostics_log_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Diagnostics & error log",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Check storage, schedule calculation, and alert health.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            Pill(
                                text = "${state.diagnosticEvents.count { it.isError }} errors",
                                color = if (state.diagnosticEvents.any { it.isError }) c.error else c.accent,
                                background = if (state.diagnosticEvents.any { it.isError }) c.error.copy(alpha = 0.14f) else c.accentSoft
                            )
                        }
                        state.activeErrorBanner?.let { activeErr ->
                            ErrorBanner(
                                title = activeErr.title,
                                message = activeErr.message,
                                actionLabel = activeErr.actionLabel,
                                onAction = if (activeErr.onRetry != null) {
                                    { viewModel.triggerErrorBannerRetry() }
                                } else null,
                                onDismiss = { viewModel.clearErrorBanner() }
                            )
                        }
                        SecondaryButton(
                            "Run self-check",
                            onClick = { viewModel.runDiagnosticsSelfCheck() },
                            modifier = Modifier.testTag("diagnostics_run_self_check")
                        )
                        if (state.diagnosticEvents.isEmpty()) {
                            Text(
                                "No errors or self-check events recorded in this session yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        } else {
                            state.diagnosticEvents.take(8).forEach { event ->
                                val stamp = Instant.ofEpochMilli(event.timestampMillis)
                                    .atZone(zone)
                                    .format(diagTimeFormat)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (event.isError) c.error.copy(alpha = 0.08f) else c.glassSurfaceStrong
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stamp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = c.textSecondary
                                    )
                                    Text(
                                        text = event.area,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (event.isError) c.error else c.accent
                                    )
                                    Text(
                                        text = event.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (event.isError) c.error else c.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                InfoBanner(
                    "If Android restricts background apps on your phone, allowing exact alarms and removing battery limits keeps prayer notifications arriving on time."
                )
            }
        }
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LocalAppColors.current.textPrimary, modifier = Modifier.weight(1f))
        Pill(if (ok) "OK" else "Action needed")
    }
}

@Composable
fun BackupScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRaw by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var localMessage by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.exportBackup()
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: error("Android did not provide write access to this location.")
                stream.bufferedWriter().use { it.write(json) }
            }.onSuccess {
                localError = null
                localMessage = "Backup written to the selected file."
            }.onFailure { err ->
                localMessage = null
                val reason = err.message ?: "The backup file could not be written."
                localError = reason
                viewModel.reportError("Backup", reason)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onSuccess { raw ->
            if (raw.isNullOrBlank()) {
                localMessage = null
                localError = "The selected file was empty."
                viewModel.reportError("Backup", "The selected backup file was empty.")
            } else {
                localError = null
                pendingRaw = raw
                preview = viewModel.previewBackup(raw)
            }
        }.onFailure { err ->
            localMessage = null
            val reason = err.message ?: "The selected file could not be read."
            localError = reason
            viewModel.reportError("Backup", reason)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Backup & restore",
            subtitle = "Your data stays in a file you choose",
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
                        Text("Export", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Saves your places, mosques, timetables, overrides, reminder preferences, prayer history, Qada entries, Quran ledger, and display settings to a private JSON file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        SecondaryButton(
                            "Export backup file",
                            onClick = { exportLauncher.launch("namaz-times-backup.json") },
                            enabled = !state.busy
                        )
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text(
                            "Merge adds imported records beside your existing ones. Replace clears existing data first after creating an automatic local safety backup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        SecondaryButton(
                            "Choose a backup file",
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            enabled = !state.busy
                        )
                    }
                }
            }
            localError?.let { err ->
                item {
                    ErrorBanner(
                        title = "Backup error",
                        message = err,
                        onDismiss = { localError = null }
                    )
                }
            }
            localMessage?.let { item { InfoBanner(it) } }
            item {
                InfoBanner(
                    "Backups are plain JSON stored strictly where you save them; Namaz Times never uploads your files."
                )
            }
        }
    }

    preview?.let { result ->
        GlassAlertDialog(
            onDismissRequest = {
                if (!state.busy) {
                    preview = null
                    pendingRaw = null
                }
            },
            title = { Text(if (result.valid) "Import preview" else "This file cannot be imported", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (result.valid) {
                        LabeledValue("Places", "${result.places}")
                        LabeledValue("Mosques", "${result.mosques}")
                        LabeledValue("Timetables", "${result.schedules}")
                        LabeledValue("Timetable entries", "${result.entries}")
                        LabeledValue("Overrides", "${result.overrides}")
                        LabeledValue("Prayer history", "${result.history}")
                        LabeledValue("Qada records", "${result.qada}")
                        LabeledValue("Quran entries", "${result.quranSessions}")
                        LabeledValue("Settings included", if (result.hasSettings) "Yes" else "No")
                        Text(
                            "Merge keeps existing records. Replace removes them after writing a safety backup.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    } else {
                        result.errors.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = c.textSecondary) }
                    }
                }
            },
            confirmButton = {
                if (result.valid) {
                    TextButton(
                        enabled = !state.busy,
                        onClick = {
                            val raw = pendingRaw ?: return@TextButton
                            viewModel.importBackup(raw, replace = false) { imported ->
                                if (imported.isSuccess) {
                                    preview = null
                                    pendingRaw = null
                                    localError = null
                                    localMessage = "Backup merged."
                                } else {
                                    localMessage = null
                                    localError = imported.exceptionOrNull()?.message ?: "Could not merge backup."
                                }
                            }
                        }
                    ) { Text("Merge", color = c.accent) }
                } else {
                    TextButton(onClick = { preview = null; pendingRaw = null }) { Text("Close", color = c.accent) }
                }
            },
            dismissButton = {
                if (result.valid) {
                    TextButton(
                        enabled = !state.busy,
                        onClick = {
                            val raw = pendingRaw ?: return@TextButton
                            viewModel.importBackup(raw, replace = true) { imported ->
                                if (imported.isSuccess) {
                                    preview = null
                                    pendingRaw = null
                                    localError = null
                                    localMessage = "Backup replaced current records."
                                } else {
                                    localMessage = null
                                    localError = imported.exceptionOrNull()?.message ?: "Could not replace records."
                                }
                            }
                        }
                    ) { Text("Replace", color = c.error) }
                } else {
                    TextButton(onClick = { preview = null; pendingRaw = null }) { Text("Close", color = c.textSecondary) }
                }
            }
        )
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
fun AppearanceScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val use24Hour = LocalUse24HourClock.current
    val bottomPad = LocalContentPadding.current.calculateBottomPadding()
    val currentTheme = ThemeMode.fromPref(state.settings.themeMode)
    val currentAnim = state.settings.animationSetting
    val currentAccent = state.settings.accentPreset
    val currentTextScale = state.settings.textScalePreset
    val startMin = state.settings.scheduledDarkStartMinutes
    val endMin = state.settings.scheduledDarkEndMinutes

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Appearance, text & themes",
            subtitle = "Day/night modes, clock format, accent color & readability",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Live preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accent
                            )
                            Pill(
                                text = "${currentTheme.label} · ${currentTextScale.label} · ${if (use24Hour) "24h" else "12h"}",
                                color = c.accent,
                                background = c.accentSoft
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Fajr · الفجر",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Mosque timetable sample",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    formatClock(5, 18, use24Hour),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary
                                )
                                Pill(
                                    text = "Iqamah ${formatClock(5, 45, use24Hour)}",
                                    color = c.onAccent,
                                    background = c.accent
                                )
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = currentTheme == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setThemeMode(mode.prefValue) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                        .testTag("theme_option_${mode.prefValue}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            currentTheme.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                        AnimatedVisibility(visible = currentTheme == ThemeMode.SCHEDULED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, c.glassBorder),
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                viewModel.setScheduledDarkHours(h * 60 + m, endMin)
                                            },
                                            startMin / 60,
                                            startMin % 60,
                                            use24Hour
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("scheduled_dark_start_button")
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text("Dark starts", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                        Text(
                                            formatClock(startMin / 60, startMin % 60, use24Hour),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.accent
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, c.glassBorder),
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                viewModel.setScheduledDarkHours(startMin, h * 60 + m)
                                            },
                                            endMin / 60,
                                            endMin % 60,
                                            use24Hour
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("scheduled_dark_end_button")
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text("Dark ends", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                        Text(
                                            formatClock(endMin / 60, endMin % 60, use24Hour),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = c.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Accent color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = currentAccent == preset && !state.settings.dynamicColorEnabled
                                val swatchColor = if (c.isDark) preset.darkAccent else preset.lightAccent
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) swatchColor else c.glassBorder),
                                    onClick = {
                                        if (state.settings.dynamicColorEnabled) viewModel.setDynamicColor(false)
                                        viewModel.setAccentPreset(preset)
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                        .testTag("accent_swatch_${preset.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                        Text(
                                            text = preset.label.substringAfter(' '),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) swatchColor else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val dynamicSelected = state.settings.dynamicColorEnabled
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (dynamicSelected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (dynamicSelected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setDynamicColor(true) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 108.dp, minHeight = 48.dp)
                                        .testTag("accent_swatch_wallpaper")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(c.accent)
                                        )
                                        Text(
                                            text = "Wallpaper",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (dynamicSelected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (state.settings.dynamicColorEnabled) {
                            Text(
                                "Material You wallpaper accent is active. Tapping a curated preset switches back cleanly.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Glass depth", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.core.design.GlassDepthPreset.entries.forEach { depth ->
                                val selected = state.settings.glassDepthPreset == depth
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setGlassDepthPreset(depth) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("glass_depth_${depth.key}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            depth.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            state.settings.glassDepthPreset.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Text size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextScalePreset.entries.forEach { scale ->
                                val selected = currentTextScale == scale
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.accentSoft else c.glassSurfaceStrong,
                                    border = BorderStroke(1.dp, if (selected) c.accent else c.glassBorder),
                                    onClick = { viewModel.setTextScalePreset(scale) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("text_scale_${scale.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            scale.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            currentTextScale.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GlassSwitchRow(
                            title = "24-hour clock",
                            subtitle = "Show prayer times across the app, home widgets, notifications, and shared schedules in 24-hour format.",
                            checked = state.settings.use24HourClock,
                            onCheckedChange = { viewModel.setUse24HourClock(it) },
                            modifier = Modifier.testTag("toggle_24h_clock")
                        )
                        GlassSwitchRow(
                            title = "Compact prayer cards",
                            subtitle = "Tighter single-glance rows on Today so all five prayers fit cleanly together.",
                            checked = state.settings.compactPrayerRows,
                            onCheckedChange = { viewModel.setCompactPrayerRows(it) },
                            modifier = Modifier.testTag("toggle_compact_rows")
                        )
                        GlassSwitchRow(
                            title = "Sky-phase ambient gradient",
                            subtitle = "Shifts the backdrop tint gently with Fajr dawn, Dhuhr daylight, Maghrib dusk, and night.",
                            checked = state.settings.skyPhaseBackdropEnabled,
                            onCheckedChange = { viewModel.setSkyPhaseBackdropEnabled(it) },
                            modifier = Modifier.testTag("toggle_sky_phase")
                        )
                        GlassSwitchRow(
                            title = "Islamic geometric header accents",
                            subtitle = "Adds subtle 8-point star filigree ornaments behind screen headers.",
                            checked = state.settings.geometricAccentsEnabled,
                            onCheckedChange = { viewModel.setGeometricAccentsEnabled(it) },
                            modifier = Modifier.testTag("toggle_geometric_accents")
                        )
                        GlassSwitchRow(
                            title = "Warm night tint after Isha",
                            subtitle = "Softens glass surfaces with a warmer low-blue-light tone after Isha until Fajr.",
                            checked = state.settings.warmNightTintEnabled,
                            onCheckedChange = { viewModel.setWarmNightTint(it) },
                            modifier = Modifier.testTag("toggle_warm_night")
                        )
                        GlassSwitchRow(
                            title = "Celestial glass backdrop",
                            subtitle = "Shows subtle orbital arcs and drifting stars behind cards. Turn off for clean flat frost.",
                            checked = state.settings.celestialBackdropEnabled,
                            onCheckedChange = { viewModel.setCelestialBackdrop(it) },
                            modifier = Modifier.testTag("toggle_celestial_backdrop")
                        )
                        GlassSwitchRow(
                            title = "High-contrast sunlight glass",
                            subtitle = "Boosts card opacity, crisp borders, and text contrast for bright outdoor glare.",
                            checked = state.settings.highContrastGlass,
                            onCheckedChange = { viewModel.setHighContrastGlass(it) }
                        )
                        GlassSwitchRow(
                            title = "Haptics",
                            subtitle = "Subtle tactile confirmation when logging a prayer, tapping Tasbih, adding a Ruku, or aligning Qibla.",
                            checked = state.settings.hapticsEnabled,
                            onCheckedChange = { viewModel.setHapticsEnabled(it) }
                        )
                        GlassSwitchRow(
                            title = "Material You dynamic accent",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Optional. Uses your Android wallpaper palette instead of curated presets."
                            } else {
                                "Available on Android 12 and newer."
                            },
                            checked = state.settings.dynamicColorEnabled,
                            onCheckedChange = { viewModel.setDynamicColor(it) },
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        )
                    }
                }
            }

            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Motion & animations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        AnimationSetting.entries.forEach { setting ->
                            val selected = currentAnim == setting
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(role = Role.RadioButton) { viewModel.setAnimationSetting(setting) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { viewModel.setAnimationSetting(setting) },
                                    colors = RadioButtonDefaults.colors(selectedColor = c.accent)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        setting.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = c.textPrimary
                                    )
                                    Text(
                                        setting.description,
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
    }
}

@Composable
private fun WhyNeededCard(title: String, explanation: String) {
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

