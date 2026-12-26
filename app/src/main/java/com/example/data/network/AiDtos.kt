package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Gemini REST API DTOs ---

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    val contents: List<GeminiContent>,
    @Json(name = "system_instruction") val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>,
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Double? = null,
    val maxOutputTokens: Int? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    val candidates: List<GeminiCandidate>? = null,
    val usageMetadata: GeminiUsageMetadata? = null,
    val error: GeminiErrorBody? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiUsageMetadata(
    val promptTokenCount: Int? = null,
    val candidatesTokenCount: Int? = null,
    val totalTokenCount: Int? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiErrorBody(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiModelsResponse(
    val models: List<GeminiModelInfo>? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiModelInfo(
    val name: String? = null,
    val displayName: String? = null,
)

// --- OpenAI-Compatible API DTOs ---

@JsonClass(generateAdapter = true)
data class OpenAiChatRequest(
    val model: String,
    val messages: List<OpenAiMessage>,
    val temperature: Double? = null,
)

@JsonClass(generateAdapter = true)
data class OpenAiMessage(
    val role: String,
    val content: String,
)

@JsonClass(generateAdapter = true)
data class OpenAiChatResponse(
    val id: String? = null,
    val model: String? = null,
    val choices: List<OpenAiChoice>? = null,
    val usage: OpenAiUsage? = null,
    val error: OpenAiError? = null,
)

@JsonClass(generateAdapter = true)
data class OpenAiChoice(
    val index: Int? = null,
    val message: OpenAiMessage? = null,
    @Json(name = "finish_reason") val finishReason: String? = null,
)

@JsonClass(generateAdapter = true)
data class OpenAiUsage(
    @Json(name = "prompt_tokens") val promptTokens: Int? = null,
    @Json(name = "completion_tokens") val completionTokens: Int? = null,
    @Json(name = "total_tokens") val totalTokens: Int? = null,
)

@JsonClass(generateAdapter = true)
data class OpenAiError(
    val message: String? = null,
    val type: String? = null,
    val code: String? = null,
)

@JsonClass(generateAdapter = true)
data class OpenAiModelsResponse(
    val data: List<OpenAiModelItem>? = null,
)

@JsonClass(generateAdapter = true)
data class OpenAiModelItem(
    val id: String? = null,
)
