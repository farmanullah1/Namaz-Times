package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LocalAppColors
import com.example.core.design.Pill
import com.example.prayer.MosqueScheduleDiffReport
import com.example.prayer.SlotDiffStatus
import com.example.prayer.SlotFieldKind

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MosqueDiffPreviewCard(
    report: MosqueScheduleDiffReport,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.diff_summary_header),
    maxVisibleRows: Int = 8
) {
    val c = LocalAppColors.current
    val notEntered = stringResource(R.string.not_entered_label)
    val actionable = report.actionableDiffs

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.glassSurfaceStrong,
        border = BorderStroke(
            1.dp,
            when {
                report.clearedCount > 0 -> c.warning.copy(alpha = 0.6f)
                report.hasChanges -> c.accent.copy(alpha = 0.45f)
                else -> c.glassBorder
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mosque_diff_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            if (!report.hasChanges) {
                Text(
                    text = stringResource(R.string.diff_no_changes),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    modifier = Modifier.testTag("mosque_diff_no_changes")
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (report.changedCount > 0) {
                        Pill(
                            text = "${report.changedCount} ${stringResource(R.string.diff_status_changed)}",
                            color = c.warning,
                            background = c.warning.copy(alpha = 0.14f)
                        )
                    }
                    if (report.addedCount > 0) {
                        Pill(
                            text = "${report.addedCount} ${stringResource(R.string.diff_status_added)}",
                            color = c.success,
                            background = c.success.copy(alpha = 0.14f)
                        )
                    }
                    if (report.clearedCount > 0) {
                        Pill(
                            text = "${report.clearedCount} ${stringResource(R.string.diff_status_cleared)}",
                            color = c.error,
                            background = c.error.copy(alpha = 0.14f)
                        )
                    }
                }
                actionable.take(maxVisibleRows).forEach { diff ->
                    val statusColor = when (diff.status) {
                        SlotDiffStatus.ADDED -> c.success
                        SlotDiffStatus.CHANGED -> c.warning
                        SlotDiffStatus.CLEARED -> c.error
                        SlotDiffStatus.UNCHANGED -> c.textSecondary
                    }
                    val fieldLabel = when (diff.field) {
                        SlotFieldKind.ADHAN -> stringResource(R.string.adhan_label)
                        SlotFieldKind.IQAMAH -> stringResource(R.string.iqamah_label)
                    }
                    val prefix = if (diff.date != null) {
                        "${diff.date} · ${diff.prayer.title} $fieldLabel"
                    } else {
                        "${diff.prayer.title} $fieldLabel"
                    }
                    val beforeText = diff.beforeValue ?: notEntered
                    val afterText = diff.afterValue ?: notEntered
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = prefix,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$beforeText → $afterText",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = statusColor
                        )
                    }
                }
                if (actionable.size > maxVisibleRows) {
                    Text(
                        text = "+${actionable.size - maxVisibleRows} ${stringResource(R.string.diff_more_changes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        }
    }
}
