package com.example.leaflen.domain.model

/**
 * Một cây seed trong Danh mục.
 *
 * @param care null nếu thiếu dòng plant_care (không xảy ra với seed hiện tại, nhưng không được crash)
 * @param searchNames mọi tên để tìm: tên Việt, tên khoa học, tên tiếng Anh (inputName), synonym GBIF
 */
data class CatalogEntry(
    val plant: Plant,
    val care: PlantCare?,
    val searchNames: List<String>
)
