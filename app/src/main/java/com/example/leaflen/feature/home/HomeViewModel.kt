package com.example.leaflen.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.repository.AchievementRepository
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.NotificationRepository
import com.example.leaflen.domain.repository.SettingsRepository
import com.example.leaflen.domain.streak.StreakState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val garden: GardenRepository,
    settings: SettingsRepository,
    notifications: NotificationRepository,
    achievements: AchievementRepository,
    private val clock: Clock
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        garden.observeGarden(),
        settings.region,
        notifications.observeUnreadCount(),
        achievements.observeStreak(),
        achievements.observeUnlocked()
    ) { plants, region, unread, streak, unlocked ->
        val now = clock.millis()
        val zone = clock.zone
        val due = plants
            .mapNotNull { plant -> plant.daysUntilWater(region, now, zone)?.takeIf { it <= 0 }?.let { DueItem(plant, it) } }
            // Trễ lâu nhất lên đầu; cùng mức thì cây mới thêm trước, như màn Vườn
            .sortedWith(compareBy<DueItem> { it.dueInDays }.thenByDescending { it.plant.addedAt })
        HomeUiState.Ready(
            now = LocalDateTime.now(clock),
            due = due,
            garden = plants.sortedByDescending { it.addedAt }.take(HomeUiState.GARDEN_PREVIEW),
            gardenCount = plants.size,
            unread = unread,
            streak = streakCard(streak, unlocked)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    /** Nút "Tưới": ghi nhật ký và dời mốc; lịch nhắc tự đặt lại qua ReminderSync. */
    fun water(id: Long) {
        viewModelScope.launch { garden.water(id, clock.millis()) }
    }
}

/** Chữ của thẻ chuỗi ngày chăm cây (planv4 9.44). */
fun streakCard(streak: StreakState, unlocked: Set<Badge>): StreakCard {
    if (!streak.hasGarden) return StreakCard("Chưa có chuỗi chăm cây", "Thêm cây vào vườn để bắt đầu chuỗi")
    val title = if (streak.current > 0) "Chuỗi ${streak.current} ngày chăm cây" else "Bắt đầu chuỗi chăm cây"
    val pending = streak.pendingToday
    val subtitle = if (pending.isNotEmpty()) {
        val names = pending.first().nickname + if (pending.size > 1) " và ${pending.size - 1} cây khác" else ""
        "Tưới $names hôm nay để ${if (streak.current > 0) "giữ" else "bắt đầu"} chuỗi"
    } else {
        val next = STREAK_BADGES.firstOrNull { it !in unlocked && it.target > streak.current }
        if (next != null) "Thêm ${next.target - streak.current} ngày nữa để mở huy hiệu mới"
        else "Hôm nay đã chăm đủ · kỷ lục ${streak.longest} ngày"
    }
    return StreakCard(title, subtitle)
}

private val STREAK_BADGES = listOf(Badge.STREAK_3, Badge.STREAK_7, Badge.STREAK_30)

/** "Chào buổi sáng" … theo giờ; chưa có tên người dùng tới khi làm Onboarding. */
fun greeting(now: LocalDateTime): String = when (now.hour) {
    in 4..10 -> "Chào buổi sáng"
    in 11..12 -> "Chào buổi trưa"
    in 13..17 -> "Chào buổi chiều"
    else -> "Chào buổi tối"
}

/** "Thứ ba, 10 tháng 11". */
fun dateLine(now: LocalDateTime): String {
    val weekday = when (now.dayOfWeek) {
        DayOfWeek.MONDAY -> "Thứ hai"
        DayOfWeek.TUESDAY -> "Thứ ba"
        DayOfWeek.WEDNESDAY -> "Thứ tư"
        DayOfWeek.THURSDAY -> "Thứ năm"
        DayOfWeek.FRIDAY -> "Thứ sáu"
        DayOfWeek.SATURDAY -> "Thứ bảy"
        DayOfWeek.SUNDAY -> "Chủ nhật"
    }
    return "$weekday, ${now.dayOfMonth} tháng ${now.monthValue}"
}

/** Dòng phụ của một cây cần tưới. */
fun dueText(dueInDays: Int): String =
    if (dueInDays < 0) "Quá hạn tưới ${-dueInDays} ngày" else "Tưới hôm nay"
