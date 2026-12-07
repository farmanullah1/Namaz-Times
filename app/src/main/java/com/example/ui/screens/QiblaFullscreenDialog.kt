package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.design.AmiriFontFamily
import com.example.core.design.AppLayout
import com.example.core.design.GlassCard
import com.example.core.design.GlassChip
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.time.safeRoundToInt
import com.example.qibla.CelestialSnapshot
import com.example.qibla.CompassAccuracy
import com.example.qibla.QiblaCalculator
import java.util.Locale

@Composable
internal fun QiblaFullscreenDialog(
    bearing: Double,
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
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Qibla · القبلة",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                        Text(
                            "${bearing.safeRoundToInt()}° ${QiblaCalculator.cardinalDirection(bearing)} · ${distanceKm?.takeIf { it.isFinite() }?.let { String.format(Locale.getDefault(), "%,.0f km", it) } ?: ""}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.accentInk
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Exit full-screen compass", tint = c.textPrimary)
                    }
                }

                QiblaCompassCanvas(
                    bearing = bearing,
                    heading = effectiveHeading.toDouble(),
                    pitchDegrees = pitchDegrees,
                    rollDegrees = rollDegrees,
                    showQiblaNeedle = needleActive,
                    isAligned = effectiveGuideMode == CelestialGuideMode.SENSOR && isAligned,
                    isLevel = isLevel,
                    dialHeight = 360.dp,
                    celestial = celestial,
                    showCelestialMarkers = showCelestialMarkers || effectiveGuideMode != CelestialGuideMode.SENSOR
                )

                GlassCard(
                    strong = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (effectiveGuideMode != CelestialGuideMode.SENSOR) {
                                    val refBody = if (effectiveGuideMode == CelestialGuideMode.SUN_TOP) celestial?.sun else celestial?.moon
                                    "${effectiveGuideMode.label} · ${refBody?.azimuthDegrees?.safeRoundToInt() ?: 0}°"
                                } else if (isAligned) "Facing Qibla"
                                else if (!sensorAvailable) "Use True North bearing"
                                else {
                                    val dir = if (((heading - bearing + 360) % 360) > 180) "Turn right" else "Turn left"
                                    "$dir · ${difference?.safeRoundToInt() ?: 0}°"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (effectiveGuideMode == CelestialGuideMode.SENSOR && isAligned) c.success else c.textPrimary
                            )
                            Text(
                                if (effectiveGuideMode != CelestialGuideMode.SENSOR) {
                                    val refBody = if (effectiveGuideMode == CelestialGuideMode.SUN_TOP) celestial?.sun else celestial?.moon
                                    refBody?.directionalCue ?: "Hold phone level and face sky reference"
                                } else if (isLevel) "Phone is level · Heading ${heading.safeRoundToInt()}°"
                                else "Hold phone flat · Heading ${heading.safeRoundToInt()}°",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (effectiveGuideMode == CelestialGuideMode.SENSOR && isLevel) c.success else c.textSecondary
                            )
                        }
                        GlassChip(
                            label = if (effectiveGuideMode == CelestialGuideMode.SENSOR) accuracy.label else effectiveGuideMode.label.substringAfter("by "),
                            selected = effectiveGuideMode != CelestialGuideMode.SENSOR || accuracy == CompassAccuracy.HIGH
                        )
                    }
                }
            }
        }
    }
}
