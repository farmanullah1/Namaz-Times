package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.SyncTombstoneEntity

@Dao
interface TombstoneDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tombstone: SyncTombstoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tombstones: List<SyncTombstoneEntity>)

    @Query("SELECT * FROM sync_tombstones ORDER BY deletedAtMillis DESC")
    suspend fun getAll(): List<SyncTombstoneEntity>

    @Query("SELECT * FROM sync_tombstones WHERE entityType = :entityType")
    suspend fun getForType(entityType: String): List<SyncTombstoneEntity>

    @Query("SELECT COUNT(*) FROM sync_tombstones WHERE syncedAtMillis IS NULL")
    suspend fun countPending(): Int

    @Query("DELETE FROM sync_tombstones WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sync_tombstones WHERE entityType = :entityType AND docId = :docId")
    suspend fun deleteByKey(entityType: String, docId: String)

    @Query("UPDATE sync_tombstones SET syncedAtMillis = :syncedAtMillis WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>, syncedAtMillis: Long)

    @Query("DELETE FROM sync_tombstones WHERE syncedAtMillis IS NOT NULL AND syncedAtMillis < :olderThanMillis")
    suspend fun pruneSyncedBefore(olderThanMillis: Long)

    @Query("DELETE FROM sync_tombstones")
    suspend fun deleteAll()
}
