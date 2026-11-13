package com.example.leaflen.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RemindersTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 7, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    // Tháng 7: hệ số mùa miền Bắc = 1, nên số ngày đúng bằng hướng dẫn
    private fun plant(wateredDay: Int, interval: Int = 5) = GardenPlant(
        id = 1, nickname = "Bà Trầu", scientificName = "x", careWaterDays = interval,
        lastWateredAt = at(wateredDay, 18), addedAt = at(1, 9)
    )

    @Test
    fun remindsAtChosenTimeOnDueDate() {
        // Tưới ngày 10, chu kỳ 5 → nhắc 08:00 ngày 15
        assertEquals(at(15, 8), Reminders.nextTrigger(plant(10), Region.NORTH, at(11, 12), zone))
    }

    @Test
    fun dueTodayButTimePassedMovesToTomorrow() {
        assertEquals(at(16, 8), Reminders.nextTrigger(plant(10), Region.NORTH, at(15, 8, 1), zone))
    }

    @Test
    fun overdueRemindsLaterTodayIfStillAhead() {
        val p = plant(1).copy(reminderMinuteOfDay = 20 * 60)
        assertEquals(at(15, 20), Reminders.nextTrigger(p, Region.NORTH, at(15, 9), zone))
    }

    @Test
    fun snoozePushesPastDueTime() {
        val now = at(15, 8, 5)
        val snoozed = plant(10).let { it.copy(snoozedUntil = Reminders.snoozeUntil(it, now, zone)) }
        assertEquals(at(16, 8), snoozed.snoozedUntil)
        assertEquals(at(16, 8), Reminders.nextTrigger(snoozed, Region.NORTH, now, zone))
    }

    @Test
    fun noReminderWhenDisabledOrNoSchedule() {
        assertNull(Reminders.nextTrigger(plant(10).copy(reminderEnabled = false), Region.NORTH, at(11, 12), zone))
        assertNull(Reminders.nextTrigger(plant(10).copy(careWaterDays = null), Region.NORTH, at(11, 12), zone))
    }

    @Test
    fun formatsTime() {
        assertEquals("08:00", Reminders.formatTime(480))
        assertEquals("19:05", Reminders.formatTime(19 * 60 + 5))
    }

    @Test
    fun isDueNowOnlyWhileDueEnabledAndNotSnoozed() {
        val now = at(16, 9)   // tưới ngày 10, chu kỳ 5 → trễ 1 ngày
        val overdue = plant(10)
        assertEquals(true, Reminders.isDueNow(overdue, Region.NORTH, now, zone))
        // Vừa tưới trong app: thông báo cũ phải gỡ
        assertEquals(false, Reminders.isDueNow(overdue.copy(lastWateredAt = now), Region.NORTH, now, zone))
        assertEquals(false, Reminders.isDueNow(overdue.copy(reminderEnabled = false), Region.NORTH, now, zone))
        assertEquals(false, Reminders.isDueNow(overdue.copy(snoozedUntil = now + 1), Region.NORTH, now, zone))
        assertEquals(false, Reminders.isDueNow(overdue.copy(careWaterDays = null), Region.NORTH, now, zone))
    }
}
