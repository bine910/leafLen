package com.example.leaflen.data.remote.api

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import java.io.IOException

/** Bắt request multipart trước khi ra mạng, kiểm tra trường organs. */
class PlantNetApiRequestTest {

    private class Captured(val request: Request) : IOException()

    @Test
    fun `organs part is sent as plain leaf, not JSON-quoted`() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain -> throw Captured(chain.request()) }
            .build()
        val api = Retrofit.Builder()
            .baseUrl("https://my-api.plantnet.org/")
            .client(client)
            .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PlantNetApi::class.java)

        val request = try {
            api.identify(
                project = "all",
                apiKey = "test",
                lang = "en",
                nbResults = 5,
                image = MultipartBody.Part.createFormData(
                    "images", "leaf.jpg", ByteArray(4).toRequestBody("image/jpeg".toMediaType())
                ),
                organs = "leaf".toRequestBody("text/plain".toMediaType())
            )
            error("request should have been intercepted")
        } catch (e: Captured) {
            e.request
        }

        val body = Buffer().also { request.body!!.writeTo(it) }.readUtf8()
        assertTrue(body, Regex("name=\"organs\"[\\s\\S]*?\r\n\r\nleaf\r\n").containsMatchIn(body))
        assertFalse(body, body.contains("\"leaf\""))
    }
}
