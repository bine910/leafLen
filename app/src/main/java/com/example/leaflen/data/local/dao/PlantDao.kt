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

    /** Cache loài từ API mà không ghi đè các cột seed của cây đã có. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(plants: List<PlantEntity>)

    @Query("SELECT * FROM plants WHERE scientificName = :name")
    suspend fun getByScientificName(name: String): PlantEntity?

    @Query("SELECT * FROM plants ORDER BY cachedAt DESC")
    fun observeAll(): Flow<List<PlantEntity>>

    @Query("SELECT COUNT(*) FROM plants")
    suspend fun count(): Int

    // --- Cascade đối chiếu loài (planv4 2.6) ---

    @Query("SELECT * FROM plants WHERE gbifId = :gbifId OR gbifMatchedId = :gbifId LIMIT 1")
    suspend fun getByGbifId(gbifId: String): PlantEntity?

    @Query("SELECT * FROM plants WHERE scientificNameNormalized = :normalized LIMIT 1")
    suspend fun getByNormalizedName(normalized: String): PlantEntity?

    @Query("SELECT * FROM plants WHERE genus = :genus AND inputName IS NOT NULL")
    suspend fun getSeedByGenus(genus: String): List<PlantEntity>

    @Query("SELECT * FROM plants WHERE family = :family AND inputName IS NOT NULL")
    suspend fun getSeedByFamily(family: String): List<PlantEntity>

    @Query("DELETE FROM plants")
    suspend fun clear()
}
