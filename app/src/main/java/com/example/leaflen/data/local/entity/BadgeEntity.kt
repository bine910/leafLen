package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Huy hiệu đã mở (F6.2). Không có dòng = chưa mở; mở rồi giữ mãi.
 *
 * @param id Badge.id
 * @param seenAt lúc người dùng đóng hộp chúc mừng; null = chưa báo
 */
@Entity(tableName = "badges")
data class BadgeEntity(
    @PrimaryKey val id: String,
    val unlockedAt: Long,
    val seenAt: Long? = null
)
