package com.example.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrayerProgressRing(
    progress: Float,
    countdownText: String,
    prayerTitle: String,
    prayerArabicTitle: String,
    timeUntilLabel: String,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val cleanProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val animatedProgress = remember { Animatable(cleanProgress) }

    LaunchedEffect(cleanProgress, motion.reduced) {
        if (motion.reduced) {
            animatedProgress.snapTo(cleanProgress)
        } else {
            animatedProgress.animateTo(
                targetValue = cleanProgress,
                animationSpec = tween(durationMillis = motion.ms(700), easing = FastOutSlowInEasing)
            )
        }
    }

    val accentColor = c.accent
    val trackColor = c.accentSoft

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.minDimension <= 1f) return@Canvas
                val strokeWidth = 10.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                if (radius <= 1f) return@Canvas
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = trackColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidth)
                )

                val sweepAngle = (if (animatedProgress.value.isFinite()) animatedProgress.value.coerceIn(0f, 1f) else 0f) * 360f
                if (sweepAngle > 0f) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val angleRad = Math.toRadians((sweepAngle - 90f).toDouble())
                    val tipX = center.x + radius * cos(angleRad).toFloat()
                    val tipY = center.y + radius * sin(angleRad).toFloat()
                    drawCircle(
                        color = c.onAccent,
                        radius = strokeWidth * 0.35f,
                        center = Offset(tipX, tipY)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = timeUntilLabel.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.accentInk
                    )
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = countdownText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        letterSpacing = (-0.5).sp,
                        color = c.textPrimary
                    )
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "$prayerTitle · $prayerArabicTitle",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                )

                Text(
                    text = "${(cleanProgress * 100).toInt()}% elapsed",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = c.textSecondary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
