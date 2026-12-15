package com.gargagusu.hexbridge.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.LiveGameUiState
import com.gargagusu.hexbridge.ui.components.LiveEnemyThreatCard
import com.gargagusu.hexbridge.ui.components.LiveGameWaitingCard
import com.gargagusu.hexbridge.ui.components.LiveMyChampionCard
import com.gargagusu.hexbridge.ui.components.LivePlayerRowCard
import com.gargagusu.hexbridge.ui.components.LiveScoreboardHeroCard
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.WildRiftGold

private val BlueHeaderAccent = Color(0xFF2FA4FF)
private val RedHeaderAccent = Color(0xFFFF5A5F)

/**
 * Oyun İçi (InProgress) Canlı Maç Takip Görünümü.
 * Mevcut Oyun/Lobi sekmesinin içinde otomatik olarak gösterilir; maç bittiğinde (EndOfGame / None)
 * normal Lobi ekranına geri döner.
 */
@Composable
fun LiveGameScreen(
    uiState: LiveGameUiState,
    onRefreshNow: () -> Unit,
    onOpenConnectionTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechTeal.copy(alpha = 0.16f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.08f),
                        radius = size.width * 0.85f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechGold.copy(alpha = 0.10f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.22f),
                        radius = size.width * 0.72f,
                    )
                )
            }
            .testTag("live_game_screen_root"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
        ) {
            // Üst Başlık Çubuğu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.live_game_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = WildRiftGold,
                    )
                    Text(
                        text = stringResource(R.string.live_game_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HextechTealContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = stringResource(R.string.live_game_polling_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HextechTeal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    IconButton(
                        onClick = onRefreshNow,
                        enabled = uiState.isBridgeConnected && !uiState.isRefreshing,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("live_game_refresh_btn"),
                    ) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                color = HextechTeal,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.live_game_refresh_now_btn),
                                tint = if (uiState.isBridgeConnected) HextechTeal else InkSecondary,
                            )
                        }
                    }
                }
            }

            val snapshot = uiState.snapshot
            if (snapshot == null || snapshot.players.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LiveGameWaitingCard(
                        isBridgeConnected = uiState.isBridgeConnected,
                        isRefreshing = uiState.isRefreshing,
                        statusNoticeTr = uiState.statusNoticeTr,
                        onRefreshNow = onRefreshNow,
                        onOpenConnectionTab = onOpenConnectionTab,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("live_game_content_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. Canlı Skor & Süre + Ejder/Baron Özet Kartı
                    item(key = "live_scoreboard_hero") {
                        LiveScoreboardHeroCard(snapshot = snapshot)
                    }

                    // 2. Kendi Şampiyonum Özet Kartı (Seviye, Altın, KDA, CS/dk)
                    item(key = "live_my_champion") {
                        LiveMyChampionCard(
                            snapshot = snapshot,
                            ddragonVersion = uiState.ddragonVersion,
                        )
                    }

                    // 3. Rakip Tehdit Analizi & Karşı Eşya Önerileri
                    uiState.threatReport?.let { report ->
                        item(key = "live_enemy_threat") {
                            LiveEnemyThreatCard(
                                report = report,
                                ddragonVersion = uiState.ddragonVersion,
                            )
                        }
                    }

                    // 4. Mavi Takım (5 Oyuncu)
                    item(key = "live_blue_team_header") {
                        LiveTeamSectionHeader(
                            title = stringResource(R.string.pg_blue_team_label),
                            kills = snapshot.blueObjectives.totalKills,
                            accent = BlueHeaderAccent,
                        )
                    }
                    itemsIndexed(
                        items = snapshot.bluePlayers,
                        key = { index, player -> "blue_${index}_${player.championDDragonId}_${player.displayName}" },
                    ) { _, player ->
                        LivePlayerRowCard(
                            player = player,
                            gameTimeSeconds = snapshot.gameTimeSeconds,
                            ddragonVersion = uiState.ddragonVersion,
                        )
                    }

                    // 5. Kırmızı Takım (5 Oyuncu)
                    item(key = "live_red_team_header") {
                        LiveTeamSectionHeader(
                            title = stringResource(R.string.pg_red_team_label),
                            kills = snapshot.redObjectives.totalKills,
                            accent = RedHeaderAccent,
                        )
                    }
                    itemsIndexed(
                        items = snapshot.redPlayers,
                        key = { index, player -> "red_${index}_${player.championDDragonId}_${player.displayName}" },
                    ) { _, player ->
                        LivePlayerRowCard(
                            player = player,
                            gameTimeSeconds = snapshot.gameTimeSeconds,
                            ddragonVersion = uiState.ddragonVersion,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTeamSectionHeader(
    title: String,
    kills: Int,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp,
            ),
            color = accent,
        )
        Text(
            text = stringResource(R.string.live_game_team_kills_format, kills),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary,
        )
    }
}
