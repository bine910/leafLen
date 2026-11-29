package com.example.leaflen.data.repository

import android.util.Log
import com.example.leaflen.BuildConfig
import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.data.remote.api.PlantNetApi
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.QuotaRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import java.io.IOException
import javax.inject.Inject

class PlantRepositoryImpl @Inject constructor(
    private val plantDao: PlantDao,
    private val plantNetApi: PlantNetApi,
    private val quota: QuotaRepository
) : PlantRepository {

    override fun observeCachedPlants(): Flow<List<Plant>> =
        plantDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getPlant(scientificName: String): Plant? =
        plantDao.getByScientificName(scientificName)?.toDomain()

    override suspend fun cachePlant(plant: Plant) =
        plantDao.insertIfAbsent(listOf(plant.toEntity()))

    override suspend fun identifySpecies(image: File): ApiResult<List<SpeciesMatch>> {
        val startedAt = System.nanoTime()
        return try {
            val part = MultipartBody.Part.createFormData(
                "images",
                image.name,
                image.asRequestBody("image/jpeg".toMediaType())
            )

            val response = plantNetApi.identify(
                project = "all",
                apiKey = BuildConfig.PLANTNET_API_KEY,
                lang = "en",
                nbResults = 5,
                image = part,
                // Luồng scan luôn yêu cầu chụp một lá (planv4 9.16)
                organs = "leaf".toRequestBody("text/plain".toMediaType())
            )

            response.remainingIdentificationRequests?.let { quota.record(it) }

            val matches = response.results
                .filter { it.score >= 0.01 }
                .map { dto ->
                SpeciesMatch(plant = dto.toDomain(), score = dto.score.toFloat())
            }

            plantDao.insertIfAbsent(matches.map { it.plant.toEntity() })
            Log.d(TAG, "Pl@ntNet ${(System.nanoTime() - startedAt) / 1_000_000} ms, ${matches.size} loài")

            if (matches.isEmpty()) ApiResult.Error(ErrorType.NOT_FOUND) else ApiResult.Success(matches)

        } catch (e: CancellationException) {
            // Không nuốt: timeout 20s và việc rời màn hình đều dựa vào huỷ coroutine
            throw e
        } catch (e: IOException) {
            ApiResult.Error(ErrorType.NO_NETWORK, e.message)
        } catch (e: HttpException) {
            val type = when (e.code()) {
                401, 403 -> ErrorType.UNAUTHORIZED
                404 -> ErrorType.NOT_FOUND          // Pl@ntNet: "Species not found"
                429 -> ErrorType.QUOTA_EXCEEDED
                in 500..599 -> ErrorType.SERVER
                else -> ErrorType.UNKNOWN
            }
            if (type == ErrorType.QUOTA_EXCEEDED) quota.record(0)
            ApiResult.Error(type, "HTTP ${e.code()}")
        } catch (e: Exception) {
            ApiResult.Error(ErrorType.UNKNOWN, e.message)
        }
    }

    private companion object {
        const val TAG = "LeafLensScan"
    }
}