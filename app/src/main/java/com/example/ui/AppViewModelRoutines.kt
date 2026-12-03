package com.example.ui

import com.example.domain.model.DevotionalRoutine
import com.example.prayer.MonthlyTimetablePdfExporter
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId

fun AppViewModel.duplicateMosque(mosqueId: String) = placesSettings.duplicateMosque(mosqueId)

fun AppViewModel.clearPastManualOverrides(mosqueId: String, beforeDate: LocalDate = LocalDate.now()) =
    placesSettings.clearPastManualOverrides(mosqueId, beforeDate)

fun AppViewModel.toggleTaraweehDate(dateIso: String) = preferences.toggleTaraweehDate(dateIso)

fun AppViewModel.setTaraweehRakaat(rakaat: Int) = preferences.setTaraweehRakaat(rakaat)

fun AppViewModel.toggleLastTenDeed(nightKey: String, deedId: String) =
    preferences.toggleLastTenDeed(nightKey, deedId)

fun AppViewModel.saveDevotionalRoutine(routine: DevotionalRoutine) =
    preferences.saveDevotionalRoutine(routine)

fun AppViewModel.deleteDevotionalRoutine(routineId: String) =
    preferences.deleteDevotionalRoutine(routineId)

fun AppViewModel.toggleRoutineStep(dateIso: String, stepKey: String) =
    preferences.toggleRoutineStep(dateIso, stepKey)

fun AppViewModel.adoptRoutineTemplates() = preferences.adoptRoutineTemplates()

fun AppViewModel.exportTimetablePdf(output: OutputStream, days: Int = 30) {
    val state = uiState.value
    val zone = state.today?.zone ?: ZoneId.systemDefault()
    val mosqueTitle = state.today?.mosque?.name ?: "Calculated Prayer Schedule"
    val timetableDays = buildMonthlyTimetable(days = days)
    MonthlyTimetablePdfExporter.writePdf(
        days = timetableDays,
        mosqueTitle = mosqueTitle,
        zone = zone,
        use24Hour = state.settings.use24HourClock,
        output = output
    )
}
