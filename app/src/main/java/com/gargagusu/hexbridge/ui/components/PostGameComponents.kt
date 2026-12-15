package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.CoachAnalysisUiState
import com.gargagusu.hexbridge.model.CoachQaMessage
import com.gargagusu.hexbridge.model.CoachQaUiState
import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.model.EndOfGameParticipant
import com.gargagusu.hexbridge.model.MatchOutcome
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import java.text.NumberFormat
import java.util.Locale

private val turkishIntFormat: NumberFormat
    get() = NumberFormat.getIntegerInstance(Locale("tr", "TR"))

/**
 * Üst Oyun Sonu Özet Kartı:
 * ZAFER / BOZGUN başlığı, oyun modu, maç süresi ve K/D/A + CS + Görüş Skoru + Hasar Payı özeti.
 */
@Composable
fun PostGameBannerCard(
    match: PostGameMatchRecord,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val isVictory = match.outcome == MatchOutcome.VICTORY
    val outcomeAccent = if (isVictory) HextechTeal else StatWinLow
    val outcomeGlow = if (isVictory) HextechTealContainer else StatWinLow.copy(alpha = 0.22f)
    val player = match.localPlayer

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_game_banner_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.5.dp, outcomeAccent.copy(alpha = 0.8f)),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            outcomeGlow.copy(alpha = 0.65f),
                            CardSurface,
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = match.outcome.labelTr,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                        ),
                        color = outcomeAccent,
                    )
                    Text(
                        text = "${match.gameModeLabelTr} • ${match.formattedDuration}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, outcomeAccent, RoundedCornerShape(14.dp)),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "${player.championNameTr} • ${player.role.labelTr}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.pg_kda_ratio_format,
                            player.kdaText,
                            String.format(Locale("tr", "TR"), "%.2f", player.kdaRatio),
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = outcomeAccent,
                    )
                }
            }

            // 4 kompakt metrik kutusu: CS, Görüş Skoru, Hasar Payı, Altın
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricMiniPill(
                    label = stringResource(R.string.pg_metric_cs),
                    value = "${player.cs} (${String.format(Locale("tr", "TR"), "%.1f", match.localCsPerMinute)}/dk)",
                    accentColor = HextechTeal,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniPill(
                    label = stringResource(R.string.pg_metric_vision),
                    value = "${player.visionScore}",
                    accentColor = if (player.visionScore < 15) StatWinLow else HextechGold,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniPill(
                    label = stringResource(R.string.pg_metric_dmg_share),
                    value = "%${String.format(Locale("tr", "TR"), "%.0f", match.localDamageSharePercent)}",
                    accentColor = HextechGold,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetricMiniPill(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = InputSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 10 Oyunculu Hasar Tablosu:
 * Mavi ve Kırmızı takım tüm oyuncuları, şampiyon ikonu, K/D/A, eşyaları ve
 * en yüksek hasara oranlı yatay hasar çubuğuyla gösterir.
 */
@Composable
fun MatchDamageScoreboardCard(
    match: PostGameMatchRecord,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val maxDamage = match.maxDamageToChampions

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_game_damage_scoreboard"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.pg_scoreboard_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            TeamScoreboardHeader(
                teamName = stringResource(R.string.pg_blue_team_label),
                objectivesText = match.blueTeamObjectivesTr,
                accentColor = HextechTeal,
            )

            match.blueTeam.forEach { participant ->
                ParticipantDamageRow(
                    participant = participant,
                    maxDamage = maxDamage,
                    ddragonVersion = ddragonVersion,
                    teamAccent = HextechTeal,
                )
            }

            HorizontalDivider(
                color = HairlineBorder,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            TeamScoreboardHeader(
                teamName = stringResource(R.string.pg_red_team_label),
                objectivesText = match.redTeamObjectivesTr,
                accentColor = StatWinLow,
            )

            match.redTeam.forEach { participant ->
                ParticipantDamageRow(
                    participant = participant,
                    maxDamage = maxDamage,
                    ddragonVersion = ddragonVersion,
                    teamAccent = StatWinLow,
                )
            }
        }
    }
}

@Composable
private fun TeamScoreboardHeader(
    teamName: String,
    objectivesText: String,
    accentColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = teamName,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = accentColor,
        )
        Text(
            text = objectivesText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ParticipantDamageRow(
    participant: EndOfGameParticipant,
    maxDamage: Int,
    ddragonVersion: String,
    teamAccent: Color,
) {
    val damageRatio = (participant.damageToChampions.toFloat() / maxDamage.toFloat()).coerceIn(0.04f, 1f)
    val rowBg = if (participant.isLocalPlayer) {
        HextechTealContainer.copy(alpha = 0.42f)
    } else {
        InputSurface
    }
    val rowBorder = if (participant.isLocalPlayer) {
        HextechTeal.copy(alpha = 0.85f)
    } else {
        HairlineBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pg_player_row_${participant.participantId}"),
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        border = BorderStroke(if (participant.isLocalPlayer) 1.25.dp else 0.75.dp, rowBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = DDragonUrlProvider.championIconUrl(participant.championId, ddragonVersion),
                    contentDescription = stringResource(R.string.champion_portrait_cd, participant.championNameTr),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, teamAccent.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = participant.summonerName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (participant.isLocalPlayer) HextechTeal else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "• ${participant.role.labelTr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "${participant.kdaText}  •  ${participant.cs} CS  •  Görüş ${participant.visionScore}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Seçilen eşya ikonları (6 slot)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    participant.itemIds.take(6).forEach { itemId ->
                        if (itemId > 0) {
                            AsyncImage(
                                model = DDragonUrlProvider.itemIconUrl(itemId, ddragonVersion),
                                contentDescription = stringResource(R.string.pg_item_icon_cd, itemId),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(0.5.dp, HairlineBorder, RoundedCornerShape(4.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CardSurface)
                                    .border(0.5.dp, HairlineBorder, RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }
            }

            // Şampiyonlara verilen hasar çubuğu + net sayı
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LinearProgressIndicator(
                    progress = { damageRatio },
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (participant.side == DraftSide.BLUE) HextechTeal else StatWinLow,
                    trackColor = CardSurface,
                )
                Text(
                    text = turkishIntFormat.format(participant.damageToChampions),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Yapay Zeka LoL Koçu Yorumu Kartı (Firebase AI Logic / Gemini):
 * - İyi yaptığı 1-2 nokta
 * - Eksik kaldığı 2-3 nokta
 * - Bir sonraki maç için somut tavsiye
 * - "Tekrar Analiz Et" ve "Koça Soru Sor" canlı akışlı soru-cevap bölümü
 */
@Composable
fun AiCoachAnalysisCard(
    coachState: CoachAnalysisUiState,
    qaMessages: List<CoachQaMessage>,
    qaState: CoachQaUiState,
    onReanalyze: () -> Unit,
    onAskQuestion: (String) -> Unit,
    onOpenAiSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showAskBox by rememberSaveable { mutableStateOf(false) }
    var questionInput by rememberSaveable { mutableStateOf("") }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_coach_analysis_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.25.dp, HextechGold.copy(alpha = 0.75f)),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(HextechGoldContainer)
                        .border(1.dp, HextechGold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = HextechGold,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pg_ai_coach_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.pg_ai_coach_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (onOpenAiSettings != null) {
                    IconButton(
                        onClick = onOpenAiSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_coach_open_settings_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.ai_settings_open_cd),
                            tint = HextechGold,
                        )
                    }
                }
            }

            when (coachState) {
                CoachAnalysisUiState.Idle -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(InputSurface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = HextechGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.coach_idle_match_prompt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                CoachAnalysisUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(InputSurface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            color = HextechGold,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.pg_ai_coach_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is CoachAnalysisUiState.MissingApiKey -> {
                    MissingApiKeyBanner(
                        message = coachState.message,
                        onOpenAiSettings = onOpenAiSettings,
                    )
                }

                is CoachAnalysisUiState.WaitingForLcuData -> {
                    WaitingForLcuBanner(message = coachState.message)
                }

                is CoachAnalysisUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatWinLow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = StatWinLow,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = coachState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                is CoachAnalysisUiState.Success -> {
                    val analysis = coachState.analysis

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HextechGoldContainer.copy(alpha = 0.45f),
                        border = BorderStroke(0.75.dp, HextechGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = analysis.headlineTr,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (analysis.modelUsed.isNotBlank()) {
                                Text(
                                    text = analysis.modelUsed,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HextechGold,
                                )
                            }
                        }
                    }

                    if (!analysis.rawTextFallback.isNullOrBlank()) {
                        FormattedCoachTextBox(text = analysis.rawTextFallback)
                    } else {
                        // 1) Performans Özeti (KDA, CS/dk, görüş skoru, hasar payı)
                        if (analysis.strengths.isNotEmpty()) {
                            CoachBulletSection(
                                title = stringResource(R.string.pg_ai_coach_strengths_title),
                                bullets = analysis.strengths,
                                icon = Icons.Rounded.CheckCircle,
                                accentColor = StatWinHigh,
                            )
                        }

                        // 2) En Kritik 2 Gelişim Noktası (sayısal verilere dayalı)
                        if (analysis.improvements.isNotEmpty()) {
                            CoachBulletSection(
                                title = stringResource(R.string.pg_ai_coach_improvements_title),
                                bullets = analysis.improvements,
                                icon = Icons.Rounded.WarningAmber,
                                accentColor = StatWinLow,
                            )
                        }

                        // 3) Sonraki Maç İçin Tek Ölçülebilir Hedef
                        if (analysis.nextMatchTip.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HextechTealContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.75f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = HextechTeal,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = stringResource(R.string.pg_ai_coach_next_tip_title),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = HextechTeal,
                                        )
                                        Text(
                                            text = analysis.nextMatchTip,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Aksiyon butonları: Analiz Et / Tekrar Analiz Et & Koça Soru Sor (min 48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val isIdle = coachState is CoachAnalysisUiState.Idle
                OutlinedButton(
                    onClick = onReanalyze,
                    enabled = coachState !is CoachAnalysisUiState.Loading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_coach_reanalyze_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HextechGold),
                ) {
                    Icon(
                        imageVector = if (isIdle) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isIdle) R.string.history_analyze_match_btn else R.string.pg_ai_coach_reanalyze_btn
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }

                Button(
                    onClick = { showAskBox = !showAskBox },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_coach_ask_toggle_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QuestionAnswer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pg_ai_coach_ask_btn),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        softWrap = false,
                    )
                }
            }

            // Koça Soru Sor canlı sohbet bölümü
            AnimatedVisibility(visible = showAskBox || qaMessages.isNotEmpty() || qaState !is CoachQaUiState.Idle) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = HairlineBorder)

                    qaMessages.forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (msg.isUser) HextechTealContainer.copy(alpha = 0.45f) else InputSurface,
                            border = BorderStroke(
                                0.75.dp,
                                if (msg.isUser) HextechTeal.copy(alpha = 0.6f) else HairlineBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (msg.isUser) stringResource(R.string.pg_qa_user_label) else stringResource(R.string.pg_qa_coach_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (msg.isUser) HextechTeal else HextechGold,
                                )
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    when (qaState) {
                        CoachQaUiState.Idle -> Unit
                        CoachQaUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = HextechTeal,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.pg_qa_loading),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        is CoachQaUiState.Streaming -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InputSurface,
                                border = BorderStroke(0.75.dp, HextechGold.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = qaState.partialText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        is CoachQaUiState.Error -> {
                            Text(
                                text = qaState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatWinLow,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.pg_qa_input_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HextechTeal,
                                unfocusedBorderColor = HairlineBorder,
                                focusedContainerColor = InputSurface,
                                unfocusedContainerColor = InputSurface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_coach_question_input"),
                        )

                        Button(
                            onClick = {
                                val trimmed = questionInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    onAskQuestion(trimmed)
                                    questionInput = ""
                                }
                            },
                            enabled = questionInput.isNotBlank() &&
                                qaState !is CoachQaUiState.Loading &&
                                qaState !is CoachQaUiState.Streaming,
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("ai_coach_send_question_btn"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HextechGold,
                                contentColor = InkOnAccent,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.pg_qa_send_cd),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachBulletSection(
    title: String,
    bullets: List<String>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = accentColor,
        )
        bullets.forEach { point ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                )
                Text(
                    text = point,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
