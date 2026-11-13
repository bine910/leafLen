package com.example.leaflen.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cây người dùng thêm vào "Vườn của tôi". */
@Entity(
    tableName = "my_plants",
    foreignKeys = [
        ForeignKey(
            entity = ScanHistoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceScanId"],
            // Xoá lần quét trong Lịch sử không được xoá cây khỏi vườn
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("scientificName"), Index("sourceScanId")]
)
data class MyPlantEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // null = "Lưu tạm vào vườn" lúc mất mạng, điền sau khi thử lại lần quét (planv4 9.15)
    val scientificName: String? = null,
    val nickname: String,
    val photoPath: String? = null,
    val location: String? = null,           // vd "Ban công", "Phòng khách"

    // Lần quét đã tạo ra cây này, để điền loài khi thử lại từ Lịch sử
    val sourceScanId: Long? = null,

    // null = dùng waterIntervalDays của plant_care
    val waterIntervalDays: Int? = null,
    val reminderEnabled: Boolean = true,
    val lastWateredAt: Long? = null,

    // Giờ nhắc, phút tính từ 00:00 (DB v6)
    @ColumnInfo(defaultValue = "480")
    val reminderMinuteOfDay: Int = 480,
    // "Hoãn 1 ngày" từ thông báo: không nhắc trước mốc này; tưới xong thì xoá (DB v6)
    val snoozedUntil: Long? = null,

    val addedAt: Long = System.currentTimeMillis()
)
