package com.opsterminal.app.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

interface OpsApi {
    @GET("projects/overview")
    suspend fun getOverview(): List<ProjectOverviewDto>
}

fun createOpsApi(baseUrl: String, apiKey: String): OpsApi {
    // New fields in the API must not break an installed app
    val json = Json { ignoreUnknownKeys = true }

    val client = OkHttpClient.Builder()
        .addInterceptor(HeadersInterceptor(apiKey))
        .addInterceptor(ErrorInterceptor(json))
        // The free Render plan sleeps; waking up can take about 50 seconds
        .readTimeout(75, TimeUnit.SECONDS)
        .build()

    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpsApi::class.java)
}