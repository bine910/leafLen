package com.example.leaflen.domain.repository

import kotlinx.coroutines.flow.Flow

/** F1.6: lượt nhận dạng Pl@ntNet còn lại trong ngày của API key, lấy từ lần gọi gần nhất. */
interface QuotaRepository {
    /** null khi hôm nay chưa gọi API lần nào: số của hôm trước đã hết hiệu lực. */
    val remainingToday: Flow<Int?>
    suspend fun record(remaining: Int)
}
