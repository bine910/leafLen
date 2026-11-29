package com.example.leaflen.feature.plantdetail

import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.SpeciesLookup

sealed interface PlantDetailUiState {
    data object Loading : PlantDetailUiState
    data object NotFound : PlantDetailUiState

    /**
     * @param plant loài được mở (cây seed, hoặc loài cache từ Pl@ntNet ở bậc 4–6)
     * @param lookup kết quả cascade của [plant]; cây seed tự khớp chính nó ở bậc 1–2
     * @param diseases bệnh mô hình nhận ra cho loài này (rỗng nếu ngoài 19 loài)
     * @param gardenCount số chậu của [gardenTarget] đã có trong vườn
     * @param isFavorite [gardenTarget] đã nằm trong bộ sưu tập yêu thích (F4.2)
     */
    data class Ready(
        val plant: Plant,
        val lookup: SpeciesLookup,
        val diseases: List<DiseaseInfo> = emptyList(),
        val gardenCount: Int = 0,
        val isFavorite: Boolean = false
    ) : PlantDetailUiState {
        /** Khớp seed thì dùng cây seed (nối được plant_care), không thì loài gốc — cùng quy tắc màn Kết quả. */
        val gardenTarget: Plant get() = lookup.seedPlant ?: plant
    }
}
