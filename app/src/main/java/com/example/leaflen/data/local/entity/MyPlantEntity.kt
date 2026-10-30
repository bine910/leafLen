package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cây người dùng thêm vào "Vườn của tôi". */
@Entity(
    tableName = "my_plants",
    indices = [Index("scientificName")]
)
data class MyPlantEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val scientificName: String,
    val nickname: String,
    val photoPath: String? = null,
    val location: String? = null,           // vd "Ban công", "Phòng khách"

    // null = dùng waterIntervalDays của plant_care
    val waterIntervalDays: Int? = null,
    val reminderEnabled: Boolean = true,
    val lastWateredAt: Long? = null,

    val addedAt: Long = System.currentTimeMillis()
)
