package com.example.data.repository

import com.example.data.local.Mappers.toDomain
import com.example.data.local.Mappers.toEntity
import com.example.data.local.NamazDatabase
import com.example.domain.model.ZakatSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ZakatRepository(private val database: NamazDatabase) {

    val snapshots: Flow<List<ZakatSnapshot>> = database.zakatDao().observeAll()
        .map { rows -> rows.map { it.toDomain() } }

    suspend fun getAll(): List<ZakatSnapshot> =
        database.zakatDao().getAll().map { it.toDomain() }

    suspend fun saveSnapshot(snapshot: ZakatSnapshot) {
        database.zakatDao().upsert(snapshot.toEntity())
    }

    suspend fun deleteSnapshot(id: String) {
        database.zakatDao().deleteById(id)
    }
}
