package com.example.leaflen.domain.streak

import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.model.Watering
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Trạng thái một ngày trên lịch Tiến trình (planv4 9.45). */
enum class DayStatus {
    /** Chưa có cây nào trong vườn. */
    NO_PLANTS,
    /** Cuối ngày không cây nào trễ hạn tưới. */
    GOOD,
    /** Có cây trễ hạn. */
    LATE,
    /** Hôm nay, còn cây tới hạn chưa tưới: chưa tính là tốt hay trễ. */
    PENDING,
    FUTURE
}

/**
 * Lịch sử chăm cây dựng lại từ vườn và nhật ký tưới — nguồn chung của chuỗi (9.44) và thống kê (9.45),
 * để hai nơi không bao giờ nói khác nhau.
 *
 * Với từng cây đã có trong vườn vào ngày D: mốc = lần tưới gần nhất tới hết D (không có thì ngày thêm
 * vào vườn), hạn = mốc + khoảng tưới theo tháng của D; hạn ≤ D là trễ.
 *
 * @param waterLogs mốc thời gian các lần tưới theo id cây (nhật ký loại WATER)
 */
class CareHistory(
    val plants: List<GardenPlant>,
    waterLogs: Map<Long, List<Long>>,
    private val region: Region,
    now: Long,
    private val zone: ZoneId
) {
    val today: LocalDate = now.toDate(zone)

    private val tracked: Map<Long, Tracked> = plants.associate { plant ->
        val dates = (waterLogs[plant.id].orEmpty() + listOfNotNull(plant.lastWateredAt))
            .map { it.toDate(zone) }
            .sorted()
        plant.id to Tracked(plant, plant.addedAt.toDate(zone), dates)
    }

    /** Ngày cây đầu tiên vào vườn; null = vườn trống. */
    val firstDay: LocalDate? = tracked.values.minOfOrNull { it.added }

    fun addedOn(plantId: Long): LocalDate? = tracked[plantId]?.added

    /** Hạn tưới của cây nhìn từ cuối ngày [day]; null = cây chưa có lúc đó hoặc không có lịch. */
    fun dueDate(plantId: Long, day: LocalDate): LocalDate? = tracked[plantId]?.dueDate(day, region)

    /** null = cây không được theo dõi ngày đó (chưa thêm vào vườn hoặc không có lịch). */
    fun isLate(plantId: Long, day: LocalDate): Boolean? = dueDate(plantId, day)?.let { !it.isAfter(day) }

    fun status(day: LocalDate): DayStatus {
        if (day.isAfter(today)) return DayStatus.FUTURE
        val present = tracked.values.filter { !it.added.isAfter(day) }
        if (present.isEmpty()) return DayStatus.NO_PLANTS
        val late = present.any { it.dueDate(day, region)?.isAfter(day) == false }
        return when {
            !late -> DayStatus.GOOD
            day == today -> DayStatus.PENDING
            else -> DayStatus.LATE
        }
    }

    /** Hôm đó có tưới cây nào không (chấm nhỏ trên lịch). */
    fun wateredOn(day: LocalDate): Boolean = tracked.values.any { t -> t.waterDates.binarySearch(day) >= 0 }

    /** Cây tới hạn hoặc trễ hôm nay mà chưa tưới, trễ lâu nhất trước như "Cần chăm hôm nay". */
    fun pendingToday(): List<GardenPlant> = tracked.values
        .mapNotNull { t -> t.dueDate(today, region)?.takeIf { !it.isAfter(today) }?.let { t to it } }
        .sortedWith(compareBy<Pair<Tracked, LocalDate>> { it.second }.thenByDescending { it.first.plant.addedAt })
        .map { it.first.plant }

    private class Tracked(val plant: GardenPlant, val added: LocalDate, val waterDates: List<LocalDate>) {
        fun dueDate(day: LocalDate, region: Region): LocalDate? {
            if (added.isAfter(day)) return null
            val interval = plant.customWaterDays
                ?: plant.careWaterDays?.let { Watering.seasonal(it, region, day.monthValue) }
                ?: return null
            val base = waterDates.lastOrNull { !it.isAfter(day) }?.let { maxOf(it, added) } ?: added
            return base.plusDays(interval.toLong())
        }
    }

    companion object {
        fun Long.toDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
    }
}
