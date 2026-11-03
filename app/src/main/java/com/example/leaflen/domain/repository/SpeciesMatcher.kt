package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.SpeciesLookup

/** Đối chiếu loài Pl@ntNet với dữ liệu seed (F2.6) và tra dữ liệu mà gate bệnh cần (F1.8). */
interface SpeciesMatcher {
    suspend fun lookup(plant: Plant): SpeciesLookup

    /** 19 loài mô hình bệnh có lớp cho, dùng để tách tiền tố nhãn. */
    suspend fun modelPlants(): List<Plant>

    /** Cả 54 dòng của bảng diseases, theo nhãn. */
    suspend fun diseases(): Map<String, DiseaseInfo>

    /** Các bệnh (không gồm nhãn khoẻ) mô hình nhận ra cho một loài, theo tiền tố nhãn. */
    suspend fun diseasesOf(modelPrefix: String): List<DiseaseInfo>
}
