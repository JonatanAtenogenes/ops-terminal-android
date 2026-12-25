package com.opsterminal.app.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/** An error answered by the API. Branch on [code]; the message is for people. */
class ApiException(
    val status: Int,
    val code: String,
    message: String,
) : IOException(message)

@Serializable
private data class ErrorResponse(val error: ErrorBody)

@Serializable
private data class ErrorBody(val code: String, val message: String)

class ErrorInterceptor(private val json: Json) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.isSuccessful) return response

        val body = response.use { it.body?.string().orEmpty() }
        val error = parse(body)
        throw ApiException(
            status = response.code,
            code = error?.code ?: "UNKNOWN",
            message = error?.message ?: "HTTP ${response.code}",
        )
    }

    // Render may answer with an HTML page while the service is down
    private fun parse(body: String): ErrorBody? = try {
        json.decodeFromString<ErrorResponse>(body).error
    } catch (e: IllegalArgumentException) {
        null
    }
}