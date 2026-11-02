package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.DiseaseEntity

@Dao
interface DiseaseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(diseases: List<DiseaseEntity>)

    @Query("SELECT * FROM diseases WHERE label = :label")
    suspend fun getByLabel(label: String): DiseaseEntity?

    /** Các bệnh thường gặp của một loài, theo tiền tố nhãn (vd "aloe_"). */
    @Query("SELECT * FROM diseases WHERE label LIKE :modelPrefix || '\\_%' ESCAPE '\\' AND isHealthy = 0")
    suspend fun getByModelPrefix(modelPrefix: String): List<DiseaseEntity>

    @Query("SELECT * FROM diseases")
    suspend fun getAll(): List<DiseaseEntity>

    @Query("DELETE FROM diseases")
    suspend fun clear()
}
