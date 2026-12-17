package com.example.leaflen.domain.repository

import com.example.leaflen.domain.model.AchievementStats
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.model.BadgeStatus
import com.example.leaflen.domain.stats.CareLogPoint
import com.example.leaflen.domain.stats.ScanPoint
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.StreakState
import kotlinx.coroutines.flow.Flow

/** F6.1 chuỗi ngày chăm cây + F6.2 huy hiệu (planv4 9.44). */
interface AchievementRepository {
    /** Tính lại từ vườn và nhật ký tưới mỗi khi chúng đổi; không lưu theo ngày. */
    fun observeStreak(): Flow<StreakState>

    /** Lịch sử chăm cây dựng lại từ vườn + nhật ký tưới, nguồn chung của chuỗi và thống kê. */
    fun observeHistory(): Flow<CareHistory>

    /** Mọi mục nhật ký, rút gọn. */
    fun observeCareLogs(): Flow<List<CareLogPoint>>

    /** Mọi lần quét kèm kết luận tính lại từ kết quả thô (planv4 9.28). */
    fun observeScanPoints(): Flow<List<ScanPoint>>

    fun observeStats(): Flow<AchievementStats>

    /** Đủ 10 huy hiệu theo thứ tự định nghĩa, kèm mốc mở và tiến độ. */
    fun observeBadges(): Flow<List<BadgeStatus>>

    fun observeUnlocked(): Flow<Set<Badge>>

    /** Đã mở mà chưa báo bằng hộp chúc mừng. */
    fun observeUnseen(): Flow<List<Badge>>

    suspend fun unlock(badges: List<Badge>)

    suspend fun markSeen(badges: List<Badge>)
}
