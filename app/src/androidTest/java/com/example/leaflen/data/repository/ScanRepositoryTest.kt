package com.example.leaflen.data.repository

import android.content.Context
import androidx.core.net.toUri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.SpeciesMatch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ScanRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: LeafLensDatabase
    private lateinit var repo: ScanRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, LeafLensDatabase::class.java).build()
        repo = ScanRepositoryImpl(context, db.scanHistoryDao(), db.myPlantDao(), Json { ignoreUnknownKeys = true })
    }

    @After
    fun tearDown() = db.close()

    private suspend fun newScan(): Long {
        val source = File(context.cacheDir, "pick.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        return repo.createScan(source.toUri())
    }

    @Test
    fun imageIsCopiedToFilesDirNotCache() = runBlocking {
        val record = repo.get(newScan())!!
        assertTrue(record.imagePath, record.imagePath.startsWith(File(context.filesDir, "scans").path))
        assertTrue(File(record.imagePath).exists())
    }

    @Test
    fun rawResultsRoundTrip() = runBlocking {
        val id = newScan()
        val matches = listOf(
            SpeciesMatch(Plant("Aloe vera", listOf("Aloe"), "Asphodelaceae", "Aloe", "2777724"), 0.9f),
            SpeciesMatch(Plant("Aloe maculata"), 0.05f)
        )
        val top = listOf(LabelScore("aloe_rust", 0.91f), LabelScore("aloe_leafspot", 0.03f))
        repo.saveSpecies(id, matches)
        repo.saveDisease(id, top)
        repo.selectSpecies(id, 1)
        repo.setConfirmation(id, true)

        val record = repo.get(id)!!
        assertEquals(matches, record.species)
        assertEquals(top, record.disease)
        assertEquals(1, record.selectedSpecies)
        assertEquals(true, record.confirmation)
        assertNull(record.speciesError)
    }

    @Test
    fun errorThenRetrySuccessClearsErrorAndFillsPendingGardenPlant() = runBlocking {
        val id = newScan()
        repo.saveSpeciesError(id, ErrorType.NO_NETWORK)
        assertEquals(ErrorType.NO_NETWORK, repo.get(id)!!.speciesError)

        assertFalse(repo.isInGarden(id))
        val plantId = repo.addToGarden(id, null, "Cây chưa rõ tên")
        assertTrue(repo.isInGarden(id))

        repo.saveSpecies(id, listOf(SpeciesMatch(Plant("Aloe vera"), 0.9f)))
        assertNull(repo.get(id)!!.speciesError)
        assertEquals("Aloe vera", db.myPlantDao().getById(plantId)!!.scientificName)
        assertEquals(id, db.myPlantDao().getById(plantId)!!.sourceScanId)
    }

    @Test
    fun deleteKeepsImageStillUsedByGardenPlant() = runBlocking<Unit> {
        val id = newScan()
        val image = File(repo.get(id)!!.imagePath)
        val plantId = repo.addToGarden(id, "Aloe vera", "Nha đam")
        assertEquals(setOf(id), repo.observeScanIdsInGarden().first())

        repo.delete(id)

        assertNull(repo.get(id))
        assertTrue("Ảnh cây trong vườn bị xoá theo lần quét", image.exists())
        val plant = db.myPlantDao().getById(plantId)!!
        assertNull(plant.sourceScanId)
        assertEquals(image.path, plant.photoPath)
        assertTrue(repo.observeScanIdsInGarden().first().isEmpty())
        image.delete()
    }

    @Test
    fun deleteRemovesImageNobodyUses() = runBlocking {
        val id = newScan()
        val image = File(repo.get(id)!!.imagePath)
        assertEquals(listOf(id), repo.observeAll().first().map { it.id })

        repo.delete(id)

        assertFalse(image.exists())
        assertTrue(repo.observeAll().first().isEmpty())
    }
}
