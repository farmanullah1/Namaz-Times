package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ZakatSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ZakatDao {

    @Query("SELECT * FROM zakat_snapshots ORDER BY savedAtMillis DESC")
    fun observeAll(): Flow<List<ZakatSnapshotEntity>>

    @Query("SELECT * FROM zakat_snapshots ORDER BY savedAtMillis DESC")
    suspend fun getAll(): List<ZakatSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ZakatSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ZakatSnapshotEntity>)

    @Query("DELETE FROM zakat_snapshots WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM zakat_snapshots")
    suspend fun deleteAll()
}
