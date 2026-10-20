package com.example.leaflen.domain.repository

import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.domain.model.Plant
import kotlinx.coroutines.flow.Flow
import java.io.File

interface  PlantRepository {
    fun observeCachedPlants(): Flow<List<Plant>>
    suspend fun  getPlant(scientificName:String): Plant?
    suspend fun  cachePlant(plant: Plant)

    suspend fun identifySpecies(image: File): ApiResult<List<SpeciesMatch>>
}

data class SpeciesMatch(
    val plant: Plant,
    val score: Float
)