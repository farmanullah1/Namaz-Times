package com.example.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalMotion
import com.example.core.design.Motion

val BottomBarHeight = 64.dp
val BottomBarOuterMargin = 12.dp

@Composable
fun GlassBottomBar(
    destinations: List<AppDestination>,
    current: AppDestination,
    attentionDestinations: Set<AppDestination>,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val motion = LocalMotion.current
    val shape = RoundedCornerShape(32.dp)
    val selectedIndex = destinations.indexOf(current).coerceAtLeast(0)

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = BottomBarOuterMargin)
            .testTag("bottom_bar"),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(BottomBarHeight)
                .shadow(16.dp, shape, ambientColor = Color.Black.copy(alpha = if (c.isDark) 0.28f else 0.14f))
                .clip(shape)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            c.glassSurfaceStrong,
                            c.glassSurface
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            c.glassHighlight.copy(alpha = if (c.isDark) 0.38f else 0.75f),
                            c.glassBorder,
                            c.glassBorder.copy(alpha = 0.35f)
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = 6.dp)
        ) {
            val tabWidth = maxWidth / destinations.size.coerceAtLeast(1)
            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing),
                label = "navPill"
            )
            Box(
                Modifier
                    .offset(x = pillOffset)
                    .padding(vertical = 7.dp, horizontal = 3.dp)
                    .width((tabWidth - 6.dp).coerceAtLeast(0.dp))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.accentSoft)
                    .border(1.dp, c.accent.copy(alpha = 0.42f), RoundedCornerShape(24.dp))
            )
            Row(Modifier.fillMaxSize()) {
                destinations.forEach { dest ->
                    val isSelected = dest == current
                    val label = stringResource(dest.label)
                    val hasAttention = dest in attentionDestinations
                    val attentionLabel = stringResource(R.string.more_attention_needed, label)
                    val source = remember { MutableInteractionSource() }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = source,
                                indication = ripple(),
                                role = Role.Tab
                            ) { onSelect(dest) }
                            .semantics(mergeDescendants = true) {
                                selected = isSelected
                                contentDescription = if (hasAttention) attentionLabel else label
                            }
                            .testTag("nav_${dest.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.icon,
                                contentDescription = null,
                                tint = if (isSelected) c.accentInk else c.textSecondary,
                                modifier = Modifier.size(if (isSelected) 22.dp else 24.dp)
                            )
                            if (hasAttention) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(c.warning)
                                )
                            }
                        }
                        if (isSelected) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                label,
                                color = c.accentInk,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(c.glassBorder.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }
        }
    }
}
