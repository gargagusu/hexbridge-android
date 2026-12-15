package com.gargagusu.hexbridge.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gargagusu.hexbridge.ai.AiSettingsStore
import com.gargagusu.hexbridge.ai.LolCoachAiService
import com.gargagusu.hexbridge.ai.MSG_MISSING_API_KEY
import com.gargagusu.hexbridge.ai.MSG_WAITING_FOR_LCU_DATA
import com.gargagusu.hexbridge.ai.MissingApiKeyException
import com.gargagusu.hexbridge.ai.MissingLcuDataException
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.ChampionSelectUiState
import com.gargagusu.hexbridge.model.LiveCoachUiState
import com.gargagusu.hexbridge.model.LobbyUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val TAG = "LiveCoachViewModel"

/**
 * Lobi ve Şampiyon Seçimi (ChampSelect) aşamaları için kayıtlı API ayarlarıyla
 * gerçek LCU verisine dayalı Yapay Zekâ koçluk analizini yönetir.
 */
class LiveCoachViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = AiSettingsStore(application)
    private val coachAiService = LolCoachAiService(configProvider = { settingsStore.load() })

    private val _uiState = MutableStateFlow<LiveCoachUiState>(LiveCoachUiState.Idle)
    val uiState: StateFlow<LiveCoachUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun requestLiveAnalysis(
        isBridgeConnected: Boolean,
        lobbyState: LobbyUiState,
        champSelectState: ChampionSelectUiState,
    ) {
        activeJob?.cancel()

        // 1. Kayıtlı API anahtarı kontrolü — boşsa kesinlikle istek atma
        val savedConfig = settingsStore.load()
        if (!savedConfig.isConfigured) {
            _uiState.value = LiveCoachUiState.MissingApiKey(MSG_MISSING_API_KEY)
            return
        }

        // 2. Canlı LCU bağlantısı ve aktif lobi / şampiyon seçimi verisi kontrolü
        val hasChampSelectData = champSelectState.phase != ChampionSelectPhase.IDLE &&
            (champSelectState.blueTeam.isNotEmpty() ||
                champSelectState.redTeam.isNotEmpty() ||
                champSelectState.myRole != null ||
                champSelectState.blueBans.isNotEmpty() ||
                champSelectState.redBans.isNotEmpty())
        val hasLobbyData = lobbyState.isLobbyActive && lobbyState.occupiedSlotCount > 0

        if (!isBridgeConnected || (!hasChampSelectData && !hasLobbyData)) {
            _uiState.value = LiveCoachUiState.WaitingForLcuData(MSG_WAITING_FOR_LCU_DATA)
            return
        }

        val phaseLabel = if (hasChampSelectData) "Şampiyon Seçimi" else "Lobi"
        _uiState.value = LiveCoachUiState.Loading(phaseLabelTr = phaseLabel)

        activeJob = viewModelScope.launch {
            try {
                val result = coachAiService.analyzeLiveLobbyOrChampSelect(
                    isBridgeConnected = isBridgeConnected,
                    lobbyState = lobbyState,
                    champSelectState = champSelectState,
                )
                _uiState.value = LiveCoachUiState.Success(
                    phaseLabelTr = result.phaseLabelTr,
                    responseText = result.responseText,
                    modelUsed = result.modelUsed,
                )
            } catch (e: MissingApiKeyException) {
                _uiState.value = LiveCoachUiState.MissingApiKey(e.message ?: MSG_MISSING_API_KEY)
            } catch (e: MissingLcuDataException) {
                _uiState.value = LiveCoachUiState.WaitingForLcuData(e.message ?: MSG_WAITING_FOR_LCU_DATA)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UnknownHostException) {
                _uiState.value = LiveCoachUiState.Error(
                    "Ağ hatası: Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edin."
                )
            } catch (e: SocketTimeoutException) {
                _uiState.value = LiveCoachUiState.Error(
                    "İstek zaman aşımına uğradı. Lütfen tekrar deneyin."
                )
            } catch (e: Exception) {
                Log.e(TAG, "Live AI coaching request failed", e)
                _uiState.value = LiveCoachUiState.Error(
                    e.localizedMessage ?: "Koçluk analizi alınırken beklenmeyen bir hata oluştu."
                )
            }
        }
    }

    fun clearState() {
        activeJob?.cancel()
        _uiState.value = LiveCoachUiState.Idle
    }
}
