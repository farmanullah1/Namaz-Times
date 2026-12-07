package com.example.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.FrostedCard
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.domain.model.QasrStatus

@Composable
fun TodayQasrCard(
    status: QasrStatus,
    onOpenPlaces: () -> Unit
) {
    val c = LocalAppColors.current
    FrostedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_qasr_advisory_card")
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Luggage,
                    contentDescription = null,
                    tint = c.accentInk,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = status.advisoryTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Pill(
                    text = if (status.isManualOverride) "Manual" else "Advisory",
                    color = c.accentInk,
                    background = c.accentSoft
                )
            }
            Text(
                text = status.advisoryBody,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onOpenPlaces,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("today_qasr_manage_button")
                ) {
                    Text("Travel & places", color = c.accentInk)
                }
            }
        }
    }
}
