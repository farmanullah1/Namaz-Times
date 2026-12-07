package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.AmiriFontFamily
import com.example.core.design.ErrorBanner
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.SecondaryGlassButton
import com.example.core.time.safeRoundToInt
import com.example.qibla.CelestialSnapshot
import com.example.qibla.CompassAccuracy
import com.example.qibla.QiblaCalculator
import java.util.Locale

@Composable
internal fun QiblaHeroCompassCard(
    bearing: Double?,
    distanceKm: Double?,
    heading: Float,
    effectiveHeading: Float,
    difference: Double?,
    pitchDegrees: Float,
    rollDegrees: Float,
    needleActive: Boolean,
    isAligned: Boolean,
    isLevel: Boolean,
    sensorAvailable: Boolean,
    accuracy: CompassAccuracy,
    celestial: CelestialSnapshot?,
    showCelestialMarkers: Boolean,
    effectiveGuideMode: CelestialGuideMode,
    onRequestLocation: () -> Unit,
    onOpenFullscreen: () -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current

    GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (bearing == null) {
                Text(
                    "Location needed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    "Choose a mosque or saved place with coordinates, allow location, or enter your position below to find Qibla.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                SecondaryGlassButton(
                    text = "Use current location",
                    onClick = onRequestLocation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_use_location_button")
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${bearing.safeRoundToInt()}°",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isAligned) c.success else c.accentInk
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
                                onClick = onOpenFullscreen,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("qibla_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = "Open full-screen Qibla compass",
                                    tint = c.accentInk
                                )
                            }
                        }
                        Text(
                            distanceKm?.takeIf { it.isFinite() }?.let { String.format(Locale.getDefault(), "%,.0f km to Makkah", it) } ?: "",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.textSecondary
                        )
                    }
                }

                if (effectiveGuideMode != CelestialGuideMode.SENSOR) {
                    val refBody = if (effectiveGuideMode == CelestialGuideMode.SUN_TOP) celestial?.sun else celestial?.moon
                    InfoBanner(
                        text = "${effectiveGuideMode.label} active: aim top of phone toward ${refBody?.name ?: "sky marker"} " +
                            "(${refBody?.azimuthDegrees?.safeRoundToInt() ?: 0}°). ${refBody?.directionalCue.orEmpty()}."
                    )
                } else if (sensorAvailable) {
                    val bannerColor by animateColorAsState(
                        targetValue = if (isAligned) c.success.copy(alpha = 0.16f) else c.glassSurfaceStrong,
                        animationSpec = tween(motion.ms(250)),
                        label = "bannerColor"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bannerColor,
                        border = BorderStroke(1.dp, if (isAligned) c.success else c.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("qibla_alignment_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isAligned) Icons.Default.CheckCircle else Icons.Default.Explore,
                                contentDescription = null,
                                tint = if (isAligned) c.success else c.accentInk,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (isAligned) "Facing Qibla"
                                    else {
                                        val turnDirection = if (((heading - bearing + 360) % 360) > 180) "Turn right" else "Turn left"
                                        "$turnDirection · ${difference?.safeRoundToInt() ?: 0}° to go"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isAligned) c.success else c.textPrimary
                                )
                                Text(
                                    buildString {
                                        append(if (isAligned) "Center bubble level keeps reading steady" else "Phone heading ${heading.safeRoundToInt()}° · Qibla ${bearing.safeRoundToInt()}°")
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
                        message = "This device has no magnetometer sensor. Use Point dial by Sun/Moon below or face ${bearing.safeRoundToInt()}° from true north.",
                        isWarningOnly = true
                    )
                }

                QiblaCompassCanvas(
                    bearing = bearing,
                    heading = effectiveHeading.toDouble(),
                    pitchDegrees = pitchDegrees,
                    rollDegrees = rollDegrees,
                    showQiblaNeedle = needleActive,
                    isAligned = effectiveGuideMode == CelestialGuideMode.SENSOR && isAligned,
                    isLevel = isLevel,
                    dialHeight = 290.dp,
                    celestial = celestial,
                    showCelestialMarkers = showCelestialMarkers || effectiveGuideMode != CelestialGuideMode.SENSOR
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LabeledValue("Facing", "${heading.safeRoundToInt()}°", modifier = Modifier.weight(1f))
                        LabeledValue("Turn", "${difference?.safeRoundToInt() ?: 0}°", modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LabeledValue(
                            "Tilt",
                            if (isLevel) "Level" else "Hold flat",
                            valueColor = if (isLevel) c.success else c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledValue("Compass", accuracy.label, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
