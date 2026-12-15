package com.gargagusu.hexbridge.bridge

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * UI katmanı için ince PC Köprü (LCU Bridge) ViewModel cephesi.
 *
 * Gerçek WebSocket bağlantısı, heartbeat, otomatik yeniden bağlanma ve LCU olay işleme
 * uygulama yaşam döngüsüne bağlı [BridgeConnectionManager] üzerinde çalışır; böylece
 * uygulama arka plana atıldığında veya Activity yeniden oluşturulduğunda bağlantı kopmaz.
 */
class LcuBridgeViewModel(application: Application) : AndroidViewModel(application) {

    private val manager: BridgeConnectionManager =
        BridgeConnectionManager.getInstance(application.applicationContext)

    val uiState: StateFlow<BridgeUiState> = manager.uiState
    val eventLogFlow: SharedFlow<String> = manager.eventLogFlow
    val incomingSignals: SharedFlow<BridgeIncomingSignal> = manager.incomingSignals

    fun setAppForegroundState(inForeground: Boolean) {
        manager.setAppForegroundState(inForeground)
    }

    fun replayCachedStateToUi() {
        manager.replayCachedStateToUi()
    }

    fun updateManualInputs(url: String, token: String) {
        manager.updateManualInputs(url, token)
    }

    fun onQrScanned(rawQrValue: String): Boolean =
        manager.onQrScanned(rawQrValue)

    fun connect(rawUrl: String, rawToken: String) {
        manager.connect(rawUrl, rawToken)
    }

    fun disconnect() {
        manager.disconnect()
    }

    fun hasSavedCredentials(): Boolean =
        manager.hasSavedCredentials()

    fun attemptStartupAutoConnect(): Boolean =
        manager.attemptStartupAutoConnect()

    fun shutdownForExit() {
        manager.shutdownBridgeCleanly(stopForegroundService = true)
    }

    fun requestMatchHistory(count: Int = 10): Boolean =
        manager.requestMatchHistory(count)

    fun requestQueues(): Boolean =
        manager.requestQueues()

    fun requestAvailableQueues(): Boolean =
        manager.requestQueues()

    fun requestFriends(): Boolean =
        manager.requestFriends()

    fun inviteFriend(summonerId: Long): Boolean =
        manager.inviteFriend(summonerId)

    fun requestLiveGame(): Boolean =
        manager.requestLiveGame()

    fun requestLobbySync(): Boolean =
        manager.requestLobbySync()

    fun dispatchLobbyCommand(commandJson: String): Boolean =
        manager.dispatchLobbyCommand(commandJson)

    fun dispatchLcuCommand(commandJson: String): Boolean =
        manager.dispatchLcuCommand(commandJson)

    fun setKeepScreenOn(enabled: Boolean) {
        manager.setKeepScreenOn(enabled)
    }

    fun setForegroundServiceEnabled(enabled: Boolean) {
        manager.setForegroundServiceEnabled(enabled)
    }
}
