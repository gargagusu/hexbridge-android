package com.gargagusu.hexbridge.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.ChampionLoadState
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSelectEvent
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.ChampionSelectUiState
import com.gargagusu.hexbridge.model.LiveCoachUiState
import com.gargagusu.hexbridge.model.LoadoutSyncState
import com.gargagusu.hexbridge.ui.components.BlueTeamColumn
import com.gargagusu.hexbridge.ui.components.CHAMPION_GRID_VERTICAL_GAP
import com.gargagusu.hexbridge.ui.components.ChampSelectCoachBottomSheet
import com.gargagusu.hexbridge.ui.components.ChampionGridRow
import com.gargagusu.hexbridge.ui.components.ChampionListErrorCard
import com.gargagusu.hexbridge.ui.components.ChampionListLoadingCard
import com.gargagusu.hexbridge.ui.components.ChampionSearchBar
import com.gargagusu.hexbridge.ui.components.ChampionSelectIdleCard
import com.gargagusu.hexbridge.ui.components.DataDragonVersionBanner
import com.gargagusu.hexbridge.ui.components.GuardWarningBanner
import com.gargagusu.hexbridge.ui.components.LcuSyncStatusPill
import com.gargagusu.hexbridge.ui.components.LoadoutSyncBanner
import com.gargagusu.hexbridge.ui.components.LobbyControlBar
import com.gargagusu.hexbridge.ui.components.LobbyTopBanBar
import com.gargagusu.hexbridge.ui.components.LockedChampionCenterCard
import com.gargagusu.hexbridge.ui.components.RedTeamColumn
import com.gargagusu.hexbridge.ui.components.SkinSelectorSection
import com.gargagusu.hexbridge.ui.components.TurkishRoleFilterBar
import com.gargagusu.hexbridge.ui.components.calculateResponsiveGridColumns
import com.gargagusu.hexbridge.ui.components.tactilePressScale
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.viewmodel.ChampionSelectViewModel

/**
 * Menüde gizli kalan 5v5 Sıralı Seçim ekranı:
 * Yalnızca global "Oyun Bulundu" katmanında "Maçı Kabul Et" (`MATCH_ACCEPTED`)
 * tetiklendiğinde otomatik açılır ve maç/seçim bittiğinde tekrar gizlenir.
 */
@Composable
fun ChampionSelectScreen(
    modifier: Modifier = Modifier,
    viewModel: ChampionSelectViewModel = viewModel(),
    liveCoachState: LiveCoachUiState = LiveCoachUiState.Idle,
    onRequestLiveCoach: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ChampionSelectContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        liveCoachState = liveCoachState,
        onRequestLiveCoach = onRequestLiveCoach,
        onOpenAiSettings = onOpenAiSettings,
        modifier = modifier,
    )
}

@Composable
private fun ChampionSelectContent(
    uiState: ChampionSelectUiState,
    onEvent: (ChampionSelectEvent) -> Unit,
    liveCoachState: LiveCoachUiState,
    onRequestLiveCoach: () -> Unit,
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showCoachSheet by remember { mutableStateOf(false) }

    // Rün / Sihirdar Büyüsü aktarımında hata veya başarı dönerse anında Toast ile bildir
    LaunchedEffect(uiState.loadoutSyncState) {
        when (val sync = uiState.loadoutSyncState) {
            is LoadoutSyncState.Error -> {
                Toast.makeText(context, sync.messageTr, Toast.LENGTH_LONG).show()
            }
            is LoadoutSyncState.Success -> {
                Toast.makeText(context, sync.messageTr, Toast.LENGTH_SHORT).show()
            }
            else -> Unit
        }
    }

    val isSelectionPhase = uiState.phase == ChampionSelectPhase.BAN_PHASE ||
        uiState.phase == ChampionSelectPhase.PICK_PHASE
    val isLobbyArenaPhase = uiState.phase == ChampionSelectPhase.ROLE_ASSIGNED ||
        isSelectionPhase ||
        uiState.phase == ChampionSelectPhase.SKIN_SELECT
    val showLobbyControls = isSelectionPhase || uiState.phase == ChampionSelectPhase.SKIN_SELECT

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechTeal.copy(alpha = 0.14f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.06f),
                        radius = size.width * 0.85f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechGold.copy(alpha = 0.09f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.18f),
                        radius = size.width * 0.7f,
                    )
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
        ) {
            // 1) Klasik 5v5 Üst Durum & Ban Çubuğu
            LobbyTopBanBar(
                phase = uiState.phase,
                phaseStatusBanner = uiState.phaseStatusBannerTr,
                timerSeconds = uiState.phaseTimerSeconds,
                isMyTurn = uiState.isMyTurn,
                draftStep = uiState.draftStep,
                blueBans = uiState.blueBans,
                redBans = uiState.redBans,
                ddragonVersion = uiState.ddragonVersion,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
            )

            // 1b) Canlı Şampiyon Seçimi AI Koç Analizi Hızlı Erişim Butonu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                val coachBtnInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = {
                        showCoachSheet = true
                        onRequestLiveCoach()
                    },
                    interactionSource = coachBtnInteraction,
                    modifier = Modifier
                        .tactilePressScale(coachBtnInteraction, pressedScale = 0.95f)
                        .testTag("cs_open_live_coach_btn"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HextechGoldContainer.copy(alpha = 0.45f),
                        contentColor = HextechGold,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.cs_live_coach_btn),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            // 2) Ban / Seçim aşamasında tam genişlikte Türkçe Koridor Filtreleri + Arama
            AnimatedVisibility(
                visible = isSelectionPhase && uiState.loadState is ChampionLoadState.Success,
                enter = fadeIn(tween(220)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TurkishRoleFilterBar(
                        selectedRole = uiState.activeRoleFilter,
                        onRoleSelected = { role ->
                            onEvent(ChampionSelectEvent.FilterByRole(role))
                        },
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ChampionSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = { query ->
                            onEvent(ChampionSelectEvent.SearchQueryChanged(query))
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // 3) Ana Gövde: 3 Sütunlu Mobil Lobi Arenası (Yumuşak fade + slide geçişli)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 8.dp),
            ) {
                AnimatedContent(
                    targetState = isLobbyArenaPhase,
                    transitionSpec = {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(240)) { it / 16 }) togetherWith
                            (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 16 })
                    },
                    label = "cs_arena_mode_transition",
                ) { showArena ->
                    if (showArena) {
                        DraftThreeColumnArena(
                            uiState = uiState,
                            onEvent = onEvent,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ChampionSelectIdleCard()
                        }
                    }
                }
            }

            // 4) Şampiyon Kilitlendiğinde Tam Genişlikte Yatay Kostüm Seçici
            val lockedChamp = uiState.selectedChampion
            AnimatedVisibility(
                visible = uiState.phase == ChampionSelectPhase.SKIN_SELECT && lockedChamp != null,
                enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 4 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 4 },
            ) {
                if (lockedChamp != null) {
                    SkinSelectorSection(
                        champion = lockedChamp,
                        ddragonVersion = uiState.ddragonVersion,
                        skinLoadState = uiState.skinLoadState,
                        selectedSkinId = uiState.selectedSkinId,
                        selectedSkinNum = uiState.selectedSkinNum,
                        onSkinSelected = { skin -> onEvent(ChampionSelectEvent.SelectSkin(skin)) },
                        onRetrySkins = { onEvent(ChampionSelectEvent.RetryLoadSkins) },
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                    )
                }
            }

            // 5) Kaza Önleme Uyarı Çubuğu
            val warning = uiState.guardWarningMessage
            AnimatedVisibility(
                visible = warning != null && isSelectionPhase,
                enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                if (warning != null) {
                    GuardWarningBanner(
                        message = warning,
                        onDismiss = { onEvent(ChampionSelectEvent.DismissGuardWarning) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }

            // 5b) Rün & Büyü LCU Aktarım Sonuç Çubuğu (Başarı / Gerçek LCU Hatası)
            AnimatedVisibility(
                visible = uiState.loadoutSyncState !is LoadoutSyncState.Idle,
                enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 2 },
            ) {
                LoadoutSyncBanner(
                    loadoutSyncState = uiState.loadoutSyncState,
                    onDismiss = { onEvent(ChampionSelectEvent.DismissLoadoutFeedback) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // 6) Alt Lobi Kontrol Çubuğu (D/F Büyüler + Rün + LCU Aktarım + Banla / Seç & Kilitle)
            LobbyControlBar(
                phase = uiState.phase,
                highlightedChampion = uiState.highlightedChampion,
                isMyTurn = uiState.isMyTurn,
                ddragonVersion = uiState.ddragonVersion,
                selectedSpell1 = uiState.selectedSpell1,
                selectedSpell2 = uiState.selectedSpell2,
                selectedRunePage = uiState.selectedRunePage,
                customRunePages = uiState.customRunePages,
                canApplyLoadoutToLcu = uiState.canApplyLoadoutToLcu,
                loadoutDisabledReasonTr = uiState.loadoutDisabledReasonTr,
                loadoutSyncState = uiState.loadoutSyncState,
                onBanConfirm = { candidate ->
                    onEvent(ChampionSelectEvent.BanChampion(candidate))
                },
                onPickLockConfirm = { candidate ->
                    onEvent(ChampionSelectEvent.PickAndLockChampion(candidate))
                },
                onSelectSpell = { slot, spell ->
                    onEvent(ChampionSelectEvent.SelectSummonerSpell(slot, spell))
                },
                onSelectRune = { rune ->
                    onEvent(ChampionSelectEvent.SelectRunePage(rune))
                },
                onSaveCustomRunePage = { page, applyImmediately ->
                    onEvent(ChampionSelectEvent.SaveCustomRunePage(page, applyImmediately))
                },
                onDeleteCustomRunePage = { pageId ->
                    onEvent(ChampionSelectEvent.DeleteCustomRunePage(pageId))
                },
                onApplySpells = {
                    onEvent(ChampionSelectEvent.ApplySummonerSpellsToLcu)
                },
                onApplyRune = {
                    onEvent(ChampionSelectEvent.ApplyRunePageToLcu)
                },
                onApplyLoadout = {
                    onEvent(ChampionSelectEvent.ApplyLoadoutToLcu)
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }

    if (showCoachSheet) {
        ChampSelectCoachBottomSheet(
            coachState = liveCoachState,
            onRequestAnalysis = onRequestLiveCoach,
            onOpenAiSettings = onOpenAiSettings,
            onDismiss = { showCoachSheet = false },
        )
    }
}

@Composable
private fun DraftThreeColumnArena(
    uiState: ChampionSelectUiState,
    onEvent: (ChampionSelectEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.testTag("cs_three_column_arena"),
    ) {
        val sideColumnWidth = when {
            maxWidth >= 520.dp -> 96.dp
            maxWidth >= 380.dp -> 70.dp
            else -> 64.dp
        }
        val columnGap = 6.dp
        val centerWidth = (maxWidth - sideColumnWidth * 2 - columnGap * 2).coerceAtLeast(136.dp)
        val gridColumns = calculateResponsiveGridColumns(centerWidth)
        val chunkedGridRows = remember(uiState.gridChampions, gridColumns) {
            uiState.gridChampions.chunked(gridColumns)
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(columnGap),
            verticalAlignment = Alignment.Top,
        ) {
            BlueTeamColumn(
                members = uiState.blueTeam,
                activeStep = uiState.draftStep,
                ddragonVersion = uiState.ddragonVersion,
                modifier = Modifier
                    .width(sideColumnWidth)
                    .fillMaxHeight(),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                val centerMode = when (uiState.phase) {
                    ChampionSelectPhase.SKIN_SELECT -> 2
                    ChampionSelectPhase.BAN_PHASE, ChampionSelectPhase.PICK_PHASE -> 1
                    else -> 0
                }
                AnimatedContent(
                    targetState = centerMode,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(240)) { it / 16 }) togetherWith
                            (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 16 })
                    },
                    label = "cs_center_phase_transition",
                ) { mode ->
                    when (mode) {
                        2 -> {
                            val locked = uiState.selectedChampion
                            if (locked != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LockedChampionCenterCard(
                                        champion = locked,
                                        ddragonVersion = uiState.ddragonVersion,
                                        roleLabel = uiState.myRole?.labelTr,
                                    )
                                }
                            }
                        }

                        1 -> {
                        when (val loadState = uiState.loadState) {
                            ChampionLoadState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ChampionListLoadingCard()
                                }
                            }

                            is ChampionLoadState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ChampionListErrorCard(
                                        errorMessage = loadState.message,
                                        usedFallbackVersion = loadState.usedFallbackVersion,
                                        ddragonVersion = uiState.ddragonVersion,
                                        onRetry = { onEvent(ChampionSelectEvent.RetryLoadChampions) },
                                    )
                                }
                            }

                            is ChampionLoadState.Success -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("cs_center_champion_grid"),
                                    contentPadding = PaddingValues(bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(CHAMPION_GRID_VERTICAL_GAP),
                                ) {
                                    item(key = "cs_ddragon_banner") {
                                        DataDragonVersionBanner(
                                            version = loadState.version,
                                            usedFallbackVersion = loadState.usedFallbackVersion,
                                            totalCount = loadState.totalCount,
                                        )
                                    }

                                    item(key = "cs_lcu_status") {
                                        LcuSyncStatusPill(
                                            isConnected = uiState.lcuPlayerData.isConnected,
                                        )
                                    }

                                    item(key = "cs_grid_count") {
                                        val titleText = if (uiState.activeRoleFilter == ChampionRole.ALL) {
                                            stringResource(
                                                R.string.cs_all_champions_title_format,
                                                uiState.gridChampions.size,
                                            )
                                        } else {
                                            stringResource(
                                                R.string.cs_role_champions_title_format,
                                                uiState.activeRoleFilter.labelTr,
                                                uiState.gridChampions.size,
                                            )
                                        }
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }

                                    if (chunkedGridRows.isEmpty()) {
                                        item(key = "cs_grid_empty") {
                                            Text(
                                                text = stringResource(R.string.cs_recommendations_empty),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 8.dp),
                                            )
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = chunkedGridRows,
                                            key = { index, row -> "grid_row_${index}_${row.first().championId}" },
                                        ) { _, rowItems ->
                                            ChampionGridRow(
                                                rowItems = rowItems,
                                                columnCount = gridColumns,
                                                ddragonVersion = uiState.ddragonVersion,
                                                phase = uiState.phase,
                                                favoriteChampionIds = uiState.favoriteChampionIds,
                                                bannedChampionIds = uiState.bannedChampionIds,
                                                unavailableChampionIds = uiState.unavailableChampionIds,
                                                teammateIntentChampionIds = uiState.teammateIntentChampionIds,
                                                highlightedChampionId = uiState.highlightedChampion?.championId,
                                                onChampionTap = { candidate ->
                                                    onEvent(ChampionSelectEvent.HighlightChampion(candidate))
                                                },
                                                onToggleFavorite = { candidate ->
                                                    onEvent(ChampionSelectEvent.ToggleFavorite(candidate))
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }

                        else -> Unit
                    }
                }
            }

            RedTeamColumn(
                members = uiState.redTeam,
                activeStep = uiState.draftStep,
                ddragonVersion = uiState.ddragonVersion,
                modifier = Modifier
                    .width(sideColumnWidth)
                    .fillMaxHeight(),
            )
        }
    }
}
