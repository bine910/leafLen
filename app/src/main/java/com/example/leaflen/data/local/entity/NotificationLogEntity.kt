package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Thông báo app đã đăng. Android không cho đọc lại thông báo đã bị vuốt bỏ, nên app tự ghi
 * để màn Thông báo liệt kê được. Xoá cây thì xoá luôn thông báo của nó.
 *
 * @param readAt null = chưa xem trong màn Thông báo (chấm cam trên chuông)
 */
@Entity(
    tableName = "notification_log",
    foreignKeys = [
        ForeignKey(
            entity = MyPlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["myPlantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("myPlantId"), Index("postedAt")]
)
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val myPlantId: Long,
    val title: String,
    val text: String,
    val postedAt: Long,
    val readAt: Long? = null
)
