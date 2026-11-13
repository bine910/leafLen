package com.example.leaflen.domain.model

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object Reminders {
    /**
     * Thời điểm nhắc kế tiếp của một cây, null = không nhắc (tắt nhắc hoặc chưa có lịch tưới).
     *
     * Đến hạn thì nhắc vào giờ đã chọn của ngày đến hạn. Đã trễ thì nhắc lại mỗi ngày cùng giờ cho tới khi
     * bấm "Đã tưới" — hôm nay còn kịp giờ thì hôm nay, không thì sáng mai. "Hoãn 1 ngày" đẩy mốc về sau.
     */
    fun nextTrigger(plant: GardenPlant, region: Region, now: Long, zone: ZoneId): Long? {
        if (!plant.reminderEnabled) return null
        val interval = plant.intervalDays(region, now, zone) ?: return null
        val time = LocalTime.of(plant.reminderMinuteOfDay / 60, plant.reminderMinuteOfDay % 60)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        val dueDate = Instant.ofEpochMilli(plant.wateredBase).atZone(zone).toLocalDate().plusDays(interval.toLong())
        var trigger = ZonedDateTime.of(maxOf(dueDate, today), time, zone)
        if (trigger.toInstant().toEpochMilli() <= now) trigger = trigger.plusDays(1)

        val at = trigger.toInstant().toEpochMilli()
        val snoozed = plant.snoozedUntil
        return if (snoozed != null && snoozed > at) snoozed else at
    }

    /**
     * Thông báo nhắc tưới của cây lúc này còn đúng không: bật nhắc, đang tới hạn hoặc trễ, không hoãn.
     * Cùng điều kiện ReminderReceiver kiểm trước khi đăng.
     */
    fun isDueNow(plant: GardenPlant, region: Region, now: Long, zone: ZoneId): Boolean {
        if (!plant.reminderEnabled) return false
        if (plant.snoozedUntil?.let { it > now } == true) return false
        return plant.daysUntilWater(region, now, zone)?.let { it <= 0 } == true
    }

    /** Mốc "Hoãn 1 ngày": giờ nhắc của ngày mai. */
    fun snoozeUntil(plant: GardenPlant, now: Long, zone: ZoneId): Long {
        val time = LocalTime.of(plant.reminderMinuteOfDay / 60, plant.reminderMinuteOfDay % 60)
        val tomorrow = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(1)
        return ZonedDateTime.of(tomorrow, time, zone).toInstant().toEpochMilli()
    }

    fun formatTime(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)
}
