package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.leaflen.data.local.entity.CareLogEntity
import com.example.leaflen.domain.model.CareType
import kotlinx.coroutines.flow.Flow

@Dao
interface CareLogDao {
    @Insert
    suspend fun insert(log: CareLogEntity): Long

    @Delete
    suspend fun delete(log: CareLogEntity)

    @Query("SELECT * FROM care_logs WHERE myPlantId = :myPlantId ORDER BY loggedAt DESC")
    fun observeByPlant(myPlantId: Long): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs WHERE myPlantId = :myPlantId")
    suspend fun getByPlant(myPlantId: Long): List<CareLogEntity>

    /** Mọi lần tưới của cả vườn, cho chuỗi ngày chăm cây. */
    @Query("SELECT myPlantId, loggedAt FROM care_logs WHERE type = 'WATER'")
    fun observeWaterLogs(): Flow<List<WaterLog>>

    /** Mọi mục nhật ký rút gọn, cho màn Tiến trình. */
    @Query("SELECT myPlantId, type, loggedAt, photoPath IS NOT NULL AS hasPhoto FROM care_logs")
    fun observeBrief(): Flow<List<CareLogBrief>>

    @Query("SELECT COUNT(*) FROM care_logs WHERE type = :type")
    fun observeCount(type: CareType): Flow<Int>

    @Query("SELECT COUNT(*) FROM care_logs WHERE photoPath IS NOT NULL")
    fun observePhotoCount(): Flow<Int>
}

data class WaterLog(val myPlantId: Long, val loggedAt: Long)

data class CareLogBrief(val myPlantId: Long, val type: CareType, val loggedAt: Long, val hasPhoto: Boolean)
