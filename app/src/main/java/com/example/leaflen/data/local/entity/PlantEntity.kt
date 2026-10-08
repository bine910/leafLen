package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plants")
data class PlantEntity(
    @PrimaryKey
    val scientificName: String,

    val commonNames: List<String> = emptyList(),
    val family: String? = null,
    val genus: String? = null,
    val gbifId: String? = null,
    val imageUrl: String? = null,

    val cachedAt: Long = System.currentTimeMillis()
)