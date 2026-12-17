package com.example.leaflen.feature.home

import android.net.Uri
import com.example.leaflen.domain.model.AchievementStats
import com.example.leaflen.domain.model.Badge
import com.example.leaflen.domain.model.BadgeStatus
import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.repository.AchievementRepository
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.NotificationEntry
import com.example.leaflen.domain.repository.NotificationRepository
import com.example.leaflen.domain.repository.SettingsRepository
import com.example.leaflen.domain.stats.CareLogPoint
import com.example.leaflen.domain.stats.ScanPoint
import com.example.leaflen.domain.streak.CareHistory
import com.example.leaflen.domain.streak.StreakState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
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
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val now = Instant.parse("2026-11-10T02:00:00Z")   // 09:00 thứ ba giờ Việt Nam
    private val day = 24 * 60 * 60 * 1000L
    private val clock = Clock.fixed(now, zone)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    /** Số ngày tự đặt để không dính hệ số mùa. */
    private fun plant(id: Long, name: String, addedDaysAgo: Int, interval: Int?) = GardenPlant(
        id = id, nickname = name, scientificName = "x", customWaterDays = interval,
        addedAt = now.toEpochMilli() - addedDaysAgo * day
    )

    private fun viewModel(garden: FakeGarden, unread: Int = 0) = HomeViewModel(garden, FakeSettings(), FakeNotifications(unread), FakeAchievements(), clock)

    @Test
    fun dueListHasOnlyDueOrOverduePlantsMostOverdueFirst() = runTest {
        val vm = viewModel(
            FakeGarden(
                listOf(
                    plant(1, "Hôm nay", addedDaysAgo = 3, interval = 3),
                    plant(2, "Còn 4 ngày", addedDaysAgo = 1, interval = 5),
                    plant(3, "Trễ 2 ngày", addedDaysAgo = 7, interval = 5),
                    plant(4, "Chưa có lịch", addedDaysAgo = 9, interval = null)
                )
            )
        )
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value as HomeUiState.Ready
        assertEquals(listOf(3L to -2, 1L to 0), state.due.map { it.plant.id to it.dueInDays })
        assertEquals(4, state.gardenCount)
        assertEquals(LocalDateTime.of(2026, 11, 10, 9, 0), state.now)
    }

    @Test
    fun gardenRowShowsThreeNewestPlants() = runTest {
        val vm = viewModel(FakeGarden((1L..5L).map { plant(it, "Cây $it", addedDaysAgo = it.toInt(), interval = null) }))
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val state = vm.uiState.value as HomeUiState.Ready
        assertEquals(listOf(1L, 2L, 3L), state.garden.map { it.id })
        assertEquals(5, state.gardenCount)
        assertTrue(state.due.isEmpty())
    }

    @Test
    fun unreadCountReachesTheBell() = runTest {
        val vm = viewModel(FakeGarden(emptyList()), unread = 3)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(3, (vm.uiState.value as HomeUiState.Ready).unread)
    }

    @Test
    fun waterCallsRepositoryWithClockTime() = runTest {
        val garden = FakeGarden(listOf(plant(1, "Trầu bà", addedDaysAgo = 6, interval = 5)))
        val vm = viewModel(garden)
        vm.water(1)
        advanceUntilIdle()
        assertEquals(listOf(1L to now.toEpochMilli()), garden.watered)
    }

    @Test
    fun greetingFollowsTimeOfDay() {
        fun at(hour: Int) = greeting(LocalDateTime.of(2026, 11, 10, hour, 0))
        assertEquals("Chào buổi sáng", at(6))
        assertEquals("Chào buổi trưa", at(12))
        assertEquals("Chào buổi chiều", at(15))
        assertEquals("Chào buổi tối", at(21))
        assertEquals("Chào buổi tối", at(2))
    }

    @Test
    fun dateLineAndDueTextAreVietnamese() {
        assertEquals("Thứ ba, 10 tháng 11", dateLine(LocalDateTime.of(2026, 11, 10, 9, 0)))
        assertEquals("Chủ nhật, 1 tháng 11", dateLine(LocalDateTime.of(2026, 11, 1, 9, 0)))
        assertEquals("Quá hạn tưới 1 ngày", dueText(-1))
        assertEquals("Tưới hôm nay", dueText(0))
    }

    @Test
    fun streakCardTexts() {
        fun streak(current: Int, pending: List<GardenPlant> = emptyList(), longest: Int = current) =
            StreakState(current, longest, pending, hasGarden = true)
        val a = plant(1, "Trầu bà", 3, 1)
        val b = plant(2, "Lưỡi hổ", 3, 1)

        assertEquals(StreakCard("Chưa có chuỗi chăm cây", "Thêm cây vào vườn để bắt đầu chuỗi"), streakCard(StreakState.EMPTY, emptySet()))
        assertEquals(StreakCard("Chuỗi 6 ngày chăm cây", "Thêm 1 ngày nữa để mở huy hiệu mới"), streakCard(streak(6), setOf(Badge.STREAK_3)))
        assertEquals("Thêm 2 ngày nữa để mở huy hiệu mới", streakCard(streak(1), emptySet()).subtitle)
        assertEquals("Tưới Trầu bà hôm nay để giữ chuỗi", streakCard(streak(4, listOf(a)), emptySet()).subtitle)
        assertEquals("Tưới Trầu bà và 1 cây khác hôm nay để giữ chuỗi", streakCard(streak(4, listOf(a, b)), emptySet()).subtitle)
        assertEquals("Bắt đầu chuỗi chăm cây", streakCard(streak(0, listOf(a)), emptySet()).title)
        assertEquals("Tưới Trầu bà hôm nay để bắt đầu chuỗi", streakCard(streak(0, listOf(a)), emptySet()).subtitle)
        assertEquals(
            "Hôm nay đã chăm đủ · kỷ lục 40 ngày",
            streakCard(streak(32, longest = 40), setOf(Badge.STREAK_3, Badge.STREAK_7, Badge.STREAK_30)).subtitle
        )
    }

    private class FakeAchievements : AchievementRepository {
        override fun observeStreak(): Flow<StreakState> = flowOf(StreakState.EMPTY)
        override fun observeHistory(): Flow<CareHistory> = flowOf()
        override fun observeCareLogs(): Flow<List<CareLogPoint>> = flowOf(emptyList())
        override fun observeScanPoints(): Flow<List<ScanPoint>> = flowOf(emptyList())
        override fun observeStats(): Flow<AchievementStats> = flowOf(AchievementStats())
        override fun observeBadges(): Flow<List<BadgeStatus>> = flowOf(emptyList())
        override fun observeUnlocked(): Flow<Set<Badge>> = flowOf(emptySet())
        override fun observeUnseen(): Flow<List<Badge>> = flowOf(emptyList())
        override suspend fun unlock(badges: List<Badge>) = Unit
        override suspend fun markSeen(badges: List<Badge>) = Unit
    }

    private class FakeNotifications(unread: Int) : NotificationRepository {
        private val count = MutableStateFlow(unread)
        override fun observeAll(): Flow<List<NotificationEntry>> = flowOf(emptyList())
        override fun observeUnreadCount(): Flow<Int> = count
        override suspend fun record(plantId: Long, title: String, text: String, at: Long) = Unit
        override suspend fun markAllRead(at: Long) { count.value = 0 }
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
        override suspend fun water(id: Long, at: Long) { watered += id to at }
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
