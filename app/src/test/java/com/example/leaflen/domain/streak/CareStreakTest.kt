package com.example.leaflen.domain.streak

import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class CareStreakTest {

    private val zone: ZoneId = ZoneOffset.ofHours(7)
    private val today: LocalDate = LocalDate.of(2026, 6, 20) // tháng 6: hệ số mùa 1.0 cả hai miền

    private fun at(date: LocalDate, hour: Int = 9): Long = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun daysAgo(n: Long, hour: Int = 9) = at(today.minusDays(n), hour)
    private val now = at(today, 10)

    private fun plant(id: Long, addedDaysAgo: Long, every: Int?, custom: Int? = null, reminder: Boolean = true) =
        GardenPlant(
            id = id, nickname = "Cây $id", scientificName = null,
            careWaterDays = every, customWaterDays = custom,
            reminderEnabled = reminder, addedAt = daysAgo(addedDaysAgo)
        )

    private fun compute(plants: List<GardenPlant>, logs: Map<Long, List<Long>> = emptyMap(), region: Region = Region.SOUTH, now: Long = this.now) =
        CareStreak.compute(plants, logs, region, now, zone)

    @Test
    fun `empty garden has no streak`() {
        val s = compute(emptyList())
        assertFalse(s.hasGarden)
        assertEquals(0, s.current)
    }

    @Test
    fun `plant added today counts today`() {
        val s = compute(listOf(plant(1, addedDaysAgo = 0, every = 3)))
        assertEquals(1, s.current)
        assertTrue(s.pendingToday.isEmpty())
    }

    @Test
    fun `watered on schedule every day keeps the whole streak`() {
        // Thêm 6 ngày trước, chu kỳ 2 ngày, tưới đúng hạn: ngày -4, -2, 0
        val p = plant(1, addedDaysAgo = 6, every = 2)
        val s = compute(listOf(p), mapOf(1L to listOf(daysAgo(4), daysAgo(2), daysAgo(0))))
        assertEquals(7, s.current)
        assertEquals(7, s.longest)
    }

    @Test
    fun `due today but not watered yet does not break the streak`() {
        // Tưới lần cuối 2 ngày trước, chu kỳ 2 → hạn hôm nay
        val p = plant(1, addedDaysAgo = 4, every = 2)
        val s = compute(listOf(p), mapOf(1L to listOf(daysAgo(2))))
        assertEquals(4, s.current) // -4..-1
        assertEquals(listOf(p), s.pendingToday)
    }

    @Test
    fun `watering today adds today`() {
        val p = plant(1, addedDaysAgo = 4, every = 2)
        val s = compute(listOf(p), mapOf(1L to listOf(daysAgo(2), at(today, 8))))
        assertEquals(5, s.current)
        assertTrue(s.pendingToday.isEmpty())
    }

    @Test
    fun `overdue day breaks the streak`() {
        // Thêm 10 ngày trước, chu kỳ 2, tưới ngày -8 rồi tới -4 mới tưới lại
        val p = plant(1, addedDaysAgo = 10, every = 2)
        val logs = mapOf(1L to listOf(daysAgo(8), daysAgo(4), daysAgo(2), daysAgo(0)))
        val s = compute(listOf(p), logs)
        // Hạn -6, tưới -4 → ngày -6 và -5 trễ; chuỗi hiện tại từ -4 tới hôm nay
        assertEquals(5, s.current)
        // Trước đó: -10..-7 là 4 ngày
        assertEquals(5, s.longest)
    }

    @Test
    fun `longest keeps the older run`() {
        // 20 ngày đúng lịch, rồi trễ 1 ngày, rồi 3 ngày đúng
        val p = plant(1, addedDaysAgo = 24, every = 1)
        val waters = (24L downTo 5L).map { daysAgo(it) } + (3L downTo 0L).map { daysAgo(it) }
        val s = compute(listOf(p), mapOf(1L to waters))
        // Ngày -4 không tưới → hạn -4 (base -5 + 1) trễ
        assertEquals(4, s.current)
        assertEquals(20, s.longest)
    }

    @Test
    fun `days before a plant was added ignore it`() {
        val old = plant(1, addedDaysAgo = 5, every = null) // không có lịch: không bao giờ trễ
        val young = plant(2, addedDaysAgo = 1, every = 1) // thêm hôm qua, hạn hôm nay
        val s = compute(listOf(old, young))
        assertEquals(5, s.current) // -5..-1
        assertEquals(listOf(young), s.pendingToday)
    }

    @Test
    fun `season factor stretches the interval in the north winter`() {
        val winter = LocalDate.of(2026, 1, 20)
        val winterNow = at(winter, 10)
        // Chu kỳ 5 ngày; tháng 1 miền Bắc x1.6 = 8 ngày. Thêm 6 ngày trước, chưa tưới
        val p = GardenPlant(id = 1, nickname = "A", scientificName = null, careWaterDays = 5, addedAt = at(winter.minusDays(6)))
        val north = CareStreak.compute(listOf(p), emptyMap(), Region.NORTH, winterNow, zone)
        val south = CareStreak.compute(listOf(p), emptyMap(), Region.SOUTH, winterNow, zone)
        assertEquals(7, north.current)
        assertTrue(north.pendingToday.isEmpty())
        assertEquals(0, south.current) // hạn -1 bị trễ, hôm nay cũng trễ
        assertEquals(listOf(p), south.pendingToday)
    }

    @Test
    fun `pending plants are ordered most overdue first`() {
        val late1 = plant(1, addedDaysAgo = 2, every = 1)  // hạn -1
        val late5 = plant(2, addedDaysAgo = 6, every = 1)  // hạn -5
        val dueToday = plant(3, addedDaysAgo = 1, every = 1) // hạn hôm nay
        val s = compute(listOf(late1, dueToday, late5))
        assertEquals(listOf(late5, late1, dueToday), s.pendingToday)
    }

    @Test
    fun `plant with reminders off still counts`() {
        val p = plant(1, addedDaysAgo = 3, every = 1, reminder = false)
        val s = compute(listOf(p))
        assertEquals(0, s.current)
        assertEquals(listOf(p), s.pendingToday)
    }

    @Test
    fun `custom interval wins over care days`() {
        val p = plant(1, addedDaysAgo = 3, every = 1, custom = 7)
        val s = compute(listOf(p))
        assertEquals(4, s.current)
    }

    @Test
    fun `lookback is capped`() {
        val p = plant(1, addedDaysAgo = 800, every = null)
        val s = compute(listOf(p))
        assertEquals(CareStreak.LOOKBACK_DAYS.toInt() + 1, s.current)
    }
}
