package com.example.leaflen.feature.catalog

import com.example.leaflen.data.local.seed.AliasSeed
import com.example.leaflen.data.local.seed.CareSeed
import com.example.leaflen.data.local.seed.PlantSeed
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.data.repository.CatalogRepositoryImpl
import com.example.leaflen.domain.model.CatalogEntry
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.CatalogRepository
import com.example.leaflen.domain.repository.FavoriteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    // --- 65 cây seed thật, nối bằng đúng hàm của repository ---

    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> asset(name: String): List<T> =
        json.decodeFromString(File("src/main/assets/$name").readText())

    private val seed: List<CatalogEntry> = CatalogRepositoryImpl.buildCatalog(
        asset<PlantSeed>("plants_seed.json").map { it.toEntity() },
        asset<CareSeed>("plant_care.json").map { it.toEntity() },
        asset<AliasSeed>("plant_aliases.json").map { it.toEntity() }
    )

    private class FakeCatalog(private val seed: List<CatalogEntry>, scanned: List<Plant>) : CatalogRepository {
        val scanned = MutableStateFlow(scanned)
        override suspend fun seedCatalog() = seed
        override fun observeScannedSpecies(): Flow<List<Plant>> = scanned
    }

    private class FakeFavorites(favorites: List<Plant>) : FavoriteRepository {
        val plants = MutableStateFlow(favorites)
        override fun observeFavoritePlants(): Flow<List<Plant>> = plants
        override fun observeIsFavorite(scientificName: String): Flow<Boolean> = plants.map { list -> list.any { it.scientificName == scientificName } }
        override suspend fun setFavorite(scientificName: String, favorite: Boolean) = Unit
    }

    private val daisy = Plant(scientificName = "Bellis perennis", commonNames = listOf("Daisy"))
    private fun seedPlant(title: String) = seed.single { it.plant.vietnameseName == title }.plant

    private fun TestScope.start(scanned: List<Plant> = emptyList(), favorites: List<Plant> = emptyList()): CatalogViewModel {
        val vm = CatalogViewModel(FakeCatalog(seed, scanned), FakeFavorites(favorites))
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()
        return vm
    }

    private val CatalogViewModel.ready get() = uiState.value as CatalogUiState.Ready
    private val CatalogViewModel.titles get() = ready.plants.map { it.title }

    @Test
    fun showsAll65SortedByVietnameseName() = runTest {
        val vm = start()
        assertEquals(65, vm.ready.seedCount)
        assertEquals(65, vm.ready.plants.size)
        // Collator vi-VN: "Ớt" sau "Nho", không rơi xuống cuối như so mã Unicode
        val titles = vm.titles
        assertTrue(titles.indexOf("Nho") < titles.indexOf("Ớt chuông"))
        assertTrue(titles.indexOf("Ớt chuông") < titles.indexOf("Xà lách"))
        assertTrue(titles.indexOf("Đào") < titles.indexOf("Hoa giấy"))
    }

    @Test
    fun filtersCountMatchPlantCare() = runTest {
        val vm = start()
        vm.setFilter(CatalogFilter.INDOOR); advanceUntilIdle()
        assertEquals(26, vm.ready.plants.size)
        assertTrue("Lưỡi hổ" in vm.titles)
        assertFalse("Cà chua" in vm.titles)
        vm.setFilter(CatalogFilter.EASY); advanceUntilIdle()
        assertEquals(38, vm.ready.plants.size)
        vm.setFilter(CatalogFilter.SAFE); advanceUntilIdle()
        assertEquals(30, vm.ready.plants.size)
        assertTrue(vm.ready.plants.none { it.toxic })
    }

    @Test
    fun toxicBadgeFollowsCare() = runTest {
        val vm = start()
        val toxic = vm.ready.plants.count { it.toxic }
        assertEquals(35, toxic)
    }

    @Test
    fun searchIgnoresDiacriticsAndFindsSynonyms() = runTest {
        val vm = start()
        vm.setQuery("luoi ho"); advanceUntilIdle()
        assertEquals(listOf("Lưỡi hổ"), vm.titles)
        // Tên cũ của lưỡi hổ là synonym GBIF; seed dùng tên mới Dracaena trifasciata
        // (Gõ mỗi "Sansevieria" ra thêm Phát tài: một synonym GBIF của Dracaena fragrans cũng mang chi này)
        vm.setQuery("Sansevieria trifasciata"); advanceUntilIdle()
        assertEquals(listOf("Lưỡi hổ"), vm.titles)
        vm.setQuery("zamioculcas"); advanceUntilIdle()
        assertEquals(listOf("Kim tiền"), vm.titles)
    }

    @Test
    fun scannedSpeciesOnlyUnderAllAndSearchable() = runTest {
        val vm = start(scanned = listOf(daisy))
        assertEquals(1, vm.ready.scannedCount)
        assertEquals(listOf("Daisy"), vm.ready.scanned.map { it.title })

        vm.setFilter(CatalogFilter.EASY); advanceUntilIdle()
        assertTrue(vm.ready.scanned.isEmpty())

        vm.setFilter(CatalogFilter.ALL); vm.setQuery("bellis"); advanceUntilIdle()
        assertTrue(vm.ready.plants.isEmpty())
        assertEquals(listOf("Daisy"), vm.ready.scanned.map { it.title })
        assertFalse(vm.ready.noSearchResult)
    }

    // --- F4.2 ---

    @Test
    fun favoritesChipShowsSeedAndScannedFavoritesOnly() = runTest {
        val vm = start(scanned = listOf(daisy), favorites = listOf(seedPlant("Lưỡi hổ"), seedPlant("Kim tiền"), daisy))
        vm.setFilter(CatalogFilter.FAVORITES); advanceUntilIdle()
        assertEquals(listOf("Kim tiền", "Lưỡi hổ"), vm.titles)
        assertEquals(listOf("Daisy"), vm.ready.scanned.map { it.title })

        vm.setQuery("kim"); advanceUntilIdle()
        assertEquals(listOf("Kim tiền"), vm.titles)
        assertTrue(vm.ready.scanned.isEmpty())
    }

    @Test
    fun favoritesChipIsEmptyWithoutFavorites() = runTest {
        val vm = start(scanned = listOf(daisy))
        vm.setFilter(CatalogFilter.FAVORITES); advanceUntilIdle()
        assertTrue(vm.ready.isEmpty)
        assertFalse(vm.ready.noSearchResult)
    }

    @Test
    fun noResultSuggestsRelatedThenPopular() = runTest {
        val vm = start()
        vm.setQuery("xương rồng đỏ khổng lồ"); advanceUntilIdle()
        assertTrue(vm.ready.noSearchResult)
        assertEquals("Xương rồng tai thỏ", vm.ready.suggestions.first())
        assertEquals(CatalogViewModel.MAX_SUGGESTIONS, vm.ready.suggestions.size)

        vm.setQuery("qqq"); advanceUntilIdle()
        assertEquals(listOf("Lưỡi hổ", "Kim tiền", "Trầu bà"), vm.ready.suggestions)
    }

    @Test
    fun emptyFilterWithoutQueryIsNotTheNoResultScreen() = runTest {
        val vm = start()
        vm.setFilter(CatalogFilter.SAFE); vm.setQuery("lưỡi hổ"); advanceUntilIdle()
        // Lưỡi hổ độc: bộ lọc An toàn + tìm ra rỗng → vẫn là "không tìm thấy" vì có gõ chữ
        assertTrue(vm.ready.noSearchResult)
        vm.setQuery(""); advanceUntilIdle()
        assertFalse(vm.ready.noSearchResult)
    }
}
