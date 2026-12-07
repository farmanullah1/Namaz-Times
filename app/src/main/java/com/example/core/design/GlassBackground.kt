package com.example.core.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    celestialBackdrop: Boolean = LocalCelestialBackdrop.current,
    warmNightTintActive: Boolean = LocalWarmNightActive.current,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    val motion = LocalMotion.current
    val skyPhase = LocalSkyPhase.current
    val drift = if (motion.reduced || !celestialBackdrop) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "backgroundDrift")
        val animatedDrift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(75_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "drift"
        )
        animatedDrift
    }

    val phaseTint = if (skyPhase != null && colors.glowA != Color.Transparent) {
        colors.glowA.copy(alpha = if (colors.isDark) 0.16f else 0.22f)
    } else {
        Color.Transparent
    }

    Box(
        modifier
            .fillMaxSize()
            .background(
                if (phaseTint == Color.Transparent) {
                    Brush.verticalGradient(listOf(colors.background, colors.background))
                } else {
                    Brush.verticalGradient(listOf(phaseTint, colors.background, colors.background))
                }
            )
    ) {
        if (celestialBackdrop) {
            Canvas(Modifier.fillMaxSize()) {
                if (size.minDimension <= 1f) return@Canvas
                val radius = (size.minDimension * 0.9f).coerceAtLeast(1f)
                val centerA = Offset(size.width * (0.15f + 0.10f * drift), size.height * 0.10f)
                val centerB = Offset(size.width * (0.90f - 0.10f * drift), size.height * 0.75f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.glowA, Color.Transparent), centerA, radius),
                    radius = radius,
                    center = centerA
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.glowB, Color.Transparent), centerB, radius),
                    radius = radius,
                    center = centerB
                )

                // Subtle celestial geometric arcs & stars for luminous craft without clutter
                val arcColor = colors.accent.copy(alpha = if (colors.isDark) 0.08f else 0.10f)
                val orbitCenter = Offset(size.width * 0.85f, size.height * 0.14f)
                drawCircle(
                    color = arcColor,
                    radius = size.minDimension * 0.28f,
                    center = orbitCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = arcColor.copy(alpha = arcColor.alpha * 0.65f),
                    radius = size.minDimension * 0.42f,
                    center = orbitCenter,
                    style = Stroke(width = 0.8.dp.toPx())
                )
                val starOffsets = listOf(
                    Offset(size.width * 0.18f, size.height * 0.19f),
                    Offset(size.width * 0.72f, size.height * 0.28f),
                    Offset(size.width * 0.12f, size.height * 0.64f),
                    Offset(size.width * 0.88f, size.height * 0.84f)
                )
                starOffsets.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = colors.accent.copy(alpha = if (idx % 2 == 0) 0.18f else 0.12f),
                        radius = if (idx % 2 == 0) 2.5.dp.toPx() else 1.8.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
        content()
        if (warmNightTintActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.warning.copy(alpha = 0.055f))
            )
        }
    }
}
