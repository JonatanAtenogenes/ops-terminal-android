package com.opsterminal.app.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.time.ZoneId

// Every request carries the key and the device time zone, so the API can resolve "today"
class HeadersInterceptor(private val apiKey: String) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("X-API-Key", apiKey)
            // Read per request: the user may travel while the app is open
            .header("X-Timezone", ZoneId.systemDefault().id)
            .build()
        return chain.proceed(request)
    }
}