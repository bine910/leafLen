package com.example.leaflen.data.mapper

import com.example.leaflen.data.local.entity.DiseaseEntity
import com.example.leaflen.data.local.entity.PlantCareEntity
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.PlantCare

fun PlantEntity.toDomain(): Plant = Plant(
    scientificName = scientificName,
    commonNames = commonNames,
    family = family,
    genus = genus,
    gbifId = gbifId,
    imageUrl = imageUrl,
    inputName = inputName,
    vietnameseName = vietnameseName,
    modelPrefix = modelPrefix,
    coverage = coverage.toCoverage(),
    description = description,
    descriptionSource = descriptionSource,
    plantGroup = plantGroup
)

fun Plant.toEntity(): PlantEntity = PlantEntity(
    scientificName = scientificName,
    commonNames = commonNames,
    family = family,
    genus = genus,
    gbifId = gbifId,
    imageUrl = imageUrl,
    inputName = inputName,
    vietnameseName = vietnameseName,
    modelPrefix = modelPrefix,
    coverage = coverage.toColumn(),
    description = description,
    descriptionSource = descriptionSource,
    plantGroup = plantGroup
)

fun PlantCareEntity.toDomain(): PlantCare = PlantCare(
    inputName = inputName,
    plantVi = plantVi,
    careLevel = careLevel,
    waterIntervalDays = waterIntervalDays,
    waterNote = waterNote,
    lightLevel = lightLevel,
    lightNote = lightNote,
    tempMinC = tempMinC,
    tempMaxC = tempMaxC,
    soilNote = soilNote,
    humidity = humidity,
    toxicToPets = toxicToPets,
    toxicityNote = toxicityNote
)

fun DiseaseEntity.toDomain(): DiseaseInfo = DiseaseInfo(
    label = label,
    plantVi = plantVi,
    diseaseVi = diseaseVi,
    isHealthy = isHealthy,
    agentType = agentType,
    agent = agent,
    severity = severity,
    symptoms = symptoms,
    treatment = treatment,
    prevention = prevention
)

// Cột coverage giữ đúng chuỗi trong plants_seed.json
private fun String?.toCoverage(): Coverage = when (this) {
    "full" -> Coverage.FULL
    "healthy_only" -> Coverage.HEALTHY_ONLY
    "disease_only" -> Coverage.DISEASE_ONLY
    else -> Coverage.NONE
}

private fun Coverage.toColumn(): String? = when (this) {
    Coverage.FULL -> "full"
    Coverage.HEALTHY_ONLY -> "healthy_only"
    Coverage.DISEASE_ONLY -> "disease_only"
    Coverage.NONE -> null
}
