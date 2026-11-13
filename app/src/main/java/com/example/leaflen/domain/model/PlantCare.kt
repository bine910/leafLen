package com.example.leaflen.domain.model

data class PlantCare(
    val inputName: String,
    val plantVi: String,
    val careLevel: String,
    val waterIntervalDays: Int,
    val waterNote: String,
    val lightLevel: String,
    val lightNote: String,
    val tempMinC: Int,
    val tempMaxC: Int,
    val soilNote: String,
    val humidity: String,
    val toxicToPets: Boolean,
    val toxicityNote: String
)

data class DiseaseInfo(
    val label: String,
    val plantVi: String,
    val diseaseVi: String,
    val isHealthy: Boolean,
    val agentType: String,
    val agent: String?,
    val severity: String,
    val symptoms: String,
    val treatment: String,
    val prevention: String
)
