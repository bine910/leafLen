package com.example.leaflen.data.repository

import com.example.leaflen.data.local.dao.PlantAliasDao
import com.example.leaflen.data.local.dao.PlantCareDao
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.dao.ScanHistoryDao
import com.example.leaflen.data.local.entity.PlantAliasEntity
import com.example.leaflen.data.local.entity.PlantCareEntity
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.domain.model.CatalogEntry
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.CatalogRepository
import com.example.leaflen.domain.repository.SpeciesMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Inject

class CatalogRepositoryImpl @Inject constructor(
    private val plantDao: PlantDao,
    private val careDao: PlantCareDao,
    private val aliasDao: PlantAliasDao,
    private val scanDao: ScanHistoryDao,
    private val matcher: SpeciesMatcher
) : CatalogRepository {

    override suspend fun seedCatalog(): List<CatalogEntry> =
        buildCatalog(plantDao.getSeedPlants(), careDao.getAll(), aliasDao.getAll())

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeScannedSpecies(): Flow<List<Plant>> = scanDao.observeSpeciesNames().mapLatest { names ->
        names.mapNotNull { name -> plantDao.getByScientificName(name)?.toDomain() }
            .filterNot { it.isSeed || matcher.lookup(it).tier.isSpeciesLevel }
    }

    companion object {
        /** Nối seed + care (qua inputName) + synonym (qua id GBIF). Tách ra để test trên assets thật. */
        fun buildCatalog(
            seeds: List<PlantEntity>,
            care: List<PlantCareEntity>,
            aliases: List<PlantAliasEntity>
        ): List<CatalogEntry> {
            val careByInput = care.associate { it.inputName to it.toDomain() }
            val aliasesById = aliases.groupBy({ it.canonicalGbifId }, { it.alias })
            return seeds.map { row ->
                val plant = row.toDomain()
                // Synonym gắn theo id GBIF; cây seed dùng tên chuẩn mới (planv4 9.9) khớp qua gbifMatchedId
                val synonyms = listOfNotNull(row.gbifId, row.gbifMatchedId).distinct().flatMap { aliasesById[it].orEmpty() }
                CatalogEntry(
                    plant = plant,
                    care = row.inputName?.let(careByInput::get),
                    searchNames = (listOfNotNull(plant.vietnameseName, plant.scientificName, row.inputName) + synonyms).distinct()
                )
            }
        }
    }
}
