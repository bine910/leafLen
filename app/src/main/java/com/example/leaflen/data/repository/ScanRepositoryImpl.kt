package com.example.leaflen.data.repository

import android.content.Context
import android.net.Uri
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.core.common.copyToScans
import com.example.leaflen.core.common.newScanFile
import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import com.example.leaflen.data.local.entity.MyPlantEntity
import com.example.leaflen.data.local.entity.ScanHistoryEntity
import com.example.leaflen.data.local.entity.StoredLabel
import com.example.leaflen.data.local.entity.StoredSpecies
import com.example.leaflen.domain.model.LabelScore
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.ScanRecord
import com.example.leaflen.domain.repository.ScanRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject

class ScanRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanDao: ScanHistoryDao,
    private val myPlantDao: MyPlantDao,
    private val json: Json
) : ScanRepository {

    override suspend fun createScan(image: Uri): Long {
        val file = image.copyToScans(context)
        return scanDao.insert(ScanHistoryEntity(imagePath = file.absolutePath))
    }

    override fun newImageFile(): File = newScanFile(context)

    override suspend fun createScan(image: File): Long =
        scanDao.insert(ScanHistoryEntity(imagePath = image.absolutePath))

    override suspend fun get(scanId: Long): ScanRecord? = scanDao.getById(scanId)?.toRecord()

    override fun observeAll(): Flow<List<ScanRecord>> =
        scanDao.observeAll().map { rows -> rows.map { it.toRecord() } }

    override fun observeScanIdsInGarden(): Flow<Set<Long>> =
        myPlantDao.observeSourceScanIds().map { it.toSet() }

    override suspend fun delete(scanId: Long) {
        val scan = scanDao.getById(scanId) ?: return
        scanDao.delete(scan)  // my_plants.sourceScanId về null theo khoá ngoại
        if (myPlantDao.countByPhotoPath(scan.imagePath) == 0) {
            withContext(Dispatchers.IO) { File(scan.imagePath).delete() }
        }
    }

    override suspend fun saveSpecies(scanId: Long, matches: List<SpeciesMatch>) {
        val scan = scanDao.getById(scanId) ?: return
        val stored = matches.map {
            StoredSpecies(it.plant.scientificName, it.plant.commonNames, it.plant.genus, it.plant.family, it.plant.gbifId, it.score)
        }
        scanDao.update(
            scan.copy(
                speciesJson = json.encodeToString(stored),
                speciesError = null,
                selectedSpecies = 0,
                confirmation = null,
                speciesName = matches.firstOrNull()?.plant?.scientificName,
                speciesScore = matches.firstOrNull()?.score
            )
        )
        // Cây "Lưu tạm vào vườn" từ lần quét này giờ đã có loài (planv4 9.15)
        matches.firstOrNull()?.let { myPlantDao.fillPendingSpecies(scanId, it.plant.scientificName) }
    }

    override suspend fun saveSpeciesError(scanId: Long, error: ErrorType) {
        val scan = scanDao.getById(scanId) ?: return
        scanDao.update(scan.copy(speciesJson = null, speciesError = error.name, confirmation = null))
    }

    override suspend fun saveDisease(scanId: Long, top: List<LabelScore>) {
        val scan = scanDao.getById(scanId) ?: return
        scanDao.update(
            scan.copy(
                diseaseJson = json.encodeToString(top.map { StoredLabel(it.label, it.score) }),
                diseaseLabel = top.firstOrNull()?.label,
                diseaseScore = top.firstOrNull()?.score
            )
        )
    }

    override suspend fun selectSpecies(scanId: Long, index: Int) {
        val scan = scanDao.getById(scanId) ?: return
        val species = scan.decodeSpecies() ?: return
        val chosen = species.getOrNull(index) ?: return
        scanDao.update(
            scan.copy(
                selectedSpecies = index,
                confirmation = null,
                speciesName = chosen.scientificName,
                speciesScore = chosen.score
            )
        )
    }

    override suspend fun setConfirmation(scanId: Long, confirmed: Boolean) {
        val scan = scanDao.getById(scanId) ?: return
        scanDao.update(scan.copy(confirmation = if (confirmed) CONFIRMED else REJECTED))
    }

    override suspend fun addToGarden(scanId: Long, scientificName: String?, nickname: String): Long {
        val scan = scanDao.getById(scanId) ?: error("Không có lần quét $scanId")
        return myPlantDao.insert(
            MyPlantEntity(
                scientificName = scientificName,
                nickname = nickname,
                photoPath = scan.imagePath,
                sourceScanId = scanId
            )
        )
    }

    override suspend fun isInGarden(scanId: Long): Boolean = myPlantDao.countFromScan(scanId) > 0

    private fun ScanHistoryEntity.decodeSpecies(): List<StoredSpecies>? =
        speciesJson?.let { json.decodeFromString<List<StoredSpecies>>(it) }

    private fun ScanHistoryEntity.toRecord() = ScanRecord(
        id = id,
        imagePath = imagePath,
        scannedAt = scannedAt,
        species = decodeSpecies()?.map {
            SpeciesMatch(
                Plant(
                    scientificName = it.scientificName,
                    commonNames = it.commonNames,
                    genus = it.genus,
                    family = it.family,
                    gbifId = it.gbifId
                ),
                it.score
            )
        },
        speciesError = speciesError?.let { name -> ErrorType.entries.firstOrNull { it.name == name } ?: ErrorType.UNKNOWN },
        selectedSpecies = selectedSpecies,
        confirmation = when (confirmation) {
            CONFIRMED -> true
            REJECTED -> false
            else -> null
        },
        disease = diseaseJson?.let { json.decodeFromString<List<StoredLabel>>(it) }?.map { LabelScore(it.label, it.score) }
    )

    private companion object {
        const val CONFIRMED = "CONFIRMED"
        const val REJECTED = "REJECTED"
    }
}
