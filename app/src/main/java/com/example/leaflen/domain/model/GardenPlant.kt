package com.example.leaflen.domain.model

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Một chậu trong "Vườn của tôi".
 *
 * @param scientificName null = lưu tạm lúc chưa biết loài (planv4 9.15)
 * @param photoPath ảnh riêng của chậu (ảnh quét, hoặc ảnh người dùng thêm); null thì dùng [speciesImageUrl]
 * @param customWaterDays số ngày tưới người dùng tự đặt; null = theo [careWaterDays]
 * @param careWaterDays số ngày tưới theo hướng dẫn chăm sóc của loài (cascade bậc 1–4); null = không có
 */
data class GardenPlant(
    val id: Long,
    val nickname: String,
    val scientificName: String?,
    val photoPath: String? = null,
    val speciesImageUrl: String? = null,
    val location: String? = null,
    val customWaterDays: Int? = null,
    val careWaterDays: Int? = null,
    val reminderEnabled: Boolean = true,
    val lastWateredAt: Long? = null,
    val addedAt: Long,
    val sourceScanId: Long? = null
) {
    val waterIntervalDays: Int? get() = customWaterDays ?: careWaterDays

    /** Mốc tính lần tưới tới: lần tưới gần nhất, chưa tưới lần nào thì ngày thêm vào vườn. */
    val wateredBase: Long get() = lastWateredAt ?: addedAt

    /** Số ngày tới lần tưới kế tiếp theo ngày lịch; âm = trễ, 0 = hôm nay, null = chưa có lịch. */
    fun daysUntilWater(now: Long, zone: ZoneId): Int? =
        waterIntervalDays?.let { Watering.daysUntilDue(wateredBase, it, now, zone) }
}

object Watering {
    /** Tính theo ngày lịch, không theo 24 giờ: tưới 22:00 hôm qua với chu kỳ 1 ngày là đến hạn hôm nay. */
    fun daysUntilDue(base: Long, intervalDays: Int, now: Long, zone: ZoneId): Int {
        val baseDate = Instant.ofEpochMilli(base).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(today, baseDate.plusDays(intervalDays.toLong())).toInt()
    }
}

/** Trạng thái sức khoẻ lấy từ lần quét đã tạo ra cây (chỉ khi kết luận chắc chắn). */
sealed interface PlantHealth {
    data object Healthy : PlantHealth
    data class Sick(val disease: DiseaseInfo) : PlantHealth
}
