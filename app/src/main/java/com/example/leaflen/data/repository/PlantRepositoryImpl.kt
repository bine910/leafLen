package com.example.leaflen.data.repository

import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.PlantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PlantRepositoryImpl @Inject constructor(
    private val plantDao: PlantDao
) : PlantRepository {

    override fun observeCachedplants(): Flow<List<Plant>> =
        plantDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getPlant(scientificName: String): Plant? =
        plantDao.getByScientificName(scientificName)?.toDomain()

    override suspend fun cachePlant(plant: Plant) =
        plantDao.upsert(plant.toEntity())
}