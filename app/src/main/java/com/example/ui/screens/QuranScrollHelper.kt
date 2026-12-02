package com.example.ui.screens

import com.example.domain.model.QuranStructureData
import com.example.domain.model.SurahInfo

internal object QuranScrollHelper {
    const val COMPACT_HEADER_COUNT = 5
    const val TABLET_HEADER_COUNT = 2

    fun computeTargetIndex(
        isCompact: Boolean,
        visibleSurahs: List<SurahInfo>,
        targetSurahNumber: Int
    ): Int? {
        val offset = visibleSurahs.indexOfFirst { it.number == targetSurahNumber }
        if (offset < 0) return null
        val headerCount = if (isCompact) COMPACT_HEADER_COUNT else TABLET_HEADER_COUNT
        return headerCount + offset
    }

    fun computeVisibleSurahs(
        selectedJuzNumber: Int,
        surahQuery: String,
        activeFilter: QuranRukuFilter,
        bookmarkedKeys: Set<String>,
        rukuNotes: Map<String, String>
    ): List<SurahInfo> {
        val needle = surahQuery.trim()
        val baseList = when {
            needle.isNotEmpty() -> {
                val juzMatch = Regex("^juz\\s*(\\d+)$", RegexOption.IGNORE_CASE).matchEntire(needle)
                    ?.groupValues?.getOrNull(1)?.toIntOrNull()
                QuranStructureData.surahs.filter { surah ->
                    surah.nameEnglish.contains(needle, ignoreCase = true) ||
                        surah.nameArabic.contains(needle, ignoreCase = true) ||
                        surah.number.toString() == needle ||
                        (juzMatch != null && surah.juzNumber == juzMatch) ||
                        rukuNotes.entries.any { (key, note) ->
                            key.startsWith("${surah.nameEnglish}:") &&
                                note.contains(needle, ignoreCase = true)
                        }
                }
            }
            activeFilter != QuranRukuFilter.ALL -> QuranStructureData.surahs
            else -> QuranStructureData.surahsForJuz(selectedJuzNumber)
        }
        return when (activeFilter) {
            QuranRukuFilter.ALL -> baseList
            QuranRukuFilter.BOOKMARKED -> baseList.filter { surah ->
                bookmarkedKeys.any { it.startsWith("${surah.nameEnglish}:") }
            }
            QuranRukuFilter.WITH_NOTES -> baseList.filter { surah ->
                rukuNotes.entries.any { (key, note) ->
                    key.startsWith("${surah.nameEnglish}:") && note.isNotBlank()
                }
            }
            QuranRukuFilter.MAKKI -> baseList.filter { !it.isMadani }
            QuranRukuFilter.MADANI -> baseList.filter { it.isMadani }
        }
    }
}
