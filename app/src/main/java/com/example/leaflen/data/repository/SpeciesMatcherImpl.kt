package com.example.leaflen.data.repository

import com.example.leaflen.core.common.ScientificName
import com.example.leaflen.data.local.dao.DiseaseDao
import com.example.leaflen.data.local.dao.PlantAliasDao
import com.example.leaflen.data.local.dao.PlantCareDao
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.local.entity.PlantEntity
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.domain.model.DiseaseInfo
import com.example.leaflen.domain.model.MatchTier
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.model.SpeciesLookup
import com.example.leaflen.domain.repository.SpeciesMatcher
import javax.inject.Inject

/**
 * Cascade 6 bậc (planv4 2.6):
 * gbif_id/gbif_matched_id → tên chuẩn hoá → alias → chi → họ → không khớp.
 */
class SpeciesMatcherImpl @Inject constructor(
    private val plantDao: PlantDao,
    private val aliasDao: PlantAliasDao,
    private val careDao: PlantCareDao,
    private val diseaseDao: DiseaseDao
) : SpeciesMatcher {

    override suspend fun lookup(plant: Plant): SpeciesLookup {
        speciesMatch(plant)?.let { (tier, seed) -> return speciesLevel(plant, tier, seed) }

        plant.genus?.let { genus ->
            val sameGenus = plantDao.getSeedByGenus(genus).map { it.toDomain() }
            if (sameGenus.isNotEmpty()) {
                // Chi có nhiều cây seed thì không lấy số liệu của cây nào: vd Dracaena gồm
                // lưỡi hổ (tưới 3 tuần/lần) lẫn phát lộc (trồng nước)
                val basis = sameGenus.singleOrNull()
                return SpeciesLookup(
                    tier = MatchTier.GENUS,
                    query = plant,
                    care = basis?.inputName?.let { careDao.getByInputName(it)?.toDomain() },
                    careBasis = basis,
                    relatives = sameGenus,
                    taxon = genus
                )
            }
        }

        plant.family?.let { family ->
            val sameFamily = plantDao.getSeedByFamily(family).map { it.toDomain() }
            if (sameFamily.isNotEmpty()) {
                // Họ quá rộng để mượn số liệu chăm sóc
                return SpeciesLookup(MatchTier.FAMILY, plant, relatives = sameFamily, taxon = family)
            }
        }

        return SpeciesLookup(MatchTier.NONE, plant)
    }

    private suspend fun speciesMatch(plant: Plant): Pair<MatchTier, PlantEntity>? {
        plant.gbifId?.let { id ->
            plantDao.getSeedByGbifId(id)?.let { return MatchTier.GBIF_ID to it }
        }
        val normalized = ScientificName.normalize(plant.scientificName)
        plantDao.getSeedByNormalizedName(normalized)?.let { return MatchTier.NAME to it }
        aliasDao.getByNormalized(normalized)?.let { alias ->
            plantDao.getSeedByGbifId(alias.canonicalGbifId)?.let { return MatchTier.ALIAS to it }
        }
        return null
    }

    private suspend fun speciesLevel(query: Plant, tier: MatchTier, seed: PlantEntity): SpeciesLookup {
        val seedPlant = seed.toDomain()
        return SpeciesLookup(
            tier = tier,
            query = query,
            seedPlant = seedPlant,
            care = seed.inputName?.let { careDao.getByInputName(it)?.toDomain() },
            careBasis = seedPlant
        )
    }

    override suspend fun modelPlants(): List<Plant> = plantDao.getModelPlants().map { it.toDomain() }

    override suspend fun diseases(): Map<String, DiseaseInfo> =
        diseaseDao.getAll().associate { it.label to it.toDomain() }

    override suspend fun diseasesOf(modelPrefix: String): List<DiseaseInfo> =
        diseaseDao.getByModelPrefix(modelPrefix).map { it.toDomain() }
}
