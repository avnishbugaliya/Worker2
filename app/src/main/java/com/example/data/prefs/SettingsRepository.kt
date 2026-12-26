package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.chronoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chronoprompt_settings"
)

data class ApiSettings(
    val geminiApiKey: String = "",
    val geminiBaseUrl: String = AiProvider.GEMINI.defaultBaseUrl,
    val geminiDefaultModel: String = AiProvider.GEMINI.defaultModel,
    val openAiApiKey: String = "",
    val openAiBaseUrl: String = AiProvider.OPENAI_COMPAT.defaultBaseUrl,
    val openAiDefaultModel: String = AiProvider.OPENAI_COMPAT.defaultModel,
    val defaultMaxRetries: Int = 3,
    val silentMorningNotification: Boolean = true,
    val wakeLockTimeoutMinutes: Int = 5,
    val lastSelectedProvider: AiProvider = AiProvider.GEMINI,
    val permissionsOnboardingSeen: Boolean = false,
) {
    fun apiKeyFor(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI -> geminiApiKey
        AiProvider.OPENAI_COMPAT -> openAiApiKey
    }

    fun baseUrlFor(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI -> geminiBaseUrl.ifBlank { AiProvider.GEMINI.defaultBaseUrl }
        AiProvider.OPENAI_COMPAT -> openAiBaseUrl.ifBlank { AiProvider.OPENAI_COMPAT.defaultBaseUrl }
    }

    fun defaultModelFor(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI -> geminiDefaultModel.ifBlank { AiProvider.GEMINI.defaultModel }
        AiProvider.OPENAI_COMPAT -> openAiDefaultModel.ifBlank { AiProvider.OPENAI_COMPAT.defaultModel }
    }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val GEMINI_KEY_ENC = stringPreferencesKey("gemini_api_key_enc")
        val GEMINI_BASE_URL = stringPreferencesKey("gemini_base_url")
        val GEMINI_MODEL = stringPreferencesKey("gemini_default_model")
        val OPENAI_KEY_ENC = stringPreferencesKey("openai_api_key_enc")
        val OPENAI_BASE_URL = stringPreferencesKey("openai_base_url")
        val OPENAI_MODEL = stringPreferencesKey("openai_default_model")
        val DEFAULT_MAX_RETRIES = intPreferencesKey("default_max_retries")
        val SILENT_NOTIFICATION = booleanPreferencesKey("silent_morning_notification")
        val WAKELOCK_TIMEOUT_MIN = intPreferencesKey("wakelock_timeout_minutes")
        val LAST_PROVIDER = stringPreferencesKey("last_selected_provider")
        val ONBOARDING_SEEN = booleanPreferencesKey("permissions_onboarding_seen")
    }

    val settings: Flow<ApiSettings> = context.chronoDataStore.data.map { prefs ->
        ApiSettings(
            geminiApiKey = prefs[Keys.GEMINI_KEY_ENC]?.let { CryptoManager.decrypt(it) }.orEmpty(),
            geminiBaseUrl = prefs[Keys.GEMINI_BASE_URL].orEmpty()
                .ifBlank { AiProvider.GEMINI.defaultBaseUrl },
            geminiDefaultModel = prefs[Keys.GEMINI_MODEL].orEmpty()
                .ifBlank { AiProvider.GEMINI.defaultModel },
            openAiApiKey = prefs[Keys.OPENAI_KEY_ENC]?.let { CryptoManager.decrypt(it) }.orEmpty(),
            openAiBaseUrl = prefs[Keys.OPENAI_BASE_URL].orEmpty()
                .ifBlank { AiProvider.OPENAI_COMPAT.defaultBaseUrl },
            openAiDefaultModel = prefs[Keys.OPENAI_MODEL].orEmpty()
                .ifBlank { AiProvider.OPENAI_COMPAT.defaultModel },
            defaultMaxRetries = (prefs[Keys.DEFAULT_MAX_RETRIES] ?: 3).coerceIn(0, 6),
            silentMorningNotification = prefs[Keys.SILENT_NOTIFICATION] ?: true,
            wakeLockTimeoutMinutes = (prefs[Keys.WAKELOCK_TIMEOUT_MIN] ?: 5).coerceIn(1, 10),
            lastSelectedProvider = AiProvider.fromName(
                prefs[Keys.LAST_PROVIDER] ?: AiProvider.GEMINI.name
            ),
            permissionsOnboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
        )
    }

    suspend fun getCurrentSettings(): ApiSettings = settings.first()

    suspend fun saveProviderConfig(
        provider: AiProvider,
        apiKey: String,
        baseUrl: String,
        defaultModel: String,
    ) {
        val trimmedKey = apiKey.trim()
        val encrypted = if (trimmedKey.isNotEmpty()) CryptoManager.encrypt(trimmedKey) else ""
        context.chronoDataStore.edit { prefs ->
            when (provider) {
                AiProvider.GEMINI -> {
                    prefs[Keys.GEMINI_KEY_ENC] = encrypted
                    prefs[Keys.GEMINI_BASE_URL] = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
                    prefs[Keys.GEMINI_MODEL] = defaultModel.trim().ifBlank { provider.defaultModel }
                }

                AiProvider.OPENAI_COMPAT -> {
                    prefs[Keys.OPENAI_KEY_ENC] = encrypted
                    prefs[Keys.OPENAI_BASE_URL] = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
                    prefs[Keys.OPENAI_MODEL] = defaultModel.trim().ifBlank { provider.defaultModel }
                }
            }
            prefs[Keys.LAST_PROVIDER] = provider.name
        }
    }

    suspend fun updateEngineSettings(
        defaultMaxRetries: Int,
        silentMorningNotification: Boolean,
        wakeLockTimeoutMinutes: Int,
    ) {
        context.chronoDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_MAX_RETRIES] = defaultMaxRetries.coerceIn(0, 6)
            prefs[Keys.SILENT_NOTIFICATION] = silentMorningNotification
            prefs[Keys.WAKELOCK_TIMEOUT_MIN] = wakeLockTimeoutMinutes.coerceIn(1, 10)
        }
    }

    suspend fun markOnboardingSeen() {
        context.chronoDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_SEEN] = true
        }
    }
}
