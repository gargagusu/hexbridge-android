package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.model.MatchFoundOverlayState
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.InkOnAccent
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinLow
import kotlinx.coroutines.launch

/**
 * Global "Oyun Bulundu" (ReadyCheck) katmanı:
 * - Belirgin scale + fade giriş animasyonu ile açılır.
 * - Kalan süreyi gösteren akıcı dairesel ilerleme çubuğu (circular progress) içerir.
 * - "Kabul Et" butonunun etrafında yaşam döngüsüne duyarlı nabız (pulsing glow) halkası çalışır.
 */
@Composable
fun GlobalMatchFoundOverlay(
    overlayState: MatchFoundOverlayState,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetProgress = if (overlayState.totalSeconds > 0) {
        (overlayState.remainingSeconds.toFloat() / overlayState.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 920, easing = LinearEasing),
        label = "global_match_found_progress",
    )
    val isUrgent = overlayState.remainingSeconds <= 4
    val accentColor by animateColorAsState(
        targetValue = if (isUrgent) StatWinLow else HextechTeal,
        animationSpec = tween(durationMillis = 280),
        label = "global_match_found_accent",
    )
    val countdownTextColor by animateColorAsState(
        targetValue = if (isUrgent) StatWinLow else HextechGold,
        animationSpec = tween(durationMillis = 280),
        label = "global_match_found_countdown_color",
    )

    // Kart girişi için akıcı scale + fade (tek seferlik giriş animasyonu)
    val entranceScale = remember { Animatable(0.84f) }
    val entranceAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            entranceAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            )
        }
    }

    // Yaşam döngüsüne duyarlı nabız (arka planda veya katman kapandığında otomatik durur)
    val acceptPulse by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 1050,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.35f,
        label = "ready_check_accept_pulse",
    )

    val ringGlowPulse by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.3f,
        targetValue = 0.85f,
        durationMillis = if (isUrgent) 520 else 1100,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.4f,
        label = "ready_check_ring_glow",
    )

    val acceptInteraction = remember { MutableInteractionSource() }
    val declineInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}, // Alt ekrana dokunma geçişini engelle
            )
            .padding(horizontal = 20.dp)
            .testTag("global_match_found_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                    alpha = entranceAlpha.value
                }
                .testTag("global_match_found_card"),
            shape = MaterialTheme.shapes.extraLarge,
            color = CardSurface,
            border = BorderStroke(2.dp, HextechGold.copy(alpha = 0.78f + acceptPulse * 0.22f)),
            shadowElevation = 14.dp,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                HextechGoldContainer.copy(alpha = 0.74f),
                                CardSurface,
                            )
                        )
                    )
                    .padding(20.dp),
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
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                val bellScale = 0.96f + acceptPulse * 0.12f
                                scaleX = bellScale
                                scaleY = bellScale
                            },
                    )
                    Text(
                        text = stringResource(R.string.global_match_found_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }

                Text(
                    text = stringResource(
                        R.string.global_match_found_subtitle,
                        overlayState.gameModeLabelTr,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                // Akıcı Dairesel Geri Sayım İlerleme Çubuğu + Parıltılı Halka
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 8.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        val topLeft = Offset(pad, pad)
                        val strokeWidth = 9.dp.toPx()

                        // Arka iz halkası
                        drawArc(
                            color = HairlineBorder,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        // Dış yumuşak ışıma yayı
                        drawArc(
                            color = accentColor.copy(alpha = 0.24f * ringGlowPulse),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth + 7.dp.toPx(), cap = StrokeCap.Round),
                        )
                        // Ana ilerleme yayı
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.cs_countdown_seconds_format,
                            overlayState.remainingSeconds,
                        ),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = countdownTextColor,
                    )
                }

                // Yatay Geri Sayım Çubuğu + Atanan Koridor
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = accentColor,
                        trackColor = HairlineBorder,
                    )
                    if (overlayState.requiresRoleSelection) {
                        Text(
                            text = stringResource(
                                R.string.global_match_found_role_format,
                                overlayState.assignedRole.labelTr,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = HextechGold,
                        )
                    }
                }

                // Maçı Kabul Et (Nabız gibi atan pulsing glow halkası) & Reddet Butonları (min 48dp)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .drawBehind {
                                val corner = 16.dp.toPx()
                                val outerExpand = (2.dp + 5.dp * acceptPulse).toPx()
                                val innerExpand = (1.5.dp + 2.dp * acceptPulse).toPx()
                                // Genişleyen dış nabız halkası (pulsing glow ring)
                                drawRoundRect(
                                    color = HextechTeal.copy(alpha = (0.42f - acceptPulse * 0.28f).coerceAtLeast(0.06f)),
                                    topLeft = Offset(-outerExpand, -outerExpand),
                                    size = Size(size.width + outerExpand * 2f, size.height + outerExpand * 2f),
                                    cornerRadius = CornerRadius(corner + outerExpand * 0.5f),
                                    style = Stroke(width = (3.5.dp - 1.5.dp * acceptPulse).toPx()),
                                )
                                // İç altın-turkuaz parlak halka
                                drawRoundRect(
                                    color = HextechGold.copy(alpha = 0.25f + acceptPulse * 0.35f),
                                    topLeft = Offset(-innerExpand, -innerExpand),
                                    size = Size(size.width + innerExpand * 2f, size.height + innerExpand * 2f),
                                    cornerRadius = CornerRadius(corner + innerExpand * 0.4f),
                                    style = Stroke(width = 1.6.dp.toPx()),
                                )
                            },
                    ) {
                        Button(
                            onClick = onAccept,
                            interactionSource = acceptInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .tactilePressScale(acceptInteraction, pressedScale = 0.96f)
                                .testTag("global_accept_match_btn"),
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
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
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
                            .testTag("global_decline_match_btn"),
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
}
