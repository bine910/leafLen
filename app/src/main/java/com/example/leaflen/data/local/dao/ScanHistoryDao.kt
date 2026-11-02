package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.leaflen.data.local.entity.ScanHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {
    @Insert
    suspend fun insert(scan: ScanHistoryEntity): Long

    @Update
    suspend fun update(scan: ScanHistoryEntity)

    @Query("SELECT * FROM scan_history ORDER BY scannedAt DESC")
    fun observeAll(): Flow<List<ScanHistoryEntity>>

    @Query("SELECT * FROM scan_history WHERE id = :id")
    suspend fun getById(id: Long): ScanHistoryEntity?

    @Query("SELECT COUNT(*) FROM scan_history")
    fun observeCount(): Flow<Int>

    @Delete
    suspend fun delete(scan: ScanHistoryEntity)
}
