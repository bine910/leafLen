package com.example.leaflen.feature.garden

import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.PlantHealth

sealed interface GardenPlantUiState {
    data object Loading : GardenPlantUiState

    /** Cây đã bị xoá (hoặc id sai). */
    data object NotFound : GardenPlantUiState

    /**
     * @param dueInDays âm = trễ, 0 = hôm nay, null = chưa có lịch tưới
     * @param health theo lần quét đã tạo ra cây; null khi không có kết luận chắc chắn
     * @param journal mới nhất trước
     */
    data class Ready(
        val plant: GardenPlant,
        val dueInDays: Int?,
        val health: PlantHealth?,
        val journal: List<JournalEntry>,
        val now: Long
    ) : GardenPlantUiState
}

/** Một dòng trên dòng thời gian nhật ký. */
sealed interface JournalEntry {
    val at: Long

    data class Log(val entry: CareEntry) : JournalEntry {
        override val at: Long get() = entry.loggedAt
    }

    /** Lần quét đã tạo ra cây; chẩn đoán tính lại mỗi lần mở như màn Kết quả. */
    data class Scan(val scanId: Long, val imagePath: String, override val at: Long, val health: PlantHealth?) : JournalEntry

    data class Added(override val at: Long) : JournalEntry
}
