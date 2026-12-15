package com.gargagusu.hexbridge.bridge

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "HexBridgeConnection"
private const val RECONNECT_DELAY_MS = 3_000L
private const val HEARTBEAT_INTERVAL_MS = 12_000L
private const val ZOMBIE_SOCKET_TIMEOUT_MS = 40_000L

/**
 * Uygulama süreci (Application) yaşam döngüsüne bağlı, Activity / ViewModel kapanmasından
 * etkilenmeyen kalıcı OkHttp WebSocket & LCU Köprü yöneticisi.
 *
 * - Activity arka plana atıldığında veya yeniden oluşturulduğunda bağlantı kopmaz.
 * - [BridgeForegroundService] ile birlikte çalışarak arka planda canlı bağlantıyı korur.
 * - Ağ geri geldiğinde (Wi-Fi değişimi / uyanma) anında yeniden bağlanır.
 * - Yanıt vermeyen (zombie) soketleri tespit edip otomatik yeniler.
 */
class BridgeConnectionManager private constructor(
    private val appContext: Context,
) {
    private val prefsStore = BridgePreferencesStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _uiState = MutableStateFlow(
        BridgeUiState(
            connectionState = BridgeConnectionState.DISCONNECTED,
            bridgeUrl = prefsStore.loadBridgeUrl(),
            sessionToken = prefsStore.loadSessionToken(),
            keepScreenOnEnabled = prefsStore.loadKeepScreenOn(),
            foregroundServiceEnabled = prefsStore.loadForegroundServiceEnabled(),
        )
    )
    val uiState: StateFlow<BridgeUiState> = _uiState.asStateFlow()

    private val _eventLogFlow = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val eventLogFlow: SharedFlow<String> = _eventLogFlow.asSharedFlow()

    private val _incomingSignals = MutableSharedFlow<BridgeIncomingSignal>(extraBufferCapacity = 32)
    val incomingSignals: SharedFlow<BridgeIncomingSignal> = _incomingSignals.asSharedFlow()

    @Volatile
    private var activeWebSocket: WebSocket? = null

    @Volatile
    private var shouldMaintainConnection: Boolean = false

    @Volatile
    private var isAppInForeground: Boolean = true

    @Volatile
    private var lastIncomingActivityAtMs: Long = 0L

    @Volatile
    private var lastGameflowSignal: BridgeIncomingSignal.GameflowUpdate? = null

    @Volatile
    private var lastLobbySnapshot: LiveLobbySnapshot? = null

    @Volatile
    private var lastAvailableQueues: List<com.gargagusu.hexbridge.model.LcuAvailableQueue>? = null

    @Volatile
    private var lastChampSelectSnapshot: LiveChampSelectSnapshot? = null

    @Volatile
    private var lastLiveGameSnapshot: com.gargagusu.hexbridge.model.LiveGameSnapshot? = null

    @Volatile
    private var activeMatchFoundSignal: BridgeIncomingSignal.MatchFound? = null

    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var postCommandRefreshJob: Job? = null
    private var lastPingSentAtMs: Long = 0L
    private var networkCallbackRegistered: Boolean = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (!shouldMaintainConnection) return
            val state = _uiState.value
            if (!state.isWebSocketConnected && state.connectionState != BridgeConnectionState.CONNECTING) {
                Log.i(TAG, "Network available while bridge active — reconnecting immediately")
                reconnectNow()
            }
        }
    }

    fun isAppForegrounded(): Boolean = isAppInForeground

    fun shouldKeepConnectionAlive(): Boolean = shouldMaintainConnection

    fun setAppForegroundState(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            onAppForegrounded()
        } else if (shouldMaintainConnection && _uiState.value.foregroundServiceEnabled) {
            // Arka plana geçerken ön plan servisinin aktif olduğundan emin ol
            BridgeForegroundService.start(appContext, buildNotificationStatusText())
        }
    }

    private fun onAppForegrounded() {
        val state = _uiState.value
        if (shouldMaintainConnection) {
            if (state.foregroundServiceEnabled) {
                BridgeForegroundService.start(appContext, buildNotificationStatusText())
            }
            if (state.isWebSocketConnected) {
                replayCachedStateToUi()
                requestLobbySync()
            } else if (state.connectionState != BridgeConnectionState.CONNECTING) {
                reconnectNow()
            }
        } else if (prefsStore.loadKeepBridgeAlive() && isValidWebSocketUrl(state.bridgeUrl)) {
            connect(state.bridgeUrl, state.sessionToken)
        }
    }

    /**
     * Activity yeniden oluşturulduğunda veya arka plandan dönüldüğünde
     * son bilinen LCU canlı durumlarını UI'a hemen yansıtır.
     */
    fun replayCachedStateToUi() {
        if (!_uiState.value.isWebSocketConnected) return
        if (_uiState.value.isLcuActive) {
            _incomingSignals.tryEmit(BridgeIncomingSignal.LcuConnectionChanged(true))
        }
        lastGameflowSignal?.let { _incomingSignals.tryEmit(it) }
        lastAvailableQueues?.let { _incomingSignals.tryEmit(BridgeIncomingSignal.AvailableQueuesLoaded(it)) }
        lastLobbySnapshot?.let { _incomingSignals.tryEmit(BridgeIncomingSignal.LobbyUpdate(it)) }
        lastChampSelectSnapshot?.let { _incomingSignals.tryEmit(BridgeIncomingSignal.ChampSelectUpdate(it)) }
        lastLiveGameSnapshot?.let { _incomingSignals.tryEmit(BridgeIncomingSignal.LiveGameUpdate(it)) }
        activeMatchFoundSignal?.let { _incomingSignals.tryEmit(it) }
    }

    /**
     * Uygulama açılışında (Splash sırasında) kayıtlı WebSocket URL ve güvenlik token'ını kontrol eder.
     * - Kullanıcı daha önce "Kapat" ile çıkmış olsa bile kayıtlı bilgi varsa otomatik bağlantı bayrağını
     *   yeniden aktif edip Ön Plan Servisi + WebSocket bağlantısını anında başlatır.
     * - Zaten bağlıysa mevcut bağlantıyı korur ve true döndürür.
     * - Kayıtlı IP/Token yoksa (ilk kurulum) false döndürür.
     */
    fun hasSavedCredentials(): Boolean {
        val savedUrl = prefsStore.loadSavedBridgeUrlOrNull() ?: return false
        val savedToken = prefsStore.loadSessionToken().trim()
        return isValidWebSocketUrl(savedUrl) && savedToken.isNotBlank()
    }

    fun attemptStartupAutoConnect(): Boolean {
        val currentState = _uiState.value
        if (currentState.isWebSocketConnected) {
            shouldMaintainConnection = true
            prefsStore.saveKeepBridgeAlive(true)
            if (currentState.foregroundServiceEnabled) {
                BridgeForegroundService.start(appContext, buildNotificationStatusText())
            }
            return true
        }
        val savedUrl = prefsStore.loadSavedBridgeUrlOrNull() ?: return false
        val savedToken = prefsStore.loadSessionToken().trim()
        if (!isValidWebSocketUrl(savedUrl) || savedToken.isBlank()) {
            return false
        }
        if (currentState.connectionState == BridgeConnectionState.CONNECTING && shouldMaintainConnection) {
            return true
        }
        // Önceki "Kapat" çıkışından sonra bile açılışta yeniden aktif et ve bağlan
        shouldMaintainConnection = true
        prefsStore.saveKeepBridgeAlive(true)
        connect(
            rawUrl = savedUrl,
            rawToken = savedToken,
            startForegroundService = true,
        )
        return true
    }

    /**
     * Android sistemi sticky Foreground Service'i yeniden başlattığında
     * kaydedilmiş URL & Token ile bağlantıyı otomatik kurtarır.
     */
    fun restoreConnectionIfNeeded(): Boolean {
        if (shouldMaintainConnection) return true
        if (!prefsStore.loadKeepBridgeAlive()) return false
        val url = prefsStore.loadBridgeUrl()
        val token = prefsStore.loadSessionToken()
        if (!isValidWebSocketUrl(url)) return false
        connect(url, token, startForegroundService = false)
        return true
    }

    fun updateManualInputs(url: String, token: String) {
        _uiState.update {
            it.copy(
                bridgeUrl = url,
                sessionToken = token,
                lastErrorTr = null,
            )
        }
    }

    fun onQrScanned(rawQrValue: String): Boolean {
        val parsed = parseQrBridgePayload(rawQrValue)
        if (parsed == null) {
            val errJson = JSONObject().apply {
                put("yon", "SISTEM")
                put("olay", "QR_INVALID")
                put("neden", "Gecerli ws:// veya wss:// adresi bulunamadi")
            }.toString()
            emitLog(errJson)
            _uiState.update {
                it.copy(lastErrorTr = "QR kod geçerli bir PC Köprü adresi (ws:// veya wss://) içermiyor.")
            }
            return false
        }

        val qrLog = JSONObject().apply {
            put("yon", "SISTEM")
            put("olay", "QR_SCANNED")
            put("url", parsed.url)
            put("tokenVar", parsed.token.isNotBlank())
        }.toString()
        emitLog(qrLog)

        connect(parsed.url, parsed.token)
        return true
    }

    fun connect(
        rawUrl: String,
        rawToken: String,
        startForegroundService: Boolean = true,
    ) {
        val url = rawUrl.trim()
        val token = rawToken.trim()

        if (!isValidWebSocketUrl(url)) {
            _uiState.update {
                it.copy(lastErrorTr = "Geçerli bir WebSocket adresi girin (örn. ws://192.168.1.35:8765).")
            }
            return
        }

        prefsStore.saveBridgeUrl(url)
        prefsStore.saveSessionToken(token)
        prefsStore.saveKeepBridgeAlive(true)

        shouldMaintainConnection = true
        registerNetworkCallbackIfNeeded()
        cancelReconnect()
        cancelHeartbeat()
        closeSocketQuietly()

        _uiState.update {
            it.copy(
                bridgeUrl = url,
                sessionToken = token,
                connectionState = BridgeConnectionState.CONNECTING,
                reconnectAttempt = 0,
                lastErrorTr = null,
            )
        }

        if (startForegroundService && _uiState.value.foregroundServiceEnabled) {
            BridgeForegroundService.start(
                context = appContext,
                statusText = buildNotificationStatusText(),
            )
        }

        openSocketInternal(url, token)
    }

    fun disconnect() {
        shutdownBridgeCleanly(stopForegroundService = true)
    }

    /**
     * WebSocket otomatik yeniden bağlanma mekanizmasını devre dışı bırakır,
     * tüm zamanlayıcı/job/ağ dinleyicilerini iptal eder ve aktif WebSocket bağlantısını temizce kapatır.
     */
    fun shutdownBridgeCleanly(stopForegroundService: Boolean = true) {
        shouldMaintainConnection = false
        prefsStore.saveKeepBridgeAlive(false)
        unregisterNetworkCallbackIfNeeded()
        postCommandRefreshJob?.cancel()
        postCommandRefreshJob = null
        cancelReconnect()
        cancelHeartbeat()
        closeSocketQuietly()
        runCatching { okHttpClient.dispatcher.cancelAll() }
        clearCachedLiveState()

        BridgeForegroundService.cancelMatchFoundAlert(appContext)
        if (stopForegroundService) {
            BridgeForegroundService.stopServiceAction(appContext)
        }

        _incomingSignals.tryEmit(BridgeIncomingSignal.LcuConnectionChanged(false))

        _uiState.update {
            it.copy(
                connectionState = BridgeConnectionState.DISCONNECTED,
                lastPingLatencyMs = null,
                reconnectAttempt = 0,
                lastErrorTr = null,
            )
        }
    }

    fun acceptMatchFromNotification() {
        activeMatchFoundSignal = null
        BridgeForegroundService.cancelMatchFoundAlert(appContext)
        dispatchLcuCommand(LcuCommandContract.acceptMatch())
        _incomingSignals.tryEmit(BridgeIncomingSignal.MatchFoundDismissed("ACCEPTED_FROM_NOTIFICATION"))
    }

    fun declineMatchFromNotification() {
        activeMatchFoundSignal = null
        BridgeForegroundService.cancelMatchFoundAlert(appContext)
        dispatchLcuCommand(LcuCommandContract.declineMatch())
        _incomingSignals.tryEmit(BridgeIncomingSignal.MatchFoundDismissed("DECLINED_FROM_NOTIFICATION"))
    }

    fun requestMatchHistory(count: Int = 10): Boolean {
        val socket = activeWebSocket
        if (!_uiState.value.isWebSocketConnected || socket == null) return false
        return dispatchLcuCommand(LcuCommandContract.getMatchHistory(count))
    }

    fun requestAvailableQueues(): Boolean = requestQueues()

    fun requestQueues(): Boolean {
        val socket = activeWebSocket
        if (!_uiState.value.isWebSocketConnected || socket == null) return false
        return dispatchLcuCommand(LcuCommandContract.getQueues())
    }

    fun requestFriends(): Boolean {
        val socket = activeWebSocket
        if (!_uiState.value.isWebSocketConnected || socket == null) return false
        return dispatchLcuCommand(LcuCommandContract.getFriends())
    }

    fun inviteFriend(summonerId: Long): Boolean {
        val socket = activeWebSocket
        if (!_uiState.value.isWebSocketConnected || socket == null) return false
        return dispatchLcuCommand(LcuCommandContract.inviteFriend(summonerId))
    }

    fun requestLiveGame(): Boolean {
        val socket = activeWebSocket
        if (!_uiState.value.isWebSocketConnected || socket == null) return false
        return dispatchLcuCommand(LcuCommandContract.getLiveGame())
    }

    fun requestLobbySync(): Boolean {
        val socket = activeWebSocket
        if (!_uiState.value.isWebSocketConnected || socket == null) return false
        val lobbySent = dispatchLcuCommand(LcuCommandContract.getLobby())
        val flowSent = dispatchLcuCommand(LcuCommandContract.getGameflow())
        if (lastAvailableQueues.isNullOrEmpty()) {
            dispatchLcuCommand(LcuCommandContract.getQueues())
        }
        return lobbySent || flowSent
    }

    fun dispatchLobbyCommand(commandJson: String): Boolean {
        val sent = dispatchLcuCommand(commandJson)
        if (sent) {
            postCommandRefreshJob?.cancel()
            postCommandRefreshJob = scope.launch {
                delay(400L)
                if (_uiState.value.isWebSocketConnected) {
                    requestLobbySync()
                }
            }
        }
        return sent
    }

    fun dispatchLcuCommand(commandJson: String): Boolean {
        val socket = activeWebSocket
        val isConnected = _uiState.value.isWebSocketConnected && socket != null
        if (!isConnected) return false
        return runCatching { socket?.send(commandJson) == true }.getOrDefault(false)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefsStore.saveKeepScreenOn(enabled)
        _uiState.update { it.copy(keepScreenOnEnabled = enabled) }
        val logJson = JSONObject().apply {
            put("yon", "SISTEM")
            put("olay", "WAKE_LOCK_UPDATED")
            put("aktif", enabled)
        }.toString()
        emitLog(logJson)
    }

    fun setForegroundServiceEnabled(enabled: Boolean) {
        prefsStore.saveForegroundServiceEnabled(enabled)
        _uiState.update { it.copy(foregroundServiceEnabled = enabled) }
        if (enabled && shouldMaintainConnection) {
            BridgeForegroundService.start(
                context = appContext,
                statusText = buildNotificationStatusText(),
            )
        } else if (!enabled) {
            BridgeForegroundService.stop(appContext)
        }
        val logJson = JSONObject().apply {
            put("yon", "SISTEM")
            put("olay", "FOREGROUND_SERVICE_UPDATED")
            put("aktif", enabled)
        }.toString()
        emitLog(logJson)
    }

    fun buildNotificationStatusText(): String {
        val state = _uiState.value
        val pingSuffix = state.lastPingLatencyMs?.let { " • ${it} ms" }.orEmpty()
        return when (state.connectionState) {
            BridgeConnectionState.LCU_ACTIVE -> "LCU Aktif$pingSuffix • Arka planda canlı"
            BridgeConnectionState.BRIDGE_CONNECTED -> "PC Köprü Bağlı$pingSuffix • LCU bekleniyor"
            BridgeConnectionState.CONNECTING -> "PC Köprüsüne bağlanılıyor…"
            BridgeConnectionState.RECONNECTING ->
                "Yeniden bağlanıyor (#${state.reconnectAttempt.coerceAtLeast(1)})…"
            BridgeConnectionState.DISCONNECTED -> "PC Köprüsü Bağlı Değil"
        }
    }

    private fun reconnectNow() {
        if (!shouldMaintainConnection) return
        cancelReconnect()
        cancelHeartbeat()
        closeSocketQuietly()
        val state = _uiState.value
        if (!isValidWebSocketUrl(state.bridgeUrl)) return
        _uiState.update {
            it.copy(
                connectionState = BridgeConnectionState.CONNECTING,
                lastErrorTr = null,
            )
        }
        openSocketInternal(state.bridgeUrl, state.sessionToken)
    }

    private fun openSocketInternal(url: String, token: String) {
        val requestBuilder = Request.Builder().url(url)
        if (token.isNotBlank()) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
            requestBuilder.addHeader("X-Bridge-Token", token)
        }

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (!shouldMaintainConnection) {
                    runCatching { webSocket.close(1000, "Kapatıldı") }
                    return
                }
                activeWebSocket = webSocket
                lastIncomingActivityAtMs = System.currentTimeMillis()
                cancelReconnect()

                if (token.isNotBlank()) {
                    webSocket.send(LcuCommandContract.authHandshake(token))
                }

                _uiState.update {
                    it.copy(
                        connectionState = BridgeConnectionState.BRIDGE_CONNECTED,
                        reconnectAttempt = 0,
                        lastErrorTr = null,
                    )
                }

                val logJson = JSONObject().apply {
                    put("yon", "WS_GELEN")
                    put("olay", "BRIDGE_CONNECTED")
                    put("url", url)
                }.toString()
                emitLog(logJson)

                runCatching {
                    webSocket.send(LcuCommandContract.getGameflow())
                    webSocket.send(LcuCommandContract.getLobby())
                    webSocket.send(LcuCommandContract.getQueues())
                }

                startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (!shouldMaintainConnection) return
                lastIncomingActivityAtMs = System.currentTimeMillis()
                handleIncomingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (activeWebSocket === webSocket) {
                    activeWebSocket = null
                }
                cancelHeartbeat()
                if (shouldMaintainConnection) {
                    scheduleReconnect("Bağlantı kapandı ($code)")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (activeWebSocket === webSocket) {
                    activeWebSocket = null
                }
                cancelHeartbeat()
                Log.w(TAG, "PC Bridge WebSocket failure: ${t.message}")
                if (shouldMaintainConnection) {
                    scheduleReconnect(t.localizedMessage ?: "Sunucuya ulaşılamadı")
                }
            }
        }

        runCatching {
            activeWebSocket = okHttpClient.newWebSocket(requestBuilder.build(), listener)
        }.onFailure { err ->
            Log.e(TAG, "Failed to initiate WebSocket", err)
            if (shouldMaintainConnection) {
                scheduleReconnect(err.localizedMessage ?: "WebSocket başlatılamadı")
            }
        }
    }

    private fun startHeartbeat(webSocket: WebSocket) {
        cancelHeartbeat()
        heartbeatJob = scope.launch {
            while (shouldMaintainConnection && activeWebSocket === webSocket) {
                delay(HEARTBEAT_INTERVAL_MS)
                if (!shouldMaintainConnection || activeWebSocket !== webSocket) break
                val now = System.currentTimeMillis()
                if (lastIncomingActivityAtMs > 0L && (now - lastIncomingActivityAtMs) > ZOMBIE_SOCKET_TIMEOUT_MS) {
                    Log.w(TAG, "WebSocket inactive for >40s — recycling stale connection")
                    runCatching { webSocket.cancel() }
                    if (activeWebSocket === webSocket) {
                        activeWebSocket = null
                    }
                    if (shouldMaintainConnection) {
                        scheduleReconnect("Bağlantı zaman aşımına uğradı")
                    }
                    break
                }
                lastPingSentAtMs = now
                val sent = runCatching {
                    webSocket.send(LcuCommandContract.ping(lastPingSentAtMs))
                }.getOrDefault(false)
                if (!sent) {
                    if (shouldMaintainConnection) {
                        scheduleReconnect("Heartbeat gönderilemedi")
                    }
                    break
                }
            }
        }
    }

    private fun scheduleReconnect(reason: String) {
        if (!shouldMaintainConnection) return
        cancelReconnect()

        val nextAttempt = _uiState.value.reconnectAttempt + 1
        _uiState.update {
            it.copy(
                connectionState = BridgeConnectionState.RECONNECTING,
                reconnectAttempt = nextAttempt,
                lastPingLatencyMs = null,
                lastErrorTr = "$reason — 3 sn içinde yeniden deneniyor (#$nextAttempt)",
            )
        }

        val logJson = JSONObject().apply {
            put("yon", "WS_GELEN")
            put("olay", "BRIDGE_DISCONNECTED")
            put("neden", reason)
            put("deneme", nextAttempt)
            put("yenidenBaglanSn", 3)
        }.toString()
        emitLog(logJson)

        reconnectJob = scope.launch {
            delay(RECONNECT_DELAY_MS)
            if (shouldMaintainConnection) {
                val state = _uiState.value
                openSocketInternal(state.bridgeUrl, state.sessionToken)
            }
        }
    }

    private fun handleIncomingMessage(rawText: String) {
        val json = runCatching { JSONObject(rawText) }.getOrNull()
        if (json == null) {
            emitLog("""{"yon":"WS_GELEN","ham":"${rawText.take(120)}"}""")
            return
        }

        val uri = json.optString("uri").trim()
        val rawType = json.optString("type")
            .ifBlank { json.optString("event") }
            .ifBlank {
                when {
                    uri.equals("/lol-lobby/v2/lobby", ignoreCase = true) -> "LOBBY_UPDATE"
                    uri.equals("/lol-gameflow/v1/gameflow-phase", ignoreCase = true) -> "GAMEFLOW_UPDATE"
                    uri.equals("/lol-lobby/v2/lobby/matchmaking/search-state", ignoreCase = true) -> "MATCHMAKING_UPDATE"
                    uri.equals("/lol-gameflow/v1/available-queues", ignoreCase = true) ||
                        uri.equals("/lol-game-queues/v1/queues", ignoreCase = true) -> "AVAILABLE_QUEUES"
                    uri.contains("liveclientdata", ignoreCase = true) -> "LIVE_GAME_DATA"
                    else -> ""
                }
            }
            .uppercase()

        when (rawType) {
            "PONG" -> {
                val now = System.currentTimeMillis()
                val sentTs = json.optLong("ts", lastPingSentAtMs)
                val latency = (now - sentTs).coerceIn(1L, 9999L)
                _uiState.update { it.copy(lastPingLatencyMs = latency) }
            }

            "LCU_STATUS" -> {
                val lcuConnected = json.optBoolean("connected", false)
                _uiState.update {
                    it.copy(
                        connectionState = if (lcuConnected) {
                            BridgeConnectionState.LCU_ACTIVE
                        } else {
                            BridgeConnectionState.BRIDGE_CONNECTED
                        }
                    )
                }
                _incomingSignals.tryEmit(BridgeIncomingSignal.LcuConnectionChanged(lcuConnected))
                emitLog("""{"yon":"WS_GELEN","olay":"LCU_STATUS","lcuAktif":$lcuConnected}""")
                if (lcuConnected) {
                    val embeddedPhase = BridgeMessageParser.extractGameflowPhase(json)
                    if (!embeddedPhase.isNullOrBlank()) {
                        val gf = BridgeIncomingSignal.GameflowUpdate(
                            phase = embeddedPhase,
                            queueId = BridgeMessageParser.extractQueueId(json),
                        )
                        lastGameflowSignal = gf
                        _incomingSignals.tryEmit(gf)
                    }
                    if (json.has("lobby")) {
                        val snapshot = BridgeMessageParser.parseLiveLobbySnapshot(json, rawType)
                        lastLobbySnapshot = snapshot
                        _incomingSignals.tryEmit(BridgeIncomingSignal.LobbyUpdate(snapshot))
                    }
                    requestLobbySync()
                    requestQueues()
                    requestMatchHistory(10)
                } else {
                    clearCachedLiveState()
                    _incomingSignals.tryEmit(
                        BridgeIncomingSignal.LobbyUpdate(LiveLobbySnapshot(isActive = false))
                    )
                }
            }

            "QUEUES_DATA",
            "GET_QUEUES",
            "AVAILABLE_QUEUES",
            "AVAILABLE_QUEUES_RESULT",
            "GET_AVAILABLE_QUEUES_RESULT",
            "QUEUES_UPDATE",
            "GAME_QUEUES_RESULT" -> {
                val httpStatus = json.optInt("statusCode", json.optInt("httpStatus", 0))
                val hasError = (json.has("ok") && !json.optBoolean("ok", true)) || httpStatus >= 400
                if (hasError) {
                    val rawErr = json.optString("error")
                        .ifBlank { json.optString("message") }
                        .ifBlank { json.optJSONObject("data")?.optString("message").orEmpty() }
                        .ifBlank { json.optJSONObject("lcuError")?.optString("message").orEmpty() }
                        .trim()
                    val formatted = when {
                        rawErr.isNotEmpty() && httpStatus >= 400 && !rawErr.contains(httpStatus.toString()) ->
                            "HTTP $httpStatus: $rawErr"
                        rawErr.isNotEmpty() -> rawErr
                        httpStatus >= 400 -> "Aktif oyun modları alınamadı (HTTP $httpStatus)."
                        else -> "İstemciden aktif oyun modları alınamadı."
                    }
                    _incomingSignals.tryEmit(BridgeIncomingSignal.AvailableQueuesError(formatted))
                    emitLog("""{"yon":"WS_GELEN","olay":"AVAILABLE_QUEUES_ERR","hata":"$formatted"}""")
                } else {
                    val parsedQueues = BridgeMessageParser.parseAvailableQueues(json)
                    lastAvailableQueues = parsedQueues
                    _incomingSignals.tryEmit(BridgeIncomingSignal.AvailableQueuesLoaded(parsedQueues))
                    emitLog("""{"yon":"WS_GELEN","olay":"AVAILABLE_QUEUES_LOADED","aktifModSayisi":${parsedQueues.size}}""")
                }
            }

            "FRIENDS_DATA",
            "GET_FRIENDS",
            "GET_FRIENDS_RESULT",
            "FRIENDS_LIST" -> {
                val httpStatus = json.optInt("statusCode", json.optInt("httpStatus", 0))
                val hasError = (json.has("ok") && !json.optBoolean("ok", true)) || httpStatus >= 400
                if (hasError) {
                    val rawErr = json.optString("error")
                        .ifBlank { json.optString("message") }
                        .ifBlank { "Arkadaşlar alınamadı." }
                    emitLog("""{"yon":"WS_GELEN","olay":"FRIENDS_ERR","hata":"$rawErr"}""")
                } else {
                    val friends = BridgeMessageParser.parseFriends(json)
                    _incomingSignals.tryEmit(BridgeIncomingSignal.FriendsLoaded(friends))
                    emitLog("""{"yon":"WS_GELEN","olay":"FRIENDS_LOADED","sayi":${friends.size}}""")
                }
            }

            "INVITE_FRIEND",
            "INVITE_FRIEND_RESULT",
            "INVITE_RESULT" -> {
                val ok = json.optBoolean("ok", true)
                val summonerId = json.optLong("summonerId", json.optLong("toSummonerId", 0L))
                val err = json.optString("error", "Davet gönderilemedi.")
                _incomingSignals.tryEmit(BridgeIncomingSignal.FriendInviteResult(summonerId, ok, if (ok) null else err))
                emitLog("""{"yon":"WS_GELEN","olay":"INVITE_RESULT","summonerId":$summonerId,"ok":$ok}""")
            }

            "GAMEFLOW_UPDATE", "GAMEFLOW_PHASE", "GET_GAMEFLOW_RESULT", "GAMEFLOW_STATE" -> {
                val phase = BridgeMessageParser.extractGameflowPhase(json) ?: "None"
                val queueId = BridgeMessageParser.extractQueueId(json)
                val gf = BridgeIncomingSignal.GameflowUpdate(phase, queueId)
                lastGameflowSignal = gf
                if (phase != "ChampSelect") {
                    lastChampSelectSnapshot = null
                }
                if (phase != "InProgress" && phase != "Reconnect") {
                    lastLiveGameSnapshot = null
                }
                if (phase != "ReadyCheck") {
                    activeMatchFoundSignal = null
                    BridgeForegroundService.cancelMatchFoundAlert(appContext)
                }
                _incomingSignals.tryEmit(gf)
                emitLog("""{"yon":"WS_GELEN","olay":"GAMEFLOW_UPDATE","faz":"$phase"}""")
                if (phase == "InProgress" || phase == "Reconnect") {
                    requestLiveGame()
                }
                if (phase == "Lobby" || phase == "Matchmaking") {
                    if (json.has("lobby")) {
                        val snapshot = BridgeMessageParser.parseLiveLobbySnapshot(json, rawType)
                        lastLobbySnapshot = snapshot
                        _incomingSignals.tryEmit(BridgeIncomingSignal.LobbyUpdate(snapshot))
                    } else if (rawType != "GET_GAMEFLOW_RESULT") {
                        dispatchLcuCommand(LcuCommandContract.getLobby())
                    }
                }
            }

            "LOBBY_UPDATE",
            "LOBBY_STATE",
            "GET_LOBBY_RESULT",
            "LOBBY_DATA",
            "LOBBY_CLOSED",
            "CREATE_LOBBY_RESULT",
            "DISBAND_LOBBY_RESULT",
            "SELECT_ROLES_RESULT" -> {
                val hasExplicitError = (json.has("ok") && !json.optBoolean("ok", true)) ||
                    json.optInt("statusCode", json.optInt("httpStatus", 0)) >= 400
                val statusCode = json.optInt("statusCode", json.optInt("httpStatus", 0))
                val errMsg = json.optString("error")
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optJSONObject("data")?.optString("message").orEmpty() }
                    .ifBlank { json.optJSONObject("lcuError")?.optString("message").orEmpty() }
                    .trim()
                val isNotFoundClosed = statusCode == 404 ||
                    errMsg.contains("not found", ignoreCase = true) ||
                    errMsg.contains("no lobby", ignoreCase = true) ||
                    errMsg.contains("lobi yok", ignoreCase = true)

                if (hasExplicitError && !isNotFoundClosed && rawType != "GET_LOBBY_RESULT") {
                    val formattedErr = when {
                        errMsg.isNotEmpty() && statusCode >= 400 && !errMsg.contains(statusCode.toString()) ->
                            "HTTP $statusCode: $errMsg"
                        errMsg.isNotEmpty() -> errMsg
                        statusCode >= 400 -> "LCU HTTP $statusCode hatası döndü."
                        else -> "LCU lobi komutu başarısız oldu."
                    }
                    _incomingSignals.tryEmit(
                        BridgeIncomingSignal.CommandResult(
                            commandType = rawType,
                            ok = false,
                            errorTr = formattedErr,
                        )
                    )
                    emitLog("""{"yon":"WS_GELEN","olay":"$rawType","ok":false}""")
                } else {
                    val snapshot = BridgeMessageParser.parseLiveLobbySnapshot(json, rawType)
                    lastLobbySnapshot = snapshot
                    _incomingSignals.tryEmit(BridgeIncomingSignal.LobbyUpdate(snapshot))
                    val memberCount = snapshot.slots.count { !it.isEmpty }
                    emitLog("""{"yon":"WS_GELEN","olay":"LOBBY_UPDATE","aktif":${snapshot.isActive},"uyeSayisi":$memberCount}""")
                    if (rawType.endsWith("_RESULT") && !hasExplicitError) {
                        _incomingSignals.tryEmit(
                            BridgeIncomingSignal.CommandResult(commandType = rawType, ok = true)
                        )
                        if (rawType == "CREATE_LOBBY_RESULT" && !snapshot.isActive) {
                            dispatchLcuCommand(LcuCommandContract.getLobby())
                        }
                    }
                }
            }

            "MATCHMAKING_UPDATE",
            "SEARCH_STATE_UPDATE",
            "START_MATCHMAKING_RESULT",
            "CANCEL_MATCHMAKING_RESULT" -> {
                val hasExplicitError = json.has("ok") && !json.optBoolean("ok", true)
                if (hasExplicitError) {
                    val errMsg = json.optString("error")
                        .ifBlank { json.optString("message") }
                        .ifBlank { "Eşleştirme komutu LCU tarafından reddedildi." }
                    _incomingSignals.tryEmit(
                        BridgeIncomingSignal.CommandResult(
                            commandType = rawType,
                            ok = false,
                            errorTr = errMsg,
                        )
                    )
                } else {
                    val payload = json.optJSONObject("data")
                        ?: json.optJSONObject("searchState")
                        ?: json
                    val isSearching = BridgeMessageParser.parseSearchingFlag(payload, rawType)
                    val elapsed = BridgeMessageParser.extractTimeInQueueSeconds(payload)
                    if (isSearching != null) {
                        _incomingSignals.tryEmit(
                            BridgeIncomingSignal.MatchmakingUpdate(
                                isSearching = isSearching,
                                elapsedSeconds = elapsed,
                            )
                        )
                    }
                    if (rawType.endsWith("_RESULT")) {
                        _incomingSignals.tryEmit(
                            BridgeIncomingSignal.CommandResult(commandType = rawType, ok = true)
                        )
                        requestLobbySync()
                    }
                }
            }

            "SET_SUMMONER_SPELLS",
            "SET_SUMMONER_SPELLS_RESULT",
            "APPLY_SPELLS_RESULT",
            "SPELLS_RESULT",
            "APPLY_RUNES",
            "APPLY_RUNES_RESULT",
            "SET_RUNES_RESULT",
            "PERKS_RESULT",
            "COMMAND_RESULT",
            "LCU_COMMAND_RESULT",
            "ACTION_RESULT",
            "ERROR" -> {
                val httpStatus = json.optInt("statusCode", json.optInt("httpStatus", 0))
                val ok = when {
                    rawType == "ERROR" -> false
                    json.has("ok") -> json.optBoolean("ok", true)
                    httpStatus >= 400 -> false
                    else -> true
                }
                val cmdName = json.optString("command")
                    .ifBlank { json.optString("commandType") }
                    .ifBlank { rawType }
                val rawErr = json.optString("error")
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optJSONObject("data")?.optString("message").orEmpty() }
                    .ifBlank { json.optJSONObject("lcuError")?.optString("message").orEmpty() }
                    .trim()
                val formattedErr = when {
                    ok -> null
                    rawErr.isNotEmpty() && httpStatus >= 400 && !rawErr.contains(httpStatus.toString()) ->
                        "HTTP $httpStatus: $rawErr"
                    rawErr.isNotEmpty() -> rawErr
                    httpStatus >= 400 -> "LCU HTTP $httpStatus hatası döndü."
                    else -> "LCU komutu başarısız oldu."
                }
                _incomingSignals.tryEmit(
                    BridgeIncomingSignal.CommandResult(
                        commandType = cmdName,
                        ok = ok,
                        errorTr = formattedErr,
                    )
                )
                emitLog("""{"yon":"WS_GELEN","olay":"$cmdName","ok":$ok}""")
                if (json.has("lobby") || json.optJSONObject("data")?.has("members") == true) {
                    val snapshot = BridgeMessageParser.parseLiveLobbySnapshot(json, rawType)
                    lastLobbySnapshot = snapshot
                    _incomingSignals.tryEmit(BridgeIncomingSignal.LobbyUpdate(snapshot))
                }
            }

            "GET_MATCH_HISTORY_RESULT", "MATCH_HISTORY_DATA" -> {
                val ok = json.optBoolean("ok", true)
                if (!ok) {
                    val err = json.optString("error", "LCU maç geçmişi alınamadı.")
                    _incomingSignals.tryEmit(BridgeIncomingSignal.MatchHistoryError(err))
                    emitLog("""{"yon":"WS_GELEN","olay":"MATCH_HISTORY_ERR","hata":"$err"}""")
                } else {
                    val matchesArray = json.optJSONArray("matches")
                        ?: json.optJSONObject("data")?.optJSONArray("matches")
                        ?: JSONArray()
                    val parsed = BridgeMessageParser.parseBridgeMatchHistory(matchesArray)
                    _incomingSignals.tryEmit(BridgeIncomingSignal.MatchHistoryLoaded(parsed))
                    emitLog("""{"yon":"WS_GELEN","olay":"MATCH_HISTORY_LOADED","kayitSayisi":${parsed.size}}""")
                }
            }

            "MATCH_FOUND" -> {
                val roleStr = json.optString("role").uppercase()
                val role = BridgeMessageParser.mapLcuPositionToRole(roleStr)
                val remaining = json.optInt("remainingSeconds", json.optInt("timeoutSeconds", 12))
                    .coerceIn(3, 30)
                val signal = BridgeIncomingSignal.MatchFound(role, remaining)
                activeMatchFoundSignal = signal
                _incomingSignals.tryEmit(signal)
                if (!isAppInForeground) {
                    BridgeForegroundService.showMatchFoundAlert(
                        context = appContext,
                        roleNameTr = role?.labelTr,
                        remainingSeconds = remaining,
                    )
                }
                emitLog("""{"yon":"WS_GELEN","olay":"MATCH_FOUND","sureSn":$remaining}""")
            }

            "MATCH_FOUND_DISMISSED" -> {
                val reason = json.optString("reason", "CLOSED")
                activeMatchFoundSignal = null
                BridgeForegroundService.cancelMatchFoundAlert(appContext)
                _incomingSignals.tryEmit(BridgeIncomingSignal.MatchFoundDismissed(reason))
                emitLog("""{"yon":"WS_GELEN","olay":"MATCH_FOUND_DISMISSED","neden":"$reason"}""")
            }

            "CHAMP_SELECT_UPDATE" -> {
                val snapshot = BridgeMessageParser.parseLiveChampSelectSnapshot(json)
                lastChampSelectSnapshot = snapshot
                activeMatchFoundSignal = null
                BridgeForegroundService.cancelMatchFoundAlert(appContext)
                _incomingSignals.tryEmit(BridgeIncomingSignal.ChampSelectUpdate(snapshot))
                emitLog("""{"yon":"WS_GELEN","olay":"CHAMP_SELECT_UPDATE","altFaz":"${snapshot.subPhase}","siraBende":${snapshot.isMyTurn},"muttefik":${snapshot.blueTeam.size},"rakip":${snapshot.redTeam.size},"sureSn":${snapshot.timerSeconds}}""")
            }

            "LIVE_GAME_DATA",
            "LIVE_GAME_UPDATE",
            "GET_LIVE_GAME",
            "GET_LIVE_GAME_RESULT",
            "LIVE_CLIENT_DATA",
            "ALL_GAME_DATA",
            "IN_GAME_UPDATE" -> {
                val httpStatus = json.optInt("statusCode", json.optInt("httpStatus", 0))
                val hasError = (json.has("ok") && !json.optBoolean("ok", true)) || httpStatus >= 400
                if (hasError) {
                    val err = json.optString("error")
                        .ifBlank { json.optString("message") }
                        .trim()
                        .ifEmpty { null }
                    _incomingSignals.tryEmit(BridgeIncomingSignal.LiveGameUnavailable(err))
                } else {
                    val parsed = runCatching { LiveGameParser.parse(json) }.getOrNull()
                    if (parsed != null) {
                        lastLiveGameSnapshot = parsed
                        _incomingSignals.tryEmit(BridgeIncomingSignal.LiveGameUpdate(parsed))
                    } else {
                        _incomingSignals.tryEmit(BridgeIncomingSignal.LiveGameUnavailable(null))
                    }
                }
            }

            "MATCH_ENDED" -> {
                lastChampSelectSnapshot = null
                lastLiveGameSnapshot = null
                activeMatchFoundSignal = null
                BridgeForegroundService.cancelMatchFoundAlert(appContext)
                _incomingSignals.tryEmit(BridgeIncomingSignal.MatchEnded)
                emitLog("""{"yon":"WS_GELEN","olay":"MATCH_ENDED"}""")
            }

            else -> {
                val logEntry = JSONObject().apply {
                    put("yon", "WS_GELEN")
                    put("paket", json)
                }.toString()
                emitLog(logEntry)
            }
        }
    }

    private fun registerNetworkCallbackIfNeeded() {
        if (networkCallbackRegistered) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching {
                cm?.registerDefaultNetworkCallback(networkCallback)
                networkCallbackRegistered = true
            }
        }
    }

    private fun unregisterNetworkCallbackIfNeeded() {
        if (!networkCallbackRegistered) return
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        runCatching {
            cm?.unregisterNetworkCallback(networkCallback)
        }
        networkCallbackRegistered = false
    }

    private fun clearCachedLiveState() {
        lastGameflowSignal = null
        lastLobbySnapshot = null
        lastAvailableQueues = null
        lastChampSelectSnapshot = null
        lastLiveGameSnapshot = null
        activeMatchFoundSignal = null
    }

    private fun emitLog(json: String) {
        _eventLogFlow.tryEmit(json)
    }

    private fun cancelHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private fun cancelReconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
    }

    private fun closeSocketQuietly() {
        runCatching { activeWebSocket?.close(1000, "Client closed") }
        activeWebSocket = null
    }

    companion object {
        @Volatile
        private var instance: BridgeConnectionManager? = null

        fun getInstance(context: Context): BridgeConnectionManager {
            return instance ?: synchronized(this) {
                instance ?: BridgeConnectionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
