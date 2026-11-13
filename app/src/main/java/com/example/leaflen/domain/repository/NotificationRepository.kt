package com.example.leaflen.domain.repository

import kotlinx.coroutines.flow.Flow

/** Một thông báo app đã đăng, cho màn Thông báo. */
data class NotificationEntry(
    val id: Long,
    val plantId: Long,
    val title: String,
    val text: String,
    val postedAt: Long,
    val read: Boolean
)

/** Nhật ký thông báo; app tự ghi vì Android không cho đọc lại thông báo đã bị vuốt bỏ. */
interface NotificationRepository {
    /** Mới nhất trước. */
    fun observeAll(): Flow<List<NotificationEntry>>

    fun observeUnreadCount(): Flow<Int>

    /** Ghi một thông báo vừa đăng và dọn các dòng quá [RETENTION_DAYS] ngày. */
    suspend fun record(plantId: Long, title: String, text: String, at: Long)

    suspend fun markAllRead(at: Long)

    companion object {
        const val RETENTION_DAYS = 30
    }
}
