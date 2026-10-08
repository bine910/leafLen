package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.PlantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface  PlantDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun  upsert(plant: PlantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plants: List<PlantEntity>)

    @Query("SELECT * FROM plants WHERE scientificName = :name")
    suspend fun getByScientificName(name: String): PlantEntity?

    @Query("SELECT * FROM plants ORDER BY cachedAt DESC")
    fun observeAll(): Flow<List<PlantEntity>>

    @Query("DELETE FROM plants")
    suspend fun clear()
}