package com.example.leaflen.feature.progress

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.model.BadgeStatus
import com.example.leaflen.domain.stats.CareLogPoint
import com.example.leaflen.domain.stats.ScanPoint
import com.example.leaflen.domain.repository.AchievementRepository
import com.example.leaflen.domain.stats.ProgressStats
import com.example.leaflen.domain.stats.StatsRange
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.CareStreak
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class ProgressViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    achievements: AchievementRepository,
    private val clock: Clock
) : ViewModel() {

    /** Mở từ hộp chúc mừng: cuộn thẳng tới lưới huy hiệu. */
    val scrollToBadges: Boolean = savedStateHandle["scrollToBadges"] ?: false

    private val range = MutableStateFlow(StatsRange.MONTH)
    /** null = tháng hiện tại. */
    private val month = MutableStateFlow<YearMonth?>(null)

    private val data = combine(
        achievements.observeHistory(),
        achievements.observeCareLogs(),
        achievements.observeScanPoints(),
        achievements.observeBadges()
    ) { history, logs, scans, badges -> Data(history, logs, scans, badges) }

    val uiState: StateFlow<ProgressUiState> = combine(data, range, month) { d, range, month ->
        val zone = clock.zone
        val h = d.history
        ProgressUiState.Ready(
            streak = CareStreak.compute(h),
            calendar = calendar(h, month),
            range = range,
            rate = ProgressStats.onTimeRate(h, range),
            activity = ProgressStats.activity(h, d.logs, range, zone),
            scans = ProgressStats.scans(d.scans, h, range, zone),
            plants = ProgressStats.plants(h, d.logs, range, zone),
            badges = d.badges
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState.Loading)

    fun selectRange(value: StatsRange) {
        range.value = value
    }

    fun previousMonth() = shiftMonth(-1)
    fun nextMonth() = shiftMonth(1)

    private fun shiftMonth(delta: Long) {
        val current = YearMonth.now(clock)
        month.update { ((it ?: current).plusMonths(delta)).takeIf { m -> m < current } }
    }

    private data class Data(
        val history: CareHistory,
        val logs: List<CareLogPoint>,
        val scans: List<ScanPoint>,
        val badges: List<BadgeStatus>
    )

    companion object {
        /** Lùi tối đa 12 tháng (gồm tháng này), và không trước tháng có cây đầu tiên. */
        fun calendar(history: CareHistory, requested: YearMonth?): CalendarMonth {
            val current = YearMonth.from(history.today)
            val earliest = maxOf(
                history.firstDay?.let(YearMonth::from) ?: current,
                current.minusMonths(11)
            )
            val month = (requested ?: current).coerceIn(earliest, current)
            val lead = month.atDay(1).dayOfWeek.value - 1
            val days = (1..month.lengthOfMonth()).map { d ->
                val date = month.atDay(d)
                CalendarDay(date, history.status(date), history.wateredOn(date), date == history.today)
            }
            return CalendarMonth(month, List(lead) { null } + days, canPrevious = month > earliest, canNext = month < current)
        }
    }
}

/** Dòng dưới tên huy hiệu chưa mở: điều kiện, kèm tiến độ "3/5 cây" nếu huy hiệu có đếm. */
fun lockedLine(badge: Badge, progress: Int): String =
    if (badge.unit == null) badge.condition
    else "${badge.condition} · ${minOf(progress, badge.target)}/${badge.target} ${badge.unit}"
