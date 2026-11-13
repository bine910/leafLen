package com.example.leaflen.feature.notifications

import android.net.Uri
import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.NotificationEntry
import com.example.leaflen.domain.repository.NotificationRepository
import com.example.leaflen.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val now = Instant.parse("2026-11-10T05:00:00Z")   // 12:00 giờ Việt Nam
    private val clock = Clock.fixed(now, zone)
    private val hour = 60 * 60 * 1000L
    private val day = 24 * hour
    private val nowMs = now.toEpochMilli()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    /** Chu kỳ 3 ngày tự đặt; [lastWateredAt] null = tính từ ngày thêm (5 ngày trước, nên đang trễ). */
    private fun plant(id: Long, lastWateredAt: Long? = null, snoozedUntil: Long? = null) = GardenPlant(
        id = id, nickname = "Cây $id", scientificName = "x", customWaterDays = 3,
        addedAt = nowMs - 5 * day, lastWateredAt = lastWateredAt, snoozedUntil = snoozedUntil
    )

    private fun entry(id: Long, plantId: Long, hoursAgo: Long, read: Boolean = false) =
        NotificationEntry(id, plantId, "Đến lúc tưới Cây $plantId", "Đã trễ", nowMs - hoursAgo * hour, read)

    private fun TestScope.start(entries: List<NotificationEntry>, plants: List<GardenPlant>): Triple<NotificationsViewModel, FakeNotifications, FakeGarden> {
        val log = FakeNotifications(entries)
        val garden = FakeGarden(plants)
        val vm = NotificationsViewModel(log, garden, FakeSettings(), clock)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        return Triple(vm, log, garden)
    }

    private val NotificationsViewModel.items
        get() = (uiState.value as NotificationsUiState.Ready).sections.flatMap { it.items }

    @Test
    fun noEntriesIsEmpty() = runTest {
        val (vm, _, _) = start(emptyList(), emptyList())
        assertEquals(NotificationsUiState.Empty, vm.uiState.value)
    }

    @Test
    fun openingMarksAllReadButKeepsThemHighlighted() = runTest {
        val (vm, log, _) = start(listOf(entry(1, 1, 1), entry(2, 1, 30, read = true)), listOf(plant(1)))
        assertEquals(nowMs, log.markedReadAt)
        assertTrue(log.entries.value.all { it.read })
        assertEquals(listOf(true, false), vm.items.map { it.isNew })
    }

    @Test
    fun groupsByDayNewestFirst() = runTest {
        val (vm, _, _) = start(listOf(entry(1, 1, 1), entry(2, 1, 30)), listOf(plant(1)))
        val state = vm.uiState.value as NotificationsUiState.Ready
        assertEquals(listOf(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 9)), state.sections.map { it.day })
    }

    @Test
    fun statusIsDerivedFromPlant() = runTest {
        val (vm, _, _) = start(
            listOf(
                entry(1, 1, 2),   // cây 1 tưới 1 giờ trước, sau thông báo
                entry(2, 2, 2),   // cây 2 đang hoãn
                entry(3, 3, 2),   // cây 3 chưa tưới, vẫn trễ
                entry(4, 3, 26),  // thông báo cũ hơn của cây 3
                entry(5, 4, 2)    // cây 4 tưới trước thông báo, chưa tới hạn lại (đổi lịch)
            ),
            listOf(
                plant(1, lastWateredAt = nowMs - hour),
                plant(2, snoozedUntil = nowMs + day),
                plant(3),
                plant(4, lastWateredAt = nowMs - 3 * hour).copy(customWaterDays = 5)
            )
        )
        val status = vm.items.associate { it.id to it.status }
        assertEquals(NotificationStatus.Watered(nowMs - hour), status[1])
        assertEquals(NotificationStatus.Snoozed(nowMs + day), status[2])
        assertEquals(NotificationStatus.Pending(canWater = true), status[3])
        assertEquals(NotificationStatus.Pending(canWater = false), status[4])
        assertEquals(NotificationStatus.None, status[5])
    }

    @Test
    fun olderEntryOfWateredPlantHasNoTime() = runTest {
        val (vm, _, _) = start(listOf(entry(1, 1, 2), entry(2, 1, 26)), listOf(plant(1, lastWateredAt = nowMs - hour)))
        assertEquals(listOf(NotificationStatus.Watered(nowMs - hour), NotificationStatus.Watered(null)), vm.items.map { it.status })
    }

    @Test
    fun waterUpdatesPlantAndStatus() = runTest {
        val (vm, _, garden) = start(listOf(entry(1, 1, 2)), listOf(plant(1)))
        vm.water(1)
        advanceUntilIdle()
        assertEquals(listOf(1L to nowMs), garden.watered)
        assertEquals(NotificationStatus.Watered(nowMs), vm.items.single().status)
    }

    private class FakeNotifications(initial: List<NotificationEntry>) : NotificationRepository {
        val entries = MutableStateFlow(initial)
        var markedReadAt: Long? = null
        override fun observeAll(): Flow<List<NotificationEntry>> = entries
        override fun observeUnreadCount(): Flow<Int> = entries.map { all -> all.count { !it.read } }
        override suspend fun record(plantId: Long, title: String, text: String, at: Long) = Unit
        override suspend fun markAllRead(at: Long) {
            markedReadAt = at
            entries.value = entries.value.map { it.copy(read = true) }
        }
    }

    private class FakeSettings : SettingsRepository {
        override val region = MutableStateFlow(Region.SOUTH)
        override suspend fun setRegion(region: Region) { this.region.value = region }
        override fun isOnboardingDone() = true
        override suspend fun completeOnboarding() = Unit
    }

    private class FakeGarden(plants: List<GardenPlant>) : GardenRepository {
        val flow = MutableStateFlow(plants)
        val watered = mutableListOf<Pair<Long, Long>>()
        override fun observeGarden(): Flow<List<GardenPlant>> = flow
        override suspend fun water(id: Long, at: Long) {
            watered += id to at
            flow.value = flow.value.map { if (it.id == id) it.copy(lastWateredAt = at, snoozedUntil = null) else it }
        }
        override suspend fun addPlant(scientificName: String, nickname: String) = 0L
        override fun observeCount(scientificName: String) = flowOf(0)
        override fun observePlant(id: Long) = flowOf(flow.value.firstOrNull { it.id == id })
        override fun observeLog(id: Long) = flowOf(emptyList<CareEntry>())
        override suspend fun getPlant(id: Long): GardenPlant? = null
        override suspend fun addPhoto(id: Long, image: Uri, note: String?) = Unit
        override suspend fun update(id: Long, nickname: String, location: String?) = Unit
        override suspend fun setReminder(id: Long, enabled: Boolean, waterDays: Int?, minuteOfDay: Int) = Unit
        override suspend fun snooze(id: Long, until: Long) = Unit
        override suspend fun delete(id: Long) = Unit
    }
}
