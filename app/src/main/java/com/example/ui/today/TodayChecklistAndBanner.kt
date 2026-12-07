package com.example.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brightness5
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassCard
import com.example.core.design.LocalAppColors
import com.example.domain.model.PrayerName
import com.example.prayer.TodayContext
import com.example.ui.AppUiState

@Composable
internal fun SetupChecklistCard(
    state: AppUiState,
    onOpenMosques: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenNotifications: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    val hasMosque = state.snapshot.mosques.any { it.isEnabled && !it.isArchived }
    val remindersReady = state.settings.remindersEnabled && state.notificationsAllowed
    val locationReady = state.locationPermissionGranted || state.snapshot.places.isNotEmpty()
    val allDone = hasMosque && remindersReady && locationReady

    AnimatedVisibility(visible = !state.settings.setupChecklistDismissed && !allDone) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Finish setup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss setup checklist",
                        tint = c.textSecondary
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChecklistActionRow("Add mosque & timetable", hasMosque, onOpenMosques)
                ChecklistActionRow("Allow Adhan reminders", remindersReady, onOpenNotifications)
                ChecklistActionRow("Save a place or allow location", locationReady, onOpenPlaces)
            }
        }
    }
}

@Composable
private fun ChecklistActionRow(
    title: String,
    done: Boolean,
    onClick: () -> Unit
) {
    val c = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (done) c.success.copy(alpha = 0.12f) else c.glassSurfaceStrong)
            .clickable(enabled = !done, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) c.success else c.accentInk,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) c.textSecondary else c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!done) {
            Text("Set up", style = MaterialTheme.typography.labelMedium, color = c.accentInk)
        }
    }
}

internal fun buildPriorityBanner(
    state: AppUiState,
    today: TodayContext?,
    onEnableReminders: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRepairReminders: () -> Unit,
    onOpenMosques: () -> Unit
): PriorityBanner? {
    val candidates = mutableListOf<PriorityBanner>()
    if (!state.settings.remindersEnabled) {
        candidates += PriorityBanner(
            message = "Prayer reminders are turned off. Prayer times and tracking still work.",
            actionLabel = "Turn on reminders",
            icon = Icons.Outlined.NotificationsOff,
            extraIssueCount = 0,
            onAction = onEnableReminders
        )
    } else {
        if (!state.notificationsAllowed) {
            candidates += PriorityBanner(
                message = "Notifications are blocked by Android, so Adhan alerts cannot appear.",
                actionLabel = "Open notification settings",
                icon = Icons.Outlined.NotificationsOff,
                extraIssueCount = 0,
                onAction = onOpenNotificationSettings
            )
        } else if (!state.adhanChannelEnabled) {
            candidates += PriorityBanner(
                message = "The Prayer Adhan notification channel is turned off.",
                actionLabel = "Open channel settings",
                icon = Icons.Outlined.NotificationsOff,
                extraIssueCount = 0,
                onAction = onOpenNotificationSettings
            )
        }
        if (!state.exactAlarmAvailable) {
            candidates += PriorityBanner(
                message = "Exact alarms are restricted; Android may delay Adhan notifications.",
                actionLabel = "Allow exact alarms",
                icon = Icons.Outlined.WarningAmber,
                extraIssueCount = 0,
                onAction = onOpenExactAlarmSettings
            )
        }
        if (state.settings.remindersNeedRepair) {
            candidates += PriorityBanner(
                message = "Some alarms could not be armed after your last timetable update.",
                actionLabel = "Repair reminders",
                icon = Icons.Outlined.WarningAmber,
                extraIssueCount = 0,
                onAction = onRepairReminders
            )
        }
    }
    if (today == null || today.mosque == null) {
        candidates += PriorityBanner(
            message = "No mosque timetable is active. Showing calculated fallback times.",
            actionLabel = "Choose or add a mosque",
            icon = Icons.Outlined.Mosque,
            extraIssueCount = 0,
            onAction = onOpenMosques
        )
    } else if (!today.travelMode && today.timetable?.hasAnyTime == false) {
        candidates += PriorityBanner(
            message = "${today.mosque.name} has no entered times yet. Calculated estimates are shown.",
            actionLabel = "Enter timetable",
            icon = Icons.Outlined.Mosque,
            extraIssueCount = 0,
            onAction = onOpenMosques
        )
    }

    val top = candidates.firstOrNull() ?: return null
    val extra = (state.reliabilityIssueCount - 1).coerceAtLeast(0).coerceAtLeast(candidates.size - 1)
    return top.copy(extraIssueCount = extra)
}

internal fun iconForPrayer(prayer: PrayerName): ImageVector = when (prayer) {
    PrayerName.FAJR -> Icons.Outlined.WbTwilight
    PrayerName.DHUHR -> Icons.Outlined.WbSunny
    PrayerName.ASR -> Icons.Outlined.Brightness5
    PrayerName.MAGHRIB -> Icons.Outlined.NightsStay
    PrayerName.ISHA -> Icons.Outlined.DarkMode
}
