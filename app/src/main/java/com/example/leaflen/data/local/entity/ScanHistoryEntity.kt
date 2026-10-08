package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate  = true)
    val id: Long =0,
    val imagePath: String,
    val scannedAt: Long = System.currentTimeMillis(),

    val speciesName: String? = null,
    val speciesScore: Float? = null,

    val diseaseLabel: String? = null,
    val diseaseScore: Float? = null
)
