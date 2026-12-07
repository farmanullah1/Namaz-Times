package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.util.Locale

enum class UniversalSearchCategory(val label: String) {
    ALL("All"),
    MOSQUES_PLACES("Mosques & Places"),
    QURAN("Quran"),
    DEVOTION("Devotion"),
    CITIES("Cities"),
    SETTINGS("Settings")
}

sealed interface SearchTarget {
    data class Tab(val route: String) : SearchTarget
    data class Detail(val route: String) : SearchTarget
    data class EditMosque(val mosqueId: String) : SearchTarget
    data class ApplyCityMethod(val city: OfflineCity, val suggestion: SuggestedCalculation) : SearchTarget
}

@Immutable
data class UniversalSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val category: UniversalSearchCategory,
    val target: SearchTarget
)

data class SearchToolEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val route: String,
    val category: UniversalSearchCategory = UniversalSearchCategory.SETTINGS
)

object UniversalSearchEngine {

    val builtInTools: List<SearchToolEntry> = listOf(
        SearchToolEntry(
            id = "tool_adhkar",
            title = "Daily Adhkar · الأذكار",
            subtitle = "Morning, evening & after-prayer remembrances",
            keywords = listOf("adhkar", "sabah", "masa", "dua", "morning", "evening", "remembrance"),
            route = "detail/adhkar",
            category = UniversalSearchCategory.DEVOTION
        ),
        SearchToolEntry(
            id = "tool_names99",
            title = "99 Names of Allah · أسماء الله الحسنى",
            subtitle = "Flashcards, Arabic script & reflection",
            keywords = listOf("99", "names", "asma", "husna", "allah"),
            route = "detail/names_99",
            category = UniversalSearchCategory.DEVOTION
        ),
        SearchToolEntry(
            id = "tool_tasbih",
            title = "Digital Tasbih · تسبيح",
            subtitle = "Dhikr presets, goals & haptic counter",
            keywords = listOf("tasbih", "dhikr", "subhanallah", "alhamdulillah", "allahu akbar"),
            route = "detail/tasbih",
            category = UniversalSearchCategory.DEVOTION
        ),
        SearchToolEntry(
            id = "tool_ramadan",
            title = "Ramadan Companion · رمضان",
            subtitle = "Suhoor & Iftar countdown, Taraweeh & Last 10 Nights log",
            keywords = listOf("ramadan", "suhoor", "iftar", "fasting", "taraweeh", "qadr", "laylatul"),
            route = "detail/ramadan",
            category = UniversalSearchCategory.DEVOTION
        ),
        SearchToolEntry(
            id = "tool_routines",
            title = "Devotional Routines · الأوراد",
            subtitle = "Custom morning, evening & post-salah daily checklists",
            keywords = listOf("routines", "checklist", "habits", "wird", "morning", "evening"),
            route = "detail/routines",
            category = UniversalSearchCategory.DEVOTION
        ),
        SearchToolEntry(
            id = "tool_zakat",
            title = "Zakat, Wealth History & Fidyah",
            subtitle = "Private Nisab calculator & annual local snapshots",
            keywords = listOf("zakat", "nisab", "fidyah", "kaffarah", "wealth", "gold", "silver"),
            route = "detail/zakat"
        ),
        SearchToolEntry(
            id = "tool_history",
            title = "Prayer History & Qada Log",
            subtitle = "Streaks, weekly/monthly analytics & missed prayers",
            keywords = listOf("history", "qada", "streak", "analytics", "heatmap"),
            route = "detail/history"
        ),
        SearchToolEntry(
            id = "tool_hijri",
            title = "Hijri Calendar",
            subtitle = "Umm al-Qura monthly view & ±2 day adjustment",
            keywords = listOf("hijri", "ramadan", "shawwal", "dhul hijjah", "calendar", "lunar"),
            route = "detail/hijri"
        ),
        SearchToolEntry(
            id = "tool_calculation",
            title = "Calculation & Fiqh",
            subtitle = "Method presets, Asr Mithl-1, twilight & offsets",
            keywords = listOf("calculation", "method", "asr", "fiqh", "karachi", "mwl", "umm al-qura", "high latitude"),
            route = "detail/calculation"
        ),
        SearchToolEntry(
            id = "tool_notifications",
            title = "Notifications & Adhan Audio",
            subtitle = "Pre-prayer offsets, snooze, exact alarms & DND silence",
            keywords = listOf("notification", "adhan", "iqamah", "snooze", "dnd", "silence", "alarm"),
            route = "detail/notification"
        ),
        SearchToolEntry(
            id = "tool_location",
            title = "Location & Qasr Travel",
            subtitle = "GPS, place dwell switching & travel distance advisory",
            keywords = listOf("location", "gps", "qasr", "travel", "geofence", "home"),
            route = "detail/location"
        ),
        SearchToolEntry(
            id = "tool_reliability",
            title = "Reliability & Diagnostics",
            subtitle = "Permissions, battery optimization & schedule health",
            keywords = listOf("reliability", "diagnostics", "battery", "permissions", "exact alarm"),
            route = "detail/reliability"
        ),
        SearchToolEntry(
            id = "tool_appearance",
            title = "Appearance, Themes & Text",
            subtitle = "Light, Dark, OLED, Solar Sky, glass depth & font scale",
            keywords = listOf("appearance", "theme", "dark", "amoled", "oled", "glass", "font", "24h"),
            route = "detail/appearance"
        ),
        SearchToolEntry(
            id = "tool_backup",
            title = "Backup, Restore & Cloud Sync",
            subtitle = "Encrypted .namaz.enc.json export & Google Cloud sync",
            keywords = listOf("backup", "restore", "export", "import", "encrypted", "cloud", "sync", "csv", "ics"),
            route = "detail/backup"
        ),
        SearchToolEntry(
            id = "tool_privacy",
            title = "Privacy & App Lock",
            subtitle = "Biometric/device lock, FLAG_SECURE, notification redaction & erase",
            keywords = listOf("privacy", "lock", "biometric", "security", "screenshot", "erase", "delete"),
            route = "detail/privacy"
        ),
        SearchToolEntry(
            id = "tool_mosques",
            title = "Mosque Profiles",
            subtitle = "Manage local mosques & Adhan/Iqamah schedules",
            keywords = listOf("mosque", "masjid", "timetable", "iqamah", "jumuah"),
            route = "detail/mosques",
            category = UniversalSearchCategory.MOSQUES_PLACES
        )
    )

    fun search(
        query: String,
        category: UniversalSearchCategory = UniversalSearchCategory.ALL,
        mosques: List<MosqueProfile> = emptyList(),
        places: List<SavedPlace> = emptyList(),
        bookmarkedSurahs: Set<Int> = emptySet(),
        extraTools: List<SearchToolEntry> = emptyList(),
        limit: Int = 40
    ): List<UniversalSearchResult> {
        val needle = query.trim().lowercase(Locale.ROOT)
        val normNeedle = needle.replace("-", "").replace("'", "").replace(" ", "")
        fun String.matchesQuery(): Boolean {
            if (needle.isEmpty()) return true
            val low = lowercase(Locale.ROOT)
            if (low.contains(needle)) return true
            return normNeedle.length >= 2 && low.replace("-", "").replace("'", "").replace(" ", "").contains(normNeedle)
        }
        val results = mutableListOf<UniversalSearchResult>()

        fun include(cat: UniversalSearchCategory): Boolean =
            category == UniversalSearchCategory.ALL || category == cat

        if (include(UniversalSearchCategory.MOSQUES_PLACES)) {
            mosques.filter { !it.isArchived }.forEach { m ->
                val hit = m.name.matchesQuery() || m.addressLabel.matchesQuery()
                if (hit) {
                    results += UniversalSearchResult(
                        id = "mosque_${m.id}",
                        title = m.name,
                        subtitle = m.addressLabel.ifBlank { m.timezoneId },
                        badge = "Mosque",
                        category = UniversalSearchCategory.MOSQUES_PLACES,
                        target = SearchTarget.EditMosque(m.id)
                    )
                }
            }
            places.filter { it.isEnabled }.forEach { p ->
                val hit = p.displayName.matchesQuery()
                if (hit) {
                    results += UniversalSearchResult(
                        id = "place_${p.id}",
                        title = p.displayName,
                        subtitle = if (p.latitude != null && p.longitude != null) "${p.geofenceRadiusMeters}m saved place" else "Manual place",
                        badge = "Place",
                        category = UniversalSearchCategory.MOSQUES_PLACES,
                        target = SearchTarget.Tab("places")
                    )
                }
            }
        }

        if (include(UniversalSearchCategory.SETTINGS) || include(UniversalSearchCategory.DEVOTION) || include(UniversalSearchCategory.MOSQUES_PLACES)) {
            (builtInTools + extraTools).filter { include(it.category) }.forEach { tool ->
                val hit = tool.title.matchesQuery() ||
                    tool.subtitle.matchesQuery() ||
                    tool.keywords.any { it.contains(needle) }
                if (hit) {
                    results += UniversalSearchResult(
                        id = tool.id,
                        title = tool.title,
                        subtitle = tool.subtitle,
                        badge = if (tool.category == UniversalSearchCategory.DEVOTION) "Devotion" else "Tool",
                        category = tool.category,
                        target = SearchTarget.Detail(tool.route)
                    )
                }
            }
        }

        if (include(UniversalSearchCategory.QURAN)) {
            val surahCap = if (needle.isEmpty()) 5 else 25
            QuranStructureData.surahs
                .filter { surah ->
                    surah.nameEnglish.matchesQuery() ||
                        surah.nameArabic.contains(query.trim()) ||
                        surah.number.toString() == needle ||
                        "juz ${surah.juzNumber}".contains(needle)
                }
                .take(surahCap)
                .forEach { surah ->
                    val mark = if (surah.number in bookmarkedSurahs) " · Bookmarked" else ""
                    results += UniversalSearchResult(
                        id = "surah_${surah.number}",
                        title = "${surah.number}. ${surah.nameEnglish} (${surah.nameArabic})",
                        subtitle = "Juz ${surah.juzNumber} · ${surah.rukusCount} Rukus$mark",
                        badge = "Quran",
                        category = UniversalSearchCategory.QURAN,
                        target = SearchTarget.Tab("quran")
                    )
                }
        }

        if (include(UniversalSearchCategory.DEVOTION) && needle.isNotEmpty()) {
            DevotionalCatalog.adhkarItems.filter { item ->
                item.titleEnglish.matchesQuery() ||
                    item.transliteration.matchesQuery() ||
                    item.arabic.contains(query.trim())
            }.take(8).forEach { item ->
                results += UniversalSearchResult(
                    id = "adhkar_${item.id}",
                    title = item.titleEnglish,
                    subtitle = "${item.category.title} · ${item.transliteration}",
                    badge = "Adhkar",
                    category = UniversalSearchCategory.DEVOTION,
                    target = SearchTarget.Detail("detail/adhkar")
                )
            }
            AsmaUlHusnaCatalog.all.filter { item ->
                item.transliteration.matchesQuery() ||
                    item.meaning.matchesQuery() ||
                    item.arabic.contains(query.trim())
            }.take(6).forEach { item ->
                results += UniversalSearchResult(
                    id = "asma_${item.number}",
                    title = "${item.number}. ${item.transliteration} (${item.arabic})",
                    subtitle = item.meaning,
                    badge = "99 Names",
                    category = UniversalSearchCategory.DEVOTION,
                    target = SearchTarget.Detail("detail/names_99")
                )
            }
        }

        if (include(UniversalSearchCategory.CITIES)) {
            val cityCap = if (needle.isEmpty()) 4 else 12
            OfflineCityCatalog.search(query).take(cityCap).forEach { city ->
                val suggestion = OfflineCityCatalog.suggestedCalculationFor(city)
                results += UniversalSearchResult(
                    id = "city_${city.id}",
                    title = city.displayLabel,
                    subtitle = "${city.timezoneId} · Suggested: ${suggestion.preset.title}",
                    badge = "Offline City",
                    category = UniversalSearchCategory.CITIES,
                    target = SearchTarget.ApplyCityMethod(city, suggestion)
                )
            }
        }

        return results.distinctBy { it.id }.take(limit)
    }
}
