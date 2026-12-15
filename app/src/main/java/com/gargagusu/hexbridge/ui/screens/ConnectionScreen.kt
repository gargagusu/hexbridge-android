package com.gargagusu.hexbridge.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gargagusu.hexbridge.BuildConfig
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.ai.AiProvider
import com.gargagusu.hexbridge.bridge.BridgeConnectionState
import com.gargagusu.hexbridge.bridge.BridgeUiState
import com.gargagusu.hexbridge.ui.components.AiApiSettingsPanel
import com.gargagusu.hexbridge.ui.components.BridgeConnectionPanel
import com.gargagusu.hexbridge.ui.components.BridgeStatusAnimatedDot
import com.gargagusu.hexbridge.ui.components.SystemPermissionsPanel
import com.gargagusu.hexbridge.ui.components.tactilePressScale
import com.gargagusu.hexbridge.viewmodel.AiSettingsUiState
import com.gargagusu.hexbridge.ui.theme.CardSurface
import com.gargagusu.hexbridge.ui.theme.HairlineBorder
import com.gargagusu.hexbridge.ui.theme.HextechGold
import com.gargagusu.hexbridge.ui.theme.HextechGoldContainer
import com.gargagusu.hexbridge.ui.theme.HextechTeal
import com.gargagusu.hexbridge.ui.theme.HextechTealContainer
import com.gargagusu.hexbridge.ui.theme.InkSecondary
import com.gargagusu.hexbridge.ui.theme.ObsidianBg
import com.gargagusu.hexbridge.ui.theme.StatWinHigh
import com.gargagusu.hexbridge.ui.theme.StatWinLow

/**
 * Ayrı "Bağlantı" Sekmesi Ekranı:
 * - Canlı PC Köprü (LCU Bridge) bağlantı durumu ve gecikme özeti
 * - Kamera ile QR kod okutma ve manuel IP/Port + Token bağlantısı
 * - Sistem & İzinler kontrol merkezi (Kamera, Bildirim, Wake Lock, Pil, Arka Plan Verisi, Ön Plan Servisi)
 */
@Composable
fun ConnectionScreen(
    bridgeState: BridgeUiState,
    aiSettingsState: AiSettingsUiState,
    onUpdateManualInputs: (url: String, token: String) -> Unit,
    onQrScanned: (String) -> Boolean,
    onConnect: (url: String, token: String) -> Unit,
    onDisconnect: () -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onSelectAiProvider: (AiProvider) -> Unit,
    onUpdateAiModel: (String) -> Unit,
    onUpdateAiApiKey: (String) -> Unit,
    onSaveAiSettings: () -> Unit,
    onTestAiConnection: () -> Unit,
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetBridgeAccent = when (bridgeState.connectionState) {
        BridgeConnectionState.LCU_ACTIVE -> StatWinHigh
        BridgeConnectionState.BRIDGE_CONNECTED -> HextechTeal
        BridgeConnectionState.CONNECTING,
        BridgeConnectionState.RECONNECTING -> HextechGold
        BridgeConnectionState.DISCONNECTED -> StatWinLow
    }
    val bridgeAccent by animateColorAsState(
        targetValue = targetBridgeAccent,
        animationSpec = tween(durationMillis = 280),
        label = "conn_header_accent",
    )
    val exitInteraction = remember { MutableInteractionSource() }

    val bridgeStatusSubtitle = when (bridgeState.connectionState) {
        BridgeConnectionState.DISCONNECTED -> stringResource(R.string.bridge_status_subtitle_disconnected)
        BridgeConnectionState.CONNECTING -> stringResource(R.string.bridge_status_subtitle_connecting)
        BridgeConnectionState.BRIDGE_CONNECTED -> stringResource(
            R.string.bridge_status_subtitle_connected,
            bridgeState.bridgeUrl,
        )
        BridgeConnectionState.LCU_ACTIVE -> stringResource(
            R.string.bridge_status_subtitle_lcu,
            bridgeState.bridgeUrl,
        )
        BridgeConnectionState.RECONNECTING -> stringResource(
            R.string.bridge_status_subtitle_reconnecting,
            bridgeState.reconnectAttempt.coerceAtLeast(1),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechTeal.copy(alpha = 0.14f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.06f),
                        radius = size.width * 0.85f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            HextechGold.copy(alpha = 0.09f),
                            ObsidianBg.copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.22f),
                        radius = size.width * 0.7f,
                    )
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .testTag("connection_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "connection_header") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connection_header_card"),
                    shape = MaterialTheme.shapes.large,
                    color = CardSurface,
                    border = BorderStroke(1.dp, bridgeAccent.copy(alpha = 0.55f)),
                    tonalElevation = 3.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bridgeAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, bridgeAccent.copy(alpha = 0.7f)),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (bridgeState.isWebSocketConnected) {
                                                Icons.Rounded.Link
                                            } else {
                                                Icons.Rounded.LinkOff
                                            },
                                            contentDescription = null,
                                            tint = bridgeAccent,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.connection_screen_title),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.connection_screen_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onExitApp,
                                interactionSource = exitInteraction,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tactilePressScale(exitInteraction, pressedScale = 0.95f)
                                    .testTag("app_exit_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = StatWinLow.copy(alpha = 0.14f),
                                    contentColor = StatWinLow,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = stringResource(R.string.app_exit_button_cd),
                                    tint = StatWinLow,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.app_exit_button),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = StatWinLow,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BridgeStatusAnimatedDot(
                                connectionState = bridgeState.connectionState,
                                dotSize = 9.dp,
                                modifier = Modifier.testTag("connection_header_status_dot"),
                            )
                            Text(
                                text = bridgeStatusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "connection_ai_api_settings") {
                AiApiSettingsPanel(
                    uiState = aiSettingsState,
                    onProviderSelected = onSelectAiProvider,
                    onModelNameChanged = onUpdateAiModel,
                    onApiKeyChanged = onUpdateAiApiKey,
                    onSave = onSaveAiSettings,
                    onTestConnection = onTestAiConnection,
                )
            }

            item(key = "connection_qr_and_manual") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = CardSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    BridgeConnectionPanel(
                        bridgeState = bridgeState,
                        onUpdateManualInputs = onUpdateManualInputs,
                        onQrScanned = onQrScanned,
                        onConnect = onConnect,
                        onDisconnect = onDisconnect,
                        initialScannerEnabled = false,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            item(key = "connection_system_permissions") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connection_system_permissions_card"),
                    shape = MaterialTheme.shapes.large,
                    color = CardSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HextechGoldContainer,
                                border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.7f)),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = HextechGold,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.sys_perm_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.sys_perm_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        SystemPermissionsPanel(
                            bridgeState = bridgeState,
                            onToggleKeepScreenOn = onToggleKeepScreenOn,
                            onToggleForegroundService = onToggleForegroundService,
                        )
                    }
                }
            }

            item(key = "connection_about_and_legal") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connection_about_card"),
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HextechTealContainer,
                                border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.65f)),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = HextechTeal,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.about_section_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.about_app_version_format,
                                        BuildConfig.VERSION_NAME,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.developer_credit),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = HextechGold,
                            modifier = Modifier.testTag("about_developer_credit"),
                        )

                        HorizontalDivider(color = HairlineBorder)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.legal_disclaimer_title),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = InkSecondary,
                            )
                            Text(
                                text = stringResource(R.string.legal_disclaimer_text),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = InkSecondary,
                                modifier = Modifier.testTag("legal_disclaimer_text"),
                            )
                        }
                    }
                }
            }
        }
    }
}
