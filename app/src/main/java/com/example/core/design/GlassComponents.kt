package com.example.core.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Scale-down press feedback used by every tappable glass element. */
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.96f): Modifier = composed {
    val motion = LocalMotion.current
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.reduced) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalAppColors.current
    val depth = LocalGlassDepth.current
    val source = remember { MutableInteractionSource() }
    val rim = Brush.linearGradient(
        listOf(
            c.glassBorder,
            c.accent.copy(alpha = if (depth == GlassDepthPreset.CRYSTAL) 0.22f else 0.06f),
            c.glassBorder.copy(alpha = c.glassBorder.alpha * 0.3f)
        )
    )
    val elev = when (depth) {
        GlassDepthPreset.SOFT -> 4.dp
        GlassDepthPreset.BALANCED -> 8.dp
        GlassDepthPreset.CRYSTAL -> 12.dp
    }
    val base = modifier
        .shadow(elev, shape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.10f))
        .clip(shape)
        .background(if (strong) c.glassSurfaceStrong else c.glassSurface)
        .border(BorderStroke(if (depth == GlassDepthPreset.CRYSTAL) 1.25.dp else 1.dp, rim), shape)
    val interactive = if (onClick != null) {
        base
            .pressScale(source)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
    } else base
    Column(interactive.padding(contentPadding), content = content)
}

@Composable
fun PrimaryGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = LocalAppColors.current
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 56.dp)
            .pressScale(source)
            .clip(RoundedCornerShape(28.dp))
            .background(if (enabled) c.accent else c.accent.copy(alpha = 0.35f))
            .clickable(enabled = enabled, interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(24.dp))
        Text(
            text = text,
            color = c.onAccent,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SecondaryGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = LocalAppColors.current
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .heightIn(min = 52.dp)
            .pressScale(source)
            .clip(shape)
            .background(if (enabled) c.glassSurfaceStrong else c.glassSurface.copy(alpha = 0.5f))
            .border(1.dp, c.glassBorder, shape)
            .clickable(enabled = enabled, interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
        Text(
            text = text,
            color = if (enabled) c.textPrimary else c.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/** 72 dp icon button with a visible label. Used for the Today quick actions. */
@Composable
fun QuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val source = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(source)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(c.glassSurfaceStrong)
                .border(1.dp, c.glassBorder, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            color = c.textPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Lays quick actions out in a grid whose column count adapts to width and font scale,
 * so labels never clip or overlap (4 columns when they fit, otherwise 2).
 */
@Composable
fun QuickActionGrid(
    actions: List<Triple<ImageVector, String, () -> Unit>>,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 360.dp && fontScale <= 1.3f) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            actions.chunked(columns).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { (icon, label, action) ->
                        QuickActionButton(icon, label, action, Modifier.weight(1f))
                    }
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

enum class SourceKind { MOSQUE, CALCULATED, MANUAL, TRAVEL }

@Composable
fun SourceChip(kind: SourceKind, label: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val bg = when (kind) {
        SourceKind.MOSQUE -> c.accentSoft
        SourceKind.CALCULATED, SourceKind.TRAVEL -> c.glassSurfaceStrong
        SourceKind.MANUAL -> c.accentSoft
    }
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, if (kind == SourceKind.MOSQUE) c.accent.copy(alpha = 0.4f) else c.glassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (kind == SourceKind.MOSQUE) c.accent else c.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            label,
            color = c.textPrimary,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassChip(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val c = LocalAppColors.current
    val shape = RoundedCornerShape(16.dp)
    val bg = if (selected) c.accentSoft else c.glassSurfaceStrong
    val borderColor = if (selected) c.accent else c.glassBorder
    Row(
        modifier
            .heightIn(min = 38.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (selected) c.accent else c.textSecondary, modifier = Modifier.size(16.dp))
        }
        Text(
            label,
            color = c.textPrimary,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Unified glass filter pill replacing stock Material3 FilterChips across all screens.
 * Maintains a 48dp accessible tap height with crisp active/inactive glass contrast.
 */
@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    subLabel: String? = null
) {
    val c = LocalAppColors.current
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    val bg = if (selected) c.accentSoft else c.glassSurfaceStrong
    val borderColor = if (selected) c.accent else c.glassBorder
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pressScale(source)
            .clickable(interactionSource = source, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(bg)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) c.accent else c.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) c.accent else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) c.accent else c.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

data class GlassTabItem<T>(
    val value: T,
    val label: String,
    val subLabel: String? = null,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

/** Unified equal-width frosted glass segmented control for 2-4 way views. */
@Composable
fun <T> GlassSegmentedTabs(
    items: List<GlassTabItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val containerShape = RoundedCornerShape(20.dp)
    val pillShape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(c.glassSurface)
            .border(1.dp, c.glassBorder, containerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { item ->
            val isSelected = item.value == selected
            val itemModifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .clip(pillShape)
                .background(if (isSelected) c.accentSoft else Color.Transparent)
                .border(
                    width = if (isSelected) 1.dp else 0.dp,
                    color = if (isSelected) c.accent.copy(alpha = 0.55f) else Color.Transparent,
                    shape = pillShape
                )
                .clickable(role = Role.Tab) { onSelect(item.value) }
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .let { if (item.testTag != null) it.testTag(item.testTag) else it }
            Row(
                modifier = itemModifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.icon != null) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (isSelected) c.accent else c.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) c.accent else c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.subLabel.isNullOrBlank()) {
                        Text(
                            text = item.subLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = AmiriFontFamily),
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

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
        focusedLabelColor = c.accent,
        unfocusedLabelColor = c.textSecondary,
        disabledLabelColor = c.textSecondary.copy(alpha = 0.65f),
        errorLabelColor = c.error,
        cursorColor = c.accent,
        errorCursorColor = c.error,
        focusedPlaceholderColor = c.textSecondary.copy(alpha = 0.75f),
        unfocusedPlaceholderColor = c.textSecondary.copy(alpha = 0.75f),
        focusedLeadingIconColor = c.accent,
        unfocusedLeadingIconColor = c.textSecondary,
        disabledLeadingIconColor = c.textSecondary.copy(alpha = 0.55f),
        errorLeadingIconColor = c.error,
        focusedTrailingIconColor = c.accent,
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
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.widthIn(min = 280.dp, max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = c.glassSurfaceStrong,
                contentColor = c.textPrimary,
                border = BorderStroke(1.dp, c.glassBorder),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (icon != null) {
                        CompositionLocalProvider(LocalContentColor provides c.accent) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                icon()
                            }
                        }
                    }
                    CompositionLocalProvider(LocalContentColor provides c.textPrimary) {
                        ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                title()
                            }
                        }
                    }
                    if (text != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        ) {
                            CompositionLocalProvider(LocalContentColor provides c.textSecondary) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                    text()
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissButton != null) {
                            CompositionLocalProvider(LocalContentColor provides c.textSecondary) {
                                dismissButton()
                            }
                        }
                        CompositionLocalProvider(LocalContentColor provides c.accent) {
                            confirmButton()
                        }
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
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(24.dp))
        }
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
    GlassCard(modifier.fillMaxWidth(), strong = true, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = c.warning, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(message, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                if (secondaryNote != null && onSecondaryClick != null) {
                    Text(
                        secondaryNote,
                        color = c.accent,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickable(role = Role.Button, onClick = onSecondaryClick)
                    )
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
        modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(56.dp))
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
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tint
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textPrimary
                )
            }
            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss error", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            SecondaryGlassButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth()
            )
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
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = c.error,
                modifier = Modifier.size(20.dp)
            )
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
            TextButton(
                onClick = { data.performAction() },
                modifier = Modifier.semantics { }
            ) {
                Text(actionLabel, color = if (isError) c.error else c.accent, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
