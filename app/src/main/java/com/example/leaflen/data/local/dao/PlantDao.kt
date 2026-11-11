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

    /** 65 cây seed cho màn Danh mục; loài chỉ cache từ API không tính. */
    @Query("SELECT * FROM plants WHERE inputName IS NOT NULL")
    suspend fun getSeedPlants(): List<PlantEntity>

    @Query("SELECT COUNT(*) FROM plants")
    suspend fun count(): Int

    // --- Cascade đối chiếu loài (planv4 2.6) ---
    // Chỉ so với cây seed (inputName NOT NULL): loài cache từ API cũng có gbifId,
    // khớp vào chúng sẽ báo "đúng loài" mà không có dữ liệu chăm sóc.

    @Query("SELECT * FROM plants WHERE (gbifId = :gbifId OR gbifMatchedId = :gbifId) AND inputName IS NOT NULL LIMIT 1")
    suspend fun getSeedByGbifId(gbifId: String): PlantEntity?

    @Query("SELECT * FROM plants WHERE scientificNameNormalized = :normalized AND inputName IS NOT NULL LIMIT 1")
    suspend fun getSeedByNormalizedName(normalized: String): PlantEntity?

    @Query("SELECT * FROM plants WHERE genus = :genus AND inputName IS NOT NULL ORDER BY scientificName")
    suspend fun getSeedByGenus(genus: String): List<PlantEntity>

    @Query("SELECT * FROM plants WHERE family = :family AND inputName IS NOT NULL ORDER BY scientificName")
    suspend fun getSeedByFamily(family: String): List<PlantEntity>

    /** 19 loài mô hình bệnh có lớp cho. */
    @Query("SELECT * FROM plants WHERE modelPrefix IS NOT NULL AND inputName IS NOT NULL ORDER BY scientificName")
    suspend fun getModelPlants(): List<PlantEntity>

    /** Xoá 65 cây seed trước khi re-seed; loài chỉ cache từ API (inputName null) giữ nguyên. */
    @Query("DELETE FROM plants WHERE inputName IS NOT NULL")
    suspend fun deleteSeeded()

    @Query("DELETE FROM plants")
    suspend fun clear()
}
