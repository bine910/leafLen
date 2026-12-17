package com.example.leaflen.feature.home

import com.example.leaflen.domain.model.GardenPlant
import java.time.LocalDateTime

/** Một cây trong "Cần chăm hôm nay". [dueInDays] âm = trễ, 0 = hôm nay. */
data class DueItem(val plant: GardenPlant, val dueInDays: Int)

/** Thẻ chuỗi ngày chăm cây (F6.1): chữ đã tính sẵn, màn chỉ việc vẽ. */
data class StreakCard(val title: String, val subtitle: String)

sealed interface HomeUiState {
    data object Loading : HomeUiState

    /**
     * @param now giờ địa phương lúc tính, cho dòng ngày và lời chào
     * @param due cây đến hạn hoặc trễ hạn tưới, trễ nhất trước
     * @param garden tối đa [GARDEN_PREVIEW] cây mới thêm nhất cho hàng "Vườn của tôi"
     * @param gardenCount tổng số cây trong vườn
     * @param unread số thông báo chưa xem (chấm cam trên chuông)
     * @param streak thẻ chuỗi ngày chăm cây ở cuối màn
     */
    data class Ready(
        val now: LocalDateTime,
        val due: List<DueItem>,
        val garden: List<GardenPlant>,
        val gardenCount: Int,
        val unread: Int = 0,
        val streak: StreakCard? = null
    ) : HomeUiState

    companion object {
        /** Ba ô cây + ô "Thêm cây" vừa một hàng 390dp như thiết kế. */
        const val GARDEN_PREVIEW = 3
    }
}
