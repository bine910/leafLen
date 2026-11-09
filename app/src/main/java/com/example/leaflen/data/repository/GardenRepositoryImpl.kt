package com.example.leaflen.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.leaflen.core.common.copyToGarden
import com.example.leaflen.core.common.gardenDir
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.dao.CareLogDao
import com.example.leaflen.data.local.dao.MyPlantDao
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.entity.CareLogEntity
import com.example.leaflen.data.local.entity.MyPlantEntity
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.domain.model.CareEntry
import com.example.leaflen.domain.model.CareType
import com.example.leaflen.domain.model.GardenPlant
import com.example.leaflen.domain.repository.GardenRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

class GardenRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: LeafLensDatabase,
    private val myPlantDao: MyPlantDao,
    private val careLogDao: CareLogDao,
    private val plantDao: PlantDao,
    private val matcher: SpeciesMatcher
) : GardenRepository {

    override suspend fun addPlant(scientificName: String, nickname: String): Long =
        myPlantDao.insert(MyPlantEntity(scientificName = scientificName, nickname = nickname))

    override fun observeCount(scientificName: String): Flow<Int> =
        myPlantDao.observeCountBySpecies(scientificName)

    override fun observeGarden(): Flow<List<GardenPlant>> =
        myPlantDao.observeAll().map { rows ->
            // Nhiều chậu cùng loài chỉ tra một lần
            val species = rows.mapNotNull { it.scientificName }.distinct().associateWith { speciesInfo(it) }
            rows.map { it.toDomain(species[it.scientificName]) }
        }

    override fun observePlant(id: Long): Flow<GardenPlant?> =
        myPlantDao.observeById(id).map { row -> row?.toDomain(row.scientificName?.let { speciesInfo(it) }) }

    override fun observeLog(id: Long): Flow<List<CareEntry>> =
        careLogDao.observeByPlant(id).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getPlant(id: Long): GardenPlant? =
        myPlantDao.getById(id)?.let { row -> row.toDomain(row.scientificName?.let { speciesInfo(it) }) }

    override suspend fun water(id: Long, at: Long) {
        db.withTransaction {
            careLogDao.insert(CareLogEntity(myPlantId = id, type = CareType.WATER, loggedAt = at))
            myPlantDao.markWatered(id, at)
        }
    }

    override suspend fun addPhoto(id: Long, image: Uri, note: String?) {
        val file = image.copyToGarden(context)
        db.withTransaction {
            careLogDao.insert(
                CareLogEntity(myPlantId = id, type = CareType.NOTE, note = note?.trim()?.ifEmpty { null }, photoPath = file.path)
            )
            val plant = myPlantDao.getById(id) ?: return@withTransaction
            if (plant.photoPath == null) myPlantDao.update(plant.copy(photoPath = file.path))
        }
    }

    override suspend fun update(id: Long, nickname: String, location: String?) {
        val plant = myPlantDao.getById(id) ?: return
        myPlantDao.update(plant.copy(nickname = nickname.trim(), location = location?.trim()?.ifEmpty { null }))
    }

    override suspend fun setReminder(id: Long, enabled: Boolean, waterDays: Int?, minuteOfDay: Int) =
        myPlantDao.setReminder(id, enabled, waterDays, minuteOfDay)

    override suspend fun snooze(id: Long, until: Long) = myPlantDao.snooze(id, until)

    override suspend fun delete(id: Long) {
        val plant = myPlantDao.getById(id) ?: return
        val photos = careLogDao.getByPlant(id).mapNotNull { it.photoPath } + listOfNotNull(plant.photoPath)
        myPlantDao.delete(plant)  // nhật ký xoá theo CASCADE
        // Chỉ xoá ảnh nằm trong thư mục ảnh vườn; ảnh quét còn được màn Lịch sử dùng
        val dir = gardenDir(context).canonicalFile
        withContext(Dispatchers.IO) {
            photos.map { File(it).canonicalFile }
                .filter { it.parentFile == dir }
                .forEach { it.delete() }
        }
    }

    private class SpeciesInfo(val imageUrl: String?, val waterDays: Int?)

    /** Số ngày tưới đi qua cascade như màn Chi tiết: loài cache từ Pl@ntNet có thể mượn số liệu cùng chi. */
    private suspend fun speciesInfo(scientificName: String): SpeciesInfo? {
        val plant = plantDao.getByScientificName(scientificName)?.toDomain() ?: return null
        return SpeciesInfo(plant.imageUrl, matcher.lookup(plant).care?.waterIntervalDays)
    }

    private fun MyPlantEntity.toDomain(species: SpeciesInfo?) = GardenPlant(
        id = id,
        nickname = nickname,
        scientificName = scientificName,
        photoPath = photoPath,
        speciesImageUrl = species?.imageUrl,
        location = location,
        customWaterDays = waterIntervalDays,
        careWaterDays = species?.waterDays,
        reminderEnabled = reminderEnabled,
        reminderMinuteOfDay = reminderMinuteOfDay,
        snoozedUntil = snoozedUntil,
        lastWateredAt = lastWateredAt,
        addedAt = addedAt,
        sourceScanId = sourceScanId
    )

    private fun CareLogEntity.toDomain() = CareEntry(id, type, note, photoPath, loggedAt)
}
