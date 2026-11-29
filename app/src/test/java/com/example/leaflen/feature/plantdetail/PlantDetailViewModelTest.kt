package com.example.leaflen.feature.plantdetail

import androidx.lifecycle.SavedStateHandle
import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.data.local.seed.DiseaseSeed
import com.example.leaflen.data.local.seed.PlantSeed
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.SpeciesLookup
import android.net.Uri
import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.repository.FavoriteRepository
import com.example.leaflen.domain.repository.GardenRepository
import kotlinx.coroutines.flow.flowOf
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import com.example.leaflen.domain.repository.SpeciesMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PlantDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    // --- dữ liệu seed thật ---

    private val json = Json { ignoreUnknownKeys = true }
    private val seedPlants = json.decodeFromString<List<PlantSeed>>(File("src/main/assets/plants_seed.json").readText())
        .map { it.toEntity().toDomain() }
    private val diseases = json.decodeFromString<List<DiseaseSeed>>(File("src/main/assets/diseases.json").readText())
        .map { it.toEntity().toDomain() }

    private val aloe = seedPlants.first { it.scientificName == "Aloe vera" }
    private val adansonii = Plant(scientificName = "Monstera adansonii", genus = "Monstera", family = "Araceae")

    // --- fakes ---

    private class FakePlants(val known: List<Plant>) : PlantRepository {
        override fun observeCachedPlants(): Flow<List<Plant>> = emptyFlow()
        override suspend fun getPlant(scientificName: String) = known.firstOrNull { it.scientificName == scientificName }
        override suspend fun cachePlant(plant: Plant) = Unit
        override suspend fun identifySpecies(image: File): ApiResult<List<SpeciesMatch>> = error("không dùng")
    }

    /** Cascade rút gọn: trùng tên seed → bậc 2; cùng chi → bậc 4 (chi một cây thì mượn care); còn lại bậc 6. */
    private inner class FakeMatcher : SpeciesMatcher {
        override suspend fun lookup(plant: Plant): SpeciesLookup {
            seedPlants.firstOrNull { it.scientificName == plant.scientificName }?.let {
                return SpeciesLookup(MatchTier.NAME, plant, seedPlant = it, careBasis = it)
            }
            val sameGenus = seedPlants.filter { it.genus == plant.genus }
            if (sameGenus.isNotEmpty()) {
                return SpeciesLookup(MatchTier.GENUS, plant, careBasis = sameGenus.singleOrNull(), relatives = sameGenus, taxon = plant.genus)
            }
            return SpeciesLookup(MatchTier.NONE, plant)
        }
        override suspend fun modelPlants() = seedPlants.filter { it.modelPrefix != null }
        override suspend fun diseases(): Map<String, DiseaseInfo> = this@PlantDetailViewModelTest.diseases.associateBy { it.label }
        override suspend fun diseasesOf(modelPrefix: String) =
            this@PlantDetailViewModelTest.diseases.filter { it.label.startsWith(modelPrefix + "_") && !it.isHealthy }
    }

    private class FakeGarden : GardenRepository {
        val added = MutableStateFlow<List<Pair<String, String>>>(emptyList())
        override suspend fun addPlant(scientificName: String, nickname: String): Long {
            added.value = added.value + (scientificName to nickname); return added.value.size.toLong()
        }
        override fun observeCount(scientificName: String) = added.map { list -> list.count { it.first == scientificName } }
        override fun observeGarden() = flowOf(emptyList<GardenPlant>())
        override fun observePlant(id: Long) = flowOf<GardenPlant?>(null)
        override fun observeLog(id: Long) = flowOf(emptyList<CareEntry>())
        override suspend fun getPlant(id: Long): GardenPlant? = null
        override suspend fun water(id: Long, at: Long) = Unit
        override suspend fun addPhoto(id: Long, image: Uri, note: String?) = Unit
        override suspend fun update(id: Long, nickname: String, location: String?) = Unit
        override suspend fun setReminder(id: Long, enabled: Boolean, waterDays: Int?, minuteOfDay: Int) = Unit
        override suspend fun snooze(id: Long, until: Long) = Unit
        override suspend fun delete(id: Long) = Unit
    }

    private class FakeFavorites : FavoriteRepository {
        val names = MutableStateFlow<Set<String>>(emptySet())
        override fun observeFavoritePlants(): Flow<List<Plant>> = emptyFlow()
        override fun observeIsFavorite(scientificName: String) = names.map { scientificName in it }
        override suspend fun setFavorite(scientificName: String, favorite: Boolean) {
            names.value = if (favorite) names.value + scientificName else names.value - scientificName
        }
    }

    private fun viewModel(
        name: String,
        garden: GardenRepository = FakeGarden(),
        favorites: FavoriteRepository = FakeFavorites()
    ) = PlantDetailViewModel(
        SavedStateHandle(mapOf("scientificName" to name)),
        FakePlants(seedPlants + adansonii),
        FakeMatcher(),
        garden,
        favorites
    )

    private fun PlantDetailViewModel.ready() = uiState.value as PlantDetailUiState.Ready

    @Test
    fun `cây seed có bệnh theo tiền tố, không lẫn nhãn khoẻ`() = runTest(dispatcher) {
        val vm = viewModel("Aloe vera")
        advanceUntilIdle()

        val state = vm.ready()
        assertEquals(aloe, state.lookup.seedPlant)
        assertEquals(aloe, state.gardenTarget)
        assertTrue(state.diseases.isNotEmpty())
        assertTrue(state.diseases.all { it.label.startsWith("aloe_") && !it.isHealthy })
    }

    @Test
    fun `loài ngoài seed ở bậc chi giữ loài gốc làm đích thêm vườn và không có bệnh`() = runTest(dispatcher) {
        val vm = viewModel("Monstera adansonii")
        advanceUntilIdle()

        val state = vm.ready()
        assertEquals(MatchTier.GENUS, state.lookup.tier)
        assertNull(state.lookup.seedPlant)
        assertEquals("Monstera", state.lookup.taxon)
        assertEquals(adansonii, state.gardenTarget)
        assertTrue(state.diseases.isEmpty())
    }

    @Test
    fun `tên không có trong DB thì NotFound`() = runTest(dispatcher) {
        val vm = viewModel("Không có loài này")
        advanceUntilIdle()
        assertEquals(PlantDetailUiState.NotFound, vm.uiState.value)
    }

    @Test
    fun `thêm vào vườn hai lần ra hai chậu, đếm và báo snackbar`() = runTest(dispatcher) {
        val garden = FakeGarden()
        val vm = viewModel("Aloe vera", garden)
        advanceUntilIdle()

        vm.addToGarden()
        advanceUntilIdle()
        assertEquals(PlantDetailViewModel.ADDED_MESSAGE, vm.messages.first())
        vm.addToGarden()
        advanceUntilIdle()

        assertEquals(listOf("Aloe vera" to aloe.vietnameseName, "Aloe vera" to aloe.vietnameseName), garden.added.value)
        assertEquals(2, vm.ready().gardenCount)
    }

    // --- F4.2 ---

    @Test
    fun `bật rồi tắt yêu thích, nút và snackbar theo đúng trạng thái`() = runTest(dispatcher) {
        val favorites = FakeFavorites()
        val vm = viewModel("Aloe vera", favorites = favorites)
        advanceUntilIdle()
        assertEquals(false, vm.ready().isFavorite)

        vm.toggleFavorite()
        advanceUntilIdle()
        assertEquals(PlantDetailViewModel.FAVORITED_MESSAGE, vm.messages.first())
        assertEquals(setOf("Aloe vera"), favorites.names.value)
        assertTrue(vm.ready().isFavorite)

        vm.toggleFavorite()
        advanceUntilIdle()
        assertEquals(PlantDetailViewModel.UNFAVORITED_MESSAGE, vm.messages.first())
        assertTrue(favorites.names.value.isEmpty())
        assertEquals(false, vm.ready().isFavorite)
    }

    @Test
    fun `loài ngoài seed được lưu theo tên gốc`() = runTest(dispatcher) {
        val favorites = FakeFavorites()
        val vm = viewModel("Monstera adansonii", favorites = favorites)
        advanceUntilIdle()

        vm.toggleFavorite()
        advanceUntilIdle()
        assertEquals(setOf("Monstera adansonii"), favorites.names.value)
    }
}
