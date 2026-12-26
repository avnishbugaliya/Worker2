package com.example.data.model

enum class AiProvider(
    val displayName: String,
    val shortLabel: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
) {
    GEMINI(
        displayName = "Gemini API",
        shortLabel = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-2.5-flash-lite",
        ),
    ),
    OPENAI_COMPAT(
        displayName = "OpenAI-Compatible API",
        shortLabel = "OpenAI Compat",
        defaultBaseUrl = "https://api.openai.com/v1/",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "o4-mini",
            "llama-3.3-70b-versatile",
        ),
    );

    companion object {
        fun fromName(name: String): AiProvider =
            entries.firstOrNull { it.name == name } ?: GEMINI
    }
}

enum class TaskStatus(val label: String) {
    QUEUED("Queued"),
    WAKING_UP("Waking Up"),
    RUNNING("Running"),
    RETRYING("Retrying"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    PAUSED("Paused");

    val isActive: Boolean
        get() = this == WAKING_UP || this == RUNNING || this == RETRYING

    companion object {
        fun fromName(name: String): TaskStatus =
            entries.firstOrNull { it.name == name } ?: QUEUED
    }
}
