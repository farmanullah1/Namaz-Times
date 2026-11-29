package com.example.core.design

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.TimeSource
import com.example.domain.model.WallClock
import java.time.LocalTime

/** Canonical layout spacing rhythm used across every screen in the app. */
object AppLayout {
    val ScreenMargin = 16.dp
    val CardGap = 12.dp
    val CardPadding = 16.dp
    val TopHeaderGap = 12.dp
    val BottomClearance = 16.dp
}

/** Translucent glass card wrapper preserving FrostedCard call sites while delegating to GlassCard. */
@Composable
fun FrostedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = AppLayout.CardPadding,
        onClick = onClick
    ) {
        content()
    }
}

@Composable
fun GeometricStarOrnament(
    modifier: Modifier = Modifier,
    alpha: Float = 0.14f
) {
    val c = LocalAppColors.current
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val side = size.minDimension * 0.62f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val color = c.accent.copy(alpha = alpha)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
        drawRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(left, top),
            size = androidx.compose.ui.geometry.Size(side, side),
            style = stroke
        )
        withTransform({
            rotate(degrees = 45f, pivot = center)
        }) {
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(side, side),
                style = stroke
            )
        }
        drawCircle(
            color = color.copy(alpha = alpha * 0.7f),
            radius = side * 0.24f,
            center = center,
            style = stroke
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = LocalAppColors.current
    val showGeo = LocalGeometricAccents.current
    val topStatus = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = Modifier.fillMaxWidth()) {
        if (showGeo) {
            GeometricStarOrnament(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topStatus + 4.dp, end = 14.dp)
                    .size(56.dp),
                alpha = if (c.isDark) 0.14f else 0.18f
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 16.dp, top = topStatus + AppLayout.TopHeaderGap, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = c.textPrimary
                    )
                }
            } else {
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/** Shared top header for top-level tabs keeping exact alignment, spacing, and subtle geometric polish. */
@Composable
fun TabHeader(
    title: String,
    arabicTitle: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = LocalAppColors.current
    val showGeo = LocalGeometricAccents.current
    Box(modifier = Modifier.fillMaxWidth()) {
        if (showGeo) {
            GeometricStarOrnament(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(58.dp),
                alpha = if (c.isDark) 0.14f else 0.18f
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!arabicTitle.isNullOrBlank()) {
                        Text(
                            text = arabicTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = c.accent,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Text(
        text = text.uppercase(),
        modifier = modifier
            .padding(start = 4.dp, top = 16.dp, bottom = 6.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
        color = c.textSecondary
    )
}

@Composable
fun Pill(
    text: String,
    color: Color = LocalAppColors.current.textPrimary,
    background: Color = LocalAppColors.current.accentSoft
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = background,
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SourceBadge(source: TimeSource?) {
    val c = LocalAppColors.current
    if (source == null) {
        Pill("Not entered", c.warning, c.warning.copy(alpha = 0.14f))
    } else {
        Pill(source.label, c.textPrimary, c.accentSoft)
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        }
        Spacer(Modifier.width(12.dp))
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun NavigationRow(title: String, subtitle: String? = null, onClick: () -> Unit, trailing: String? = null) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.textPrimary)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        }
        if (trailing != null) {
            Text(
                trailing,
                style = MaterialTheme.typography.labelMedium,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = c.textSecondary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    PrimaryGlassButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled
    )
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    SecondaryGlassButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled
    )
}

/** Strict HH:mm text entry backed by the platform time picker. */
@Composable
fun TimeEntryField(
    label: String,
    value: String?,
    onValueChange: (String?) -> Unit,
    enabled: Boolean = true,
    supporting: String? = null,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val use24Hour = LocalUse24HourClock.current
    val parsed = WallClock.parse(value)
    val hasInvalidTime = isError || (!value.isNullOrBlank() && parsed == null)
    val resolvedSupporting = supporting ?: if (hasInvalidTime) "Use 24h format HH:mm" else null
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassOutlinedTextField(
            value = value.orEmpty(),
            onValueChange = { raw ->
                if (raw.isBlank()) {
                    onValueChange(null)
                } else if (raw.length <= 5) {
                    onValueChange(raw)
                }
            },
            label = { Text(label) },
            placeholder = { Text("--:--") },
            singleLine = true,
            enabled = enabled,
            isError = hasInvalidTime,
            supportingText = resolvedSupporting?.let { { Text(it) } },
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = c.accentSoft,
            border = BorderStroke(1.dp, c.accent.copy(alpha = 0.4f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled) {
                    val initial = parsed ?: LocalTime.of(5, 0)
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onValueChange(WallClock.format(LocalTime.of(hour, minute))) },
                        initial.hour,
                        initial.minute,
                        use24Hour
                    ).show()
                }
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Pick",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textPrimary
                )
            }
        }
    }
}

@Composable
fun LabeledValue(label: String, value: String, valueColor: Color = LocalAppColors.current.textPrimary) {
    val c = LocalAppColors.current
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun InfoBanner(text: String, isWarning: Boolean = false) {
    val c = LocalAppColors.current
    val tint = if (isWarning) c.error else c.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (isWarning) c.error else c.textPrimary
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.Outlined.Inbox
) {
    val c = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(c.accentSoft)
                .border(1.dp, c.accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            PrimaryGlassButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun SimpleProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(c.glassBorder, RoundedCornerShape(999.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(8.dp)
                .background(c.accent, RoundedCornerShape(999.dp))
        )
    }
}

@Composable
fun NumberEntryField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supportingText: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true
) {
    GlassOutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isError,
        enabled = enabled,
        singleLine = true,
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
fun ScreenPadding(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = AppLayout.ScreenMargin)) { content() }
}

@Composable
fun IconDot(color: Color = LocalAppColors.current.accent) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .background(color, RoundedCornerShape(999.dp))
    )
}
