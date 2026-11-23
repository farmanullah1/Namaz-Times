package com.example.data.repository

import android.content.Context
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AutoBackupSnapshotMeta(
    val fileName: String,
    val timestampMillis: Long,
    val sizeBytes: Long
)

/**
 * Maintains rolling local JSON backups strictly inside app-private storage (no broad storage permission).
 */
class AutoBackupManager(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "auto_backups").apply { mkdirs() }

    suspend fun maybeRunPeriodicBackup(
        backupRepository: BackupRepository,
        enabled: Boolean,
        intervalDays: Int,
        lastBackupMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!enabled) return null
        val intervalMs = intervalDays.coerceIn(1, 30) * 24L * 60L * 60L * 1000L
        if (lastBackupMillis != null && nowMillis - lastBackupMillis < intervalMs) {
            return null
        }
        val json = backupRepository.exportJson()
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(nowMillis))
        val target = File(dir, "auto-backup-$stamp.json")
        target.writeText(json)
        pruneOldSnapshots(keepCount = MAX_RETAINED_SNAPSHOTS)
        return nowMillis
    }

    suspend fun createSnapshotNow(backupRepository: BackupRepository): AutoBackupSnapshotMeta {
        val nowMillis = System.currentTimeMillis()
        val json = backupRepository.exportJson()
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(nowMillis))
        val target = File(dir, "auto-backup-$stamp.json")
        target.writeText(json)
        pruneOldSnapshots(keepCount = MAX_RETAINED_SNAPSHOTS)
        return AutoBackupSnapshotMeta(target.name, target.lastModified(), target.length())
    }

    fun listSnapshots(): List<AutoBackupSnapshotMeta> =
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { AutoBackupSnapshotMeta(it.name, it.lastModified(), it.length()) }
            ?: emptyList()

    fun readSnapshot(fileName: String): String? {
        val safeName = File(fileName).name
        val target = File(dir, safeName)
        return if (target.exists() && target.isFile) target.readText() else null
    }

    fun deleteSnapshot(fileName: String): Boolean {
        val safeName = File(fileName).name
        val target = File(dir, safeName)
        return target.exists() && target.delete()
    }

    private fun pruneOldSnapshots(keepCount: Int) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(keepCount).forEach { runCatching { it.delete() } }
    }

    companion object {
        private const val MAX_RETAINED_SNAPSHOTS = 3
    }
}
