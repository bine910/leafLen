package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.leaflen.data.local.entity.CareLogEntity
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
}
