package com.gargagusu.hexbridge.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.CoachAnalysisUiState
import com.gargagusu.hexbridge.model.CoachQaMessage
import com.gargagusu.hexbridge.model.CoachQaUiState
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import com.gargagusu.hexbridge.ui.components.AiCoachAnalysisCard
import com.gargagusu.hexbridge.ui.components.MatchDamageScoreboardCard
import com.gargagusu.hexbridge.ui.components.PostGameBannerCard
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.ObsidianBg

/**
 * Gizli Oyun Sonu Ekranı (`POST_GAME`):
 * Alt navigasyon menüsünde kalıcı sekme olarak görünmez; maç bittiğinde (`MATCH_ENDED`) otomatik açılır.
 * "Lobiye Dön" basıldığında kapanıp maçı Geçmiş Maçlar listesine kaydeder.
 */
@Composable
fun PostGameScreen(
    match: PostGameMatchRecord,
    ddragonVersion: String,
    coachState: CoachAnalysisUiState,
    qaMessages: List<CoachQaMessage>,
    qaState: CoachQaUiState,
    onReturnToLobby: () -> Unit,
    onReanalyze: () -> Unit,
    onAskQuestion: (String) -> Unit,
    onOpenAiSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onReturnToLobby)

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
            // Üst Başlık & Lobiye Dön Çubuğu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.pg_screen_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                OutlinedButton(
                    onClick = onReturnToLobby,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("post_game_top_return_lobby_btn"),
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
                        text = stringResource(R.string.pg_return_to_lobby),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("post_game_scroll_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "pg_banner") {
                    PostGameBannerCard(
                        match = match,
                        ddragonVersion = ddragonVersion,
                    )
                }

                item(key = "pg_ai_coach") {
                    AiCoachAnalysisCard(
                        coachState = coachState,
                        qaMessages = qaMessages,
                        qaState = qaState,
                        onReanalyze = onReanalyze,
                        onAskQuestion = onAskQuestion,
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }

                item(key = "pg_scoreboard") {
                    MatchDamageScoreboardCard(
                        match = match,
                        ddragonVersion = ddragonVersion,
                    )
                }

                item(key = "pg_bottom_return_btn") {
                    Button(
                        onClick = onReturnToLobby,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("post_game_bottom_return_lobby_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HextechTeal,
                            contentColor = InkOnAccent,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pg_return_to_lobby_and_save),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}
