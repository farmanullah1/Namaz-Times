package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.NamazDatabase
import com.example.domain.model.AppSettings
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class BackupPreview(
    val valid: Boolean,
    val schemaVersion: Int,
    val places: Int = 0,
    val mosques: Int = 0,
    val schedules: Int = 0,
    val entries: Int = 0,
    val overrides: Int = 0,
    val reminderPreferences: Int = 0,
    val history: Int = 0,
    val qada: Int = 0,
    val quranSessions: Int = 0,
    val quranGoals: Int = 0,
    val zakatSnapshots: Int = 0,
    val hasSettings: Boolean = false,
    val errors: List<String> = emptyList()
) {
    val totalRecords: Int
        get() = places + mosques + schedules + entries + overrides + history + qada + quranSessions + zakatSnapshots
}

enum class BackupImportMode { MERGE, REPLACE }

data class BackupRestoreOutcome(
    val preview: BackupPreview,
    val mode: BackupImportMode,
    val settingsApplied: Boolean,
    val settingsSkipped: Boolean,
    val safetyBackupPath: String?,
    val restoredCategories: Map<String, Int>,
    val skippedCategories: List<String>
)

/**
 * Local backup/restore. No code from a backup is ever executed, no audio binaries are imported, and
 * a Replace import writes a safety backup of the current data before touching live tables.
 */
class BackupRepository(
    private val context: Context,
    private val database: NamazDatabase,
    private val settingsRepository: SettingsRepository
) {

    suspend fun exportJson(): String = BackupJsonCodec.exportJson(database, settingsRepository)

    suspend fun exportEncryptedJson(passphrase: String): Result<String> {
        val plain = exportJson()
        return BackupCrypto.encrypt(plain, passphrase)
    }

    fun isEncryptedBackup(raw: String): Boolean = BackupCrypto.isEncryptedEnvelope(raw)

    fun decryptBackup(raw: String, passphrase: String): Result<String> =
        BackupCrypto.decrypt(raw, passphrase)

    fun preview(raw: String): BackupPreview {
        val json = try {
            JSONObject(raw)
        } catch (error: org.json.JSONException) {
            return BackupPreview(
                valid = false,
                schemaVersion = -1,
                errors = listOf("The selected file is not valid JSON.")
            )
        }
        val version = json.optInt("schemaVersion", -1)
        if (version != SCHEMA_VERSION) {
            return BackupPreview(
                valid = false,
                schemaVersion = version,
                errors = listOf("Unsupported backup version ($version). This app supports version $SCHEMA_VERSION.")
            )
        }
        val errors = mutableListOf<String>()
        if (json.optString("app") != "Namaz Times") {
            errors += "The file does not identify itself as a Namaz Times backup."
        }
        val arrayKeys = listOf(
            "places", "mosques", "schedules", "entries", "overrides",
            "reminderPreferences", "history", "qada", "quranSessions", "quranGoals", "zakatSnapshots"
        )
        if (arrayKeys.none { json.has(it) }) {
            errors += "The backup contains no recognizable app data."
        }
        return BackupPreview(
            valid = errors.isEmpty(),
            schemaVersion = version,
            places = json.optJSONArray("places")?.length() ?: 0,
            mosques = json.optJSONArray("mosques")?.length() ?: 0,
            schedules = json.optJSONArray("schedules")?.length() ?: 0,
            entries = json.optJSONArray("entries")?.length() ?: 0,
            overrides = json.optJSONArray("overrides")?.length() ?: 0,
            reminderPreferences = json.optJSONArray("reminderPreferences")?.length() ?: 0,
            history = json.optJSONArray("history")?.length() ?: 0,
            qada = json.optJSONArray("qada")?.length() ?: 0,
            quranSessions = json.optJSONArray("quranSessions")?.length() ?: 0,
            quranGoals = json.optJSONArray("quranGoals")?.length() ?: 0,
            zakatSnapshots = json.optJSONArray("zakatSnapshots")?.length() ?: 0,
            hasSettings = json.optJSONObject("settings") != null,
            errors = errors
        )
    }

    suspend fun import(raw: String, replaceExisting: Boolean): Result<BackupPreview> =
        importWithOutcome(raw, replaceExisting).map { it.preview }

    suspend fun importWithOutcome(raw: String, replaceExisting: Boolean): Result<BackupRestoreOutcome> {
        val preview = preview(raw)
        if (!preview.valid) {
            return Result.failure(IllegalArgumentException(preview.errors.firstOrNull() ?: "Invalid backup."))
        }
        val json = try {
            JSONObject(raw)
        } catch (error: org.json.JSONException) {
            return Result.failure(IllegalArgumentException("The selected file is not valid JSON."))
        }

        val rawSettingsObj = json.optJSONObject("settings")
        val validatedSettings: AppSettings? = if (replaceExisting && rawSettingsObj != null) {
            val check = settingsRepository.validateEncoded(rawSettingsObj.toString())
            if (check.isFailure) {
                return Result.failure(
                    IllegalArgumentException(
                        check.exceptionOrNull()?.message
                            ?: "The settings section in this backup is invalid; nothing was changed."
                    )
                )
            }
            check.getOrNull()
        } else {
            null
        }

        var safetyJson: String? = null
        var safetyBackupPath: String? = null
        if (replaceExisting) {
            safetyJson = exportJson()
            safetyBackupPath = writeSafetyBackup(safetyJson)
            if (safetyBackupPath == null) {
                return Result.failure(
                    IllegalStateException(
                        "Could not write a verified safety backup before Replace. Existing data was not modified."
                    )
                )
            }
        }

        val previousSettings = settingsRepository.current()
        try {
            applyJsonToDatabase(json, replaceExisting)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            return Result.failure(
                IllegalArgumentException(
                    "The import was rolled back. Existing data is unchanged." +
                        (safetyBackupPath?.let { " Safety backup: $it" } ?: "")
                )
            )
        }

        var settingsApplied = false
        var settingsSkipped = false
        if (replaceExisting && validatedSettings != null) {
            try {
                settingsRepository.save(validatedSettings)
                settingsApplied = true
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                runCatching {
                    safetyJson?.let { applyJsonToDatabase(JSONObject(it), replaceExisting = true) }
                    settingsRepository.save(previousSettings)
                }
                return Result.failure(
                    IllegalStateException(
                        "Could not apply settings from the backup; restored previous local data cleanly.",
                        error
                    )
                )
            }
        } else if (!replaceExisting && rawSettingsObj != null) {
            settingsSkipped = true
        }

        val restoredCategories = linkedMapOf<String, Int>().apply {
            if (preview.places > 0) put("Places", preview.places)
            if (preview.mosques > 0) put("Mosques", preview.mosques)
            if (preview.schedules > 0) put("Timetables", preview.schedules)
            if (preview.entries > 0) put("Timetable entries", preview.entries)
            if (preview.overrides > 0) put("Overrides", preview.overrides)
            if (preview.reminderPreferences > 0) put("Reminder rules", preview.reminderPreferences)
            if (preview.history > 0) put("Prayer logs", preview.history)
            if (preview.qada > 0) put("Qada records", preview.qada)
            if (preview.quranSessions > 0) put("Quran sessions", preview.quranSessions)
            if (preview.quranGoals > 0) put("Quran goals", preview.quranGoals)
            if (preview.zakatSnapshots > 0) put("Zakat snapshots", preview.zakatSnapshots)
        }
        val skippedCategories = buildList {
            if (settingsSkipped) add("App settings (kept existing in Merge mode)")
            if (!preview.hasSettings) add("App settings (not present in file)")
        }
        return Result.success(
            BackupRestoreOutcome(
                preview = preview,
                mode = if (replaceExisting) BackupImportMode.REPLACE else BackupImportMode.MERGE,
                settingsApplied = settingsApplied,
                settingsSkipped = settingsSkipped,
                safetyBackupPath = safetyBackupPath,
                restoredCategories = restoredCategories,
                skippedCategories = skippedCategories
            )
        )
    }

    suspend fun clearAllLocalData(autoBackupManager: AutoBackupManager): Result<Unit> = try {
        database.withTransaction { wipeAll() }
        settingsRepository.resetLocalSettings(keepOnboardingComplete = true)
        autoBackupManager.clearAllSnapshots()
        safetyBackupDir().listFiles()?.forEach { runCatching { it.delete() } }
        Result.success(Unit)
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private suspend fun applyJsonToDatabase(json: JSONObject, replaceExisting: Boolean) {
        database.withTransaction {
            if (replaceExisting) wipeAll()
            BackupJsonCodec.importAllTables(database, json)
        }
    }

    fun safetyBackupDir(): File = File(context.filesDir, "safety_backups").apply { mkdirs() }

    /**
     * Durable snapshot of current data in app-private filesDir, written atomically and verified
     * before a Replace import touches live tables.
     */
    private fun writeSafetyBackup(currentExport: String): String? {
        return try {
            val dir = safetyBackupDir()
            val stamp = System.currentTimeMillis()
            val target = File(dir, "namaz-times-safety-$stamp.json")
            val tmp = File(dir, "namaz-times-safety-$stamp.json.tmp")
            tmp.writeText(currentExport)
            val verified = preview(tmp.readText())
            if (!verified.valid) {
                tmp.delete()
                return null
            }
            try {
                Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            }
            dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(3)
                ?.forEach { runCatching { it.delete() } }
            target.absolutePath
        } catch (error: Exception) {
            null
        }
    }

    private suspend fun wipeAll() {
        database.prayerDao().deleteAllAlarms()
        database.prayerDao().deleteAllOccurrences()
        database.prayerDao().deleteAllHistory()
        database.prayerDao().deleteAllQada()
        database.quranDao().deleteAllSessions()
        database.quranDao().deleteAllGoals()
        database.zakatDao().deleteAll()
        database.mosqueDao().deleteAllReminderPreferences()
        database.mosqueDao().deleteAllOverrides()
        database.mosqueDao().deleteAllEntries()
        database.mosqueDao().deleteAllSchedules()
        database.mosqueDao().deleteAllProfiles()
        database.placeDao().deleteAll()
        database.tombstoneDao().deleteAll()
    }

    companion object {
        const val SCHEMA_VERSION = 1
    }
}
