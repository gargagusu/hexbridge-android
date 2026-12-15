package com.gargagusu.hexbridge.bridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gargagusu.hexbridge.MainActivity
import com.gargagusu.hexbridge.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val FGS_TAG = "HexBridgeService"

/**
 * PC Köprü WebSocket bağlantısının uygulama arka plandayken ve ekran kapalıyken
 * kesintisiz sürdürülmesi için Android 14/15/16 uyumlu (`dataSync`) Ön Plan Servisi.
 *
 * - CPU kısmi uyandırma kilidi (PARTIAL_WAKE_LOCK) ve düşük gecikmeli Wi-Fi kilidi tutar.
 * - Canlı bağlantı durumunu kalıcı bildirimde günceller.
 * - Arka planda Maç Bulundu geldiğinde Kabul Et / Reddet aksiyonlu bildirim gönderir.
 */
class BridgeForegroundService : Service() {

    private var serviceScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var stateObserverJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var lastNotifiedText: String? = null
    @Volatile
    private var isShuttingDown: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isShuttingDown = false
        isServiceRunning = true
        createNotificationChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = BridgeConnectionManager.getInstance(applicationContext)

        when (intent?.action) {
            ACTION_STOP_SERVICE,
            ACTION_DISCONNECT -> {
                performCleanShutdown(manager)
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                stopForegroundServiceOnly()
                return START_NOT_STICKY
            }

            ACTION_ACCEPT_MATCH -> {
                manager.acceptMatchFromNotification()
                return START_STICKY
            }

            ACTION_DECLINE_MATCH -> {
                manager.declineMatchFromNotification()
                return START_STICKY
            }
        }

        // Sticky yeniden başlatmada (intent == null) kaydedilmiş köprü bağlantısını otomatik kurtar
        if (intent == null) {
            val restored = manager.restoreConnectionIfNeeded()
            if (!restored) {
                performCleanShutdown(manager)
                return START_NOT_STICKY
            }
        }

        isShuttingDown = false
        isServiceRunning = true
        if (!serviceScope.isActive) {
            serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        }

        val statusText = intent?.getStringExtra(EXTRA_STATUS_TEXT)
            ?: manager.buildNotificationStatusText()
        lastNotifiedText = statusText

        val notification = buildOngoingNotification(statusText)
        val startedForeground = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess

        if (!startedForeground) {
            Log.w(FGS_TAG, "Unable to enter foreground right now; stopping service safely")
            performCleanShutdown(manager)
            return START_NOT_STICKY
        }

        acquireLocks()
        observeBridgeState(manager)
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(FGS_TAG, "Foreground service reached OS time limit; stopping cleanly")
        performCleanShutdown(BridgeConnectionManager.getInstance(applicationContext))
    }

    override fun onDestroy() {
        isServiceRunning = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        serviceScope.cancel()
        releaseLocks()
        super.onDestroy()
    }

    /**
     * Tüm arka plan kaynaklarını sıralı ve sızıntısız şekilde kapatır:
     * 1) WebSocket auto-reconnect kapatılır ve aktif soket temizce sonlandırılır.
     * 2) Servis içindeki tüm CoroutineScope / Job işlemleri iptal edilir.
     * 3) WakeLock ve WifiLock tutuluyorsa güvenli biçimde bırakılır.
     * 4) Bildirim kaldırılır ve servis durdurulur.
     */
    private fun performCleanShutdown(manager: BridgeConnectionManager) {
        if (isShuttingDown) {
            stopForegroundCompat()
            stopSelf()
            return
        }
        isShuttingDown = true
        isServiceRunning = false

        // 1. Auto-reconnect'i devre dışı bırak ve WebSocket bağlantısını temizce kapat
        manager.shutdownBridgeCleanly(stopForegroundService = false)

        // 2. Tüm servis CoroutineScope / Job işlemlerini iptal et
        stateObserverJob?.cancel()
        stateObserverJob = null
        serviceScope.cancel()

        // 3. WakeLock ve WifiLock tutuluyorsa serbest bırak
        releaseLocks()

        // 4. Ön plan bildirimini kaldır ve servisi durdur
        cancelMatchFoundAlert(this)
        stopForegroundCompat()
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
        stopSelf()
    }

    /**
     * Kullanıcı yalnızca "Ön Plan Servisi" ayar anahtarını kapattığında çağrılır;
     * aktif ön plan WebSocket bağlantısını kesmeden servisi, kilitleri ve bildirimi kapatır.
     */
    private fun stopForegroundServiceOnly() {
        isServiceRunning = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        serviceScope.cancel()
        releaseLocks()
        stopForegroundCompat()
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
        stopSelf()
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun observeBridgeState(manager: BridgeConnectionManager) {
        if (stateObserverJob?.isActive == true) return
        stateObserverJob = serviceScope.launch {
            manager.uiState.collectLatest { state ->
                if (isShuttingDown) return@collectLatest
                if (!manager.shouldKeepConnectionAlive() &&
                    state.connectionState == BridgeConnectionState.DISCONNECTED
                ) {
                    performCleanShutdown(manager)
                    return@collectLatest
                }

                val text = manager.buildNotificationStatusText()
                if (text != lastNotifiedText) {
                    lastNotifiedText = text
                    val nm = getSystemService(NotificationManager::class.java)
                    runCatching {
                        nm?.notify(NOTIFICATION_ID, buildOngoingNotification(text))
                    }
                }
            }
        }
    }

    private fun acquireLocks() {
        runCatching {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "HexBridge::WebSocketKeepAlive",
                )?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld != true) {
                // Maksimum 4 saatlik güvenli zaman aşımı (yeniden başlatmada yenilenir)
                wakeLock?.acquire(4 * 60 * 60 * 1000L)
            }
        }.onFailure { err ->
            Log.w(FGS_TAG, "Failed to acquire partial wake lock: ${err.message}")
        }

        runCatching {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val lockMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(lockMode, "HexBridge::LanSocketLock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wifiLock?.isHeld != true) {
                wifiLock?.acquire()
            }
        }.onFailure { err ->
            Log.w(FGS_TAG, "Failed to acquire Wi-Fi lock: ${err.message}")
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
        wifiLock = null
    }

    private fun buildOngoingNotification(statusText: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopServiceIntent = Intent(this, BridgeForegroundService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopServicePendingIntent = PendingIntent.getService(
            this,
            REQ_STOP_SERVICE,
            stopServiceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_bridge_notification)
            .setContentTitle(getString(R.string.bridge_fgs_notif_title))
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent)
            .addAction(
                0,
                getString(R.string.bridge_notif_close_btn),
                stopServicePendingIntent,
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val ACTION_STOP_SERVICE = "com.gargagusu.hexbridge.bridge.ACTION_STOP_SERVICE"

        private const val CHANNEL_ID = "hexbridge_pc_bridge_channel"
        private const val MATCH_ALERT_CHANNEL_ID = "hexbridge_match_found_channel"
        private const val NOTIFICATION_ID = 4107
        private const val MATCH_ALERT_NOTIFICATION_ID = 4108
        private const val REQ_OPEN_APP = 100
        private const val REQ_STOP_SERVICE = 101
        private const val REQ_ACCEPT_MATCH = 102
        private const val REQ_DECLINE_MATCH = 103
        private const val ACTION_START = "com.gargagusu.hexbridge.bridge.ACTION_START"
        private const val ACTION_STOP = "com.gargagusu.hexbridge.bridge.ACTION_STOP"
        private const val ACTION_DISCONNECT = "com.gargagusu.hexbridge.bridge.ACTION_DISCONNECT"
        private const val ACTION_ACCEPT_MATCH = "com.gargagusu.hexbridge.bridge.ACTION_ACCEPT_MATCH"
        private const val ACTION_DECLINE_MATCH = "com.gargagusu.hexbridge.bridge.ACTION_DECLINE_MATCH"
        private const val EXTRA_STATUS_TEXT = "extra_status_text"

        @Volatile
        private var isServiceRunning: Boolean = false

        fun createNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val ongoingChannel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.bridge_fgs_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = context.getString(R.string.bridge_fgs_channel_desc)
                    setShowBadge(false)
                }
                val matchAlertChannel = NotificationChannel(
                    MATCH_ALERT_CHANNEL_ID,
                    context.getString(R.string.bridge_match_alert_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.bridge_match_alert_channel_desc)
                    enableVibration(true)
                }
                manager.createNotificationChannel(ongoingChannel)
                manager.createNotificationChannel(matchAlertChannel)
            }
        }

        fun start(context: Context, statusText: String? = null) {
            val intent = Intent(context, BridgeForegroundService::class.java).apply {
                action = ACTION_START
                if (statusText != null) putExtra(EXTRA_STATUS_TEXT, statusText)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { err ->
                Log.w(FGS_TAG, "Could not start foreground service: ${err.message}")
            }
        }

        /**
         * Çalışan ön plan servisine `ACTION_STOP_SERVICE` göndererek temiz kapanışı tetikler.
         * Servis çalışmıyorsa güvenli biçimde `stopService` ve bildirim temizliği yapar.
         */
        fun stopServiceAction(context: Context) {
            val stopIntent = Intent(context, BridgeForegroundService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            if (isServiceRunning) {
                val delivered = runCatching {
                    context.startService(stopIntent)
                }.isSuccess
                if (!delivered) {
                    runCatching { context.stopService(stopIntent) }
                }
            } else {
                runCatching { context.stopService(stopIntent) }
                runCatching {
                    context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
                }
                cancelMatchFoundAlert(context)
            }
        }

        fun stop(context: Context) {
            val stopIntent = Intent(context, BridgeForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            if (isServiceRunning) {
                val delivered = runCatching { context.startService(stopIntent) }.isSuccess
                if (!delivered) {
                    runCatching { context.stopService(stopIntent) }
                }
            } else {
                runCatching { context.stopService(stopIntent) }
            }
        }

        fun showMatchFoundAlert(
            context: Context,
            roleNameTr: String?,
            remainingSeconds: Int,
        ) {
            createNotificationChannels(context)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val acceptIntent = Intent(context, BridgeForegroundService::class.java).apply {
                action = ACTION_ACCEPT_MATCH
            }
            val acceptPendingIntent = PendingIntent.getService(
                context,
                REQ_ACCEPT_MATCH,
                acceptIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val declineIntent = Intent(context, BridgeForegroundService::class.java).apply {
                action = ACTION_DECLINE_MATCH
            }
            val declinePendingIntent = PendingIntent.getService(
                context,
                REQ_DECLINE_MATCH,
                declineIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val body = if (!roleNameTr.isNullOrBlank()) {
                context.getString(
                    R.string.bridge_match_alert_body_with_role,
                    roleNameTr,
                    remainingSeconds,
                )
            } else {
                context.getString(R.string.bridge_match_alert_body_generic, remainingSeconds)
            }

            val notification = NotificationCompat.Builder(context, MATCH_ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bridge_notification)
                .setContentTitle(context.getString(R.string.global_match_found_title))
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)
                .addAction(0, context.getString(R.string.cs_accept_match), acceptPendingIntent)
                .addAction(0, context.getString(R.string.cs_decline_match), declinePendingIntent)
                .build()

            val nm = context.getSystemService(NotificationManager::class.java)
            runCatching {
                nm?.notify(MATCH_ALERT_NOTIFICATION_ID, notification)
            }
        }

        fun cancelMatchFoundAlert(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            runCatching {
                nm?.cancel(MATCH_ALERT_NOTIFICATION_ID)
            }
        }
    }
}
