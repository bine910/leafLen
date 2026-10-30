package com.example.leaflen.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CareType { WATER, FERTILIZE, PRUNE, REPOT, TREAT, NOTE }

/** Nhật ký chăm sóc; xoá cây khỏi vườn thì xoá luôn nhật ký của nó. */
@Entity(
    tableName = "care_logs",
    foreignKeys = [
        ForeignKey(
            entity = MyPlantEntity::class,
            parentColumns = ["id"],
            childColumns = ["myPlantId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("myPlantId")]
)
data class CareLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val myPlantId: Long,
    val type: CareType,
    val note: String? = null,
    val photoPath: String? = null,
    val loggedAt: Long = System.currentTimeMillis()
)
