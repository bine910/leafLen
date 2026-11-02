package com.example.leaflen.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.leaflen.data.local.entity.MyPlantEntity
import com.example.leaflen.data.local.entity.ScanHistoryEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** "Lưu tạm vào vườn" lúc mất mạng (planv4 9.15). */
@RunWith(AndroidJUnit4::class)
class MyPlantPendingSpeciesTest {

    private lateinit var db: LeafLensDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), LeafLensDatabase::class.java
        ).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun retryFillsSpeciesOnlyForPlantSavedFromThatScan() = runBlocking {
        val scanId = db.scanHistoryDao().insert(ScanHistoryEntity(imagePath = "a.jpg"))
        val otherScanId = db.scanHistoryDao().insert(ScanHistoryEntity(imagePath = "b.jpg"))
        val pending = db.myPlantDao().insert(MyPlantEntity(nickname = "Cây ban công", sourceScanId = scanId))
        val other = db.myPlantDao().insert(MyPlantEntity(nickname = "Cây khác", sourceScanId = otherScanId))

        assertEquals(1, db.myPlantDao().fillPendingSpecies(scanId, "Epipremnum aureum"))
        assertEquals("Epipremnum aureum", db.myPlantDao().getById(pending)?.scientificName)
        assertNull(db.myPlantDao().getById(other)?.scientificName)

        // Đã có loài thì thử lại lần nữa không ghi đè
        assertEquals(0, db.myPlantDao().fillPendingSpecies(scanId, "Monstera deliciosa"))
    }

    @Test
    fun deletingScanKeepsPlantInGarden() = runBlocking {
        val scanId = db.scanHistoryDao().insert(ScanHistoryEntity(imagePath = "a.jpg"))
        val plantId = db.myPlantDao().insert(MyPlantEntity(nickname = "Cây ban công", sourceScanId = scanId))

        db.scanHistoryDao().delete(db.scanHistoryDao().getById(scanId)!!)

        val plant = db.myPlantDao().getById(plantId)
        assertNotNull(plant)
        assertNull(plant!!.sourceScanId)
    }
}
