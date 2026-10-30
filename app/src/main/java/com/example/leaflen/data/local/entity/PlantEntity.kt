package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 65 cây seed + các loài Pl@ntNet trả về được cache thêm.
 * Các cột seed (inputName, group, coverage, ...) là null với cây chỉ đến từ API.
 */
@Entity(
    tableName = "plants",
    indices = [
        Index("gbifId"),
        Index("gbifMatchedId"),
        Index("inputName"),
        Index("scientificNameNormalized"),
        Index("genus"),
        Index("family")
    ]
)
data class PlantEntity(
    @PrimaryKey
    val scientificName: String,

    val commonNames: List<String> = emptyList(),
    val family: String? = null,
    val genus: String? = null,
    val gbifId: String? = null,
    val imageUrl: String? = null,

    // Cascade đối chiếu loài (planv4 2.6)
    val gbifMatchedId: String? = null,
    val inputName: String? = null,
    val scientificNameNormalized: String? = null,

    // Seed
    val vietnameseName: String? = null,
    val plantGroup: String? = null,         // model / indoor / balcony / herb
    val modelPrefix: String? = null,        // nối với nhãn TFLite, vd "aloe"
    val coverage: String? = null,           // full / healthy_only / disease_only
    val description: String? = null,
    val descriptionSource: String? = null,
    val descriptionLicense: String? = null,
    val wikidataId: String? = null,

    val cachedAt: Long = System.currentTimeMillis()
)
