package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppLayout
import com.example.core.design.ErrorBanner
import com.example.core.design.FrostedCard
import com.example.core.design.InfoBanner
import com.example.core.design.JetBrainsMonoFamily
import com.example.core.design.LabeledValue
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.Pill
import com.example.core.design.ScreenHeader
import com.example.core.design.SecondaryButton
import com.example.core.time.formatClock
import com.example.navigation.LocalContentPadding
import com.example.navigation.PermissionActions
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReliabilityScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    permissions: PermissionActions,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val settings = state.settings
    val zone = state.today?.zone ?: ZoneId.systemDefault()
    val stampFormatter = remember { DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault()) }
    val lastRebuild = settings.lastSuccessfulRebuildMillis?.let { millis ->
        Instant.ofEpochMilli(millis).atZone(zone).format(stampFormatter)
    }
    val horizonLabel = if (state.schedulingHorizonStartMillis != null && state.schedulingHorizonEndMillis != null) {
        val start = Instant.ofEpochMilli(state.schedulingHorizonStartMillis).atZone(zone).format(stampFormatter)
        val end = Instant.ofEpochMilli(state.schedulingHorizonEndMillis).atZone(zone).format(stampFormatter)
        "$start – $end"
    } else {
        "No armed window"
    }
    val testAlertLabel = if (settings.lastTestAlarmStatus.isNotBlank()) {
        val whenStr = settings.lastTestAlarmAtMillis?.let {
            Instant.ofEpochMilli(it).atZone(zone).format(stampFormatter)
        }
        if (whenStr != null) "${settings.lastTestAlarmStatus} · $whenStr" else settings.lastTestAlarmStatus
    } else {
        "Not run yet"
    }

    val coreChecksFailed = listOf(
        state.notificationsAllowed,
        state.adhanChannelEnabled,
        state.exactAlarmAvailable,
        state.batteryOptimizationIgnored,
        state.bootReceiverEnabled,
        !settings.remindersNeedRepair,
        settings.lastRebuildSucceeded
    ).count { !it } + if (settings.prayerSilenceEnabled && !state.dndPolicyAccessGranted) 1 else 0

    val healthText = when {
        !settings.remindersEnabled && coreChecksFailed == 0 -> "Reminders paused"
        !settings.remindersEnabled -> "Paused · $coreChecksFailed issue(s)"
        coreChecksFailed > 0 -> "Action needed ($coreChecksFailed)"
        state.armedAlarmCount == 0 -> "No alerts armed"
        else -> "All checks healthy"
    }
    val healthHealthy = settings.remindersEnabled && coreChecksFailed == 0 && state.armedAlarmCount > 0
    val healthColor = when {
        coreChecksFailed > 0 -> c.error
        healthHealthy -> c.success
        else -> c.warning
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.screen_reliability_title),
            subtitle = stringResource(R.string.screen_reliability_subtitle),
            onBack = onBack
        )
        val bottomPad = LocalContentPadding.current.calculateBottomPadding()
        LazyColumn(
            contentPadding = PaddingValues(
                start = AppLayout.ScreenMargin,
                end = AppLayout.ScreenMargin,
                bottom = bottomPad + AppLayout.BottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(AppLayout.CardGap)
        ) {
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Checklist",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .testTag("reliability_overall_pill")
                                    .semantics(mergeDescendants = true) {}
                            ) {
                                Pill(
                                    text = healthText,
                                    color = healthColor,
                                    background = healthColor.copy(alpha = 0.14f)
                                )
                            }
                        }
                        ChecklistRow("Notifications allowed", state.notificationsAllowed)
                        ChecklistRow("Prayer channel enabled", state.adhanChannelEnabled)
                        ChecklistRow("Exact alarms allowed", state.exactAlarmAvailable)
                        ChecklistRow("Battery unrestricted", state.batteryOptimizationIgnored)
                        ChecklistRow("Background location allowed", state.backgroundLocationGranted)
                        if (settings.prayerSilenceEnabled) {
                            ChecklistRow("DND policy access", state.dndPolicyAccessGranted)
                        }
                        ChecklistRow("Reminders need repair", !settings.remindersNeedRepair)
                        ChecklistRow("Boot receiver registered", state.bootReceiverEnabled)
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Latest schedule check",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        LabeledValue("Result", if (settings.lastRebuildSucceeded) "Succeeded" else "Failed")
                        LabeledValue("Reason", settings.lastRebuildReason.ifBlank { "Not recorded" })
                        LabeledValue("When", lastRebuild ?: "Not yet")
                        LabeledValue("Armed reminders", "${state.armedAlarmCount}")
                        LabeledValue("Scheduling horizon", horizonLabel)
                        LabeledValue("Next armed alert", state.nextArmedOccurrenceLabel ?: "None armed")
                        LabeledValue("Last test alert", testAlertLabel)
                        LabeledValue("Schedule update #", "${state.today?.scheduleRevision ?: 0}")
                        LabeledValue("Active mosque", state.today?.mosque?.name ?: "Calculated fallback")
                        LabeledValue("Next prayer", state.today?.next?.prayer?.title ?: "None")
                        val next = state.today?.next
                        val use24Hour = LocalUse24HourClock.current
                        if (next != null) {
                            LabeledValue(
                                "Next instant",
                                formatClock(next.instant, zone, use24Hour)
                            )
                        }
                        val dndRestore = settings.dndRestoreAtMillis
                        if (settings.previousDndFilter != null && dndRestore != null) {
                            val restoreStr = Instant.ofEpochMilli(dndRestore).atZone(zone).format(stampFormatter)
                            LabeledValue("Prayer DND silence", "Active until $restoreStr")
                            SecondaryButton(
                                "Restore DND ringer now",
                                onClick = { viewModel.restoreSilenceNow() },
                                modifier = Modifier.testTag("reliability_restore_dnd_button")
                            )
                        }
                    }
                }
            }
            item {
                FrostedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Actions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        SecondaryButton(
                            "Send 5-second test alert",
                            onClick = { viewModel.sendTestAlarm() },
                            modifier = Modifier.testTag("reliability_test_alarm_button")
                        )
                        SecondaryButton("Rebuild reminders now", onClick = { viewModel.rebuildReminders() })
                        SecondaryButton("Allow exact alarms", onClick = permissions.openExactAlarmSettings)
                        SecondaryButton("Battery optimisation settings", onClick = permissions.openBatterySettings)
                        SecondaryButton("App notification settings", onClick = permissions.openAppNotificationSettings)
                        SecondaryButton("Request background location", onClick = permissions.requestBackgroundLocation)
                    }
                }
            }
            item {
                val c = LocalAppColors.current
                val diagTimeFormat = remember { DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault()) }
                FrostedCard(modifier = Modifier.testTag("diagnostics_log_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Diagnostics & error log",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary
                                )
                                Text(
                                    "Check storage, schedule calculation, and alert health.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                            Pill(
                                text = "${state.diagnosticEvents.count { it.isError }} errors",
                                color = if (state.diagnosticEvents.any { it.isError }) c.error else c.accentInk,
                                background = if (state.diagnosticEvents.any { it.isError }) c.error.copy(alpha = 0.14f) else c.accentSoft
                            )
                        }
                        state.activeErrorBanner?.let { activeErr ->
                            ErrorBanner(
                                title = activeErr.title,
                                message = activeErr.message,
                                actionLabel = activeErr.actionLabel,
                                onAction = if (activeErr.onRetry != null) {
                                    { viewModel.triggerErrorBannerRetry() }
                                } else null,
                                onDismiss = { viewModel.clearErrorBanner() }
                            )
                        }
                        SecondaryButton(
                            "Run self-check",
                            onClick = { viewModel.runDiagnosticsSelfCheck() },
                            modifier = Modifier.testTag("diagnostics_run_self_check")
                        )
                        if (state.diagnosticEvents.isEmpty()) {
                            Text(
                                "No errors or self-check events recorded in this session yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        } else {
                            state.diagnosticEvents.take(8).forEach { event ->
                                val stamp = Instant.ofEpochMilli(event.timestampMillis)
                                    .atZone(zone)
                                    .format(diagTimeFormat)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (event.isError) c.error.copy(alpha = 0.08f) else c.glassSurfaceStrong
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stamp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = c.textSecondary
                                    )
                                    Text(
                                        text = event.area,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (event.isError) c.error else c.accentInk
                                    )
                                    Text(
                                        text = event.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (event.isError) c.error else c.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                OemBatteryGuideCard(onOpenBatterySettings = permissions.openBatterySettings)
            }
            item {
                InfoBanner(
                    "If Android restricts background apps on your phone, allowing exact alarms and removing battery limits keeps prayer notifications arriving on time."
                )
            }
        }
    }
}

@Composable
private fun OemBatteryGuideCard(
    onOpenBatterySettings: () -> Unit
) {
    val c = LocalAppColors.current
    val manufacturer = remember { (Build.MANUFACTURER ?: "Android").trim() }
    val normalized = manufacturer.lowercase(Locale.US)
    val guideSteps = remember(normalized) {
        when {
            "samsung" in normalized -> listOf(
                "Open Settings → Apps → Namaz Times → Battery and choose Unrestricted.",
                "In Device Care → Battery → Background usage limits, add Namaz Times to Never sleeping apps."
            )
            "xiaomi" in normalized || "redmi" in normalized || "poco" in normalized -> listOf(
                "Enable Autostart for Namaz Times under Security → Permissions → Autostart.",
                "Set Battery saver to No restrictions in App Info → Battery saver."
            )
            "oneplus" in normalized || "oppo" in normalized || "realme" in normalized -> listOf(
                "App Info → Battery usage → Allow background activity and Allow auto launch.",
                "Lock Namaz Times in Recents if aggressive cleanup is enabled."
            )
            "vivo" in normalized || "iqoo" in normalized -> listOf(
                "Settings → Battery → Background power consumption management → Allow high background usage for Namaz Times."
            )
            "huawei" in normalized || "honor" in normalized -> listOf(
                "Settings → Battery → App launch → Disable Manage automatically for Namaz Times and enable all three manual toggles."
            )
            else -> listOf(
                "Open App Info → App battery usage → Choose Unrestricted so Doze never delays scheduled prayer alarms.",
                "Keep Alarms & reminders allowed on Android 12+ devices."
            )
        }
    }

    FrostedCard(modifier = Modifier.testTag("oem_battery_guide_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "OEM Battery Survival Guide",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Pill(manufacturer.ifBlank { "Android" }, color = c.accentInk, background = c.accentSoft)
            }
            guideSteps.forEachIndexed { idx, step ->
                Text(
                    "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            SecondaryButton(
                "Open battery optimization settings",
                onClick = onOpenBatterySettings
            )
        }
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalAppColors.current.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Pill(if (ok) "OK" else "Action needed")
    }
}
