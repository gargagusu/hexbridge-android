package com.gargagusu.hexbridge.ai

import android.content.Context

/**
 * Kullanıcının kendi API anahtarıyla bağlanabileceği desteklenen Yapay Zekâ sağlayıcıları.
 */
enum class AiProvider(
    val id: String,
    val displayName: String,
    val defaultModel: String,
    val chatEndpoint: String,
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        chatEndpoint = "https://generativelanguage.googleapis.com/v1beta/models",
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        chatEndpoint = "https://api.openai.com/v1/chat/completions",
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        defaultModel = "deepseek-chat",
        chatEndpoint = "https://api.deepseek.com/v1/chat/completions",
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultModel = "deepseek/deepseek-r1:free",
        chatEndpoint = "https://openrouter.ai/api/v1/chat/completions",
    );

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GEMINI
    }
}

data class AiApiConfig(
    val provider: AiProvider = AiProvider.GEMINI,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val apiKey: String = "",
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && modelName.isNotBlank()
}

sealed interface AiConnectionTestState {
    data object Idle : AiConnectionTestState
    data object Testing : AiConnectionTestState
    data class Success(val detailTr: String) : AiConnectionTestState
    data class Error(val httpCode: Int?, val messageTr: String) : AiConnectionTestState
}

/**
 * Sağlayıcı, model adı ve kullanıcı API anahtarını cihazda kalıcı olarak saklar
 * (Android SharedPreferences — uygulama kapansa da değerler otomatik geri yüklenir).
 */
class AiSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): AiApiConfig {
        val provider = AiProvider.fromId(prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.id))
        val savedModel = prefs.getString(KEY_MODEL, null)?.trim().orEmpty()
        val model = savedModel.ifBlank { provider.defaultModel }
        val apiKey = prefs.getString(KEY_API_KEY, "").orEmpty()
        return AiApiConfig(
            provider = provider,
            modelName = model,
            apiKey = apiKey,
        )
    }

    fun save(config: AiApiConfig) {
        val effectiveModel = config.modelName.trim().ifBlank { config.provider.defaultModel }
        prefs.edit()
            .putString(KEY_PROVIDER, config.provider.id)
            .putString(KEY_MODEL, effectiveModel)
            .putString(KEY_API_KEY, config.apiKey.trim())
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "lol_ai_api_settings_store"
        const val KEY_PROVIDER = "ai_provider"
        const val KEY_MODEL = "ai_model_name"
        const val KEY_API_KEY = "ai_api_key"
    }
}
