package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.SeedMetaEntity

@Dao
interface SeedMetaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(meta: SeedMetaEntity)

    @Query("SELECT version FROM seed_meta WHERE id = 0")
    suspend fun getVersion(): Int?
}
