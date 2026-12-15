package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.DraftPickStep
import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.model.TeamMemberLobbySlot
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinLow

/**
 * Sol Takım Sütunu (Bizim Takım — 5 Oyuncu):
 * Şampiyon ikonu, oyuncu adı, Türkçe koridor adı ("Üst", "Orman", "Orta", "Alt", "Destek").
 * Niyet edilen (hover) şampiyonlar yarı saydam + "Niyet" rozetiyle görünür.
 */
@Composable
fun BlueTeamColumn(
    members: List<TeamMemberLobbySlot>,
    activeStep: DraftPickStep?,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("cs_blue_team_column"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.cs_team_blue_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
            ),
            color = HextechTeal,
            maxLines = 1,
        )

        members.forEach { member ->
            val isPickingNow = activeStep != null &&
                activeStep.side == DraftSide.BLUE &&
                member.slotIndex in activeStep.slotIndices &&
                member.pickedChampionId == null

            TeamSideSlotCard(
                member = member,
                sideColor = HextechTeal,
                isPickingNow = isPickingNow,
                ddragonVersion = ddragonVersion,
            )
        }
    }
}

/**
 * Sağ Takım Sütunu (Rakip Takım — 5 Oyuncu):
 * Rakip şampiyon ikonları, "1. Sihirdar"..."5. Sihirdar" etiketleri ve aktif seçim vurgusu.
 */
@Composable
fun RedTeamColumn(
    members: List<TeamMemberLobbySlot>,
    activeStep: DraftPickStep?,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("cs_red_team_column"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.cs_team_red_title),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
            ),
            color = StatWinLow,
            maxLines = 1,
        )

        members.forEach { member ->
            val isPickingNow = activeStep != null &&
                activeStep.side == DraftSide.RED &&
                member.slotIndex in activeStep.slotIndices &&
                member.pickedChampionId == null

            TeamSideSlotCard(
                member = member,
                sideColor = StatWinLow,
                isPickingNow = isPickingNow,
                ddragonVersion = ddragonVersion,
            )
        }
    }
}

@Composable
private fun TeamSideSlotCard(
    member: TeamMemberLobbySlot,
    sideColor: Color,
    isPickingNow: Boolean,
    ddragonVersion: String,
) {
    val context = LocalContext.current
    val isLocked = member.pickedChampionId != null
    val isHoverOnly = !isLocked && member.intentChampionId != null
    val shownChampId = member.pickedChampionId ?: member.intentChampionId

    val pickingPulse by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        durationMillis = 880,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = isPickingNow,
        pausedValue = 0.85f,
        label = "team_slot_picking_${member.slotId}",
    )

    val targetBorderColor = when {
        isPickingNow -> HextechGold.copy(alpha = pickingPulse)
        member.isLocalPlayer -> HextechGold.copy(alpha = 0.85f)
        isLocked -> sideColor.copy(alpha = 0.82f)
        isHoverOnly -> sideColor.copy(alpha = 0.48f)
        else -> HairlineBorder
    }
    val targetBgColor = when {
        isPickingNow -> HextechGoldContainer.copy(alpha = 0.55f)
        member.isLocalPlayer -> HextechTealContainer.copy(alpha = 0.45f)
        isLocked -> sideColor.copy(alpha = 0.10f)
        else -> CardSurface
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 260),
        label = "team_slot_border_${member.slotId}",
    )
    val bgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 260),
        label = "team_slot_bg_${member.slotId}",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cs_side_slot_${member.slotId}"),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (isPickingNow || member.isLocalPlayer || isLocked) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSurfaceElevated)
                    .border(1.dp, borderColor, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (shownChampId != null) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(DDragonUrlProvider.championIconUrl(shownChampId, ddragonVersion))
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.champion_portrait_cd, shownChampId),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (isHoverOnly) 0.58f else 1f),
                        loading = {
                            Text(
                                text = shownChampId.take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = HextechGold,
                            )
                        },
                        error = {
                            Text(
                                text = shownChampId.take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = HextechGold,
                            )
                        },
                    )
                } else {
                    Icon(
                        imageVector = if (member.side == DraftSide.RED) {
                            Icons.Rounded.QuestionMark
                        } else {
                            Icons.Rounded.Person
                        },
                        contentDescription = null,
                        tint = if (isPickingNow) HextechGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Oyuncu Adı ("Sen", "Ece", "1. Sihirdar"...)
            Text(
                text = member.summonerName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = if (member.isLocalPlayer || isPickingNow) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            // Koridor Adı veya Aktif Seçim / Niyet Rozeti
            val subLabel = when {
                isPickingNow -> stringResource(R.string.cs_team_slot_picking)
                isHoverOnly && member.role != null -> "${member.role.labelTr} • ${stringResource(R.string.cs_team_slot_intent)}"
                member.role != null -> member.role.labelTr
                isLocked -> shownChampId.orEmpty()
                else -> "—"
            }
            val subColor = when {
                isPickingNow -> HextechGold
                isHoverOnly -> HextechTeal
                member.role != null -> HextechGold.copy(alpha = 0.85f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(5.dp),
                color = if (isPickingNow) HextechGold.copy(alpha = 0.18f) else InputSurface,
            ) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}
