package com.example.leaflen.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class WateringTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 11, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun countsCalendarDaysNotHours() {
        // Tưới 22:00 ngày 8, chu kỳ 1 ngày: 07:00 ngày 9 là đến hạn dù mới 9 tiếng
        assertEquals(0, Watering.daysUntilDue(at(8, 22), 1, at(9, 7), zone))
    }

    @Test
    fun negativeWhenOverdue() {
        assertEquals(-2, Watering.daysUntilDue(at(1, 9), 5, at(8, 9), zone))
    }

    @Test
    fun futureDue() {
        assertEquals(4, Watering.daysUntilDue(at(8, 9), 5, at(9, 20), zone))
    }

    @Test
    fun customIntervalWinsOverCareAndFallsBackToAddedAt() {
        val plant = GardenPlant(id = 1, nickname = "Lưỡi hổ", scientificName = "x", customWaterDays = 3, careWaterDays = 21, addedAt = at(1, 9))
        // Số tự đặt không bị nhân hệ số mùa, kể cả tháng 11 miền Bắc
        assertEquals(-4, plant.daysUntilWater(Region.NORTH, at(8, 9), zone))
        assertNull(plant.copy(customWaterDays = null, careWaterDays = null).daysUntilWater(Region.NORTH, at(8, 9), zone))
    }

    @Test
    fun seasonFactorFollowsPlan63() {
        assertEquals(1.0, Watering.seasonFactor(Region.NORTH, 7), 0.0)
        assertEquals(1.25, Watering.seasonFactor(Region.NORTH, 4), 0.0)
        assertEquals(1.25, Watering.seasonFactor(Region.NORTH, 10), 0.0)
        assertEquals(1.6, Watering.seasonFactor(Region.NORTH, 1), 0.0)
        assertEquals(1.6, Watering.seasonFactor(Region.NORTH, 11), 0.0)
        assertEquals(1.0, Watering.seasonFactor(Region.SOUTH, 1), 0.0)
    }

    @Test
    fun careIntervalStretchesInNorthernWinter() {
        // Lưỡi hổ 21 ngày: tháng 11 miền Bắc thành 34 ngày, miền Nam giữ 21
        val plant = GardenPlant(id = 1, nickname = "Lưỡi hổ", scientificName = "x", careWaterDays = 21, addedAt = at(1, 9))
        assertEquals(34, plant.intervalDays(Region.NORTH, at(8, 9), zone))
        assertEquals(21, plant.intervalDays(Region.SOUTH, at(8, 9), zone))
        // Không bao giờ xuống dưới 1 ngày
        assertEquals(1, Watering.seasonal(1, Region.SOUTH, 1))
    }
}
