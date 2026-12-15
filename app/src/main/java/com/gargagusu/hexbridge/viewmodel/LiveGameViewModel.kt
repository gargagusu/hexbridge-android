package com.gargagusu.hexbridge.viewmodel

import androidx.lifecycle.ViewModel
import com.gargagusu.hexbridge.data.EnemyThreatAnalyzer
import com.gargagusu.hexbridge.model.LiveGameSnapshot
import com.gargagusu.hexbridge.model.LiveGameUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Oyun İçi (InProgress / Reconnect) Canlı Takip görünümünün durumunu yöneten ViewModel.
 * - `phase == InProgress` (veya `Reconnect`) geldiğinde Canlı Maç Takip modunu otomatik açar.
 * - `EndOfGame`, `PreEndOfGame`, `None`, `Lobby` vb. fazlarda otomatik normal Lobi görünümüne döner.
 * - Port 2999 verisi henüz gelmediyse veya köprü kapalıysa çökmeden güvenli bekleme durumunu korur.
 */
class LiveGameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LiveGameUiState())
    val uiState: StateFlow<LiveGameUiState> = _uiState.asStateFlow()

    fun setBridgeConnected(connected: Boolean) {
        _uiState.update { current ->
            if (!connected) {
                current.copy(
                    isBridgeConnected = false,
                    isRefreshing = false,
                    statusNoticeTr = if (current.isInProgress) {
                        "PC Köprüsü bağlantısı bekleniyor…"
                    } else {
                        null
                    },
                )
            } else {
                current.copy(
                    isBridgeConnected = true,
                    statusNoticeTr = null,
                )
            }
        }
    }

    fun updateDDragonVersion(version: String) {
        if (version.isBlank()) return
        _uiState.update { it.copy(ddragonVersion = version) }
    }

    fun onGameflowPhaseChanged(phase: String) {
        val normalized = phase.trim()
        val isNowInGame = normalized.equals("InProgress", ignoreCase = true) ||
            normalized.equals("Reconnect", ignoreCase = true)

        _uiState.update { current ->
            if (isNowInGame) {
                current.copy(
                    isInProgress = true,
                    lcuGameflowPhase = normalized,
                )
            } else {
                // EndOfGame, None, Lobby, Matchmaking, ChampSelect vb. -> canlı maç ekranını kapat
                current.copy(
                    isInProgress = false,
                    lcuGameflowPhase = normalized.ifEmpty { "None" },
                    snapshot = null,
                    threatReport = null,
                    statusNoticeTr = null,
                    isRefreshing = false,
                )
            }
        }
    }

    fun onMatchEnded() {
        _uiState.update { current ->
            current.copy(
                isInProgress = false,
                lcuGameflowPhase = "EndOfGame",
                snapshot = null,
                threatReport = null,
                statusNoticeTr = null,
                isRefreshing = false,
            )
        }
    }

    fun markRefreshing() {
        _uiState.update { it.copy(isRefreshing = true) }
    }

    fun onLiveGameSnapshot(snapshot: LiveGameSnapshot) {
        val threatReport = runCatching { EnemyThreatAnalyzer.analyze(snapshot) }.getOrNull()
        _uiState.update { current ->
            current.copy(
                isInProgress = true,
                snapshot = snapshot,
                threatReport = threatReport,
                statusNoticeTr = null,
                isRefreshing = false,
            )
        }
    }

    fun onLiveGameUnavailable(reasonTr: String?) {
        _uiState.update { current ->
            current.copy(
                isRefreshing = false,
                statusNoticeTr = reasonTr?.trim()?.ifEmpty { null },
            )
        }
    }
}
