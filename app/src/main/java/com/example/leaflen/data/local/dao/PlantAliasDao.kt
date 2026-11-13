package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.PlantAliasEntity

@Dao
interface PlantAliasDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(aliases: List<PlantAliasEntity>)

    @Query("SELECT * FROM plant_aliases WHERE aliasNormalized = :normalized")
    suspend fun getByNormalized(normalized: String): PlantAliasEntity?

    /** Cho ô tìm ở Danh mục: gõ tên cũ (synonym) vẫn ra cây. */
    @Query("SELECT * FROM plant_aliases")
    suspend fun getAll(): List<PlantAliasEntity>

    @Query("DELETE FROM plant_aliases")
    suspend fun clear()
}
