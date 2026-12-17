package com.example.leaflen.feature.progress

import com.example.leaflen.domain.model.BadgeStatus
import com.example.leaflen.domain.stats.ActivityStats
import com.example.leaflen.domain.stats.OnTimeRate
import com.example.leaflen.domain.stats.PlantProgress
import com.example.leaflen.domain.stats.ScanStats
import com.example.leaflen.domain.stats.StatsRange
import com.example.leaflen.domain.streak.DayStatus
import com.example.leaflen.domain.streak.StreakState
import java.time.LocalDate
import java.time.YearMonth

/** Một ô ngày trên lịch; [watered] = hôm đó có tưới (chấm nhỏ). */
data class CalendarDay(val date: LocalDate, val status: DayStatus, val watered: Boolean, val isToday: Boolean)

/**
 * Lịch một tháng, tuần bắt đầu thứ hai.
 *
 * @param cells null = ô trống đầu tháng để ngày 1 rơi đúng thứ
 */
data class CalendarMonth(
    val month: YearMonth,
    val cells: List<CalendarDay?>,
    val canPrevious: Boolean,
    val canNext: Boolean
)

sealed interface ProgressUiState {
    data object Loading : ProgressUiState

    /**
     * @param rate null = vườn trống
     * @param plants số liệu từng cây, tỉ lệ thấp nhất trước
     */
    data class Ready(
        val streak: StreakState,
        val calendar: CalendarMonth,
        val range: StatsRange,
        val rate: OnTimeRate?,
        val activity: ActivityStats,
        val scans: ScanStats,
        val plants: List<PlantProgress>,
        val badges: List<BadgeStatus>
    ) : ProgressUiState {
        val unlockedCount: Int get() = badges.count { it.unlocked }
    }
}
