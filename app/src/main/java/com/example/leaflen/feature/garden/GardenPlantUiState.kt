package com.example.leaflen.feature.garden

import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.PlantHealth
import com.example.leaflen.domain.model.Region

sealed interface GardenPlantUiState {
    data object Loading : GardenPlantUiState

    /** Cây đã bị xoá (hoặc id sai). */
    data object NotFound : GardenPlantUiState

    /**
     * @param intervalDays khoảng tưới đang áp dụng (đã tính hệ số mùa nếu theo loài); null = chưa có lịch
     * @param suggestedDays số ngày gợi ý của loài cho tháng này (đã nhân hệ số mùa); null = loài chưa có hướng dẫn
     * @param seasonStretched gợi ý đang bị giãn vì mùa lạnh
     * @param dueInDays âm = trễ, 0 = hôm nay, null = chưa có lịch tưới
     * @param health theo lần quét đã tạo ra cây; null khi không có kết luận chắc chắn
     * @param journal mới nhất trước
     */
    data class Ready(
        val plant: GardenPlant,
        val region: Region,
        val intervalDays: Int?,
        val suggestedDays: Int?,
        val seasonStretched: Boolean,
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
