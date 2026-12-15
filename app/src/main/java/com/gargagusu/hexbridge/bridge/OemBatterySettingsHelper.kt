package com.gargagusu.hexbridge.bridge

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.gargagusu.hexbridge.R
import java.util.Locale

enum class DeviceOemBrand {
    XIAOMI,
    SAMSUNG,
    OTHER,
}

/**
 * Cihaz üreticisini (`Build.MANUFACTURER` ve alt marka uyumluluğu için `Build.BRAND`)
 * güvenli biçimde algılar. Ekstra manifest izni gerektirmez.
 */
fun detectDeviceOemBrand(
    manufacturer: String = Build.MANUFACTURER.orEmpty(),
    brand: String = Build.BRAND.orEmpty(),
): DeviceOemBrand {
    val m = manufacturer.lowercase(Locale.ROOT)
    val b = brand.lowercase(Locale.ROOT)
    return when {
        m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ||
            b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") -> DeviceOemBrand.XIAOMI
        m.contains("samsung") || b.contains("samsung") -> DeviceOemBrand.SAMSUNG
        else -> DeviceOemBrand.OTHER
    }
}

/**
 * Üreticiye özel pil ve arka plan kısıtlaması ekranlarını güvenli sırayla açar:
 * - Xiaomi / Redmi / Poco: AutoStart -> MIUI Pil Tasarrufu -> Standart Pil Optimizasyonu -> Uygulama Bilgileri
 * - Samsung: Cihaz Bakımı Pil -> Alternatif One UI Pil -> Standart Pil Optimizasyonu -> Uygulama Bilgileri
 * - Diğer markalar: Standart Pil Optimizasyonu -> Uygulama Bilgileri
 *
 * Her `startActivity` çağrısı `ActivityNotFoundException` ve `SecurityException` yakalayarak
 * çökme olmadan sonraki yedeğe geçer.
 */
fun openOemBatteryOptimizationSettings(
    context: Context,
    preferMiuiBatterySaver: Boolean = false,
) {
    val oem = detectDeviceOemBrand()
    val candidates = mutableListOf<Intent>()

    when (oem) {
        DeviceOemBrand.XIAOMI -> {
            val autoStartIntent = buildXiaomiAutoStartIntent()
            val miuiBatteryIntent = buildXiaomiBatterySaverIntent(context)
            if (preferMiuiBatterySaver) {
                candidates += miuiBatteryIntent
                candidates += autoStartIntent
            } else {
                candidates += autoStartIntent
                candidates += miuiBatteryIntent
            }
        }

        DeviceOemBrand.SAMSUNG -> {
            candidates += Intent().apply {
                component = ComponentName(
                    "com.samsung.android.lool",
                    "com.samsung.android.sm.battery.ui.BatteryActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            candidates += Intent().apply {
                component = ComponentName(
                    "com.samsung.android.sm_cn",
                    "com.samsung.android.sm.ui.battery.BatteryActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        DeviceOemBrand.OTHER -> Unit
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        candidates += Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    candidates += buildAppDetailsIntent(context)

    launchFirstSupportedIntent(context, candidates)
}

/**
 * Xiaomi / Redmi / Poco cihazlarda doğrudan Otomatik Başlatma (AutoStart) yönetim
 * ekranını açmayı dener; açılamazsa MIUI Pil Tasarrufu, standart pil ayarları ve
 * HexBridge Uygulama Bilgileri ekranına güvenli biçimde düşer.
 */
fun openXiaomiAutoStartSettings(context: Context) {
    val candidates = mutableListOf(
        buildXiaomiAutoStartIntent(),
        buildXiaomiBatterySaverIntent(context),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        candidates += Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    candidates += buildAppDetailsIntent(context)

    launchFirstSupportedIntent(context, candidates)
}

private fun buildXiaomiAutoStartIntent(): Intent =
    Intent().apply {
        component = ComponentName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

private fun buildXiaomiBatterySaverIntent(context: Context): Intent {
    val appLabel = runCatching { context.getString(R.string.app_name) }
        .getOrDefault("HexBridge")
    return Intent().apply {
        component = ComponentName(
            "com.miui.powerkeeper",
            "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
        )
        putExtra("package_name", context.packageName)
        putExtra("package_label", appLabel)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

private fun buildAppDetailsIntent(context: Context): Intent =
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private fun launchFirstSupportedIntent(
    context: Context,
    candidates: List<Intent>,
): Boolean {
    for (intent in candidates) {
        try {
            context.startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Sonraki üretici/sistem fallback ekranına geç
        } catch (_: SecurityException) {
            // Üretici aktivitesi dış erişime kapalıysa sonraki yedeğe geç
        } catch (_: Exception) {
            // Beklenmeyen OEM intent hatalarında çökme olmadan devam et
        }
    }
    return false
}
