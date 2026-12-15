package com.gargagusu.hexbridge.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gargagusu.hexbridge.bridge.LcuCommandContract
import com.gargagusu.hexbridge.data.CustomRunePagesStore
import com.gargagusu.hexbridge.data.DDragonChampionsResult
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.data.FavoriteChampionsStore
import com.gargagusu.hexbridge.data.MetaByRoleRepository
import com.gargagusu.hexbridge.model.ChampionLoadState
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSelectCandidate
import com.gargagusu.hexbridge.model.ChampionSelectEvent
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.ChampionSelectUiState
import com.gargagusu.hexbridge.model.ChampionSkin
import com.gargagusu.hexbridge.model.LoadoutSyncState
import com.gargagusu.hexbridge.model.SkinLoadState
import com.gargagusu.hexbridge.model.TeamMemberLobbySlot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

/**
 * Yalnızca gerçek PC Köprüsü (LCU Bridge) üzerinden gelen canlı şampiyon seçme/yasaklama
 * oturumu verileriyle çalışır. Sahte takım, sahte ban veya simülasyon verisi üretmez.
 */
class ChampionSelectViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val favoritesStore = FavoriteChampionsStore(application)
    private val customRunePagesStore = CustomRunePagesStore(application)
    private val roleHintMap: Map<ChampionRole, List<String>> =
        MetaByRoleRepository.loadMetaByRole(application.assets)
    private val trCollator: Collator = runCatching {
        Collator.getInstance(Locale("tr", "TR"))
    }.getOrElse { Collator.getInstance() }

    private val _uiState = MutableStateFlow(ChampionSelectUiState())
    val uiState: StateFlow<ChampionSelectUiState> = _uiState.asStateFlow()

    private var championsFetchJob: Job? = null
    private var skinFetchJob: Job? = null
    private var loadoutTimeoutJob: Job? = null
    private var pendingSkinChampionId: String? = null
    private val pendingLoadoutCommands = mutableSetOf<String>()

    /** PC Köprü WebSocket komut yönlendiricisi (yalnızca canlı bağlantıda gönderir ve iletim sonucunu döner). */
    var onLcuCommand: ((String) -> Boolean)? = null

    init {
        val savedFavorites = runCatching { favoritesStore.loadFavorites() }.getOrDefault(emptySet())
        val savedCustomRunes = runCatching { customRunePagesStore.loadCustomPages() }.getOrDefault(emptyList())
        _uiState.update { state ->
            state.copy(
                favoriteChampionIds = savedFavorites,
                customRunePages = savedCustomRunes,
                loadState = ChampionLoadState.Loading,
            )
        }
        fetchChampionsFromDataDragon()
    }

    fun onEvent(event: ChampionSelectEvent) {
        when (event) {
            is ChampionSelectEvent.UpdateLcuPlayerData -> handleUpdateLcuData(event)
            is ChampionSelectEvent.FilterByRole -> handleRoleFilter(event)
            is ChampionSelectEvent.SearchQueryChanged -> handleSearchQuery(event)
            is ChampionSelectEvent.ToggleFavorite -> handleToggleFavorite(event)
            is ChampionSelectEvent.HighlightChampion -> handleHighlightChampion(event)
            is ChampionSelectEvent.BanChampion -> handleBanChampion(event)
            is ChampionSelectEvent.PickAndLockChampion -> handlePickAndLock(event)
            is ChampionSelectEvent.SelectSummonerSpell -> handleSelectSpell(event)
            is ChampionSelectEvent.SelectRunePage -> handleSelectRune(event)
            is ChampionSelectEvent.SaveCustomRunePage -> handleSaveCustomRunePage(event)
            is ChampionSelectEvent.DeleteCustomRunePage -> handleDeleteCustomRunePage(event.pageId)
            ChampionSelectEvent.ApplySummonerSpellsToLcu -> handleApplySummonerSpellsToLcu()
            ChampionSelectEvent.ApplyRunePageToLcu -> handleApplyRunePageToLcu()
            ChampionSelectEvent.ApplyLoadoutToLcu -> handleApplyLoadoutToLcu()
            is ChampionSelectEvent.OnLoadoutCommandResult -> handleLoadoutCommandResult(event)
            ChampionSelectEvent.DismissLoadoutFeedback -> {
                cancelLoadoutTimeout()
                pendingLoadoutCommands.clear()
                _uiState.update { it.copy(loadoutSyncState = LoadoutSyncState.Idle) }
            }
            is ChampionSelectEvent.SyncGameflowPhase -> handleSyncGameflowPhase(event.phase)
            is ChampionSelectEvent.SelectSkin -> handleSelectSkin(event)
            is ChampionSelectEvent.SyncLiveLcuSession -> handleSyncLiveLcuSession(event)
            is ChampionSelectEvent.SetLiveBridgeMode -> handleSetLiveBridgeMode(event.connected)
            ChampionSelectEvent.DismissGuardWarning -> _uiState.update { it.copy(guardWarningMessage = null) }
            ChampionSelectEvent.RetryLoadChampions -> fetchChampionsFromDataDragon()
            ChampionSelectEvent.RetryLoadSkins -> refreshOwnedSkinsState()
            ChampionSelectEvent.ResetToIdle -> handleResetToIdle()
        }
    }

    private fun handleSetLiveBridgeMode(connected: Boolean) {
        if (!connected) {
            cancelLoadoutTimeout()
            pendingLoadoutCommands.clear()
            handleResetToIdle()
            _uiState.update { state ->
                recomputeGrid(
                    state.copy(
                        isBridgeConnected = false,
                        lcuGameflowPhase = "None",
                        loadoutSyncState = LoadoutSyncState.Idle,
                        lcuPlayerData = state.lcuPlayerData.copy(isConnected = false),
                    )
                )
            }
        } else {
            _uiState.update { state ->
                recomputeGrid(
                    state.copy(
                        isBridgeConnected = true,
                        lcuPlayerData = state.lcuPlayerData.copy(isConnected = true),
                    )
                )
            }
        }
    }

    private fun handleSyncGameflowPhase(phase: String) {
        val normalized = phase.trim().ifEmpty { "None" }
        _uiState.update { state ->
            val clearLoadout = !normalized.equals("ChampSelect", ignoreCase = true)
            if (clearLoadout) {
                cancelLoadoutTimeout()
                pendingLoadoutCommands.clear()
            }
            state.copy(
                lcuGameflowPhase = normalized,
                loadoutSyncState = if (clearLoadout) LoadoutSyncState.Idle else state.loadoutSyncState,
            )
        }
    }

    private fun fetchChampionsFromDataDragon() {
        championsFetchJob?.cancel()
        _uiState.update { it.copy(loadState = ChampionLoadState.Loading) }

        championsFetchJob = viewModelScope.launch {
            when (val result = DDragonUrlProvider.fetchAllChampionsOnce()) {
                is DDragonChampionsResult.Success -> {
                    _uiState.update { current ->
                        val updated = recomputeGrid(
                            current.copy(
                                ddragonVersion = result.version,
                                usedFallbackVersion = result.usedFallbackVersion,
                                allChampions = result.champions,
                                loadState = ChampionLoadState.Success(
                                    version = result.version,
                                    usedFallbackVersion = result.usedFallbackVersion,
                                    totalCount = result.champions.size,
                                ),
                            )
                        )

                        val pendingId = pendingSkinChampionId
                        if (pendingId != null && updated.phase == ChampionSelectPhase.SKIN_SELECT) {
                            val match = result.champions.firstOrNull { it.championId.equals(pendingId, ignoreCase = true) }
                            if (match != null) {
                                pendingSkinChampionId = null
                                val ownedSkins = resolveOwnedSkins(
                                    isBridgeConnected = updated.isBridgeConnected,
                                    availableSkins = updated.availableSkins,
                                    champion = match,
                                )
                                val chosen = pickSelectedSkin(
                                    skins = ownedSkins,
                                    preferredSkinId = updated.selectedSkinId,
                                    preferredSkinNum = updated.selectedSkinNum,
                                )
                                return@update updated.copy(
                                    highlightedChampion = match,
                                    selectedChampion = match,
                                    skinLoadState = SkinLoadState.Success(ownedSkins),
                                    selectedSkinId = chosen.skinId,
                                    selectedSkinNum = chosen.skinNum,
                                )
                            }
                        }

                        val refreshedHighlight = current.highlightedChampion?.let { old ->
                            result.champions.firstOrNull { it.championId == old.championId }
                        } ?: if (updated.phase == ChampionSelectPhase.BAN_PHASE ||
                            updated.phase == ChampionSelectPhase.PICK_PHASE
                        ) {
                            findFirstAllowedChampion(updated)
                        } else {
                            null
                        }

                        updated.copy(highlightedChampion = refreshedHighlight)
                    }
                }

                is DDragonChampionsResult.Error -> {
                    _uiState.update { current ->
                        recomputeGrid(
                            current.copy(
                                ddragonVersion = result.version,
                                usedFallbackVersion = result.usedFallbackVersion,
                                allChampions = emptyList(),
                                loadState = ChampionLoadState.Error(
                                    message = result.message,
                                    usedFallbackVersion = result.usedFallbackVersion,
                                ),
                                highlightedChampion = null,
                                selectedChampion = null,
                                skinLoadState = SkinLoadState.Idle,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun handleUpdateLcuData(event: ChampionSelectEvent.UpdateLcuPlayerData) {
        _uiState.update { state ->
            recomputeGrid(state.copy(lcuPlayerData = event.data))
        }
    }

    private fun handleRoleFilter(event: ChampionSelectEvent.FilterByRole) {
        _uiState.update { state ->
            recomputeGrid(state.copy(activeRoleFilter = event.role))
        }
    }

    private fun handleSearchQuery(event: ChampionSelectEvent.SearchQueryChanged) {
        _uiState.update { state ->
            recomputeGrid(state.copy(searchQuery = event.query))
        }
    }

    private fun handleToggleFavorite(event: ChampionSelectEvent.ToggleFavorite) {
        val champ = event.champion
        val currentFavs = _uiState.value.favoriteChampionIds
        val added = champ.championId !in currentFavs
        val updatedFavs = if (added) currentFavs + champ.championId else currentFavs - champ.championId
        favoritesStore.saveFavorites(updatedFavs)

        _uiState.update { state ->
            recomputeGrid(state.copy(favoriteChampionIds = updatedFavs))
        }
    }

    private fun handleHighlightChampion(event: ChampionSelectEvent.HighlightChampion) {
        val current = _uiState.value
        val champ = event.champion

        if (champ.championId in current.bannedChampionIds) {
            _uiState.update { it.copy(guardWarningMessage = "${champ.name} zaten banlandı.") }
            return
        }

        if (champ.championId in current.unavailableChampionIds) {
            _uiState.update { it.copy(guardWarningMessage = "${champ.name} başka bir oyuncu tarafından seçildi.") }
            return
        }

        if (current.phase == ChampionSelectPhase.BAN_PHASE &&
            champ.championId in current.teammateIntentChampionIds
        ) {
            _uiState.update { it.copy(guardWarningMessage = TEAM_INTENT_BAN_WARNING) }
            return
        }

        when (current.phase) {
            ChampionSelectPhase.BAN_PHASE -> {
                _uiState.update { state ->
                    state.copy(
                        highlightedChampion = champ,
                        guardWarningMessage = null,
                    )
                }
            }

            ChampionSelectPhase.PICK_PHASE -> {
                onLcuCommand?.invoke(LcuCommandContract.pickChampion(champ.championId, lockIn = false))
                _uiState.update { state ->
                    state.copy(
                        highlightedChampion = champ,
                        selectedChampion = champ,
                        blueTeam = updateLocalPlayerIntent(state.blueTeam, champ.championId),
                        guardWarningMessage = null,
                    )
                }
            }

            else -> Unit
        }
    }

    private fun handleBanChampion(event: ChampionSelectEvent.BanChampion) {
        val current = _uiState.value
        val champ = event.champion

        if (champ.championId in current.teammateIntentChampionIds) {
            _uiState.update { it.copy(guardWarningMessage = TEAM_INTENT_BAN_WARNING) }
            return
        }

        if (champ.championId in current.bannedChampionIds) return

        onLcuCommand?.invoke(LcuCommandContract.banChampion(champ.championId))
        _uiState.update { state ->
            val updatedBlueBans = (state.blueBans + champ.championId).distinct().take(5)
            val updated = recomputeGrid(
                state.copy(
                    blueBans = updatedBlueBans,
                    guardWarningMessage = null,
                )
            )
            val nextFocus = findFirstAllowedChampion(updated)
            updated.copy(highlightedChampion = nextFocus)
        }
    }

    private fun handlePickAndLock(event: ChampionSelectEvent.PickAndLockChampion) {
        val currentState = _uiState.value
        val champ = event.champion

        if (!currentState.isMyTurn) {
            _uiState.update {
                it.copy(guardWarningMessage = "Sıranız bekleniyor, şu an seçim kilitlenemez.")
            }
            return
        }

        if (champ.championId in currentState.bannedChampionIds ||
            champ.championId in currentState.unavailableChampionIds
        ) {
            _uiState.update {
                it.copy(guardWarningMessage = "${champ.name} banlandığı veya seçildiği için kilitlenemez.")
            }
            return
        }

        val sameChampion = currentState.selectedChampion?.championId == champ.championId
        val ownedSkins = resolveOwnedSkins(
            isBridgeConnected = currentState.isBridgeConnected,
            availableSkins = if (sameChampion) currentState.availableSkins else emptyList(),
            champion = champ,
        )
        val chosenSkin = pickSelectedSkin(
            skins = ownedSkins,
            preferredSkinId = if (sameChampion) currentState.selectedSkinId else null,
            preferredSkinNum = if (sameChampion) currentState.selectedSkinNum else null,
        )

        onLcuCommand?.invoke(LcuCommandContract.pickChampion(champ.championId, lockIn = true))
        _uiState.update { state ->
            recomputeGrid(
                state.copy(
                    phase = ChampionSelectPhase.SKIN_SELECT,
                    isMyTurn = false,
                    phaseTimerSeconds = 30,
                    highlightedChampion = champ,
                    selectedChampion = champ,
                    blueTeam = updateLocalPlayerPicked(state.blueTeam, champ.championId),
                    unavailableChampionIds = state.unavailableChampionIds + champ.championId,
                    availableSkins = if (sameChampion) state.availableSkins else emptyList(),
                    skinLoadState = SkinLoadState.Success(ownedSkins),
                    selectedSkinId = chosenSkin.skinId,
                    selectedSkinNum = chosenSkin.skinNum,
                    isChampionLocked = true,
                    guardWarningMessage = null,
                )
            )
        }
    }

    /**
     * Birincil (D) ve ikincil (F) sihirdar büyüsü seçimi:
     * Aynı büyü iki slota birden seçilirse iki slotun yerini otomatik değiştirir (swap).
     */
    private fun handleSelectSpell(event: ChampionSelectEvent.SelectSummonerSpell) {
        _uiState.update { state ->
            if (event.slot == 1) {
                val swappedSecond = if (state.selectedSpell2.lcuSpellId == event.spell.lcuSpellId) {
                    state.selectedSpell1
                } else {
                    state.selectedSpell2
                }
                state.copy(
                    selectedSpell1 = event.spell,
                    selectedSpell2 = swappedSecond,
                )
            } else {
                val swappedFirst = if (state.selectedSpell1.lcuSpellId == event.spell.lcuSpellId) {
                    state.selectedSpell2
                } else {
                    state.selectedSpell1
                }
                state.copy(
                    selectedSpell1 = swappedFirst,
                    selectedSpell2 = event.spell,
                )
            }
        }
    }

    private fun handleSelectRune(event: ChampionSelectEvent.SelectRunePage) {
        _uiState.update { state ->
            state.copy(selectedRunePage = event.runePage)
        }
    }

    private fun handleSaveCustomRunePage(event: ChampionSelectEvent.SaveCustomRunePage) {
        val page = event.runePage.copy(isCustom = true)
        val currentPages = _uiState.value.customRunePages
        val existingIdx = currentPages.indexOfFirst { it.id == page.id }
        val updatedPages = if (existingIdx >= 0) {
            currentPages.toMutableList().apply { this[existingIdx] = page }
        } else {
            listOf(page) + currentPages
        }
        runCatching { customRunePagesStore.saveCustomPages(updatedPages) }
        _uiState.update { state ->
            state.copy(
                customRunePages = updatedPages,
                selectedRunePage = page,
            )
        }
        if (event.applyImmediately) {
            handleApplyRunePageToLcu()
        }
    }

    private fun handleDeleteCustomRunePage(pageId: String) {
        val updatedPages = _uiState.value.customRunePages.filterNot { it.id == pageId }
        runCatching { customRunePagesStore.saveCustomPages(updatedPages) }
        _uiState.update { state ->
            val nextSelected = if (state.selectedRunePage.id == pageId) {
                updatedPages.firstOrNull() ?: DDragonUrlProvider.officialRunePages.first()
            } else {
                state.selectedRunePage
            }
            state.copy(
                customRunePages = updatedPages,
                selectedRunePage = nextSelected,
            )
        }
    }

    private fun handleApplySummonerSpellsToLcu() {
        val state = _uiState.value
        val disabledReason = state.loadoutDisabledReasonTr
        if (disabledReason != null) {
            _uiState.update { it.copy(loadoutSyncState = LoadoutSyncState.Error(disabledReason)) }
            return
        }

        if (state.selectedSpell1.lcuSpellId == state.selectedSpell2.lcuSpellId) {
            _uiState.update {
                it.copy(loadoutSyncState = LoadoutSyncState.Error("İki sihirdar büyüsü aynı olamaz. Farklı büyüler seçin."))
            }
            return
        }

        val payload = LcuCommandContract.setSummonerSpells(
            spell1 = state.selectedSpell1,
            spell2 = state.selectedSpell2,
        )
        pendingLoadoutCommands.clear()
        pendingLoadoutCommands.add(CMD_SET_SPELLS)
        _uiState.update {
            it.copy(loadoutSyncState = LoadoutSyncState.Sending("Sihirdar büyüleri istemciye aktarılıyor…"))
        }

        val sent = onLcuCommand?.invoke(payload) == true
        if (!sent) {
            pendingLoadoutCommands.clear()
            _uiState.update {
                it.copy(loadoutSyncState = LoadoutSyncState.Error("PC Köprüsü bağlantısı üzerinden büyü komutu gönderilemedi."))
            }
            return
        }
        startLoadoutTimeout()
    }

    private fun handleApplyRunePageToLcu() {
        val state = _uiState.value
        val disabledReason = state.loadoutDisabledReasonTr
        if (disabledReason != null) {
            _uiState.update { it.copy(loadoutSyncState = LoadoutSyncState.Error(disabledReason)) }
            return
        }

        val payload = LcuCommandContract.applyRunes(state.selectedRunePage)
        pendingLoadoutCommands.clear()
        pendingLoadoutCommands.add(CMD_APPLY_RUNES)
        _uiState.update {
            it.copy(loadoutSyncState = LoadoutSyncState.Sending("Rün sayfası istemciye aktarılıyor…"))
        }

        val sent = onLcuCommand?.invoke(payload) == true
        if (!sent) {
            pendingLoadoutCommands.clear()
            _uiState.update {
                it.copy(loadoutSyncState = LoadoutSyncState.Error("PC Köprüsü bağlantısı üzerinden rün komutu gönderilemedi."))
            }
            return
        }
        startLoadoutTimeout()
    }

    private fun handleApplyLoadoutToLcu() {
        val state = _uiState.value
        val disabledReason = state.loadoutDisabledReasonTr
        if (disabledReason != null) {
            _uiState.update { it.copy(loadoutSyncState = LoadoutSyncState.Error(disabledReason)) }
            return
        }

        if (state.selectedSpell1.lcuSpellId == state.selectedSpell2.lcuSpellId) {
            _uiState.update {
                it.copy(loadoutSyncState = LoadoutSyncState.Error("İki sihirdar büyüsü aynı olamaz. Farklı büyüler seçin."))
            }
            return
        }

        val spellsPayload = LcuCommandContract.setSummonerSpells(
            spell1 = state.selectedSpell1,
            spell2 = state.selectedSpell2,
        )
        val runesPayload = LcuCommandContract.applyRunes(state.selectedRunePage)

        pendingLoadoutCommands.clear()
        pendingLoadoutCommands.add(CMD_SET_SPELLS)
        pendingLoadoutCommands.add(CMD_APPLY_RUNES)
        _uiState.update {
            it.copy(loadoutSyncState = LoadoutSyncState.Sending("Rün ve büyüler istemciye aktarılıyor…"))
        }

        val spellsSent = onLcuCommand?.invoke(spellsPayload) == true
        val runesSent = onLcuCommand?.invoke(runesPayload) == true
        if (!spellsSent || !runesSent) {
            pendingLoadoutCommands.clear()
            _uiState.update {
                it.copy(loadoutSyncState = LoadoutSyncState.Error("PC Köprüsü bağlantısı üzerinden rün/büyü aktarımı gönderilemedi."))
            }
            return
        }
        startLoadoutTimeout()
    }

    private fun handleLoadoutCommandResult(event: ChampionSelectEvent.OnLoadoutCommandResult) {
        val normalized = event.commandType.uppercase(Locale.US)
        val matchedKey = when {
            normalized.contains("SPELL") -> CMD_SET_SPELLS
            normalized.contains("RUNE") || normalized.contains("PERK") -> CMD_APPLY_RUNES
            pendingLoadoutCommands.isNotEmpty() -> pendingLoadoutCommands.first()
            else -> return
        }

        if (!event.ok) {
            cancelLoadoutTimeout()
            pendingLoadoutCommands.clear()
            val errorText = event.errorMessage?.trim()?.ifEmpty { null }
                ?: "LCU rün/büyü aktarımı sırasında hata döndü."
            _uiState.update { it.copy(loadoutSyncState = LoadoutSyncState.Error(errorText)) }
            return
        }

        pendingLoadoutCommands.remove(matchedKey)
        if (pendingLoadoutCommands.isEmpty()) {
            cancelLoadoutTimeout()
            _uiState.update {
                it.copy(loadoutSyncState = LoadoutSyncState.Success(MSG_LOADOUT_APPLIED_SUCCESS))
            }
        }
    }

    private fun startLoadoutTimeout() {
        cancelLoadoutTimeout()
        loadoutTimeoutJob = viewModelScope.launch {
            delay(8_000L)
            if (pendingLoadoutCommands.isNotEmpty()) {
                pendingLoadoutCommands.clear()
                _uiState.update {
                    it.copy(
                        loadoutSyncState = LoadoutSyncState.Error(
                            "PC Köprüsü'nden yanıt alınamadı (zaman aşımı). İstemcinin Şampiyon Seçiminde olduğundan emin olun."
                        )
                    )
                }
            }
        }
    }

    private fun cancelLoadoutTimeout() {
        loadoutTimeoutJob?.cancel()
        loadoutTimeoutJob = null
    }

    private fun handleSelectSkin(event: ChampionSelectEvent.SelectSkin) {
        val champ = _uiState.value.selectedChampion ?: return
        val skin = event.skin
        onLcuCommand?.invoke(
            LcuCommandContract.selectSkin(
                championId = champ.championId,
                skinId = skin.skinId,
                skinNum = skin.skinNum,
            )
        )
        _uiState.update {
            it.copy(
                selectedSkinId = skin.skinId,
                selectedSkinNum = skin.skinNum,
            )
        }
    }

    private fun handleSyncLiveLcuSession(event: ChampionSelectEvent.SyncLiveLcuSession) {
        val current = _uiState.value
        val targetPhase = when {
            event.subPhase == "FINALIZATION" || event.isChampionLocked -> ChampionSelectPhase.SKIN_SELECT
            event.subPhase == "BAN" -> ChampionSelectPhase.BAN_PHASE
            else -> ChampionSelectPhase.PICK_PHASE
        }

        val lockedCandidate = event.lockedChampionId?.let { id ->
            current.allChampions.firstOrNull { it.championId.equals(id, ignoreCase = true) }
        }

        if (targetPhase == ChampionSelectPhase.SKIN_SELECT && lockedCandidate == null && !event.lockedChampionId.isNullOrBlank()) {
            pendingSkinChampionId = event.lockedChampionId
        }

        val unavailable = (event.blueTeam.mapNotNull { it.pickedChampionId } +
            event.redTeam.mapNotNull { it.pickedChampionId }).toSet()

        val resolvedRole = event.myRole ?: current.myRole

        val incomingSpell1 = DDragonUrlProvider.findSummonerSpellByLcuId(event.localSpell1Id)
        val incomingSpell2 = DDragonUrlProvider.findSummonerSpellByLcuId(event.localSpell2Id)
        val rawSpell1 = incomingSpell1 ?: current.selectedSpell1
        val rawSpell2 = incomingSpell2 ?: current.selectedSpell2
        val resolvedSpell1 = rawSpell1
        val resolvedSpell2 = if (rawSpell2.lcuSpellId == rawSpell1.lcuSpellId) {
            DDragonUrlProvider.officialSummonerSpells.firstOrNull { it.lcuSpellId != rawSpell1.lcuSpellId }
                ?: current.selectedSpell2
        } else {
            rawSpell2
        }

        val effectiveChampion = lockedCandidate ?: if (event.isChampionLocked) current.selectedChampion else null
        val ownedSkins = if (targetPhase == ChampionSelectPhase.SKIN_SELECT && effectiveChampion != null) {
            resolveOwnedSkins(
                isBridgeConnected = true,
                availableSkins = event.availableSkins,
                champion = effectiveChampion,
            )
        } else {
            emptyList()
        }
        val chosenSkin = if (ownedSkins.isNotEmpty()) {
            pickSelectedSkin(
                skins = ownedSkins,
                preferredSkinId = event.selectedSkinId ?: current.selectedSkinId,
                preferredSkinNum = current.selectedSkinNum,
            )
        } else {
            null
        }

        _uiState.update { state ->
            val updated = recomputeGrid(
                state.copy(
                    isBridgeConnected = true,
                    lcuGameflowPhase = "ChampSelect",
                    lcuPlayerData = state.lcuPlayerData.copy(isConnected = true),
                    phase = targetPhase,
                    myRole = resolvedRole,
                    isMyTurn = event.isMyTurn,
                    draftStep = null,
                    phaseTimerSeconds = event.timerSeconds,
                    blueTeam = event.blueTeam,
                    redTeam = event.redTeam,
                    blueBans = event.blueBans.take(5),
                    redBans = event.redBans.take(5),
                    unavailableChampionIds = unavailable,
                    isChampionLocked = event.isChampionLocked,
                    selectedChampion = effectiveChampion,
                    highlightedChampion = lockedCandidate ?: state.highlightedChampion,
                    availableSkins = event.availableSkins,
                    skinLoadState = if (ownedSkins.isNotEmpty()) {
                        SkinLoadState.Success(ownedSkins)
                    } else {
                        SkinLoadState.Idle
                    },
                    selectedSkinId = chosenSkin?.skinId,
                    selectedSkinNum = chosenSkin?.skinNum,
                    selectedSpell1 = resolvedSpell1,
                    selectedSpell2 = resolvedSpell2,
                    guardWarningMessage = null,
                )
            )
            if (updated.highlightedChampion == null &&
                (targetPhase == ChampionSelectPhase.BAN_PHASE || targetPhase == ChampionSelectPhase.PICK_PHASE)
            ) {
                updated.copy(highlightedChampion = findFirstAllowedChampion(updated))
            } else {
                updated
            }
        }
    }

    private fun handleResetToIdle() {
        cancelSkinFetch()
        cancelLoadoutTimeout()
        pendingLoadoutCommands.clear()
        pendingSkinChampionId = null
        _uiState.update { state ->
            recomputeGrid(
                state.copy(
                    phase = ChampionSelectPhase.IDLE,
                    lcuGameflowPhase = if (state.lcuGameflowPhase.equals("ChampSelect", ignoreCase = true)) {
                        "None"
                    } else {
                        state.lcuGameflowPhase
                    },
                    loadoutSyncState = LoadoutSyncState.Idle,
                    myRole = null,
                    isMyTurn = false,
                    draftStep = null,
                    phaseTimerSeconds = 20,
                    blueTeam = emptyList(),
                    redTeam = emptyList(),
                    blueBans = emptyList(),
                    redBans = emptyList(),
                    unavailableChampionIds = emptySet(),
                    activeRoleFilter = ChampionRole.ALL,
                    searchQuery = "",
                    highlightedChampion = null,
                    selectedChampion = null,
                    availableSkins = emptyList(),
                    skinLoadState = SkinLoadState.Idle,
                    isChampionLocked = false,
                    selectedSkinId = null,
                    selectedSkinNum = null,
                    guardWarningMessage = null,
                )
            )
        }
    }

    private fun recomputeGrid(state: ChampionSelectUiState): ChampionSelectUiState {
        val teammateIntentIds = state.blueTeam
            .asSequence()
            .filter { !it.isLocalPlayer }
            .mapNotNull { it.intentChampionId }
            .toSet()

        val favIds = state.favoriteChampionIds
        val lcu = state.lcuPlayerData
        val roleHistorySet = if (lcu.isConnected && state.myRole != null) {
            lcu.roleHistoryChampionIds[state.myRole].orEmpty().toSet()
        } else {
            emptySet()
        }
        val masteryMap = if (lcu.isConnected) lcu.masteryPointsByChampionId else emptyMap()

        val normalizedQuery = state.searchQuery.trim().lowercase(Locale("tr", "TR"))
        val excludeBanned = state.phase == ChampionSelectPhase.PICK_PHASE

        val filteredAndSorted = state.allChampions
            .asSequence()
            .filter { champ -> !excludeBanned || champ.championId !in state.bannedChampionIds }
            .filter { champ -> MetaByRoleRepository.matchesRoleFilter(champ, state.activeRoleFilter, roleHintMap) }
            .filter { champ ->
                normalizedQuery.isEmpty() ||
                    champ.name.lowercase(Locale("tr", "TR")).contains(normalizedQuery) ||
                    champ.championId.lowercase(Locale.US).contains(normalizedQuery)
            }
            .sortedWith { a, b ->
                val favDiff = (if (a.championId in favIds) 0 else 1) - (if (b.championId in favIds) 0 else 1)
                if (favDiff != 0) return@sortedWith favDiff

                if (lcu.isConnected) {
                    val aRoleHist = if (a.championId in roleHistorySet) 0 else 1
                    val bRoleHist = if (b.championId in roleHistorySet) 0 else 1
                    if (aRoleHist != bRoleHist) return@sortedWith aRoleHist - bRoleHist

                    val aMastery = masteryMap[a.championId] ?: 0L
                    val bMastery = masteryMap[b.championId] ?: 0L
                    if (aMastery != bMastery) return@sortedWith bMastery.compareTo(aMastery)
                }

                trCollator.compare(a.name, b.name)
            }
            .toList()

        return state.copy(
            teammateIntentChampionIds = teammateIntentIds,
            gridChampions = filteredAndSorted,
        )
    }

    private fun findFirstAllowedChampion(state: ChampionSelectUiState): ChampionSelectCandidate? =
        state.gridChampions.firstOrNull { candidate ->
            val id = candidate.championId
            if (id in state.bannedChampionIds || id in state.unavailableChampionIds) return@firstOrNull false
            if (state.phase == ChampionSelectPhase.BAN_PHASE && id in state.teammateIntentChampionIds) {
                return@firstOrNull false
            }
            true
        }

    private fun updateLocalPlayerIntent(
        team: List<TeamMemberLobbySlot>,
        championId: String,
    ): List<TeamMemberLobbySlot> = team.map { slot ->
        if (slot.isLocalPlayer) slot.copy(intentChampionId = championId) else slot
    }

    private fun updateLocalPlayerPicked(
        team: List<TeamMemberLobbySlot>,
        championId: String,
    ): List<TeamMemberLobbySlot> = team.map { slot ->
        if (slot.isLocalPlayer) {
            slot.copy(intentChampionId = championId, pickedChampionId = championId)
        } else {
            slot
        }
    }

    private fun refreshOwnedSkinsState() {
        _uiState.update { state ->
            val champ = state.selectedChampion ?: return@update state
            val ownedSkins = resolveOwnedSkins(
                isBridgeConnected = state.isBridgeConnected,
                availableSkins = state.availableSkins,
                champion = champ,
            )
            val chosen = pickSelectedSkin(
                skins = ownedSkins,
                preferredSkinId = state.selectedSkinId,
                preferredSkinNum = state.selectedSkinNum,
            )
            state.copy(
                skinLoadState = SkinLoadState.Success(ownedSkins),
                selectedSkinId = chosen.skinId,
                selectedSkinNum = chosen.skinNum,
            )
        }
    }

    /**
     * Kostüm seçicisinde Data Dragon'daki tüm kostümleri değil, yalnızca PC Köprüsünden
     * gelen sahip olunan `availableSkins` listesini döndürür. Köprü bağlı değilse veya
     * liste henüz boşsa yalnızca temel kostümü (Default / skinNum = 0) döndürür.
     */
    private fun resolveOwnedSkins(
        isBridgeConnected: Boolean,
        availableSkins: List<ChampionSkin>,
        champion: ChampionSelectCandidate?,
    ): List<ChampionSkin> {
        if (!isBridgeConnected || availableSkins.isEmpty()) {
            return listOf(defaultBaseSkin(champion))
        }
        return availableSkins.map { skin ->
            if ((skin.isBase || skin.skinNum == 0) &&
                (skin.name.isBlank() || skin.name.equals("default", ignoreCase = true) || skin.name.equals("Varsayılan", ignoreCase = true))
            ) {
                skin.copy(
                    name = champion?.let { "Varsayılan (${it.name})" } ?: "Varsayılan",
                    isBase = true,
                )
            } else {
                skin
            }
        }
    }

    private fun defaultBaseSkin(champion: ChampionSelectCandidate?): ChampionSkin = ChampionSkin(
        skinId = 0,
        skinNum = 0,
        name = champion?.let { "Varsayılan (${it.name})" } ?: "Varsayılan",
        isBase = true,
    )

    private fun pickSelectedSkin(
        skins: List<ChampionSkin>,
        preferredSkinId: Int?,
        preferredSkinNum: Int?,
    ): ChampionSkin {
        if (preferredSkinId != null && preferredSkinId > 0) {
            skins.firstOrNull { it.skinId == preferredSkinId }?.let { return it }
        }
        if (preferredSkinNum != null) {
            skins.firstOrNull { it.skinNum == preferredSkinNum }?.let { return it }
        }
        return skins.firstOrNull { it.isBase || it.skinNum == 0 } ?: skins.first()
    }

    private fun cancelSkinFetch() {
        skinFetchJob?.cancel()
        skinFetchJob = null
    }

    override fun onCleared() {
        championsFetchJob?.cancel()
        cancelSkinFetch()
        cancelLoadoutTimeout()
        super.onCleared()
    }

    companion object {
        private const val TEAM_INTENT_BAN_WARNING =
            "Bu şampiyonu takım arkadaşın istiyor, banlayamazsın!"
        private const val CMD_SET_SPELLS = "SET_SUMMONER_SPELLS"
        private const val CMD_APPLY_RUNES = "APPLY_RUNES"
        private const val MSG_LOADOUT_APPLIED_SUCCESS =
            "Rün ve Büyüler İstemciye Aktarıldı"
    }
}
