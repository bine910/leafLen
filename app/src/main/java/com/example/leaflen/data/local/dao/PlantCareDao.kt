package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.PlantCareEntity

@Dao
interface PlantCareDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(care: List<PlantCareEntity>)

    @Query("SELECT * FROM plant_care WHERE inputName = :inputName")
    suspend fun getByInputName(inputName: String): PlantCareEntity?

    @Query("SELECT * FROM plant_care")
    suspend fun getAll(): List<PlantCareEntity>

    @Query("DELETE FROM plant_care")
    suspend fun clear()
}
