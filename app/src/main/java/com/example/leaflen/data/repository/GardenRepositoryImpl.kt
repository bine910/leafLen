package com.example.leaflen.data.repository

import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.entity.MyPlantEntity
import com.example.leaflen.domain.repository.GardenRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GardenRepositoryImpl @Inject constructor(
    private val myPlantDao: MyPlantDao
) : GardenRepository {

    override suspend fun addPlant(scientificName: String, nickname: String): Long =
        myPlantDao.insert(MyPlantEntity(scientificName = scientificName, nickname = nickname))

    override fun observeCount(scientificName: String): Flow<Int> =
        myPlantDao.observeCountBySpecies(scientificName)
}
