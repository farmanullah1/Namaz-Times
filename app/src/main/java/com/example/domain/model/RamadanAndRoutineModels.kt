package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.time.Duration
import java.time.Instant

enum class RoutineReminderAnchor(
    val key: String,
    val label: String,
    val prayer: PrayerName,
    val isBefore: Boolean
) {
    NONE("none", "No alarm", PrayerName.FAJR, false),
    BEFORE_FAJR("before_fajr", "Before Fajr", PrayerName.FAJR, true),
    AFTER_FAJR("after_fajr", "After Fajr", PrayerName.FAJR, false),
    AFTER_DHUHR("after_dhuhr", "After Dhuhr", PrayerName.DHUHR, false),
    AFTER_ASR("after_asr", "After Asr", PrayerName.ASR, false),
    AFTER_MAGHRIB("after_maghrib", "After Maghrib", PrayerName.MAGHRIB, false),
    AFTER_ISHA("after_isha", "After Isha", PrayerName.ISHA, false);

    companion object {
        fun fromKey(key: String?): RoutineReminderAnchor =
            entries.firstOrNull { it.key == key || it.name == key } ?: NONE
    }
}

@Immutable
data class DevotionalRoutine(
    val id: String,
    val title: String,
    val windowLabel: String = "Anytime",
    val steps: List<String> = emptyList(),
    val reminderAnchor: RoutineReminderAnchor = RoutineReminderAnchor.NONE,
    val reminderOffsetMinutes: Int = 15
)

object DevotionalRoutineTemplates {
    val suggested: List<DevotionalRoutine> = listOf(
        DevotionalRoutine(
            id = "tpl_morning",
            title = "Morning Shield",
            windowLabel = "After Fajr",
            steps = listOf(
                "Recite Ayat al-Kursi once",
                "Recite Al-Ikhlas, Al-Falaq & An-Nas (3x)",
                "Morning Tawhid & Sayyid al-Istighfar"
            )
        ),
        DevotionalRoutine(
            id = "tpl_after_salah",
            title = "Post-Salah Remembrance",
            windowLabel = "After Fard",
            steps = listOf(
                "Astaghfirullah (3x) & Allahumma Anta as-Salam",
                "SubhanAllah 33x · Alhamdulillah 33x · Allahu Akbar 33x",
                "Ayat al-Kursi before leaving prayer mat"
            )
        ),
        DevotionalRoutine(
            id = "tpl_night",
            title = "Before Sleep",
            windowLabel = "After Isha",
            steps = listOf(
                "Witr & evening Istighfar",
                "Last two verses of Surah Al-Baqarah",
                "Three Quls with cupped hands (3x)"
            )
        )
    )
}

object RamadanCatalog {
    val lastTenDeeds: List<Pair<String, String>> = listOf(
        "qiyam" to "Qiyam / Tahajjud night prayer",
        "quran" to "Quran recitation / Juz portion",
        "dua" to "Laylatul Qadr Du'a (Allahumma innaka 'Afuwwun...)",
        "charity" to "Charity / Sadaqah given or planned"
    )

    val oddNights: Set<Int> = setOf(21, 23, 25, 27, 29)
    val lastTenNights: IntRange = 21..30
}

@Immutable
data class RamadanWindowSummary(
    val suhoorEndInstant: Instant?,
    val iftarInstant: Instant?,
    val activeCountdownLabel: String,
    val countdownMillis: Long?,
    val fastingDaysLogged: Int,
    val taraweehNightsLogged: Int
)

object RamadanSunnahHelper {

    fun summarize(
        now: Instant,
        todayFajr: Instant?,
        nextFajr: Instant?,
        todayMaghrib: Instant?,
        fastingDates: Set<String>,
        taraweehDates: Set<String>
    ): RamadanWindowSummary {
        val suhoorTarget = when {
            todayFajr != null && now.isBefore(todayFajr) -> todayFajr
            nextFajr != null -> nextFajr
            else -> todayFajr
        }
        val (label, millis) = when {
            todayFajr != null && now.isBefore(todayFajr) ->
                "Suhoor closes (Fajr)" to Duration.between(now, todayFajr).toMillis().coerceAtLeast(0L)
            todayMaghrib != null && now.isBefore(todayMaghrib) ->
                "Until Iftar (Maghrib)" to Duration.between(now, todayMaghrib).toMillis().coerceAtLeast(0L)
            nextFajr != null && now.isBefore(nextFajr) ->
                "Next Suhoor closes" to Duration.between(now, nextFajr).toMillis().coerceAtLeast(0L)
            todayMaghrib != null ->
                "Iftar entered today" to null
            else ->
                "Set coordinates or mosque Fajr/Maghrib for countdown" to null
        }
        return RamadanWindowSummary(
            suhoorEndInstant = suhoorTarget,
            iftarInstant = todayMaghrib,
            activeCountdownLabel = label,
            countdownMillis = millis,
            fastingDaysLogged = fastingDates.size,
            taraweehNightsLogged = taraweehDates.size
        )
    }
}
