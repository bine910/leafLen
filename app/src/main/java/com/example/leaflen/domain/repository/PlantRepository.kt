package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.Plant
import kotlinx.coroutines.flow.Flow

interface  PlantRepository {
    fun observeCachedplants(): Flow<List<Plant>>
    suspend fun  getPlant(scientificName:String): Plant?
    suspend fun  cachePlant(plant: Plant)
}