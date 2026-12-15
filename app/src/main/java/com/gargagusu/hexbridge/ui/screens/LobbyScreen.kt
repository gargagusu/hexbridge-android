package com.gargagusu.hexbridge.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.WildRiftGold
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.LobbyEvent
import com.gargagusu.hexbridge.model.LobbySlot
import com.gargagusu.hexbridge.model.LobbyUiState
import com.gargagusu.hexbridge.ui.components.WildRiftBottomActionBar
import com.gargagusu.hexbridge.ui.components.WildRiftCenterBanner
import com.gargagusu.hexbridge.ui.components.WildRiftHextechBackground
import com.gargagusu.hexbridge.ui.components.WildRiftLobbyErrorBanner
import com.gargagusu.hexbridge.ui.components.WildRiftModeSelectorSheet
import com.gargagusu.hexbridge.ui.components.WildRiftRolePickerSheet
import com.gargagusu.hexbridge.ui.components.WildRiftSideWingColumn
import com.gargagusu.hexbridge.ui.components.WildRiftSlotFeedbackBanner
import com.gargagusu.hexbridge.ui.components.WildRiftTopModeBar
import com.gargagusu.hexbridge.ui.components.WildRiftFriendInviteModal
import com.gargagusu.hexbridge.ui.components.tactilePressScale
import kotlinx.coroutines.delay

/**
 * Wild Rift Esintili İnteraktif Dikey Sancak Lobi Ekranı:
 * - Üstte tıklanabilir mod şeridi (LCU'daki tüm aktif modları aranabilir/gruplanabilir çekmecede açar)
 *   ve aktifse lobiyi boz butonu.
 * - Ortada sivri alt uçlu koyu lacivert + altın/turkuaz çerçeveli oyuncu sancağı ve sağ/sol kanatlarda
 *   interaktif "+" slotları veya takım arkadaşlarının mini sancakları.
 * - Koridor seçimi gerektiren modlarda 1./2. koridor seçici aktif; ARAM/Arena/Özel vb. modlarda gizlenir.
 * - Altta dinamik aksiyon barı: parlak turkuaz "LOBİ KUR" / "MAÇ ARA" veya animasyonlu sıra arama & iptal.
 */
@Composable
fun LobbyScreen(
    uiState: LobbyUiState,
    onEvent: (LobbyEvent) -> Unit,
    onOpenRuneEditor: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showRolePickerSheet by remember { mutableStateOf(false) }
    var showModePickerSheet by remember { mutableStateOf(false) }
    var showFriendInviteModal by remember { mutableStateOf(false) }
    var slotFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var slotFeedbackCanCreateLobby by remember { mutableStateOf(false) }

    // Koridorsuz moda geçildiğinde açıksa koridor seçiciyi kapat
    LaunchedEffect(uiState.requiresRoleSelection) {
        if (!uiState.requiresRoleSelection && showRolePickerSheet) {
            showRolePickerSheet = false
        }
    }

    // Slot geri bildirimi 5 sn sonra yumuşakça kapanır
    LaunchedEffect(slotFeedbackMessage) {
        if (slotFeedbackMessage != null) {
            delay(5_000L)
            slotFeedbackMessage = null
            slotFeedbackCanCreateLobby = false
        }
    }

    // Lobi aktifleşince eski "lobi kur" önerisini temizle
    LaunchedEffect(uiState.isLobbyActive) {
        if (uiState.isLobbyActive && slotFeedbackCanCreateLobby) {
            slotFeedbackMessage = null
            slotFeedbackCanCreateLobby = false
        }
    }

    val localPlayer = remember(uiState.slots) {
        uiState.slots.firstOrNull { it.isLocalPlayer }
            ?: uiState.slots.firstOrNull { !it.isEmpty }
    }
    val teammates = remember(uiState.slots, localPlayer) {
        uiState.slots
            .filter { !it.isEmpty && it != localPlayer }
            .take(4)
    }

    val handleEmptySlotClick: (Int) -> Unit = { slotNumber ->
        showFriendInviteModal = true
        onEvent(LobbyEvent.RefreshFriends)
    }

    val handleTeammateClick: (LobbySlot) -> Unit = { mate ->
        val readyLabel = context.getString(
            if (mate.isReady) R.string.lobby_ready_badge else R.string.lobby_not_ready_badge,
        )
        val rolesText = if (uiState.requiresRoleSelection) {
            listOfNotNull(mate.primaryRole?.labelTr, mate.secondaryRole?.labelTr)
                .joinToString(" / ")
                .ifBlank { context.getString(R.string.lobby_wr_teammate_roles_pending) }
        } else {
            uiState.displayedModeLabelTr
        }
        slotFeedbackCanCreateLobby = false
        slotFeedbackMessage = context.getString(
            R.string.lobby_wr_teammate_feedback_format,
            mate.summonerName.orEmpty(),
            readyLabel,
            rolesText,
        )
    }

    val triggerCreateSelectedLobby: () -> Unit = {
        val selected = uiState.activeQueue
        if (selected != null) {
            onEvent(LobbyEvent.CreateLobbyForQueue(selected))
        } else {
            onEvent(LobbyEvent.CreateLobby(uiState.gameMode))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("lobby_screen_root"),
        contentAlignment = Alignment.TopCenter,
    ) {
        WildRiftHextechBackground(
            isLobbyActive = uiState.isLobbyActive,
            isSearchingMatch = uiState.isSearchingMatch,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
        ) {
            // 1. Üst İnteraktif Mod Şeridi (tüm aktif LCU modları) + Hızlı Özel Rün Diz Butonu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WildRiftTopModeBar(
                    activeQueue = uiState.activeQueue,
                    displayedModeTitle = uiState.displayedModeLabelTr,
                    activeQueuesCount = uiState.availableQueues.size,
                    isLoadingQueues = uiState.isLoadingQueues,
                    isLobbyActive = uiState.isLobbyActive,
                    isSearchingMatch = uiState.isSearchingMatch,
                    occupiedSlots = uiState.occupiedSlotCount,
                    formattedSearchTime = uiState.formattedSearchTime,
                    isCommandSyncing = uiState.isCommandSyncing,
                    onOpenModePicker = {
                        if (uiState.lcuConnected && !uiState.isLoadingQueues) {
                            onEvent(LobbyEvent.RefreshAvailableQueues)
                        }
                        showModePickerSheet = true
                    },
                    onDisbandLobby = { onEvent(LobbyEvent.DisbandOrLeaveLobby) },
                    modifier = Modifier.weight(1f),
                )

                if (onOpenRuneEditor != null) {
                    val runeQuickInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .size(54.dp)
                            .tactilePressScale(runeQuickInteraction, pressedScale = 0.92f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = runeQuickInteraction,
                                indication = ripple(color = WildRiftGold.copy(alpha = 0.28f)),
                                onClick = onOpenRuneEditor,
                            )
                            .testTag("lobby_open_custom_rune_editor_btn"),
                        shape = RoundedCornerShape(14.dp),
                        color = HextechGoldContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.2.dp, WildRiftGold.copy(alpha = 0.78f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = stringResource(R.string.lobby_open_runes_cd),
                                tint = WildRiftGold,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // 2. Merkez Sancak & Kanat Slotları Sahnesi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("lobby_screen_list"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    // Sol kanat (Slot 2 & Slot 4)
                    WildRiftSideWingColumn(
                        topSlot = teammates.getOrNull(0),
                        bottomSlot = teammates.getOrNull(2),
                        topSlotIndex = 2,
                        bottomSlotIndex = 4,
                        onEmptySlotClick = handleEmptySlotClick,
                        onTeammateClick = handleTeammateClick,
                    )

                    // Merkez Oyuncu Sancağı
                    WildRiftCenterBanner(
                        localPlayer = localPlayer,
                        isLobbyActive = uiState.isLobbyActive,
                        isSearchingMatch = uiState.isSearchingMatch,
                        primaryRole = uiState.primaryRole,
                        secondaryRole = uiState.secondaryRole,
                        requiresRoleSelection = uiState.requiresRoleSelection,
                        modeLabelTr = uiState.displayedModeLabelTr,
                        onOpenRolePicker = {
                            if (uiState.requiresRoleSelection) {
                                showRolePickerSheet = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 176.dp, max = 236.dp),
                    )

                    // Sağ kanat (Slot 3 & Slot 5)
                    WildRiftSideWingColumn(
                        topSlot = teammates.getOrNull(1),
                        bottomSlot = teammates.getOrNull(3),
                        topSlotIndex = 3,
                        bottomSlotIndex = 5,
                        onEmptySlotClick = handleEmptySlotClick,
                        onTeammateClick = handleTeammateClick,
                    )
                }
            }

            // Gerçek LCU lobi kurma / mod hatası bandı
            WildRiftLobbyErrorBanner(
                errorMessage = uiState.lastLobbyErrorTr,
                onDismiss = { onEvent(LobbyEvent.DismissLobbyError) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // "+" Slot veya takım arkadaşı tıklandığında çıkan bilgilendirici geri bildirim şeridi
            WildRiftSlotFeedbackBanner(
                message = slotFeedbackMessage,
                showCreateAction = slotFeedbackCanCreateLobby && !uiState.isLobbyActive,
                onCreateLobby = triggerCreateSelectedLobby,
                onDismiss = {
                    slotFeedbackMessage = null
                    slotFeedbackCanCreateLobby = false
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // 3. Dinamik Alt Aksiyon Barı
            WildRiftBottomActionBar(
                isLobbyActive = uiState.isLobbyActive,
                isSearchingMatch = uiState.isSearchingMatch,
                formattedSearchTime = uiState.formattedSearchTime,
                primaryRole = uiState.primaryRole,
                secondaryRole = uiState.secondaryRole,
                requiresRoleSelection = uiState.requiresRoleSelection,
                isCommandSyncing = uiState.isCommandSyncing,
                onOpenRolePicker = {
                    if (uiState.requiresRoleSelection) {
                        showRolePickerSheet = true
                    }
                },
                onCreateLobby = triggerCreateSelectedLobby,
                onStartSearch = { onEvent(LobbyEvent.StartMatchSearch) },
                onCancelSearch = { onEvent(LobbyEvent.CancelMatchSearch) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }

    if (showModePickerSheet) {
        WildRiftModeSelectorSheet(
            lcuConnected = uiState.lcuConnected,
            availableQueues = uiState.availableQueues,
            isUsingFallbackQueues = uiState.isUsingFallbackQueues,
            selectedQueueId = uiState.activeQueue?.queueId ?: uiState.selectedQueueId,
            isLoadingQueues = uiState.isLoadingQueues,
            queuesErrorTr = uiState.queuesErrorTr,
            onSelectQueue = { queue -> onEvent(LobbyEvent.SelectQueue(queue)) },
            onRefreshQueues = { onEvent(LobbyEvent.RefreshAvailableQueues) },
            onDismiss = { showModePickerSheet = false },
        )
    }

    if (showRolePickerSheet && uiState.requiresRoleSelection) {
        WildRiftRolePickerSheet(
            primaryRole = uiState.primaryRole,
            secondaryRole = uiState.secondaryRole,
            onSelectPrimary = { role -> onEvent(LobbyEvent.SelectPrimaryRole(role)) },
            onSelectSecondary = { role -> onEvent(LobbyEvent.SelectSecondaryRole(role)) },
            onDismiss = { showRolePickerSheet = false },
        )
    }

    if (showFriendInviteModal) {
        WildRiftFriendInviteModal(
            lcuConnected = uiState.lcuConnected,
            friends = uiState.friends,
            isLoadingFriends = uiState.isLoadingFriends,
            friendsErrorTr = uiState.friendsErrorTr,
            onLoadFriends = { onEvent(LobbyEvent.RefreshFriends) },
            onInviteFriend = { summonerId: Long -> onEvent(LobbyEvent.InviteFriend(summonerId)) },
            onDismiss = { showFriendInviteModal = false },
        )
    }
}
