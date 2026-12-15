package com.gargagusu.hexbridge.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.DurationBasedAnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gargagusu.hexbridge.bridge.BridgeConnectionState
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow

/**
 * Ekranın aktif olarak ön planda (RESUMED) olup olmadığını takip eder.
 * Uygulama arka plana geçtiğinde sonsuz animasyonları otomatik olarak durdurarak
 * pil ve CPU kullanımını sıfırlar.
 */
@Composable
fun rememberIsLifecycleResumed(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return isResumed
}

/**
 * Yaşam döngüsüne duyarlı sonsuz Float animasyonu:
 * [active] false olduğunda veya ekran arka plana alındığında `rememberInfiniteTransition`
 * kompozisyondan tamamen çıkarılır; hiçbir frame callback'i veya CPU döngüsü çalışmaz.
 */
@Composable
fun rememberLifecycleAwareInfiniteFloat(
    initialValue: Float,
    targetValue: Float,
    durationMillis: Int,
    easing: Easing = FastOutSlowInEasing,
    repeatMode: RepeatMode = RepeatMode.Reverse,
    active: Boolean = true,
    pausedValue: Float = initialValue,
    label: String = "lifecycle_infinite_float",
): State<Float> {
    val isResumed = rememberIsLifecycleResumed()
    return if (active && isResumed) {
        val transition = rememberInfiniteTransition(label = label)
        transition.animateFloat(
            initialValue = initialValue,
            targetValue = targetValue,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = easing),
                repeatMode = repeatMode,
            ),
            label = "${label}_val",
        )
    } else {
        rememberUpdatedState(pausedValue)
    }
}

/**
 * Bağlantı sekmesi ve durum rozetleri için LoL Hextech temalı canlı durum göstergesi:
 * - Bağlı (`LCU_ACTIVE` / `BRIDGE_CONNECTED`): Yumuşakça nefes alıp veren (breathing) parlak nokta.
 * - Bağlanıyor / Yeniden Bağlanıyor (`CONNECTING` / `RECONNECTING`): Dönen + nabız atan altın halka.
 * - Bağlı Değil (`DISCONNECTED`): Sabit kırmızı nokta (sonsuz animasyon çalıştırmaz).
 */
@Composable
fun BridgeStatusAnimatedDot(
    connectionState: BridgeConnectionState,
    modifier: Modifier = Modifier,
    dotSize: Dp = 12.dp,
) {
    val isConnected = connectionState == BridgeConnectionState.LCU_ACTIVE ||
        connectionState == BridgeConnectionState.BRIDGE_CONNECTED
    val isConnecting = connectionState == BridgeConnectionState.CONNECTING ||
        connectionState == BridgeConnectionState.RECONNECTING

    val targetColor = when (connectionState) {
        BridgeConnectionState.LCU_ACTIVE -> StatWinHigh
        BridgeConnectionState.BRIDGE_CONNECTED -> HextechTeal
        BridgeConnectionState.CONNECTING,
        BridgeConnectionState.RECONNECTING -> HextechGold
        BridgeConnectionState.DISCONNECTED -> StatWinLow
    }
    val dotColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 280),
        label = "bridge_dot_color",
    )

    val breathPhase by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 1500,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = isConnected,
        pausedValue = 0.45f,
        label = "bridge_connected_breath",
    )

    val connectingOrbit by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0f,
        targetValue = 360f,
        durationMillis = 1150,
        easing = LinearEasing,
        repeatMode = RepeatMode.Restart,
        active = isConnecting,
        pausedValue = 0f,
        label = "bridge_connecting_orbit",
    )

    val connectingPulse by rememberLifecycleAwareInfiniteFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        durationMillis = 760,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        active = isConnecting,
        pausedValue = 0.7f,
        label = "bridge_connecting_pulse",
    )

    val canvasSize = dotSize * 2.1f
    Box(
        modifier = modifier.size(canvasSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(canvasSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val coreRadius = dotSize.toPx() / 2f

            when {
                isConnected -> {
                    // Yumuşak nefes alan dış hale (breathing glow)
                    val haloRadius = coreRadius * (1.35f + breathPhase * 0.65f)
                    val haloAlpha = 0.36f - breathPhase * 0.24f
                    drawCircle(
                        color = dotColor.copy(alpha = haloAlpha.coerceIn(0.06f, 0.42f)),
                        radius = haloRadius,
                        center = center,
                    )
                    // İç parlaklık halkası
                    drawCircle(
                        color = dotColor.copy(alpha = 0.72f + breathPhase * 0.28f),
                        radius = coreRadius * (0.94f + breathPhase * 0.1f),
                        center = center,
                    )
                    // Merkez sıcak parıltı
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f + breathPhase * 0.25f),
                        radius = coreRadius * 0.38f,
                        center = center,
                    )
                }

                isConnecting -> {
                    // Dönen yumuşak yükleme yayı + nabız atan merkez nokta
                    val ringStroke = (dotSize.toPx() * 0.18f).coerceAtLeast(1.8.dp.toPx())
                    val ringRadius = coreRadius * 1.65f
                    drawArc(
                        color = dotColor.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = ringStroke),
                    )
                    drawArc(
                        color = dotColor.copy(alpha = 0.92f),
                        startAngle = connectingOrbit,
                        sweepAngle = 125f,
                        useCenter = false,
                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = ringStroke, cap = StrokeCap.Round),
                    )
                    drawCircle(
                        color = dotColor.copy(alpha = connectingPulse),
                        radius = coreRadius * (0.78f + connectingPulse * 0.22f),
                        center = center,
                    )
                }

                else -> {
                    // Bağlı değil: sabit düşük maliyetli kırmızı nokta
                    drawCircle(
                        color = dotColor.copy(alpha = 0.22f),
                        radius = coreRadius * 1.35f,
                        center = center,
                    )
                    drawCircle(
                        color = dotColor,
                        radius = coreRadius * 0.92f,
                        center = center,
                    )
                }
            }
        }
    }
}
