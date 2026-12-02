package com.example.prayer

import com.example.domain.model.ManualOverride
import com.example.domain.model.PrayerName
import com.example.domain.model.ScheduleEntry
import java.time.LocalDate

enum class SlotDiffStatus {
    ADDED,
    CHANGED,
    CLEARED,
    UNCHANGED
}

enum class SlotFieldKind {
    ADHAN,
    IQAMAH
}

data class MosqueSlotDiff(
    val date: LocalDate?,
    val prayer: PrayerName,
    val field: SlotFieldKind,
    val beforeValue: String?,
    val afterValue: String?,
    val status: SlotDiffStatus
)

data class MosqueScheduleDiffReport(
    val diffs: List<MosqueSlotDiff>,
    val addedCount: Int,
    val changedCount: Int,
    val clearedCount: Int,
    val unchangedCount: Int
) {
    val hasChanges: Boolean get() = addedCount > 0 || changedCount > 0 || clearedCount > 0
    val actionableDiffs: List<MosqueSlotDiff>
        get() = diffs.filter { it.status != SlotDiffStatus.UNCHANGED }
}

/**
 * Computes transparent slot-by-slot differences between existing mosque timetable slots
 * and incoming candidate entries/overrides without fabricating missing values.
 */
object MosqueScheduleDiffCalculator {

    fun diffScheduleEntries(
        existing: List<ScheduleEntry>,
        candidate: List<ScheduleEntry>
    ): MosqueScheduleDiffReport {
        if (candidate.isEmpty()) {
            return MosqueScheduleDiffReport(emptyList(), 0, 0, 0, 0)
        }
        val existingByPrayer = existing.associateBy { it.prayer }
        val candidateByPrayer = candidate.associateBy { it.prayer }
        val diffs = mutableListOf<MosqueSlotDiff>()

        PrayerName.obligatories.forEach { prayer ->
            val oldEntry = existingByPrayer[prayer]
            val newEntry = candidateByPrayer[prayer]
            if (oldEntry != null || newEntry != null) {
                val oldAdhan = oldEntry?.adhan?.takeIf { it.isNotBlank() }
                val newAdhan = newEntry?.adhan?.takeIf { it.isNotBlank() }
                diffs += MosqueSlotDiff(
                    date = null,
                    prayer = prayer,
                    field = SlotFieldKind.ADHAN,
                    beforeValue = oldAdhan,
                    afterValue = newAdhan,
                    status = classify(oldAdhan, newAdhan)
                )

                val oldIqamah = oldEntry?.iqamah?.takeIf { it.isNotBlank() }
                val newIqamah = newEntry?.iqamah?.takeIf { it.isNotBlank() }
                diffs += MosqueSlotDiff(
                    date = null,
                    prayer = prayer,
                    field = SlotFieldKind.IQAMAH,
                    beforeValue = oldIqamah,
                    afterValue = newIqamah,
                    status = classify(oldIqamah, newIqamah)
                )
            }
        }
        return buildReport(diffs)
    }

    fun diffOverrides(
        existing: List<ManualOverride>,
        candidate: List<ManualOverride>
    ): MosqueScheduleDiffReport {
        if (candidate.isEmpty()) {
            return MosqueScheduleDiffReport(emptyList(), 0, 0, 0, 0)
        }
        val existingMap = existing.associateBy { it.date to it.prayer }
        val diffs = mutableListOf<MosqueSlotDiff>()
        candidate.forEach { ov ->
            val prev = existingMap[ov.date to ov.prayer]
            val oldAdhan = prev?.adhan?.takeIf { it.isNotBlank() }
            val newAdhan = ov.adhan?.takeIf { it.isNotBlank() }
            if (oldAdhan != null || newAdhan != null) {
                diffs += MosqueSlotDiff(
                    date = ov.date,
                    prayer = ov.prayer,
                    field = SlotFieldKind.ADHAN,
                    beforeValue = oldAdhan,
                    afterValue = newAdhan,
                    status = classify(oldAdhan, newAdhan)
                )
            }
            val oldIqamah = prev?.iqamah?.takeIf { it.isNotBlank() }
            val newIqamah = ov.iqamah?.takeIf { it.isNotBlank() }
            if (oldIqamah != null || newIqamah != null) {
                diffs += MosqueSlotDiff(
                    date = ov.date,
                    prayer = ov.prayer,
                    field = SlotFieldKind.IQAMAH,
                    beforeValue = oldIqamah,
                    afterValue = newIqamah,
                    status = classify(oldIqamah, newIqamah)
                )
            }
        }
        return buildReport(diffs)
    }

    fun combine(
        entryReport: MosqueScheduleDiffReport,
        overrideReport: MosqueScheduleDiffReport
    ): MosqueScheduleDiffReport {
        val merged = entryReport.diffs + overrideReport.diffs
        return buildReport(merged)
    }

    private fun classify(before: String?, after: String?): SlotDiffStatus = when {
        before == after -> SlotDiffStatus.UNCHANGED
        before == null && after != null -> SlotDiffStatus.ADDED
        before != null && after == null -> SlotDiffStatus.CLEARED
        else -> SlotDiffStatus.CHANGED
    }

    private fun buildReport(diffs: List<MosqueSlotDiff>): MosqueScheduleDiffReport = MosqueScheduleDiffReport(
        diffs = diffs,
        addedCount = diffs.count { it.status == SlotDiffStatus.ADDED },
        changedCount = diffs.count { it.status == SlotDiffStatus.CHANGED },
        clearedCount = diffs.count { it.status == SlotDiffStatus.CLEARED },
        unchangedCount = diffs.count { it.status == SlotDiffStatus.UNCHANGED }
    )
}
