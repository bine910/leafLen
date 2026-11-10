package com.example.leaflen.feature.history

import android.net.Uri
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.domain.diagnosis.ScanDiagnoser
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import com.example.leaflen.domain.repository.SpeciesMatcher
import com.example.leaflen.feature.history.HistoryViewModel.Companion.searchKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val now = Instant.parse("2026-11-10T05:00:00Z")   // 12:00 giờ Việt Nam
    private val today = LocalDate.of(2026, 11, 10)
    private val clock = Clock.fixed(now, zone)
    private val hour = 60 * 60 * 1000L

    private val tomato = Plant(
        scientificName = "Solanum lycopersicum", vietnameseName = "Cà chua",
        inputName = "tomato", modelPrefix = "tomato", coverage = Coverage.FULL
    )
    private val blight = DiseaseInfo("tomato_early_blight", "Cà chua", "Bệnh đốm vòng", false, "fungus", null, "medium", "", "", "")
    private val healthy = DiseaseInfo("tomato_healthy", "Cà chua", "Khoẻ mạnh", true, "none", null, "none", "", "", "")

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun scan(
        id: Long,
        hoursAgo: Long,
        sick: Boolean = false,
        error: ErrorType? = null
    ) = ScanRecord(
        id = id,
        imagePath = "/scans/$id.jpg",
        scannedAt = now.toEpochMilli() - hoursAgo * hour,
        species = if (error == null) listOf(SpeciesMatch(Plant(scientificName = "Solanum lycopersicum"), 0.93f)) else null,
        speciesError = error,
        disease = listOf(
            LabelScore(if (sick) "tomato_early_blight" else "tomato_healthy", 0.95f),
            LabelScore("tomato_leaf_mold", 0.02f)
        )
    )

    private fun TestScope.start(vararg scans: ScanRecord, inGarden: Set<Long> = emptySet()): Pair<HistoryViewModel, FakeScans> {
        val repo = FakeScans(scans.toList(), inGarden)
        val vm = HistoryViewModel(repo, ScanDiagnoser(repo, FakeMatcher()), clock)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        return vm to repo
    }

    private val HistoryViewModel.ready get() = uiState.value as HistoryUiState.Ready
    private val HistoryUiState.Ready.ids get() = sections.flatMap { s -> s.items.map { it.id } }

    @Test
    fun noScansShowsEmptyState() = runTest(dispatcher) {
        val (vm, _) = start()
        assertEquals(HistoryUiState.Empty, vm.uiState.value)
    }

    @Test
    fun groupsByLocalDayNewestFirst() = runTest(dispatcher) {
        // 12:00 hôm nay; 13 giờ trước = 23:00 hôm qua; 40 giờ trước = 20:00 ngày 8
        val (vm, _) = start(scan(1, hoursAgo = 40), scan(2, hoursAgo = 1), scan(3, hoursAgo = 13), scan(4, hoursAgo = 3))
        val state = vm.ready
        assertEquals(listOf(today, today.minusDays(1), today.minusDays(2)), state.sections.map { it.day })
        assertEquals(listOf(2L, 4L, 3L, 1L), state.ids)
        assertEquals(4, state.total)
        assertEquals(today, state.today)
    }

    @Test
    fun rowShowsVietnameseNameScoreAndConcludedDiseaseOnly() = runTest(dispatcher) {
        val (vm, _) = start(scan(1, 1, sick = true), scan(2, 2), inGarden = setOf(2))
        val (sick, fine) = vm.ready.sections.single().items
        assertEquals("Cà chua", sick.title)
        assertEquals(0.93f, sick.score)
        assertEquals("Bệnh đốm vòng", sick.diseaseName)
        assertFalse(sick.inGarden)
        assertNull(fine.diseaseName)
        assertTrue(fine.inGarden)
    }

    @Test
    fun failedSpeciesHasNoTitleAndRetryDependsOnError() = runTest(dispatcher) {
        val (vm, _) = start(
            scan(1, 1, error = ErrorType.NO_NETWORK),
            scan(2, 2, error = ErrorType.QUOTA_EXCEEDED),
            scan(3, 3, error = ErrorType.NOT_FOUND)
        )
        val items = vm.ready.sections.single().items
        assertTrue(items.all { it.title == null && it.score == null && it.diseaseName == null })
        assertEquals(listOf(true, true, false), items.map { it.canRetry })
    }

    @Test
    fun filtersByGardenAndDisease() = runTest(dispatcher) {
        val (vm, _) = start(scan(1, 1, sick = true), scan(2, 2), scan(3, 3), inGarden = setOf(3))
        vm.setFilter(HistoryFilter.IN_GARDEN); runCurrent()
        assertEquals(listOf(3L), vm.ready.ids)
        vm.setFilter(HistoryFilter.SICK); runCurrent()
        assertEquals(listOf(1L), vm.ready.ids)
        // Lọc ra rỗng vẫn là Ready (câu "không có lần quét phù hợp"), không phải màn trống
        vm.setFilter(HistoryFilter.IN_GARDEN); vm.setQuery("xyz"); runCurrent()
        assertTrue(vm.ready.sections.isEmpty())
        assertEquals(3, vm.ready.total)
    }

    @Test
    fun searchIgnoresDiacriticsAndCase() = runTest(dispatcher) {
        val (vm, _) = start(scan(1, 1), scan(2, 2, error = ErrorType.NO_NETWORK))
        vm.setQuery("CA CHUA"); runCurrent()
        assertEquals(listOf(1L), vm.ready.ids)
        vm.setQuery("solanum"); runCurrent()
        assertEquals(listOf(1L), vm.ready.ids)
        assertEquals("luoi ho dong tien", "Lưỡi hổ Đồng tiền".searchKey())
    }

    @Test
    fun deleteHidesRowAndCommitsAfterUndoWindow() = runTest(dispatcher) {
        val (vm, repo) = start(scan(1, 1), scan(2, 2))
        vm.delete(1); runCurrent()
        assertEquals(listOf(2L), vm.ready.ids)
        assertEquals(1, vm.ready.total)
        assertTrue(repo.deleted.isEmpty())

        advanceTimeBy(HistoryViewModel.UNDO_WINDOW_MS + 1); runCurrent()
        assertEquals(listOf(1L), repo.deleted)
        assertEquals(listOf(2L), vm.ready.ids)
    }

    @Test
    fun commitDeletesImmediatelyAndIgnoresUnknownIds() = runTest(dispatcher) {
        val (vm, repo) = start(scan(1, 1), scan(2, 2))
        vm.commitDelete(2); runCurrent()   // chưa vuốt xoá thì không được xoá
        assertTrue(repo.deleted.isEmpty())

        vm.delete(1); vm.commitDelete(1); runCurrent()
        assertEquals(listOf(1L), repo.deleted)
        advanceUntilIdle()                 // hẹn giờ dự phòng đã huỷ, không xoá lần hai
        assertEquals(listOf(1L), repo.deleted)
    }

    @Test
    fun undoRestoresRowAndNeverDeletes() = runTest(dispatcher) {
        val (vm, repo) = start(scan(1, 1))
        vm.delete(1); runCurrent()
        assertEquals(HistoryUiState.Empty, vm.uiState.value)
        vm.undoDelete(1)
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.ready.ids)
        assertTrue(repo.deleted.isEmpty())
    }

    private class FakeScans(initial: List<ScanRecord>, inGarden: Set<Long>) : ScanRepository {
        val flow = MutableStateFlow(initial)
        val garden = MutableStateFlow(inGarden)
        val deleted = mutableListOf<Long>()
        override fun observeAll() = flow.map { all -> all.sortedByDescending { it.scannedAt } }
        override fun observeScanIdsInGarden() = garden
        override suspend fun delete(scanId: Long) {
            deleted += scanId
            flow.value = flow.value.filterNot { it.id == scanId }
        }
        override suspend fun get(scanId: Long) = flow.value.firstOrNull { it.id == scanId }
        override suspend fun createScan(image: Uri): Long = error("không dùng")
        override fun newImageFile(): File = error("không dùng")
        override suspend fun createScan(image: File): Long = error("không dùng")
        override suspend fun saveSpecies(scanId: Long, matches: List<SpeciesMatch>) = Unit
        override suspend fun saveSpeciesError(scanId: Long, error: ErrorType) = Unit
        override suspend fun saveDisease(scanId: Long, top: List<LabelScore>) = Unit
        override suspend fun selectSpecies(scanId: Long, index: Int) = Unit
        override suspend fun setConfirmation(scanId: Long, confirmed: Boolean) = Unit
        override suspend fun addToGarden(scanId: Long, scientificName: String?, nickname: String) = 0L
        override suspend fun isInGarden(scanId: Long) = scanId in garden.value
    }

    private inner class FakeMatcher : SpeciesMatcher {
        override suspend fun lookup(plant: Plant) = SpeciesLookup(MatchTier.GBIF_ID, plant, seedPlant = tomato, careBasis = tomato)
        override suspend fun modelPlants() = listOf(tomato)
        override suspend fun diseases() = mapOf(blight.label to blight, healthy.label to healthy)
        override suspend fun diseasesOf(modelPrefix: String) = listOf(blight)
    }
}
