package com.example.leaflen.data.repository

import com.example.leaflen.BuildConfig
import com.example.leaflen.core.common.ApiResult
import com.example.leaflen.core.common.ErrorType
import com.example.leaflen.data.local.dao.PlantDao
import com.example.leaflen.data.mapper.toDomain
import com.example.leaflen.data.mapper.toEntity
import com.example.leaflen.data.remote.api.PlantNetApi
import com.example.leaflen.domain.model.Plant
import com.example.leaflen.domain.repository.PlantRepository
import com.example.leaflen.domain.repository.SpeciesMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import javax.inject.Inject

class PlantRepositoryImpl @Inject constructor(
    private val plantDao: PlantDao,
    private val plantNetApi: PlantNetApi
) : PlantRepository {

    override fun observeCachedPlants(): Flow<List<Plant>> =
        plantDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getPlant(scientificName: String): Plant? =
        plantDao.getByScientificName(scientificName)?.toDomain()

    override suspend fun cachePlant(plant: Plant) =
        plantDao.insertIfAbsent(listOf(plant.toEntity()))

    override suspend fun identifySpecies(image: File): ApiResult<List<SpeciesMatch>> {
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

            val matches = response.results
                .filter { it.score >= 0.01 }
                .map { dto ->
                SpeciesMatch(plant = dto.toDomain(), score = dto.score.toFloat())
            }

            plantDao.insertIfAbsent(matches.map { it.plant.toEntity() })

            ApiResult.Success(matches)

        } catch (e: IOException) {
            ApiResult.Error(ErrorType.NO_NETWORK, e.message)
        } catch (e: HttpException) {
            val type = when (e.code()) {
                401, 403 -> ErrorType.UNAUTHORIZED
                429 -> ErrorType.QUOTA_EXCEEDED
                in 500..599 -> ErrorType.SERVER
                else -> ErrorType.UNKNOWN
            }
            ApiResult.Error(type, "HTTP ${e.code()}")
        } catch (e: Exception) {
            ApiResult.Error(ErrorType.UNKNOWN, e.message)
        }
    }
}