package com.gargagusu.hexbridge.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gargagusu.hexbridge.ai.AiApiConfig
import com.gargagusu.hexbridge.ai.AiConnectionTestState
import com.gargagusu.hexbridge.ai.AiProvider
import com.gargagusu.hexbridge.ai.AiSettingsStore
import com.gargagusu.hexbridge.ai.LolCoachAiService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiSettingsUiState(
    val provider: AiProvider = AiProvider.GEMINI,
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val apiKey: String = "",
    val hasSavedKey: Boolean = false,
    val saveFeedbackTr: String? = null,
    val testState: AiConnectionTestState = AiConnectionTestState.Idle,
)

class AiSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = AiSettingsStore(application)
    private val aiService = LolCoachAiService(configProvider = { settingsStore.load() })

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<AiSettingsUiState> = _uiState.asStateFlow()

    private var testJob: Job? = null

    private fun loadInitialState(): AiSettingsUiState {
        val saved = settingsStore.load()
        return AiSettingsUiState(
            provider = saved.provider,
            modelName = saved.modelName,
            apiKey = saved.apiKey,
            hasSavedKey = saved.isConfigured,
        )
    }

    fun onProviderSelected(provider: AiProvider) {
        _uiState.update { state ->
            state.copy(
                provider = provider,
                modelName = provider.defaultModel,
                saveFeedbackTr = null,
                testState = AiConnectionTestState.Idle,
            )
        }
    }

    fun onModelNameChanged(model: String) {
        _uiState.update { state ->
            state.copy(
                modelName = model,
                saveFeedbackTr = null,
            )
        }
    }

    fun onApiKeyChanged(key: String) {
        _uiState.update { state ->
            state.copy(
                apiKey = key,
                saveFeedbackTr = null,
            )
        }
    }

    fun saveSettings() {
        val current = _uiState.value
        val effectiveModel = current.modelName.trim().ifBlank { current.provider.defaultModel }
        val cleanKey = current.apiKey.trim()
        val config = AiApiConfig(
            provider = current.provider,
            modelName = effectiveModel,
            apiKey = cleanKey,
        )
        settingsStore.save(config)
        _uiState.update { state ->
            state.copy(
                modelName = effectiveModel,
                apiKey = cleanKey,
                hasSavedKey = config.isConfigured,
                saveFeedbackTr = "Ayarlar kaydedildi",
            )
        }
    }

    fun testConnection() {
        testJob?.cancel()
        val current = _uiState.value
        val config = AiApiConfig(
            provider = current.provider,
            modelName = current.modelName.trim().ifBlank { current.provider.defaultModel },
            apiKey = current.apiKey.trim(),
        )
        _uiState.update { it.copy(testState = AiConnectionTestState.Testing) }
        testJob = viewModelScope.launch {
            val result = aiService.testConnection(config)
            _uiState.update { it.copy(testState = result) }
        }
    }
}
