package com.example.leaflen.feature.notifications

import java.time.LocalDate

/** Tình trạng hiện tại của cây mà thông báo nhắc tới, suy ra từ cây chứ không lưu. */
sealed interface NotificationStatus {
    /** [at] chỉ có ở thông báo mới nhất của cây; thông báo cũ hơn không biết lần tưới nào trả lời nó. */
    data class Watered(val at: Long?) : NotificationStatus
    data class Snoozed(val until: Long) : NotificationStatus
    /** Vẫn tới hạn tưới; [canWater] chỉ ở thông báo mới nhất của cây để không lặp nút. */
    data class Pending(val canWater: Boolean) : NotificationStatus
    /** Đã tắt nhắc, đổi lịch, hoặc cây chưa tới hạn nữa mà không có lần tưới nào sau thông báo. */
    data object None : NotificationStatus
}

/** @param isNew chưa đọc lúc mở màn (đánh dấu đã đọc ngay khi mở, nhưng vẫn tô nổi tới lần mở sau) */
data class NotificationItem(
    val id: Long,
    val plantId: Long,
    val title: String,
    val text: String,
    val postedAt: Long,
    val isNew: Boolean,
    val status: NotificationStatus
)

data class NotificationSection(val day: LocalDate, val items: List<NotificationItem>)

sealed interface NotificationsUiState {
    data object Loading : NotificationsUiState
    data object Empty : NotificationsUiState
    data class Ready(val sections: List<NotificationSection>, val today: LocalDate) : NotificationsUiState
}
