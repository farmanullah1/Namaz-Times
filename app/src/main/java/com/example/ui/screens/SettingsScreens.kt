package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassFilterChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.PrimaryButton
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.design.SettingSwitchRow
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel

@Composable
fun LocationSettingsScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val settings = state.settings
    var maxDistance by rememberSaveable(settings.maximumNearestDistanceMeters) { mutableStateOf(settings.maximumNearestDistanceMeters.toInt().toString()) }
    var accuracy by rememberSaveable(settings.accuracyThresholdMeters) { mutableStateOf(settings.accuracyThresholdMeters.toInt().toString()) }
    var dwell by rememberSaveable(settings.dwellSeconds) { mutableStateOf(settings.dwellSeconds.toString()) }
    var margin by rememberSaveable(settings.boundaryMarginMeters) { mutableStateOf(settings.boundaryMarginMeters.toInt().toString()) }
    var fixAge by rememberSaveable(settings.maxFixAgeSeconds) { mutableStateOf(settings.maxFixAgeSeconds.toString()) }
    var selectedHomePlaceId by rememberSaveable(settings.homePlaceId) { mutableStateOf(settings.homePlaceId) }
    var qasrThresholdText by rememberSaveable(settings.qasrThresholdKm) { mutableStateOf(settings.qasrThresholdKm.toString()) }
    var manualTravel by rememberSaveable(settings.manualTravelMode) { mutableStateOf(settings.manualTravelMode) }
    var qasrError by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_location_title),
            subtitle = stringResource(R.string.screen_location_subtitle),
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
                        Text(stringResource(R.string.location_permissions_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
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
                        Text(stringResource(R.string.location_thresholds_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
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
                        }
                        GlassOutlinedTextField(
                            value = fixAge,
                            onValueChange = { fixAge = it.filter { ch -> ch.isDigit() }.take(3); error = null },
                            label = { Text("Max fix age (seconds)") },
                            isError = fixAgeInvalid,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                        PrimaryButton(stringResource(R.string.location_save_thresholds_btn), onClick = {
                            val distance = maxDistance.toDoubleOrNull()
                            val accuracyValue = accuracy.toFloatOrNull()
                            val dwellValue = dwell.toLongOrNull()
                            val marginValue = margin.toDoubleOrNull()
                            val fixAgeValue = fixAge.toLongOrNull()
                            if (distance == null || distance <= 0.0 ||
                                accuracyValue == null || accuracyValue <= 0f ||
                                dwellValue == null || dwellValue < 0L ||
                                marginValue == null || marginValue < 0.0 ||
                                fixAgeValue == null || fixAgeValue <= 0L
                            ) {
                                error = "Distance, GPS accuracy, and max fix age must be greater than zero."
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
                            color = if (qasrStatus.isTraveling) c.accentInk else c.textPrimary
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
                            text = stringResource(R.string.location_save_travel_btn),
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
        ScreenHeader(title = stringResource(R.string.screen_about_title), onBack = onBack)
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
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (expanded) "Hide: $title" else "Why this is needed: $title",
            style = MaterialTheme.typography.labelMedium,
            color = c.accentInk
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
