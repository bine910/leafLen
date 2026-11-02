package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Một dòng duy nhất, ghi cùng transaction với dữ liệu seed:
 * có dòng này nghĩa là 4 bảng tĩnh đã nạp đủ, đúng version.
 */
@Entity(tableName = "seed_meta")
data class SeedMetaEntity(
    @PrimaryKey
    val id: Int = 0,
    val version: Int,
    val seededAt: Long = System.currentTimeMillis()
)
