package com.example.leaflen.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PlantNetResponseDto(
    val bestMatch: String? = null,
    val results: List<ResultDto> = emptyList(),
    val remainingIdentificationRequests: Int? = null,
    val version: String? = null
)

@Serializable
data class ResultDto(
    val score: Double = 0.0,
    val species: SpeciesDto,
    val gbif: IdDto? = null,
    val powo: IdDto? = null
)

@Serializable
data class SpeciesDto(
    val scientificNameWithoutAuthor: String = "",
    val scientificNameAuthorship: String? = null,
    val scientificName: String = "",
    val genus: TaxonDto? = null,
    val family: TaxonDto? = null,
    val commonNames: List<String> = emptyList()
)

@Serializable
data class TaxonDto(
    val scientificNameWithoutAuthor: String = "",
    val scientificName: String = ""
)

@Serializable
data class IdDto(val id: String = "")