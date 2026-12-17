package com.example.leaflen.domain.stats

import com.example.leaflen.domain.model.CareType
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.DayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ProgressStatsTest {

    private val zone: ZoneId = ZoneOffset.ofHours(7)
    private val today: LocalDate = LocalDate.of(2026, 6, 20) // thứ bảy, tháng 6: hệ số mùa 1.0

    private fun at(date: LocalDate, hour: Int = 9): Long = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun daysAgo(n: Long) = at(today.minusDays(n))
    private fun day(n: Long) = today.minusDays(n)

    private fun plant(id: Long, addedDaysAgo: Long, every: Int?) =
        GardenPlant(id = id, nickname = "Cây $id", scientificName = null, customWaterDays = every, addedAt = daysAgo(addedDaysAgo))

    private fun history(plants: List<GardenPlant>, logs: Map<Long, List<Long>> = emptyMap()) =
        CareHistory(plants, logs, Region.SOUTH, at(today, 20), zone)

    // Thêm 5 ngày trước, chu kỳ 2, tưới ngày -3 → trễ từ ngày -1
    private val sample = history(listOf(plant(1, 5, 2)), mapOf(1L to listOf(daysAgo(3))))

    @Test
    fun `day statuses`() {
        assertEquals(DayStatus.NO_PLANTS, sample.status(day(6)))
        assertEquals(DayStatus.GOOD, sample.status(day(5)))
        assertEquals(DayStatus.GOOD, sample.status(day(2)))
        assertEquals(DayStatus.LATE, sample.status(day(1)))
        assertEquals(DayStatus.PENDING, sample.status(today))
        assertEquals(DayStatus.FUTURE, sample.status(today.plusDays(1)))
        assertTrue(sample.wateredOn(day(3)))
        assertFalse(sample.wateredOn(day(2)))
    }

    @Test
    fun `on time rate skips days without plants and a pending today`() {
        val rate = ProgressStats.onTimeRate(sample, StatsRange.WEEK)!!
        assertEquals(4, rate.good)
        assertEquals(5, rate.tracked)
        assertEquals(80, rate.percent)
        assertNull(rate.deltaPoints) // kỳ trước chưa có cây
    }

    @Test
    fun `empty garden has no rate`() = assertNull(ProgressStats.onTimeRate(history(emptyList()), StatsRange.MONTH))

    @Test
    fun `delta compares with the previous period`() {
        // Chu kỳ 1 ngày, tưới mỗi ngày trừ ngày -10 → kỳ trước 6/7, kỳ này 7/7
        val waters = (12L downTo 0L).filter { it != 10L }.map { daysAgo(it) }
        val h = history(listOf(plant(1, 13, 1)), mapOf(1L to waters))
        val rate = ProgressStats.onTimeRate(h, StatsRange.WEEK)!!
        assertEquals(100, rate.percent)
        assertEquals(14, rate.deltaPoints) // 100 - 86
    }

    @Test
    fun `all range starts at the first plant`() {
        assertEquals(day(5)..today, ProgressStats.window(sample, StatsRange.ALL))
        assertEquals(day(29)..today, ProgressStats.window(sample, StatsRange.MONTH))
    }

    @Test
    fun `activity counts and water bars`() {
        val logs = listOf(
            CareLogPoint(1, CareType.WATER, daysAgo(0), false),
            CareLogPoint(1, CareType.WATER, daysAgo(1), false),
            CareLogPoint(2, CareType.WATER, daysAgo(1), false),
            CareLogPoint(1, CareType.WATER, daysAgo(9), false), // ngoài 7 ngày
            CareLogPoint(1, CareType.FERTILIZE, daysAgo(2), false),
            CareLogPoint(1, CareType.NOTE, daysAgo(3), true)
        )
        val week = ProgressStats.activity(sample, logs, StatsRange.WEEK, zone)
        assertEquals(3, week.counts[CareType.WATER])
        assertEquals(1, week.counts[CareType.FERTILIZE])
        assertEquals(5, week.total)
        assertEquals(1, week.photos)
        assertEquals(listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7"), week.waterBars.map { it.label })
        assertEquals(listOf(0, 0, 0, 0, 0, 2, 1), week.waterBars.map { it.value })

        // 30 ngày: 22/05 (thứ sáu) tới 20/06, theo tuần từ thứ hai
        val month = ProgressStats.activity(sample, logs, StatsRange.MONTH, zone)
        assertEquals(listOf("22/05", "25/05", "01/06", "08/06", "15/06"), month.waterBars.map { it.label })
        assertEquals(listOf(0, 0, 0, 1, 3), month.waterBars.map { it.value })
    }

    @Test
    fun `scan stats count only decided outcomes in the ratio`() {
        val points = listOf(
            ScanPoint(daysAgo(1), "Solanum lycopersicum", ScanOutcome.SICK, "Mốc sương"),
            ScanPoint(daysAgo(2), "Solanum lycopersicum", ScanOutcome.SICK, "Mốc sương"),
            ScanPoint(daysAgo(3), "Capsicum annuum", ScanOutcome.SICK, "Đốm lá"),
            ScanPoint(daysAgo(4), "Capsicum annuum", ScanOutcome.HEALTHY),
            ScanPoint(daysAgo(5), null, ScanOutcome.UNDECIDED),
            ScanPoint(daysAgo(40), "Rosa", ScanOutcome.HEALTHY) // ngoài 30 ngày
        )
        val s = ProgressStats.scans(points, sample, StatsRange.MONTH, zone)
        assertEquals(5, s.scans)
        assertEquals(2, s.species)
        assertEquals(3, s.sick)
        assertEquals(1, s.healthy)
        assertEquals(1, s.undecided)
        assertEquals(25, s.healthyPercent)
        assertEquals("Mốc sương", s.topDisease)
        // "Tất cả" tính cả lần quét trước cây đầu tiên
        assertEquals(6, ProgressStats.scans(points, sample, StatsRange.ALL, zone).scans)
    }

    @Test
    fun `per plant progress lowest rate first`() {
        val good = plant(1, 3, 7)            // chưa tới hạn: 4/4
        val late = plant(2, 4, 1)            // trễ từ ngày -3: 1/4 (hôm nay chưa tính)
        val none = plant(3, 10, null)        // không có lịch
        val h = history(listOf(good, late, none))
        val logs = listOf(CareLogPoint(1, CareType.WATER, daysAgo(2), false))
        val rows = ProgressStats.plants(h, logs, StatsRange.WEEK, zone)
        assertEquals(listOf(2L, 1L, 3L), rows.map { it.plant.id })
        assertEquals(25, rows[0].percent)
        assertEquals(3, rows[0].lateDays)
        assertEquals(100, rows[1].percent)
        assertEquals(1, rows[1].waterings)
        assertEquals(3, rows[1].daysInGarden)
        assertNull(rows[2].percent)
    }
}
