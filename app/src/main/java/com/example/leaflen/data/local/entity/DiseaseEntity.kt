package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Một dòng cho mỗi nhãn trong classes.json (54 nhãn, gồm cả nhãn khoẻ mạnh). */
@Entity(tableName = "diseases")
data class DiseaseEntity(
    @PrimaryKey
    val label: String,                      // vd "aloe_anthracnose"

    val plantVi: String,
    val diseaseVi: String,
    val isHealthy: Boolean,
    val agentType: String,                  // fungal / bacterial / viral / pest / abiotic / none
    val agent: String? = null,
    val severity: String,                   // none / low / medium / high
    val symptoms: String,
    val treatment: String,
    val prevention: String
)
