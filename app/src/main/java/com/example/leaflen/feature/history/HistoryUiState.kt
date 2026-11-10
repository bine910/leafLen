package com.example.leaflen.feature.history

import com.example.leaflen.core.common.ErrorType
import java.time.LocalDate

/**
 * Một dòng trong Lịch sử.
 *
 * @param title tên tiếng Việt nếu khớp cây seed, không thì tên Pl@ntNet; null = chưa xác định loài
 * @param score điểm Pl@ntNet của loài đang chọn; null khi chưa có loài
 * @param diseaseName chỉ có khi chẩn đoán kết luận có bệnh (05b), không lấy nhãn thô của mô hình
 * @param error lỗi tra loài; null khi đã có loài
 */
data class HistoryItem(
    val id: Long,
    val imagePath: String,
    val scannedAt: Long,
    val title: String?,
    val scientificName: String?,
    val score: Float?,
    val diseaseName: String?,
    val inGarden: Boolean,
    val error: ErrorType?
) {
    /** Không nhận ra loài thì gửi lại cùng ảnh vô ích; hết quota vẫn cho thử vì có thể đã sang ngày mới. */
    val canRetry: Boolean get() = title == null && error != null && error != ErrorType.NOT_FOUND
    val isSick: Boolean get() = diseaseName != null
}

data class HistorySection(val day: LocalDate, val items: List<HistoryItem>)

enum class HistoryFilter(val label: String) { ALL("Tất cả"), IN_GARDEN("Đã lưu vào vườn"), SICK("Có bệnh") }

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState

    /**
     * @param sections đã lọc theo [filter] và [query], nhóm theo ngày, mới nhất trước
     * @param total số lần quét (không lọc)
     * @param today để tiêu đề nhóm ghi "Hôm nay" / "Hôm qua"
     */
    data class Ready(
        val sections: List<HistorySection>,
        val total: Int,
        val filter: HistoryFilter,
        val query: String,
        val today: LocalDate
    ) : HistoryUiState
}
