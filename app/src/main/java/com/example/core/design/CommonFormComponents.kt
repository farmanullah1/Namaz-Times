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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.WallClock
import java.time.LocalTime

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
                    runCatching {
                        TimePickerDialog(
                            context.findActivity() ?: context,
                            { _, hour, minute -> onValueChange(WallClock.format(LocalTime.of(hour, minute))) },
                            initial.hour,
                            initial.minute,
                            use24Hour
                        ).show()
                    }
                }
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Pick", style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
            }
        }
    }
}

@Composable
fun LabeledValue(
    label: String,
    value: String,
    valueColor: Color = LocalAppColors.current.textPrimary,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    Column(modifier = modifier) {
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
            Icon(imageVector = icon, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(28.dp))
        }
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.textPrimary, textAlign = TextAlign.Center)
        Text(text = body, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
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
                .fillMaxWidth((if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f))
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
    Box(modifier = Modifier.size(8.dp).background(color, RoundedCornerShape(999.dp)))
}
