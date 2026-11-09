package com.example.leaflen.feature.garden

import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.PlantHealth

/** Một ô trong lưới Vườn. [dueInDays]: âm = trễ, 0 = hôm nay, null = chưa có lịch tưới. */
data class GardenItem(
    val plant: GardenPlant,
    val dueInDays: Int?,
    val health: PlantHealth?
) {
    val needsWater: Boolean get() = dueInDays != null && dueInDays <= 0
    val isSick: Boolean get() = health is PlantHealth.Sick
}

enum class GardenFilter(val label: String) { ALL("Tất cả"), NEEDS_WATER("Cần tưới"), SICK("Có bệnh") }

enum class GardenSort(val label: String) { DUE("Cần tưới trước"), NEWEST("Mới thêm"), NAME("Tên A–Z") }

sealed interface GardenUiState {
    data object Loading : GardenUiState
    data object Empty : GardenUiState

    /**
     * @param items đã lọc theo [filter] và sắp theo [sort]
     * @param total số cây trong vườn (không lọc)
     * @param hasReminders có ít nhất một cây đang bật nhắc và có lịch tưới — cần quyền thông báo
     */
    data class Ready(
        val items: List<GardenItem>,
        val total: Int,
        val needsWater: Int,
        val sick: Int,
        val filter: GardenFilter,
        val sort: GardenSort,
        val hasReminders: Boolean = false
    ) : GardenUiState
}
