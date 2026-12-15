package com.gargagusu.hexbridge.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.bridge.BridgeConnectionState
import com.gargagusu.hexbridge.bridge.BridgeForegroundService
import com.gargagusu.hexbridge.bridge.BridgeIncomingSignal
import com.gargagusu.hexbridge.bridge.LcuBridgeViewModel
import com.gargagusu.hexbridge.bridge.LcuCommandContract
import com.gargagusu.hexbridge.model.ChampionSelectEvent
import com.gargagusu.hexbridge.model.CoachAnalysisUiState
import com.gargagusu.hexbridge.model.CoachQaUiState
import com.gargagusu.hexbridge.model.LobbyEvent
import com.gargagusu.hexbridge.model.MatchFoundOverlayState
import com.gargagusu.hexbridge.ui.components.BridgeStatusAnimatedDot
import com.gargagusu.hexbridge.ui.components.CustomRuneEditorSheet
import com.gargagusu.hexbridge.ui.components.GlobalMatchFoundOverlay
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.DeepNavyBg
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.viewmodel.AiSettingsViewModel
import com.gargagusu.hexbridge.viewmodel.ChampionSelectViewModel
import com.gargagusu.hexbridge.viewmodel.LiveCoachViewModel
import com.gargagusu.hexbridge.viewmodel.LiveGameViewModel
import com.gargagusu.hexbridge.viewmodel.LobbyViewModel
import com.gargagusu.hexbridge.viewmodel.PostGameViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Alt navigasyonda görünen kalıcı sekmeler:
 * Lobi / Geçmiş / Koç / Bağlantı.
 * "Seçim Ekranı" (CHAMP_SELECT) ve "Oyun Sonu Ekranı" (POST_GAME) menüde gizli kalır
 * ve yalnızca gerçek PC Köprüsü (LCU Bridge) olaylarıyla açılır.
 */
enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    LOBBY(
        titleRes = R.string.nav_lobby,
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTag = "nav_tab_lobby",
    ),
    HISTORY(
        titleRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_history",
    ),
    COACH(
        titleRes = R.string.nav_coach,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_coach",
    ),
    CONNECTION(
        titleRes = R.string.nav_connection,
        selectedIcon = Icons.Rounded.Link,
        unselectedIcon = Icons.Outlined.Link,
        testTag = "nav_tab_connection",
    ),
}

private enum class MainScreenStage {
    TABS,
    CHAMP_SELECT,
    POST_GAME,
}

@Composable
fun MainAppScaffold(
    initialTab: AppTab = AppTab.LOBBY,
    lobbyViewModel: LobbyViewModel = viewModel(),
    championSelectViewModel: ChampionSelectViewModel = viewModel(),
    postGameViewModel: PostGameViewModel = viewModel(),
    bridgeViewModel: LcuBridgeViewModel = viewModel(),
    aiSettingsViewModel: AiSettingsViewModel = viewModel(),
    liveCoachViewModel: LiveCoachViewModel = viewModel(),
    liveGameViewModel: LiveGameViewModel = viewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var showLobbyRuneEditor by remember { mutableStateOf(false) }

    val lobbyState by lobbyViewModel.uiState.collectAsStateWithLifecycle()
    val champSelectState by championSelectViewModel.uiState.collectAsStateWithLifecycle()
    val postGameState by postGameViewModel.uiState.collectAsStateWithLifecycle()
    val bridgeState by bridgeViewModel.uiState.collectAsStateWithLifecycle()
    val aiSettingsState by aiSettingsViewModel.uiState.collectAsStateWithLifecycle()
    val liveCoachState by liveCoachViewModel.uiState.collectAsStateWithLifecycle()
    val liveGameState by liveGameViewModel.uiState.collectAsStateWithLifecycle()
    val aiSavedMessage = stringResource(R.string.ai_settings_saved_snackbar)
    val eogReadySnackbar = stringResource(R.string.coach_eog_ready_snackbar)

    val isHiddenFullScreenActive = lobbyState.isChampionSelectOpen || postGameState.isPostGameOpen
    val requireBridgeMessage = stringResource(R.string.lobby_require_bridge_snackbar)
    val requireBridgeAction = stringResource(R.string.lobby_require_bridge_action)
    val needLobbyFirstMessage = stringResource(R.string.lobby_need_lobby_first_snackbar)

    // Ekranı Uyanık Tut (Wake Lock — FLAG_KEEP_SCREEN_ON)
    DisposableEffect(context, bridgeState.keepScreenOnEnabled) {
        val window = context.findHostActivity()?.window
        if (bridgeState.keepScreenOnEnabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Seçim ekranındaki LCU komutlarını (BAN, PICK, RUNES, SPELLS, SKIN) canlı PC Köprüsüne yönlendir
    DisposableEffect(championSelectViewModel, bridgeViewModel) {
        championSelectViewModel.onLcuCommand = { commandJson ->
            bridgeViewModel.dispatchLcuCommand(commandJson)
        }
        onDispose {
            championSelectViewModel.onLcuCommand = null
        }
    }

    // Uygulama ön plan / arka plan geçişlerini kalıcı PC Köprü yöneticisine bildir
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        bridgeViewModel.setAppForegroundState(true)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        bridgeViewModel.setAppForegroundState(false)
    }

    // Canlı PC Köprü bağlantı durumunu Lobi, Seçim, Canlı Maç ve Geçmiş ViewModel'lerine anlık aktar
    LaunchedEffect(bridgeState.isWebSocketConnected) {
        val isLive = bridgeState.isWebSocketConnected
        lobbyViewModel.onEvent(LobbyEvent.SetLiveBridgeMode(isLive))
        championSelectViewModel.onEvent(ChampionSelectEvent.SetLiveBridgeMode(isLive))
        liveGameViewModel.setBridgeConnected(isLive)
        if (isLive) {
            bridgeViewModel.replayCachedStateToUi()
            bridgeViewModel.requestLobbySync()
            bridgeViewModel.requestQueues()
        } else {
            postGameViewModel.setLcuConnected(false)
        }
    }

    // Data Dragon sürümünü Canlı Maç ekranıyla senkronize tut
    LaunchedEffect(champSelectState.ddragonVersion, postGameState.ddragonVersion) {
        val resolvedVersion = postGameState.ddragonVersion.ifBlank { champSelectState.ddragonVersion }
        if (resolvedVersion.isNotBlank()) {
            liveGameViewModel.updateDDragonVersion(resolvedVersion)
        }
    }

    // InProgress fazındayken köprüden her 3 saniyede bir Port 2999 canlı maç verisini çek
    LaunchedEffect(liveGameState.isInProgress, bridgeState.isWebSocketConnected) {
        if (!liveGameState.isInProgress || !bridgeState.isWebSocketConnected) return@LaunchedEffect
        while (true) {
            bridgeViewModel.requestLiveGame()
            delay(3_000L)
        }
    }

    // PC Köprüden gelen canlı sinyalleri (GAMEFLOW / LOBBY / MATCHMAKING / MATCH_FOUND / CHAMP_SELECT / LIVE_GAME / MATCH_HISTORY) işle
    LaunchedEffect(bridgeViewModel) {
        bridgeViewModel.incomingSignals.collect { signal ->
            when (signal) {
                is BridgeIncomingSignal.GameflowUpdate -> {
                    lobbyViewModel.onEvent(LobbyEvent.SyncLiveGameflow(signal.phase, signal.queueId))
                    championSelectViewModel.onEvent(ChampionSelectEvent.SyncGameflowPhase(signal.phase))
                    liveGameViewModel.onGameflowPhaseChanged(signal.phase)
                    when (signal.phase) {
                        "InProgress", "Reconnect" -> {
                            championSelectViewModel.onEvent(ChampionSelectEvent.ResetToIdle)
                            postGameViewModel.closePostGameWithoutArchiving()
                            selectedTab = AppTab.LOBBY
                        }
                        "None", "Lobby", "Matchmaking" -> {
                            championSelectViewModel.onEvent(ChampionSelectEvent.ResetToIdle)
                        }
                        "PreEndOfGame", "EndOfGame" -> {
                            championSelectViewModel.onEvent(ChampionSelectEvent.ResetToIdle)
                            postGameViewModel.markEndOfGamePending()
                            postGameViewModel.setHistoryLoading(true)
                            bridgeViewModel.requestMatchHistory(10)
                        }
                    }
                }

                is BridgeIncomingSignal.LobbyUpdate -> {
                    val s = signal.snapshot
                    lobbyViewModel.onEvent(
                        LobbyEvent.SyncLiveLobby(
                            isActive = s.isActive,
                            slots = s.slots,
                            queueId = s.queueId,
                            localPrimaryRole = s.localPrimaryRole,
                            localSecondaryRole = s.localSecondaryRole,
                            isSearching = s.isSearching,
                            searchElapsedSeconds = s.searchElapsedSeconds,
                            gameflowPhase = s.gameflowPhase,
                        )
                    )
                }

                is BridgeIncomingSignal.MatchmakingUpdate -> {
                    lobbyViewModel.onEvent(
                        LobbyEvent.SyncLiveMatchmaking(
                            isSearching = signal.isSearching,
                            elapsedSeconds = signal.elapsedSeconds,
                        )
                    )
                }

                is BridgeIncomingSignal.CommandResult -> {
                    lobbyViewModel.onEvent(LobbyEvent.ClearCommandPending)
                    val upperCmd = signal.commandType.uppercase()
                    val isLoadoutCmd = upperCmd.contains("SPELL") ||
                        upperCmd.contains("RUNE") ||
                        upperCmd.contains("PERK") ||
                        championSelectViewModel.uiState.value.loadoutSyncState is com.gargagusu.hexbridge.model.LoadoutSyncState.Sending
                    if (isLoadoutCmd) {
                        championSelectViewModel.onEvent(
                            ChampionSelectEvent.OnLoadoutCommandResult(
                                commandType = signal.commandType,
                                ok = signal.ok,
                                errorMessage = signal.errorTr,
                            )
                        )
                    } else if (!signal.ok && !signal.errorTr.isNullOrBlank()) {
                        lobbyViewModel.onEvent(LobbyEvent.SetLobbyError(signal.errorTr))
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = signal.errorTr,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                }

                is BridgeIncomingSignal.MatchFound -> {
                    lobbyViewModel.onEvent(
                        LobbyEvent.TriggerMatchFound(
                            assignedRole = signal.role ?: lobbyViewModel.uiState.value.primaryRole,
                            timeoutSeconds = signal.timeoutSeconds,
                        )
                    )
                }

                is BridgeIncomingSignal.MatchFoundDismissed -> {
                    lobbyViewModel.onEvent(LobbyEvent.DismissMatchFoundOverlay(signal.reason))
                }

                is BridgeIncomingSignal.ChampSelectUpdate -> {
                    val s = signal.snapshot
                    postGameViewModel.closePostGameWithoutArchiving()
                    lobbyViewModel.onEvent(LobbyEvent.OpenChampionSelectFromLcu(s.myRole))
                    championSelectViewModel.onEvent(
                        ChampionSelectEvent.SyncLiveLcuSession(
                            subPhase = s.subPhase,
                            timerSeconds = s.timerSeconds,
                            myRole = s.myRole,
                            isMyTurn = s.isMyTurn,
                            isChampionLocked = s.isChampionLocked,
                            lockedChampionId = s.lockedChampionId,
                            blueBans = s.blueBans,
                            redBans = s.redBans,
                            blueTeam = s.blueTeam,
                            redTeam = s.redTeam,
                            localSpell1Id = s.localSpell1Id,
                            localSpell2Id = s.localSpell2Id,
                            availableSkins = s.availableSkins,
                            selectedSkinId = s.selectedSkinId,
                        )
                    )
                }

                BridgeIncomingSignal.MatchEnded -> {
                    championSelectViewModel.onEvent(ChampionSelectEvent.ResetToIdle)
                    lobbyViewModel.onEvent(LobbyEvent.EndMatchAndReturnToLobby)
                    liveGameViewModel.onMatchEnded()
                    postGameViewModel.markEndOfGamePending()
                    postGameViewModel.setHistoryLoading(true)
                    bridgeViewModel.requestMatchHistory(10)
                    bridgeViewModel.requestLobbySync()
                }

                is BridgeIncomingSignal.LiveGameUpdate -> {
                    if (lobbyViewModel.uiState.value.isChampionSelectOpen) {
                        lobbyViewModel.onEvent(LobbyEvent.SyncLiveGameflow("InProgress", null))
                        championSelectViewModel.onEvent(ChampionSelectEvent.ResetToIdle)
                    }
                    liveGameViewModel.onLiveGameSnapshot(signal.snapshot)
                }

                is BridgeIncomingSignal.LiveGameUnavailable -> {
                    liveGameViewModel.onLiveGameUnavailable(signal.reasonTr)
                }

                is BridgeIncomingSignal.LcuConnectionChanged -> {
                    postGameViewModel.setLcuConnected(signal.connected)
                    if (signal.connected) {
                        postGameViewModel.setHistoryLoading(true)
                        lobbyViewModel.onEvent(LobbyEvent.SetAvailableQueuesLoading(true))
                        bridgeViewModel.requestLobbySync()
                        bridgeViewModel.requestQueues()
                    }
                }

                is BridgeIncomingSignal.AvailableQueuesLoaded -> {
                    lobbyViewModel.onEvent(LobbyEvent.SyncAvailableQueues(signal.queues))
                }

                is BridgeIncomingSignal.AvailableQueuesError -> {
                    lobbyViewModel.onEvent(LobbyEvent.SetAvailableQueuesError(signal.errorTr))
                }

                is BridgeIncomingSignal.MatchHistoryLoaded -> {
                    val newlyCompleted = postGameViewModel.applyLiveLcuMatchHistory(signal.matches)
                    if (newlyCompleted != null) {
                        selectedTab = AppTab.COACH
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = eogReadySnackbar,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                }

                is BridgeIncomingSignal.MatchHistoryError -> {
                    postGameViewModel.setHistoryError(signal.errorTr)
                }

                is BridgeIncomingSignal.FriendsLoaded -> {
                    lobbyViewModel.onEvent(LobbyEvent.SyncFriends(signal.friends))
                }

                is BridgeIncomingSignal.FriendInviteResult -> {
                    if (!signal.ok && !signal.errorTr.isNullOrBlank()) {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = signal.errorTr,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                }
            }
        }
    }

    // Koç sekmesine geçildiğinde okunmamış EndOfGame rozetini temizle
    LaunchedEffect(selectedTab) {
        if (selectedTab == AppTab.COACH) {
            postGameViewModel.clearUnreadEndOfGameBadge()
        }
    }

    // Lobi, Geçmiş veya Koç sekmesine geçildiğinde PC Köprü bağlıysa gerçek LCU verisini anında senkronize et
    LaunchedEffect(selectedTab, bridgeState.isWebSocketConnected) {
        if (!bridgeState.isWebSocketConnected) return@LaunchedEffect
        when (selectedTab) {
            AppTab.LOBBY -> {
                bridgeViewModel.requestLobbySync()
                if (liveGameState.isInProgress) {
                    bridgeViewModel.requestLiveGame()
                } else if (lobbyState.isUsingFallbackQueues || lobbyState.availableQueues.isEmpty()) {
                    lobbyViewModel.onEvent(LobbyEvent.SetAvailableQueuesLoading(true))
                    bridgeViewModel.requestQueues()
                }
            }
            AppTab.HISTORY -> {
                postGameViewModel.setHistoryLoading(true)
                bridgeViewModel.requestMatchHistory(10)
            }
            AppTab.COACH -> {
                bridgeViewModel.requestLobbySync()
                if (postGameState.matchHistory.isEmpty()) {
                    postGameViewModel.setHistoryLoading(true)
                    bridgeViewModel.requestMatchHistory(10)
                }
            }
            else -> Unit
        }
    }

    // Çift yönlü LCU Lobi komut dağıtıcısı:
    // PC Köprü bağlıysa ilgili LCU komutunu gönderir ve ekran gerçek LCU yanıtı geldiğinde güncellenir.
    val dispatchLobbyEvent: (LobbyEvent) -> Unit = remember(
        lobbyViewModel,
        bridgeViewModel,
        requireBridgeMessage,
        requireBridgeAction,
        needLobbyFirstMessage,
    ) {
        { event ->
            val isConnected = bridgeViewModel.uiState.value.isWebSocketConnected
            val currentLobby = lobbyViewModel.uiState.value

            when (event) {
                LobbyEvent.RefreshAvailableQueues -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(LobbyEvent.SetAvailableQueuesLoading(true))
                        bridgeViewModel.requestQueues()
                    }
                }

                LobbyEvent.DismissLobbyError -> {
                    lobbyViewModel.onEvent(LobbyEvent.DismissLobbyError)
                }

                is LobbyEvent.SelectQueue -> {
                    val validatedQueue = currentLobby.availableQueues
                        .firstOrNull { it.queueId == event.queue.queueId && it.isAvailable }
                    if (validatedQueue == null) {
                        lobbyViewModel.onEvent(
                            LobbyEvent.SetLobbyError("Seçilen oyun modu şu an istemcide aktif değil.")
                        )
                    } else {
                        lobbyViewModel.onEvent(LobbyEvent.SelectQueue(validatedQueue))
                        if (isConnected && currentLobby.isLobbyActive) {
                            lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                            bridgeViewModel.dispatchLobbyCommand(
                                LcuCommandContract.createLobby(
                                    queue = validatedQueue,
                                    primaryRole = currentLobby.primaryRole,
                                    secondaryRole = currentLobby.secondaryRole,
                                )
                            )
                        }
                    }
                }

                is LobbyEvent.SelectGameMode -> {
                    val targetQueueId = LcuCommandContract.queueIdForMode(event.gameMode)
                    val matchedActive = currentLobby.availableQueues
                        .firstOrNull { it.queueId == targetQueueId && it.isAvailable }
                    if (isConnected && currentLobby.isLobbyActive) {
                        if (matchedActive == null) {
                            lobbyViewModel.onEvent(
                                LobbyEvent.SetLobbyError("Bu oyun modu şu an istemcide aktif değil.")
                            )
                        } else {
                            lobbyViewModel.onEvent(LobbyEvent.SelectQueue(matchedActive))
                            lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                            bridgeViewModel.dispatchLobbyCommand(
                                LcuCommandContract.createLobby(
                                    queue = matchedActive,
                                    primaryRole = currentLobby.primaryRole,
                                    secondaryRole = currentLobby.secondaryRole,
                                )
                            )
                        }
                    } else if (matchedActive != null) {
                        lobbyViewModel.onEvent(LobbyEvent.SelectQueue(matchedActive))
                    } else {
                        lobbyViewModel.onEvent(event)
                    }
                }

                is LobbyEvent.SelectPrimaryRole -> {
                    if (!currentLobby.requiresRoleSelection) return@remember
                    val targetPrimary = event.role
                    val targetSecondary = if (currentLobby.secondaryRole == targetPrimary) {
                        currentLobby.primaryRole
                    } else {
                        currentLobby.secondaryRole
                    }
                    if (isConnected && currentLobby.isLobbyActive) {
                        lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                        bridgeViewModel.dispatchLobbyCommand(
                            LcuCommandContract.selectRoles(
                                primaryRole = targetPrimary,
                                secondaryRole = targetSecondary,
                            )
                        )
                    } else {
                        lobbyViewModel.onEvent(event)
                    }
                }

                is LobbyEvent.SelectSecondaryRole -> {
                    if (!currentLobby.requiresRoleSelection) return@remember
                    val targetSecondary = event.role
                    val targetPrimary = if (currentLobby.primaryRole == targetSecondary) {
                        currentLobby.secondaryRole
                    } else {
                        currentLobby.primaryRole
                    }
                    if (isConnected && currentLobby.isLobbyActive) {
                        lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                        bridgeViewModel.dispatchLobbyCommand(
                            LcuCommandContract.selectRoles(
                                primaryRole = targetPrimary,
                                secondaryRole = targetSecondary,
                            )
                        )
                    } else {
                        lobbyViewModel.onEvent(event)
                    }
                }

                is LobbyEvent.CreateLobbyForQueue -> {
                    if (!isConnected) {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = requireBridgeMessage,
                                actionLabel = requireBridgeAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                selectedTab = AppTab.CONNECTION
                            }
                        }
                    } else {
                        val validatedQueue = currentLobby.availableQueues
                            .firstOrNull { it.queueId == event.queue.queueId && it.isAvailable }
                        if (validatedQueue == null) {
                            lobbyViewModel.onEvent(
                                LobbyEvent.SetLobbyError("Bu oyun modu şu an istemcide aktif değil. Aktif modları yenileyip tekrar seçin.")
                            )
                            bridgeViewModel.requestQueues()
                        } else {
                            lobbyViewModel.onEvent(LobbyEvent.DismissLobbyError)
                            lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                            bridgeViewModel.dispatchLobbyCommand(
                                LcuCommandContract.createLobby(
                                    queue = validatedQueue,
                                    primaryRole = currentLobby.primaryRole,
                                    secondaryRole = currentLobby.secondaryRole,
                                )
                            )
                        }
                    }
                }

                is LobbyEvent.CreateLobby -> {
                    if (!isConnected) {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = requireBridgeMessage,
                                actionLabel = requireBridgeAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                selectedTab = AppTab.CONNECTION
                            }
                        }
                    } else {
                        val targetQueue = currentLobby.activeQueue
                        if (targetQueue == null || !targetQueue.isAvailable) {
                            lobbyViewModel.onEvent(
                                LobbyEvent.SetLobbyError("İstemcide aktif bir oyun modu henüz alınmadı. Mod seçiciden aktif modları yenileyin.")
                            )
                            lobbyViewModel.onEvent(LobbyEvent.SetAvailableQueuesLoading(true))
                            bridgeViewModel.requestQueues()
                        } else {
                            lobbyViewModel.onEvent(LobbyEvent.DismissLobbyError)
                            lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                            bridgeViewModel.dispatchLobbyCommand(
                                LcuCommandContract.createLobby(
                                    queue = targetQueue,
                                    primaryRole = currentLobby.primaryRole,
                                    secondaryRole = currentLobby.secondaryRole,
                                )
                            )
                        }
                    }
                }

                LobbyEvent.DisbandOrLeaveLobby -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                        bridgeViewModel.dispatchLobbyCommand(LcuCommandContract.disbandLobby())
                    }
                }

                LobbyEvent.StartMatchSearch -> {
                    if (!isConnected) {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = requireBridgeMessage,
                                actionLabel = requireBridgeAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                selectedTab = AppTab.CONNECTION
                            }
                        }
                    } else if (!currentLobby.isLobbyActive) {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = needLobbyFirstMessage,
                                duration = SnackbarDuration.Short,
                            )
                        }
                    } else {
                        lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                        bridgeViewModel.dispatchLobbyCommand(LcuCommandContract.startMatchmaking())
                    }
                }

                LobbyEvent.CancelMatchSearch -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(LobbyEvent.MarkCommandPending)
                        bridgeViewModel.dispatchLobbyCommand(LcuCommandContract.cancelMatchmaking())
                    }
                }

                LobbyEvent.AcceptMatchFound -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(event)
                        bridgeViewModel.dispatchLcuCommand(LcuCommandContract.acceptMatch())
                    }
                }

                LobbyEvent.DeclineMatchFound -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(event)
                        bridgeViewModel.dispatchLcuCommand(LcuCommandContract.declineMatch())
                    }
                }

                LobbyEvent.RefreshFriends -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(LobbyEvent.RefreshFriends)
                        bridgeViewModel.requestFriends()
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = requireBridgeMessage,
                                actionLabel = requireBridgeAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                selectedTab = AppTab.CONNECTION
                            }
                        }
                    }
                }

                is LobbyEvent.InviteFriend -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(event)
                        bridgeViewModel.inviteFriend(event.summonerId)
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = requireBridgeMessage,
                                actionLabel = requireBridgeAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                selectedTab = AppTab.CONNECTION
                            }
                        }
                    }
                }

                else -> {
                    if (isConnected) {
                        lobbyViewModel.onEvent(event)
                    }
                }
            }
        }
    }

    BackHandler(enabled = lobbyState.isChampionSelectOpen && !postGameState.isPostGameOpen) {
        championSelectViewModel.onEvent(ChampionSelectEvent.ResetToIdle)
        lobbyViewModel.onEvent(LobbyEvent.EndMatchAndReturnToLobby)
        selectedTab = AppTab.LOBBY
    }

    BackHandler(enabled = !isHiddenFullScreenActive && selectedTab != AppTab.LOBBY) {
        selectedTab = AppTab.LOBBY
    }

    var lastMatchFoundOverlay by remember { mutableStateOf<MatchFoundOverlayState?>(null) }
    LaunchedEffect(lobbyState.matchFoundOverlay) {
        if (lobbyState.matchFoundOverlay != null) {
            lastMatchFoundOverlay = lobbyState.matchFoundOverlay
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = CardSurfaceElevated,
                        contentColor = InkPrimary,
                        actionColor = HextechTeal,
                    )
                }
            },
            bottomBar = {
                if (!isHiddenFullScreenActive) {
                    Box {
                        NavigationBar(
                            containerColor = DeepNavyBg,
                            contentColor = InkPrimary,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val isSelected = tab == selectedTab
                                val label = stringResource(tab.titleRes)
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Box {
                                            Icon(
                                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label,
                                            )
                                            if (tab == AppTab.LOBBY && liveGameState.isInProgress) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 3.dp, y = (-2).dp)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(StatWinHigh),
                                                )
                                            }
                                            if (tab == AppTab.CONNECTION) {
                                                BridgeStatusAnimatedDot(
                                                    connectionState = bridgeState.connectionState,
                                                    dotSize = 5.5.dp,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 6.dp, y = (-5).dp),
                                                )
                                            }
                                            if (tab == AppTab.COACH && postGameState.hasUnreadEndOfGameMatch) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 3.dp, y = (-2).dp)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(HextechGold),
                                                )
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            softWrap = false,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = HextechTeal,
                                        selectedTextColor = HextechTeal,
                                        indicatorColor = HextechTealContainer,
                                        unselectedIconColor = InkSecondary,
                                        unselectedTextColor = InkSecondary,
                                    ),
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = HairlineBorder,
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val activePostGame = postGameState.activePostGameMatch
                val currentStage = when {
                    activePostGame != null -> MainScreenStage.POST_GAME
                    lobbyState.isChampionSelectOpen -> MainScreenStage.CHAMP_SELECT
                    else -> MainScreenStage.TABS
                }

                AnimatedContent(
                    targetState = currentStage,
                    transitionSpec = {
                        val enteringOverlay = targetState != MainScreenStage.TABS
                        val slideOffset: (Int) -> Int = { fullHeight ->
                            if (enteringOverlay) fullHeight / 14 else -fullHeight / 14
                        }
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(260, easing = FastOutSlowInEasing), initialOffsetY = slideOffset)) togetherWith
                            (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { -slideOffset(it) })
                    },
                    label = "main_phase_stage_transition",
                ) { stage ->
                    when (stage) {
                        MainScreenStage.POST_GAME -> {
                            if (activePostGame != null) {
                                PostGameScreen(
                                    match = activePostGame,
                                    ddragonVersion = postGameState.ddragonVersion,
                                    coachState = postGameState.coachStatesByMatchId[activePostGame.matchId]
                                        ?: CoachAnalysisUiState.Idle,
                                    qaMessages = postGameState.qaMessagesByMatchId[activePostGame.matchId].orEmpty(),
                                    qaState = postGameState.qaStateByMatchId[activePostGame.matchId]
                                        ?: CoachQaUiState.Idle,
                                    onReturnToLobby = {
                                        postGameViewModel.returnToLobbyAndArchiveMatch()
                                        selectedTab = AppTab.LOBBY
                                    },
                                    onReanalyze = {
                                        postGameViewModel.reanalyzeMatch(activePostGame)
                                    },
                                    onAskQuestion = { question ->
                                        postGameViewModel.askCoachQuestion(activePostGame, question)
                                    },
                                    onOpenAiSettings = {
                                        postGameViewModel.closePostGameWithoutArchiving()
                                        selectedTab = AppTab.CONNECTION
                                    },
                                )
                            }
                        }

                        MainScreenStage.CHAMP_SELECT -> {
                            ChampionSelectScreen(
                                viewModel = championSelectViewModel,
                                liveCoachState = liveCoachState,
                                onRequestLiveCoach = {
                                    liveCoachViewModel.requestLiveAnalysis(
                                        isBridgeConnected = bridgeState.isWebSocketConnected,
                                        lobbyState = lobbyState,
                                        champSelectState = champSelectState,
                                    )
                                },
                                onOpenAiSettings = {
                                    lobbyViewModel.onEvent(LobbyEvent.EndMatchAndReturnToLobby)
                                    selectedTab = AppTab.CONNECTION
                                },
                            )
                        }

                        MainScreenStage.TABS -> {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                    (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(230, easing = FastOutSlowInEasing)) { width ->
                                            direction * (width / 12)
                                        }) togetherWith
                                        (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                            slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { width ->
                                                -direction * (width / 14)
                                            })
                                },
                                label = "main_tab_transition",
                            ) { tab ->
                                when (tab) {
                                    AppTab.LOBBY -> AnimatedContent(
                                        targetState = liveGameState.isInProgress,
                                        transitionSpec = {
                                            (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 16 }) togetherWith
                                                (fadeOut(tween(180)) +
                                                    slideOutVertically(tween(200)) { -it / 16 })
                                        },
                                        label = "lobby_live_game_transition",
                                    ) { inProgress ->
                                        if (inProgress) {
                                            LiveGameScreen(
                                                uiState = liveGameState,
                                                onRefreshNow = {
                                                    liveGameViewModel.markRefreshing()
                                                    val sent = bridgeViewModel.requestLiveGame()
                                                    if (!sent) {
                                                        liveGameViewModel.onLiveGameUnavailable("PC Köprüsü bağlı değil.")
                                                    }
                                                },
                                                onOpenConnectionTab = { selectedTab = AppTab.CONNECTION },
                                            )
                                        } else {
                                            LobbyScreen(
                                                uiState = lobbyState,
                                                onEvent = dispatchLobbyEvent,
                                                onOpenRuneEditor = { showLobbyRuneEditor = true },
                                            )
                                        }
                                    }

                                    AppTab.HISTORY -> MatchHistoryScreen(
                                        uiState = postGameState,
                                        isBridgeConnected = bridgeState.isWebSocketConnected,
                                        onRefreshFromLcu = {
                                            postGameViewModel.setHistoryLoading(true)
                                            val sent = bridgeViewModel.requestMatchHistory(10)
                                            if (!sent) {
                                                postGameViewModel.setHistoryError("PC Köprüsü Bağlı Değil.")
                                            }
                                        },
                                        onOpenQrBridge = { selectedTab = AppTab.CONNECTION },
                                        onOpenAiSettings = {
                                            postGameViewModel.closeHistoryMatchDetail()
                                            selectedTab = AppTab.CONNECTION
                                        },
                                        onSelectMatch = { match ->
                                            postGameViewModel.openHistoryMatchDetail(match)
                                        },
                                        onAnalyzeMatchInCoach = { match ->
                                            postGameViewModel.closeHistoryMatchDetail()
                                            postGameViewModel.focusMatchForCoachAnalysis(match)
                                            selectedTab = AppTab.COACH
                                        },
                                        onCloseMatchDetail = {
                                            postGameViewModel.closeHistoryMatchDetail()
                                        },
                                        onReanalyzeMatch = { match ->
                                            postGameViewModel.reanalyzeMatch(match)
                                        },
                                        onAskCoachQuestion = { match, question ->
                                            postGameViewModel.askCoachQuestion(match, question)
                                        },
                                    )

                                    AppTab.COACH -> CoachAnalysisScreen(
                                        postGameState = postGameState,
                                        aiSettingsState = aiSettingsState,
                                        lobbyState = lobbyState,
                                        isBridgeConnected = bridgeState.isWebSocketConnected,
                                        liveCoachState = liveCoachState,
                                        onSelectMatchForAnalysis = { match ->
                                            postGameViewModel.focusMatchForCoachAnalysis(match)
                                        },
                                        onReanalyzeMatch = { match ->
                                            postGameViewModel.reanalyzeMatch(match)
                                        },
                                        onAskCoachQuestion = { match, question ->
                                            postGameViewModel.askCoachQuestion(match, question)
                                        },
                                        onRequestLiveCoach = {
                                            liveCoachViewModel.requestLiveAnalysis(
                                                isBridgeConnected = bridgeState.isWebSocketConnected,
                                                lobbyState = lobbyState,
                                                champSelectState = champSelectState,
                                            )
                                        },
                                        onOpenAiSettings = { selectedTab = AppTab.CONNECTION },
                                        onOpenHistoryTab = { selectedTab = AppTab.HISTORY },
                                    )

                                    AppTab.CONNECTION -> ConnectionScreen(
                                        bridgeState = bridgeState,
                                        aiSettingsState = aiSettingsState,
                                        onUpdateManualInputs = bridgeViewModel::updateManualInputs,
                                        onQrScanned = bridgeViewModel::onQrScanned,
                                        onConnect = bridgeViewModel::connect,
                                        onDisconnect = bridgeViewModel::disconnect,
                                        onToggleKeepScreenOn = bridgeViewModel::setKeepScreenOn,
                                        onToggleForegroundService = bridgeViewModel::setForegroundServiceEnabled,
                                        onSelectAiProvider = aiSettingsViewModel::onProviderSelected,
                                        onUpdateAiModel = aiSettingsViewModel::onModelNameChanged,
                                        onUpdateAiApiKey = aiSettingsViewModel::onApiKeyChanged,
                                        onSaveAiSettings = {
                                            aiSettingsViewModel.saveSettings()
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(
                                                    message = aiSavedMessage,
                                                    duration = SnackbarDuration.Short,
                                                )
                                            }
                                        },
                                        onTestAiConnection = aiSettingsViewModel::testConnection,
                                        onExitApp = {
                                            bridgeViewModel.shutdownForExit()
                                            val activity = context.findHostActivity()
                                            if (activity != null) {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                                    activity.finishAndRemoveTask()
                                                } else {
                                                    activity.finishAffinity()
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = lobbyState.matchFoundOverlay != null,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 0.94f, animationSpec = tween(180)),
        ) {
            val shownOverlay = lobbyState.matchFoundOverlay ?: lastMatchFoundOverlay
            if (shownOverlay != null) {
                GlobalMatchFoundOverlay(
                    overlayState = shownOverlay,
                    onAccept = {
                        postGameViewModel.closePostGameWithoutArchiving()
                        dispatchLobbyEvent(LobbyEvent.AcceptMatchFound)
                    },
                    onDecline = {
                        dispatchLobbyEvent(LobbyEvent.DeclineMatchFound)
                    },
                )
            }
        }

        if (showLobbyRuneEditor) {
            CustomRuneEditorSheet(
                initialPage = champSelectState.selectedRunePage.takeIf { it.isCustom },
                canApplyToLcu = champSelectState.canApplyLoadoutToLcu,
                applyDisabledReasonTr = champSelectState.loadoutDisabledReasonTr,
                onSavePage = { savedPage, applyImmediately ->
                    championSelectViewModel.onEvent(
                        ChampionSelectEvent.SaveCustomRunePage(
                            runePage = savedPage,
                            applyImmediately = applyImmediately,
                        )
                    )
                    Toast.makeText(
                        context,
                        context.getString(R.string.rune_editor_saved_toast, savedPage.nameTr),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onDismiss = { showLobbyRuneEditor = false },
            )
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
