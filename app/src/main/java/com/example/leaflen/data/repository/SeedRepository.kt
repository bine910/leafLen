package com.example.leaflen.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.leaflen.data.local.LeafLensDatabase
import com.example.leaflen.data.local.entity.SeedMetaEntity
import com.example.leaflen.data.local.seed.AliasSeed
import com.example.leaflen.data.local.seed.CareSeed
import com.example.leaflen.data.local.seed.DiseaseSeed
import com.example.leaflen.data.local.seed.PlantSeed
import com.example.leaflen.data.mapper.toEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Nạp 4 file JSON trong assets/ vào Room lúc mở app (planv4 6.1, cách C).
 * Sửa bất kỳ file seed nào thì tăng SEED_VERSION để máy đã cài nhận bản mới.
 */
@Singleton
class SeedRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: LeafLensDatabase,
    private val json: Json
) {

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        val current = db.seedMetaDao().getVersion()
        if (current == SEED_VERSION) return@withContext

        val plants = readAsset<List<PlantSeed>>("plants_seed.json")
        val aliases = readAsset<List<AliasSeed>>("plant_aliases.json")
        val care = readAsset<List<CareSeed>>("plant_care.json")
        val diseases = readAsset<List<DiseaseSeed>>("diseases.json")

        // Một transaction cho cả bốn: crash giữa chừng thì không có dòng seed_meta, lần sau seed lại
        db.withTransaction {
            db.plantDao().deleteSeeded()
            db.plantAliasDao().clear()
            db.plantCareDao().clear()
            db.diseaseDao().clear()

            db.plantDao().upsertAll(plants.map { it.toEntity() })
            db.plantAliasDao().insertAll(aliases.map { it.toEntity() })
            db.plantCareDao().insertAll(care.map { it.toEntity() })
            db.diseaseDao().insertAll(diseases.map { it.toEntity() })

            db.seedMetaDao().set(SeedMetaEntity(version = SEED_VERSION))
        }

        Log.i(TAG, "Seeded v$SEED_VERSION (from v$current): ${plants.size} plants, " +
                "${aliases.size} aliases, ${care.size} care, ${diseases.size} diseases")
    }

    private inline fun <reified T> readAsset(name: String): T =
        context.assets.open(name).bufferedReader().use { json.decodeFromString<T>(it.readText()) }

    companion object {
        const val SEED_VERSION = 1
        private const val TAG = "LeafLensSeed"
    }
}
