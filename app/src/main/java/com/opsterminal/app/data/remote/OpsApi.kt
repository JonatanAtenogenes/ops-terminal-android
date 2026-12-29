package com.opsterminal.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

// The API requires a JSON body even when there is no note
@Serializable
data class CheckInRequest(val note: String? = null)

// No default value: null must be sent, it clears the text
@Serializable
data class NextStepRequest(@SerialName("next_step") val nextStep: String?)

// Without a date the field is left out: the API does not accept null here
@Serializable
data class CreateTaskRequest(
    val title: String,
    val priority: String,
    @SerialName("due_date") val dueDate: String? = null, // YYYY-MM-DD
)

interface OpsApi {
    @GET("projects/overview")
    suspend fun getOverview(): List<ProjectOverviewDto>

    @POST("projects")
    suspend fun createProject(@Body request: CreateProjectRequest)

    /** Every project that is not deleted, whatever its status. */
    @GET("projects")
    suspend fun getProjects(): List<ProjectDto>

    @PATCH("projects/{id}/status")
    suspend fun setStatus(@Path("id") projectId: String, @Body request: SetStatusRequest)

    @GET("projects/{id}/status")
    suspend fun getStatus(@Path("id") projectId: String): ProjectStatusDto

    @GET("projects/{id}/tasks")
    suspend fun getTasks(@Path("id") projectId: String): List<TaskDto>

    @POST("projects/{id}/tasks")
    suspend fun createTask(@Path("id") projectId: String, @Body request: CreateTaskRequest)

    @POST("projects/{id}/check-ins")
    suspend fun checkIn(@Path("id") projectId: String, @Body request: CheckInRequest)

    @PATCH("projects/{id}/next-step")
    suspend fun setNextStep(@Path("id") projectId: String, @Body request: NextStepRequest)

    @POST("tasks/{id}/complete")
    suspend fun completeTask(@Path("id") taskId: String)

    @DELETE("projects/{id}")
    suspend fun deleteProject(@Path("id") projectId: String)

    @DELETE("tasks/{id}")
    suspend fun deleteTask(@Path("id") taskId: String)

    @GET("report")
    suspend fun getReport(): ReportDto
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