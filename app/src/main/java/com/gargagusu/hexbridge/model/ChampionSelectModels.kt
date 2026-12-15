package com.gargagusu.hexbridge.model

enum class ChampionSelectPhase(val labelTr: String) {
    IDLE("Beklemede"),
    MATCH_FOUND("Maç Bulundu"),
    ROLE_ASSIGNED("Rol Atandı"),
    BAN_PHASE("Eş Zamanlı Ban Aşaması"),
    PICK_PHASE("Sıralı Seçim Aşaması"),
    SKIN_SELECT("Kostüm Seçimi"),
}

enum class DraftSide(val labelTr: String) {
    BLUE("Mavi"),
    RED("Kırmızı"),
}

/**
 * Klasik 5v5 Sıralı Seçim 1-2-2-2-2-1 tur düzeni.
 */
enum class DraftPickStep(
    val side: DraftSide,
    val slotIndices: List<Int>,
    val countBadge: String,
    val labelTr: String,
) {
    BLUE_1(DraftSide.BLUE, listOf(0), "1", "Mavi 1. Seçim"),
    RED_1_2(DraftSide.RED, listOf(0, 1), "2", "Kırmızı 2'li Seçim"),
    BLUE_2_3(DraftSide.BLUE, listOf(1, 2), "2", "Mavi 2'li Seçim"),
    RED_3_4(DraftSide.RED, listOf(2, 3), "2", "Kırmızı 2'li Seçim"),
    BLUE_4_5(DraftSide.BLUE, listOf(3, 4), "2", "Mavi 2'li Seçim"),
    RED_5(DraftSide.RED, listOf(4), "1", "Kırmızı Son Seçim"),
}

sealed interface ChampionLoadState {
    data object Loading : ChampionLoadState
    data class Success(
        val version: String,
        val usedFallbackVersion: Boolean,
        val totalCount: Int,
    ) : ChampionLoadState
    data class Error(
        val message: String,
        val usedFallbackVersion: Boolean,
    ) : ChampionLoadState
}

sealed interface SkinLoadState {
    data object Idle : SkinLoadState
    data object Loading : SkinLoadState
    data class Success(val skins: List<ChampionSkin>) : SkinLoadState
    data class Error(val message: String) : SkinLoadState
}

data class ChampionSkin(
    val skinId: Int = 0,
    val skinNum: Int = 0,
    val name: String,
    val isBase: Boolean = skinNum == 0,
)

data class ChampionSelectCandidate(
    val championId: String,
    val name: String,
    val tags: List<String> = emptyList(),
)

/**
 * LoL istemcisinden (LCU) gelecek gerçek oyuncu verileri.
 * İstemci bağlı değilse `isConnected = false` kalır; sahte istatistik/puan uydurulmaz.
 */
data class LcuPlayerChampionData(
    val isConnected: Boolean = false,
    val masteryPointsByChampionId: Map<String, Long> = emptyMap(),
    val roleHistoryChampionIds: Map<ChampionRole, List<String>> = emptyMap(),
)

data class TeamMemberLobbySlot(
    val slotId: String,
    val slotIndex: Int,
    val side: DraftSide,
    val role: ChampionRole?,
    val summonerName: String,
    val isLocalPlayer: Boolean = false,
    val intentChampionId: String? = null,
    val pickedChampionId: String? = null,
)

data class SummonerSpellOption(
    val spellId: String,
    val lcuSpellId: Int,
    val nameTr: String,
)

data class RunePageOption(
    val id: String,
    val nameTr: String,
    val treeTr: String,
    val subTreeTr: String,
    val primaryStyleId: Int,
    val subStyleId: Int,
    val selectedPerkIds: List<Int>,
    val isCustom: Boolean = false,
) {
    init {
        require(selectedPerkIds.size == 9) {
            "LCU rün sayfası tam 9 perk ID içermelidir (4 ana + 2 yan + 3 stat parçası)."
        }
    }
}

sealed interface LoadoutSyncState {
    data object Idle : LoadoutSyncState
    data class Sending(val labelTr: String) : LoadoutSyncState
    data class Success(val messageTr: String) : LoadoutSyncState
    data class Error(val messageTr: String) : LoadoutSyncState
}

sealed interface ChampionSelectEvent {
    data class UpdateLcuPlayerData(val data: LcuPlayerChampionData) : ChampionSelectEvent
    data class FilterByRole(val role: ChampionRole) : ChampionSelectEvent
    data class SearchQueryChanged(val query: String) : ChampionSelectEvent
    data class ToggleFavorite(val champion: ChampionSelectCandidate) : ChampionSelectEvent
    data class HighlightChampion(val champion: ChampionSelectCandidate) : ChampionSelectEvent
    data class BanChampion(val champion: ChampionSelectCandidate) : ChampionSelectEvent
    data class PickAndLockChampion(val champion: ChampionSelectCandidate) : ChampionSelectEvent
    data class SelectSummonerSpell(val slot: Int, val spell: SummonerSpellOption) : ChampionSelectEvent
    data class SelectRunePage(val runePage: RunePageOption) : ChampionSelectEvent
    data class SaveCustomRunePage(
        val runePage: RunePageOption,
        val applyImmediately: Boolean = false,
    ) : ChampionSelectEvent
    data class DeleteCustomRunePage(val pageId: String) : ChampionSelectEvent
    data object ApplySummonerSpellsToLcu : ChampionSelectEvent
    data object ApplyRunePageToLcu : ChampionSelectEvent
    data object ApplyLoadoutToLcu : ChampionSelectEvent
    data class OnLoadoutCommandResult(
        val commandType: String,
        val ok: Boolean,
        val errorMessage: String? = null,
    ) : ChampionSelectEvent
    data object DismissLoadoutFeedback : ChampionSelectEvent
    data class SyncGameflowPhase(val phase: String) : ChampionSelectEvent
    data class SelectSkin(val skin: ChampionSkin) : ChampionSelectEvent
    data class SyncLiveLcuSession(
        val subPhase: String,
        val timerSeconds: Int,
        val myRole: ChampionRole?,
        val isMyTurn: Boolean,
        val isChampionLocked: Boolean,
        val lockedChampionId: String?,
        val blueBans: List<String>,
        val redBans: List<String>,
        val blueTeam: List<TeamMemberLobbySlot>,
        val redTeam: List<TeamMemberLobbySlot>,
        val localSpell1Id: Int? = null,
        val localSpell2Id: Int? = null,
        val availableSkins: List<ChampionSkin> = emptyList(),
        val selectedSkinId: Int? = null,
    ) : ChampionSelectEvent
    data class SetLiveBridgeMode(val connected: Boolean) : ChampionSelectEvent
    data object DismissGuardWarning : ChampionSelectEvent
    data object RetryLoadChampions : ChampionSelectEvent
    data object RetryLoadSkins : ChampionSelectEvent
    data object ResetToIdle : ChampionSelectEvent
}

data class ChampionSelectUiState(
    val phase: ChampionSelectPhase = ChampionSelectPhase.IDLE,
    val myRole: ChampionRole? = null,
    val isMyTurn: Boolean = false,
    val draftStep: DraftPickStep? = null,
    val phaseTimerSeconds: Int = 20,
    val blueTeam: List<TeamMemberLobbySlot> = emptyList(),
    val redTeam: List<TeamMemberLobbySlot> = emptyList(),
    val blueBans: List<String> = emptyList(),
    val redBans: List<String> = emptyList(),
    val unavailableChampionIds: Set<String> = emptySet(),
    val teammateIntentChampionIds: Set<String> = emptySet(),
    val activeRoleFilter: ChampionRole = ChampionRole.ALL,
    val searchQuery: String = "",
    val ddragonVersion: String = "15.24.1",
    val usedFallbackVersion: Boolean = false,
    val loadState: ChampionLoadState = ChampionLoadState.Loading,
    val lcuPlayerData: LcuPlayerChampionData = LcuPlayerChampionData(),
    val allChampions: List<ChampionSelectCandidate> = emptyList(),
    val favoriteChampionIds: Set<String> = emptySet(),
    val gridChampions: List<ChampionSelectCandidate> = emptyList(),
    val highlightedChampion: ChampionSelectCandidate? = null,
    val selectedChampion: ChampionSelectCandidate? = null,
    val skinLoadState: SkinLoadState = SkinLoadState.Idle,
    val availableSkins: List<ChampionSkin> = emptyList(),
    val isChampionLocked: Boolean = false,
    val selectedSkinId: Int? = null,
    val selectedSkinNum: Int? = null,
    val selectedSpell1: SummonerSpellOption = SummonerSpellOption("SummonerFlash", 4, "Sıçra"),
    val selectedSpell2: SummonerSpellOption = SummonerSpellOption("SummonerDot", 14, "Tutuştur"),
    val selectedRunePage: RunePageOption = RunePageOption(
        id = "electrocute",
        nameTr = "Elektrik Ver",
        treeTr = "Hakimiyet",
        subTreeTr = "Büyücülük",
        primaryStyleId = 8100,
        subStyleId = 8200,
        selectedPerkIds = listOf(8112, 8143, 8140, 8106, 8226, 8210, 5008, 5008, 5001),
    ),
    val customRunePages: List<RunePageOption> = emptyList(),
    val isBridgeConnected: Boolean = false,
    val lcuGameflowPhase: String = "None",
    val loadoutSyncState: LoadoutSyncState = LoadoutSyncState.Idle,
    val guardWarningMessage: String? = null,
) {
    val bannedChampionIds: Set<String>
        get() = (blueBans + redBans).toSet()

    val isInChampSelectPhase: Boolean
        get() = lcuGameflowPhase.equals("ChampSelect", ignoreCase = true) &&
            (phase == ChampionSelectPhase.BAN_PHASE ||
                phase == ChampionSelectPhase.PICK_PHASE ||
                phase == ChampionSelectPhase.SKIN_SELECT)

    val canApplyLoadoutToLcu: Boolean
        get() = isBridgeConnected && isInChampSelectPhase

    val loadoutDisabledReasonTr: String?
        get() = when {
            !isBridgeConnected -> "PC Köprüsü bağlı değil"
            !isInChampSelectPhase -> "Yalnızca Şampiyon Seçiminde aktif"
            else -> null
        }

    val phaseStatusBannerTr: String
        get() = when (phase) {
            ChampionSelectPhase.IDLE -> "Beklemede"
            ChampionSelectPhase.MATCH_FOUND -> "Maç Bulundu"
            ChampionSelectPhase.ROLE_ASSIGNED -> myRole?.let { "Rolün: ${it.labelTr}" } ?: "Rol Atandı"
            ChampionSelectPhase.BAN_PHASE -> "Eş Zamanlı Ban Aşaması"
            ChampionSelectPhase.PICK_PHASE -> {
                val stepLabel = draftStep?.labelTr ?: "Sıralı Seçim"
                val turnSuffix = if (isMyTurn) "Seçim Sırası Sende" else "Sıranız Bekleniyor"
                "$stepLabel — $turnSuffix"
            }
            ChampionSelectPhase.SKIN_SELECT -> "Şampiyon Kilitlendi — Kostüm Seçimi"
        }
}
