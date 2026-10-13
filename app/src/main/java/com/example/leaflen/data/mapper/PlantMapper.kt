package com.example.leaflen.data.mapper

import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.domain.model.Plant

fun PlantEntity.toDomain(): Plant = Plant(
    scientificName = scientificName,
    commonNames = commonNames,
    family = family,
    genus = genus,
    gbifId = gbifId,
    imageUrl = imageUrl
)

fun Plant.toEntity(): PlantEntity = PlantEntity(
    scientificName = scientificName,
    commonNames = commonNames,
    family = family,
    genus = genus,
    gbifId = gbifId,
    imageUrl = imageUrl
)