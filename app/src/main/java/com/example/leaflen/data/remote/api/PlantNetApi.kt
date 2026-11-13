package com.example.leaflen.data.remote.api

import com.example.leaflen.data.remote.dto.PlantNetResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface  PlantNetApi {
    @Multipart
    @POST("v2/identify/{project}")
    suspend fun identify(
        @Path("project") project: String,
        @Query("api-key") apiKey: String,
        @Query("lang") lang: String,
        @Query("nb-results") nbResults: Int,
        @Part image: MultipartBody.Part,
        // RequestBody chứ không phải String: converter JSON sẽ bọc String trong dấu ngoặc kép
        @Part("organs") organs: RequestBody
    ): PlantNetResponseDto
}