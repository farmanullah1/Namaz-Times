package com.example.core.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min

/** Circle that fills with the accent color while the check mark draws itself (about 350 ms). */
@Composable
fun AnimatedCheck(checked: Boolean, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(motion.ms(350), easing = FastOutSlowInEasing),
        label = "checkProgress"
    )
    Canvas(modifier.size(size)) {
        if (this.size.minDimension <= 1f) return@Canvas
        val w = this.size.width
        val h = this.size.height
        val cleanProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
        drawCircle(color = c.accent, alpha = cleanProgress)
        drawCircle(color = if (checked) c.accent else c.textSecondary.copy(alpha = 0.45f), style = Stroke(width = 2.dp.toPx()))
        if (cleanProgress > 0f) {
            val path = Path().apply {
                moveTo(w * 0.28f, h * 0.52f)
                lineTo(w * 0.44f, h * 0.68f)
                lineTo(w * 0.74f, h * 0.34f)
            }
            val measure = PathMeasure()
            measure.setPath(path, false)
            val segment = Path()
            measure.getSegment(0f, measure.length * cleanProgress, segment, true)
            drawPath(
                segment,
                color = c.onAccent,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/** Bell that swings once with a damped spring when switched on. */
@Composable
fun SwingingBell(enabled: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val motion = LocalMotion.current
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(enabled, motion.reduced) {
        if (enabled && !motion.reduced) {
            rotation.animateTo(15f, tween(80))
            rotation.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessLow))
        } else {
            rotation.snapTo(0f)
        }
    }
    Icon(
        imageVector = if (enabled) Icons.Filled.Notifications else Icons.Outlined.NotificationsOff,
        contentDescription = null,
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationZ = rotation.value
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
    )
}

/** Hero prayer icon with a slow breathing glow. Static when motion is reduced. */
@Composable
fun BreathingIcon(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val breath = if (motion.reduced) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "breathing")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breath"
        )
        animated
    }
    Box(modifier.size(size + 24.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            if (this.size.minDimension <= 1f) return@Canvas
            drawCircle(
                c.accent.copy(alpha = 0.14f + 0.10f * breath),
                radius = this.size.minDimension / 2f * (0.92f + 0.08f * breath)
            )
        }
        Icon(
            icon,
            contentDescription = null,
            tint = c.accentInk,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = 1f + 0.04f * breath
                    scaleY = 1f + 0.04f * breath
                }
        )
    }
}

/**
 * Countdown whose digits roll upward when they change. Dp-based sizing keeps the whole
 * string on one line at any font scale (documented exception to sp text sizing).
 */
@Composable
fun RollingCountdown(
    text: String,
    spokenDescription: String,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val maxDigitDp = if (maxWidth.value < 320f) 44f else 56f
        val digitSize = min(maxDigitDp, (maxWidth.value - 16f) / (text.length.coerceAtLeast(1) * 0.62f)).coerceAtLeast(24f).dp
        val style = TextStyle(
            color = c.textPrimary,
            fontFamily = JetBrainsMonoFamily,
            fontSize = with(density) { digitSize.toSp() },
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        )
        Row(
            Modifier.clearAndSetSemantics { contentDescription = spokenDescription },
            horizontalArrangement = Arrangement.Center
        ) {
            text.forEach { ch ->
                if (ch.isDigit()) {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            (slideInVertically(tween(motion.ms(260))) { it / 2 } + fadeIn(tween(motion.ms(260))))
                                .togetherWith(slideOutVertically(tween(motion.ms(260))) { -it / 2 } + fadeOut(tween(motion.ms(160))))
                        },
                        label = "digit"
                    ) { digit -> BasicText(digit.toString(), style = style, maxLines = 1, softWrap = false) }
                } else {
                    BasicText(ch.toString(), style = style, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/** Unwraps an angle so the spring always takes the shortest path (no 359° to 0° spin). */
@Composable
fun rememberUnwrappedAngle(target: Float): Float {
    val cleanTarget = if (target.isFinite()) target else 0f
    var unwrapped by remember { mutableFloatStateOf(cleanTarget) }
    LaunchedEffect(cleanTarget) {
        if (!unwrapped.isFinite()) unwrapped = cleanTarget
        val diff = (((cleanTarget - unwrapped) % 360f) + 540f) % 360f - 180f
        unwrapped += if (diff.isFinite()) diff else 0f
    }
    return if (unwrapped.isFinite()) unwrapped else 0f
}

/**
 * Qibla arrow. [qiblaRelativeDegrees] is the Qibla bearing minus the current device heading
 * (both degrees clockwise from true north). Glows and pulses once when aligned within 3 degrees.
 */
@Composable
fun QiblaArrow(
    qiblaRelativeDegrees: Float,
    hapticsEnabled: Boolean,
    arrowIcon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val haptic = LocalHapticFeedback.current
    val cleanRelative = if (qiblaRelativeDegrees.isFinite()) qiblaRelativeDegrees else 0f
    val normalized = ((cleanRelative % 360f) + 540f) % 360f - 180f
    val aligned = abs(normalized) <= 3f
    val unwrapped = rememberUnwrappedAngle(cleanRelative)
    val rotation by animateFloatAsState(
        targetValue = unwrapped,
        animationSpec = if (motion.reduced) snap() else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "qiblaRotation"
    )
    val ringColor by animateColorAsState(
        targetValue = if (aligned) c.success else c.glassBorder,
        animationSpec = tween(motion.ms(200)),
        label = "ring"
    )
    LaunchedEffect(aligned) {
        if (aligned && hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            if (this.size.minDimension <= 1f) return@Canvas
            drawCircle(ringColor, style = Stroke(width = (if (aligned) 6.dp else 2.dp).toPx()))
        }
        Icon(
            arrowIcon,
            contentDescription = null,
            tint = if (aligned) c.success else c.accent,
            modifier = Modifier
                .size(size * 0.5f)
                .graphicsLayer { rotationZ = if (rotation.isFinite()) rotation else 0f }
        )
    }
}
