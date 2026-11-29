package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "zakat_snapshots",
    indices = [Index("savedAtMillis")]
)
data class ZakatSnapshotEntity(
    @PrimaryKey val id: String,
    val label: String,
    val hijriYear: String,
    val gregorianDate: String,
    val nisabStandard: String,
    val nisabThresholdAmount: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val netZakatableWealth: Double,
    val zakatDue: Double,
    val aboveNisab: Boolean,
    val note: String,
    val savedAtMillis: Long
)
