package com.example.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.LocalAppColors

@Composable
fun GlassNavigationRail(
    destinations: List<AppDestination>,
    current: AppDestination,
    attentionDestinations: Set<AppDestination>,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAppColors.current
    val shape = RoundedCornerShape(28.dp)

    NavigationRail(
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(c.glassSurfaceStrong)
            .border(1.dp, c.glassBorder, shape)
            .testTag("navigation_rail"),
        containerColor = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            destinations.forEach { dest ->
                val isSelected = dest == current
                val label = stringResource(dest.label)
                val hasAttention = dest in attentionDestinations
                val attentionLabel = stringResource(R.string.more_attention_needed, label)
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onSelect(dest) },
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {
                            contentDescription = if (hasAttention) attentionLabel else label
                        }
                        .testTag("nav_${dest.route}"),
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = c.accentInk,
                        selectedTextColor = c.accentInk,
                        indicatorColor = c.accentSoft,
                        unselectedIconColor = c.textSecondary,
                        unselectedTextColor = c.textSecondary
                    ),
                    icon = {
                        Box {
                            Icon(
                                imageVector = if (isSelected) dest.selectedIcon else dest.icon,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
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
                    },
                    label = {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}
