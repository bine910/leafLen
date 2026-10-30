package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Hướng dẫn chăm sóc tự soạn. Nối với plants qua inputName, không qua scientificName (planv4 6.1). */
@Entity(tableName = "plant_care")
data class PlantCareEntity(
    @PrimaryKey
    val inputName: String,

    val plantVi: String,
    val careLevel: String,                  // easy / medium / hard
    val waterIntervalDays: Int,
    val waterNote: String,
    val lightLevel: String,                 // direct_full / direct_partial / indirect_bright / low_tolerant
    val lightNote: String,
    val tempMinC: Int,
    val tempMaxC: Int,
    val soilNote: String,
    val humidity: String,                   // low / medium / high
    val toxicToPets: Boolean,
    val toxicityNote: String
)
