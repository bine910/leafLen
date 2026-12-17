package com.example.leaflen.domain.stats

import com.example.leaflen.domain.model.CareType
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.CareHistory.Companion.toDate
import com.example.leaflen.domain.streak.CareStreak
import com.example.leaflen.domain.streak.DayStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Khoảng xem số liệu ở màn Tiến trình; "Tất cả" vẫn chặn ở 365 ngày như kỷ lục chuỗi. */
enum class StatsRange(val label: String, val days: Long?) {
    WEEK("7 ngày", 7),
    MONTH("30 ngày", 30),
    ALL("Tất cả", null)
}

/** Một mục nhật ký rút gọn cho thống kê. */
data class CareLogPoint(val plantId: Long, val type: CareType, val loggedAt: Long, val hasPhoto: Boolean)

/** Kết luận của một lần quét, tính lại từ kết quả thô (planv4 9.28). */
enum class ScanOutcome { HEALTHY, SICK, UNDECIDED }

data class ScanPoint(val scannedAt: Long, val species: String?, val outcome: ScanOutcome, val diseaseName: String? = null)

/**
 * @param good số ngày đúng lịch trong khoảng xem
 * @param tracked số ngày có cây (trừ hôm nay khi còn cây chưa tưới)
 * @param deltaPoints chênh lệch điểm phần trăm so với kỳ liền trước; null khi xem "Tất cả" hoặc kỳ trước chưa có cây
 */
data class OnTimeRate(val good: Int, val tracked: Int, val deltaPoints: Int?) {
    val percent: Int get() = percentOf(good, tracked)
}

data class Bar(val label: String, val value: Int)

/** @param photos số mục nhật ký có ảnh (mọi loại) */
data class ActivityStats(val counts: Map<CareType, Int>, val photos: Int, val waterBars: List<Bar>) {
    val total: Int get() = counts.values.sum()
}

/**
 * @param healthy, sick chỉ hai kết luận chắc chắn (05b/05d); còn lại gộp vào [undecided]
 * @param topDisease bệnh gặp nhiều nhất trong các lần có bệnh
 */
data class ScanStats(
    val scans: Int,
    val species: Int,
    val healthy: Int,
    val sick: Int,
    val undecided: Int,
    val topDisease: String?
) {
    val healthyPercent: Int? get() = (healthy + sick).takeIf { it > 0 }?.let { percentOf(healthy, it) }
}

/**
 * Số liệu của một cây trong khoảng xem.
 *
 * @param onTime, tracked null = cây chưa có lịch tưới
 * @param lateDays số ngày cây trễ hạn trong khoảng xem
 */
data class PlantProgress(
    val plant: GardenPlant,
    val onTime: Int?,
    val tracked: Int?,
    val lateDays: Int,
    val waterings: Int,
    val daysInGarden: Int
) {
    val percent: Int? get() = tracked?.takeIf { it > 0 }?.let { percentOf(onTime!!, it) }
}

fun percentOf(part: Int, whole: Int): Int = if (whole == 0) 0 else Math.round(part * 100.0 / whole).toInt()

/** Hàm thuần cho màn Tiến trình (F6.1, planv4 9.45); dựng trên [CareHistory] như chuỗi. */
object ProgressStats {

    /** Các ngày của khoảng xem, kết thúc hôm nay. */
    fun window(history: CareHistory, range: StatsRange): ClosedRange<LocalDate> {
        val today = history.today
        val start = when (val days = range.days) {
            null -> maxOf(history.firstDay ?: today, today.minusDays(CareStreak.LOOKBACK_DAYS))
            else -> today.minusDays(days - 1)
        }
        return start..today
    }

    /** null = vườn trống. */
    fun onTimeRate(history: CareHistory, range: StatsRange): OnTimeRate? {
        history.firstDay ?: return null
        val window = window(history, range)
        val (good, tracked) = countDays(history, window)
        val delta = range.days?.let { days ->
            val prev = window.start.minusDays(days)..window.start.minusDays(1)
            val (pGood, pTracked) = countDays(history, prev)
            if (pTracked == 0 || tracked == 0) null else percentOf(good, tracked) - percentOf(pGood, pTracked)
        }
        return OnTimeRate(good, tracked, delta)
    }

    private fun countDays(history: CareHistory, range: ClosedRange<LocalDate>): Pair<Int, Int> {
        var good = 0
        var tracked = 0
        range.days().forEach { day ->
            when (history.status(day)) {
                DayStatus.GOOD -> { good++; tracked++ }
                DayStatus.LATE -> tracked++
                else -> Unit
            }
        }
        return good to tracked
    }

    fun activity(history: CareHistory, logs: List<CareLogPoint>, range: StatsRange, zone: ZoneId): ActivityStats {
        val window = window(history, range)
        val inWindow = logs.filter { it.loggedAt.toDate(zone) in window }
        val counts = CareType.entries.associateWith { type -> inWindow.count { it.type == type } }
        val waterDays = inWindow.filter { it.type == CareType.WATER }.map { it.loggedAt.toDate(zone) }
        return ActivityStats(counts, photos = inWindow.count { it.hasPhoto }, waterBars = waterBars(window, waterDays, range))
    }

    /** 7 ngày: mỗi cột một ngày; 30 ngày: một tuần (từ thứ hai); Tất cả: một tháng. */
    private fun waterBars(window: ClosedRange<LocalDate>, waterDays: List<LocalDate>, range: StatsRange): List<Bar> {
        val bucketOf: (LocalDate) -> LocalDate = when (range) {
            StatsRange.WEEK -> { d -> d }
            StatsRange.MONTH -> { d -> maxOf(window.start, d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))) }
            StatsRange.ALL -> { d -> maxOf(window.start, d.withDayOfMonth(1)) }
        }
        val label: (LocalDate) -> String = when (range) {
            StatsRange.WEEK -> ::weekdayShort
            StatsRange.MONTH -> { d -> d.format(DayMonth) }
            StatsRange.ALL -> { d -> "Th${d.monthValue}" }
        }
        val counts = waterDays.groupingBy(bucketOf).eachCount()
        return window.days().map(bucketOf).distinct().map { Bar(label(it), counts[it] ?: 0) }.toList()
    }

    fun scans(points: List<ScanPoint>, history: CareHistory, range: StatsRange, zone: ZoneId): ScanStats {
        // Quét không phụ thuộc vườn: "Tất cả" là cả 365 ngày, kể cả trước cây đầu tiên
        val window = if (range == StatsRange.ALL) history.today.minusDays(CareStreak.LOOKBACK_DAYS)..history.today
        else window(history, range)
        val inWindow = points.filter { it.scannedAt.toDate(zone) in window }
        return ScanStats(
            scans = inWindow.size,
            species = inWindow.mapNotNull { it.species }.distinct().size,
            healthy = inWindow.count { it.outcome == ScanOutcome.HEALTHY },
            sick = inWindow.count { it.outcome == ScanOutcome.SICK },
            undecided = inWindow.count { it.outcome == ScanOutcome.UNDECIDED },
            topDisease = inWindow.filter { it.outcome == ScanOutcome.SICK }.mapNotNull { it.diseaseName }
                .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        )
    }

    /** Cây tỉ lệ thấp nhất trước; cây chưa có lịch xuống cuối. */
    fun plants(history: CareHistory, logs: List<CareLogPoint>, range: StatsRange, zone: ZoneId): List<PlantProgress> {
        val window = window(history, range)
        return history.plants.map { plant ->
            var onTime = 0
            var tracked = 0
            var late = 0
            var scheduled = false
            window.days().forEach { day ->
                when (history.isLate(plant.id, day)) {
                    null -> Unit
                    false -> { scheduled = true; onTime++; tracked++ }
                    true -> {
                        scheduled = true
                        // Hôm nay còn kịp tưới: chưa tính
                        if (day != history.today) { late++; tracked++ }
                    }
                }
            }
            val added = history.addedOn(plant.id)!!
            PlantProgress(
                plant = plant,
                onTime = onTime.takeIf { scheduled },
                tracked = tracked.takeIf { scheduled },
                lateDays = late,
                waterings = logs.count { it.plantId == plant.id && it.type == CareType.WATER && it.loggedAt.toDate(zone) in window },
                daysInGarden = ChronoUnit.DAYS.between(added, history.today).toInt()
            )
        }.sortedWith(compareBy<PlantProgress> { it.percent == null }.thenBy { it.percent }.thenByDescending { it.lateDays })
    }

    private fun ClosedRange<LocalDate>.days(): Sequence<LocalDate> =
        generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(endInclusive) }

    private val DayMonth = DateTimeFormatter.ofPattern("dd/MM")
}

fun weekdayShort(day: LocalDate): String = when (day.dayOfWeek) {
    DayOfWeek.MONDAY -> "T2"
    DayOfWeek.TUESDAY -> "T3"
    DayOfWeek.WEDNESDAY -> "T4"
    DayOfWeek.THURSDAY -> "T5"
    DayOfWeek.FRIDAY -> "T6"
    DayOfWeek.SATURDAY -> "T7"
    DayOfWeek.SUNDAY -> "CN"
}
