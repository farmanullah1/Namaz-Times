package com.example.data.repository

import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.TombstoneIds
import com.example.domain.model.AppSettings
import com.example.domain.model.CustomTasbihPreset
import com.example.domain.model.PersonalDuaEntry

internal object SettingsMutations {

    fun incrementTasbih(s: AppSettings, dateIso: String): Pair<AppSettings, Boolean> {
        val target = s.tasbihTarget
        val dailyPrev = s.tasbihDailyHistory[dateIso] ?: 0
        val updatedHistory = (s.tasbihDailyHistory + (dateIso to (dailyPrev + 1)))
            .entries
            .sortedByDescending { it.key }
            .take(30)
            .associate { it.key to it.value }
        val nextLifetime = s.tasbihLifetimeCount + 1
        return if (target > 0 && s.tasbihCount >= target) {
            s.copy(
                tasbihCount = 1,
                tasbihRounds = s.tasbihRounds + 1,
                tasbihDailyHistory = updatedHistory,
                tasbihLifetimeCount = nextLifetime
            ) to false
        } else {
            val next = s.tasbihCount + 1
            val reachedTargetNow = target > 0 && next == target
            s.copy(
                tasbihCount = next,
                tasbihDailyHistory = updatedHistory,
                tasbihLifetimeCount = nextLifetime
            ) to reachedTargetNow
        }
    }

    fun saveCustomTasbihPreset(s: AppSettings, preset: CustomTasbihPreset): AppSettings {
        val existingIdx = s.customTasbihPresets.indexOfFirst { it.id == preset.id }
        val updatedList = if (existingIdx >= 0) {
            s.customTasbihPresets.toMutableList().apply { set(existingIdx, preset) }
        } else {
            s.customTasbihPresets + preset
        }
        return s.copy(
            customTasbihPresets = updatedList,
            selectedTasbihPresetId = preset.id,
            tasbihTarget = preset.target.coerceIn(0, 10_000),
            tasbihCount = 0
        )
    }

    fun toggleBookmarkedRuku(s: AppSettings, rukuKey: String, now: Long): AppSettings {
        val updated = if (s.bookmarkedRukuKeys.contains(rukuKey)) {
            s.bookmarkedRukuKeys - rukuKey
        } else {
            s.bookmarkedRukuKeys + rukuKey
        }
        val stillHasData = updated.contains(rukuKey) || !s.rukuNotes[rukuKey].isNullOrBlank()
        val docId = TombstoneIds.docId(SyncEntityType.QURAN_BOOKMARK, rukuKey)
        return s.copy(
            bookmarkedRukuKeys = updated,
            rukuBookmarkUpdatedAtMillis = if (stillHasData) s.rukuBookmarkUpdatedAtMillis + (rukuKey to now) else s.rukuBookmarkUpdatedAtMillis - rukuKey,
            deletedBookmarkTombstones = if (stillHasData) s.deletedBookmarkTombstones - docId else s.deletedBookmarkTombstones + (docId to now)
        )
    }

    fun saveRukuNote(s: AppSettings, rukuKey: String, note: String, now: Long): AppSettings {
        val clean = note.trim()
        val updated = if (clean.isEmpty()) s.rukuNotes - rukuKey else s.rukuNotes + (rukuKey to clean)
        val stillHasData = s.bookmarkedRukuKeys.contains(rukuKey) || clean.isNotEmpty()
        val docId = TombstoneIds.docId(SyncEntityType.QURAN_BOOKMARK, rukuKey)
        return s.copy(
            rukuNotes = updated,
            rukuBookmarkUpdatedAtMillis = if (stillHasData) s.rukuBookmarkUpdatedAtMillis + (rukuKey to now) else s.rukuBookmarkUpdatedAtMillis - rukuKey,
            deletedBookmarkTombstones = if (stillHasData) s.deletedBookmarkTombstones - docId else s.deletedBookmarkTombstones + (docId to now)
        )
    }

    fun savePersonalDua(s: AppSettings, entry: PersonalDuaEntry, now: Long): AppSettings {
        val stamped = if (entry.updatedAtMillis <= 0L) entry.copy(updatedAtMillis = now) else entry
        val existingIdx = s.personalDuas.indexOfFirst { it.id == stamped.id }
        val updatedList = if (existingIdx >= 0) {
            s.personalDuas.toMutableList().apply { set(existingIdx, stamped) }
        } else {
            listOf(stamped) + s.personalDuas
        }
        val docId = TombstoneIds.docId(SyncEntityType.DUA, stamped.id)
        return s.copy(personalDuas = updatedList, deletedDuaTombstones = s.deletedDuaTombstones - docId)
    }

    fun deletePersonalDua(s: AppSettings, id: String, now: Long): AppSettings {
        val docId = TombstoneIds.docId(SyncEntityType.DUA, id)
        return s.copy(
            personalDuas = s.personalDuas.filterNot { it.id == id },
            deletedDuaTombstones = s.deletedDuaTombstones + (docId to now)
        )
    }
}
