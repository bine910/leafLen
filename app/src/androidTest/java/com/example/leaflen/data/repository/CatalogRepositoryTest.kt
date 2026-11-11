package com.example.leaflen.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.entity.PlantAliasEntity
import com.example.leaflen.data.local.entity.PlantCareEntity
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.data.local.entity.ScanHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: LeafLensDatabase
    private lateinit var repo: CatalogRepositoryImpl

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, LeafLensDatabase::class.java).build()
        val matcher = SpeciesMatcherImpl(db.plantDao(), db.plantAliasDao(), db.plantCareDao(), db.diseaseDao())
        repo = CatalogRepositoryImpl(db.plantDao(), db.plantCareDao(), db.plantAliasDao(), db.scanHistoryDao(), matcher)

        db.plantDao().upsertAll(
            listOf(
                PlantEntity(
                    scientificName = "Dracaena trifasciata", inputName = "Dracaena trifasciata", gbifId = "11041822",
                    scientificNameNormalized = "dracaena trifasciata", vietnameseName = "Lưỡi hổ", genus = "Dracaena"
                ),
                // Loài chỉ cache từ Pl@ntNet (inputName null): không phải cây seed
                PlantEntity(scientificName = "Bellis perennis", commonNames = listOf("Daisy"), gbifId = "3117424", genus = "Bellis"),
                PlantEntity(scientificName = "Solanum tuberosum", commonNames = listOf("Potato"), gbifId = "2930262", genus = "Solanum"),
                // Pl@ntNet trả tên cũ của lưỡi hổ: cascade khớp bậc 3 qua synonym → đã có trong 65 cây
                PlantEntity(scientificName = "Sansevieria trifasciata", gbifId = "2768839", genus = "Sansevieria")
            )
        )
        db.plantCareDao().insertAll(
            listOf(
                PlantCareEntity(
                    "Dracaena trifasciata", "Lưỡi hổ", "easy", 14, "", "low_tolerant", "", 15, 32, "", "low",
                    toxicToPets = true, toxicityNote = ""
                )
            )
        )
        db.plantAliasDao().insertAll(listOf(PlantAliasEntity("sansevieria trifasciata", "Sansevieria trifasciata", "11041822", "gbif_synonym")))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun seedCatalogJoinsCareAndSynonyms() = runBlocking {
        val entry = repo.seedCatalog().single()
        assertEquals("Lưỡi hổ", entry.plant.vietnameseName)
        assertEquals("low_tolerant", entry.care?.lightLevel)
        assertTrue(entry.care?.toxicToPets == true)
        assertTrue("Sansevieria trifasciata" in entry.searchNames)
    }

    @Test
    fun scannedSpeciesSkipsSeedMatchesAndUnselectedTopResults() = runBlocking {
        val scans = db.scanHistoryDao()
        scans.insert(ScanHistoryEntity(imagePath = "/a.jpg", speciesName = "Bellis perennis"))
        scans.insert(ScanHistoryEntity(imagePath = "/b.jpg", speciesName = "Bellis perennis"))
        scans.insert(ScanHistoryEntity(imagePath = "/c.jpg", speciesName = "Sansevieria trifasciata"))
        scans.insert(ScanHistoryEntity(imagePath = "/d.jpg", speciesName = "Dracaena trifasciata"))

        // Potato chỉ nằm trong top Pl@ntNet đã cache, chưa từng là loài được chọn → không hiện
        assertEquals(listOf("Bellis perennis"), repo.observeScannedSpecies().first().map { it.scientificName })
    }
}
