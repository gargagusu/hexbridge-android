package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.LcuAvailableQueue
import com.gargagusu.hexbridge.model.LobbyUiState
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.HextechTealDim
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerMid
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerTop
import com.gargagusu.hexbridge.ui.theme.WildRiftGold
import java.util.Locale

/**
 * En üstteki interaktif Wild Rift Mod Şeridi:
 * LCU'dan gelen aktif oyun modunu gösterir; tıklandığında tüm aktif modlar çekmecesini açar.
 */
@Composable
fun WildRiftTopModeBar(
    activeQueue: LcuAvailableQueue?,
    displayedModeTitle: String,
    activeQueuesCount: Int,
    isLoadingQueues: Boolean,
    isLobbyActive: Boolean,
    isSearchingMatch: Boolean,
    occupiedSlots: Int,
    formattedSearchTime: String,
    isCommandSyncing: Boolean,
    onOpenModePicker: () -> Unit,
    onDisbandLobby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripInteraction = remember { MutableInteractionSource() }
    val statusColor by animateColorAsState(
        targetValue = when {
            isSearchingMatch -> HextechTeal
            isLobbyActive -> StatWinHigh
            else -> InkSecondary
        },
        animationSpec = tween(260),
        label = "wr_top_status_color",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 54.dp)
                .tactilePressScale(stripInteraction, pressedScale = 0.97f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = stripInteraction,
                    indication = ripple(color = WildRiftGold.copy(alpha = 0.25f)),
                    onClick = onOpenModePicker,
                )
                .testTag("lobby_top_mode_strip"),
            shape = RoundedCornerShape(14.dp),
            color = WildRiftBannerMid.copy(alpha = 0.86f),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isSearchingMatch) HextechTeal.copy(alpha = 0.85f) else WildRiftGold.copy(alpha = 0.65f),
            ),
            tonalElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HextechGoldContainer.copy(alpha = 0.78f))
                        .border(1.dp, WildRiftGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoadingQueues && activeQueue == null) {
                        CircularProgressIndicator(
                            color = WildRiftGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = activeQueueIcon(activeQueue),
                            contentDescription = null,
                            tint = WildRiftGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AnimatedContent(
                        targetState = displayedModeTitle,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically { -it / 3 }) togetherWith
                                (fadeOut(tween(140)) + slideOutVertically { it / 3 })
                        },
                        label = "wr_mode_title_anim",
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.3.sp,
                            ),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        val baseStatus = when {
                            isSearchingMatch -> stringResource(R.string.lobby_status_searching, formattedSearchTime)
                            isLobbyActive -> stringResource(R.string.lobby_status_active, occupiedSlots)
                            else -> stringResource(R.string.lobby_status_closed)
                        }
                        val statusText = if (activeQueuesCount > 0 && !isSearchingMatch) {
                            "$baseStatus • ${stringResource(R.string.lobby_active_modes_count, activeQueuesCount)}"
                        } else {
                            baseStatus
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = WildRiftBannerTop,
                    border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.55f)),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.lobby_wr_mode_picker_cd),
                            tint = WildRiftGold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isLobbyActive,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.85f),
        ) {
            val disbandInteraction = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .tactilePressScale(disbandInteraction, pressedScale = 0.92f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        enabled = !isCommandSyncing,
                        interactionSource = disbandInteraction,
                        indication = ripple(color = StatWinLow.copy(alpha = 0.3f)),
                        onClick = onDisbandLobby,
                    )
                    .testTag("lobby_disband_button"),
                shape = RoundedCornerShape(14.dp),
                color = StatWinLow.copy(alpha = 0.14f),
                border = BorderStroke(1.2.dp, StatWinLow.copy(alpha = 0.75f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isCommandSyncing) {
                        CircularProgressIndicator(
                            color = StatWinLow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = stringResource(R.string.lobby_disband_button),
                            tint = StatWinLow,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * "+" slotuna veya takım arkadaşı mini sancağına dokunulduğunda çıkan
 * yumuşak geçişli bilgilendirici / aksiyonlu geri bildirim şeridi.
 */
@Composable
fun WildRiftSlotFeedbackBanner(
    message: String?,
    showCreateAction: Boolean,
    onCreateLobby: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lobby_slot_feedback_banner"),
            shape = RoundedCornerShape(14.dp),
            color = WildRiftBannerTop.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.75f)),
            tonalElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = HextechTeal,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (showCreateAction) {
                    Surface(
                        onClick = {
                            onDismiss()
                            onCreateLobby()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = HextechTeal,
                        modifier = Modifier.heightIn(min = 36.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.lobby_create_button),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkOnAccent,
                                softWrap = false,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cs_dismiss_warning_cd),
                        tint = InkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * LCU'dan dönen gerçek lobi kurma / mod değiştirme hata mesajını ekranda gösterir.
 */
@Composable
fun WildRiftLobbyErrorBanner(
    errorMessage: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !errorMessage.isNullOrBlank(),
        enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lobby_lcu_error_banner"),
            shape = RoundedCornerShape(14.dp),
            color = StatWinLow.copy(alpha = 0.18f),
            border = BorderStroke(1.2.dp, StatWinLow.copy(alpha = 0.85f)),
            tonalElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = StatWinLow,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = InkPrimary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cs_dismiss_warning_cd),
                        tint = InkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Dinamik Alt Aksiyon Barı:
 * - Sol: Yalnızca koridor seçimi gerektiren modlarda seçili 1. ve 2. koridorun canlı özeti.
 * - Sağ: Geniş, parlak turkuaz "LOBİ KUR" / "MAÇ ARA" butonu; sıra beklenirken
 *   aktif arama tarama animasyonu, sayaç ve iptal seçeneği.
 */
@Composable
fun WildRiftBottomActionBar(
    isLobbyActive: Boolean,
    isSearchingMatch: Boolean,
    formattedSearchTime: String,
    primaryRole: ChampionRole,
    secondaryRole: ChampionRole,
    requiresRoleSelection: Boolean,
    isCommandSyncing: Boolean,
    onOpenRolePicker: () -> Unit,
    onCreateLobby: () -> Unit,
    onStartSearch: () -> Unit,
    onCancelSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val roleInteraction = remember { MutableInteractionSource() }
    val ctaInteraction = remember { MutableInteractionSource() }
    val isCtaPressed by ctaInteraction.collectIsPressedAsState()

    val shimmerProgress by rememberLifecycleAwareInfiniteFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        durationMillis = if (isSearchingMatch) 1500 else 2800,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        active = true,
        pausedValue = -0.4f,
        label = "wr_cta_shimmer",
    )
    val searchPulse by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        durationMillis = 900,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = isSearchingMatch,
        pausedValue = 0.8f,
        label = "wr_search_pulse",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_match_search_bar"),
        shape = RoundedCornerShape(18.dp),
        color = WildRiftBannerBottom.copy(alpha = 0.92f),
        border = BorderStroke(
            width = 1.25.dp,
            color = when {
                isSearchingMatch -> HextechTeal.copy(alpha = searchPulse)
                isLobbyActive -> HextechTeal.copy(alpha = 0.65f)
                else -> WildRiftGold.copy(alpha = 0.55f)
            },
        ),
        tonalElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Sol: Yalnızca koridor seçimi gerektiren modlarda canlı 1. ve 2. koridor özeti
            AnimatedVisibility(
                visible = requiresRoleSelection,
                enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.88f),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f),
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .tactilePressScale(roleInteraction, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = roleInteraction,
                            indication = ripple(color = WildRiftGold.copy(alpha = 0.25f)),
                            onClick = onOpenRolePicker,
                        )
                        .testTag("lobby_bar_role_picker_btn"),
                    shape = RoundedCornerShape(14.dp),
                    color = WildRiftBannerMid,
                    border = BorderStroke(1.2.dp, WildRiftGold.copy(alpha = 0.7f)),
                ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedContent(
                        targetState = primaryRole to secondaryRole,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.8f) + fadeIn(tween(180))) togetherWith
                                (scaleOut(targetScale = 0.85f) + fadeOut(tween(120)))
                        },
                        label = "wr_bar_roles_anim",
                    ) { (pRole, sRole) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = laneRoleIcon(pRole),
                                    contentDescription = stringResource(R.string.lobby_role_picker_cd),
                                    tint = HextechTeal,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = pRole.labelTr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = HextechTeal,
                                    softWrap = false,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(WildRiftGold.copy(alpha = 0.35f)),
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = laneRoleIcon(sRole),
                                    contentDescription = null,
                                    tint = WildRiftGold,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = sRole.labelTr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = WildRiftGold,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
            }

            // Sağ: Geniş, parlak turkuaz "LOBİ KUR" / "MAÇ ARA" veya aktif arama + iptal butonu
            val ctaTestTag = when {
                isSearchingMatch -> "lobby_cancel_search_btn"
                isLobbyActive -> "lobby_find_match_btn"
                else -> "lobby_create_button"
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .tactilePressScale(ctaInteraction, pressedScale = 0.96f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        enabled = !isCommandSyncing || isSearchingMatch,
                        interactionSource = ctaInteraction,
                        indication = ripple(color = InkPrimary.copy(alpha = 0.25f)),
                        onClick = {
                            when {
                                isSearchingMatch -> onCancelSearch()
                                isLobbyActive -> onStartSearch()
                                else -> onCreateLobby()
                            }
                        },
                    )
                    .testTag(ctaTestTag),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (isSearchingMatch) {
                        // Arama aktifken koyu turkuaz + kırmızımsı iptal kenar vurgulu tarama çubuğu
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    HextechTealContainer,
                                    WildRiftBannerTop,
                                    StatWinLow.copy(alpha = 0.26f),
                                ),
                            ),
                        )
                        val sweepX = w * shimmerProgress
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    HextechTeal.copy(alpha = 0.34f),
                                    Color.Transparent,
                                ),
                                startX = sweepX - w * 0.28f,
                                endX = sweepX + w * 0.28f,
                            ),
                        )
                    } else {
                        // Parlak turkuaz Wild Rift ana aksiyon gradyanı
                        val brightnessBoost = if (isCtaPressed) 0.22f else 0f
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    HextechTeal,
                                    HextechTealDim,
                                    HextechTeal,
                                ),
                            ),
                        )
                        if (brightnessBoost > 0f) {
                            drawRect(color = Color.White.copy(alpha = brightnessBoost))
                        }
                        val sweepX = w * shimmerProgress
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                                startX = sweepX - w * 0.24f,
                                endX = sweepX + w * 0.24f,
                            ),
                        )
                    }

                    // İnce üst parlaklık şeridi
                    drawLine(
                        color = Color.White.copy(alpha = if (isSearchingMatch) 0.18f else 0.38f),
                        start = Offset(12.dp.toPx(), 1.5.dp.toPx()),
                        end = Offset(w - 12.dp.toPx(), 1.5.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.4.dp,
                            color = if (isSearchingMatch) {
                                StatWinLow.copy(alpha = 0.85f)
                            } else {
                                WildRiftGold.copy(alpha = 0.85f)
                            },
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = Triple(isSearchingMatch, isLobbyActive, isCommandSyncing),
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f)) togetherWith
                                (fadeOut(tween(140)) + scaleOut(targetScale = 0.96f))
                        },
                        label = "wr_cta_content",
                    ) { (searching, active, syncing) ->
                        if (searching) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = HextechTeal,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.lobby_wr_searching_label),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp,
                                            ),
                                            color = HextechTeal,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = formattedSearchTime,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary,
                                            softWrap = false,
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = StatWinLow.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, StatWinLow),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cancel,
                                            contentDescription = null,
                                            tint = StatWinLow,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.lobby_wr_cancel_short),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = StatWinLow,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (syncing) {
                                    CircularProgressIndicator(
                                        color = InkOnAccent,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (active) Icons.Rounded.PlayArrow else Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = InkOnAccent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        if (active) R.string.lobby_wr_cta_find_match else R.string.lobby_wr_cta_create_lobby
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = InkOnAccent,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sancak veya alt bar koridor rozetlerine dokunulduğunda yumuşak geçişle açılan
 * İnteraktif Koridor Seçici Paneli.
 * 1. ve 2. koridor seçildikçe sancak ikonları anında güncellenir ve aynı koridor çakışması otomatik önlenir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WildRiftRolePickerSheet(
    primaryRole: ChampionRole,
    secondaryRole: ChampionRole,
    onSelectPrimary: (ChampionRole) -> Unit,
    onSelectSecondary: (ChampionRole) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WildRiftBannerBottom,
        contentColor = InkPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(HextechTeal.copy(alpha = 0.7f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                .testTag("role_preference_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.lobby_role_picker_sheet_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = WildRiftGold,
                    )
                    Text(
                        text = stringResource(R.string.lobby_wr_role_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }

                // Canlı önizleme rozeti
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WildRiftBannerMid,
                    border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = laneRoleIcon(primaryRole),
                            contentDescription = null,
                            tint = HextechTeal,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "/",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                        )
                        Icon(
                            imageVector = laneRoleIcon(secondaryRole),
                            contentDescription = null,
                            tint = WildRiftGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // 1. Koridor (Ana)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_primary_role_label),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = HextechTeal,
                )
                WildRiftRolePickerRow(
                    selectedRole = primaryRole,
                    otherRole = secondaryRole,
                    accent = HextechTeal,
                    container = HextechTealContainer,
                    testTagPrefix = "lobby_primary_role",
                    onRoleSelected = onSelectPrimary,
                )
            }

            // 2. Koridor (İkincil)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lobby_secondary_role_label),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = WildRiftGold,
                )
                WildRiftRolePickerRow(
                    selectedRole = secondaryRole,
                    otherRole = primaryRole,
                    accent = WildRiftGold,
                    container = HextechGoldContainer,
                    testTagPrefix = "lobby_secondary_role",
                    onRoleSelected = onSelectSecondary,
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("lobby_role_sheet_done_btn"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechTeal,
                    contentColor = InkOnAccent,
                ),
            ) {
                Text(
                    text = stringResource(R.string.lobby_wr_role_sheet_done),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        }
    }
}

@Composable
private fun WildRiftRolePickerRow(
    selectedRole: ChampionRole,
    otherRole: ChampionRole,
    accent: Color,
    container: Color,
    testTagPrefix: String,
    onRoleSelected: (ChampionRole) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LobbyUiState.selectableRoles.forEach { role ->
            val isSelected = role == selectedRole
            val isOtherSlotRole = role == otherRole
            val interactionSource = remember { MutableInteractionSource() }
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) container else CardSurfaceElevated.copy(alpha = 0.7f),
                animationSpec = tween(200),
                label = "role_bg_${role.name}",
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isSelected -> accent
                    isOtherSlotRole -> HairlineBorder.copy(alpha = 0.9f)
                    else -> HairlineBorder
                },
                animationSpec = tween(200),
                label = "role_border_${role.name}",
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .tactilePressScale(interactionSource, pressedScale = 0.92f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = accent.copy(alpha = 0.25f)),
                        onClick = { onRoleSelected(role) },
                    )
                    .testTag("${testTagPrefix}_${role.name.lowercase(Locale.US)}"),
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = laneRoleIcon(role),
                        contentDescription = role.labelTr,
                        tint = if (isSelected) accent else InkSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = role.labelTr,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) accent else InkPrimary,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
