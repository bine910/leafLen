package com.example.leaflen.data.mapper

import com.example.leaflen.data.local.entity.DiseaseEntity
import com.example.leaflen.data.local.entity.PlantAliasEntity
import com.example.leaflen.data.local.entity.PlantCareEntity
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.data.local.seed.AliasSeed
import com.example.leaflen.data.local.seed.CareSeed
import com.example.leaflen.data.local.seed.DiseaseSeed
import com.example.leaflen.data.local.seed.PlantSeed

// gbif id lưu dạng String để so thẳng với gbif.id Pl@ntNet trả về
fun PlantSeed.toEntity(): PlantEntity = PlantEntity(
    scientificName = scientificName,
    commonNames = listOf(tenViet),
    family = family,
    genus = genus,
    gbifId = gbifId.toString(),
    imageUrl = imageUrl,
    gbifMatchedId = gbifMatchedId?.toString(),
    inputName = inputName,
    scientificNameNormalized = scientificNameNormalized,
    vietnameseName = tenViet,
    plantGroup = group,
    modelPrefix = modelPrefix,
    coverage = coverage,
    description = description,
    descriptionSource = descriptionSource,
    descriptionLicense = descriptionLicense,
    wikidataId = wikidataId
)

fun AliasSeed.toEntity(): PlantAliasEntity = PlantAliasEntity(
    aliasNormalized = aliasNormalized,
    alias = alias,
    canonicalGbifId = canonicalGbifId.toString(),
    source = source
)

fun CareSeed.toEntity(): PlantCareEntity = PlantCareEntity(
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

fun DiseaseSeed.toEntity(): DiseaseEntity = DiseaseEntity(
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
