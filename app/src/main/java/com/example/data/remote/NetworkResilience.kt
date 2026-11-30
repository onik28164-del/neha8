package com.example.data.remote

import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

object NetworkResilience {

    val sharedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun toFriendlyErrorMessage(error: Throwable, serviceName: String): String {
        return when (error) {
            is UnknownHostException, is ConnectException ->
                "No internet connection or $serviceName is unreachable. Please check your connection."
            is SocketTimeoutException ->
                "Weak or slow network while contacting $serviceName. Try again or enable Data Saver."
            is SSLException ->
                "Secure connection to $serviceName failed. Check device date/time or network."
            is IOException ->
                "Network interrupted contacting $serviceName (${error.localizedMessage ?: "I/O error"})."
            else ->
                error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unexpected error contacting $serviceName."
        }
    }

    /**
     * Executes an idempotent request (e.g. GET) with 1 lightweight retry on transient weak-network
     * timeouts or 5xx/429 server responses so brief signal drops don't break the user flow.
     */
    fun executeGetWithRetry(client: OkHttpClient, request: Request, maxRetries: Int = 1): Response {
        var lastError: IOException? = null
        for (attempt in 0..maxRetries) {
            try {
                val response = client.newCall(request).execute()
                if (attempt < maxRetries && response.code in listOf(429, 502, 503, 504)) {
                    response.close()
                    Thread.sleep(350L)
                    continue
                }
                return response
            } catch (e: SocketTimeoutException) {
                lastError = e
                if (attempt >= maxRetries) throw e
            } catch (e: IOException) {
                lastError = e
                if (attempt >= maxRetries) throw e
            }
            Thread.sleep(250L)
        }
        throw lastError ?: IOException("Request failed after retry")
    }
}
