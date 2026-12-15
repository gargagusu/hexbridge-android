package com.gargagusu.hexbridge.model

/**
 * Riot Live Client Data API (Port 2999 — `/liveclientdata/allgamedata`)
 * üzerinden gelen anlık oyun içi oyuncu kaydı.
 */
data class LiveGamePlayer(
    val summonerName: String,
    val riotIdGameName: String = "",
    val championName: String,
    val championDDragonId: String,
    val side: DraftSide,
    val position: String = "",
    val level: Int = 1,
    val kills: Int = 0,
    val deaths: Int = 0,
    val assists: Int = 0,
    val creepScore: Int = 0,
    val isDead: Boolean = false,
    val respawnTimerSeconds: Int = 0,
    val isLocalPlayer: Boolean = false,
    val itemIds: List<Int> = emptyList(),
    val itemNames: List<String> = emptyList(),
) {
    val displayName: String
        get() = riotIdGameName.ifBlank { summonerName }.ifBlank { championName }

    val kdaText: String
        get() = "$kills/$deaths/$assists"

    val kdaRatioText: String
        get() {
            val ratio = (kills + assists).toDouble() / deaths.coerceAtLeast(1).toDouble()
            return String.format(java.util.Locale.US, "%.1f", ratio)
        }

    fun csPerMinute(gameTimeSeconds: Int): Double {
        if (gameTimeSeconds < 30) return 0.0
        return creepScore.toDouble() / (gameTimeSeconds.toDouble() / 60.0)
    }
}

data class LiveTeamObjectives(
    val totalKills: Int = 0,
    val dragons: Int = 0,
    val barons: Int = 0,
    val heralds: Int = 0,
    val turrets: Int = 0,
)

/**
 * Port 2999 `/liveclientdata/allgamedata` anlık görüntüsü.
 */
data class LiveGameSnapshot(
    val gameMode: String = "CLASSIC",
    val mapName: String = "Sihirdar Vadisi",
    val gameTimeSeconds: Int = 0,
    val activePlayerName: String = "",
    val activePlayerLevel: Int = 1,
    val activePlayerCurrentGold: Int = 0,
    val blueObjectives: LiveTeamObjectives = LiveTeamObjectives(),
    val redObjectives: LiveTeamObjectives = LiveTeamObjectives(),
    val players: List<LiveGamePlayer> = emptyList(),
    val receivedAtMs: Long = System.currentTimeMillis(),
) {
    val formattedGameTime: String
        get() {
            val mins = (gameTimeSeconds.coerceAtLeast(0)) / 60
            val secs = (gameTimeSeconds.coerceAtLeast(0)) % 60
            return "%02d:%02d".format(mins, secs)
        }

    val bluePlayers: List<LiveGamePlayer>
        get() = players.filter { it.side == DraftSide.BLUE }

    val redPlayers: List<LiveGamePlayer>
        get() = players.filter { it.side == DraftSide.RED }

    val localPlayer: LiveGamePlayer?
        get() = players.firstOrNull { it.isLocalPlayer }
            ?: players.firstOrNull {
                activePlayerName.isNotBlank() &&
                    (it.summonerName.equals(activePlayerName, ignoreCase = true) ||
                        it.riotIdGameName.equals(activePlayerName, ignoreCase = true))
            }

    val enemySide: DraftSide
        get() = when (localPlayer?.side) {
            DraftSide.RED -> DraftSide.BLUE
            else -> DraftSide.RED
        }

    val enemyPlayers: List<LiveGamePlayer>
        get() = players.filter { it.side == enemySide }
}

enum class EnemyThreatCategory(val labelTr: String) {
    AD("Fiziksel (AD)"),
    AP("Büyü (AP)"),
    HEALING("Şifa / Can Çalma"),
    TANK("Tank / Yüksek Can"),
}

data class CounterItemSuggestion(
    val itemId: Int,
    val itemNameTr: String,
    val statTagTr: String,
    val reasonTr: String,
    val category: EnemyThreatCategory,
)

data class EnemyThreatReport(
    val adScore: Int = 0,
    val apScore: Int = 0,
    val healingScore: Int = 0,
    val tankScore: Int = 0,
    val adPercent: Int = 50,
    val apPercent: Int = 50,
    val summaryTr: String = "",
    val primaryThreatPlayerName: String? = null,
    val primaryThreatChampionName: String? = null,
    val recommendations: List<CounterItemSuggestion> = emptyList(),
)

data class LiveGameUiState(
    val isInProgress: Boolean = false,
    val lcuGameflowPhase: String = "None",
    val isBridgeConnected: Boolean = false,
    val snapshot: LiveGameSnapshot? = null,
    val threatReport: EnemyThreatReport? = null,
    val ddragonVersion: String = "15.24.1",
    val statusNoticeTr: String? = null,
    val isRefreshing: Boolean = false,
) {
    val hasLiveData: Boolean
        get() = snapshot != null && snapshot.players.isNotEmpty()
}
