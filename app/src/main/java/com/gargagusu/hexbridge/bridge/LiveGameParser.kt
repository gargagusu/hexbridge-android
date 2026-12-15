package com.gargagusu.hexbridge.bridge

import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.model.LiveGamePlayer
import com.gargagusu.hexbridge.model.LiveGameSnapshot
import com.gargagusu.hexbridge.model.LiveTeamObjectives
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Riot Live Client Data API (Port 2999 — `/liveclientdata/allgamedata`) veya
 * PC Köprüsü tarafından sarılmış canlı maç JSON paketlerini sıfır çökme garantisiyle ayrıştırır.
 */
internal object LiveGameParser {

    fun parse(root: JSONObject): LiveGameSnapshot? {
        val payload = root.optJSONObject("data")
            ?: root.optJSONObject("liveGame")
            ?: root.optJSONObject("game")
            ?: root.optJSONObject("allGameData")
            ?: root

        val allPlayersArr = payload.optJSONArray("allPlayers")
            ?: payload.optJSONArray("players")
            ?: root.optJSONArray("allPlayers")
            ?: root.optJSONArray("players")

        val activePlayerObj = payload.optJSONObject("activePlayer")
            ?: root.optJSONObject("activePlayer")

        val gameDataObj = payload.optJSONObject("gameData")
            ?: root.optJSONObject("gameData")

        // Geçerli veri yoksa null dön -> UI güvenli bekleme durumunu gösterir
        if (allPlayersArr == null && activePlayerObj == null && gameDataObj == null) {
            return null
        }

        val gameTimeSeconds = when {
            gameDataObj != null && gameDataObj.has("gameTime") ->
                gameDataObj.optDouble("gameTime", 0.0).roundToInt().coerceAtLeast(0)
            payload.has("gameTime") ->
                payload.optDouble("gameTime", 0.0).roundToInt().coerceAtLeast(0)
            payload.has("gameTimeSeconds") ->
                payload.optInt("gameTimeSeconds", 0).coerceAtLeast(0)
            else -> 0
        }

        val gameMode = gameDataObj?.optString("gameMode")
            ?.ifBlank { payload.optString("gameMode") }
            ?.trim()
            ?.ifEmpty { "CLASSIC" }
            ?: "CLASSIC"

        val mapName = mapFriendlyNameTr(
            rawMapName = gameDataObj?.optString("mapName")
                ?.ifBlank { payload.optString("mapName") }
                ?.trim()
                .orEmpty(),
            gameMode = gameMode,
        )

        val activeRiotIdGameName = activePlayerObj?.optString("riotIdGameName").orEmpty().trim()
        val activeRiotId = activePlayerObj?.optString("riotId").orEmpty().trim()
        val activeSummonerName = activePlayerObj?.optString("summonerName").orEmpty().trim()
        val activePlayerName = activeRiotIdGameName
            .ifBlank { activeSummonerName }
            .ifBlank { activeRiotId.substringBefore("#") }

        val activeLevel = activePlayerObj?.optInt("level", 1)?.coerceAtLeast(1) ?: 1
        val activeGold = activePlayerObj?.optDouble("currentGold", 0.0)?.roundToInt()?.coerceAtLeast(0) ?: 0

        val parsedPlayers = parsePlayers(
            playersArr = allPlayersArr,
            activeNames = setOf(activeSummonerName, activeRiotIdGameName, activeRiotId)
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toSet(),
        )

        if (parsedPlayers.isEmpty() && gameTimeSeconds <= 0 && activePlayerObj == null) {
            return null
        }

        val nameToSide = buildNameToSideMap(parsedPlayers)
        val eventsArr = payload.optJSONObject("events")?.optJSONArray("Events")
            ?: payload.optJSONArray("events")
            ?: root.optJSONObject("events")?.optJSONArray("Events")
            ?: JSONArray()

        val (blueObj, redObj) = computeObjectives(
            players = parsedPlayers,
            eventsArr = eventsArr,
            nameToSide = nameToSide,
            payload = payload,
        )

        val localFromList = parsedPlayers.firstOrNull { it.isLocalPlayer }
        val resolvedLevel = if (activeLevel > 1) activeLevel else (localFromList?.level ?: activeLevel)

        return LiveGameSnapshot(
            gameMode = gameMode,
            mapName = mapName,
            gameTimeSeconds = gameTimeSeconds,
            activePlayerName = activePlayerName.ifBlank { localFromList?.displayName.orEmpty() },
            activePlayerLevel = resolvedLevel,
            activePlayerCurrentGold = activeGold,
            blueObjectives = blueObj,
            redObjectives = redObj,
            players = parsedPlayers,
            receivedAtMs = System.currentTimeMillis(),
        )
    }

    private fun parsePlayers(
        playersArr: JSONArray?,
        activeNames: Set<String>,
    ): List<LiveGamePlayer> {
        if (playersArr == null) return emptyList()
        val result = mutableListOf<LiveGamePlayer>()
        for (i in 0 until playersArr.length().coerceAtMost(10)) {
            val obj = playersArr.optJSONObject(i) ?: continue
            val summonerName = obj.optString("summonerName").trim()
            val riotIdGameName = obj.optString("riotIdGameName").trim()
            val riotId = obj.optString("riotId").trim()
            val championName = obj.optString("championName")
                .ifBlank { obj.optString("champion") }
                .trim()
                .ifEmpty { "Şampiyon" }

            val rawChampName = obj.optString("rawChampionName").trim()
            val championDDragonId = normalizeChampionDDragonId(
                rawChampionName = rawChampName,
                displayChampionName = championName,
            )

            val teamStr = obj.optString("team", obj.optString("side", "ORDER")).trim().uppercase()
            val side = when (teamStr) {
                "CHAOS", "RED", "200" -> DraftSide.RED
                else -> DraftSide.BLUE
            }

            val scoresObj = obj.optJSONObject("scores")
            val kills = scoresObj?.optInt("kills", 0) ?: obj.optInt("kills", 0)
            val deaths = scoresObj?.optInt("deaths", 0) ?: obj.optInt("deaths", 0)
            val assists = scoresObj?.optInt("assists", 0) ?: obj.optInt("assists", 0)
            val cs = scoresObj?.optInt("creepScore", 0) ?: obj.optInt("cs", 0)

            val isDead = obj.optBoolean("isDead", false)
            val respawnRaw = obj.optDouble("respawnTimer", 0.0)
            val respawnSeconds = if (respawnRaw > 0.05) ceil(respawnRaw).toInt() else 0

            val level = obj.optInt("level", 1).coerceAtLeast(1)
            val position = obj.optString("position").trim().uppercase()

            val itemsArr = obj.optJSONArray("items")
            val itemIds = mutableListOf<Int>()
            val itemNames = mutableListOf<String>()
            if (itemsArr != null) {
                for (k in 0 until itemsArr.length()) {
                    val itemObj = itemsArr.optJSONObject(k)
                    if (itemObj != null) {
                        val id = itemObj.optInt("itemID", itemObj.optInt("itemId", itemObj.optInt("id", 0)))
                        val name = itemObj.optString("displayName").ifBlank { itemObj.optString("name") }.trim()
                        if (id > 0) itemIds.add(id)
                        if (name.isNotEmpty()) itemNames.add(name)
                    } else {
                        val id = itemsArr.optInt(k, 0)
                        if (id > 0) itemIds.add(id)
                    }
                }
            }

            val playerKeys = listOf(summonerName, riotIdGameName, riotId)
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
            val isLocal = obj.optBoolean("isLocalPlayer", false) ||
                playerKeys.any { it in activeNames }

            result.add(
                LiveGamePlayer(
                    summonerName = summonerName,
                    riotIdGameName = riotIdGameName.ifBlank { riotId.substringBefore("#") },
                    championName = championName,
                    championDDragonId = championDDragonId,
                    side = side,
                    position = position,
                    level = level,
                    kills = kills.coerceAtLeast(0),
                    deaths = deaths.coerceAtLeast(0),
                    assists = assists.coerceAtLeast(0),
                    creepScore = cs.coerceAtLeast(0),
                    isDead = isDead || respawnSeconds > 0,
                    respawnTimerSeconds = respawnSeconds,
                    isLocalPlayer = isLocal,
                    itemIds = itemIds,
                    itemNames = itemNames,
                )
            )
        }
        return result
    }

    private fun buildNameToSideMap(players: List<LiveGamePlayer>): Map<String, DraftSide> {
        val map = mutableMapOf<String, DraftSide>()
        players.forEach { p ->
            listOf(p.summonerName, p.riotIdGameName, p.displayName)
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .forEach { key -> map[key] = p.side }
        }
        return map
    }

    private fun computeObjectives(
        players: List<LiveGamePlayer>,
        eventsArr: JSONArray,
        nameToSide: Map<String, DraftSide>,
        payload: JSONObject,
    ): Pair<LiveTeamObjectives, LiveTeamObjectives> {
        val blueKills = players.filter { it.side == DraftSide.BLUE }.sumOf { it.kills }
        val redKills = players.filter { it.side == DraftSide.RED }.sumOf { it.kills }

        var blueDragons = 0
        var redDragons = 0
        var blueBarons = 0
        var redBarons = 0
        var blueHeralds = 0
        var redHeralds = 0
        var blueTurrets = 0
        var redTurrets = 0

        for (i in 0 until eventsArr.length()) {
            val ev = eventsArr.optJSONObject(i) ?: continue
            val evName = ev.optString("EventName").ifBlank { ev.optString("eventName") }.trim()
            val killer = ev.optString("KillerName").ifBlank { ev.optString("killerName") }.trim().lowercase()
            val killerSide = nameToSide[killer] ?: nameToSide[killer.substringBefore("#")]

            when (evName) {
                "DragonKill" -> {
                    if (killerSide == DraftSide.BLUE) blueDragons++
                    else if (killerSide == DraftSide.RED) redDragons++
                }
                "BaronKill" -> {
                    if (killerSide == DraftSide.BLUE) blueBarons++
                    else if (killerSide == DraftSide.RED) redBarons++
                }
                "HeraldKill" -> {
                    if (killerSide == DraftSide.BLUE) blueHeralds++
                    else if (killerSide == DraftSide.RED) redHeralds++
                }
                "TurretKilled" -> {
                    val turretName = ev.optString("TurretKilled").uppercase()
                    when {
                        turretName.contains("_T2_") || killerSide == DraftSide.BLUE -> blueTurrets++
                        turretName.contains("_T1_") || killerSide == DraftSide.RED -> redTurrets++
                    }
                }
            }
        }

        // Eğer köprü hazır özet nesnesi gönderdiyse yedek olarak oku
        val objectivesObj = payload.optJSONObject("objectives")
        if (objectivesObj != null && eventsArr.length() == 0) {
            objectivesObj.optJSONObject("blue")?.let { b ->
                blueDragons = b.optInt("dragons", blueDragons)
                blueBarons = b.optInt("barons", blueBarons)
                blueHeralds = b.optInt("heralds", blueHeralds)
                blueTurrets = b.optInt("turrets", blueTurrets)
            }
            objectivesObj.optJSONObject("red")?.let { r ->
                redDragons = r.optInt("dragons", redDragons)
                redBarons = r.optInt("barons", redBarons)
                redHeralds = r.optInt("heralds", redHeralds)
                redTurrets = r.optInt("turrets", redTurrets)
            }
        }

        return Pair(
            LiveTeamObjectives(
                totalKills = blueKills,
                dragons = blueDragons,
                barons = blueBarons,
                heralds = blueHeralds,
                turrets = blueTurrets,
            ),
            LiveTeamObjectives(
                totalKills = redKills,
                dragons = redDragons,
                barons = redBarons,
                heralds = redHeralds,
                turrets = redTurrets,
            ),
        )
    }

    /**
     * Port 2999 `rawChampionName` (`game_character_displayname_AurelionSol`) veya
     * `championName` (`Lee Sin`, `Kai'Sa`, `Wukong`) değerini resmi Data Dragon anahtarına dönüştürür.
     */
    internal fun normalizeChampionDDragonId(
        rawChampionName: String,
        displayChampionName: String,
    ): String {
        val fromRaw = rawChampionName
            .substringAfterLast("_", missingDelimiterValue = "")
            .trim()
        val candidate = if (fromRaw.isNotEmpty()) fromRaw else displayChampionName.trim()
        val lower = candidate.lowercase()
        SPECIAL_DDRAGON_IDS[lower]?.let { return it }

        val cleaned = candidate.replace("[^A-Za-z0-9]".toRegex(), "")
        SPECIAL_DDRAGON_IDS[cleaned.lowercase()]?.let { return it }
        return cleaned.ifEmpty { "Ahri" }
    }

    private fun mapFriendlyNameTr(rawMapName: String, gameMode: String): String = when {
        gameMode.equals("ARAM", ignoreCase = true) || rawMapName.contains("Map12", ignoreCase = true) ->
            "Sonsuz Uçurum (ARAM)"
        gameMode.equals("CHERRY", ignoreCase = true) || rawMapName.contains("Map30", ignoreCase = true) ->
            "Arena"
        rawMapName.contains("Map11", ignoreCase = true) || gameMode.equals("CLASSIC", ignoreCase = true) ->
            "Sihirdar Vadisi"
        rawMapName.isNotBlank() -> rawMapName
        else -> gameMode
    }

    private val SPECIAL_DDRAGON_IDS = mapOf(
        "wukong" to "MonkeyKing",
        "monkeyking" to "MonkeyKing",
        "cho'gath" to "Chogath",
        "chogath" to "Chogath",
        "kai'sa" to "Kaisa",
        "kaisa" to "Kaisa",
        "kha'zix" to "Khazix",
        "khazix" to "Khazix",
        "kog'maw" to "KogMaw",
        "kogmaw" to "KogMaw",
        "vel'koz" to "Velkoz",
        "velkoz" to "Velkoz",
        "rek'sai" to "RekSai",
        "reksai" to "RekSai",
        "bel'veth" to "Belveth",
        "belveth" to "Belveth",
        "k'sante" to "KSante",
        "ksante" to "KSante",
        "leblanc" to "Leblanc",
        "dr. mundo" to "DrMundo",
        "drmundo" to "DrMundo",
        "nunu & willump" to "Nunu",
        "nunu ve willump" to "Nunu",
        "nunu" to "Nunu",
        "renata glasc" to "Renata",
        "renataglasc" to "Renata",
        "jarvan iv" to "JarvanIV",
        "lee sin" to "LeeSin",
        "master yi" to "MasterYi",
        "miss fortune" to "MissFortune",
        "tahm kench" to "TahmKench",
        "twisted fate" to "TwistedFate",
        "xin zhao" to "XinZhao",
        "aurelion sol" to "AurelionSol",
    )
}
