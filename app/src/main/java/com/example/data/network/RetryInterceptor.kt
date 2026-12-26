package com.example.data.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

data class RetryEvent(
    val attemptNumber: Int,
    val maxRetries: Int,
    val httpCode: Int?,
    val delayMs: Long,
    val reason: String,
)

class RetryInterceptor(
    private val maxRetries: Int,
    private val baseDelayMs: Long = 1_500L,
    private val maxDelayMs: Long = 60_000L,
    private val onRetry: ((RetryEvent) -> Unit)? = null,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var attempt = 0
        var lastException: IOException? = null

        while (true) {
            try {
                val response = chain.proceed(request)
                val code = response.code
                val shouldRetry = (code == 429 || code in 500..599) && attempt < maxRetries
                if (!shouldRetry) {
                    return response
                }

                val retryAfterMs = parseRetryAfterMs(response.header("Retry-After"))
                val delayMs = retryAfterMs ?: computeBackoffMs(attempt)
                attempt += 1
                val reason = if (code == 429) {
                    "HTTP 429 rate limited"
                } else {
                    "HTTP $code server error"
                }
                response.close()
                onRetry?.invoke(
                    RetryEvent(
                        attemptNumber = attempt,
                        maxRetries = maxRetries,
                        httpCode = code,
                        delayMs = delayMs,
                        reason = reason,
                    )
                )
                sleepQuietly(delayMs)
            } catch (io: IOException) {
                lastException = io
                if (attempt >= maxRetries) {
                    throw io
                }
                val delayMs = computeBackoffMs(attempt)
                attempt += 1
                onRetry?.invoke(
                    RetryEvent(
                        attemptNumber = attempt,
                        maxRetries = maxRetries,
                        httpCode = null,
                        delayMs = delayMs,
                        reason = io.message ?: "Network error",
                    )
                )
                sleepQuietly(delayMs)
            }
        }
    }

    private fun computeBackoffMs(attemptIndex: Int): Long {
        val exp = (baseDelayMs * 2.0.pow(attemptIndex.toDouble())).toLong()
        val capped = min(exp, maxDelayMs)
        val jitter = Random.nextLong(0L, (capped / 5L).coerceAtLeast(1L))
        return min(capped + jitter, maxDelayMs)
    }

    private fun parseRetryAfterMs(header: String?): Long? {
        val trimmed = header?.trim() ?: return null
        val seconds = trimmed.toLongOrNull() ?: return null
        return (seconds * 1_000L).coerceIn(1_000L, maxDelayMs)
    }

    private fun sleepQuietly(delayMs: Long) {
        try {
            Thread.sleep(delayMs)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Retry interrupted", e)
        }
    }
}
