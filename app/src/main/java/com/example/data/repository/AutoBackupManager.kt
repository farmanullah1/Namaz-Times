package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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
 * All snapshot writes use a staging `.tmp` file, schema/preview verification, and atomic rename
 * under a coroutine mutex before pruning older snapshots.
 */
class AutoBackupManager(private val context: Context) {

    private val mutex = Mutex()

    private val dir: File
        get() = File(context.filesDir, "auto_backups").apply { mkdirs() }

    suspend fun maybeRunPeriodicBackup(
        backupRepository: BackupRepository,
        enabled: Boolean,
        intervalDays: Int,
        lastBackupMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<AutoBackupSnapshotMeta?> = mutex.withLock {
        if (!enabled) return Result.success(null)
        val intervalMs = intervalDays.coerceIn(1, 30) * 24L * 60L * 60L * 1000L
        if (lastBackupMillis != null && nowMillis - lastBackupMillis < intervalMs) {
            return Result.success(null)
        }
        writeVerifiedSnapshotLocked(backupRepository, nowMillis).map { it }
    }

    suspend fun createSnapshotNow(
        backupRepository: BackupRepository,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<AutoBackupSnapshotMeta> = mutex.withLock {
        writeVerifiedSnapshotLocked(backupRepository, nowMillis)
    }

    fun listSnapshots(): List<AutoBackupSnapshotMeta> =
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json") && !f.name.endsWith(".tmp") }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            ?.map { AutoBackupSnapshotMeta(it.name, it.lastModified(), it.length()) }
            ?: emptyList()

    fun readSnapshot(fileName: String): String? {
        val safeName = File(fileName).name
        if (safeName != fileName || !safeName.endsWith(".json")) return null
        val target = File(dir, safeName)
        return runCatching {
            if (target.exists() && target.isFile) target.readText() else null
        }.getOrNull()
    }

    suspend fun deleteSnapshot(fileName: String): Boolean = mutex.withLock {
        val safeName = File(fileName).name
        if (safeName != fileName || !safeName.endsWith(".json")) return@withLock false
        val target = File(dir, safeName)
        target.exists() && target.delete()
    }

    suspend fun clearAllSnapshots(): Int = mutex.withLock {
        val files = dir.listFiles()?.toList().orEmpty()
        var deleted = 0
        files.forEach { file ->
            if (runCatching { file.delete() }.getOrDefault(false)) deleted++
        }
        deleted
    }

    private suspend fun writeVerifiedSnapshotLocked(
        backupRepository: BackupRepository,
        nowMillis: Long
    ): Result<AutoBackupSnapshotMeta> {
        val baseDir = dir
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.US)
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(nowMillis))
        val target = uniqueSnapshotFile(baseDir, "auto-backup-$stamp")
        val tmp = File(baseDir, "${target.name}.tmp")
        return try {
            val json = backupRepository.exportJson()
            if (json.isBlank()) {
                return Result.failure(IllegalStateException("Auto-backup produced an empty export."))
            }
            tmp.writeText(json)
            val verifiedText = tmp.readText()
            val preview = backupRepository.preview(verifiedText)
            if (!preview.valid) {
                tmp.delete()
                return Result.failure(
                    IllegalStateException(
                        preview.errors.firstOrNull() ?: "Auto-backup verification failed."
                    )
                )
            }
            moveAtomically(tmp, target)
            target.setLastModified(nowMillis)
            pruneOldSnapshotsLocked(keepCount = MAX_RETAINED_SNAPSHOTS)
            Result.success(
                AutoBackupSnapshotMeta(
                    fileName = target.name,
                    timestampMillis = nowMillis,
                    sizeBytes = target.length()
                )
            )
        } catch (error: Exception) {
            runCatching { tmp.delete() }
            Result.failure(
                IllegalStateException(
                    error.message?.takeIf { it.isNotBlank() } ?: "Could not save local auto-backup snapshot.",
                    error
                )
            )
        }
    }

    private fun uniqueSnapshotFile(baseDir: File, prefix: String): File {
        var candidate = File(baseDir, "$prefix.json")
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(baseDir, "$prefix-$suffix.json")
            suffix++
        }
        return candidate
    }

    private fun moveAtomically(source: File, target: File) {
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: Exception) {
            if (!source.renameTo(target)) {
                source.copyTo(target, overwrite = true)
                source.delete()
            }
        }
    }

    private fun pruneOldSnapshotsLocked(keepCount: Int) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") && !f.name.endsWith(".tmp") }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            ?: return
        files.drop(keepCount).forEach { runCatching { it.delete() } }
    }

    companion object {
        const val MAX_RETAINED_SNAPSHOTS = 3
    }
}
