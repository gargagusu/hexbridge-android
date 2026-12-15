package com.gargagusu.hexbridge.bridge

import android.net.Uri
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSkin
import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.model.LobbySlot
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import com.gargagusu.hexbridge.model.TeamMemberLobbySlot
import org.json.JSONObject

enum class BridgeConnectionState(val labelTr: String) {
    DISCONNECTED("PC Köprüsü Bağlı Değil"),
    CONNECTING("Bağlanıyor…"),
    BRIDGE_CONNECTED("PC Köprü Bağlı"),
    LCU_ACTIVE("LCU Aktif"),
    RECONNECTING("Yeniden Bağlanıyor…"),
}

data class QrBridgePayload(
    val url: String,
    val token: String = "",
)

data class LiveChampSelectSnapshot(
    val subPhase: String, // "BAN", "PICK", "FINALIZATION"
    val timerSeconds: Int,
    val myRole: ChampionRole?,
    val isMyTurn: Boolean,
    val isChampionLocked: Boolean,
    val lockedChampionId: String?,
    val blueBans: List<String>,
    val redBans: List<String>,
    val blueTeam: List<TeamMemberLobbySlot>,
    val redTeam: List<TeamMemberLobbySlot>,
    val localSpell1Id: Int? = null,
    val localSpell2Id: Int? = null,
    val availableSkins: List<ChampionSkin> = emptyList(),
    val selectedSkinId: Int? = null,
)

data class LiveLobbySnapshot(
    val isActive: Boolean,
    val queueId: Int? = null,
    val slots: List<LobbySlot> = emptyList(),
    val localPrimaryRole: ChampionRole? = null,
    val localSecondaryRole: ChampionRole? = null,
    val isSearching: Boolean? = null,
    val searchElapsedSeconds: Int? = null,
    val gameflowPhase: String? = null,
)

sealed interface BridgeIncomingSignal {
    data class GameflowUpdate(val phase: String, val queueId: Int? = null) : BridgeIncomingSignal
    data class LobbyUpdate(val snapshot: LiveLobbySnapshot) : BridgeIncomingSignal
    data class MatchmakingUpdate(val isSearching: Boolean, val elapsedSeconds: Int? = null) : BridgeIncomingSignal
    data class CommandResult(
        val commandType: String,
        val ok: Boolean,
        val errorTr: String? = null,
    ) : BridgeIncomingSignal
    data class MatchFound(val role: ChampionRole?, val timeoutSeconds: Int) : BridgeIncomingSignal
    data class MatchFoundDismissed(val reason: String) : BridgeIncomingSignal
    data class ChampSelectUpdate(val snapshot: LiveChampSelectSnapshot) : BridgeIncomingSignal
    data object MatchEnded : BridgeIncomingSignal
    data class LcuConnectionChanged(val connected: Boolean) : BridgeIncomingSignal
    data class AvailableQueuesLoaded(
        val queues: List<com.gargagusu.hexbridge.model.LcuAvailableQueue>,
    ) : BridgeIncomingSignal
    data class AvailableQueuesError(val errorTr: String) : BridgeIncomingSignal
    data class MatchHistoryLoaded(val matches: List<PostGameMatchRecord>) : BridgeIncomingSignal
    data class MatchHistoryError(val errorTr: String) : BridgeIncomingSignal
    data class FriendsLoaded(val friends: List<com.gargagusu.hexbridge.model.LcuFriend>) : BridgeIncomingSignal
    data class FriendInviteResult(val summonerId: Long, val ok: Boolean, val errorTr: String?) : BridgeIncomingSignal
    data class LiveGameUpdate(val snapshot: com.gargagusu.hexbridge.model.LiveGameSnapshot) : BridgeIncomingSignal
    data class LiveGameUnavailable(val reasonTr: String? = null) : BridgeIncomingSignal
}

data class BridgeUiState(
    val connectionState: BridgeConnectionState = BridgeConnectionState.DISCONNECTED,
    val bridgeUrl: String = DEFAULT_BRIDGE_URL,
    val sessionToken: String = "",
    val lastPingLatencyMs: Long? = null,
    val reconnectAttempt: Int = 0,
    val lastErrorTr: String? = null,
    val keepScreenOnEnabled: Boolean = true,
    val foregroundServiceEnabled: Boolean = true,
) {
    val isWebSocketConnected: Boolean
        get() = connectionState == BridgeConnectionState.BRIDGE_CONNECTED ||
            connectionState == BridgeConnectionState.LCU_ACTIVE

    val isLcuActive: Boolean
        get() = connectionState == BridgeConnectionState.LCU_ACTIVE

    val isConnectingOrReconnecting: Boolean
        get() = connectionState == BridgeConnectionState.CONNECTING ||
            connectionState == BridgeConnectionState.RECONNECTING

    companion object {
        const val DEFAULT_BRIDGE_URL = "ws://192.168.1.35:8765"
    }
}

/**
 * QR kod içeriğini güvenli biçimde ayrıştırır.
 * Desteklenen formatlar:
 * 1) JSON: {"url":"ws://192.168.1.35:8765","token":"abc123"}
 * 2) URI: hexbridge://connect?url=ws://192.168.1.35:8765&token=abc123
 * 3) Düz WebSocket adresi: ws://192.168.1.35:8765 veya wss://...
 */
fun parseQrBridgePayload(rawQr: String): QrBridgePayload? {
    val trimmed = rawQr.trim()
    if (trimmed.isEmpty()) return null

    // 1. JSON formatı
    if (trimmed.startsWith("{")) {
        return runCatching {
            val json = JSONObject(trimmed)
            val rawUrl = json.optString("url")
                .ifBlank { json.optString("wsUrl") }
                .ifBlank { json.optString("bridgeUrl") }
                .trim()
            val token = json.optString("token")
                .ifBlank { json.optString("sessionToken") }
                .trim()
            if (isValidWebSocketUrl(rawUrl)) QrBridgePayload(rawUrl, token) else null
        }.getOrNull()
    }

    // 2. Doğrudan ws:// veya wss:// URL (sorgu parametresinde ?token=... olabilir)
    if (isValidWebSocketUrl(trimmed)) {
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
        val tokenParam = uri?.getQueryParameter("token").orEmpty().trim()
        return QrBridgePayload(url = trimmed, token = tokenParam)
    }

    // 3. Özel şema: hexbridge://connect?url=ws://...&token=...
    return runCatching {
        val uri = Uri.parse(trimmed)
        val nestedUrl = uri.getQueryParameter("url").orEmpty().trim()
        val token = uri.getQueryParameter("token").orEmpty().trim()
        if (isValidWebSocketUrl(nestedUrl)) QrBridgePayload(nestedUrl, token) else null
    }.getOrNull()
}

fun isValidWebSocketUrl(url: String): Boolean {
    val normalized = url.trim().lowercase()
    return (normalized.startsWith("ws://") || normalized.startsWith("wss://")) &&
        normalized.length > 7
}
