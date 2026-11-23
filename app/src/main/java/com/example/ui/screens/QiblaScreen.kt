package com.example.ui.screens

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.SectionTitle
import com.example.core.design.SourceChip
import com.example.core.design.SourceKind
import com.example.core.design.TabHeader
import com.example.core.design.rememberUnwrappedAngle
import com.example.core.time.formatClock
import com.example.domain.model.GeoMath
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.qibla.CelestialBearingCalculator
import com.example.qibla.CelestialSnapshot
import com.example.qibla.CompassAccuracy
import com.example.qibla.CompassSensorManager
import com.example.qibla.QiblaCalculator
import com.example.ui.AppUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    state: AppUiState,
    permissions: PermissionActions,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val use24Hour = LocalUse24HourClock.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val compass = remember { CompassSensorManager(context) }
    val heading by compass.headingDegrees.collectAsState()
    val accuracy by compass.accuracy.collectAsState()
    val sensorAvailable by compass.sensorAvailable.collectAsState()
    val pitchDegrees by compass.pitchDegrees.collectAsState()
    val rollDegrees by compass.rollDegrees.collectAsState()

    var fullScreenCompass by remember { mutableStateOf(false) }

    DisposableEffect(compass) {
        compass.start()
        onDispose { compass.stop() }
    }

    val mosque = state.today?.mosque
    val place = state.today?.place
    val lastKnown = state.settings.lastLocation

    var manualLatitudeText by remember { mutableStateOf("") }
    var manualLongitudeText by remember { mutableStateOf("") }
    var manualLatitude by remember { mutableStateOf<Double?>(null) }
    var manualLongitude by remember { mutableStateOf<Double?>(null) }
    var manualError by remember { mutableStateOf<String?>(null) }
    var mapsError by remember { mutableStateOf<String?>(null) }

    val latitude = manualLatitude ?: mosque?.latitude ?: place?.latitude ?: lastKnown?.latitude
    val longitude = manualLongitude ?: mosque?.longitude ?: place?.longitude ?: lastKnown?.longitude

    LaunchedEffect(latitude, longitude) {
        if (latitude != null && longitude != null) {
            compass.updateLocation(latitude, longitude)
        }
    }

    val bearing = if (latitude != null && longitude != null) {
        runCatching { QiblaCalculator.bearingFromTrueNorth(latitude, longitude) }.getOrNull()
    } else null
    val distanceKm = if (latitude != null && longitude != null) {
        runCatching { QiblaCalculator.distanceToKaabaKm(latitude, longitude) }.getOrNull()
    } else null

    val epochMinute by produceState(System.currentTimeMillis() / 60_000L) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis() / 60_000L
        }
    }
    var showCelestialMarkers by remember { mutableStateOf(true) }
    val celestial = remember(latitude, longitude, bearing, epochMinute) {
        if (latitude != null && longitude != null && bearing != null) {
            CelestialBearingCalculator.snapshot(
                latitude = latitude,
                longitude = longitude,
                qiblaBearing = bearing,
                instant = Instant.ofEpochMilli(epochMinute * 60_000L)
            )
        } else {
            null
        }
    }

    val difference = bearing?.let { QiblaCalculator.angularDifference(it, heading.toDouble()) }
    var alignedLocked by remember { mutableStateOf(false) }
    LaunchedEffect(difference, sensorAvailable) {
        val nextLocked = when {
            !sensorAvailable || difference == null -> false
            alignedLocked -> difference <= 6.0
            else -> difference <= 3.0
        }
        if (nextLocked && !alignedLocked && state.settings.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        alignedLocked = nextLocked
    }
    val isAligned = alignedLocked
    val isLevel = sensorAvailable && abs(pitchDegrees) <= 4.5f && abs(rollDegrees) <= 4.5f

    var wasLevel by remember { mutableStateOf(false) }
    LaunchedEffect(isLevel) {
        if (isLevel && !wasLevel && state.settings.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasLevel = isLevel
    }

    val locationSourceLabel = when {
        manualLatitude != null -> "Manual coordinates"
        mosque?.latitude != null -> mosque.name
        place?.latitude != null -> place.displayName
        lastKnown != null -> "Last known location"
        else -> "Not set"
    }
    val locationSourceKind = when {
        manualLatitude != null -> SourceKind.MANUAL
        mosque?.latitude != null -> SourceKind.MOSQUE
        else -> SourceKind.CALCULATED
    }

    val outerBottom = LocalContentPadding.current.calculateBottomPadding()
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    @Composable
    fun CompassHeroCard() {
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (bearing == null) {
                    Text("Location needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Text(
                        "Choose a mosque or saved place with coordinates, allow location, or enter your position below to find Qibla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    SecondaryGlassButton(
                        text = "Use current location",
                        onClick = { permissions.requestForegroundLocation() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qibla_use_location_button")
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${bearing.roundToInt()}°",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (isAligned) c.success else c.accent
                            )
                            Text(
                                "Angle toward Makkah · مكة المكرمة",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = AmiriFontFamily),
                                color = c.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GlassChip(QiblaCalculator.cardinalDirection(bearing), selected = isAligned)
                                IconButton(
                                    onClick = { fullScreenCompass = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("qibla_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "Open full-screen Qibla compass",
                                        tint = c.accent
                                    )
                                }
                            }
                            Text(
                                distanceKm?.let { "%,.0f km to Makkah".format(it) } ?: "",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = c.textSecondary
                            )
                        }
                    }

                    if (sensorAvailable) {
                        val bannerColor by animateColorAsState(
                            targetValue = if (isAligned) c.success.copy(alpha = 0.16f) else c.glassSurfaceStrong,
                            animationSpec = tween(motion.ms(250)),
                            label = "bannerColor"
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bannerColor,
                            border = BorderStroke(1.dp, if (isAligned) c.success else c.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isAligned) Icons.Default.CheckCircle else Icons.Default.Explore,
                                    contentDescription = null,
                                    tint = if (isAligned) c.success else c.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (isAligned) "Facing Qibla"
                                        else {
                                            val turnDirection = if (((heading - bearing + 360) % 360) > 180) "Turn right" else "Turn left"
                                            "$turnDirection · ${difference?.roundToInt()}° to go"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isAligned) c.success else c.textPrimary
                                    )
                                    Text(
                                        buildString {
                                            append(if (isAligned) "Center bubble level keeps reading steady" else "Phone heading ${heading.roundToInt()}° · Qibla ${bearing.roundToInt()}°")
                                            if (!isLevel) append(" · Hold phone flat")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        ErrorBanner(
                            title = "Compass sensor unavailable",
                            message = "This device has no magnetometer sensor. Face ${bearing.roundToInt()}° from true north.",
                            isWarningOnly = true
                        )
                    }

                    QiblaCompassCanvas(
                        bearing = bearing,
                        heading = heading.toDouble(),
                        pitchDegrees = pitchDegrees,
                        rollDegrees = rollDegrees,
                        hasSensor = sensorAvailable,
                        isAligned = isAligned,
                        isLevel = isLevel,
                        dialHeight = 290.dp,
                        celestial = celestial,
                        showCelestialMarkers = showCelestialMarkers
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LabeledValue("Facing", "${heading.roundToInt()}°")
                        LabeledValue("Turn", "${difference?.roundToInt() ?: 0}°")
                        LabeledValue("Tilt", if (isLevel) "Level" else "Hold flat", valueColor = if (isLevel) c.success else c.textPrimary)
                        LabeledValue("Compass", accuracy.label)
                    }
                }
            }
        }
    }

    @Composable
    fun CoordinatesAndCalibrationSection() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (sensorAvailable && (accuracy == CompassAccuracy.LOW || accuracy == CompassAccuracy.MODERATE)) {
                CalibrationGuidanceCard(accuracy = accuracy)
            }

            FrostedCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Your location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        SourceChip(
                            kind = locationSourceKind,
                            label = locationSourceLabel,
                            icon = if (mosque?.latitude != null) Icons.Outlined.Mosque else Icons.Filled.LocationOn
                        )
                    }
                    if (latitude != null && longitude != null) {
                        LabeledValue("Coordinates", String.format("%.5f, %.5f", latitude, longitude))
                    }
                    if (lastKnown != null) {
                        val localDateTime = Instant.ofEpochMilli(lastKnown.timestampMillis).atZone(ZoneId.systemDefault())
                        val dayStr = localDateTime.format(DateTimeFormatter.ofPattern("d MMM"))
                        val clockStr = formatClock(localDateTime.toLocalTime(), use24Hour)
                        Text(
                            "Last GPS check $dayStr, $clockStr · within ${lastKnown.accuracyMeters.roundToInt()} m",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                    SecondaryGlassButton("Update location", onClick = { permissions.requestForegroundLocation() }, modifier = Modifier.fillMaxWidth())
                    val latParsed = manualLatitudeText.trim().toDoubleOrNull()
                    val lonParsed = manualLongitudeText.trim().toDoubleOrNull()
                    val latInvalid = (manualLatitudeText.isNotBlank() && (latParsed == null || !GeoMath.isValidLatitude(latParsed))) ||
                        (manualError != null && manualLatitudeText.isBlank())
                    val lonInvalid = (manualLongitudeText.isNotBlank() && (lonParsed == null || !GeoMath.isValidLongitude(lonParsed))) ||
                        (manualError != null && manualLongitudeText.isBlank())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassOutlinedTextField(
                            value = manualLatitudeText,
                            onValueChange = {
                                manualLatitudeText = it
                                manualError = null
                            },
                            label = { Text("Latitude") },
                            isError = latInvalid,
                            supportingText = if (latInvalid) { { Text("-90 to 90") } } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GlassOutlinedTextField(
                            value = manualLongitudeText,
                            onValueChange = {
                                manualLongitudeText = it
                                manualError = null
                            },
                            label = { Text("Longitude") },
                            isError = lonInvalid,
                            supportingText = if (lonInvalid) { { Text("-180 to 180") } } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    manualError?.let { msg ->
                        ErrorBanner(
                            title = "Invalid coordinates",
                            message = msg,
                            onDismiss = { manualError = null }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryGlassButton(
                            text = "Use coordinates",
                            onClick = {
                                val lat = manualLatitudeText.trim().toDoubleOrNull()
                                val lon = manualLongitudeText.trim().toDoubleOrNull()
                                if (lat == null || lon == null) {
                                    manualError = "Enter both latitude and longitude numbers."
                                    return@SecondaryGlassButton
                                }
                                if (!GeoMath.isValidLatitude(lat) || !GeoMath.isValidLongitude(lon)) {
                                    manualError = "Latitude must be -90..90 and longitude -180..180."
                                    return@SecondaryGlassButton
                                }
                                manualLatitude = lat
                                manualLongitude = lon
                                manualError = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("qibla_apply_coords_button")
                        )
                        SecondaryGlassButton("Clear", onClick = {
                            manualLatitude = null
                            manualLongitude = null
                            manualLatitudeText = ""
                            manualLongitudeText = ""
                            manualError = null
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (bearing != null) {
                SecondaryGlassButton(
                    text = "Open Kaaba in Maps",
                    onClick = {
                        val uri = Uri.parse(
                            "geo:${QiblaCalculator.KAABA_LATITUDE},${QiblaCalculator.KAABA_LONGITUDE}" +
                                "?q=${QiblaCalculator.KAABA_LATITUDE},${QiblaCalculator.KAABA_LONGITUDE}(Holy+Kaaba)"
                        )
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            .onSuccess { mapsError = null }
                            .onFailure {
                                mapsError = "No maps application is available on this device to open coordinates."
                            }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_open_maps_button")
                )
                mapsError?.let { msg ->
                    ErrorBanner(
                        title = "Could not open Maps",
                        message = msg,
                        onDismiss = { mapsError = null }
                    )
                }
            }

            InfoBanner(
                "Lay your phone flat until the center bubble glows, and stay clear of magnets or metal tables for steady direction."
            )
        }
    }

    if (isCompact) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                top = topStatus + AppLayout.TopHeaderGap,
                bottom = outerBottom + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                TabHeader(
                    title = "Qibla",
                    arabicTitle = "القبلة",
                    subtitle = "Direction to the Kaaba"
                )
            }
            item { CompassHeroCard() }
            celestial?.let { snap ->
                item {
                    CelestialQiblaCard(
                        snapshot = snap,
                        showMarkers = showCelestialMarkers,
                        onToggleMarkers = { showCelestialMarkers = !showCelestialMarkers },
                        lowSensorTrust = !sensorAvailable || accuracy == CompassAccuracy.LOW
                    )
                }
            }
            item { CoordinatesAndCalibrationSection() }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = AppLayout.ScreenMargin,
                    end = AppLayout.ScreenMargin,
                    top = topStatus + AppLayout.TopHeaderGap
                ),
            horizontalArrangement = Arrangement.spacedBy(AppLayout.ScreenMargin)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                TabHeader(
                    title = "Qibla",
                    arabicTitle = "القبلة",
                    subtitle = "Direction to the Kaaba"
                )
                CompassHeroCard()
                celestial?.let { snap ->
                    CelestialQiblaCard(
                        snapshot = snap,
                        showMarkers = showCelestialMarkers,
                        onToggleMarkers = { showCelestialMarkers = !showCelestialMarkers },
                        lowSensorTrust = !sensorAvailable || accuracy == CompassAccuracy.LOW
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = outerBottom + AppLayout.BottomClearance),
                verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
            ) {
                SectionTitle("Location & calibration", Modifier.padding(top = 0.dp))
                CoordinatesAndCalibrationSection()
            }
        }
    }

    if (fullScreenCompass && bearing != null) {
        Dialog(
            onDismissRequest = { fullScreenCompass = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BackHandler { fullScreenCompass = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(AppLayout.ScreenMargin)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Qibla · القبلة",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Text(
                                "${bearing.roundToInt()}° ${QiblaCalculator.cardinalDirection(bearing)} · ${distanceKm?.let { "%,.0f km".format(it) } ?: ""}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = c.accent
                            )
                        }
                        IconButton(
                            onClick = { fullScreenCompass = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Exit full-screen compass", tint = c.textPrimary)
                        }
                    }

                    QiblaCompassCanvas(
                        bearing = bearing,
                        heading = heading.toDouble(),
                        pitchDegrees = pitchDegrees,
                        rollDegrees = rollDegrees,
                        hasSensor = sensorAvailable,
                        isAligned = isAligned,
                        isLevel = isLevel,
                        dialHeight = 360.dp,
                        celestial = celestial,
                        showCelestialMarkers = showCelestialMarkers
                    )

                    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    if (isAligned) "Facing Qibla"
                                    else if (!sensorAvailable) "Use True North bearing"
                                    else {
                                        val dir = if (((heading - bearing + 360) % 360) > 180) "Turn right" else "Turn left"
                                        "$dir · ${difference?.roundToInt()}°"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isAligned) c.success else c.textPrimary
                                )
                                Text(
                                    if (isLevel) "Phone is level · Heading ${heading.roundToInt()}°"
                                    else "Hold phone flat · Heading ${heading.roundToInt()}°",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isLevel) c.success else c.textSecondary
                                )
                            }
                            GlassChip(
                                label = accuracy.label,
                                selected = accuracy == CompassAccuracy.HIGH
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationGuidanceCard(accuracy: CompassAccuracy) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CompassCalibration,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Calibrate compass",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
            }
            Text(
                "Signal strength is ${accuracy.label.lowercase()}:",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("1. Move the phone gently in a figure-8 motion 3–5 times.", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                Text("2. Keep the phone flat while pointing toward Makkah.", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                Text("3. Step away from magnetic cases or metal tables.", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
            }
        }
    }
}

@Composable
private fun CelestialQiblaCard(
    snapshot: CelestialSnapshot,
    showMarkers: Boolean,
    onToggleMarkers: () -> Unit,
    lowSensorTrust: Boolean
) {
    val c = LocalAppColors.current
    FrostedCard(modifier = Modifier.testTag("qibla_celestial_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Sun & Moon sky reference",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        "Astronomical azimuth fallback when indoor metal distorts the compass",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
                GlassChip(
                    label = if (showMarkers) "On dial" else "Hidden",
                    selected = showMarkers,
                    onClick = onToggleMarkers
                )
            }
            if (lowSensorTrust) {
                InfoBanner(
                    "Compass signal is weak or absent — look toward the Sun or Moon below and apply the turn cue to face Qibla.",
                    isWarning = true
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.glassSurfaceStrong,
                border = BorderStroke(1.dp, c.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "☀ Sun · ${snapshot.sun.azimuthDegrees.roundToInt()}°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent
                        )
                        Text(
                            snapshot.sun.horizonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (snapshot.sun.isAboveHorizon) c.success else c.textSecondary
                        )
                    }
                    Text(
                        snapshot.sun.directionalCue,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textPrimary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.glassSurfaceStrong,
                border = BorderStroke(1.dp, c.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "☽ Moon · ${snapshot.moon.azimuthDegrees.roundToInt()}°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            snapshot.moon.horizonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (snapshot.moon.isAboveHorizon) c.success else c.textSecondary
                        )
                    }
                    Text(
                        snapshot.moon.directionalCue,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun QiblaCompassCanvas(
    bearing: Double,
    heading: Double,
    pitchDegrees: Float,
    rollDegrees: Float,
    hasSensor: Boolean,
    isAligned: Boolean,
    isLevel: Boolean,
    dialHeight: Dp = 290.dp,
    celestial: CelestialSnapshot? = null,
    showCelestialMarkers: Boolean = true
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val unwrappedHeading = rememberUnwrappedAngle(heading.toFloat())
    val animatedHeading by animateFloatAsState(
        targetValue = unwrappedHeading,
        animationSpec = if (motion.reduced) snap() else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "compassHeading"
    )
    val unwrappedQibla = rememberUnwrappedAngle((bearing - heading).toFloat())
    val animatedQibla by animateFloatAsState(
        targetValue = unwrappedQibla,
        animationSpec = if (motion.reduced) snap() else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "qiblaAngle"
    )

    val cardinalPaint = remember(c.textPrimary, c.accent) {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(dialHeight)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 20.dp.toPx()

            if (isAligned) {
                drawCircle(
                    color = c.success.copy(alpha = 0.16f),
                    radius = radius + 14.dp.toPx(),
                    center = center
                )
            }

            drawCircle(
                color = if (isAligned) c.success else c.glassBorder,
                radius = radius,
                center = center,
                style = Stroke(width = if (isAligned) 3.5.dp.toPx() else 2.dp.toPx())
            )

            drawCircle(
                color = c.glassBorder.copy(alpha = 0.35f),
                radius = radius * 0.72f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            rotate(degrees = -animatedHeading, pivot = center) {
                for (deg in 0 until 360 step 5) {
                    val isMajor = deg % 30 == 0
                    val isCardinal = deg % 90 == 0
                    val tickLength = when {
                        isCardinal -> 14.dp.toPx()
                        isMajor -> 9.dp.toPx()
                        else -> 4.dp.toPx()
                    }
                    val tickColor = when {
                        deg == 0 -> c.accent
                        isCardinal -> c.textPrimary.copy(alpha = 0.75f)
                        isMajor -> c.textSecondary.copy(alpha = 0.6f)
                        else -> c.textSecondary.copy(alpha = 0.25f)
                    }
                    val strokeWidth = when {
                        deg == 0 -> 3.dp.toPx()
                        isCardinal -> 2.dp.toPx()
                        else -> 1.dp.toPx()
                    }
                    rotate(degrees = deg.toFloat(), pivot = center) {
                        drawLine(
                            color = tickColor,
                            start = Offset(center.x, center.y - radius),
                            end = Offset(center.x, center.y - radius + tickLength),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }
                val labelRadius = radius * 0.80f
                val textSizePx = 12.dp.toPx()
                cardinalPaint.textSize = textSizePx
                val yAdjust = textSizePx * 0.36f
                listOf(
                    0f to ("N" to c.accent),
                    90f to ("E" to c.textSecondary),
                    180f to ("S" to c.textSecondary),
                    270f to ("W" to c.textSecondary)
                ).forEach { (angle, pair) ->
                    val (letter, color) = pair
                    rotate(degrees = angle, pivot = center) {
                        cardinalPaint.color = color.toArgb()
                        drawContext.canvas.nativeCanvas.drawText(
                            letter,
                            center.x,
                            center.y - labelRadius + yAdjust,
                            cardinalPaint
                        )
                    }
                }
                if (showCelestialMarkers && celestial != null) {
                    val markerRadius = radius * 0.91f
                    cardinalPaint.textSize = 14.dp.toPx()
                    if (celestial.sun.isAboveHorizon) {
                        rotate(degrees = celestial.sun.azimuthDegrees.toFloat(), pivot = center) {
                            cardinalPaint.color = c.accent.toArgb()
                            drawContext.canvas.nativeCanvas.drawText(
                                "☀",
                                center.x,
                                center.y - markerRadius + 4.dp.toPx(),
                                cardinalPaint
                            )
                        }
                    }
                    if (celestial.moon.isAboveHorizon) {
                        rotate(degrees = celestial.moon.azimuthDegrees.toFloat(), pivot = center) {
                            cardinalPaint.color = c.textPrimary.toArgb()
                            drawContext.canvas.nativeCanvas.drawText(
                                "☽",
                                center.x,
                                center.y - markerRadius + 4.dp.toPx(),
                                cardinalPaint
                            )
                        }
                    }
                }
            }

            if (hasSensor) {
                rotate(degrees = animatedQibla, pivot = center) {
                    val needleLength = radius * 0.76f
                    val needleTip = Offset(center.x, center.y - needleLength)
                    val needleColor = if (isAligned) c.success else c.accent

                    drawLine(
                        color = needleColor.copy(alpha = 0.35f),
                        start = center,
                        end = needleTip,
                        strokeWidth = if (isAligned) 14.dp.toPx() else 10.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = needleColor,
                        start = center,
                        end = needleTip,
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val cubeSize = 22.dp.toPx()
                    val cubeLeft = needleTip.x - cubeSize / 2f
                    val cubeTop = needleTip.y - cubeSize / 2f

                    drawCircle(
                        color = needleColor.copy(alpha = 0.45f),
                        radius = cubeSize * 0.9f,
                        center = needleTip
                    )
                    drawRoundRect(
                        color = Color(0xFF1A1817),
                        topLeft = Offset(cubeLeft, cubeTop),
                        size = Size(cubeSize, cubeSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = c.accent.copy(alpha = 0.85f),
                        topLeft = Offset(cubeLeft, cubeTop),
                        size = Size(cubeSize, cubeSize),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawRect(
                        color = c.accent,
                        topLeft = Offset(cubeLeft, cubeTop + cubeSize * 0.22f),
                        size = Size(cubeSize, cubeSize * 0.20f)
                    )
                }
            }

            // Interactive Tilt Bubble Level Reticle at compass center
            val levelRadius = 24.dp.toPx()
            val maxTiltDeg = 20f
            val clampedRoll = (rollDegrees / maxTiltDeg).coerceIn(-1f, 1f)
            val clampedPitch = (-pitchDegrees / maxTiltDeg).coerceIn(-1f, 1f)
            val bubbleOffset = Offset(
                x = center.x + clampedRoll * (levelRadius - 7.dp.toPx()),
                y = center.y + clampedPitch * (levelRadius - 7.dp.toPx())
            )
            drawCircle(
                color = c.glassSurfaceStrong,
                radius = levelRadius,
                center = center
            )
            drawCircle(
                color = if (isLevel) c.success else c.glassBorder,
                radius = levelRadius,
                center = center,
                style = Stroke(width = if (isLevel) 2.dp.toPx() else 1.2.dp.toPx())
            )
            drawCircle(
                color = (if (isLevel) c.success else c.accent).copy(alpha = 0.35f),
                radius = 9.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = if (isLevel) c.success else c.accent,
                radius = 6.dp.toPx(),
                center = bubbleOffset
            )
        }
    }
}
