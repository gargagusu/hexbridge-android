package com.gargagusu.hexbridge.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gargagusu.hexbridge.R
import com.gargagusu.hexbridge.bridge.BridgeConnectionState
import com.gargagusu.hexbridge.bridge.BridgeUiState
import com.gargagusu.hexbridge.bridge.DeviceOemBrand
import com.gargagusu.hexbridge.bridge.detectDeviceOemBrand
import com.gargagusu.hexbridge.bridge.openOemBatteryOptimizationSettings
import com.gargagusu.hexbridge.bridge.openXiaomiAutoStartSettings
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
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val QR_SCANNER_TAG = "BridgeQrModal"

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgeQrModal(
    bridgeState: BridgeUiState,
    onUpdateManualInputs: (url: String, token: String) -> Unit,
    onQrScanned: (String) -> Boolean,
    onConnect: (url: String, token: String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("bridge_qr_modal"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Başlık + kapat
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HextechTealContainer,
                        border = BorderStroke(1.dp, HextechTeal.copy(alpha = 0.7f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = HextechTeal,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.bridge_modal_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.bridge_modal_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("bridge_modal_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.bridge_modal_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            BridgeConnectionPanel(
                bridgeState = bridgeState,
                onUpdateManualInputs = onUpdateManualInputs,
                onQrScanned = onQrScanned,
                onConnect = onConnect,
                onDisconnect = onDisconnect,
                initialScannerEnabled = true,
            )
        }
    }
}

@Composable
fun BridgeConnectionPanel(
    bridgeState: BridgeUiState,
    onUpdateManualInputs: (url: String, token: String) -> Unit,
    onQrScanned: (String) -> Boolean,
    onConnect: (url: String, token: String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
    initialScannerEnabled: Boolean = false,
) {
    val context = LocalContext.current

    val hasCameraFeature = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    var hasCameraPermission by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraPermissionDeniedOnce by remember { mutableStateOf(false) }
    var isScannerEnabled by remember { mutableStateOf(initialScannerEnabled) }
    var cameraErrorTr by remember { mutableStateOf<String?>(null) }
    var showTokenPlain by remember { mutableStateOf(false) }
    var askedNotifOnce by remember { mutableStateOf(false) }

    var isBatteryUnrestricted by remember(context) {
        mutableStateOf(isIgnoringBatteryOptimizationsCompat(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isBatteryUnrestricted = isIgnoringBatteryOptimizationsCompat(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Bildirim izni sonucu — servis yine de arka planda çalışmaya devam eder */ }

    val requestNotificationPermissionIfNeeded: () -> Unit = {
        if (!askedNotifOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotifOnce = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            cameraPermissionDeniedOnce = true
        } else {
            cameraErrorTr = null
            isScannerEnabled = true
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Canlı Bağlantı Durumu Rozeti + Ping Gecikmesi
        BridgeStatusSummaryStrip(bridgeState = bridgeState)

        // Pil optimizasyonu hâlâ kısıtlıysa arka plan kopmalarını önlemek için 1-dokunuş yönlendirme
        if (!isBatteryUnrestricted) {
            val oemBrand = remember { detectDeviceOemBrand() }
            val oemTip = when (oemBrand) {
                DeviceOemBrand.XIAOMI -> stringResource(R.string.sys_perm_tip_xiaomi)
                DeviceOemBrand.SAMSUNG -> stringResource(R.string.sys_perm_tip_samsung)
                DeviceOemBrand.OTHER -> null
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HextechGoldContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bridge_battery_warning_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = HextechGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.bridge_bg_battery_warning_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = stringResource(R.string.bridge_bg_battery_warning_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!oemTip.isNullOrBlank()) {
                        Text(
                            text = oemTip,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = HextechGold,
                            modifier = Modifier.testTag("bridge_battery_oem_tip"),
                        )
                    }
                    if (oemBrand == DeviceOemBrand.XIAOMI) {
                        OutlinedButton(
                            onClick = { openXiaomiAutoStartSettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("bridge_xiaomi_autostart_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.85f)),
                        ) {
                            Text(
                                text = stringResource(R.string.sys_perm_btn_xiaomi_autostart),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = HextechGold,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            openOemBatteryOptimizationSettings(
                                context = context,
                                preferMiuiBatterySaver = oemBrand == DeviceOemBrand.XIAOMI,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("bridge_open_battery_settings_btn"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.85f)),
                    ) {
                        Text(
                            text = stringResource(R.string.bridge_bg_battery_warning_btn),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = HextechGold,
                        )
                    }
                }
            }
        }

            // 1. Bölüm: Kamera ile QR Kod Tarama
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurfaceElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.bridge_qr_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (hasCameraFeature && hasCameraPermission && cameraErrorTr == null) {
                            OutlinedButton(
                                onClick = { isScannerEnabled = !isScannerEnabled },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("bridge_toggle_camera_btn"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                            ) {
                                Text(
                                    text = if (isScannerEnabled) {
                                        stringResource(R.string.bridge_qr_pause_camera)
                                    } else {
                                        stringResource(R.string.bridge_qr_resume_camera)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    when {
                        !hasCameraFeature -> {
                            CameraFallbackNotice(
                                icon = Icons.Rounded.VideocamOff,
                                title = stringResource(R.string.bridge_qr_no_camera_title),
                                body = stringResource(R.string.bridge_qr_no_camera_body),
                            )
                        }

                        !hasCameraPermission -> {
                            CameraFallbackNotice(
                                icon = Icons.Rounded.CameraAlt,
                                title = if (cameraPermissionDeniedOnce) {
                                    stringResource(R.string.bridge_qr_perm_denied_title)
                                } else {
                                    stringResource(R.string.bridge_qr_perm_needed_title)
                                },
                                body = if (cameraPermissionDeniedOnce) {
                                    stringResource(R.string.bridge_qr_perm_denied_body)
                                } else {
                                    stringResource(R.string.bridge_qr_perm_needed_body)
                                },
                                actionLabel = stringResource(R.string.bridge_qr_request_perm_btn),
                                actionTestTag = "bridge_request_camera_perm_btn",
                                onAction = {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                            )
                        }

                        cameraErrorTr != null -> {
                            CameraFallbackNotice(
                                icon = Icons.Rounded.WarningAmber,
                                title = stringResource(R.string.bridge_qr_camera_err_title),
                                body = cameraErrorTr.orEmpty(),
                                actionLabel = stringResource(R.string.cs_retry_button),
                                actionTestTag = "bridge_retry_camera_btn",
                                onAction = {
                                    cameraErrorTr = null
                                    isScannerEnabled = true
                                },
                            )
                        }

                        isScannerEnabled -> {
                            QrCameraPreviewBox(
                                onQrDetected = { rawQr ->
                                    requestNotificationPermissionIfNeeded()
                                    val valid = onQrScanned(rawQr)
                                    if (valid) {
                                        isScannerEnabled = false
                                    }
                                },
                                onCameraError = { msg -> cameraErrorTr = msg },
                            )
                            Text(
                                text = stringResource(R.string.bridge_qr_scan_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        else -> {
                            CameraFallbackNotice(
                                icon = Icons.Rounded.QrCodeScanner,
                                title = stringResource(R.string.bridge_qr_paused_title),
                                body = stringResource(R.string.bridge_qr_paused_body),
                                actionLabel = stringResource(R.string.bridge_qr_resume_camera),
                                actionTestTag = "bridge_resume_camera_btn",
                                onAction = { isScannerEnabled = true },
                            )
                        }
                    }
                }
            }

            // 2. Bölüm: Manuel PC Köprü Bağlantısı (IP/Port + Oturum Tokeni)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurfaceElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.bridge_manual_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    OutlinedTextField(
                        value = bridgeState.bridgeUrl,
                        onValueChange = { newUrl ->
                            onUpdateManualInputs(newUrl, bridgeState.sessionToken)
                        },
                        label = { Text(stringResource(R.string.bridge_manual_url_label)) },
                        placeholder = { Text(BridgeUiState.DEFAULT_BRIDGE_URL) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HextechTeal,
                            unfocusedBorderColor = HairlineBorder,
                            focusedLabelColor = HextechTeal,
                            unfocusedContainerColor = InputSurface,
                            focusedContainerColor = InputSurface,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_manual_url_input"),
                    )

                    OutlinedTextField(
                        value = bridgeState.sessionToken,
                        onValueChange = { newToken ->
                            onUpdateManualInputs(bridgeState.bridgeUrl, newToken)
                        },
                        label = { Text(stringResource(R.string.bridge_manual_token_label)) },
                        placeholder = { Text(stringResource(R.string.bridge_manual_token_placeholder)) },
                        singleLine = true,
                        visualTransformation = if (showTokenPlain) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showTokenPlain = !showTokenPlain },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (showTokenPlain) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = stringResource(R.string.bridge_toggle_token_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HextechGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedLabelColor = HextechGold,
                            unfocusedContainerColor = InputSurface,
                            focusedContainerColor = InputSurface,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_manual_token_input"),
                    )

                    if (!bridgeState.lastErrorTr.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatWinLow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatWinLow.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    text = bridgeState.lastErrorTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    val connectInteraction = remember { MutableInteractionSource() }
                    val disconnectInteraction = remember { MutableInteractionSource() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                requestNotificationPermissionIfNeeded()
                                onConnect(bridgeState.bridgeUrl, bridgeState.sessionToken)
                            },
                            interactionSource = connectInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tactilePressScale(connectInteraction, pressedScale = 0.96f)
                                .testTag("bridge_connect_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HextechTeal,
                                contentColor = InkOnAccent,
                            ),
                        ) {
                            if (bridgeState.isConnectingOrReconnecting) {
                                CircularProgressIndicator(
                                    color = InkOnAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.bridge_connect_btn),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                softWrap = false,
                            )
                        }

                        OutlinedButton(
                            onClick = onDisconnect,
                            enabled = bridgeState.isWebSocketConnected || bridgeState.isConnectingOrReconnecting,
                            interactionSource = disconnectInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tactilePressScale(disconnectInteraction, pressedScale = 0.96f)
                                .testTag("bridge_disconnect_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = 1.25.dp,
                                color = if (bridgeState.isWebSocketConnected || bridgeState.isConnectingOrReconnecting) {
                                    StatWinLow
                                } else {
                                    HairlineBorder
                                },
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = StatWinLow,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LinkOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.bridge_disconnect_btn),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                softWrap = false,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.bridge_reconnect_heartbeat_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
    }
}

@Composable
private fun BridgeStatusSummaryStrip(bridgeState: BridgeUiState) {
    val targetAccent = when (bridgeState.connectionState) {
        BridgeConnectionState.LCU_ACTIVE -> StatWinHigh
        BridgeConnectionState.BRIDGE_CONNECTED -> HextechTeal
        BridgeConnectionState.CONNECTING,
        BridgeConnectionState.RECONNECTING -> HextechGold
        BridgeConnectionState.DISCONNECTED -> StatWinLow
    }
    val targetContainer = when (bridgeState.connectionState) {
        BridgeConnectionState.LCU_ACTIVE -> StatWinHigh.copy(alpha = 0.14f)
        BridgeConnectionState.BRIDGE_CONNECTED -> HextechTealContainer
        BridgeConnectionState.CONNECTING,
        BridgeConnectionState.RECONNECTING -> HextechGoldContainer
        BridgeConnectionState.DISCONNECTED -> StatWinLow.copy(alpha = 0.14f)
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 280),
        label = "bridge_strip_accent",
    )
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 280),
        label = "bridge_strip_container",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bridge_status_summary_strip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BridgeStatusAnimatedDot(
                    connectionState = bridgeState.connectionState,
                    dotSize = 10.dp,
                    modifier = Modifier.testTag("bridge_status_animated_dot"),
                )
                Text(
                    text = bridgeState.connectionState.labelTr,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                )
            }

            val pingMs = bridgeState.lastPingLatencyMs
            if (pingMs != null && bridgeState.isWebSocketConnected) {
                Text(
                    text = stringResource(R.string.bridge_ping_ms_format, pingMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun CameraFallbackNotice(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InputSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HextechGold,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HextechTeal,
                        contentColor = InkOnAccent,
                    ),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun QrCameraPreviewBox(
    onQrDetected: (String) -> Unit,
    onCameraError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }
    val hasDeliveredScan = remember { AtomicBoolean(false) }
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundProvider?.unbindAll() }
            runCatching { barcodeScanner.close() }
            runCatching { cameraExecutor.shutdown() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
            .border(1.5.dp, HextechTeal.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            .testTag("bridge_qr_camera_preview"),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener(
                    {
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            boundProvider = cameraProvider

                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }

                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { imageAnalysis ->
                                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage == null || hasDeliveredScan.get()) {
                                            imageProxy.close()
                                            return@setAnalyzer
                                        }

                                        val inputImage = InputImage.fromMediaImage(
                                            mediaImage,
                                            imageProxy.imageInfo.rotationDegrees,
                                        )
                                        barcodeScanner.process(inputImage)
                                            .addOnSuccessListener { barcodes ->
                                                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                                if (!raw.isNullOrBlank() && hasDeliveredScan.compareAndSet(false, true)) {
                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                        onQrDetected(raw)
                                                    }
                                                }
                                            }
                                            .addOnCompleteListener {
                                                imageProxy.close()
                                            }
                                    }
                                }

                            val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            } else {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            }

                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                analysis,
                            )
                        }.onFailure { err ->
                            Log.w(QR_SCANNER_TAG, "CameraX bind failed: ${err.message}")
                            onCameraError("Cihaz kamerası açılamadı. Aşağıdaki manuel PC Köprü alanından bağlanabilirsin.")
                        }
                    },
                    ContextCompat.getMainExecutor(ctx),
                )
                previewView
            },
        )

        // Vizör hedef çerçevesi
        Box(
            modifier = Modifier
                .size(144.dp)
                .border(2.dp, HextechGold.copy(alpha = 0.9f), RoundedCornerShape(16.dp)),
        )
    }
}

private fun isIgnoringBatteryOptimizationsCompat(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return runCatching { pm?.isIgnoringBatteryOptimizations(context.packageName) == true }
        .getOrDefault(false)
}
