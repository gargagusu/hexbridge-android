package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.data.DDragonUrlProvider
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.DraftPickStep
import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.DeepNavyBg
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import kotlin.math.roundToInt

/**
 * Klasik LoL üst durum & ban çubuğu:
 * "5v5 SIRALI SEÇİM" başlığı, ortada büyük geri sayım sayacı, iki yanda 5'er Mavi & Kırmızı ban yuvası,
 * hemen altında net aşama bilgisi ve 1-2-2-2-2-1 seçim sırası şeridi.
 */
@Composable
fun LobbyTopBanBar(
    phase: ChampionSelectPhase,
    phaseStatusBanner: String,
    timerSeconds: Int,
    isMyTurn: Boolean,
    draftStep: DraftPickStep?,
    blueBans: List<String>,
    redBans: List<String>,
    ddragonVersion: String,
    modifier: Modifier = Modifier,
) {
    val targetPhaseAccent = when (phase) {
        ChampionSelectPhase.BAN_PHASE -> StatWinLow
        ChampionSelectPhase.PICK_PHASE -> if (isMyTurn) HextechTeal else HextechGold
        ChampionSelectPhase.ROLE_ASSIGNED, ChampionSelectPhase.MATCH_FOUND -> HextechGold
        ChampionSelectPhase.SKIN_SELECT -> HextechTeal
        ChampionSelectPhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val phaseAccent by animateColorAsState(
        targetValue = targetPhaseAccent,
        animationSpec = tween(durationMillis = 280),
        label = "cs_phase_accent",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_top_ban_bar"),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.cs_mode_title),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = HextechGold,
            )

            // [5 Mavi Ban]  —  [Büyük Sayaç]  —  [5 Kırmızı Ban]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(5) { idx ->
                        BanFrameIcon(
                            championId = blueBans.getOrNull(idx),
                            ddragonVersion = ddragonVersion,
                            accentColor = HextechTeal,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }

                // Merkez Büyük Geri Sayım Sayacı
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .widthIn(min = 54.dp)
                        .testTag("cs_center_timer"),
                    shape = RoundedCornerShape(12.dp),
                    color = DeepNavyBg,
                    border = BorderStroke(1.5.dp, phaseAccent),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = timerSeconds.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = if (timerSeconds <= 5) StatWinLow else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(5) { idx ->
                        BanFrameIcon(
                            championId = redBans.getOrNull(idx),
                            ddragonVersion = ddragonVersion,
                            accentColor = StatWinLow,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }

            // Aktif Aşama / Sıra Çubuğu (Yumuşak geçişli)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cs_phase_status_pill"),
                shape = RoundedCornerShape(10.dp),
                color = phaseAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.65f)),
            ) {
                AnimatedContent(
                    targetState = phaseStatusBanner,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { -it / 3 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 3 })
                    },
                    label = "cs_phase_banner_text",
                ) { bannerText ->
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = phaseAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // 1-2-2-2-2-1 Sıralı Seçim Turu Göstergesi
            if (phase == ChampionSelectPhase.PICK_PHASE && draftStep != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cs_draft_order_strip"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DraftPickStep.entries.forEach { step ->
                        val isCurrent = step == draftStep
                        val stepColor = if (step.side == DraftSide.BLUE) HextechTeal else StatWinLow
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isCurrent) stepColor else stepColor.copy(alpha = 0.14f),
                            border = BorderStroke(
                                width = if (isCurrent) 1.25.dp else 0.75.dp,
                                color = if (isCurrent) stepColor else stepColor.copy(alpha = 0.45f),
                            ),
                        ) {
                            Text(
                                text = "${step.side.labelTr.first()}${step.countBadge}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isCurrent) InkOnAccent else stepColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BanFrameIcon(
    championId: String?,
    ddragonVersion: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(6.dp)
    val frameBorderColor by animateColorAsState(
        targetValue = if (championId != null) accentColor.copy(alpha = 0.88f) else HairlineBorder,
        animationSpec = tween(durationMillis = 260),
        label = "ban_frame_border",
    )

    Box(
        modifier = modifier
            .size(24.dp)
            .clip(shape)
            .background(InputSurface)
            .border(
                width = 1.dp,
                color = frameBorderColor,
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = championId,
            transitionSpec = {
                (scaleIn(initialScale = 0.72f, animationSpec = tween(220)) + fadeIn(tween(200))) togetherWith
                    (scaleOut(targetScale = 0.85f, animationSpec = tween(140)) + fadeOut(tween(140)))
            },
            label = "ban_slot_content",
        ) { bannedId ->
            if (bannedId != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(DDragonUrlProvider.championIconUrl(bannedId, ddragonVersion))
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.cs_ban_slot_cd, bannedId),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp),
                            )
                        },
                        error = {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp),
                            )
                        },
                    )
                    // Ban çapraz çizgi efekti
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = StatWinLow.copy(alpha = 0.85f),
                            start = Offset(2f, size.height - 2f),
                            end = Offset(size.width - 2f, 2f),
                            strokeWidth = 2.2f,
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cs_ban_slot_empty_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

/**
 * Maç kabulünden hemen sonra Sihirdar Vadisi haritası üzerinde 5 koridoru ve oyuncuya gelen rolü vurgulayan kart.
 */
@Composable
fun RoleAssignedMapCard(
    myRole: ChampionRole,
    onProceedToBan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_role_assigned_map_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.5.dp, HextechGold),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.cs_role_assigned_title_format, myRole.labelTr),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = HextechGold,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.cs_role_assigned_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            // Stilize Sihirdar Vadisi Haritası ve 5 Koridor İşaretçisi
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 260.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepNavyBg)
                    .border(1.dp, HextechGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = size.minDimension * 0.14f
                    val topLanePath = Path().apply {
                        moveTo(pad, size.height - pad)
                        lineTo(pad, pad)
                        lineTo(size.width - pad, pad)
                    }
                    val botLanePath = Path().apply {
                        moveTo(pad, size.height - pad)
                        lineTo(size.width - pad, size.height - pad)
                        lineTo(size.width - pad, pad)
                    }
                    // Üst ve Alt Koridorlar
                    drawPath(
                        path = topLanePath,
                        color = HairlineBorder,
                        style = Stroke(width = 10f, cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = botLanePath,
                        color = HairlineBorder,
                        style = Stroke(width = 10f, cap = StrokeCap.Round),
                    )
                    // Orta Koridor
                    drawLine(
                        color = HairlineBorder,
                        start = Offset(pad, size.height - pad),
                        end = Offset(size.width - pad, pad),
                        strokeWidth = 9f,
                        cap = StrokeCap.Round,
                    )
                    // Nehir
                    drawLine(
                        color = HextechTeal.copy(alpha = 0.3f),
                        start = Offset(pad * 1.1f, pad * 1.1f),
                        end = Offset(size.width - pad * 1.1f, size.height - pad * 1.1f),
                        strokeWidth = 12f,
                        cap = StrokeCap.Round,
                    )
                    // Mavi & Kırmızı Üsler
                    drawCircle(
                        color = HextechTeal.copy(alpha = 0.7f),
                        radius = 12f,
                        center = Offset(pad, size.height - pad),
                    )
                    drawCircle(
                        color = StatWinLow.copy(alpha = 0.7f),
                        radius = 12f,
                        center = Offset(size.width - pad, pad),
                    )
                }

                // 5 Koridor Konumları
                val roleCoords = listOf(
                    Triple(ChampionRole.TOP, 0.20f, 0.18f),
                    Triple(ChampionRole.JUNGLE, 0.34f, 0.38f),
                    Triple(ChampionRole.MID, 0.50f, 0.50f),
                    Triple(ChampionRole.ADC, 0.78f, 0.80f),
                    Triple(ChampionRole.SUPPORT, 0.62f, 0.82f),
                )

                roleCoords.forEach { (role, relX, relY) ->
                    val isAssigned = role == myRole
                    val pillW = if (isAssigned) 68.dp else 54.dp
                    val pillH = if (isAssigned) 30.dp else 24.dp
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (widthPx * relX - pillW.toPx() / 2f).roundToInt(),
                                    y = (heightPx * relY - pillH.toPx() / 2f).roundToInt(),
                                )
                            },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAssigned) HextechGold else CardSurfaceElevated,
                            border = BorderStroke(
                                width = if (isAssigned) 2.dp else 1.dp,
                                color = if (isAssigned) Color.White.copy(alpha = 0.85f) else HairlineBorder,
                            ),
                            shadowElevation = if (isAssigned) 6.dp else 0.dp,
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = pillW)
                                    .height(pillH)
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = role.labelTr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isAssigned) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = if (isAssigned) 11.sp else 10.sp,
                                    ),
                                    color = if (isAssigned) InkOnAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onProceedToBan,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("cs_proceed_to_ban_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechTeal,
                    contentColor = InkOnAccent,
                ),
            ) {
                Text(
                    text = stringResource(R.string.cs_proceed_to_ban),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(modifier = Modifier.size(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun MatchFoundOverlayCard(
    assignedRole: ChampionRole?,
    remainingSeconds: Int,
    totalSeconds: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetProgress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 920, easing = LinearEasing),
        label = "match_found_ring",
    )
    val acceptPulse by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 1050,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.35f,
        label = "cs_match_found_accept_pulse",
    )
    val acceptInteraction = remember { MutableInteractionSource() }
    val declineInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_match_found_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = CardSurface,
        border = BorderStroke(1.5.dp, HextechGold),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            HextechGoldContainer.copy(alpha = 0.65f),
                            CardSurface,
                        )
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = HextechGold,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.cs_match_found_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = stringResource(R.string.cs_match_found_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 9.dp.toPx()
                    drawArc(
                        color = HairlineBorder,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = if (remainingSeconds <= 4) StatWinLow else HextechTeal,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.cs_countdown_seconds_format, remainingSeconds),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (remainingSeconds <= 4) StatWinLow else HextechGold,
                    )
                    if (assignedRole != null) {
                        Text(
                            text = assignedRole.labelTr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .drawBehind {
                            val corner = 16.dp.toPx()
                            val expand = (2.dp + 4.dp * acceptPulse).toPx()
                            drawRoundRect(
                                color = HextechTeal.copy(alpha = (0.4f - acceptPulse * 0.25f).coerceAtLeast(0.06f)),
                                topLeft = Offset(-expand, -expand),
                                size = Size(size.width + expand * 2f, size.height + expand * 2f),
                                cornerRadius = CornerRadius(corner + expand * 0.5f),
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                        },
                ) {
                    Button(
                        onClick = onAccept,
                        interactionSource = acceptInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .tactilePressScale(acceptInteraction, pressedScale = 0.96f)
                            .testTag("cs_accept_match_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HextechTeal,
                            contentColor = InkOnAccent,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.cs_accept_match),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDecline,
                    interactionSource = declineInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .tactilePressScale(declineInteraction, pressedScale = 0.96f)
                        .testTag("cs_decline_match_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.25.dp, StatWinLow),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StatWinLow,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.cs_decline_match),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
fun ChampionSelectIdleCard(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cs_idle_card"),
        shape = MaterialTheme.shapes.large,
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CardSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = HextechTeal,
                    modifier = Modifier.size(28.dp),
                )
            }

            Text(
                text = stringResource(R.string.cs_idle_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.cs_idle_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
