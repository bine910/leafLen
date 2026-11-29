package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.Plant
import kotlinx.coroutines.flow.Flow

/** F4.2: bộ sưu tập cây yêu thích, theo tên khoa học (cây seed hoặc loài cache từ Pl@ntNet). */
interface FavoriteRepository {
    /** Bỏ qua tên không còn trong bảng plants. */
    fun observeFavoritePlants(): Flow<List<Plant>>
    fun observeIsFavorite(scientificName: String): Flow<Boolean>
    suspend fun setFavorite(scientificName: String, favorite: Boolean)
}
