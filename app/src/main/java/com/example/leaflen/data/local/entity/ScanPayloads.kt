package com.example.leaflen.data.local.entity

import kotlinx.serialization.Serializable

/** Khuôn JSON của cột speciesJson. */
@Serializable
data class StoredSpecies(
    val scientificName: String,
    val commonNames: List<String> = emptyList(),
    val genus: String? = null,
    val family: String? = null,
    val gbifId: String? = null,
    val score: Float
)

/** Khuôn JSON của cột diseaseJson. */
@Serializable
data class StoredLabel(
    val label: String,
    val score: Float
)
