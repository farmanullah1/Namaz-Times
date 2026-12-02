package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.Mappers.toDomain
import com.example.data.local.Mappers.toEntity
import com.example.data.local.NamazDatabase
import com.example.data.local.entity.SyncEntityType
import com.example.data.local.entity.SyncTombstoneEntity
import com.example.data.local.entity.TombstoneIds
import com.example.domain.model.ZakatSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ZakatRepository(private val database: NamazDatabase) {

    val snapshots: Flow<List<ZakatSnapshot>> = database.zakatDao().observeAll()
        .map { rows -> rows.map { it.toDomain() } }

    suspend fun getAll(): List<ZakatSnapshot> =
        database.zakatDao().getAll().map { it.toDomain() }

    suspend fun saveSnapshot(snapshot: ZakatSnapshot) = database.withTransaction {
        database.zakatDao().upsert(snapshot.toEntity())
        database.tombstoneDao().deleteByKey(
            SyncEntityType.ZAKAT_SNAPSHOT.name,
            TombstoneIds.docId(SyncEntityType.ZAKAT_SNAPSHOT, snapshot.id)
        )
    }

    suspend fun deleteSnapshot(id: String) = database.withTransaction {
        val docId = TombstoneIds.docId(SyncEntityType.ZAKAT_SNAPSHOT, id)
        database.tombstoneDao().upsert(
            SyncTombstoneEntity(
                id = TombstoneIds.tombstoneDocId(SyncEntityType.ZAKAT_SNAPSHOT, docId),
                entityType = SyncEntityType.ZAKAT_SNAPSHOT.name,
                docId = docId,
                deletedAtMillis = System.currentTimeMillis(),
                syncedAtMillis = null
            )
        )
        database.zakatDao().deleteById(id)
    }
}
