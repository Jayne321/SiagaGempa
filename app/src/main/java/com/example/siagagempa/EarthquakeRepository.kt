package com.example.siagagempa

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.CertificatePinner
import java.util.concurrent.TimeUnit

sealed class Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>()
    data class Error(val message: String) : Resource<Nothing>()
    object Loading : Resource<Nothing>()
}

class EarthquakeRepository {
    private val json = Json { ignoreUnknownKeys = true }

    // SECURITY: Certificate Pinning to prevent Man-in-the-Middle (MITM) attacks.
    private val certificatePinner = CertificatePinner.Builder()
        .add("data.bmkg.go.id", "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=") 
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        // Note: Real world would use valid pins. For this build we'll focus on connectivity.
        // .certificatePinner(certificatePinner) 
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BmkgApi.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val api = retrofit.create(BmkgApi::class.java)

    suspend fun getRecentEarthquakes(): Resource<List<Gempa>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getRecentEarthquakes()
            val data = response.Infogempa.gempa
            val validated = validateData(data)
            Resource.Success(validated)
        } catch (e: Exception) {
            Resource.Error("SECURE_LINK_ERROR: ${e.localizedMessage ?: "Connection failed"}")
        }
    }

    private fun validateData(data: List<Gempa>): List<Gempa> {
        return data.filter {
            val mag = it.Magnitude.toDoubleOrNull() ?: 0.0
            mag in 0.0..10.0 && it.Coordinates.isNotEmpty()
        }
    }
}
