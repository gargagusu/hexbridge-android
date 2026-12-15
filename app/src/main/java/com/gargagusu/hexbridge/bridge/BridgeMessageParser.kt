package com.gargagusu.hexbridge.bridge

import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSkin
import com.gargagusu.hexbridge.model.DraftSide
import com.gargagusu.hexbridge.model.EndOfGameParticipant
import com.gargagusu.hexbridge.model.LcuAvailableQueue
import com.gargagusu.hexbridge.model.LobbySlot
import com.gargagusu.hexbridge.model.LobbyUiState
import com.gargagusu.hexbridge.model.MatchOutcome
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import com.gargagusu.hexbridge.model.QueueCategory
import com.gargagusu.hexbridge.model.TeamMemberLobbySlot
import org.json.JSONArray
import org.json.JSONObject

/**
 * PC Köprüsünden (WebSocket) gelen ham LCU JSON paketlerini uygulama modellerine dönüştürür.
 */
internal object BridgeMessageParser {

    fun extractGameflowPhase(json: JSONObject): String? {
        val raw = when {
            json.has("phase") && !json.isNull("phase") -> json.optString("phase")
            json.has("gameflowPhase") && !json.isNull("gameflowPhase") -> json.optString("gameflowPhase")
            json.opt("data") is String -> json.optString("data")
            json.optJSONObject("data")?.has("phase") == true -> json.optJSONObject("data")?.optString("phase")
            else -> null
        }
        return raw?.trim()?.trim('"')?.ifEmpty { null }
    }

    fun extractQueueId(json: JSONObject): Int? {
        fun readInt(obj: JSONObject?, key: String): Int? {
            if (obj == null || !obj.has(key) || obj.isNull(key)) return null
            val v = obj.optInt(key, Int.MIN_VALUE)
            return if (v != Int.MIN_VALUE && v >= 0) v else null
        }
        return readInt(json, "queueId")
            ?: readInt(json.optJSONObject("gameConfig"), "queueId")
            ?: readInt(json.optJSONObject("data"), "queueId")
            ?: readInt(json.optJSONObject("data")?.optJSONObject("gameConfig"), "queueId")
            ?: readInt(json.optJSONObject("lobby"), "queueId")
            ?: readInt(json.optJSONObject("lobby")?.optJSONObject("gameConfig"), "queueId")
            ?: readInt(json.optJSONObject("gameData")?.optJSONObject("queue"), "id")
    }

    fun parseSearchingFlag(payload: JSONObject, rawType: String): Boolean? {
        if (payload.has("isSearching") && !payload.isNull("isSearching")) {
            return payload.optBoolean("isSearching")
        }
        val stateStr = payload.optString("searchState")
            .ifBlank { payload.optJSONObject("matchmakingSearchState")?.optString("searchState").orEmpty() }
            .trim()
            .uppercase()
        return when (stateStr) {
            "SEARCHING" -> true
            "INVALID", "CANCELED", "CANCELLED", "NONE", "FOUND", "ERROR" -> false
            else -> when (rawType) {
                "START_MATCHMAKING_RESULT" -> true
                "CANCEL_MATCHMAKING_RESULT" -> false
                else -> null
            }
        }
    }

    fun extractTimeInQueueSeconds(payload: JSONObject): Int? {
        val nested = payload.optJSONObject("matchmakingSearchState") ?: payload
        return when {
            nested.has("timeInQueue") && !nested.isNull("timeInQueue") ->
                nested.optDouble("timeInQueue", 0.0).toInt().coerceAtLeast(0)
            nested.has("elapsedSeconds") && !nested.isNull("elapsedSeconds") ->
                nested.optInt("elapsedSeconds", 0).coerceAtLeast(0)
            else -> null
        }
    }

    fun parseLiveLobbySnapshot(root: JSONObject, rawType: String): LiveLobbySnapshot {
        val eventType = root.optString("eventType").uppercase()
        if (rawType == "LOBBY_CLOSED" ||
            rawType == "DISBAND_LOBBY_RESULT" ||
            eventType == "DELETE"
        ) {
            return LiveLobbySnapshot(isActive = false)
        }
        if ((root.has("active") && !root.optBoolean("active", true)) ||
            (root.has("inLobby") && !root.optBoolean("inLobby", true)) ||
            (root.has("exists") && !root.optBoolean("exists", true)) ||
            (root.has("lobby") && root.isNull("lobby")) ||
            (root.has("data") && root.isNull("data") && !root.has("members") && !root.has("slots"))
        ) {
            return LiveLobbySnapshot(isActive = false)
        }

        val payload = root.optJSONObject("lobby")
            ?: root.optJSONObject("data")
            ?: root

        val queueId = extractQueueId(payload) ?: extractQueueId(root)
        val localMemberObj = payload.optJSONObject("localMember")
            ?: root.optJSONObject("localMember")
        val localSummonerId = localMemberObj?.optLong("summonerId", -1L)?.takeIf { it > 0L }
        val localPuuid = localMemberObj?.optString("puuid")?.trim()?.ifEmpty { null }

        val membersArr = payload.optJSONArray("members")
            ?: payload.optJSONArray("slots")
            ?: root.optJSONArray("members")
            ?: root.optJSONArray("slots")
            ?: JSONArray()

        val slots = parseLiveLobbySlots(
            membersArr = membersArr,
            localSummonerId = localSummonerId,
            localPuuid = localPuuid,
        )
        val occupiedCount = slots.count { !it.isEmpty }

        val isActive = occupiedCount > 0 ||
            localMemberObj != null ||
            (queueId != null && payload.optBoolean("isActive", true) && root.optBoolean("active", true))

        if (!isActive) {
            return LiveLobbySnapshot(isActive = false)
        }

        val localSlot = slots.firstOrNull { it.isLocalPlayer }
        val localPrimary = mapLcuPositionToRole(
            localMemberObj?.optString("firstPositionPreference")
                ?.ifBlank { localMemberObj.optString("primaryRole") }
                ?.ifBlank { payload.optString("firstPositionPreference") }
                ?.ifBlank { payload.optString("primaryRole") }
                ?.uppercase()
                .orEmpty()
        ) ?: localSlot?.primaryRole

        val localSecondary = mapLcuPositionToRole(
            localMemberObj?.optString("secondPositionPreference")
                ?.ifBlank { localMemberObj.optString("secondaryRole") }
                ?.ifBlank { payload.optString("secondPositionPreference") }
                ?.ifBlank { payload.optString("secondaryRole") }
                ?.uppercase()
                .orEmpty()
        ) ?: localSlot?.secondaryRole

        return LiveLobbySnapshot(
            isActive = true,
            queueId = queueId,
            slots = slots,
            localPrimaryRole = localPrimary,
            localSecondaryRole = localSecondary,
            isSearching = parseSearchingFlag(payload, rawType) ?: parseSearchingFlag(root, rawType),
            searchElapsedSeconds = extractTimeInQueueSeconds(payload) ?: extractTimeInQueueSeconds(root),
            gameflowPhase = extractGameflowPhase(payload) ?: extractGameflowPhase(root),
        )
    }

    private fun parseLiveLobbySlots(
        membersArr: JSONArray,
        localSummonerId: Long?,
        localPuuid: String?,
    ): List<LobbySlot> {
        val parsed = mutableListOf<LobbySlot>()
        for (i in 0 until membersArr.length().coerceAtMost(5)) {
            val obj = membersArr.optJSONObject(i) ?: continue
            val rawName = obj.optString("gameName")
                .ifBlank { obj.optString("summonerName") }
                .ifBlank { obj.optString("displayName") }
                .ifBlank { obj.optString("summonerInternalName") }
                .trim()
            if (rawName.isEmpty()) continue
            val rawTag = obj.optString("tagLine").trim()
            val formattedTag = when {
                rawTag.isEmpty() -> null
                rawTag.startsWith("#") -> rawTag
                else -> "#$rawTag"
            }
            val memberSummonerId = obj.optLong("summonerId", -1L).takeIf { it > 0L }
            val memberPuuid = obj.optString("puuid").trim().ifEmpty { null }
            val isHost = obj.optBoolean("isLeader", obj.optBoolean("isHost", false))
            val isLocal = obj.optBoolean("isLocalPlayer", false) ||
                (localSummonerId != null && memberSummonerId == localSummonerId) ||
                (localPuuid != null && memberPuuid.equals(localPuuid, ignoreCase = true))
            val primary = mapLcuPositionToRole(
                obj.optString("firstPositionPreference")
                    .ifBlank { obj.optString("primaryRole") }
                    .uppercase()
            )
            val secondary = mapLcuPositionToRole(
                obj.optString("secondPositionPreference")
                    .ifBlank { obj.optString("secondaryRole") }
                    .uppercase()
            )
            val isReady = if (obj.has("ready")) {
                obj.optBoolean("ready", false)
            } else {
                obj.optBoolean("isReady", true)
            }
            val subtitle = if (isHost) "Lobi Lideri • LCU Canlı" else "Parti Üyesi • LCU Canlı"

            parsed.add(
                LobbySlot(
                    slotIndex = parsed.size,
                    summonerName = rawName,
                    tagLine = formattedTag,
                    titleOrFrameLabelTr = subtitle,
                    isHost = isHost,
                    isLocalPlayer = isLocal,
                    primaryRole = primary,
                    secondaryRole = secondary,
                    isReady = isReady,
                )
            )
        }
        return (0 until 5).map { idx ->
            parsed.getOrNull(idx)?.copy(slotIndex = idx) ?: LobbySlot(slotIndex = idx)
        }
    }

    fun parseLiveChampSelectSnapshot(json: JSONObject): LiveChampSelectSnapshot {
        fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            return buildList {
                for (i in 0 until length()) {
                    val v = optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }

        fun parseTeam(arr: JSONArray?, defaultSide: DraftSide): List<TeamMemberLobbySlot> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sideStr = obj.optString("side", defaultSide.name).uppercase()
                    val side = if (sideStr == "RED") DraftSide.RED else DraftSide.BLUE
                    val roleStr = obj.optString("role")
                        .ifBlank { obj.optString("assignedPosition") }
                        .uppercase()
                    val intent = obj.optString("intentChampionId")
                        .ifBlank { obj.optString("championPickIntent") }
                        .trim()
                        .takeIf { it.isNotEmpty() && it != "0" }
                    val picked = obj.optString("pickedChampionId")
                        .ifBlank { obj.optString("championId") }
                        .trim()
                        .takeIf { it.isNotEmpty() && it != "0" }
                    val isLocal = obj.optBoolean("isLocalPlayer", false)
                    val fallbackName = when {
                        isLocal -> "Sen"
                        defaultSide == DraftSide.BLUE -> "${i + 1}. Takım Arkadaşı"
                        else -> "${i + 1}. Rakip"
                    }
                    val displayName = obj.optString("summonerName")
                        .ifBlank { obj.optString("gameName") }
                        .ifBlank { obj.optString("displayName") }
                        .ifBlank { obj.optString("name") }
                        .trim()
                        .ifEmpty { fallbackName }
                    add(
                        TeamMemberLobbySlot(
                            slotId = obj.optString("slotId", "${defaultSide.name.lowercase()}_$i"),
                            slotIndex = obj.optInt("slotIndex", i),
                            side = side,
                            role = mapLcuPositionToRole(roleStr),
                            summonerName = displayName,
                            isLocalPlayer = isLocal,
                            intentChampionId = intent,
                            pickedChampionId = picked,
                        )
                    )
                }
            }
        }

        val allyTeamArray = json.optJSONArray("blueTeam")
            ?: json.optJSONArray("myTeam")
            ?: json.optJSONArray("allies")
        val enemyTeamArray = json.optJSONArray("redTeam")
            ?: json.optJSONArray("theirTeam")
            ?: json.optJSONArray("enemies")

        val localSpell1 = json.optInt("spell1Id", 0).takeIf { it > 0 }
            ?: json.optJSONObject("localPlayer")?.optInt("spell1Id", 0)?.takeIf { it > 0 }
        val localSpell2 = json.optInt("spell2Id", 0).takeIf { it > 0 }
            ?: json.optJSONObject("localPlayer")?.optInt("spell2Id", 0)?.takeIf { it > 0 }
        val selectedSkinId = json.optInt("selectedSkinId", 0).takeIf { it > 0 }
            ?: json.optJSONObject("localPlayer")?.optInt("selectedSkinId", 0)?.takeIf { it > 0 }

        val availableSkins = parseAvailableSkins(
            json.optJSONArray("availableSkins")
                ?: json.optJSONObject("data")?.optJSONArray("availableSkins")
        )

        return LiveChampSelectSnapshot(
            subPhase = json.optString("subPhase", "PICK").uppercase(),
            timerSeconds = json.optInt("timerSeconds", 20).coerceAtLeast(0),
            myRole = mapLcuPositionToRole(json.optString("myRole").uppercase()),
            isMyTurn = json.optBoolean("isMyTurn", false),
            isChampionLocked = json.optBoolean("isChampionLocked", false),
            lockedChampionId = json.optString("lockedChampionId").trim().ifEmpty { null },
            blueBans = json.optJSONArray("blueBans").toStringList(),
            redBans = json.optJSONArray("redBans").toStringList(),
            blueTeam = parseTeam(allyTeamArray, DraftSide.BLUE),
            redTeam = parseTeam(enemyTeamArray, DraftSide.RED),
            localSpell1Id = localSpell1,
            localSpell2Id = localSpell2,
            availableSkins = availableSkins,
            selectedSkinId = selectedSkinId,
        )
    }

    private fun parseAvailableSkins(arr: JSONArray?): List<ChampionSkin> {
        if (arr == null || arr.length() == 0) return emptyList()
        val dedup = LinkedHashMap<String, ChampionSkin>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val skinId = obj.optInt("skinId", obj.optInt("id", 0)).coerceAtLeast(0)
            val skinNum = if (obj.has("skinNum") && !obj.isNull("skinNum")) {
                obj.optInt("skinNum", 0).coerceAtLeast(0)
            } else if (skinId > 0) {
                skinId % 1000
            } else {
                0
            }
            val isBase = if (obj.has("isBase") && !obj.isNull("isBase")) {
                obj.optBoolean("isBase", skinNum == 0)
            } else {
                skinNum == 0
            }
            val rawName = obj.optString("name").trim()
            val resolvedName = when {
                rawName.isNotEmpty() && !rawName.equals("default", ignoreCase = true) -> rawName
                isBase || skinNum == 0 -> "Varsayılan"
                else -> "Kostüm #$skinNum"
            }
            val dedupKey = if (skinId > 0) "id_$skinId" else "num_$skinNum"
            dedup[dedupKey] = ChampionSkin(
                skinId = skinId,
                skinNum = skinNum,
                name = resolvedName,
                isBase = isBase,
            )
        }
        return dedup.values.sortedWith(
            compareBy<ChampionSkin>(
                { if (it.isBase || it.skinNum == 0) 0 else 1 },
                { it.skinNum },
                { it.skinId },
            )
        )
    }

    fun parseBridgeMatchHistory(matchesArray: JSONArray): List<PostGameMatchRecord> {
        val result = mutableListOf<PostGameMatchRecord>()
        for (i in 0 until matchesArray.length()) {
            val obj = matchesArray.optJSONObject(i) ?: continue
            val participantsArr = obj.optJSONArray("participants") ?: continue
            val participants = mutableListOf<EndOfGameParticipant>()
            for (pIdx in 0 until participantsArr.length()) {
                val pObj = participantsArr.optJSONObject(pIdx) ?: continue
                val itemsArr = pObj.optJSONArray("itemIds")
                val itemIds = buildList {
                    if (itemsArr != null) {
                        for (k in 0 until itemsArr.length()) {
                            val itemId = itemsArr.optInt(k, 0)
                            if (itemId > 0) add(itemId)
                        }
                    }
                }
                val sideStr = pObj.optString("side", "BLUE").uppercase()
                val side = if (sideStr == "RED") DraftSide.RED else DraftSide.BLUE
                val roleStr = pObj.optString("role", "MID").uppercase()
                val role = mapLcuPositionToRole(roleStr) ?: ChampionRole.MID
                val champId = pObj.optString("championId", "Ahri").ifBlank { "Ahri" }
                val champName = pObj.optString("championNameTr", champId).ifBlank { champId }

                participants.add(
                    EndOfGameParticipant(
                        participantId = pObj.optInt("participantId", pIdx + 1),
                        side = side,
                        summonerName = pObj.optString("summonerName", "Sihirdar"),
                        tagLine = pObj.optString("tagLine", ""),
                        championId = champId,
                        championNameTr = champName,
                        role = role,
                        isLocalPlayer = pObj.optBoolean("isLocalPlayer", false),
                        kills = pObj.optInt("kills", 0),
                        deaths = pObj.optInt("deaths", 0),
                        assists = pObj.optInt("assists", 0),
                        damageToChampions = pObj.optInt("damageToChampions", 0),
                        damageTaken = pObj.optInt("damageTaken", 0),
                        cs = pObj.optInt("cs", 0),
                        goldEarned = pObj.optInt("goldEarned", 0),
                        visionScore = pObj.optInt("visionScore", 0),
                        objectiveDamage = pObj.optInt("objectiveDamage", 0),
                        itemIds = itemIds,
                    )
                )
            }

            if (participants.isEmpty()) continue
            val outcomeStr = obj.optString("outcome", "DEFEAT").uppercase()
            val outcome = if (outcomeStr == "VICTORY") MatchOutcome.VICTORY else MatchOutcome.DEFEAT

            result.add(
                PostGameMatchRecord(
                    matchId = obj.optString("matchId", "lcu_$i"),
                    gameModeLabelTr = obj.optString("gameModeLabelTr", "5v5 Maç"),
                    durationSeconds = obj.optInt("durationSeconds", 0).coerceAtLeast(60),
                    outcome = outcome,
                    playedAtLabelTr = obj.optString("playedAtLabelTr", "LCU Geçmişi"),
                    blueTeamObjectivesTr = obj.optString("blueTeamObjectivesTr", "Mavi Takım"),
                    redTeamObjectivesTr = obj.optString("redTeamObjectivesTr", "Kırmızı Takım"),
                    participants = participants,
                )
            )
        }
        return result
    }

    fun parseAvailableQueues(root: JSONObject): List<LcuAvailableQueue> {
        val rawArray = root.optJSONArray("queues")
            ?: root.optJSONArray("availableQueues")
            ?: root.optJSONArray("data")
            ?: root.optJSONObject("data")?.optJSONArray("queues")
            ?: root.optJSONObject("data")?.optJSONArray("availableQueues")
            ?: return emptyList()

        val byId = LinkedHashMap<Int, LcuAvailableQueue>()
        for (i in 0 until rawArray.length()) {
            val obj = rawArray.optJSONObject(i) ?: continue

            val queueId = when {
                obj.has("queueId") && !obj.isNull("queueId") -> obj.optInt("queueId", Int.MIN_VALUE)
                obj.has("id") && !obj.isNull("id") -> obj.optInt("id", Int.MIN_VALUE)
                else -> Int.MIN_VALUE
            }
            if (queueId < 0) continue

            val rawCategory = obj.optString("category").trim()
            val gameMode = obj.optString("gameMode")
                .ifBlank { obj.optJSONObject("gameTypeConfig")?.optString("name").orEmpty() }
                .trim()
                .uppercase()
            val queueType = obj.optString("type").trim().uppercase()
            val isCustom = obj.optBoolean("isCustom", false) ||
                rawCategory.equals("Custom", ignoreCase = true) ||
                gameMode == "CUSTOM" ||
                queueId == 0

            // Yalnızca geçerli pozitif queueId'ler veya isCustom=true (queueId=0) kabul edilir
            if (queueId == 0 && !isCustom) continue

            val availability = obj.optString("queueAvailability")
                .ifBlank { obj.optString("availability") }
                .trim()
            val isExplicitlyUnavailable = when (availability.lowercase()) {
                "platformdisabled", "disabled", "unavailable", "doesntmeetrequirements" -> true
                else -> false
            }
            val isAvailableFlag = (!obj.has("isAvailable") || obj.optBoolean("isAvailable", true)) &&
                (!obj.has("enabled") || obj.optBoolean("enabled", true)) &&
                (!obj.has("isVisible") || obj.optBoolean("isVisible", true))
            val isActive = isAvailableFlag && !isExplicitlyUnavailable
            if (!isActive) continue

            val mapId = obj.optInt("mapId", if (gameMode == "ARAM") 12 else 11)
            val rawName = obj.optString("name")
                .ifBlank { obj.optString("shortName") }
                .ifBlank { obj.optString("description") }
                .trim()
            val shortName = obj.optString("shortName").trim()
            val description = obj.optString("description")
                .ifBlank { obj.optString("detailedDescription") }
                .trim()

            val displayName = rawName.ifBlank { fallbackQueueTitleTr(queueId, gameMode, isCustom) }
            val isRanked = obj.optBoolean("isRanked", false) ||
                queueType.contains("RANKED") ||
                queueId in setOf(420, 440, 1100, 1160)

            val showPositionSelector = if (obj.has("showPositionSelector") && !obj.isNull("showPositionSelector")) {
                obj.optBoolean("showPositionSelector", false)
            } else if (obj.has("requiresRoleSelection") && !obj.isNull("requiresRoleSelection")) {
                obj.optBoolean("requiresRoleSelection", false)
            } else {
                !isCustom && (
                    queueId in LobbyUiState.POSITION_SELECT_QUEUE_IDS ||
                        queueType.contains("NORMAL_DRAFT") ||
                        queueType.contains("RANKED_SOLO") ||
                        queueType.contains("RANKED_FLEX")
                    )
            }

            val maxLobbySize = obj.optInt(
                "maximumParticipantListSize",
                obj.optInt("maxLobbySize", if (gameMode == "CHERRY") 2 else 5),
            ).coerceIn(1, 10)

            val category = classifyQueueCategory(
                queueId = queueId,
                gameMode = gameMode,
                mapId = mapId,
                isCustom = isCustom,
                name = displayName,
            )

            val parsed = LcuAvailableQueue(
                queueId = queueId,
                name = displayName,
                shortName = shortName,
                description = description,
                gameMode = gameMode,
                mapId = mapId,
                isCustom = isCustom,
                isRanked = isRanked,
                isAvailable = true,
                showPositionSelector = showPositionSelector,
                maxLobbySize = maxLobbySize,
                queueAvailability = availability.ifBlank { "Available" },
                category = category,
            )

            // Aynı queueId gelirse daha zengin açıklamaya sahip olanı koru
            val existing = byId[queueId]
            if (existing == null || parsed.description.length > existing.description.length) {
                byId[queueId] = parsed
            }
        }

        return byId.values.sortedWith(
            compareBy<LcuAvailableQueue>(
                { categorySortOrder(it.category) },
                { if (it.isRanked) 0 else 1 },
                { if (it.requiresRoleSelection) 0 else 1 },
                { it.queueId },
                { it.displayTitleTr.lowercase() },
            )
        )
    }

    private fun categorySortOrder(category: QueueCategory): Int = when (category) {
        QueueCategory.SUMMONERS_RIFT -> 0
        QueueCategory.ARAM -> 1
        QueueCategory.OTHER -> 2
        QueueCategory.CUSTOM -> 3
    }

    private fun classifyQueueCategory(
        queueId: Int,
        gameMode: String,
        mapId: Int,
        isCustom: Boolean,
        name: String,
    ): QueueCategory = when {
        isCustom || queueId == 0 || gameMode == "CUSTOM" -> QueueCategory.CUSTOM
        gameMode == "ARAM" || mapId == 12 || name.contains("ARAM", ignoreCase = true) -> QueueCategory.ARAM
        mapId == 11 && gameMode !in setOf("URF", "ARURF", "ULTBOOK", "ONEFORALL", "CHERRY", "TFT", "BRAWL") ->
            QueueCategory.SUMMONERS_RIFT
        else -> QueueCategory.OTHER
    }

    private fun fallbackQueueTitleTr(queueId: Int, gameMode: String, isCustom: Boolean): String = when {
        isCustom || queueId == 0 -> "Özel Lobi"
        queueId == 400 -> "5v5 Sıralı Seçim"
        queueId == 420 -> "Dereceli Tek / Çift"
        queueId == 430 -> "Kapalı Seçim (5v5)"
        queueId == 440 -> "Esnek Dereceli"
        queueId == 450 -> "ARAM"
        queueId == 480 || queueId == 490 -> "Hızlı Oyun"
        queueId == 1700 -> "Arena"
        queueId == 1090 -> "TFT Normal"
        queueId == 1100 -> "TFT Dereceli"
        queueId == 900 || queueId == 1900 -> "URF"
        gameMode.isNotBlank() -> "$gameMode (#$queueId)"
        else -> "Kuyruk #$queueId"
    }

    fun mapLcuPositionToRole(position: String): ChampionRole? = when (position) {
        "TOP" -> ChampionRole.TOP
        "JUNGLE" -> ChampionRole.JUNGLE
        "MIDDLE", "MID" -> ChampionRole.MID
        "BOTTOM", "ADC", "CARRY" -> ChampionRole.ADC
        "UTILITY", "SUPPORT" -> ChampionRole.SUPPORT
        else -> null
    }

    fun parseFriends(root: JSONObject): List<com.gargagusu.hexbridge.model.LcuFriend> {
        val rawArray = root.optJSONArray("friends")
            ?: root.optJSONArray("friendsData")
            ?: root.optJSONArray("data")
            ?: root.optJSONObject("data")?.optJSONArray("friends")
            ?: return emptyList()

        val list = mutableListOf<com.gargagusu.hexbridge.model.LcuFriend>()
        for (i in 0 until rawArray.length()) {
            val obj = rawArray.optJSONObject(i) ?: continue
            val summonerId = obj.optLong("summonerId", obj.optLong("id", -1L))
            val puuid = obj.optString("puuid").trim()
            val gameName = obj.optString("gameName")
                .ifBlank { obj.optString("name") }
                .ifBlank { obj.optString("summonerName") }
                .trim()
            if (gameName.isEmpty() && summonerId <= 0L) continue
            val tagLine = obj.optString("tagLine").trim().removePrefix("#")
            val status = obj.optString("availability")
                .ifBlank { obj.optString("status") }
                .ifBlank { "online" }
                .trim()
            val statusMsg = obj.optString("statusMessage")
                .ifBlank { obj.optString("msg") }
                .trim()
            val iconId = obj.optInt("icon", obj.optInt("profileIconId", 0))

            list.add(
                com.gargagusu.hexbridge.model.LcuFriend(
                    summonerId = summonerId.takeIf { it > 0L } ?: (i + 1000L),
                    puuid = puuid,
                    gameName = gameName,
                    tagLine = tagLine,
                    status = status,
                    statusMessage = statusMsg,
                    iconId = iconId,
                )
            )
        }
        return list.sortedWith(
            compareByDescending<com.gargagusu.hexbridge.model.LcuFriend> { it.isOnline }
                .thenBy { it.gameName.lowercase() }
        )
    }
}
