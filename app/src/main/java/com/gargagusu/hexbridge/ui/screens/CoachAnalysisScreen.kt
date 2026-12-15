package com.gargagusu.hexbridge.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.ai.MSG_MISSING_API_KEY
import com.gargagusu.hexbridge.ai.MSG_WAITING_FOR_LCU_DATA
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.CoachAnalysisUiState
import com.gargagusu.hexbridge.model.CoachQaUiState
import com.gargagusu.hexbridge.model.LiveCoachUiState
import com.gargagusu.hexbridge.model.LobbyUiState
import com.gargagusu.hexbridge.model.MatchOutcome
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import com.gargagusu.hexbridge.ui.components.AiCoachAnalysisCard
import com.gargagusu.hexbridge.ui.components.LiveCoachCard
import com.gargagusu.hexbridge.ui.components.MissingApiKeyBanner
import com.gargagusu.hexbridge.ui.components.PostGameBannerCard
import com.gargagusu.hexbridge.ui.components.WaitingForLcuBanner
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.viewmodel.AiSettingsUiState
import com.gargagusu.hexbridge.viewmodel.PostGameAndHistoryUiState

/**
 * Ayrı "Koç / Maç Analizi" Ekranı:
 * - Lobi ekranından tamamen bağımsızdır.
 * - Geçmiş sekmesinden "Analiz Et" ile gönderilen maçı veya LCU maç sonu (`EndOfGame`)
 *   tamamlanan son maçı kayıtlı Yapay Zekâ API ayarlarıyla analiz eder.
 * - Aktif bir LCU Lobi veya Şampiyon Seçimi oturumu varsa canlı kompozisyon/eşleşme koçluğu da sunar.
 */
@Composable
fun CoachAnalysisScreen(
    postGameState: PostGameAndHistoryUiState,
    aiSettingsState: AiSettingsUiState,
    lobbyState: LobbyUiState,
    isBridgeConnected: Boolean,
    liveCoachState: LiveCoachUiState,
    onSelectMatchForAnalysis: (PostGameMatchRecord) -> Unit,
    onReanalyzeMatch: (PostGameMatchRecord) -> Unit,
    onAskCoachQuestion: (PostGameMatchRecord, String) -> Unit,
    onRequestLiveCoach: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenHistoryTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusedMatch = postGameState.focusedCoachMatch ?: postGameState.matchHistory.firstOrNull()
    val hasActiveLiveSession = isBridgeConnected && lobbyState.isLobbyActive && lobbyState.occupiedSlotCount > 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechGold.copy(alpha = 0.13f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.85f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechTeal.copy(alpha = 0.10f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.22f),
                        radius = size.width * 0.7f,
                    )
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .testTag("coach_analysis_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Üst Başlık & Aktif API Sağlayıcı Özeti
            item(key = "coach_screen_header") {
                CoachScreenHeaderCard(
                    aiSettingsState = aiSettingsState,
                    isEndOfGameActive = postGameState.isFocusedMatchFromEndOfGame && focusedMatch != null,
                    onOpenAiSettings = onOpenAiSettings,
                )
            }

            // 2. Kayıtlı API anahtarı yoksa doğrudan uyarı + API Ayarlarına Git butonu
            if (!aiSettingsState.hasSavedKey) {
                item(key = "coach_missing_api_key_alert") {
                    MissingApiKeyBanner(
                        message = MSG_MISSING_API_KEY,
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }
            }

            // 3. Geçmiş Maçlardan Hızlı Seçim Şeridi (birden fazla maç varsa)
            if (postGameState.matchHistory.isNotEmpty()) {
                item(key = "coach_recent_match_picker") {
                    CoachMatchSelectorRow(
                        matches = postGameState.matchHistory,
                        focusedMatchId = focusedMatch?.matchId,
                        ddragonVersion = postGameState.ddragonVersion,
                        onSelectMatch = onSelectMatchForAnalysis,
                    )
                }
            }

            // 4. Seçili / Maç Sonu Maç Analizi Bölümü
            if (focusedMatch != null) {
                if (postGameState.isFocusedMatchFromEndOfGame) {
                    item(key = "coach_eog_ready_badge") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coach_eog_ready_banner"),
                            shape = RoundedCornerShape(12.dp),
                            color = StatWinHigh.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatWinHigh.copy(alpha = 0.7f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = StatWinHigh,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.coach_eog_ready_banner),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = StatWinHigh,
                                )
                            }
                        }
                    }
                }

                item(key = "coach_match_banner_${focusedMatch.matchId}") {
                    PostGameBannerCard(
                        match = focusedMatch,
                        ddragonVersion = postGameState.ddragonVersion,
                    )
                }

                item(key = "coach_match_analysis_${focusedMatch.matchId}") {
                    val matchCoachState = postGameState.coachStatesByMatchId[focusedMatch.matchId]
                        ?: if (!aiSettingsState.hasSavedKey) {
                            CoachAnalysisUiState.MissingApiKey(MSG_MISSING_API_KEY)
                        } else {
                            CoachAnalysisUiState.Idle
                        }

                    AiCoachAnalysisCard(
                        coachState = matchCoachState,
                        qaMessages = postGameState.qaMessagesByMatchId[focusedMatch.matchId].orEmpty(),
                        qaState = postGameState.qaStateByMatchId[focusedMatch.matchId] ?: CoachQaUiState.Idle,
                        onReanalyze = { onReanalyzeMatch(focusedMatch) },
                        onAskQuestion = { question -> onAskCoachQuestion(focusedMatch, question) },
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }
            } else if (!hasActiveLiveSession) {
                // Ne tamamlanmış maç verisi ne aktif LCU lobisi varsa net bekleme durumu
                item(key = "coach_waiting_for_data") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coach_empty_state_card"),
                        shape = MaterialTheme.shapes.large,
                        color = CardSurface,
                        border = BorderStroke(1.dp, HairlineBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            WaitingForLcuBanner(message = MSG_WAITING_FOR_LCU_DATA)

                            OutlinedButton(
                                onClick = onOpenHistoryTab,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_go_to_history_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.8f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = HextechTealContainer.copy(alpha = 0.35f),
                                    contentColor = HextechTeal,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.coach_go_to_history_btn),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }

            // 5. Canlı Lobi / Şampiyon Seçimi Koçluğu (Lobi'de yer kaplamadan bu ekranda sunulur)
            if (hasActiveLiveSession || liveCoachState !is LiveCoachUiState.Idle) {
                item(key = "coach_live_session_card") {
                    LiveCoachCard(
                        coachState = liveCoachState,
                        onRequestAnalysis = onRequestLiveCoach,
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachScreenHeaderCard(
    aiSettingsState: AiSettingsUiState,
    isEndOfGameActive: Boolean,
    onOpenAiSettings: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coach_screen_header_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.6f)),
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HextechGoldContainer,
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.75f)),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = HextechGold,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.coach_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (aiSettingsState.hasSavedKey) {
                            "${aiSettingsState.provider.displayName} • ${aiSettingsState.modelName}"
                        } else {
                            stringResource(R.string.coach_screen_no_key_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (aiSettingsState.hasSavedKey) HextechTeal else HextechGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onOpenAiSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("coach_header_api_settings_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.ai_settings_open_cd),
                        tint = HextechGold,
                    )
                }
            }

            if (isEndOfGameActive) {
                Text(
                    text = stringResource(R.string.coach_screen_eog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CoachMatchSelectorRow(
    matches: List<PostGameMatchRecord>,
    focusedMatchId: String?,
    ddragonVersion: String,
    onSelectMatch: (PostGameMatchRecord) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.coach_recent_matches_label),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(matches.take(8), key = { it.matchId }) { match ->
                val isSelected = match.matchId == focusedMatchId
                val isVictory = match.outcome == MatchOutcome.VICTORY
                val accent = if (isVictory) HextechTeal else StatWinLow
                val player = match.localPlayer

                Surface(
                    onClick = { onSelectMatch(match) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("coach_match_chip_${match.matchId}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) HextechGoldContainer else CardSurfaceElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) HextechGold else HairlineBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AsyncImage(
                            model = DDragonUrlProvider.championIconUrl(player.championId, ddragonVersion),
                            contentDescription = stringResource(R.string.champion_portrait_cd, player.championNameTr),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, accent, RoundedCornerShape(8.dp)),
                        )
                        Column {
                            Text(
                                text = player.championNameTr,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = "${match.outcome.labelTr} • ${player.kdaText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
