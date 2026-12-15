package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.LobbySlot
import com.gargagusu.hexbridge.ui.theme.CardSurfaceElevated
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.InputSurface
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.WildRiftAtmosphereBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftAtmosphereMid
import com.gargagusu.hexbridge.ui.theme.WildRiftAtmosphereTop
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerMid
import com.gargagusu.hexbridge.ui.theme.WildRiftBannerTop
import com.gargagusu.hexbridge.ui.theme.WildRiftGold

/**
 * Dokunma basılma hissi (scale + parlaklık geçişi) için yeniden kullanılabilir Modifier.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tactile_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Wild Rift esintili derin mavi-turkuaz gradyan, yumuşak vinyet ve ince Hextech geometrik çizgiler.
 */
@Composable
fun WildRiftHextechBackground(
    isLobbyActive: Boolean,
    isSearchingMatch: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulseAlpha by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.12f,
        targetValue = 0.24f,
        durationMillis = 2800,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.16f,
        label = "wr_bg_pulse",
    )
    val accentGlow by animateColorAsState(
        targetValue = when {
            isSearchingMatch -> WildRiftGold
            isLobbyActive -> HextechTeal
            else -> HextechTeal.copy(alpha = 0.72f)
        },
        animationSpec = tween(420),
        label = "wr_bg_accent",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Derin mavi-turkuaz atmosferik taban
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    WildRiftAtmosphereTop,
                    WildRiftAtmosphereMid,
                    WildRiftAtmosphereBottom,
                ),
            ),
        )

        // Merkez sancak arkası radyal ışıma
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentGlow.copy(alpha = pulseAlpha),
                    Color.Transparent,
                ),
                center = Offset(w * 0.5f, h * 0.36f),
                radius = w * 0.85f,
            ),
        )

        // Üst altın hafif atmosfer parıltısı
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    WildRiftGold.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.5f, h * 0.05f),
                radius = w * 0.65f,
            ),
        )

        // İnce Hextech geometrik çizgiler ve elmas düğümler
        val hexLineColor = WildRiftGold.copy(alpha = 0.13f)
        val tealLineColor = HextechTeal.copy(alpha = 0.15f)
        val strokeThin = 1.dp.toPx()

        // Üst çapraz Hextech açılı hatlar
        drawLine(
            color = hexLineColor,
            start = Offset(0f, h * 0.16f),
            end = Offset(w * 0.28f, h * 0.25f),
            strokeWidth = strokeThin,
        )
        drawLine(
            color = hexLineColor,
            start = Offset(w, h * 0.16f),
            end = Offset(w * 0.72f, h * 0.25f),
            strokeWidth = strokeThin,
        )

        // Alt diyagonal Hextech çerçeve çizgileri
        drawLine(
            color = tealLineColor,
            start = Offset(0f, h * 0.76f),
            end = Offset(w * 0.24f, h * 0.68f),
            strokeWidth = strokeThin,
        )
        drawLine(
            color = tealLineColor,
            start = Offset(w, h * 0.76f),
            end = Offset(w * 0.76f, h * 0.68f),
            strokeWidth = strokeThin,
        )

        // Merkez arkası geniş Hextech elmas halkası
        val cx = w * 0.5f
        val cy = h * 0.42f
        val rx = w * 0.44f
        val ry = w * 0.44f
        val diamondPath = Path().apply {
            moveTo(cx, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx, cy + ry)
            lineTo(cx - rx, cy)
            close()
        }
        drawPath(
            path = diamondPath,
            color = hexLineColor.copy(alpha = 0.10f),
            style = Stroke(width = strokeThin),
        )

        val innerCircleRadius = w * 0.32f
        drawCircle(
            color = tealLineColor.copy(alpha = 0.11f),
            radius = innerCircleRadius,
            center = Offset(cx, cy),
            style = Stroke(width = strokeThin),
        )

        // Kenar vinyet (derinlik ve odak)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    ObsidianBg.copy(alpha = 0.58f),
                ),
                center = Offset(w * 0.5f, h * 0.44f),
                radius = maxOf(w, h) * 0.75f,
            ),
        )
    }
}

/**
 * Ekran ortasında yukarıdan uzanan, alt ucu sivri/kesik koyu lacivert ve
 * altın (`#C8AA6E`) / turkuaz (`#0AC8B9`) çerçeveli Wild Rift tarzı oyuncu sancağı.
 */
@Composable
fun WildRiftCenterBanner(
    localPlayer: LobbySlot?,
    isLobbyActive: Boolean,
    isSearchingMatch: Boolean,
    primaryRole: ChampionRole,
    secondaryRole: ChampionRole,
    requiresRoleSelection: Boolean,
    modeLabelTr: String,
    onOpenRolePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bannerInteraction = remember { MutableInteractionSource() }
    val ringRotation by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0f,
        targetValue = 360f,
        durationMillis = if (isSearchingMatch) 4200 else 14000,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        active = true,
        pausedValue = 0f,
        label = "wr_avatar_ring_rot",
    )
    val frameAccent by animateColorAsState(
        targetValue = when {
            isSearchingMatch -> HextechTeal
            isLobbyActive -> WildRiftGold
            else -> WildRiftGold.copy(alpha = 0.85f)
        },
        animationSpec = tween(320),
        label = "wr_banner_frame_color",
    )
    val innerGlowAccent by animateColorAsState(
        targetValue = if (isSearchingMatch) HextechTeal else WildRiftGold,
        animationSpec = tween(320),
        label = "wr_banner_inner_accent",
    )

    val displayName = localPlayer?.summonerName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.lobby_wr_default_summoner)
    val displaySubtext = when {
        localPlayer != null && !localPlayer.tagLine.isNullOrBlank() -> localPlayer.tagLine
        isLobbyActive && localPlayer?.isHost == true -> stringResource(R.string.lobby_host_badge)
        isLobbyActive -> stringResource(R.string.lobby_ready_badge)
        else -> stringResource(R.string.lobby_wr_banner_ready_subtitle)
    }

    Box(
        modifier = modifier
            .then(
                if (requiresRoleSelection) {
                    Modifier
                        .tactilePressScale(bannerInteraction, pressedScale = 0.97f)
                        .clickable(
                            interactionSource = bannerInteraction,
                            indication = ripple(color = HextechTeal.copy(alpha = 0.25f)),
                            onClick = onOpenRolePicker,
                        )
                } else {
                    Modifier
                }
            )
            .testTag("lobby_center_banner"),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Sivri/kesik alt uçlu dikey sancak gövdesi & çift Hextech çerçeve
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val tipHeight = 36.dp.toPx().coerceAtMost(h * 0.16f)
            val cornerBevel = 10.dp.toPx()

            fun buildBannerPath(inset: Float): Path {
                val left = inset
                val right = w - inset
                val top = inset
                val shoulderY = h - tipHeight - inset * 0.55f
                val bottomY = h - inset * 1.15f
                return Path().apply {
                    moveTo(left + cornerBevel, top)
                    lineTo(right - cornerBevel, top)
                    lineTo(right, top + cornerBevel)
                    lineTo(right, shoulderY)
                    lineTo(w * 0.5f, bottomY)
                    lineTo(left, shoulderY)
                    lineTo(left, top + cornerBevel)
                    close()
                }
            }

            val outerPath = buildBannerPath(0f)
            val innerPath = buildBannerPath(6.dp.toPx())

            // Sancak gövdesi koyu lacivert dikey gradyan
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        WildRiftBannerTop,
                        WildRiftBannerMid,
                        WildRiftBannerBottom,
                    ),
                ),
            )

            // Üst iç turkuaz/altın aura
            drawPath(
                path = outerPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        HextechTeal.copy(alpha = if (isLobbyActive || isSearchingMatch) 0.22f else 0.13f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.24f),
                    radius = w * 0.9f,
                ),
            )

            // Üst altın yatay süsleme çubuğu
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, WildRiftGold, Color.Transparent),
                ),
                start = Offset(w * 0.14f, 11.dp.toPx()),
                end = Offset(w * 0.86f, 11.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Dış altın/turkuaz sancak çerçevesi
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        frameAccent,
                        WildRiftGold.copy(alpha = 0.85f),
                        HextechTeal.copy(alpha = 0.85f),
                    ),
                ),
                style = Stroke(width = 2.dp.toPx()),
            )

            // İç ince Hextech çizgisi
            drawPath(
                path = innerPath,
                color = innerGlowAccent.copy(alpha = 0.35f),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Alt sivri uçta parlayan elmas nişanı
            val gemCy = h - tipHeight * 0.56f
            val gemSize = 5.5.dp.toPx()
            val gemPath = Path().apply {
                moveTo(w * 0.5f, gemCy - gemSize)
                lineTo(w * 0.5f + gemSize, gemCy)
                lineTo(w * 0.5f, gemCy + gemSize)
                lineTo(w * 0.5f - gemSize, gemCy)
                close()
            }
            drawPath(path = gemPath, color = HextechTeal)
        }

        // Sancak içi içerik
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Lider / Durum üst rozeti
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    isSearchingMatch -> HextechTealContainer
                    localPlayer?.isHost == true -> HextechGoldContainer
                    isLobbyActive -> HextechTealContainer.copy(alpha = 0.7f)
                    else -> InputSurface.copy(alpha = 0.9f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isSearchingMatch -> HextechTeal
                        localPlayer?.isHost == true -> WildRiftGold
                        isLobbyActive -> HextechTeal.copy(alpha = 0.8f)
                        else -> WildRiftGold.copy(alpha = 0.45f)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (localPlayer?.isHost == true || !isLobbyActive) {
                            Icons.Rounded.WorkspacePremium
                        } else {
                            Icons.Rounded.CheckCircle
                        },
                        contentDescription = null,
                        tint = if (isSearchingMatch) HextechTeal else WildRiftGold,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = when {
                            isSearchingMatch -> stringResource(R.string.lobby_wr_banner_searching_tag)
                            localPlayer?.isHost == true -> stringResource(R.string.lobby_host_badge)
                            isLobbyActive -> stringResource(R.string.lobby_ready_badge)
                            else -> stringResource(R.string.lobby_wr_banner_solo_tag)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = if (isSearchingMatch) HextechTeal else WildRiftGold,
                        softWrap = false,
                    )
                }
            }

            // Dönen Hextech halkalı Profil İkonu
            Box(
                modifier = Modifier.size(82.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = ringRotation },
                ) {
                    val strokeW = 2.dp.toPx()
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                WildRiftGold,
                                HextechTeal,
                                Color.Transparent,
                                WildRiftGold,
                            ),
                        ),
                        style = Stroke(width = strokeW),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CardSurfaceElevated,
                                    WildRiftBannerBottom,
                                ),
                            ),
                        )
                        .border(1.5.dp, WildRiftGold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (localPlayer?.isHost == true) {
                            Icons.Rounded.WorkspacePremium
                        } else {
                            Icons.Rounded.Person
                        },
                        contentDescription = stringResource(R.string.lobby_wr_profile_cd),
                        tint = if (isSearchingMatch) HextechTeal else WildRiftGold,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            // Sihirdar Adı & Alt Etiket
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.3.sp,
                    ),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = displaySubtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLobbyActive) HextechTeal else InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            // İnce altın ayraç çizgi
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                WildRiftGold.copy(alpha = 0.65f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            // Koridor seçimi gerektiren modlarda 1./2. koridor rozetleri; koridorsuz modlarda sade mod rozeti
            AnimatedContent(
                targetState = requiresRoleSelection,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.95f))
                },
                label = "banner_role_mode_switch",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lobby_banner_role_area"),
            ) { showRoles ->
                if (showRoles) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BannerAnimatedRoleBadge(
                                rankLabel = "1.",
                                role = primaryRole,
                                accentColor = HextechTeal,
                                containerColor = HextechTealContainer,
                                testTag = "lobby_banner_primary_role",
                                modifier = Modifier.weight(1f),
                            )
                            BannerAnimatedRoleBadge(
                                rankLabel = "2.",
                                role = secondaryRole,
                                accentColor = WildRiftGold,
                                containerColor = HextechGoldContainer,
                                testTag = "lobby_banner_secondary_role",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = HextechTeal.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.lobby_wr_tap_roles_hint),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = HextechTeal.copy(alpha = 0.9f),
                                softWrap = false,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InputSurface.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, WildRiftGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lobby_banner_no_role_badge"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.lobby_wr_no_role_badge_title),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = WildRiftGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.lobby_wr_no_role_badge_subtitle, modeLabelTr),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = InkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerAnimatedRoleBadge(
    rankLabel: String,
    role: ChampionRole,
    accentColor: Color,
    containerColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 58.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = containerColor.copy(alpha = 0.82f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.85f)),
    ) {
        AnimatedContent(
            targetState = role,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) + fadeIn(tween(180))) togetherWith (scaleOut(
                    targetScale = 0.78f,
                    animationSpec = tween(140),
                ) + fadeOut(tween(140)))
            },
            label = "banner_role_swap_$rankLabel",
        ) { targetRole ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = rankLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = accentColor.copy(alpha = 0.9f),
                    )
                    Icon(
                        imageVector = laneRoleIcon(targetRole),
                        contentDescription = stringResource(R.string.lobby_slot_lane_cd, rankLabel, targetRole.labelTr),
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = targetRole.labelTr,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = InkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Merkez sancağın sağ/sol kanatlarındaki 2'şerli yan slot kolonu:
 * Boşsa interaktif "+" slotları, takım arkadaşı varsa mini sancak kartları gösterir.
 */
@Composable
fun WildRiftSideWingColumn(
    topSlot: LobbySlot?,
    bottomSlot: LobbySlot?,
    topSlotIndex: Int,
    bottomSlotIndex: Int,
    onEmptySlotClick: (Int) -> Unit,
    onTeammateClick: (LobbySlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        WildRiftWingSlotItem(
            slot = topSlot,
            slotDisplayNumber = topSlotIndex,
            onEmptyClick = { onEmptySlotClick(topSlotIndex) },
            onTeammateClick = onTeammateClick,
        )
        WildRiftWingSlotItem(
            slot = bottomSlot,
            slotDisplayNumber = bottomSlotIndex,
            onEmptyClick = { onEmptySlotClick(bottomSlotIndex) },
            onTeammateClick = onTeammateClick,
        )
    }
}

@Composable
private fun WildRiftWingSlotItem(
    slot: LobbySlot?,
    slotDisplayNumber: Int,
    onEmptyClick: () -> Unit,
    onTeammateClick: (LobbySlot) -> Unit,
) {
    if (slot == null || slot.isEmpty) {
        WildRiftPlusSlot(
            slotDisplayNumber = slotDisplayNumber,
            onClick = onEmptyClick,
        )
    } else {
        WildRiftTeammateMiniBanner(
            slot = slot,
            onClick = { onTeammateClick(slot) },
        )
    }
}

@Composable
private fun WildRiftPlusSlot(
    slotDisplayNumber: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glowAlpha by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.28f,
        targetValue = 0.65f,
        durationMillis = 2200 + slotDisplayNumber * 250,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.42f,
        label = "wr_plus_glow_$slotDisplayNumber",
    )

    Column(
        modifier = Modifier
            .width(74.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.92f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HextechTeal.copy(alpha = 0.3f)),
                onClick = onClick,
            )
            .padding(vertical = 6.dp)
            .testTag("lobby_plus_slot_$slotDisplayNumber"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val chamfer = 12.dp.toPx()
                    val octPath = Path().apply {
                        moveTo(chamfer, 0f)
                        lineTo(w - chamfer, 0f)
                        lineTo(w, chamfer)
                        lineTo(w, h - chamfer)
                        lineTo(w - chamfer, h)
                        lineTo(chamfer, h)
                        lineTo(0f, h - chamfer)
                        lineTo(0f, chamfer)
                        close()
                    }
                    drawPath(
                        path = octPath,
                        color = WildRiftBannerMid.copy(alpha = 0.72f),
                    )
                    drawPath(
                        path = octPath,
                        color = WildRiftGold.copy(alpha = glowAlpha),
                        style = Stroke(width = 1.25.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.lobby_wr_plus_slot_cd, slotDisplayNumber),
                tint = WildRiftGold,
                modifier = Modifier.size(24.dp),
            )
        }

        Text(
            text = stringResource(R.string.lobby_wr_invite_slot_label),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = InkSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WildRiftTeammateMiniBanner(
    slot: LobbySlot,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val borderTint = if (slot.isHost) WildRiftGold else HextechTeal
    val readyDotColor = if (slot.isReady) StatWinHigh else HextechGold

    Box(
        modifier = Modifier
            .width(78.dp)
            .heightIn(min = 112.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.94f)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HextechTeal.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .testTag("lobby_side_teammate_${slot.slotIndex}"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val tip = 14.dp.toPx()
            val path = Path().apply {
                moveTo(6.dp.toPx(), 0f)
                lineTo(w - 6.dp.toPx(), 0f)
                lineTo(w, 6.dp.toPx())
                lineTo(w, h - tip)
                lineTo(w * 0.5f, h)
                lineTo(0f, h - tip)
                lineTo(0f, 6.dp.toPx())
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(WildRiftBannerTop, WildRiftBannerBottom),
                ),
            )
            drawPath(
                path = path,
                color = borderTint.copy(alpha = 0.85f),
                style = Stroke(width = 1.25.dp.toPx()),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (slot.isHost) HextechGoldContainer else InputSurface)
                        .border(1.25.dp, borderTint, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (slot.isHost) Icons.Rounded.WorkspacePremium else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = borderTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(readyDotColor)
                        .border(1.dp, WildRiftBannerBottom, CircleShape),
                )
            }

            Text(
                text = slot.summonerName.orEmpty(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slot.primaryRole?.let { primary ->
                    Icon(
                        imageVector = laneRoleIcon(primary),
                        contentDescription = stringResource(R.string.lobby_slot_lane_cd, "1.", primary.labelTr),
                        tint = HextechTeal,
                        modifier = Modifier.size(13.dp),
                    )
                }
                slot.secondaryRole?.let { secondary ->
                    Icon(
                        imageVector = laneRoleIcon(secondary),
                        contentDescription = stringResource(R.string.lobby_slot_lane_cd, "2.", secondary.labelTr),
                        tint = WildRiftGold,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}
