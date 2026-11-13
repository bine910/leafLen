package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Synonym cấp loài từ GBIF — bậc 3 của cascade đối chiếu. */
@Entity(
    tableName = "plant_aliases",
    indices = [Index("canonicalGbifId")]
)
data class PlantAliasEntity(
    @PrimaryKey
    val aliasNormalized: String,

    val alias: String,
    val canonicalGbifId: String,
    val source: String                      // gbif_synonym / input_name
)
