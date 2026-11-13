package com.example.leaflen.feature.result

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.data.local.seed.DiseaseSeed
import com.example.leaflen.data.local.seed.PlantSeed
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.domain.model.Confidence
import com.example.leaflen.domain.model.Diagnosis
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.DiseaseDetector
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import com.example.leaflen.domain.repository.SpeciesMatcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ResultViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    // --- dữ liệu seed thật ---

    private val json = Json { ignoreUnknownKeys = true }
    private val seedPlants = json.decodeFromString<List<PlantSeed>>(File("src/main/assets/plants_seed.json").readText())
        .map { it.toEntity().toDomain() }
    private val diseases = json.decodeFromString<List<DiseaseSeed>>(File("src/main/assets/diseases.json").readText())
        .associate { it.label to it.toEntity().toDomain() }

    private fun match(name: String, score: Float) = SpeciesMatch(Plant(scientificName = name), score)
    private fun labels(vararg p: Pair<String, Float>) = p.map { LabelScore(it.first, it.second) }

    // --- fakes ---

    private class FakeScans(var record: ScanRecord) : ScanRepository {
        val garden = mutableListOf<Pair<String?, String>>()
        override suspend fun createScan(image: Uri) = record.id
        override fun newImageFile() = File("/scans/new.jpg")
        override suspend fun createScan(image: File) = record.id
        override suspend fun get(scanId: Long) = record
        override suspend fun saveSpecies(scanId: Long, matches: List<SpeciesMatch>) {
            record = record.copy(species = matches, speciesError = null, selectedSpecies = 0, confirmation = null)
        }
        override suspend fun saveSpeciesError(scanId: Long, error: ErrorType) {
            record = record.copy(species = null, speciesError = error, confirmation = null)
        }
        override suspend fun saveDisease(scanId: Long, top: List<LabelScore>) { record = record.copy(disease = top) }
        override suspend fun selectSpecies(scanId: Long, index: Int) {
            record = record.copy(selectedSpecies = index, confirmation = null)
        }
        override suspend fun setConfirmation(scanId: Long, confirmed: Boolean) { record = record.copy(confirmation = confirmed) }
        override suspend fun addToGarden(scanId: Long, scientificName: String?, nickname: String): Long {
            garden += scientificName to nickname; return garden.size.toLong()
        }
        override suspend fun isInGarden(scanId: Long) = garden.isNotEmpty()
        override fun observeAll(): Flow<List<ScanRecord>> = emptyFlow()
        override fun observeScanIdsInGarden(): Flow<Set<Long>> = emptyFlow()
        override suspend fun delete(scanId: Long) = Unit
    }

    private class FakePlants(val respond: suspend () -> ApiResult<List<SpeciesMatch>>) : PlantRepository {
        var calls = 0
        override fun observeCachedPlants(): Flow<List<Plant>> = emptyFlow()
        override suspend fun getPlant(scientificName: String): Plant? = null
        override suspend fun cachePlant(plant: Plant) = Unit
        override suspend fun identifySpecies(image: File): ApiResult<List<SpeciesMatch>> { calls++; return respond() }
    }

    private class FakeDetector(val result: List<LabelScore>) : DiseaseDetector {
        var calls = 0
        override suspend fun classify(image: File, topK: Int): List<LabelScore> { calls++; return result }
    }

    /** Cascade rút gọn: trùng tên cây seed → bậc 1, còn lại bậc 6. */
    private inner class FakeMatcher : SpeciesMatcher {
        override suspend fun lookup(plant: Plant): SpeciesLookup {
            val seed = seedPlants.firstOrNull { it.scientificName == plant.scientificName }
                ?: return SpeciesLookup(MatchTier.NONE, plant)
            return SpeciesLookup(MatchTier.GBIF_ID, plant, seedPlant = seed, careBasis = seed)
        }
        override suspend fun modelPlants() = seedPlants.filter { it.modelPrefix != null }
        override suspend fun diseases(): Map<String, DiseaseInfo> = this@ResultViewModelTest.diseases
        override suspend fun diseasesOf(modelPrefix: String) =
            this@ResultViewModelTest.diseases.values.filter { it.label.startsWith(modelPrefix + "_") && !it.isHealthy }
    }

    private fun newScan(species: List<SpeciesMatch>? = null, disease: List<LabelScore>? = null) =
        ScanRecord(id = 7, imagePath = "/scans/a.jpg", scannedAt = 0, species = species, disease = disease)

    private fun viewModel(scans: ScanRepository, plants: PlantRepository, detector: DiseaseDetector) =
        ResultViewModel(SavedStateHandle(mapOf("scanId" to 7L)), scans, plants, detector, FakeMatcher())

    private val aloeRust = labels("aloe_rust" to 0.91f, "aloe_leafspot" to 0.03f)

    // --- tests ---

    @Test
    fun `disease result is held until species arrives`() = runTest(dispatcher) {
        val species = CompletableDeferred<ApiResult<List<SpeciesMatch>>>()
        val scans = FakeScans(newScan())
        val vm = viewModel(scans, FakePlants { species.await() }, FakeDetector(aloeRust))

        // runCurrent, không advanceUntilIdle: không tua đồng hồ qua mốc timeout 20s
        runCurrent()
        // Mô hình bệnh đã xong và đã lưu, nhưng màn hình vẫn là 05a
        assertEquals(aloeRust, scans.record.disease)
        assertTrue(vm.uiState.value is ResultUiState.Loading)

        species.complete(ApiResult.Success(listOf(match("Aloe vera", 0.9f))))
        advanceUntilIdle()
        val ready = vm.uiState.value as ResultUiState.Ready
        assertEquals(Diagnosis.Disease(diseases.getValue("aloe_rust"), Confidence.HIGH), ready.diagnosis)
    }

    @Test
    fun `species timeout after 20 seconds goes to 05c`() = runTest(dispatcher) {
        val vm = viewModel(FakeScans(newScan()), FakePlants { awaitCancellation() }, FakeDetector(aloeRust))

        advanceTimeBy(ResultViewModel.SPECIES_TIMEOUT_MS - 1)
        runCurrent()
        assertTrue(vm.uiState.value is ResultUiState.Loading)

        advanceTimeBy(2)
        advanceUntilIdle()
        val ready = vm.uiState.value as ResultUiState.Ready
        assertEquals(SpeciesSection.Failed(ErrorType.TIMEOUT), ready.species)
        assertTrue(ready.diagnosis is Diagnosis.Unverified)
    }

    @Test
    fun `quota and not found cannot be retried`() = runTest(dispatcher) {
        val vm = viewModel(FakeScans(newScan()), FakePlants { ApiResult.Error(ErrorType.QUOTA_EXCEEDED) }, FakeDetector(aloeRust))
        advanceUntilIdle()
        assertFalse(((vm.uiState.value as ResultUiState.Ready).species as SpeciesSection.Failed).canRetry)
        assertFalse(SpeciesSection.Failed(ErrorType.NOT_FOUND).canRetry)
        assertTrue(SpeciesSection.Failed(ErrorType.NO_NETWORK).canRetry)
    }

    @Test
    fun `offline blueberry asks for confirmation and never says healthy`() = runTest(dispatcher) {
        val scans = FakeScans(newScan())
        val vm = viewModel(scans, FakePlants { ApiResult.Error(ErrorType.NO_NETWORK) },
            FakeDetector(labels("blueberry_healthy" to 0.95f, "raspberry_healthy" to 0.02f)))
        advanceUntilIdle()
        val unverified = (vm.uiState.value as ResultUiState.Ready).diagnosis as Diagnosis.Unverified
        assertEquals("blueberry", unverified.candidate.modelPrefix)

        vm.confirm(true); advanceUntilIdle()
        assertTrue((vm.uiState.value as ResultUiState.Ready).diagnosis is Diagnosis.ScopeHealthyOnly)

        vm.confirm(false); advanceUntilIdle()
        assertEquals(Diagnosis.Unsupported, (vm.uiState.value as ResultUiState.Ready).diagnosis)
    }

    @Test
    fun `low species score asks for confirmation`() = runTest(dispatcher) {
        val vm = viewModel(FakeScans(newScan()), FakePlants { ApiResult.Success(listOf(match("Aloe vera", 0.15f))) }, FakeDetector(aloeRust))
        advanceUntilIdle()
        assertTrue((vm.uiState.value as ResultUiState.Ready).diagnosis is Diagnosis.Unverified)
    }

    @Test
    fun `choosing another species recomputes the gate`() = runTest(dispatcher) {
        val matches = listOf(match("Bellis perennis", 0.6f), match("Aloe vera", 0.05f))
        val vm = viewModel(FakeScans(newScan()), FakePlants { ApiResult.Success(matches) }, FakeDetector(aloeRust))
        advanceUntilIdle()
        assertEquals(Diagnosis.Unsupported, (vm.uiState.value as ResultUiState.Ready).diagnosis)

        // Điểm 0.05 nhưng người dùng tự chọn: coi như đã xác nhận
        vm.selectSpecies(1); advanceUntilIdle()
        val ready = vm.uiState.value as ResultUiState.Ready
        assertEquals(1, (ready.species as SpeciesSection.Found).selected)
        assertTrue(ready.diagnosis is Diagnosis.Disease)
    }

    @Test
    fun `reopening a stored scan calls neither API nor model`() = runTest(dispatcher) {
        val plants = FakePlants { error("không được gọi") }
        val detector = FakeDetector(aloeRust)
        val vm = viewModel(FakeScans(newScan(listOf(match("Aloe vera", 0.9f)), aloeRust)), plants, detector)
        advanceUntilIdle()
        assertEquals(0, plants.calls)
        assertEquals(0, detector.calls)
        assertTrue((vm.uiState.value as ResultUiState.Ready).diagnosis is Diagnosis.Disease)
    }

    @Test
    fun `retry calls the API again and clears the error`() = runTest(dispatcher) {
        var online = false
        val plants = FakePlants {
            if (online) ApiResult.Success(listOf(match("Aloe vera", 0.9f))) else ApiResult.Error(ErrorType.NO_NETWORK)
        }
        val vm = viewModel(FakeScans(newScan()), plants, FakeDetector(aloeRust))
        advanceUntilIdle()
        assertTrue((vm.uiState.value as ResultUiState.Ready).species is SpeciesSection.Failed)

        online = true
        vm.retry(); advanceUntilIdle()
        assertEquals(2, plants.calls)
        assertTrue((vm.uiState.value as ResultUiState.Ready).species is SpeciesSection.Found)
    }

    @Test
    fun `opening with retry from History calls the API once even though an error is stored`() = runTest(dispatcher) {
        val plants = FakePlants { ApiResult.Success(listOf(match("Aloe vera", 0.9f))) }
        val stored = newScan(disease = aloeRust).copy(speciesError = ErrorType.NO_NETWORK)
        val handle = SavedStateHandle(mapOf("scanId" to 7L, ResultViewModel.RETRY_KEY to true))
        val vm = ResultViewModel(handle, FakeScans(stored), plants, FakeDetector(aloeRust), FakeMatcher())
        advanceUntilIdle()
        assertEquals(1, plants.calls)
        assertTrue((vm.uiState.value as ResultUiState.Ready).species is SpeciesSection.Found)
        // Cờ đã hạ: khôi phục ViewModel từ cùng handle không tra lại lần nữa
        assertEquals(false, handle.get<Boolean>(ResultViewModel.RETRY_KEY))
    }

    @Test
    fun `add to garden uses seed name, or saves pending when species failed`() = runTest(dispatcher) {
        val found = FakeScans(newScan(listOf(match("Aloe vera", 0.9f)), aloeRust))
        val vm = viewModel(found, FakePlants { error("không gọi") }, FakeDetector(aloeRust))
        advanceUntilIdle()
        vm.addToGarden(); advanceUntilIdle()
        vm.addToGarden(); advanceUntilIdle()   // bấm lần hai không thêm trùng
        assertEquals(listOf("Aloe vera" to "Nha đam (lô hội)"), found.garden)
        assertTrue((vm.uiState.value as ResultUiState.Ready).inGarden)

        val failed = FakeScans(newScan())
        val vm2 = viewModel(failed, FakePlants { ApiResult.Error(ErrorType.NO_NETWORK) }, FakeDetector(aloeRust))
        advanceUntilIdle()
        vm2.addToGarden(); advanceUntilIdle()
        assertNull(failed.garden.single().first)
        assertEquals(ResultViewModel.UNKNOWN_NICKNAME, failed.garden.single().second)
    }
}
