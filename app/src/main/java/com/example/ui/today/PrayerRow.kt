package com.example.ui.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AnimatedCheck
import com.example.core.design.LocalAppColors
import com.example.domain.model.PrayerName
import kotlin.math.roundToInt

enum class PrayerRowState { UPCOMING, CURRENT, PASSED, MARKED }

data class PrayerRowUi(
    val prayer: PrayerName,
    val name: String,
    val arabicName: String,
    val icon: ImageVector,
    val adhanFormatted: String?,
    val iqamahFormatted: String?,
    val state: PrayerRowState,
    val sourceLabel: String? = null,
    val isFridayJumuah: Boolean = false
)

@Composable
fun PrayerRow(
    row: PrayerRowUi,
    isMarked: Boolean,
    hapticsEnabled: Boolean,
    onRowClick: () -> Unit,
    onTogglePrayed: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = com.example.core.design.LocalCompactPrayerRows.current
) {
    val c = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val isCurrent = row.state == PrayerRowState.CURRENT

    val prayedDesc = stringResource(R.string.state_prayed)
    val notMarkedDesc = stringResource(R.string.state_not_marked)

    var dragAccum by remember { mutableFloatStateOf(0f) }
    val visualOffset by animateFloatAsState(
        targetValue = dragAccum.coerceIn(-56f, 56f),
        label = "prayerRowSwipeOffset"
    )
    val rowBg = when {
        dragAccum > 28f && !isMarked -> c.success.copy(alpha = 0.12f)
        dragAccum < -28f && isMarked -> c.warning.copy(alpha = 0.12f)
        isCurrent -> c.accentSoft
        else -> Color.Transparent
    }
    val rowBorder = when {
        dragAccum > 28f && !isMarked -> c.success.copy(alpha = 0.45f)
        dragAccum < -28f && isMarked -> c.warning.copy(alpha = 0.45f)
        isCurrent -> c.accent.copy(alpha = 0.35f)
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(visualOffset.roundToInt(), 0) }
            .heightIn(min = if (compact) 56.dp else 72.dp)
            .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
            .background(rowBg)
            .border(1.dp, rowBorder, RoundedCornerShape(if (compact) 16.dp else 20.dp))
            .pointerInput(isMarked, hapticsEnabled) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragCancel = { dragAccum = 0f },
                    onDragEnd = {
                        when {
                            dragAccum > 96f && !isMarked -> {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePrayed(true)
                            }
                            dragAccum < -96f && isMarked -> {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePrayed(false)
                            }
                        }
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, delta ->
                        dragAccum = (dragAccum + delta).coerceIn(-140f, 140f)
                    }
                )
            }
            .clickable(role = Role.Button, onClick = onRowClick)
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
    ) {
        Box(
            Modifier
                .size(if (compact) 38.dp else 48.dp)
                .clip(CircleShape)
                .background(if (isCurrent) c.accent else c.glassSurfaceStrong),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                row.icon,
                contentDescription = null,
                tint = if (isCurrent) c.onAccent else c.accent,
                modifier = Modifier.size(if (compact) 20.dp else 24.dp)
            )
        }

        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = row.name,
                    style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact || row.isFridayJumuah) {
                    Text(
                        text = if (compact && row.isFridayJumuah) "Jumu'ah" else row.arabicName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = com.example.core.design.AmiriFontFamily
                        ),
                        color = if (compact && row.isFridayJumuah) c.accent else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!compact && (row.sourceLabel != null || row.isFridayJumuah)) {
                Text(
                    text = buildList {
                        if (row.isFridayJumuah) add("Jumu'ah")
                        row.sourceLabel?.let { add(it) }
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (row.isFridayJumuah) c.accent else c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.wrapContentWidth()
        ) {
            Text(
                text = row.adhanFormatted ?: stringResource(R.string.not_entered),
                style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium).copy(
                    fontFamily = if (row.adhanFormatted != null) com.example.core.design.JetBrainsMonoFamily else com.example.core.design.PlusJakartaSansFamily,
                    fontFeatureSettings = "tnum",
                    fontStyle = if (row.adhanFormatted == null) FontStyle.Italic else FontStyle.Normal,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (row.adhanFormatted == null) c.textSecondary else c.textPrimary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = row.iqamahFormatted?.let {
                    if (compact) "Iq $it" else stringResource(R.string.iqamah_value, it)
                } ?: stringResource(R.string.iqamah_not_entered),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (row.iqamahFormatted != null) com.example.core.design.JetBrainsMonoFamily else com.example.core.design.PlusJakartaSansFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = if (row.iqamahFormatted != null && isCurrent) c.accent else c.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }

        Box(
            Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Checkbox) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePrayed(!isMarked)
                }
                .semantics {
                    stateDescription = if (isMarked) prayedDesc else notMarkedDesc
                }
                .testTag("prayer_toggle_${row.prayer.name.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            AnimatedCheck(checked = isMarked, size = 34.dp)
        }
    }
}
