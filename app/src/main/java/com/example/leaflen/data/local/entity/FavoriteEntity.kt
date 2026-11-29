package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * F4.2: loài người dùng đánh dấu yêu thích. Không đặt khoá ngoại sang `plants`:
 * re-seed bảng tĩnh (seed_version) không được kéo theo xoá dữ liệu của người dùng.
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val scientificName: String,
    val createdAt: Long
)
