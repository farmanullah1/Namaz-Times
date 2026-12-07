package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.core.design.AppLayout
import com.example.core.design.SectionTitle
import com.example.core.design.SourceKind
import com.example.core.design.TabHeader
import com.example.domain.model.GeoMath
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.qibla.CelestialBearingCalculator
import com.example.qibla.CompassAccuracy
import com.example.qibla.CompassSensorManager
import com.example.qibla.QiblaCalculator
import com.example.ui.AppUiState
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.math.abs

@Composable
fun QiblaScreen(
    state: AppUiState,
    permissions: PermissionActions,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    compassOverride: CompassSensorManager? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val compass = compassOverride ?: remember { CompassSensorManager(context) }
    val heading by compass.headingDegrees.collectAsState()
    val accuracy by compass.accuracy.collectAsState()
    val sensorAvailable by compass.sensorAvailable.collectAsState()
    val pitchDegrees by compass.pitchDegrees.collectAsState()
    val rollDegrees by compass.rollDegrees.collectAsState()

    var fullScreenCompass by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(compass, lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            compass.start()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> compass.start()
                Lifecycle.Event.ON_STOP -> compass.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            compass.stop()
        }
    }

    val mosque = state.today?.mosque
    val place = state.today?.place
    val lastKnown = state.settings.lastLocation

    var manualLatitudeText by rememberSaveable { mutableStateOf("") }
    var manualLongitudeText by rememberSaveable { mutableStateOf("") }
    var manualLatitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var manualLongitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var manualError by rememberSaveable { mutableStateOf<String?>(null) }
    var mapsError by rememberSaveable { mutableStateOf<String?>(null) }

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

    val epochMinute by produceState(System.currentTimeMillis() / 60_000L, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = System.currentTimeMillis() / 60_000L
                delay(30_000L)
            }
        }
    }
    var showCelestialMarkers by rememberSaveable { mutableStateOf(true) }
    var guideMode by rememberSaveable { mutableStateOf(CelestialGuideMode.SENSOR) }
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
    val effectiveGuideMode = if (celestial == null) CelestialGuideMode.SENSOR else guideMode
    val effectiveHeading = when (effectiveGuideMode) {
        CelestialGuideMode.SUN_TOP -> celestial?.sun?.azimuthDegrees?.toFloat() ?: heading
        CelestialGuideMode.MOON_TOP -> celestial?.moon?.azimuthDegrees?.toFloat() ?: heading
        CelestialGuideMode.SENSOR -> heading
    }
    val needleActive = sensorAvailable || effectiveGuideMode != CelestialGuideMode.SENSOR
    val difference = bearing?.let { QiblaCalculator.angularDifference(it, effectiveHeading.toDouble()) }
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
        QiblaHeroCompassCard(
            bearing = bearing,
            distanceKm = distanceKm,
            heading = heading,
            effectiveHeading = effectiveHeading,
            difference = difference,
            pitchDegrees = pitchDegrees,
            rollDegrees = rollDegrees,
            needleActive = needleActive,
            isAligned = isAligned,
            isLevel = isLevel,
            sensorAvailable = sensorAvailable,
            accuracy = accuracy,
            celestial = celestial,
            showCelestialMarkers = showCelestialMarkers,
            effectiveGuideMode = effectiveGuideMode,
            onRequestLocation = { permissions.requestForegroundLocation() },
            onOpenFullscreen = { fullScreenCompass = true }
        )
    }

    @Composable
    fun CoordinatesAndCalibrationSection() {
        QiblaLocationCalibrationSection(
            sensorAvailable = sensorAvailable,
            accuracy = accuracy,
            mosque = mosque,
            locationSourceKind = locationSourceKind,
            locationSourceLabel = locationSourceLabel,
            latitude = latitude,
            longitude = longitude,
            lastKnown = lastKnown,
            manualLatitudeText = manualLatitudeText,
            manualLongitudeText = manualLongitudeText,
            manualError = manualError,
            mapsError = mapsError,
            bearing = bearing,
            onRequestLocation = { permissions.requestForegroundLocation() },
            onManualLatitudeChange = {
                manualLatitudeText = it
                manualError = null
            },
            onManualLongitudeChange = {
                manualLongitudeText = it
                manualError = null
            },
            onDismissManualError = { manualError = null },
            onApplyManualCoordinates = {
                val lat = manualLatitudeText.trim().toDoubleOrNull()
                val lon = manualLongitudeText.trim().toDoubleOrNull()
                if (lat == null || lon == null) {
                    manualError = "Enter both latitude and longitude numbers."
                    return@QiblaLocationCalibrationSection
                }
                if (!GeoMath.isValidLatitude(lat) || !GeoMath.isValidLongitude(lon)) {
                    manualError = "Latitude must be -90..90 and longitude -180..180."
                    return@QiblaLocationCalibrationSection
                }
                manualLatitude = lat
                manualLongitude = lon
                manualError = null
            },
            onClearManualCoordinates = {
                manualLatitude = null
                manualLongitude = null
                manualLatitudeText = ""
                manualLongitudeText = ""
                manualError = null
            },
            onMapsErrorChange = { mapsError = it }
        )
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
                    title = stringResource(R.string.nav_qibla),
                    arabicTitle = "القبلة",
                    subtitle = stringResource(R.string.tab_qibla_subtitle)
                )
            }
            item { CompassHeroCard() }
            celestial?.let { snap ->
                item {
                    CelestialQiblaCard(
                        snapshot = snap,
                        showMarkers = showCelestialMarkers,
                        onToggleMarkers = { showCelestialMarkers = !showCelestialMarkers },
                        guideMode = effectiveGuideMode,
                        onSelectGuideMode = { guideMode = it },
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
                    title = stringResource(R.string.nav_qibla),
                    arabicTitle = "القبلة",
                    subtitle = stringResource(R.string.tab_qibla_subtitle)
                )
                CompassHeroCard()
                celestial?.let { snap ->
                    CelestialQiblaCard(
                        snapshot = snap,
                        showMarkers = showCelestialMarkers,
                        onToggleMarkers = { showCelestialMarkers = !showCelestialMarkers },
                        guideMode = effectiveGuideMode,
                        onSelectGuideMode = { guideMode = it },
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
        QiblaFullscreenDialog(
            bearing = bearing,
            distanceKm = distanceKm,
            heading = heading,
            effectiveHeading = effectiveHeading,
            difference = difference,
            pitchDegrees = pitchDegrees,
            rollDegrees = rollDegrees,
            needleActive = needleActive,
            isAligned = isAligned,
            isLevel = isLevel,
            sensorAvailable = sensorAvailable,
            accuracy = accuracy,
            celestial = celestial,
            showCelestialMarkers = showCelestialMarkers,
            effectiveGuideMode = effectiveGuideMode,
            onDismiss = { fullScreenCompass = false }
        )
    }
}
