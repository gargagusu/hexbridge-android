package com.gargagusu.hexbridge

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gargagusu.hexbridge.bridge.LcuBridgeViewModel
import com.gargagusu.hexbridge.ui.screens.AppTab
import com.gargagusu.hexbridge.ui.screens.MainAppScaffold
import com.gargagusu.hexbridge.ui.screens.SplashScreen
import com.gargagusu.hexbridge.ui.theme.LoLTierTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 12+ (API 31+) sistem Splash ekranını Compose LoL Splash'e yumuşakça devret
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                ObjectAnimator.ofFloat(splashScreenView, View.ALPHA, 1f, 0f).apply {
                    interpolator = DecelerateInterpolator()
                    duration = 180L
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            splashScreenView.remove()
                        }
                    })
                    start()
                }
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            LoLTierTheme {
                LoLCompanionRoot()
            }
        }
    }
}

/**
 * Uygulama kök yönlendiricisi:
 * - İlk açılışta [SplashScreen] oynatılır ve arka planda otomatik PC Köprü bağlantısı denenir.
 * - Splash tamamlandığında kompozisyondan tamamen çıkarılır (back stack'te yer almaz;
 *   geri tuşuna basıldığında bir daha Splash ekranına dönülmez).
 */
@Composable
private fun LoLCompanionRoot(
    bridgeViewModel: LcuBridgeViewModel = viewModel(),
) {
    val bridgeState by bridgeViewModel.uiState.collectAsStateWithLifecycle()
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var initialTab by rememberSaveable { mutableStateOf(AppTab.LOBBY) }

    AnimatedContent(
        targetState = splashCompleted,
        transitionSpec = {
            (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.98f, animationSpec = tween(260, easing = FastOutSlowInEasing))) togetherWith
                fadeOut(tween(200, easing = FastOutSlowInEasing))
        },
        label = "root_splash_handoff",
    ) { isReady ->
        if (!isReady) {
            SplashScreen(
                bridgeState = bridgeState,
                onStartAutoConnect = bridgeViewModel::attemptStartupAutoConnect,
                onSplashComplete = { destinationTab ->
                    initialTab = destinationTab
                    splashCompleted = true
                },
            )
        } else {
            MainAppScaffold(
                initialTab = initialTab,
                bridgeViewModel = bridgeViewModel,
            )
        }
    }
}
