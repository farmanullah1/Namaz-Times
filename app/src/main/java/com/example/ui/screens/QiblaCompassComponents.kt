package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.design.FrostedCard
import com.example.core.design.GlassChip
import com.example.core.design.InfoBanner
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.rememberUnwrappedAngle
import com.example.core.time.safeRoundToInt
import com.example.qibla.CelestialSnapshot
import com.example.qibla.CompassAccuracy
import java.util.Locale

internal enum class CelestialGuideMode(val label: String) {
    SENSOR("Compass"),
    SUN_TOP("Point dial by Sun"),
    MOON_TOP("Point dial by Moon")
}

@Composable
internal fun CalibrationGuidanceCard(accuracy: CompassAccuracy) {
    val c = LocalAppColors.current
    FrostedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CompassCalibration,
                    contentDescription = null,
                    tint = c.accentInk,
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
                "Signal strength is ${accuracy.label.lowercase(Locale.getDefault())}:",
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
internal fun CelestialQiblaCard(
    snapshot: CelestialSnapshot,
    showMarkers: Boolean,
    onToggleMarkers: () -> Unit,
    guideMode: CelestialGuideMode,
    onSelectGuideMode: (CelestialGuideMode) -> Unit,
    lowSensorTrust: Boolean
) {
    val c = LocalAppColors.current
    FrostedCard(modifier = Modifier.testTag("qibla_celestial_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    "Compass signal is weak or absent — look toward the Sun or Moon below or lock the dial top to Sun/Moon.",
                    isWarning = true
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassChip(
                    label = "Compass",
                    selected = guideMode == CelestialGuideMode.SENSOR,
                    onClick = { onSelectGuideMode(CelestialGuideMode.SENSOR) },
                    modifier = Modifier.testTag("qibla_guide_sensor_button")
                )
                GlassChip(
                    label = "☀ Sun top",
                    selected = guideMode == CelestialGuideMode.SUN_TOP,
                    onClick = { onSelectGuideMode(CelestialGuideMode.SUN_TOP) },
                    modifier = Modifier.testTag("qibla_guide_sun_button")
                )
                GlassChip(
                    label = "☽ Moon top",
                    selected = guideMode == CelestialGuideMode.MOON_TOP,
                    onClick = { onSelectGuideMode(CelestialGuideMode.MOON_TOP) },
                    modifier = Modifier.testTag("qibla_guide_moon_button")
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "☀ Sun · ${snapshot.sun.azimuthDegrees.safeRoundToInt()}°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accentInk,
                            modifier = Modifier.weight(1f)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "☽ Moon · ${snapshot.moon.azimuthDegrees.safeRoundToInt()}°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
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
internal fun QiblaCompassCanvas(
    bearing: Double,
    heading: Double,
    pitchDegrees: Float,
    rollDegrees: Float,
    showQiblaNeedle: Boolean,
    isAligned: Boolean,
    isLevel: Boolean,
    dialHeight: Dp = 290.dp,
    celestial: CelestialSnapshot? = null,
    showCelestialMarkers: Boolean = true
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val safeHeading = if (heading.isFinite()) heading.toFloat() else 0f
    val safeRelative = if (bearing.isFinite() && heading.isFinite()) (bearing - heading).toFloat() else 0f
    val unwrappedHeading = rememberUnwrappedAngle(safeHeading)
    val animatedHeading by animateFloatAsState(
        targetValue = unwrappedHeading,
        animationSpec = if (motion.reduced) snap() else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "compassHeading"
    )
    val unwrappedQibla = rememberUnwrappedAngle(safeRelative)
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
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 20.dp.toPx()
            if (radius <= 1f) return@Canvas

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
                    0f to ("N" to c.accentInk),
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
                    if (celestial.sun.isAboveHorizon && celestial.sun.azimuthDegrees.isFinite()) {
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
                    if (celestial.moon.isAboveHorizon && celestial.moon.azimuthDegrees.isFinite()) {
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

            if (showQiblaNeedle) {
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
            val safeRoll = if (rollDegrees.isFinite()) rollDegrees else 0f
            val safePitch = if (pitchDegrees.isFinite()) pitchDegrees else 0f
            val clampedRoll = (safeRoll / maxTiltDeg).coerceIn(-1f, 1f)
            val clampedPitch = (-safePitch / maxTiltDeg).coerceIn(-1f, 1f)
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
