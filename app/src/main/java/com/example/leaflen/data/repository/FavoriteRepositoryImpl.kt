package com.example.leaflen.data.repository

import com.example.leaflen.data.local.dao.FavoriteDao
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.entity.FavoriteEntity
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.FavoriteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject

class FavoriteRepositoryImpl @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val plantDao: PlantDao
) : FavoriteRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeFavoritePlants(): Flow<List<Plant>> = favoriteDao.observeNames().mapLatest { names ->
        names.mapNotNull { plantDao.getByScientificName(it)?.toDomain() }
    }

    override fun observeIsFavorite(scientificName: String): Flow<Boolean> =
        favoriteDao.observeIsFavorite(scientificName).distinctUntilChanged()

    override suspend fun setFavorite(scientificName: String, favorite: Boolean) {
        if (favorite) favoriteDao.insert(FavoriteEntity(scientificName, System.currentTimeMillis()))
        else favoriteDao.delete(scientificName)
    }
}
