package com.example.leaflen.data.local.seed

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Khuôn của 4 file JSON trong assets/, sinh bởi docs/build_seed.py. */

@Serializable
data class PlantSeed(
    @SerialName("ten_viet") val tenViet: String,
    @SerialName("input_name") val inputName: String,
    @SerialName("scientific_name") val scientificName: String,
    @SerialName("scientific_name_normalized") val scientificNameNormalized: String,
    @SerialName("gbif_id") val gbifId: Long,
    @SerialName("gbif_matched_id") val gbifMatchedId: Long? = null,
    val family: String,
    val genus: String,
    val group: String,
    @SerialName("model_prefix") val modelPrefix: String? = null,
    val coverage: String? = null,
    @SerialName("wikidata_id") val wikidataId: String? = null,
    val description: String,
    @SerialName("description_source") val descriptionSource: String,
    @SerialName("description_license") val descriptionLicense: String? = null,
    @SerialName("image_url") val imageUrl: String? = null
)

@Serializable
data class AliasSeed(
    val alias: String,
    @SerialName("alias_normalized") val aliasNormalized: String,
    @SerialName("canonical_gbif_id") val canonicalGbifId: Long,
    val source: String
)

@Serializable
data class CareSeed(
    // Thực chất là input_name của plants, không phải tên chuẩn GBIF (planv4 6.1)
    @SerialName("scientific_name") val inputName: String,
    @SerialName("plant_vi") val plantVi: String,
    @SerialName("care_level") val careLevel: String,
    @SerialName("water_interval_days") val waterIntervalDays: Int,
    @SerialName("water_note") val waterNote: String,
    @SerialName("light_level") val lightLevel: String,
    @SerialName("light_note") val lightNote: String,
    @SerialName("temp_min_c") val tempMinC: Int,
    @SerialName("temp_max_c") val tempMaxC: Int,
    @SerialName("soil_note") val soilNote: String,
    val humidity: String,
    @SerialName("toxic_to_pets") val toxicToPets: Boolean,
    @SerialName("toxicity_note") val toxicityNote: String
)

@Serializable
data class DiseaseSeed(
    val label: String,
    @SerialName("plant_vi") val plantVi: String,
    @SerialName("disease_vi") val diseaseVi: String,
    @SerialName("is_healthy") val isHealthy: Boolean,
    @SerialName("agent_type") val agentType: String,
    val agent: String? = null,
    val severity: String,
    val symptoms: String,
    val treatment: String,
    val prevention: String
)
