package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.BadgeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BadgeDao {
    @Query("SELECT * FROM badges ORDER BY unlockedAt")
    fun observeAll(): Flow<List<BadgeEntity>>

    /** IGNORE: đã mở thì giữ nguyên mốc mở cũ. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(badges: List<BadgeEntity>)

    @Query("UPDATE badges SET seenAt = :at WHERE id IN (:ids) AND seenAt IS NULL")
    suspend fun markSeen(ids: List<String>, at: Long)
}
