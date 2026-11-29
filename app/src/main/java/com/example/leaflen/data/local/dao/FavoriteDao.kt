package com.example.leaflen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.leaflen.data.local.entity.FavoriteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT scientificName FROM favorites")
    fun observeNames(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE scientificName = :name)")
    fun observeIsFavorite(name: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE scientificName = :name")
    suspend fun delete(name: String)
}
