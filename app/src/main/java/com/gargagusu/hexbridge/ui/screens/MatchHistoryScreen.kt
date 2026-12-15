package com.gargagusu.hexbridge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.CoachAnalysisUiState
import com.gargagusu.hexbridge.model.CoachQaMessage
import com.gargagusu.hexbridge.model.CoachQaUiState
import com.gargagusu.hexbridge.model.MatchOutcome
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import com.gargagusu.hexbridge.ui.components.AiCoachAnalysisCard
import com.gargagusu.hexbridge.ui.components.MatchDamageScoreboardCard
import com.gargagusu.hexbridge.ui.components.PostGameBannerCard
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.viewmodel.PostGameAndHistoryUiState
import java.text.NumberFormat
import java.util.Locale

private val historyNumberFormat: NumberFormat
    get() = NumberFormat.getIntegerInstance(Locale("tr", "TR"))

/**
 * Geçmiş Maçlar Ekranı (Alt menüdeki "Geçmiş" sekmesi):
 * - LCU verisi henüz gelmediyse "LCU maç verisi bekleniyor" mesajı gösterir (sahte veri uydurmaz).
 * - Tamamlanan veya LCU simülasyonundan yüklenen maçları kompakt kartlarla listeler.
 * - Kart seçildiğinde detaylı 10 oyunculu hasar tablosu ve Yapay Zeka LoL Koçu yorumunu açar.
 */
@Composable
fun MatchHistoryScreen(
    uiState: PostGameAndHistoryUiState,
    isBridgeConnected: Boolean,
    onRefreshFromLcu: () -> Unit,
    onOpenQrBridge: () -> Unit,
    onOpenAiSettings: (() -> Unit)? = null,
    onSelectMatch: (PostGameMatchRecord) -> Unit,
    onAnalyzeMatchInCoach: (PostGameMatchRecord) -> Unit = {},
    onCloseMatchDetail: () -> Unit,
    onReanalyzeMatch: (PostGameMatchRecord) -> Unit,
    onAskCoachQuestion: (PostGameMatchRecord, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedMatch = uiState.selectedHistoryMatch

    if (selectedMatch != null) {
        BackHandler(onBack = onCloseMatchDetail)
        MatchHistoryDetailView(
            match = selectedMatch,
            ddragonVersion = uiState.ddragonVersion,
            coachState = uiState.coachStatesByMatchId[selectedMatch.matchId] ?: CoachAnalysisUiState.Idle,
            qaMessages = uiState.qaMessagesByMatchId[selectedMatch.matchId].orEmpty(),
            qaState = uiState.qaStateByMatchId[selectedMatch.matchId] ?: CoachQaUiState.Idle,
            onBack = onCloseMatchDetail,
            onReanalyze = { onReanalyzeMatch(selectedMatch) },
            onAskQuestion = { q -> onAskCoachQuestion(selectedMatch, q) },
            onOpenAiSettings = onOpenAiSettings,
            modifier = modifier,
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .testTag("match_history_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "history_header") {
                MatchHistoryHeaderCard(
                    lcuConnected = uiState.lcuConnected,
                    isBridgeConnected = isBridgeConnected,
                    isLoading = uiState.isLoadingHistory,
                    errorTr = uiState.historyErrorTr,
                    matchCount = uiState.matchHistory.size,
                    onRefreshFromLcu = onRefreshFromLcu,
                    onOpenQrBridge = onOpenQrBridge,
                )
            }

            if (uiState.isLoadingHistory && uiState.matchHistory.isEmpty()) {
                item(key = "history_loading") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = CardSurface,
                        border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                color = HextechTeal,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                            )
                            Text(
                                text = stringResource(R.string.history_loading_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else if (uiState.matchHistory.isEmpty()) {
                item(key = "history_empty") {
                    MatchHistoryEmptyCard(
                        isBridgeConnected = isBridgeConnected,
                        onRefreshFromLcu = onRefreshFromLcu,
                        onOpenQrBridge = onOpenQrBridge,
                    )
                }
            } else {
                items(
                    items = uiState.matchHistory,
                    key = { it.matchId },
                ) { record ->
                    CompactHistoryMatchCard(
                        match = record,
                        ddragonVersion = uiState.ddragonVersion,
                        onClick = { onSelectMatch(record) },
                        onAnalyzeClick = { onAnalyzeMatchInCoach(record) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchHistoryHeaderCard(
    lcuConnected: Boolean,
    isBridgeConnected: Boolean,
    isLoading: Boolean,
    errorTr: String?,
    matchCount: Int,
    onRefreshFromLcu: () -> Unit,
    onOpenQrBridge: () -> Unit,
) {
    val lcuTint = if (lcuConnected) HextechTeal else HextechGold

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_header_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HextechTealContainer)
                            .border(1.dp, HextechTeal.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = HextechTeal,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.history_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.history_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (matchCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HextechTealContainer,
                        border = BorderStroke(0.75.dp, HextechTeal),
                    ) {
                        Text(
                            text = stringResource(R.string.history_count_format, matchCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HextechTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = lcuTint.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, lcuTint.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (lcuConnected) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                        contentDescription = null,
                        tint = lcuTint,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (lcuConnected) {
                            stringResource(R.string.history_lcu_connected)
                        } else {
                            stringResource(R.string.history_lcu_waiting)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!errorTr.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatWinLow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatWinLow,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = errorTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (isBridgeConnected) {
                Button(
                    onClick = onRefreshFromLcu,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("history_refresh_lcu_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = InkOnAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.history_refresh_lcu_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onOpenQrBridge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("history_connect_qr_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HextechTeal),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HextechTeal),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.history_connect_qr_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchHistoryEmptyCard(
    isBridgeConnected: Boolean,
    onRefreshFromLcu: () -> Unit,
    onOpenQrBridge: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_empty_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(CardSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = HextechGold,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.history_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = if (isBridgeConnected) onRefreshFromLcu else onOpenQrBridge,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("history_empty_action_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechTeal,
                    contentColor = InkOnAccent,
                ),
            ) {
                Icon(
                    imageVector = if (isBridgeConnected) Icons.Rounded.Refresh else Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBridgeConnected) {
                        stringResource(R.string.history_refresh_lcu_btn)
                    } else {
                        stringResource(R.string.history_connect_qr_btn)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun CompactHistoryMatchCard(
    match: PostGameMatchRecord,
    ddragonVersion: String,
    onClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
) {
    val isVictory = match.outcome == MatchOutcome.VICTORY
    val stripeColor = if (isVictory) HextechTeal else StatWinLow
    val player = match.localPlayer
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("history_match_card_${match.matchId}"),
        shape = shape,
        color = CardSurface,
        border = BorderStroke(1.dp, stripeColor.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Sol Zafer / Bozgun renk şeridi
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(stripeColor),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = DDragonUrlProvider.championIconUrl(player.championId, ddragonVersion),
                        contentDescription = stringResource(R.string.champion_portrait_cd, player.championNameTr),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, stripeColor, RoundedCornerShape(12.dp)),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = match.outcome.labelTr,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = stripeColor,
                            )
                            Text(
                                text = "• ${player.championNameTr} (${player.role.labelTr})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = "${player.kdaText}  •  Hasar: ${historyNumberFormat.format(player.damageToChampions)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = "${match.gameModeLabelTr} • ${match.formattedDuration} • ${match.playedAtLabelTr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.history_open_detail_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }

                HorizontalDivider(color = HairlineBorder.copy(alpha = 0.6f))

                OutlinedButton(
                    onClick = onAnalyzeClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("history_analyze_match_btn_${match.matchId}"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HextechGoldContainer.copy(alpha = 0.28f),
                        contentColor = HextechGold,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.history_analyze_match_btn),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchHistoryDetailView(
    match: PostGameMatchRecord,
    ddragonVersion: String,
    coachState: CoachAnalysisUiState,
    qaMessages: List<CoachQaMessage>,
    qaState: CoachQaUiState,
    onBack: () -> Unit,
    onReanalyze: () -> Unit,
    onAskQuestion: (String) -> Unit,
    onOpenAiSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("history_detail_back_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, HextechTeal),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HextechTeal),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.history_back_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }

                Text(
                    text = stringResource(R.string.history_detail_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("history_detail_scroll"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hist_detail_banner") {
                    PostGameBannerCard(
                        match = match,
                        ddragonVersion = ddragonVersion,
                    )
                }
                item(key = "hist_detail_coach") {
                    AiCoachAnalysisCard(
                        coachState = coachState,
                        qaMessages = qaMessages,
                        qaState = qaState,
                        onReanalyze = onReanalyze,
                        onAskQuestion = onAskQuestion,
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }
                item(key = "hist_detail_scoreboard") {
                    MatchDamageScoreboardCard(
                        match = match,
                        ddragonVersion = ddragonVersion,
                    )
                }
            }
        }
    }
}
