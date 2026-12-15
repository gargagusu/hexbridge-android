package com.gargagusu.hexbridge.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataSaverOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.gargagusu.hexbridge.R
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

private data class DeviceSystemStatus(
    val cameraGranted: Boolean,
    val notificationsGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val backgroundDataUnrestricted: Boolean,
)

private fun readDeviceSystemStatus(context: Context): DeviceSystemStatus {
    val cameraGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        runCatching { powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true }
            .getOrDefault(false)
    } else {
        true
    }

    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val bgUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && cm != null) {
        runCatching {
            cm.restrictBackgroundStatus != ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
        }.getOrDefault(true)
    } else {
        true
    }

    return DeviceSystemStatus(
        cameraGranted = cameraGranted,
        notificationsGranted = notificationsGranted,
        ignoringBatteryOptimizations = ignoringBattery,
        backgroundDataUnrestricted = bgUnrestricted,
    )
}

private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openBackgroundDataSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Intent(
            Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
        null
    }
    if (intent == null || runCatching { context.startActivity(intent) }.isFailure) {
        openAppDetailsSettings(context)
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        null
    }
    if (intent == null || runCatching { context.startActivity(intent) }.isFailure) {
        openAppDetailsSettings(context)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemPermissionsModal(
    bridgeState: BridgeUiState,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("system_permissions_modal"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Başlık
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
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.sys_perm_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sys_perm_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.bridge_modal_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
fun SystemPermissionsPanel(
    bridgeState: BridgeUiState,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val oemBrand = remember { detectDeviceOemBrand() }
    var status by remember(context) { mutableStateOf(readDeviceSystemStatus(context)) }

    // Android Sistem Ayarlarından dönüldüğünde durumları otomatik yenile
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        status = readDeviceSystemStatus(context)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        status = readDeviceSystemStatus(context)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        status = readDeviceSystemStatus(context)
    }

    val readyCount = listOf(
        status.cameraGranted,
        status.notificationsGranted,
        bridgeState.keepScreenOnEnabled,
        status.ignoringBatteryOptimizations,
        status.backgroundDataUnrestricted,
        bridgeState.foregroundServiceEnabled,
    ).count { it }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("system_permissions_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {

            // Özet Hazırlık Durumu
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (readyCount >= 5) HextechTealContainer else HextechGoldContainer.copy(alpha = 0.6f),
                border = BorderStroke(
                    1.dp,
                    if (readyCount >= 5) HextechTeal else HextechGold.copy(alpha = 0.75f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.sys_perm_readiness_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.sys_perm_readiness_count, readyCount, 6),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (readyCount >= 5) HextechTeal else HextechGold,
                    )
                }
            }

            // 1. Kamera İzni (QR Tarama)
            PermissionActionCard(
                icon = Icons.Rounded.CameraAlt,
                title = stringResource(R.string.sys_perm_camera_title),
                description = stringResource(R.string.sys_perm_camera_desc),
                isReady = status.cameraGranted,
                readyText = stringResource(R.string.sys_perm_status_granted),
                pendingText = stringResource(R.string.sys_perm_status_required),
                actionLabel = if (status.cameraGranted) {
                    stringResource(R.string.sys_perm_btn_app_settings)
                } else {
                    stringResource(R.string.sys_perm_btn_grant)
                },
                actionIsPrimary = !status.cameraGranted,
                actionTestTag = "sys_perm_camera_btn",
                onAction = {
                    if (status.cameraGranted) {
                        openAppDetailsSettings(context)
                    } else {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
            )

            // 2. Bildirim İzni (Maç Bulundu / Seçim Uyarıları)
            PermissionActionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.sys_perm_notif_title),
                description = stringResource(R.string.sys_perm_notif_desc),
                isReady = status.notificationsGranted,
                readyText = stringResource(R.string.sys_perm_status_active),
                pendingText = stringResource(R.string.sys_perm_status_required),
                actionLabel = if (status.notificationsGranted) {
                    stringResource(R.string.sys_perm_btn_notif_settings)
                } else {
                    stringResource(R.string.sys_perm_btn_grant)
                },
                actionIsPrimary = !status.notificationsGranted,
                actionTestTag = "sys_perm_notif_btn",
                onAction = {
                    if (!status.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationSettings(context)
                    }
                },
            )

            // 3. Ekranı Uyanık Tut (Wake Lock)
            PermissionSwitchCard(
                icon = Icons.Rounded.ScreenLockPortrait,
                title = stringResource(R.string.sys_perm_wakelock_title),
                description = stringResource(R.string.sys_perm_wakelock_desc),
                checked = bridgeState.keepScreenOnEnabled,
                switchTestTag = "sys_perm_wakelock_switch",
                onCheckedChange = onToggleKeepScreenOn,
            )

            // 4. Pil Optimizasyonu ("Kısıtlama Yok") & Marka Bazlı Yönlendirme
            val oemBatteryTip = when (oemBrand) {
                DeviceOemBrand.XIAOMI -> stringResource(R.string.sys_perm_tip_xiaomi)
                DeviceOemBrand.SAMSUNG -> stringResource(R.string.sys_perm_tip_samsung)
                DeviceOemBrand.OTHER -> null
            }
            PermissionActionCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = stringResource(R.string.sys_perm_battery_title),
                description = stringResource(R.string.sys_perm_battery_desc),
                oemTip = oemBatteryTip,
                isReady = status.ignoringBatteryOptimizations,
                readyText = stringResource(R.string.sys_perm_status_unrestricted),
                pendingText = stringResource(R.string.sys_perm_status_restricted),
                actionLabel = stringResource(R.string.sys_perm_btn_battery_settings),
                actionIsPrimary = !status.ignoringBatteryOptimizations,
                actionTestTag = "sys_perm_battery_btn",
                onAction = {
                    openOemBatteryOptimizationSettings(
                        context = context,
                        preferMiuiBatterySaver = oemBrand == DeviceOemBrand.XIAOMI,
                    )
                },
                secondaryActionLabel = if (oemBrand == DeviceOemBrand.XIAOMI) {
                    stringResource(R.string.sys_perm_btn_xiaomi_autostart)
                } else {
                    null
                },
                secondaryActionTestTag = "sys_perm_xiaomi_autostart_btn",
                onSecondaryAction = if (oemBrand == DeviceOemBrand.XIAOMI) {
                    { openXiaomiAutoStartSettings(context) }
                } else {
                    null
                },
            )

            // 5. Arka Plan Verisi
            PermissionActionCard(
                icon = Icons.Rounded.DataSaverOff,
                title = stringResource(R.string.sys_perm_bg_data_title),
                description = stringResource(R.string.sys_perm_bg_data_desc),
                isReady = status.backgroundDataUnrestricted,
                readyText = stringResource(R.string.sys_perm_status_unrestricted),
                pendingText = stringResource(R.string.sys_perm_status_restricted),
                actionLabel = stringResource(R.string.sys_perm_btn_data_settings),
                actionIsPrimary = !status.backgroundDataUnrestricted,
                actionTestTag = "sys_perm_bg_data_btn",
                onAction = { openBackgroundDataSettings(context) },
            )

            // 6. Ön Plan Servisi (Foreground Service)
            PermissionSwitchCard(
                icon = Icons.Rounded.Sync,
                title = stringResource(R.string.sys_perm_fgs_title),
                description = stringResource(R.string.sys_perm_fgs_desc),
                checked = bridgeState.foregroundServiceEnabled,
                switchTestTag = "sys_perm_fgs_switch",
                onCheckedChange = onToggleForegroundService,
            )
    }
}

@Composable
private fun PermissionActionCard(
    icon: ImageVector,
    title: String,
    description: String,
    isReady: Boolean,
    readyText: String,
    pendingText: String,
    actionLabel: String,
    actionIsPrimary: Boolean,
    actionTestTag: String,
    onAction: () -> Unit,
    oemTip: String? = null,
    secondaryActionLabel: String? = null,
    secondaryActionTestTag: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    val badgeColor = if (isReady) StatWinHigh else HextechGold
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.dp, if (isReady) StatWinHigh.copy(alpha = 0.45f) else HairlineBorder),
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isReady) HextechTeal else HextechGold,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = if (isReady) readyText else pendingText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!oemTip.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HextechGoldContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sys_perm_battery_oem_tip"),
                ) {
                    Text(
                        text = oemTip,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = HextechGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }

            if (secondaryActionLabel != null && onSecondaryAction != null) {
                OutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .then(
                            if (secondaryActionTestTag != null) {
                                Modifier.testTag(secondaryActionTestTag)
                            } else {
                                Modifier
                            }
                        ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = secondaryActionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = HextechGold,
                    )
                }
            }

            if (actionIsPrimary) {
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(actionTestTag),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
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
            } else {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(actionTestTag),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.dp, if (checked) HextechTeal.copy(alpha = 0.5f) else HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) HextechTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(switchTestTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = InkOnAccent,
                    checkedTrackColor = HextechTeal,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = InputSurface,
                ),
            )
        }
    }
}
