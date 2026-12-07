package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

enum class SyncEntityType(val collectionName: String) {
    PLACE("places"),
    MOSQUE("mosques"),
    SCHEDULE("mosqueSchedules"),
    OVERRIDE("mosqueOverrides"),
    REMINDER_PREF("reminderPrefs"),
    PRAYER_LOG("prayerLogs"),
    QADA("qadaRecords"),
    QURAN_SESSION("quranSessions"),
    QURAN_BOOKMARK("quranBookmarks"),
    DUA("duaJournal"),
    ZAKAT_SNAPSHOT("zakatSnapshots");

    companion object {
        fun fromName(raw: String?): SyncEntityType? = entries.firstOrNull { it.name == raw }
    }
}

@Entity(
    tableName = "sync_tombstones",
    indices = [
        Index(value = ["entityType", "docId"], unique = true),
        Index("deletedAtMillis"),
        Index("syncedAtMillis")
    ]
)
data class SyncTombstoneEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val docId: String,
    val deletedAtMillis: Long,
    val syncedAtMillis: Long? = null
)

object TombstoneIds {
    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    fun sanitizeDocId(raw: String): String {
        if (raw.length in 1..128 && VALID_ID_REGEX.matches(raw)) return raw
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { String.format(Locale.US, "%02x", it) }
            .take(24)
        val prefix = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).trim('_')
        return if (prefix.isNotEmpty()) "${prefix}_$digest" else "id_$digest"
    }

    fun docId(entityType: SyncEntityType, rawRecordId: String): String =
        sanitizeDocId(rawRecordId)

    fun tombstoneDocId(entityType: SyncEntityType, docId: String): String =
        sanitizeDocId("${entityType.name}_$docId")

    fun overrideRawKey(mosqueId: String, date: String, prayerName: String): String =
        "${mosqueId}_${date}_${prayerName}"

    fun reminderPrefRawKey(mosqueId: String, prayerName: String): String =
        "${mosqueId}_${prayerName}"
}
