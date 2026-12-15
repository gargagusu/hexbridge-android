package com.gargagusu.hexbridge.model

enum class LobbyGameMode(val labelTr: String, val queueCode: String) {
    DRAFT_5V5("5v5 Sıralı Seçim", "NORMAL_DRAFT_5X5"),
    RANKED_SOLO_DUO("Dereceli Tek / Çift", "RANKED_SOLO_5X5"),
    RANKED_FLEX("Esnek Dereceli", "RANKED_FLEX_SR"),
}

enum class QueueCategory(val labelTr: String) {
    SUMMONERS_RIFT("Sihirdar Vadisi"),
    ARAM("ARAM"),
    CUSTOM("Özel Lobi"),
    OTHER("Diğer Aktif Modlar"),
}

/**
 * League Client (LCU) `/lol-gameflow/v1/available-queues` veya `/lol-game-queues/v1/queues`
 * uç noktasından gelen gerçek ve o an aktif oyun kuyruğu.
 */
data class LcuAvailableQueue(
    val queueId: Int,
    val name: String,
    val shortName: String = "",
    val description: String = "",
    val gameMode: String = "",
    val mapId: Int = 11,
    val isCustom: Boolean = false,
    val isRanked: Boolean = false,
    val isAvailable: Boolean = true,
    val showPositionSelector: Boolean = false,
    val maxLobbySize: Int = 5,
    val queueAvailability: String = "Available",
    val category: QueueCategory = QueueCategory.OTHER,
) {
    val displayTitleTr: String
        get() = name.ifBlank { shortName }.ifBlank { "Kuyruk #$queueId" }

    val requiresRoleSelection: Boolean
        get() = !isCustom && showPositionSelector
}

enum class LobbyLiveStatus {
    CLOSED,
    IN_LOBBY,
    SEARCHING,
}

data class LobbySlot(
    val slotIndex: Int,
    val summonerName: String? = null,
    val tagLine: String? = null,
    val titleOrFrameLabelTr: String? = null,
    val isHost: Boolean = false,
    val isLocalPlayer: Boolean = false,
    val primaryRole: ChampionRole? = null,
    val secondaryRole: ChampionRole? = null,
    val isReady: Boolean = false,
) {
    val isEmpty: Boolean
        get() = summonerName == null
}

data class MatchFoundOverlayState(
    val assignedRole: ChampionRole,
    val gameMode: LobbyGameMode,
    val remainingSeconds: Int,
    val totalSeconds: Int,
    val gameModeLabelTr: String = gameMode.labelTr,
    val requiresRoleSelection: Boolean = true,
)

sealed interface LobbyEvent {
    data class CreateLobby(val gameMode: LobbyGameMode = LobbyGameMode.DRAFT_5V5) : LobbyEvent
    data class CreateLobbyForQueue(val queue: LcuAvailableQueue) : LobbyEvent
    data object DisbandOrLeaveLobby : LobbyEvent
    data class SelectGameMode(val gameMode: LobbyGameMode) : LobbyEvent
    data class SelectQueue(val queue: LcuAvailableQueue) : LobbyEvent
    data object RefreshAvailableQueues : LobbyEvent
    data class SyncAvailableQueues(val queues: List<LcuAvailableQueue>) : LobbyEvent
    data class SetAvailableQueuesLoading(val loading: Boolean) : LobbyEvent
    data class SetAvailableQueuesError(val errorTr: String?) : LobbyEvent
    data class SetLobbyError(val errorTr: String?) : LobbyEvent
    data object DismissLobbyError : LobbyEvent
    data class SelectPrimaryRole(val role: ChampionRole) : LobbyEvent
    data class SelectSecondaryRole(val role: ChampionRole) : LobbyEvent
    data object StartMatchSearch : LobbyEvent
    data object CancelMatchSearch : LobbyEvent
    data class TriggerMatchFound(
        val assignedRole: ChampionRole? = null,
        val timeoutSeconds: Int = 12,
    ) : LobbyEvent
    data object AcceptMatchFound : LobbyEvent
    data object DeclineMatchFound : LobbyEvent
    data class DismissMatchFoundOverlay(val reason: String = "CLOSED") : LobbyEvent
    data class OpenChampionSelectFromLcu(val role: ChampionRole? = null) : LobbyEvent
    data class SyncLiveGameflow(val phase: String, val queueId: Int? = null) : LobbyEvent
    data class SetLiveBridgeMode(val connected: Boolean) : LobbyEvent
    data class SyncLiveLobby(
        val isActive: Boolean,
        val slots: List<LobbySlot>,
        val queueId: Int? = null,
        val localPrimaryRole: ChampionRole? = null,
        val localSecondaryRole: ChampionRole? = null,
        val isSearching: Boolean? = null,
        val searchElapsedSeconds: Int? = null,
        val gameflowPhase: String? = null,
    ) : LobbyEvent
    data class SyncLiveMatchmaking(
        val isSearching: Boolean,
        val elapsedSeconds: Int? = null,
    ) : LobbyEvent
    data object MarkCommandPending : LobbyEvent
    data object ClearCommandPending : LobbyEvent
    data object EndMatchAndReturnToLobby : LobbyEvent
    data object RefreshFriends : LobbyEvent
    data class SyncFriends(val friends: List<LcuFriend>) : LobbyEvent
    data class InviteFriend(val summonerId: Long) : LobbyEvent
    data class SetFriendsLoading(val loading: Boolean) : LobbyEvent
    data class SetFriendsError(val errorTr: String?) : LobbyEvent
}

data class LobbyUiState(
    val isLobbyActive: Boolean = false,
    val isSearchingMatch: Boolean = false,
    val searchElapsedSeconds: Int = 0,
    val lcuConnected: Boolean = false,
    val isCommandSyncing: Boolean = false,
    val liveQueueId: Int? = null,
    val selectedQueueId: Int? = 400,
    val availableQueues: List<LcuAvailableQueue> = DEFAULT_FALLBACK_QUEUES,
    val isUsingFallbackQueues: Boolean = true,
    val isLoadingQueues: Boolean = false,
    val queuesErrorTr: String? = null,
    val friends: List<LcuFriend> = emptyList(),
    val isLoadingFriends: Boolean = false,
    val friendsErrorTr: String? = null,
    val lastLobbyErrorTr: String? = null,
    val gameMode: LobbyGameMode = LobbyGameMode.DRAFT_5V5,
    val primaryRole: ChampionRole = ChampionRole.MID,
    val secondaryRole: ChampionRole = ChampionRole.TOP,
    val slots: List<LobbySlot> = emptyList(),
    val matchFoundOverlay: MatchFoundOverlayState? = null,
    val isChampionSelectOpen: Boolean = false,
    val lastAcceptedRole: ChampionRole? = null,
) {
    val liveStatus: LobbyLiveStatus
        get() = when {
            isSearchingMatch -> LobbyLiveStatus.SEARCHING
            isLobbyActive -> LobbyLiveStatus.IN_LOBBY
            else -> LobbyLiveStatus.CLOSED
        }

    /**
     * Aktif LCU lobisindeki veya kullanıcının seçtiği geçerli LCU kuyruğu.
     */
    val activeQueue: LcuAvailableQueue?
        get() {
            val activeList = availableQueues.filter { it.isAvailable }
            if (activeList.isEmpty()) return null
            if (isLobbyActive && liveQueueId != null) {
                activeList.firstOrNull { it.queueId == liveQueueId }?.let { return it }
            }
            if (selectedQueueId != null) {
                activeList.firstOrNull { it.queueId == selectedQueueId }?.let { return it }
            }
            return activeList.firstOrNull()
        }

    val liveQueueExtraLabelTr: String?
        get() {
            val fromActive = activeQueue?.displayTitleTr
            if (!fromActive.isNullOrBlank()) return fromActive
            return when (liveQueueId) {
                null -> null
                400 -> "Sıralı Seçim"
                420 -> "Dereceli Tek / Çift"
                430 -> "Kapalı Seçim (5v5)"
                440 -> "Dereceli Esnek"
                450 -> "ARAM"
                480, 490 -> "Hızlı Oyun"
                900, 1900 -> "URF"
                1700 -> "Arena"
                1090, 1100 -> "TFT"
                0 -> "Özel Lobi"
                else -> "Kuyruk #$liveQueueId"
            }
        }

    val displayedModeLabelTr: String
        get() = activeQueue?.displayTitleTr
            ?: liveQueueExtraLabelTr
            ?: if (lcuConnected) "Aktif Mod Seçin" else gameMode.labelTr

    /**
     * Seçili veya aktif oyun modunun koridor seçimi (1. / 2. koridor) gerektirip gerektirmediği.
     * ARAM, Arena, TFT, Özel Lobi vb. modlarda false döner.
     */
    val requiresRoleSelection: Boolean
        get() {
            activeQueue?.let { return it.requiresRoleSelection }
            if (liveQueueId != null) {
                return liveQueueId in POSITION_SELECT_QUEUE_IDS
            }
            return !lcuConnected || availableQueues.isEmpty()
        }

    val canCreateSelectedLobby: Boolean
        get() = lcuConnected && activeQueue != null && activeQueue!!.isAvailable

    val occupiedSlotCount: Int
        get() = slots.count { !it.isEmpty }

    val formattedSearchTime: String
        get() {
            val mins = searchElapsedSeconds / 60
            val secs = searchElapsedSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }

    companion object {
        val POSITION_SELECT_QUEUE_IDS: Set<Int> = setOf(400, 420, 440, 700)

        /**
         * PC Köprüsü bağlı değilken veya boş/hatalı kuyruk listesi döndüğünde
         * varsayılan olarak sunulan 4 temel yedek oyun modu.
         */
        val DEFAULT_FALLBACK_QUEUES: List<LcuAvailableQueue> = listOf(
            LcuAvailableQueue(
                queueId = 400,
                name = "Sıralı Seçim",
                shortName = "Sıralı",
                description = "Standart 5v5 yasaklama ve koridor seçimli maç.",
                gameMode = "CLASSIC",
                mapId = 11,
                isCustom = false,
                isRanked = false,
                isAvailable = true,
                showPositionSelector = true,
                maxLobbySize = 5,
                queueAvailability = "Available",
                category = QueueCategory.SUMMONERS_RIFT,
            ),
            LcuAvailableQueue(
                queueId = 420,
                name = "Dereceli Tek/Çift",
                shortName = "Tek/Çift",
                description = "Tek veya çift oyuncuyla rekabetçi dereceli sıra.",
                gameMode = "CLASSIC",
                mapId = 11,
                isCustom = false,
                isRanked = true,
                isAvailable = true,
                showPositionSelector = true,
                maxLobbySize = 2,
                queueAvailability = "Available",
                category = QueueCategory.SUMMONERS_RIFT,
            ),
            LcuAvailableQueue(
                queueId = 440,
                name = "Dereceli Esnek",
                shortName = "Esnek",
                description = "1, 2, 3 veya 5 kişilik ekip halinde dereceli sıra.",
                gameMode = "CLASSIC",
                mapId = 11,
                isCustom = false,
                isRanked = true,
                isAvailable = true,
                showPositionSelector = true,
                maxLobbySize = 5,
                queueAvailability = "Available",
                category = QueueCategory.SUMMONERS_RIFT,
            ),
            LcuAvailableQueue(
                queueId = 450,
                name = "ARAM",
                shortName = "ARAM",
                description = "Sonsuz Uçurum haritasında tek koridorlu 5v5 rastgele şampiyon savaşı.",
                gameMode = "ARAM",
                mapId = 12,
                isCustom = false,
                isRanked = false,
                isAvailable = true,
                showPositionSelector = false,
                maxLobbySize = 5,
                queueAvailability = "Available",
                category = QueueCategory.ARAM,
            ),
        )

        val selectableRoles: List<ChampionRole> = listOf(
            ChampionRole.TOP,
            ChampionRole.JUNGLE,
            ChampionRole.MID,
            ChampionRole.ADC,
            ChampionRole.SUPPORT,
        )
    }
}

data class LcuFriend(
    val summonerId: Long,
    val puuid: String,
    val gameName: String,
    val tagLine: String,
    val status: String,
    val statusMessage: String = "",
    val iconId: Int = 0,
    val isInvited: Boolean = false,
) {
    val displayNameWithTag: String
        get() = if (tagLine.isNotBlank()) "$gameName#$tagLine" else gameName

    val isOnline: Boolean
        get() = status.lowercase() in setOf("online", "away", "ingame")
}

