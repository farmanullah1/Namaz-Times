package com.example.ui.screens

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.core.design.LocalAppColors
import com.example.core.design.LocalUse24HourClock
import com.example.core.design.findActivity
import com.example.core.time.formatClock
import com.example.data.local.PrayerHistoryRecord
import com.example.domain.model.PrayerName
import com.example.prayer.IcsCalendarScope
import com.example.prayer.MonthlyTimetableBuilder
import com.example.prayer.TodayContext
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.components.FiqhGuideDialog
import com.example.ui.components.SoundSelectorSheet
import com.example.ui.today.PrayerRowUi
import com.example.ui.today.ShareTimetableSheet
import com.example.ui.today.TimetableCardSharer
import com.example.ui.today.buildShareTimetableText
import kotlinx.coroutines.launch
import java.time.ZoneId

@Composable
internal fun TodayScreenModalsHost(
    state: AppUiState,
    viewModel: AppViewModel,
    today: TodayContext?,
    zone: ZoneId,
    prayerRows: List<PrayerRowUi>,
    completed: Map<PrayerName, PrayerHistoryRecord>,
    showMonthlyTimetable: Boolean,
    showShareSheet: Boolean,
    showQuickSwitch: Boolean,
    showMarkDialog: Boolean,
    detailPrayer: PrayerName?,
    showSoundSheet: Boolean,
    showFiqhGuide: Boolean,
    onDismissMonthlyTimetable: () -> Unit,
    onDismissShareSheet: () -> Unit,
    onDismissQuickSwitch: () -> Unit,
    onDismissMarkDialog: () -> Unit,
    onDismissDetailPrayer: () -> Unit,
    onDismissSoundSheet: () -> Unit,
    onDismissFiqhGuide: () -> Unit,
    onExportCsv: () -> Unit,
    onExportIcs: (IcsCalendarScope) -> Unit,
    onExportPdf: () -> Unit,
    onOpenPlaces: () -> Unit
) {
    val context = LocalContext.current
    val c = LocalAppColors.current
    val use24Hour = LocalUse24HourClock.current
    val scope = rememberCoroutineScope()

    if (showMonthlyTimetable) {
        val monthlyDays = remember(state.today, state.snapshot, state.settings) {
            viewModel.buildMonthlyTimetable()
        }
        MonthlyTimetableDialog(
            days = monthlyDays,
            mosqueName = today?.mosque?.name ?: "Calculated Prayer Schedule",
            zone = zone,
            use24Hour = use24Hour,
            onShare = {
                val text = MonthlyTimetableBuilder.formatShareText(
                    days = monthlyDays,
                    title = today?.mosque?.name ?: "Calculated Prayer Schedule",
                    zone = zone,
                    use24Hour = use24Hour
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                val chooser = Intent.createChooser(sendIntent, "Share 30-day timetable").apply {
                    if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(chooser)
                }.onFailure { err ->
                    viewModel.reportError("Share", err.message ?: "No app available to share this 30-day schedule.")
                }
            },
            onExportCsv = onExportCsv,
            onExportIcs = onExportIcs,
            onExportPdf = onExportPdf,
            onDismiss = onDismissMonthlyTimetable
        )
    }

    if (showShareSheet) {
        ShareTimetableSheet(
            onDismiss = onDismissShareSheet,
            onShareImage = {
                onDismissShareSheet()
                val sunriseLabel = today?.sunrise?.let { formatClock(it, zone, use24Hour) }
                scope.launch {
                    TimetableCardSharer.shareAsImageCardAsync(
                        context = context,
                        colors = c,
                        today = today,
                        prayerRows = prayerRows,
                        hijriFormatted = state.hijri?.formatted,
                        sunriseLabel = sunriseLabel
                    ).onFailure { err ->
                        viewModel.reportError(
                            area = "Share",
                            message = err.message ?: "Could not render timetable card for sharing."
                        )
                    }
                }
            },
            onShareText = {
                onDismissShareSheet()
                val text = buildShareTimetableText(today, prayerRows, state.hijri?.formatted)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                val chooser = Intent.createChooser(sendIntent, "Share prayer schedule").apply {
                    if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(chooser)
                }.onFailure { err ->
                    viewModel.reportError(
                        area = "Share",
                        message = err.message ?: "No app available to share this prayer schedule."
                    )
                }
            },
            onExportCsv = onExportCsv,
            onExportIcs = onExportIcs,
            onExportPdf = onExportPdf
        )
    }

    if (showQuickSwitch) {
        SmartQuickSwitchSheet(
            state = state,
            mosques = state.snapshot.mosques.filter { it.isEnabled && !it.isArchived },
            onSelectMosque = { mosque ->
                val linkedPlace = state.snapshot.places.firstOrNull { it.mosqueProfileId == mosque.id }
                viewModel.selectManual(mosque.id, linkedPlace?.id)
                onDismissQuickSwitch()
            },
            onSelectTemporary = { mosque, hours ->
                val linkedPlace = state.snapshot.places.firstOrNull { it.mosqueProfileId == mosque.id }
                viewModel.selectTemporary(mosque.id, linkedPlace?.id, hours)
                onDismissQuickSwitch()
            },
            onReturnToAutomatic = {
                viewModel.returnToAutomatic()
                onDismissQuickSwitch()
            },
            onUseCalculated = {
                viewModel.useCalculatedForCurrentLocation()
                onDismissQuickSwitch()
            },
            onManagePlaces = {
                onDismissQuickSwitch()
                onOpenPlaces()
            },
            onDismiss = onDismissQuickSwitch
        )
    }

    if (showMarkDialog) {
        MarkPrayedDialog(
            defaultPrayer = today?.next?.prayer ?: PrayerName.FAJR,
            onDismiss = onDismissMarkDialog,
            onSave = { prayer, prayContext, tags, note ->
                viewModel.markPrayed(prayer, prayContext, tags, note)
                onDismissMarkDialog()
            }
        )
    }

    detailPrayer?.let { prayer ->
        val resolved = today?.resolved?.get(prayer)
        PrayerDetailDialog(
            prayer = prayer,
            resolved = resolved,
            record = completed[prayer],
            zone = zone,
            mosqueName = today?.mosque?.name,
            onDismiss = onDismissDetailPrayer,
            onMarkPrayed = {
                viewModel.markPrayed(prayer, "Mosque", "", "")
                onDismissDetailPrayer()
            },
            onUndo = { record ->
                record?.let { viewModel.undoPrayed(it.id) }
                onDismissDetailPrayer()
            }
        )
    }

    if (showSoundSheet) {
        SoundSelectorSheet(
            settings = state.settings,
            onSetSoundMode = { mode, uri -> viewModel.setReminderSound(mode, uri) },
            onSetSpokenAnnouncement = { enabled -> viewModel.setSpokenAnnouncements(enabled) },
            onTestSound = { viewModel.testReminderSound() },
            onDismiss = onDismissSoundSheet,
            isPlaying = state.isAudioPreviewPlaying
        )
    }

    if (showFiqhGuide) {
        FiqhGuideDialog(onDismiss = onDismissFiqhGuide)
    }
}
