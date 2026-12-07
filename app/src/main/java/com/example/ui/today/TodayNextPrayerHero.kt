package com.example.ui.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.design.AmiriFontFamily
import com.example.core.design.BreathingIcon
import com.example.core.design.GlassCard
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Motion
import com.example.core.design.RollingCountdown
import com.example.core.design.SecondaryGlassButton
import com.example.core.time.formatClock
import com.example.core.time.formatDuration
import com.example.domain.model.AppSettings
import com.example.domain.model.LocationMode
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.ClockTick
import kotlinx.coroutines.flow.StateFlow

internal fun todayModeLabel(settings: AppSettings): String {
    val temporary = settings.temporaryMosqueId != null &&
        (settings.temporaryExpiresAtMillis ?: 0L) > System.currentTimeMillis()
    return if (temporary) {
        LocationMode.TEMPORARY.title
    } else {
        settings.locationMode.title
    }
}

@Composable
internal fun NextPrayerHero(
    state: AppUiState,
    today: TodayContext?,
    clockTickFlow: StateFlow<ClockTick>?,
    onOpenMosques: () -> Unit
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val liveTick = clockTickFlow?.collectAsStateWithLifecycle()?.value
    val liveNowMillis = liveTick?.nowMillis ?: state.nowMillis
    val liveCountdownMillis = liveTick?.countdownMillis ?: state.countdownMillis
    val next = today?.next

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_prayer_hero"),
        strong = true
    ) {
        if (today == null || next == null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.hero_no_upcoming_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )
                Text(
                    stringResource(R.string.hero_no_upcoming_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                SecondaryGlassButton(stringResource(R.string.hero_setup_mosque), onClick = onOpenMosques, modifier = Modifier.fillMaxWidth())
            }
            return@GlassCard
        }

        val currentPrayer = today.currentPrayer
        val start = currentPrayer?.let { today.resolved[it]?.adhan?.toEpochMilli() }
            ?: (next.instant.toEpochMilli() - 3 * 3600 * 1000L)
        val end = next.instant.toEpochMilli()
        val total = (end - start).coerceAtLeast(1L)
        val elapsed = (liveNowMillis - start).coerceIn(0L, total)
        val fractionTarget = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val fraction by animateFloatAsState(
            targetValue = fractionTarget,
            animationSpec = tween(motion.ms(Motion.ELEMENT)),
            label = "nextPrayerElapsed"
        )

        val countdownStr = formatDuration(liveCountdownMillis)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, c.glassBorder, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_today_hero),
                    contentDescription = "Evening mosque domes sanctuary illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                val heroInk = Color(0xFFFAF6EB)
                val heroAccent = lerp(heroInk, c.accent, 0.50f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Black.copy(alpha = 0.74f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(if (next.isTomorrow) R.string.hero_tomorrow else R.string.hero_next_prayer),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = heroAccent,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, c.accent.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (next.mosqueName != null) Icons.Outlined.Mosque else Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = heroAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = next.mosqueName ?: next.source.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = heroInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            BreathingIcon(icon = iconForPrayer(next.prayer), size = 44.dp)

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = next.prayer.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = next.prayer.arabicTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                    color = c.textSecondary
                )
            }

            RollingCountdown(
                text = countdownStr,
                spokenDescription = "${next.prayer.title} in $countdownStr"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val use24Hour = LocalUse24HourClock.current
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.glassSurface,
                    border = BorderStroke(1.dp, c.glassBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        LabeledValue("Adhan", formatClock(next.instant, today.zone, use24Hour))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (next.iqamah != null) c.accentSoft else c.glassSurface,
                    border = BorderStroke(1.dp, if (next.iqamah != null) c.accent.copy(alpha = 0.45f) else c.glassBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        LabeledValue(
                            label = "Iqamah",
                            value = next.iqamah?.let { formatClock(it, today.zone, use24Hour) } ?: "Not entered",
                            valueColor = if (next.iqamah == null) c.textSecondary else c.accentInk
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.glassBorder.copy(alpha = 0.75f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(c.accent, c.accentInk)
                            )
                        )
                )
            }
        }
    }
}
