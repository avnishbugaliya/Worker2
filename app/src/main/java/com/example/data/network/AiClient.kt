package com.example.data.network

import android.os.SystemClock
import com.example.data.model.AiProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.net.URI
import java.util.concurrent.TimeUnit

data class AiExecutionResult(
    val markdownOutput: String,
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int,
    val latencyMs: Long,
    val httpStatus: Int,
    val modelUsed: String,
)

data class ConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long,
    val httpStatus: Int?,
    val message: String,
    val discoveredModelCount: Int = 0,
)

class AiClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun normalizeAndValidateBaseUrl(rawUrl: String, provider: AiProvider): Result<String> {
        val candidate = rawUrl.trim().ifBlank { provider.defaultBaseUrl }
        val withSlash = if (candidate.endsWith("/")) candidate else "$candidate/"
        return runCatching {
            val uri = URI(withSlash)
            val scheme = uri.scheme?.lowercase()
            require(scheme == "https" || scheme == "http") {
                "Base URL must start with https:// or http://"
            }
            require(!uri.host.isNullOrBlank()) {
                "Base URL must include a valid hostname"
            }
            withSlash
        }
    }

    private fun buildOkHttpClient(
        maxRetries: Int,
        timeoutSeconds: Long = 180L,
        onRetry: ((RetryEvent) -> Unit)? = null,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // Keep headers and body redacted so API keys never leak to logcat
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("x-goog-api-key")
        }
        return OkHttpClient.Builder()
            .connectTimeout(30L, TimeUnit.SECONDS)
            .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(60L, TimeUnit.SECONDS)
            .addInterceptor(
                RetryInterceptor(
                    maxRetries = maxRetries.coerceIn(0, 6),
                    onRetry = onRetry,
                )
            )
            .addInterceptor(logging)
            .build()
    }

    private fun buildRetrofit(
        baseUrl: String,
        maxRetries: Int,
        timeoutSeconds: Long = 180L,
        onRetry: ((RetryEvent) -> Unit)? = null,
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(buildOkHttpClient(maxRetries, timeoutSeconds, onRetry))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    suspend fun executePrompt(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String,
        modelName: String,
        systemPrompt: String,
        mainPrompt: String,
        maxRetries: Int,
        onRetry: ((RetryEvent) -> Unit)? = null,
    ): Result<AiExecutionResult> {
        val cleanUrl = normalizeAndValidateBaseUrl(baseUrl, provider)
            .getOrElse { return Result.failure(it) }
        val cleanModel = modelName.trim().ifBlank { provider.defaultModel }
        val cleanKey = apiKey.trim()
        if (provider == AiProvider.GEMINI && cleanKey.isEmpty()) {
            return Result.failure(IllegalStateException("Gemini API key is not configured. Open Settings to add it."))
        }
        if (provider == AiProvider.OPENAI_COMPAT && cleanKey.isEmpty() && cleanUrl.contains("api.openai.com")) {
            return Result.failure(IllegalStateException("OpenAI API key is not configured. Open Settings to add it."))
        }

        val startMs = SystemClock.elapsedRealtime()
        return runCatching {
            when (provider) {
                AiProvider.GEMINI -> executeGemini(
                    baseUrl = cleanUrl,
                    apiKey = cleanKey,
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    mainPrompt = mainPrompt,
                    maxRetries = maxRetries,
                    startMs = startMs,
                    onRetry = onRetry,
                )

                AiProvider.OPENAI_COMPAT -> executeOpenAiCompat(
                    baseUrl = cleanUrl,
                    apiKey = cleanKey,
                    model = cleanModel,
                    systemPrompt = systemPrompt,
                    mainPrompt = mainPrompt,
                    maxRetries = maxRetries,
                    startMs = startMs,
                    onRetry = onRetry,
                )
            }
        }
    }

    private suspend fun executeGemini(
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        mainPrompt: String,
        maxRetries: Int,
        startMs: Long,
        onRetry: ((RetryEvent) -> Unit)?,
    ): AiExecutionResult {
        val service = buildRetrofit(baseUrl, maxRetries, onRetry = onRetry)
            .create(GeminiApiService::class.java)
        val request = GeminiGenerateRequest(
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = mainPrompt)),
                )
            ),
            systemInstruction = systemPrompt.trim().takeIf { it.isNotEmpty() }?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            },
        )
        val normalizedModel = model.removePrefix("models/")
        val response = service.generateContent(
            model = normalizedModel,
            apiKey = apiKey,
            request = request,
        )
        val latency = SystemClock.elapsedRealtime() - startMs
        if (!response.isSuccessful) {
            val errBody = response.errorBody()?.string()?.take(360).orEmpty()
            throw IllegalStateException("HTTP ${response.code()}: ${errBody.ifBlank { response.message() }}")
        }
        val body = response.body() ?: throw IllegalStateException("Empty response from Gemini API")
        val text = body.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.mapNotNull { it.text }
            ?.joinToString(separator = "")
            .orEmpty()
        if (text.isBlank()) {
            val finish = body.candidates?.firstOrNull()?.finishReason
            throw IllegalStateException("Model returned empty text (finishReason=${finish ?: "unknown"})")
        }
        val usage = body.usageMetadata
        return AiExecutionResult(
            markdownOutput = text,
            inputTokens = usage?.promptTokenCount ?: 0,
            outputTokens = usage?.candidatesTokenCount ?: 0,
            totalTokens = usage?.totalTokenCount ?: ((usage?.promptTokenCount ?: 0) + (usage?.candidatesTokenCount ?: 0)),
            latencyMs = latency,
            httpStatus = response.code(),
            modelUsed = normalizedModel,
        )
    }

    private suspend fun executeOpenAiCompat(
        baseUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        mainPrompt: String,
        maxRetries: Int,
        startMs: Long,
        onRetry: ((RetryEvent) -> Unit)?,
    ): AiExecutionResult {
        val service = buildRetrofit(baseUrl, maxRetries, onRetry = onRetry)
            .create(OpenAiApiService::class.java)
        val messages = buildList {
            if (systemPrompt.trim().isNotEmpty()) {
                add(OpenAiMessage(role = "system", content = systemPrompt.trim()))
            }
            add(OpenAiMessage(role = "user", content = mainPrompt))
        }
        val authHeader = if (apiKey.isNotEmpty()) "Bearer $apiKey" else "Bearer local"
        val response = service.createChatCompletion(
            authorization = authHeader,
            request = OpenAiChatRequest(
                model = model,
                messages = messages,
            ),
        )
        val latency = SystemClock.elapsedRealtime() - startMs
        if (!response.isSuccessful) {
            val errBody = response.errorBody()?.string()?.take(360).orEmpty()
            throw IllegalStateException("HTTP ${response.code()}: ${errBody.ifBlank { response.message() }}")
        }
        val body = response.body() ?: throw IllegalStateException("Empty response from endpoint")
        val text = body.choices?.firstOrNull()?.message?.content.orEmpty()
        if (text.isBlank()) {
            throw IllegalStateException("Model returned empty message content")
        }
        val usage = body.usage
        return AiExecutionResult(
            markdownOutput = text,
            inputTokens = usage?.promptTokens ?: 0,
            outputTokens = usage?.completionTokens ?: 0,
            totalTokens = usage?.totalTokens ?: ((usage?.promptTokens ?: 0) + (usage?.completionTokens ?: 0)),
            latencyMs = latency,
            httpStatus = response.code(),
            modelUsed = body.model ?: model,
        )
    }

    suspend fun testConnection(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String,
    ): ConnectionTestResult {
        val cleanUrl = normalizeAndValidateBaseUrl(baseUrl, provider).getOrElse {
            return ConnectionTestResult(
                success = false,
                latencyMs = 0L,
                httpStatus = null,
                message = it.message ?: "Invalid Base URL",
            )
        }
        val cleanKey = apiKey.trim()
        if (provider == AiProvider.GEMINI && cleanKey.isEmpty()) {
            return ConnectionTestResult(
                success = false,
                latencyMs = 0L,
                httpStatus = null,
                message = "Enter a Gemini API key first.",
            )
        }
        val startMs = SystemClock.elapsedRealtime()
        return runCatching {
            val retrofit = buildRetrofit(cleanUrl, maxRetries = 0, timeoutSeconds = 20L)
            when (provider) {
                AiProvider.GEMINI -> {
                    val res = retrofit.create(GeminiApiService::class.java).listModels(cleanKey)
                    val latency = SystemClock.elapsedRealtime() - startMs
                    if (res.isSuccessful) {
                        val count = res.body()?.models?.size ?: 0
                        ConnectionTestResult(
                            success = true,
                            latencyMs = latency,
                            httpStatus = res.code(),
                            message = "Connected! Discovered $count Gemini models.",
                            discoveredModelCount = count,
                        )
                    } else {
                        val err = res.errorBody()?.string()?.take(200).orEmpty()
                        ConnectionTestResult(
                            success = false,
                            latencyMs = latency,
                            httpStatus = res.code(),
                            message = "HTTP ${res.code()}: ${err.ifBlank { res.message() }}",
                        )
                    }
                }

                AiProvider.OPENAI_COMPAT -> {
                    val auth = if (cleanKey.isNotEmpty()) "Bearer $cleanKey" else "Bearer local"
                    val res = retrofit.create(OpenAiApiService::class.java).listModels(auth)
                    val latency = SystemClock.elapsedRealtime() - startMs
                    if (res.isSuccessful) {
                        val count = res.body()?.data?.size ?: 0
                        ConnectionTestResult(
                            success = true,
                            latencyMs = latency,
                            httpStatus = res.code(),
                            message = "Connected! Endpoint returned $count models.",
                            discoveredModelCount = count,
                        )
                    } else {
                        val err = res.errorBody()?.string()?.take(200).orEmpty()
                        ConnectionTestResult(
                            success = false,
                            latencyMs = latency,
                            httpStatus = res.code(),
                            message = "HTTP ${res.code()}: ${err.ifBlank { res.message() }}",
                        )
                    }
                }
            }
        }.getOrElse { ex ->
            ConnectionTestResult(
                success = false,
                latencyMs = SystemClock.elapsedRealtime() - startMs,
                httpStatus = null,
                message = ex.message ?: "Connection failed",
            )
        }
    }
}
