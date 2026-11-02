package com.example.leaflen.domain.model

data class Plant(
    val scientificName: String,
    val commonNames: List<String> = emptyList(),
    val family: String? = null,
    val genus: String? = null,
    val gbifId: String? = null,
    val imageUrl: String? = null,
    // Chỉ cây seed có: null với loài cache từ Pl@ntNet
    val inputName: String? = null,
    val vietnameseName: String? = null,
    val modelPrefix: String? = null,
    val coverage: Coverage = Coverage.NONE
) {
    val displayName: String
        get() = commonNames.firstOrNull() ?: scientificName

    val isSeed: Boolean
        get() = inputName != null
}

/** Độ phủ của mô hình bệnh với loài này (planv4 2.4). NONE = ngoài 19 loài. */
enum class Coverage { FULL, HEALTHY_ONLY, DISEASE_ONLY, NONE }
