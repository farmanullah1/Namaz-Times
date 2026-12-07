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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    val fillBase = if (strong) c.glassSurfaceStrong else c.glassSurface
    val topSheen = c.glassHighlight.copy(alpha = if (c.isDark) depth.sheenAlpha * 0.45f else depth.sheenAlpha)
    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(
            fillBase.copy(alpha = (fillBase.alpha + 0.05f).coerceAtMost(0.99f)),
            fillBase
        )
    )
    val rim = Brush.linearGradient(
        listOf(
            c.glassHighlight.copy(alpha = if (c.isDark) 0.42f else 0.78f),
            c.accent.copy(alpha = if (depth == GlassDepthPreset.CRYSTAL) 0.28f else if (strong) 0.16f else 0.08f),
            c.glassBorder.copy(alpha = c.glassBorder.alpha * 0.45f)
        )
    )
    val elev = when (depth) {
        GlassDepthPreset.SOFT -> 4.dp
        GlassDepthPreset.BALANCED -> if (strong) 10.dp else 8.dp
        GlassDepthPreset.CRYSTAL -> if (strong) 16.dp else 12.dp
    }
    val base = modifier
        .shadow(
            elevation = elev,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (c.isDark) 0.24f else 0.08f),
            spotColor = Color.Black.copy(alpha = if (c.isDark) 0.30f else 0.11f)
        )
        .clip(shape)
        .background(surfaceBrush)
        .background(
            Brush.verticalGradient(
                listOf(topSheen, Color.Transparent, Color.Transparent)
            )
        )
        .border(BorderStroke(if (depth == GlassDepthPreset.CRYSTAL || strong) 1.2.dp else 1.dp, rim), shape)
    val interactive = if (onClick != null) {
        base
            .pressScale(source)
            .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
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
    val fillBrush = if (enabled) {
        Brush.verticalGradient(
            listOf(
                c.accent.copy(alpha = 0.96f),
                c.accent
            )
        )
    } else {
        Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.35f), c.accent.copy(alpha = 0.35f)))
    }
    Row(
        modifier
            .heightIn(min = 56.dp)
            .pressScale(source)
            .clip(RoundedCornerShape(28.dp))
            .background(fillBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(c.glassHighlight.copy(alpha = 0.45f), c.accent.copy(alpha = 0.25f))),
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(enabled = enabled, interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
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
    val bgBrush = if (enabled) {
        Brush.verticalGradient(
            listOf(
                c.glassSurfaceStrong.copy(alpha = (c.glassSurfaceStrong.alpha + 0.04f).coerceAtMost(0.99f)),
                c.glassSurfaceStrong
            )
        )
    } else {
        Brush.verticalGradient(listOf(c.glassSurface.copy(alpha = 0.5f), c.glassSurface.copy(alpha = 0.5f)))
    }
    val rimBrush = Brush.linearGradient(
        listOf(
            c.glassHighlight.copy(alpha = if (c.isDark) 0.36f else 0.72f),
            c.glassBorder
        )
    )
    Row(
        modifier
            .heightIn(min = 52.dp)
            .pressScale(source)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, rimBrush, shape)
            .clickable(enabled = enabled, interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = if (enabled) c.accentInk else c.textSecondary, modifier = Modifier.size(20.dp))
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
    val wellShape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .pressScale(source)
            .clip(wellShape)
            .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(wellShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            c.glassSurfaceStrong.copy(alpha = (c.glassSurfaceStrong.alpha + 0.04f).coerceAtMost(0.99f)),
                            c.glassSurfaceStrong
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            c.glassHighlight.copy(alpha = if (c.isDark) 0.42f else 0.78f),
                            c.glassBorder
                        )
                    ),
                    wellShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.accentInk, modifier = Modifier.size(32.dp))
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
 * Lays quick actions out in a grid whose column count adapts to width and font scale.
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
            .border(1.dp, if (kind == SourceKind.MOSQUE) c.accent.copy(alpha = 0.45f) else c.glassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (kind == SourceKind.MOSQUE) c.accentInk else c.textSecondary, modifier = Modifier.size(18.dp))
        Text(label, color = c.textPrimary, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(c.accent.copy(alpha = 0.78f), c.accent.copy(alpha = 0.42f)))
    } else {
        Brush.linearGradient(listOf(c.glassHighlight.copy(alpha = if (c.isDark) 0.32f else 0.72f), c.glassBorder))
    }
    Row(
        modifier
            .heightIn(min = if (onClick != null) 48.dp else 38.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderBrush, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (selected) c.accentInk else c.textSecondary, modifier = Modifier.size(16.dp))
        }
        Text(
            label,
            color = if (selected) c.accentInk else c.textPrimary,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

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
            .clickable(interactionSource = source, indication = ripple(), role = Role.Tab, onClick = onClick),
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
                Icon(leadingIcon, contentDescription = null, tint = if (selected) c.accentInk else c.textSecondary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                color = if (selected) c.accentInk else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subLabel.isNullOrBlank()) {
                Text(text = subLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) c.accentInk else c.textSecondary, maxLines = 1)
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
                .border(width = if (isSelected) 1.dp else 0.dp, color = if (isSelected) c.accent.copy(alpha = 0.55f) else Color.Transparent, shape = pillShape)
                .clickable(role = Role.Tab) { onSelect(item.value) }
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .let { if (item.testTag != null) it.testTag(item.testTag) else it }
            Row(
                modifier = itemModifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.icon != null) {
                    Icon(item.icon, contentDescription = null, tint = if (isSelected) c.accentInk else c.textSecondary, modifier = Modifier.size(18.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
                        color = if (isSelected) c.accentInk else c.textPrimary,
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
