package com.example.leaflen.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.domain.diagnosis.DiagnosisPolicy
import com.example.leaflen.domain.diagnosis.DiagnosisPolicy.Gate
import com.example.leaflen.domain.model.Coverage
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Cascade F2.6 + gate F1.8 trên DB đã seed bằng dữ liệu thật. */
@RunWith(AndroidJUnit4::class)
class SpeciesMatcherTest {

    private lateinit var db: LeafLensDatabase
    private lateinit var matcher: SpeciesMatcherImpl

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, LeafLensDatabase::class.java).build()
        SeedRepository(context, db, Json { ignoreUnknownKeys = true }).seedIfNeeded()
        matcher = SpeciesMatcherImpl(db.plantDao(), db.plantAliasDao(), db.plantCareDao(), db.diseaseDao())
    }

    @After
    fun tearDown() = db.close()

    // Như Pl@ntNet trả về: tên không tác giả + chi + họ (+ gbif nếu có)
    private fun plantNet(name: String, genus: String, family: String, gbif: String? = null) =
        Plant(scientificName = name, genus = genus, family = family, gbifId = gbif)

    private suspend fun gateOf(p: Plant) = DiagnosisPolicy.gate(matcher.lookup(p), speciesScore = 0.8f)

    @Test
    fun gbifIdMatchOpensGate() = runBlocking {
        val r = matcher.lookup(plantNet("Aloe vera", "Aloe", "Asphodelaceae", "2777724"))
        assertEquals(MatchTier.GBIF_ID, r.tier)
        assertNotNull(r.care)
        assertEquals("aloe", (DiagnosisPolicy.gate(r, 0.8f) as Gate.Open).plant.modelPrefix)
    }

    @Test
    fun gbifMatchedIdIsTier1() = runBlocking {
        // Seed nhập "Citrus sinensis", GBIF chuẩn hoá thành Citrus aurantium; Pl@ntNet có thể trả mã tên cũ
        val r = matcher.lookup(plantNet("Citrus sinensis", "Citrus", "Rutaceae", "3190158"))
        assertEquals(MatchTier.GBIF_ID, r.tier)
        assertEquals("Citrus aurantium", r.seedPlant?.scientificName)
        assertEquals(Coverage.DISEASE_ONLY, r.seedPlant?.coverage)
        assertNotNull(r.care)
    }

    @Test
    fun aliasMatchesSnakePlantBySpecies() = runBlocking {
        val p = plantNet("Sansevieria trifasciata", "Sansevieria", "Asparagaceae")
        val r = matcher.lookup(p)
        assertEquals(MatchTier.ALIAS, r.tier)
        assertEquals("snake_plant", (gateOf(p) as Gate.Open).plant.modelPrefix)
    }

    @Test
    fun seedSpeciesOutsideModelHasCareButClosedGate() = runBlocking {
        val p = plantNet("Dracaena fragrans", "Dracaena", "Asparagaceae", "5304583")
        val r = matcher.lookup(p)
        assertEquals(MatchTier.GBIF_ID, r.tier)
        assertNotNull(r.care)
        assertEquals(Gate.Closed, gateOf(p))
    }

    @Test
    fun genusWithSeveralSeedPlantsGivesNoCareAndClosedGate() = runBlocking {
        val p = plantNet("Dracaena reflexa", "Dracaena", "Asparagaceae")
        val r = matcher.lookup(p)
        assertEquals(MatchTier.GENUS, r.tier)
        assertNull(r.care)
        assertEquals(3, r.relatives.size)
        // Lưỡi hổ cùng chi nhưng chỉ gate ở cấp loài
        assertEquals(Gate.Closed, gateOf(p))
    }

    @Test
    fun opuntiaGatesAtGenusLevel() = runBlocking {
        val p = plantNet("Opuntia microdasys", "Opuntia", "Cactaceae")
        val r = matcher.lookup(p)
        assertEquals(MatchTier.GENUS, r.tier)
        assertEquals("Opuntia ficus-indica", r.careBasis?.scientificName)
        assertNotNull(r.care)
        assertEquals("cactus", (gateOf(p) as Gate.Open).plant.modelPrefix)
    }

    @Test
    fun monsteraAdansoniiUsesDeliciosaCareWithoutGate() = runBlocking {
        // Ví dụ của artboard 05h / 06
        val p = plantNet("Monstera adansonii", "Monstera", "Araceae")
        val r = matcher.lookup(p)
        assertEquals(MatchTier.GENUS, r.tier)
        assertEquals("Monstera deliciosa", r.careBasis?.scientificName)
        assertNotNull(r.care)
        assertEquals(Gate.Closed, gateOf(p))
    }

    @Test
    fun solanumRelativeDoesNotBorrowPotatoOrTomato() = runBlocking {
        val p = plantNet("Solanum melongena", "Solanum", "Solanaceae")
        val r = matcher.lookup(p)
        assertEquals(MatchTier.GENUS, r.tier)
        assertNull(r.care)
        assertEquals(Gate.Closed, gateOf(p))
    }

    @Test
    fun familyLevelListsRelativesWithoutCare() = runBlocking {
        val r = matcher.lookup(plantNet("Alocasia zebrina", "Alocasia", "Araceae"))
        assertEquals(MatchTier.FAMILY, r.tier)
        assertEquals("Araceae", r.taxon)
        assertEquals(9, r.relatives.size)
        assertNull(r.care)
    }

    @Test
    fun unknownSpeciesIsTier6() = runBlocking {
        assertEquals(MatchTier.NONE, matcher.lookup(plantNet("Pinus sylvestris", "Pinus", "Pinaceae", "5285637")).tier)
    }

    @Test
    fun apiCachedSpeciesIsNotMistakenForSeed() = runBlocking {
        // Lần scan trước đã cache loài này (có gbifId) vào bảng plants
        db.plantDao().insertIfAbsent(listOf(PlantEntity(scientificName = "Pinus sylvestris", gbifId = "5285637", genus = "Pinus", family = "Pinaceae")))
        assertEquals(MatchTier.NONE, matcher.lookup(plantNet("Pinus sylvestris", "Pinus", "Pinaceae", "5285637")).tier)
    }

    @Test
    fun modelPlantsAndDiseasesAreComplete() = runBlocking {
        assertEquals(19, matcher.modelPlants().size)
        assertEquals(54, matcher.diseases().size)
    }
}
