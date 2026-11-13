package com.example.leaflen.feature.garden

import android.net.Uri
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.diagnosis.ScanDiagnoser
import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.PlantHealth
import com.example.leaflen.domain.model.Region
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SettingsRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import com.example.leaflen.domain.repository.SpeciesMatcher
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class GardenViewModelTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val now = Instant.parse("2026-11-09T02:00:00Z")   // 09:00 giờ Việt Nam
    private val day = 24 * 60 * 60 * 1000L
    private val clock = Clock.fixed(now, zone)

    private val tomato = Plant(scientificName = "Solanum lycopersicum", inputName = "tomato", modelPrefix = "tomato", coverage = Coverage.FULL)
    private val blight = DiseaseInfo("tomato_early_blight", "Cà chua", "Bệnh đốm vòng", false, "fungus", null, "medium", "", "", "")
    private val healthy = DiseaseInfo("tomato_healthy", "Cà chua", "Khoẻ mạnh", true, "none", null, "none", "", "", "")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun plant(id: Long, name: String, addedDaysAgo: Int, interval: Int?, scanId: Long? = null) = GardenPlant(
        id = id, nickname = name, scientificName = "x", careWaterDays = interval,
        addedAt = now.toEpochMilli() - addedDaysAgo * day, sourceScanId = scanId
    )

    @Test
    fun emptyGardenShowsEmptyState() = runTest {
        val vm = viewModel(emptyList())
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(GardenUiState.Empty, vm.uiState.value)
    }

    @Test
    fun countsAndFiltersPlantsThatNeedWater() = runTest {
        val vm = viewModel(
            listOf(
                plant(1, "Bà Trầu", addedDaysAgo = 6, interval = 5),   // trễ 1 ngày
                plant(2, "Lưỡi hổ", addedDaysAgo = 1, interval = 5),   // còn 4 ngày
                plant(3, "Dương xỉ", addedDaysAgo = 3, interval = 3),  // hôm nay
                plant(4, "Cây lạ", addedDaysAgo = 0, interval = null)  // chưa có lịch
            )
        )
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val all = vm.uiState.value as GardenUiState.Ready
        assertEquals(4, all.total)
        assertEquals(2, all.needsWater)
        // Mặc định: trễ nhất trước, chưa có lịch cuối cùng
        assertEquals(listOf("Bà Trầu", "Dương xỉ", "Lưỡi hổ", "Cây lạ"), all.items.map { it.plant.nickname })

        vm.setFilter(GardenFilter.NEEDS_WATER)
        advanceUntilIdle()
        val due = vm.uiState.value as GardenUiState.Ready
        assertEquals(listOf("Bà Trầu", "Dương xỉ"), due.items.map { it.plant.nickname })
        assertEquals(4, due.total)
    }

    @Test
    fun sortsVietnameseNamesByCollation() = runTest {
        val vm = viewModel(listOf(plant(1, "Ớt", 0, 3), plant(2, "Ổi", 0, 3), plant(3, "Bạc hà", 0, 3)))
        backgroundScope.launch { vm.uiState.collect {} }
        vm.setSort(GardenSort.NAME)
        advanceUntilIdle()
        assertEquals(listOf("Bạc hà", "Ổi", "Ớt"), (vm.uiState.value as GardenUiState.Ready).items.map { it.plant.nickname })
    }

    @Test
    fun healthComesOnlyFromConfidentDiagnosis() = runTest {
        val scans = mapOf(
            // Đạt ngưỡng: kết luận có bệnh
            10L to scan(10, listOf("tomato_early_blight" to 0.9f, "tomato_healthy" to 0.05f)),
            // Lưỡng lự: không gắn nhãn gì
            11L to scan(11, listOf("tomato_early_blight" to 0.45f, "tomato_healthy" to 0.40f))
        )
        val vm = viewModel(listOf(plant(1, "Cà chua 1", 0, 2, scanId = 10), plant(2, "Cà chua 2", 0, 2, scanId = 11)), scans)
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        val ready = vm.uiState.value as GardenUiState.Ready
        val byName = ready.items.associateBy { it.plant.nickname }
        assertEquals(PlantHealth.Sick(blight), byName.getValue("Cà chua 1").health)
        assertNull(byName.getValue("Cà chua 2").health)
        assertEquals(1, ready.sick)

        vm.setFilter(GardenFilter.SICK)
        advanceUntilIdle()
        assertEquals(listOf("Cà chua 1"), (vm.uiState.value as GardenUiState.Ready).items.map { it.plant.nickname })
    }

    @Test
    fun waterTextWording() {
        assertEquals("Tưới trễ 2 ngày", waterText(-2))
        assertEquals("Tưới hôm nay", waterText(0))
        assertEquals("Tưới ngày mai", waterText(1))
        assertEquals("Tưới sau 4 ngày", waterText(4))
        assertNull(waterText(null))
        assertTrue(summaryText(6, 0).contains("không cây nào"))
    }

    // --- fakes ---

    private fun scan(id: Long, labels: List<Pair<String, Float>>) = ScanRecord(
        id = id, imagePath = "/scans/$id.jpg", scannedAt = 0,
        species = listOf(SpeciesMatch(tomato, 0.9f)),
        disease = labels.map { LabelScore(it.first, it.second) }
    )

    private fun viewModel(plants: List<GardenPlant>, scans: Map<Long, ScanRecord> = emptyMap()) =
        GardenViewModel(FakeGarden(plants), FakeSettings(Region.SOUTH), ScanDiagnoser(FakeScans(scans), FakeMatcher()), clock)

    private class FakeSettings(initial: Region) : SettingsRepository {
        override val region = MutableStateFlow(initial)
        override suspend fun setRegion(region: Region) { this.region.value = region }
        override fun isOnboardingDone() = true
        override suspend fun completeOnboarding() = Unit
    }

    private class FakeGarden(plants: List<GardenPlant>) : GardenRepository {
        val flow = MutableStateFlow(plants)
        override suspend fun addPlant(scientificName: String, nickname: String) = 0L
        override fun observeCount(scientificName: String) = flowOf(0)
        override fun observeGarden(): Flow<List<GardenPlant>> = flow
        override fun observePlant(id: Long) = flowOf(flow.value.firstOrNull { it.id == id })
        override fun observeLog(id: Long) = flowOf(emptyList<CareEntry>())
        override suspend fun getPlant(id: Long): GardenPlant? = null
        override suspend fun water(id: Long, at: Long) = Unit
        override suspend fun addPhoto(id: Long, image: Uri, note: String?) = Unit
        override suspend fun update(id: Long, nickname: String, location: String?) = Unit
        override suspend fun setReminder(id: Long, enabled: Boolean, waterDays: Int?, minuteOfDay: Int) = Unit
        override suspend fun snooze(id: Long, until: Long) = Unit
        override suspend fun delete(id: Long) = Unit
    }

    private class FakeScans(val scans: Map<Long, ScanRecord>) : ScanRepository {
        override suspend fun get(scanId: Long) = scans[scanId]
        override suspend fun createScan(image: Uri): Long = error("không dùng")
        override fun newImageFile(): File = error("không dùng")
        override suspend fun createScan(image: File): Long = error("không dùng")
        override suspend fun saveSpecies(scanId: Long, matches: List<SpeciesMatch>) = Unit
        override suspend fun saveSpeciesError(scanId: Long, error: ErrorType) = Unit
        override suspend fun saveDisease(scanId: Long, top: List<LabelScore>) = Unit
        override suspend fun selectSpecies(scanId: Long, index: Int) = Unit
        override suspend fun setConfirmation(scanId: Long, confirmed: Boolean) = Unit
        override suspend fun addToGarden(scanId: Long, scientificName: String?, nickname: String) = 0L
        override suspend fun isInGarden(scanId: Long) = true
        override fun observeAll() = flowOf(scans.values.toList())
        override fun observeScanIdsInGarden() = flowOf(scans.keys)
        override suspend fun delete(scanId: Long) = Unit
    }

    private inner class FakeMatcher : SpeciesMatcher {
        override suspend fun lookup(plant: Plant) = SpeciesLookup(MatchTier.NAME, plant, seedPlant = tomato)
        override suspend fun modelPlants() = listOf(tomato)
        override suspend fun diseases() = mapOf(blight.label to blight, healthy.label to healthy)
        override suspend fun diseasesOf(modelPrefix: String) = listOf(blight)
    }
}
