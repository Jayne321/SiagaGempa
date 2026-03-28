package com.example.siagagempa

import kotlinx.serialization.Serializable
import retrofit2.http.GET

@Serializable
data class BmkgResponse(
    val Infogempa: InfoGempa
)

@Serializable
data class InfoGempa(
    val gempa: List<Gempa>
)

@Serializable
data class Gempa(
    val Tanggal: String,
    val Jam: String,
    val DateTime: String,
    val Magnitude: String,
    val Kedalaman: String,
    val Wilayah: String,
    val Potensi: String,
    val Coordinates: String
)

interface BmkgApi {
    @GET("DataMKG/TEWS/gempaterkini.json")
    suspend fun getRecentEarthquakes(): BmkgResponse

    companion object {
        const val BASE_URL = "https://data.bmkg.go.id/"
    }
}
