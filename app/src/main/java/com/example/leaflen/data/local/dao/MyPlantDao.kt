package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.leaflen.data.local.entity.MyPlantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MyPlantDao {
    @Insert
    suspend fun insert(plant: MyPlantEntity): Long

    @Update
    suspend fun update(plant: MyPlantEntity)

    @Delete
    suspend fun delete(plant: MyPlantEntity)

    @Query("SELECT * FROM my_plants ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<MyPlantEntity>>

    @Query("SELECT * FROM my_plants WHERE id = :id")
    fun observeById(id: Long): Flow<MyPlantEntity?>

    @Query("SELECT * FROM my_plants WHERE id = :id")
    suspend fun getById(id: Long): MyPlantEntity?

    @Query("SELECT * FROM my_plants WHERE reminderEnabled = 1")
    suspend fun getWithReminder(): List<MyPlantEntity>

    @Query("UPDATE my_plants SET lastWateredAt = :at, snoozedUntil = NULL WHERE id = :id")
    suspend fun markWatered(id: Long, at: Long)

    @Query("UPDATE my_plants SET snoozedUntil = :until WHERE id = :id")
    suspend fun snooze(id: Long, until: Long)

    @Query("UPDATE my_plants SET reminderEnabled = :enabled, waterIntervalDays = :waterDays, reminderMinuteOfDay = :minuteOfDay, snoozedUntil = NULL WHERE id = :id")
    suspend fun setReminder(id: Long, enabled: Boolean, waterDays: Int?, minuteOfDay: Int)

    @Query("SELECT COUNT(*) FROM my_plants")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM my_plants WHERE scientificName = :scientificName")
    fun observeCountBySpecies(scientificName: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM my_plants WHERE sourceScanId = :scanId")
    suspend fun countFromScan(scanId: Long): Int

    /** Các lần quét đã có cây trong vườn (chip "Đã lưu" và bộ lọc ở màn Lịch sử). */
    @Query("SELECT DISTINCT sourceScanId FROM my_plants WHERE sourceScanId IS NOT NULL")
    fun observeSourceScanIds(): Flow<List<Long>>

    /** Cây trong vườn dùng chung file ảnh quét; xoá lần quét không được xoá ảnh còn người dùng. */
    @Query("SELECT COUNT(*) FROM my_plants WHERE photoPath = :path")
    suspend fun countByPhotoPath(path: String): Int

    /** Thử lại lần quét thành công: điền loài cho cây đã lưu tạm từ lần quét đó. Trả về số dòng đã sửa. */
    @Query("UPDATE my_plants SET scientificName = :scientificName WHERE sourceScanId = :scanId AND scientificName IS NULL")
    suspend fun fillPendingSpecies(scanId: Long, scientificName: String): Int
}
