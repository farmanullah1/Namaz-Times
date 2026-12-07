package com.example.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = LocalAppColors.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onAccent,
            checkedTrackColor = c.accent,
            checkedBorderColor = c.accent,
            uncheckedThumbColor = c.textSecondary,
            uncheckedTrackColor = c.glassSurfaceStrong,
            uncheckedBorderColor = c.glassBorder,
            disabledCheckedThumbColor = c.onAccent.copy(alpha = 0.5f),
            disabledCheckedTrackColor = c.accent.copy(alpha = 0.35f),
            disabledUncheckedThumbColor = c.textSecondary.copy(alpha = 0.45f),
            disabledUncheckedTrackColor = c.glassSurface.copy(alpha = 0.5f),
            disabledUncheckedBorderColor = c.glassBorder.copy(alpha = 0.4f)
        )
    )
}

@Composable
fun glassTextFieldColors(): TextFieldColors {
    val c = LocalAppColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = c.glassSurfaceStrong.copy(alpha = 0.90f),
        unfocusedContainerColor = c.glassSurface.copy(alpha = 0.72f),
        disabledContainerColor = c.glassSurface.copy(alpha = 0.40f),
        errorContainerColor = c.error.copy(alpha = 0.12f),
        focusedBorderColor = c.accent,
        unfocusedBorderColor = c.glassBorder,
        disabledBorderColor = c.glassBorder.copy(alpha = 0.45f),
        errorBorderColor = c.error,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary,
        disabledTextColor = c.textSecondary,
        errorTextColor = c.textPrimary,
        focusedLabelColor = c.accentInk,
        unfocusedLabelColor = c.textSecondary,
        disabledLabelColor = c.textSecondary.copy(alpha = 0.65f),
        errorLabelColor = c.error,
        cursorColor = c.accentInk,
        errorCursorColor = c.error,
        focusedPlaceholderColor = c.textSecondary.copy(alpha = 0.75f),
        unfocusedPlaceholderColor = c.textSecondary.copy(alpha = 0.75f),
        focusedLeadingIconColor = c.accentInk,
        unfocusedLeadingIconColor = c.textSecondary,
        disabledLeadingIconColor = c.textSecondary.copy(alpha = 0.55f),
        errorLeadingIconColor = c.error,
        focusedTrailingIconColor = c.accentInk,
        unfocusedTrailingIconColor = c.textSecondary,
        disabledTrailingIconColor = c.textSecondary.copy(alpha = 0.55f),
        errorTrailingIconColor = c.error,
        focusedSupportingTextColor = c.textSecondary,
        unfocusedSupportingTextColor = c.textSecondary,
        disabledSupportingTextColor = c.textSecondary.copy(alpha = 0.65f),
        errorSupportingTextColor = c.error
    )
}

@Composable
fun GlassOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    enabled: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        isError = isError,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(16.dp),
        colors = glassTextFieldColors()
    )
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = c.glassBorder.copy(alpha = (c.glassBorder.alpha * 0.85f).coerceAtLeast(0.16f))
    )
}

/**
 * Shared frosted glass dialog enforcing AMOLED/Dark-safe surface contrast and readable button ink.
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null
) {
    val c = LocalAppColors.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.widthIn(min = 280.dp, max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = c.glassSurfaceStrong,
                contentColor = c.textPrimary,
                border = BorderStroke(
                    1.dp,
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            c.glassHighlight.copy(alpha = if (c.isDark) 0.42f else 0.78f),
                            c.glassBorder
                        )
                    )
                ),
                tonalElevation = 8.dp,
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (icon != null) {
                        CompositionLocalProvider(LocalContentColor provides c.accentInk) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { icon() }
                        }
                    }
                    CompositionLocalProvider(LocalContentColor provides c.textPrimary) {
                        ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                            Box(modifier = Modifier.fillMaxWidth()) { title() }
                        }
                    }
                    if (text != null) {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                            CompositionLocalProvider(LocalContentColor provides c.textSecondary) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissButton != null) {
                            CompositionLocalProvider(LocalContentColor provides c.textSecondary) { dismissButton() }
                        }
                        CompositionLocalProvider(LocalContentColor provides c.accentInk) { confirmButton() }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
        }
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun StatusBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    secondaryNote: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    val c = LocalAppColors.current
    GlassCard(
        modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        strong = true,
        contentPadding = 16.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = c.warning, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(message, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                if (secondaryNote != null && onSecondaryClick != null) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onSecondaryClick)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            secondaryNote,
                            color = c.accentInk,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryGlassButton(actionLabel, onAction, Modifier.fillMaxWidth())
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(56.dp))
        Text(message, color = c.textPrimary, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        PrimaryGlassButton(actionLabel, onAction)
    }
}

/** Inline actionable error or warning recovery banner used consistently across all screens. */
@Composable
fun ErrorBanner(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    isWarningOnly: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val c = LocalAppColors.current
    val tint = if (isWarningOnly) c.warning else c.error
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clip(shape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.38f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isWarningOnly) Icons.Outlined.WarningAmber else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.padding(top = 2.dp).size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tint)
                Text(message, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss error", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            SecondaryGlassButton(text = actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun GlassSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val c = LocalAppColors.current
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (isError) c.error.copy(alpha = 0.65f) else c.glassBorder
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .shadow(10.dp, shape)
            .clip(shape)
            .background(c.glassSurfaceStrong)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isError) {
            Icon(imageVector = Icons.Outlined.ErrorOutline, contentDescription = null, tint = c.error, modifier = Modifier.size(20.dp))
        }
        Text(
            data.visuals.message,
            color = c.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        data.visuals.actionLabel?.let { actionLabel ->
            TextButton(onClick = { data.performAction() }, modifier = Modifier.semantics { }) {
                Text(actionLabel, color = if (isError) c.error else c.accentInk, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
