package com.gargagusu.hexbridge.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gargagusu.hexbridge.ai.AiSettingsStore
import com.gargagusu.hexbridge.ai.LolCoachAiService
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.CoachAnalysisUiState
import com.gargagusu.hexbridge.model.CoachQaMessage
import com.gargagusu.hexbridge.model.CoachQaUiState
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PostGameViewModel"

data class PostGameAndHistoryUiState(
    val activePostGameMatch: PostGameMatchRecord? = null,
    val matchHistory: List<PostGameMatchRecord> = emptyList(),
    val selectedHistoryMatch: PostGameMatchRecord? = null,
    val focusedCoachMatch: PostGameMatchRecord? = null,
    val isFocusedMatchFromEndOfGame: Boolean = false,
    val hasUnreadEndOfGameMatch: Boolean = false,
    val pendingEndOfGameFocus: Boolean = false,
    val lcuConnected: Boolean = false,
    val isLoadingHistory: Boolean = false,
    val historyErrorTr: String? = null,
    val ddragonVersion: String = DDragonUrlProvider.FALLBACK_VERSION,
    val coachStatesByMatchId: Map<String, CoachAnalysisUiState> = emptyMap(),
    val qaMessagesByMatchId: Map<String, List<CoachQaMessage>> = emptyMap(),
    val qaStateByMatchId: Map<String, CoachQaUiState> = emptyMap(),
) {
    val isPostGameOpen: Boolean
        get() = activePostGameMatch != null
}

/**
 * Oyun Sonu (`POST_GAME`), Geçmiş Maçlar (`lol-match-history`) ve kullanıcının kendi API anahtarıyla
 * yapılandırdığı Yapay Zeka LoL Koçu analiz durumlarını yönetir.
 * Yalnızca PC Köprüsü üzerinden gelen gerçek LCU maç verilerini işler.
 */
class PostGameViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val settingsStore = AiSettingsStore(application)
    private val coachAiService = LolCoachAiService(configProvider = { settingsStore.load() })

    private val _uiState = MutableStateFlow(PostGameAndHistoryUiState())
    val uiState: StateFlow<PostGameAndHistoryUiState> = _uiState.asStateFlow()

    private val analysisJobs = mutableMapOf<String, Job>()
    private val qaJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            runCatching { DDragonUrlProvider.fetchLatestVersionOnce() }
                .onSuccess { result ->
                    _uiState.update { it.copy(ddragonVersion = result.version) }
                }
        }
    }

    fun setLcuConnected(connected: Boolean) {
        _uiState.update {
            it.copy(
                lcuConnected = connected,
                isLoadingHistory = if (!connected) false else it.isLoadingHistory,
            )
        }
    }

    fun setHistoryLoading(loading: Boolean) {
        _uiState.update {
            it.copy(
                isLoadingHistory = loading,
                historyErrorTr = if (loading) null else it.historyErrorTr,
            )
        }
    }

    fun setHistoryError(message: String) {
        _uiState.update {
            it.copy(
                isLoadingHistory = false,
                historyErrorTr = message,
            )
        }
    }

    /**
     * LCU durumu `PreEndOfGame` / `EndOfGame` veya `MATCH_ENDED` sinyali aldığında
     * sıradaki yeni maç kaydının otomatik olarak Koç / Maç Analizi ekranına odaklanmasını işaretler.
     */
    fun markEndOfGamePending() {
        _uiState.update { it.copy(pendingEndOfGameFocus = true) }
    }

    fun clearUnreadEndOfGameBadge() {
        _uiState.update { it.copy(hasUnreadEndOfGameMatch = false) }
    }

    /**
     * PC Köprüsünden gelen gerçek LCU maç geçmişi listesini uygular.
     * Yeni tamamlanmış bir maç (`EndOfGame`) yakalandıysa onu Koç ekranına odaklar ve geri döndürür.
     */
    fun applyLiveLcuMatchHistory(matches: List<PostGameMatchRecord>): PostGameMatchRecord? {
        val prevState = _uiState.value
        val previousIds = prevState.matchHistory.map { it.matchId }.toSet()
        val incomingIds = matches.map { it.matchId }.toSet()
        val merged = matches + prevState.matchHistory.filter { it.matchId !in incomingIds }
        val newest = merged.firstOrNull()

        val isBrandNewMatch = newest != null &&
            previousIds.isNotEmpty() &&
            newest.matchId !in previousIds
        val shouldFocusAsEndOfGame = newest != null &&
            (prevState.pendingEndOfGameFocus || isBrandNewMatch)

        val nextFocused = when {
            shouldFocusAsEndOfGame -> newest
            prevState.focusedCoachMatch != null -> merged.firstOrNull {
                it.matchId == prevState.focusedCoachMatch.matchId
            } ?: prevState.focusedCoachMatch
            else -> newest
        }

        _uiState.update { state ->
            state.copy(
                lcuConnected = true,
                isLoadingHistory = false,
                historyErrorTr = null,
                matchHistory = merged,
                focusedCoachMatch = nextFocused,
                isFocusedMatchFromEndOfGame = if (shouldFocusAsEndOfGame) true else state.isFocusedMatchFromEndOfGame,
                hasUnreadEndOfGameMatch = if (shouldFocusAsEndOfGame) true else state.hasUnreadEndOfGameMatch,
                pendingEndOfGameFocus = false,
            )
        }

        if (shouldFocusAsEndOfGame && newest != null) {
            analyzeMatchIfNeeded(newest, forceRefresh = false)
            return newest
        }
        return null
    }

    /**
     * Geçmiş sekmesindeki bir maçın "Analiz Et" butonundan veya Koç ekranındaki maç seçiciden
     * ilgili maçı ayrı Koç / Maç Analizi ekranına aktarır ve analizi başlatır.
     */
    fun focusMatchForCoachAnalysis(
        match: PostGameMatchRecord,
        forceRefresh: Boolean = false,
    ) {
        _uiState.update { state ->
            state.copy(
                focusedCoachMatch = match,
                isFocusedMatchFromEndOfGame = false,
                hasUnreadEndOfGameMatch = false,
                selectedHistoryMatch = null,
            )
        }
        analyzeMatchIfNeeded(match, forceRefresh = forceRefresh)
    }

    fun openPostGame(match: PostGameMatchRecord) {
        _uiState.update { state ->
            state.copy(
                activePostGameMatch = match,
                focusedCoachMatch = match,
                isFocusedMatchFromEndOfGame = true,
                selectedHistoryMatch = null,
            )
        }
        analyzeMatchIfNeeded(match, forceRefresh = false)
    }

    /**
     * Oyun Sonu ekranından "Lobiye Dön" basıldığında maçı Geçmiş Maçlar listesine kaydeder ve ekranı kapatır.
     */
    fun returnToLobbyAndArchiveMatch(): String {
        val finished = _uiState.value.activePostGameMatch
        _uiState.update { state ->
            val updatedHistory = if (finished != null) {
                val filtered = state.matchHistory.filterNot { it.matchId == finished.matchId }
                listOf(finished) + filtered
            } else {
                state.matchHistory
            }
            state.copy(
                activePostGameMatch = null,
                matchHistory = updatedHistory,
                focusedCoachMatch = finished ?: state.focusedCoachMatch,
            )
        }
        val matchIdLog = finished?.matchId ?: "YOK"
        return """{"yon":"GIDEN","olay":"POST_GAME_CLOSED","sonraki":"LOBBY","gecmiseEklendi":"$matchIdLog"}"""
    }

    fun closePostGameWithoutArchiving() {
        _uiState.update { it.copy(activePostGameMatch = null) }
    }

    fun openHistoryMatchDetail(match: PostGameMatchRecord) {
        _uiState.update { it.copy(selectedHistoryMatch = match) }
    }

    fun closeHistoryMatchDetail() {
        _uiState.update { it.copy(selectedHistoryMatch = null) }
    }

    fun reanalyzeMatch(match: PostGameMatchRecord): String {
        analyzeMatchIfNeeded(match, forceRefresh = true)
        return """{"yon":"GIDEN","olay":"AI_COACH_REANALYZE","macId":"${match.matchId}","sampiyon":"${match.localPlayer.championNameTr}"}"""
    }

    private fun analyzeMatchIfNeeded(match: PostGameMatchRecord, forceRefresh: Boolean) {
        val currentState = _uiState.value.coachStatesByMatchId[match.matchId]
        if (!forceRefresh && (currentState is CoachAnalysisUiState.Success || currentState is CoachAnalysisUiState.Loading)) {
            return
        }

        analysisJobs[match.matchId]?.cancel()

        // 1. Kayıtlı API anahtarı kontrolü — boşsa istek atma
        if (!settingsStore.load().isConfigured) {
            _uiState.update { state ->
                state.copy(
                    coachStatesByMatchId = state.coachStatesByMatchId + (
                        match.matchId to CoachAnalysisUiState.MissingApiKey(com.gargagusu.hexbridge.ai.MSG_MISSING_API_KEY)
                    ),
                )
            }
            return
        }

        // 2. Gerçek maç verisi kontrolü — boşsa istek atma
        if (match.participants.isEmpty()) {
            _uiState.update { state ->
                state.copy(
                    coachStatesByMatchId = state.coachStatesByMatchId + (
                        match.matchId to CoachAnalysisUiState.WaitingForLcuData(com.gargagusu.hexbridge.ai.MSG_WAITING_FOR_LCU_DATA)
                    ),
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                coachStatesByMatchId = state.coachStatesByMatchId + (match.matchId to CoachAnalysisUiState.Loading),
            )
        }

        analysisJobs[match.matchId] = viewModelScope.launch {
            try {
                val analysis = coachAiService.analyzeMatch(match)
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.Success(analysis)
                        ),
                    )
                }
            } catch (e: com.gargagusu.hexbridge.ai.MissingApiKeyException) {
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.MissingApiKey(
                                e.message ?: com.gargagusu.hexbridge.ai.MSG_MISSING_API_KEY
                            )
                        ),
                    )
                }
            } catch (e: com.gargagusu.hexbridge.ai.MissingLcuDataException) {
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.WaitingForLcuData(
                                e.message ?: com.gargagusu.hexbridge.ai.MSG_WAITING_FOR_LCU_DATA
                            )
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach analysis timed out for ${match.matchId}", e)
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.Error(
                                "HexBridge Yapay Zeka Koçu yanıt süresi doldu. Lütfen tekrar dene."
                            )
                        ),
                    )
                }
            } catch (e: java.net.UnknownHostException) {
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.Error(
                                "Ağ hatası: Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edin."
                            )
                        ),
                    )
                }
            } catch (e: java.net.SocketTimeoutException) {
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.Error(
                                "İstek zaman aşımına uğradı. Lütfen tekrar deneyin."
                            )
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach analysis failed for ${match.matchId}", e)
                _uiState.update { state ->
                    state.copy(
                        coachStatesByMatchId = state.coachStatesByMatchId + (
                            match.matchId to CoachAnalysisUiState.Error(
                                e.localizedMessage ?: "HexBridge Yapay Zeka Koçu analizi alınamadı."
                            )
                        ),
                    )
                }
            }
        }
    }

    fun askCoachQuestion(match: PostGameMatchRecord, rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isEmpty()) return

        qaJobs[match.matchId]?.cancel()

        if (!settingsStore.load().isConfigured) {
            _uiState.update { state ->
                state.copy(
                    coachStatesByMatchId = state.coachStatesByMatchId + (
                        match.matchId to CoachAnalysisUiState.MissingApiKey(com.gargagusu.hexbridge.ai.MSG_MISSING_API_KEY)
                    ),
                    qaStateByMatchId = state.qaStateByMatchId + (
                        match.matchId to CoachQaUiState.Error(com.gargagusu.hexbridge.ai.MSG_MISSING_API_KEY)
                    ),
                )
            }
            return
        }

        if (match.participants.isEmpty()) {
            _uiState.update { state ->
                state.copy(
                    qaStateByMatchId = state.qaStateByMatchId + (
                        match.matchId to CoachQaUiState.Error(com.gargagusu.hexbridge.ai.MSG_WAITING_FOR_LCU_DATA)
                    ),
                )
            }
            return
        }

        val userMsg = CoachQaMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = question,
        )

        _uiState.update { state ->
            val currentList = state.qaMessagesByMatchId[match.matchId].orEmpty()
            state.copy(
                qaMessagesByMatchId = state.qaMessagesByMatchId + (match.matchId to (currentList + userMsg)),
                qaStateByMatchId = state.qaStateByMatchId + (match.matchId to CoachQaUiState.Loading),
            )
        }

        qaJobs[match.matchId] = viewModelScope.launch {
            try {
                val fullReply = coachAiService.askCoachQuestionStream(
                    match = match,
                    question = question,
                    onDeltaAccumulated = { partial ->
                        _uiState.update { state ->
                            state.copy(
                                qaStateByMatchId = state.qaStateByMatchId + (
                                    match.matchId to CoachQaUiState.Streaming(partial)
                                ),
                            )
                        }
                    },
                )

                if (fullReply.isNotBlank()) {
                    val coachMsg = CoachQaMessage(
                        id = "c_${System.currentTimeMillis()}",
                        isUser = false,
                        text = fullReply.trim(),
                    )
                    _uiState.update { state ->
                        val updated = state.qaMessagesByMatchId[match.matchId].orEmpty() + coachMsg
                        state.copy(
                            qaMessagesByMatchId = state.qaMessagesByMatchId + (match.matchId to updated),
                            qaStateByMatchId = state.qaStateByMatchId + (match.matchId to CoachQaUiState.Idle),
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            qaStateByMatchId = state.qaStateByMatchId + (
                                match.matchId to CoachQaUiState.Error("Koç boş yanıt döndürdü.")
                            ),
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach Q&A timed out for ${match.matchId}", e)
                _uiState.update { state ->
                    state.copy(
                        qaStateByMatchId = state.qaStateByMatchId + (
                            match.matchId to CoachQaUiState.Error("Yanıt süresi doldu. Lütfen tekrar sor.")
                        ),
                    )
                }
            } catch (e: java.net.UnknownHostException) {
                _uiState.update { state ->
                    state.copy(
                        qaStateByMatchId = state.qaStateByMatchId + (
                            match.matchId to CoachQaUiState.Error("Ağ hatası: Sunucuya ulaşılamadı.")
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach Q&A failed for ${match.matchId}", e)
                _uiState.update { state ->
                    state.copy(
                        qaStateByMatchId = state.qaStateByMatchId + (
                            match.matchId to CoachQaUiState.Error(
                                e.localizedMessage ?: "Koç yanıtı alınamadı."
                            )
                        ),
                    )
                }
            }
        }
    }
}
