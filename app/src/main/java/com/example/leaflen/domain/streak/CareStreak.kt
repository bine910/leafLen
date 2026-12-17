package com.example.leaflen.domain.streak

import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import java.time.ZoneId

/**
 * Chuỗi ngày chăm cây (F6.1, planv4 9.44).
 *
 * @param current số ngày liên tiếp đúng lịch tính tới hôm qua, cộng hôm nay nếu hôm nay đã xong
 * @param longest chuỗi dài nhất trong [CareStreak.LOOKBACK_DAYS] ngày gần nhất (gồm cả [current])
 * @param pendingToday cây đang tới hạn/quá hạn hôm nay mà chưa tưới; rỗng = hôm nay đã tính vào chuỗi
 * @param hasGarden false = vườn trống, chưa có chuỗi
 */
data class StreakState(
    val current: Int,
    val longest: Int,
    val pendingToday: List<GardenPlant>,
    val hasGarden: Boolean
) {
    companion object {
        val EMPTY = StreakState(current = 0, longest = 0, pendingToday = emptyList(), hasGarden = false)
    }
}

/**
 * Hàm thuần tính chuỗi từ vườn và nhật ký tưới; không lưu gì theo ngày.
 *
 * Một ngày D "đúng lịch" khi cuối ngày D không cây nào quá hạn tưới. Với từng cây đã có trong vườn
 * vào ngày D: mốc = lần tưới gần nhất tính tới hết D (không có thì ngày thêm vào vườn), hạn = mốc
 * + khoảng tưới theo tháng của D; hạn ≤ D là trễ. Ngày không có cây nào tới hạn vẫn tính.
 *
 * Gần đúng có chủ ý: "Hoãn 1 ngày" không giữ chuỗi, và số ngày tự đặt áp cho cả quá khứ.
 */
object CareStreak {
    const val LOOKBACK_DAYS = 365L

    /**
     * @param waterLogs mốc thời gian các lần tưới theo id cây (nhật ký loại WATER)
     */
    fun compute(
        plants: List<GardenPlant>,
        waterLogs: Map<Long, List<Long>>,
        region: Region,
        now: Long,
        zone: ZoneId
    ): StreakState = compute(CareHistory(plants, waterLogs, region, now, zone))

    fun compute(history: CareHistory): StreakState {
        val first = history.firstDay ?: return StreakState.EMPTY
        val today = history.today
        var run = 0
        var longest = 0
        var day = maxOf(first, today.minusDays(LOOKBACK_DAYS))
        while (day.isBefore(today)) {
            run = if (history.status(day) == DayStatus.GOOD) run + 1 else 0
            longest = maxOf(longest, run)
            day = day.plusDays(1)
        }
        // Hôm nay chưa xong thì chưa cộng nhưng cũng chưa đứt
        val pending = history.pendingToday()
        val current = if (pending.isEmpty()) run + 1 else run
        return StreakState(
            current = current,
            longest = maxOf(longest, current),
            pendingToday = pending,
            hasGarden = true
        )
    }
}
