package com.example.leaflen.domain.model

 data class Plant ( val scientificName: String,
              val commonNames: List<String> = emptyList(),
              val family: String? = null,
              val genus: String? = null,
              val gbifId: String? = null,
              val imageUrl: String? = null){
    val displayName: String
        get() = commonNames.firstOrNull() ?: scientificName
}