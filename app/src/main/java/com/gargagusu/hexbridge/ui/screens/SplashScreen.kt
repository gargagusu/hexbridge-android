package com.gargagusu.hexbridge.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.bridge.BridgeConnectionState
import com.gargagusu.hexbridge.bridge.BridgeUiState
import com.gargagusu.hexbridge.ui.components.BridgeStatusAnimatedDot
import com.gargagusu.hexbridge.ui.components.rememberLifecycleAwareInfiniteFloat
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.InkPrimary
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.WildRiftAtmosphereBottom
import com.gargagusu.hexbridge.ui.theme.WildRiftAtmosphereMid
import com.gargagusu.hexbridge.ui.theme.WildRiftAtmosphereTop
import com.gargagusu.hexbridge.ui.theme.WildRiftGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MIN_SPLASH_DURATION_MS = 1_200L
private const val STARTUP_CONNECT_TIMEOUT_MS = 2_000L

private enum class SplashStatusMode {
    CHECKING,
    CONNECTING,
    CONNECTED,
    LCU_READY,
    FIRST_SETUP,
    TIMEOUT,
}

/**
 * HexBridge Hextech temalı açılış (Splash) ekranı:
 * - Koyu obsidyen/lacivert arka plan üzerinde logo/amblem belirme ve hafif parlama animasyonu oynatır.
 * - Açılışla eşzamanlı kayıtlı PC köprü bilgilerini kontrol eder; varsa Foreground Service ve
 *   WebSocket bağlantısını arka planda başlatır.
 * - Minimum ~1.2 sn animasyon ve maksimum 2 sn bağlantı zaman aşımı ile asla takılı kalmaz;
 *   bağlantı başarılıysa Lobi'ye, ilk kurulumda veya köprü kapalıysa Bağlantı sekmesine yönlendirir.
 */
@Composable
fun SplashScreen(
    bridgeState: BridgeUiState,
    onStartAutoConnect: () -> Boolean,
    onSplashComplete: (destinationTab: AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestBridgeState by rememberUpdatedState(bridgeState)
    val latestOnComplete by rememberUpdatedState(onSplashComplete)

    var statusMode by remember { mutableStateOf(SplashStatusMode.CHECKING) }
    var didDispatchCompletion by remember { mutableStateOf(false) }

    val emblemScale = remember { Animatable(0.76f) }
    val emblemAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }

    val glowBreath by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        durationMillis = 1500,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = true,
        pausedValue = 0.45f,
        label = "splash_hextech_glow",
    )

    val outerArcRotation by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0f,
        targetValue = 360f,
        durationMillis = 6400,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        active = true,
        pausedValue = 0f,
        label = "splash_ring_rotation",
    )

    LaunchedEffect(Unit) {
        // 1) Logo/amblem ve başlık giriş animasyonlarını paralel başlat
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            emblemAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        }
        launch {
            delay(130L)
            launch {
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                )
            }
            launch {
                textOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                )
            }
        }

        // 2) Kayıtlı IP/Token kontrolü ve otomatik bağlantı akışı
        val startedAtMs = SystemClock.elapsedRealtime()
        val hasSavedCreds = onStartAutoConnect()

        if (!hasSavedCreds) {
            statusMode = SplashStatusMode.FIRST_SETUP
            delay(MIN_SPLASH_DURATION_MS)
            if (!didDispatchCompletion) {
                didDispatchCompletion = true
                latestOnComplete(AppTab.CONNECTION)
            }
            return@LaunchedEffect
        }

        statusMode = SplashStatusMode.CONNECTING
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - startedAtMs
            val current = latestBridgeState

            if (current.isWebSocketConnected) {
                statusMode = if (current.isLcuActive) {
                    SplashStatusMode.LCU_READY
                } else {
                    SplashStatusMode.CONNECTED
                }
                if (elapsed >= MIN_SPLASH_DURATION_MS) {
                    if (!didDispatchCompletion) {
                        didDispatchCompletion = true
                        latestOnComplete(AppTab.LOBBY)
                    }
                    break
                }
            } else if (current.connectionState == BridgeConnectionState.RECONNECTING &&
                elapsed >= MIN_SPLASH_DURATION_MS
            ) {
                // İlk deneme zaten reddedildi/ulaşılamadı — takılmadan Bağlantı sekmesine geç
                statusMode = SplashStatusMode.TIMEOUT
                delay(180L)
                if (!didDispatchCompletion) {
                    didDispatchCompletion = true
                    latestOnComplete(AppTab.CONNECTION)
                }
                break
            } else if (elapsed >= STARTUP_CONNECT_TIMEOUT_MS) {
                // 2 saniye doldu ve yanıt yok — kullanıcıyı kilitlemeden Bağlantı ekranına geçir
                statusMode = SplashStatusMode.TIMEOUT
                delay(160L)
                if (!didDispatchCompletion) {
                    didDispatchCompletion = true
                    latestOnComplete(AppTab.CONNECTION)
                }
                break
            }

            delay(50L)
        }
    }

    val statusText = when (statusMode) {
        SplashStatusMode.CHECKING -> stringResource(R.string.splash_status_checking)
        SplashStatusMode.CONNECTING -> stringResource(R.string.splash_status_connecting)
        SplashStatusMode.CONNECTED -> stringResource(R.string.splash_status_connected)
        SplashStatusMode.LCU_READY -> stringResource(R.string.splash_status_lcu_ready)
        SplashStatusMode.FIRST_SETUP -> stringResource(R.string.splash_status_first_setup)
        SplashStatusMode.TIMEOUT -> stringResource(R.string.splash_status_timeout)
    }

    val indicatorState = when (statusMode) {
        SplashStatusMode.LCU_READY -> BridgeConnectionState.LCU_ACTIVE
        SplashStatusMode.CONNECTED -> BridgeConnectionState.BRIDGE_CONNECTED
        SplashStatusMode.CHECKING,
        SplashStatusMode.CONNECTING -> BridgeConnectionState.CONNECTING
        SplashStatusMode.FIRST_SETUP,
        SplashStatusMode.TIMEOUT -> BridgeConnectionState.DISCONNECTED
    }

    val statusTextColor = when (statusMode) {
        SplashStatusMode.LCU_READY -> StatWinHigh
        SplashStatusMode.CONNECTED -> HextechTeal
        SplashStatusMode.CHECKING,
        SplashStatusMode.CONNECTING -> HextechGold
        SplashStatusMode.FIRST_SETUP,
        SplashStatusMode.TIMEOUT -> InkSecondary
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            WildRiftAtmosphereTop,
                            WildRiftAtmosphereMid,
                            WildRiftAtmosphereBottom,
                        ),
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechTeal.copy(alpha = 0.16f * glowBreath),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.width * 0.78f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            WildRiftGold.copy(alpha = 0.11f * glowBreath),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.36f),
                        radius = size.width * 0.48f,
                    ),
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("app_splash_screen"),
    ) {
        // Merkez Amblem & Başlık
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .graphicsLayer {
                        scaleX = emblemScale.value
                        scaleY = emblemScale.value
                        alpha = emblemAlpha.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension * 0.48f

                    // Hafif parlama halesi
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HextechTeal.copy(alpha = 0.28f * glowBreath),
                                WildRiftGold.copy(alpha = 0.14f * glowBreath),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 0.54f,
                        ),
                        radius = size.minDimension * 0.54f,
                        center = center,
                    )

                    // Dönen zarif Hextech altın-turkuaz yaylar
                    rotate(degrees = outerArcRotation, pivot = center) {
                        val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                        val arcSize = Size(outerRadius * 2f, outerRadius * 2f)
                        drawArc(
                            color = WildRiftGold.copy(alpha = 0.72f),
                            startAngle = -35f,
                            sweepAngle = 105f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = HextechTeal.copy(alpha = 0.68f),
                            startAngle = 145f,
                            sweepAngle = 105f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.hexbridge_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(36.dp))
                        .testTag("splash_brand_logo"),
                )
            }

            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = InkPrimary,
                    textAlign = TextAlign.Center,
                )

                // İnce Hextech altın ayırıcı şerit
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    WildRiftGold,
                                    HextechTeal,
                                    Color.Transparent,
                                )
                            )
                        ),
                )

                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 0.8.sp,
                    ),
                    color = HextechGold,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Alt Canlı Bağlantı Durumu Şeridi ve Geliştirici Bilgisi
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .graphicsLayer {
                    alpha = textAlpha.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("splash_status_pill"),
                shape = RoundedCornerShape(14.dp),
                color = CardSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, statusTextColor.copy(alpha = 0.48f)),
                tonalElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    BridgeStatusAnimatedDot(
                        connectionState = indicatorState,
                        dotSize = 8.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedContent(
                        targetState = statusText,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 }) togetherWith
                                (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 3 })
                        },
                        label = "splash_status_text_anim",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = statusTextColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.developer_credit),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.6.sp,
                ),
                color = InkSecondary.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("splash_developer_credit"),
            )
        }
    }
}
