package com.gargagusu.hexbridge.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.LcuAvailableQueue
import com.gargagusu.hexbridge.model.LobbyEvent
import com.gargagusu.hexbridge.model.LobbyGameMode
import com.gargagusu.hexbridge.model.LobbySlot
import com.gargagusu.hexbridge.model.LobbyUiState
import com.gargagusu.hexbridge.model.MatchFoundOverlayState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Gerçek PC Köprüsü (LCU Bridge) üzerinden gelen `/lol-lobby/v2/lobby` ve
 * `/lol-gameflow/v1/gameflow-phase` verilerinin tek doğruluk kaynağı olarak
 * Lobi ekranını çift yönlü senkronize eden ViewModel.
 * Bağlantı yokken veya LCU onayı gelmeden sahte lobi/oyuncu/sıra üretmez.
 */
class LobbyViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LobbyUiState())
    val uiState: StateFlow<LobbyUiState> = _uiState.asStateFlow()

    private var searchTimerJob: Job? = null
    private var matchFoundCountdownJob: Job? = null
    private var commandPendingTimeoutJob: Job? = null

    fun onEvent(event: LobbyEvent) {
        when (event) {
            is LobbyEvent.CreateLobby -> handleMarkCommandPending()
            is LobbyEvent.CreateLobbyForQueue -> handleMarkCommandPending()
            LobbyEvent.DisbandOrLeaveLobby -> handleMarkCommandPending()
            is LobbyEvent.SelectGameMode -> handleSelectGameMode(event.gameMode)
            is LobbyEvent.SelectQueue -> handleSelectQueue(event.queue)
            LobbyEvent.RefreshAvailableQueues -> _uiState.update { it.copy(isLoadingQueues = true, queuesErrorTr = null) }
            is LobbyEvent.SyncAvailableQueues -> handleSyncAvailableQueues(event.queues)
            is LobbyEvent.SetAvailableQueuesLoading -> _uiState.update { it.copy(isLoadingQueues = event.loading) }
            is LobbyEvent.SetAvailableQueuesError -> _uiState.update { current ->
                val useFallback = current.availableQueues.isEmpty() || current.isUsingFallbackQueues
                val resolvedQueues = if (useFallback) LobbyUiState.DEFAULT_FALLBACK_QUEUES else current.availableQueues
                val resolvedSelected = current.selectedQueueId?.takeIf { id -> resolvedQueues.any { it.queueId == id } }
                    ?: resolvedQueues.firstOrNull()?.queueId
                    ?: 400
                current.copy(
                    availableQueues = resolvedQueues,
                    selectedQueueId = resolvedSelected,
                    isUsingFallbackQueues = useFallback,
                    isLoadingQueues = false,
                    queuesErrorTr = event.errorTr,
                )
            }
            is LobbyEvent.SetLobbyError -> {
                clearCommandPending()
                _uiState.update { it.copy(lastLobbyErrorTr = event.errorTr) }
            }
            LobbyEvent.DismissLobbyError -> _uiState.update { it.copy(lastLobbyErrorTr = null) }
            is LobbyEvent.SelectPrimaryRole -> handleSelectPrimaryRole(event.role)
            is LobbyEvent.SelectSecondaryRole -> handleSelectSecondaryRole(event.role)
            LobbyEvent.StartMatchSearch -> handleMarkCommandPending()
            LobbyEvent.CancelMatchSearch -> handleMarkCommandPending()
            is LobbyEvent.TriggerMatchFound -> handleTriggerMatchFound(event)
            LobbyEvent.AcceptMatchFound -> handleAcceptMatchFound()
            LobbyEvent.DeclineMatchFound -> handleDeclineMatchFound()
            is LobbyEvent.DismissMatchFoundOverlay -> handleDismissMatchFoundOverlay()
            is LobbyEvent.OpenChampionSelectFromLcu -> handleOpenChampionSelectFromLcu(event.role)
            is LobbyEvent.SyncLiveGameflow -> handleSyncLiveGameflow(event.phase, event.queueId)
            is LobbyEvent.SetLiveBridgeMode -> handleSetLiveBridgeMode(event.connected)
            is LobbyEvent.SyncLiveLobby -> handleSyncLiveLobby(event)
            is LobbyEvent.SyncLiveMatchmaking -> handleSyncLiveMatchmaking(event.isSearching, event.elapsedSeconds)
            LobbyEvent.MarkCommandPending -> handleMarkCommandPending()
            LobbyEvent.ClearCommandPending -> clearCommandPending()
            LobbyEvent.EndMatchAndReturnToLobby -> handleEndMatchAndReturnToLobby()
            LobbyEvent.RefreshFriends -> _uiState.update { it.copy(isLoadingFriends = true, friendsErrorTr = null) }
            is LobbyEvent.SyncFriends -> _uiState.update { it.copy(friends = event.friends, isLoadingFriends = false, friendsErrorTr = null) }
            is LobbyEvent.InviteFriend -> handleMarkCommandPending()
            is LobbyEvent.SetFriendsLoading -> _uiState.update { it.copy(isLoadingFriends = event.loading) }
            is LobbyEvent.SetFriendsError -> _uiState.update { it.copy(isLoadingFriends = false, friendsErrorTr = event.errorTr) }
        }
    }

    private fun handleMarkCommandPending() {
        commandPendingTimeoutJob?.cancel()
        _uiState.update { it.copy(isCommandSyncing = true) }
        commandPendingTimeoutJob = viewModelScope.launch {
            delay(4_000L)
            _uiState.update { it.copy(isCommandSyncing = false) }
        }
    }

    private fun clearCommandPending() {
        commandPendingTimeoutJob?.cancel()
        commandPendingTimeoutJob = null
        _uiState.update { it.copy(isCommandSyncing = false) }
    }

    private fun handleSetLiveBridgeMode(connected: Boolean) {
        if (!connected) {
            cancelSearchTimer()
            cancelMatchCountdown()
            clearCommandPending()
            _uiState.update { current ->
                val fallbackSelected = current.selectedQueueId?.takeIf { id ->
                    LobbyUiState.DEFAULT_FALLBACK_QUEUES.any { it.queueId == id }
                } ?: 400
                current.copy(
                    lcuConnected = false,
                    isLobbyActive = false,
                    isSearchingMatch = false,
                    searchElapsedSeconds = 0,
                    isCommandSyncing = false,
                    liveQueueId = null,
                    selectedQueueId = fallbackSelected,
                    availableQueues = LobbyUiState.DEFAULT_FALLBACK_QUEUES,
                    isUsingFallbackQueues = true,
                    isLoadingQueues = false,
                    queuesErrorTr = null,
                    lastLobbyErrorTr = null,
                    slots = emptyList(),
                    matchFoundOverlay = null,
                    isChampionSelectOpen = false,
                )
            }
        } else {
            _uiState.update { current ->
                current.copy(
                    lcuConnected = true,
                    isLoadingQueues = current.isUsingFallbackQueues || current.availableQueues.isEmpty(),
                    queuesErrorTr = null,
                )
            }
        }
    }

    private fun handleSyncAvailableQueues(queues: List<LcuAvailableQueue>) {
        val activeOnly = queues.filter { it.isAvailable }
        val usingFallback = activeOnly.isEmpty()
        val resolvedList = if (usingFallback) LobbyUiState.DEFAULT_FALLBACK_QUEUES else activeOnly
        _uiState.update { current ->
            val preferredQueueId = when {
                current.isLobbyActive && current.liveQueueId != null &&
                    resolvedList.any { it.queueId == current.liveQueueId } -> current.liveQueueId
                current.selectedQueueId != null &&
                    resolvedList.any { it.queueId == current.selectedQueueId } -> current.selectedQueueId
                resolvedList.any { it.queueId == 400 } -> 400
                resolvedList.any { it.queueId == 420 } -> 420
                else -> resolvedList.firstOrNull()?.queueId
            }
            val mappedLegacy = mapQueueIdToMode(preferredQueueId) ?: current.gameMode
            current.copy(
                availableQueues = resolvedList,
                isUsingFallbackQueues = usingFallback,
                selectedQueueId = preferredQueueId,
                gameMode = mappedLegacy,
                isLoadingQueues = false,
                queuesErrorTr = null,
            )
        }
    }

    private fun handleSelectQueue(queue: LcuAvailableQueue) {
        if (!queue.isAvailable) return
        val mappedLegacy = mapQueueIdToMode(queue.queueId)
        _uiState.update { current ->
            current.copy(
                selectedQueueId = queue.queueId,
                gameMode = mappedLegacy ?: current.gameMode,
                lastLobbyErrorTr = null,
            )
        }
    }

    private fun handleSyncLiveLobby(event: LobbyEvent.SyncLiveLobby) {
        clearCommandPending()

        if (!event.isActive) {
            cancelSearchTimer()
            cancelMatchCountdown()
            _uiState.update { current ->
                current.copy(
                    lcuConnected = true,
                    isLobbyActive = false,
                    isSearchingMatch = false,
                    searchElapsedSeconds = 0,
                    liveQueueId = null,
                    slots = emptyList(),
                    matchFoundOverlay = null,
                )
            }
            return
        }

        val mappedMode = mapQueueIdToMode(event.queueId)
        val normalizedSlots = (0 until 5).map { idx ->
            event.slots.getOrNull(idx)?.copy(slotIndex = idx) ?: LobbySlot(slotIndex = idx)
        }
        val localMember = normalizedSlots.firstOrNull { it.isLocalPlayer }
        val resolvedPrimary = event.localPrimaryRole ?: localMember?.primaryRole
        val resolvedSecondary = event.localSecondaryRole ?: localMember?.secondaryRole

        _uiState.update { current ->
            val resolvedQueueId = event.queueId ?: current.liveQueueId
            current.copy(
                lcuConnected = true,
                isLobbyActive = true,
                liveQueueId = resolvedQueueId,
                selectedQueueId = resolvedQueueId ?: current.selectedQueueId,
                gameMode = mappedMode ?: current.gameMode,
                lastLobbyErrorTr = null,
                primaryRole = resolvedPrimary ?: current.primaryRole,
                secondaryRole = resolvedSecondary ?: current.secondaryRole,
                slots = normalizedSlots,
            )
        }

        event.isSearching?.let { searching ->
            handleSyncLiveMatchmaking(searching, event.searchElapsedSeconds)
        }
        event.gameflowPhase?.let { phase ->
            handleSyncLiveGameflow(phase, event.queueId)
        }
    }

    private fun handleSyncLiveMatchmaking(isSearching: Boolean, elapsedSeconds: Int?) {
        clearCommandPending()
        if (isSearching) {
            startSearchTimerIfNeeded(initialElapsedSeconds = elapsedSeconds)
        } else {
            cancelSearchTimer()
            _uiState.update {
                it.copy(
                    isSearchingMatch = false,
                    searchElapsedSeconds = 0,
                )
            }
        }
    }

    /**
     * Lobi henüz açık değilken kullanıcının kuracağı lobi için ön tercihini günceller.
     * Aktif LCU lobisi varken gerçek değişiklik MainAppScaffold üzerinden LCU'ya gönderilir
     * ve gelen `SyncLiveLobby` yanıtıyla ekrana yansıtılır.
     */
    private fun handleSelectGameMode(mode: LobbyGameMode) {
        if (_uiState.value.lcuConnected && _uiState.value.isLobbyActive) {
            handleMarkCommandPending()
            return
        }
        _uiState.update { it.copy(gameMode = mode) }
    }

    private fun handleSelectPrimaryRole(role: ChampionRole) {
        if (role == ChampionRole.ALL) return
        if (_uiState.value.lcuConnected && _uiState.value.isLobbyActive) {
            handleMarkCommandPending()
            return
        }
        _uiState.update { current ->
            val adjustedSecondary = if (current.secondaryRole == role) {
                current.primaryRole
            } else {
                current.secondaryRole
            }
            current.copy(
                primaryRole = role,
                secondaryRole = adjustedSecondary,
            )
        }
    }

    private fun handleSelectSecondaryRole(role: ChampionRole) {
        if (role == ChampionRole.ALL) return
        if (_uiState.value.lcuConnected && _uiState.value.isLobbyActive) {
            handleMarkCommandPending()
            return
        }
        _uiState.update { current ->
            val adjustedPrimary = if (current.primaryRole == role) {
                current.secondaryRole
            } else {
                current.primaryRole
            }
            current.copy(
                primaryRole = adjustedPrimary,
                secondaryRole = role,
            )
        }
    }

    private fun startSearchTimerIfNeeded(initialElapsedSeconds: Int? = null) {
        if (searchTimerJob?.isActive == true && _uiState.value.isSearchingMatch) {
            if (initialElapsedSeconds != null) {
                _uiState.update { it.copy(searchElapsedSeconds = initialElapsedSeconds.coerceAtLeast(0)) }
            }
            return
        }
        cancelSearchTimer()
        _uiState.update { current ->
            current.copy(
                isLobbyActive = true,
                isSearchingMatch = true,
                searchElapsedSeconds = (initialElapsedSeconds ?: current.searchElapsedSeconds).coerceAtLeast(0),
            )
        }

        searchTimerJob = viewModelScope.launch {
            while (_uiState.value.isSearchingMatch) {
                delay(1000L)
                _uiState.update { state ->
                    if (state.isSearchingMatch) {
                        state.copy(searchElapsedSeconds = state.searchElapsedSeconds + 1)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun handleTriggerMatchFound(event: LobbyEvent.TriggerMatchFound) {
        if (!_uiState.value.lcuConnected) return
        cancelSearchTimer()
        cancelMatchCountdown()
        clearCommandPending()
        val current = _uiState.value
        val role = event.assignedRole ?: current.primaryRole
        val total = event.timeoutSeconds.coerceAtLeast(3)

        _uiState.update {
            it.copy(
                isLobbyActive = true,
                isSearchingMatch = false,
                searchElapsedSeconds = 0,
                matchFoundOverlay = MatchFoundOverlayState(
                    assignedRole = role,
                    gameMode = current.gameMode,
                    remainingSeconds = total,
                    totalSeconds = total,
                    gameModeLabelTr = current.displayedModeLabelTr,
                    requiresRoleSelection = current.requiresRoleSelection,
                ),
            )
        }

        matchFoundCountdownJob = viewModelScope.launch {
            var remaining = total
            while (remaining > 0 && _uiState.value.matchFoundOverlay != null) {
                delay(1000L)
                remaining -= 1
                _uiState.update { state ->
                    val overlay = state.matchFoundOverlay ?: return@update state
                    state.copy(matchFoundOverlay = overlay.copy(remainingSeconds = remaining))
                }
            }
            if (remaining <= 0 && _uiState.value.matchFoundOverlay != null) {
                _uiState.update { state ->
                    state.copy(matchFoundOverlay = null)
                }
            }
        }
    }

    private fun handleAcceptMatchFound() {
        cancelSearchTimer()
        cancelMatchCountdown()
        val current = _uiState.value
        val acceptedRole = current.matchFoundOverlay?.assignedRole ?: current.primaryRole
        _uiState.update { state ->
            state.copy(
                isSearchingMatch = false,
                searchElapsedSeconds = 0,
                matchFoundOverlay = null,
                lastAcceptedRole = acceptedRole,
            )
        }
    }

    private fun handleDeclineMatchFound() {
        cancelMatchCountdown()
        _uiState.update { it.copy(matchFoundOverlay = null) }
    }

    private fun handleDismissMatchFoundOverlay() {
        cancelMatchCountdown()
        _uiState.update { state ->
            if (state.matchFoundOverlay == null) state
            else state.copy(matchFoundOverlay = null)
        }
    }

    private fun handleOpenChampionSelectFromLcu(role: ChampionRole?) {
        cancelSearchTimer()
        cancelMatchCountdown()
        clearCommandPending()
        _uiState.update { state ->
            state.copy(
                isLobbyActive = true,
                isSearchingMatch = false,
                searchElapsedSeconds = 0,
                matchFoundOverlay = null,
                isChampionSelectOpen = true,
                lastAcceptedRole = role ?: state.lastAcceptedRole ?: state.primaryRole,
            )
        }
    }

    private fun handleSyncLiveGameflow(phase: String, queueId: Int?) {
        clearCommandPending()
        val mappedMode = mapQueueIdToMode(queueId)

        when (phase) {
            "None" -> {
                cancelSearchTimer()
                cancelMatchCountdown()
                _uiState.update {
                    it.copy(
                        isLobbyActive = false,
                        liveQueueId = null,
                        slots = emptyList(),
                        isSearchingMatch = false,
                        searchElapsedSeconds = 0,
                        matchFoundOverlay = null,
                        isChampionSelectOpen = false,
                    )
                }
            }

            "Lobby" -> {
                cancelSearchTimer()
                cancelMatchCountdown()
                _uiState.update { state ->
                    state.copy(
                        isLobbyActive = true,
                        liveQueueId = queueId ?: state.liveQueueId,
                        gameMode = mappedMode ?: state.gameMode,
                        isSearchingMatch = false,
                        searchElapsedSeconds = 0,
                        matchFoundOverlay = null,
                        isChampionSelectOpen = false,
                    )
                }
            }

            "Matchmaking" -> {
                cancelMatchCountdown()
                startSearchTimerIfNeeded()
                _uiState.update { state ->
                    state.copy(
                        liveQueueId = queueId ?: state.liveQueueId,
                        gameMode = mappedMode ?: state.gameMode,
                        matchFoundOverlay = null,
                        isChampionSelectOpen = false,
                    )
                }
            }

            "ReadyCheck" -> {
                if (_uiState.value.matchFoundOverlay == null) {
                    handleTriggerMatchFound(
                        LobbyEvent.TriggerMatchFound(
                            assignedRole = _uiState.value.primaryRole,
                            timeoutSeconds = 12,
                        )
                    )
                }
            }

            "ChampSelect" -> {
                handleOpenChampionSelectFromLcu(role = null)
            }

            "InProgress", "Reconnect", "PreEndOfGame", "EndOfGame", "WaitingForStats" -> {
                cancelSearchTimer()
                cancelMatchCountdown()
                _uiState.update {
                    it.copy(
                        isSearchingMatch = false,
                        searchElapsedSeconds = 0,
                        matchFoundOverlay = null,
                        isChampionSelectOpen = false,
                    )
                }
            }
        }
    }

    private fun handleEndMatchAndReturnToLobby() {
        cancelSearchTimer()
        cancelMatchCountdown()
        clearCommandPending()
        _uiState.update { state ->
            state.copy(
                isSearchingMatch = false,
                searchElapsedSeconds = 0,
                matchFoundOverlay = null,
                isChampionSelectOpen = false,
            )
        }
    }

    private fun mapQueueIdToMode(queueId: Int?): LobbyGameMode? = when (queueId) {
        400 -> LobbyGameMode.DRAFT_5V5
        420 -> LobbyGameMode.RANKED_SOLO_DUO
        440 -> LobbyGameMode.RANKED_FLEX
        else -> null
    }

    private fun cancelSearchTimer() {
        searchTimerJob?.cancel()
        searchTimerJob = null
    }

    private fun cancelMatchCountdown() {
        matchFoundCountdownJob?.cancel()
        matchFoundCountdownJob = null
    }

    override fun onCleared() {
        cancelSearchTimer()
        cancelMatchCountdown()
        commandPendingTimeoutJob?.cancel()
        super.onCleared()
    }
}
