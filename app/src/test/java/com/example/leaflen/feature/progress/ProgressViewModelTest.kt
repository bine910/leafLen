package com.example.leaflen.feature.progress

import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.stats.OnTimeRate
import com.example.leaflen.domain.stats.PlantProgress
import com.example.leaflen.domain.stats.StatsRange
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.DayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class ProgressViewModelTest {
    private val zone = ZoneOffset.ofHours(7)
    private val today = LocalDate.of(2026, 12, 17) // thứ năm
    private fun at(d: LocalDate) = d.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

    private fun history(addedOn: LocalDate?) = CareHistory(
        listOfNotNull(addedOn?.let { GardenPlant(id = 1, nickname = "A", scientificName = null, addedAt = at(it)) }),
        emptyMap(), Region.SOUTH, at(today), zone
    )

    @Test
    fun `calendar starts on monday and marks today`() {
        val cal = ProgressViewModel.calendar(history(today.minusDays(20)), null)
        assertEquals(YearMonth.of(2026, 12), cal.month)
        // 1/12/2026 là thứ ba: một ô trống đầu tuần
        assertNull(cal.cells[0])
        assertEquals(LocalDate.of(2026, 12, 1), cal.cells[1]!!.date)
        val todayCell = cal.cells.filterNotNull().single { it.isToday }
        assertEquals(DayStatus.GOOD, todayCell.status)
        assertEquals(DayStatus.FUTURE, cal.cells.last()!!.status)
        assertTrue(cal.canPrevious) // cây có từ tháng 11
        assertFalse(cal.canNext)
    }

    @Test
    fun `calendar cannot go before the first plant or past 12 months`() {
        val young = ProgressViewModel.calendar(history(today.minusDays(3)), YearMonth.of(2026, 5))
        assertEquals(YearMonth.of(2026, 12), young.month)
        assertFalse(young.canPrevious)
        val old = ProgressViewModel.calendar(history(today.minusDays(900)), YearMonth.of(2024, 1))
        assertEquals(YearMonth.of(2026, 1), old.month)
        assertFalse(old.canPrevious)
        assertTrue(old.canNext)
    }

    @Test
    fun `rate note and delta texts`() {
        assertEquals("Trong 5 ngày đã có cây", rateNote(OnTimeRate(4, 5, null), StatsRange.MONTH))
        assertNull(rateNote(OnTimeRate(25, 30, null), StatsRange.MONTH))
        assertEquals("Từ khi có cây đầu tiên", rateNote(OnTimeRate(25, 30, null), StatsRange.ALL))
        assertEquals("↑ 12% so với 30 ngày trước", deltaText(12, StatsRange.MONTH))
        assertEquals("↓ 5% so với 7 ngày trước", deltaText(-5, StatsRange.WEEK))
        assertEquals("Bằng 7 ngày trước", deltaText(0, StatsRange.WEEK))
    }

    @Test
    fun `plant line`() {
        val plant = GardenPlant(id = 1, nickname = "A", scientificName = null, addedAt = 0, lastWateredAt = at(LocalDate.of(2026, 12, 15)))
        assertEquals(
            "3 lần tưới · tưới gần nhất 15/12 · 18 ngày trong vườn",
            plantLine(PlantProgress(plant, 10, 12, 2, 3, 18), zone)
        )
        assertEquals(
            "Chưa có lịch tưới · 0 lần tưới · chưa tưới lần nào · mới thêm hôm nay",
            plantLine(PlantProgress(plant.copy(lastWateredAt = null), null, null, 0, 0, 0), zone)
        )
    }
}
