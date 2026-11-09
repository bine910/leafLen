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
 * @param reminderMinuteOfDay giờ nhắc, tính bằng phút từ 00:00
 * @param snoozedUntil "Hoãn 1 ngày" từ thông báo: không nhắc trước mốc này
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
    val reminderMinuteOfDay: Int = DEFAULT_REMINDER_MINUTE,
    val snoozedUntil: Long? = null,
    val lastWateredAt: Long? = null,
    val addedAt: Long,
    val sourceScanId: Long? = null
) {
    /**
     * Khoảng cách tưới đang áp dụng: số người dùng tự đặt giữ nguyên, còn số theo hướng dẫn của loài
     * thì giãn theo mùa (planv4 6.3). null = chưa có lịch.
     */
    fun intervalDays(region: Region, now: Long, zone: ZoneId): Int? =
        customWaterDays ?: careWaterDays?.let { Watering.seasonal(it, region, now.monthIn(zone)) }

    /** Mốc tính lần tưới tới: lần tưới gần nhất, chưa tưới lần nào thì ngày thêm vào vườn. */
    val wateredBase: Long get() = lastWateredAt ?: addedAt

    /** Số ngày tới lần tưới kế tiếp theo ngày lịch; âm = trễ, 0 = hôm nay, null = chưa có lịch. */
    fun daysUntilWater(region: Region, now: Long, zone: ZoneId): Int? =
        intervalDays(region, now, zone)?.let { Watering.daysUntilDue(wateredBase, it, now, zone) }

    companion object {
        /** 08:00, như thiết kế. */
        const val DEFAULT_REMINDER_MINUTE = 8 * 60
    }
}

/** Miền khí hậu cho hệ số mùa; miền Trung chọn bên gần hơn (planv4 6.3). */
enum class Region { NORTH, SOUTH }

object Watering {
    /** Tính theo ngày lịch, không theo 24 giờ: tưới 22:00 hôm qua với chu kỳ 1 ngày là đến hạn hôm nay. */
    fun daysUntilDue(base: Long, intervalDays: Int, now: Long, zone: ZoneId): Int {
        val baseDate = Instant.ofEpochMilli(base).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(today, baseDate.plusDays(intervalDays.toLong())).toInt()
    }

    /**
     * Hệ số mùa (planv4 6.3, chốt 09/11): water_interval_days viết theo khí hậu ấm ẩm, mùa đông miền Bắc
     * tưới theo số đó là tưới thừa — nguyên nhân chết số một của cây trong nhà.
     */
    fun seasonFactor(region: Region, month: Int): Double = when (region) {
        Region.SOUTH -> 1.0
        Region.NORTH -> when (month) {
            in 5..9 -> 1.0
            3, 4, 10 -> 1.25
            else -> 1.6
        }
    }

    fun seasonal(careDays: Int, region: Region, month: Int): Int =
        maxOf(1, Math.round(careDays * seasonFactor(region, month)).toInt())
}

private fun Long.monthIn(zone: ZoneId): Int = Instant.ofEpochMilli(this).atZone(zone).monthValue

/** Trạng thái sức khoẻ lấy từ lần quét đã tạo ra cây (chỉ khi kết luận chắc chắn). */
sealed interface PlantHealth {
    data object Healthy : PlantHealth
    data class Sick(val disease: DiseaseInfo) : PlantHealth
}
