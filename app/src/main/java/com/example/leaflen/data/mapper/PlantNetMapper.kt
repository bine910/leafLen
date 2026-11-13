package com.example.leaflen.data.mapper

import com.example.leaflen.data.remote.dto.ResultDto
import com.example.leaflen.domain.model.Plant

fun ResultDto.toDomain(): Plant = Plant(
    scientificName = species.scientificNameWithoutAuthor,
    commonNames = species.commonNames,
    family = species.family?.scientificNameWithoutAuthor,
    genus = species.genus?.scientificNameWithoutAuthor,
    gbifId = gbif?.id,
    imageUrl = null
)