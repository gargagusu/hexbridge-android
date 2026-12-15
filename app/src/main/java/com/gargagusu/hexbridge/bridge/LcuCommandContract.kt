package com.gargagusu.hexbridge.bridge

import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.LobbyGameMode
import com.gargagusu.hexbridge.model.RunePageOption
import com.gargagusu.hexbridge.model.SummonerSpellOption
import org.json.JSONArray
import org.json.JSONObject

/**
 * PC Köprüsü (LCU Bridge) için standart JSON komut sözleşmesi.
 * Tüm giden komutlar yalnızca gerçek PC Köprüsü WebSocket bağlantısı üzerinden gönderilir.
 */
object LcuCommandContract {

    fun queueIdForMode(mode: LobbyGameMode): Int = when (mode) {
        LobbyGameMode.DRAFT_5V5 -> 400
        LobbyGameMode.RANKED_SOLO_DUO -> 420
        LobbyGameMode.RANKED_FLEX -> 440
    }

    fun lcuPositionName(role: ChampionRole): String = when (role) {
        ChampionRole.TOP -> "TOP"
        ChampionRole.JUNGLE -> "JUNGLE"
        ChampionRole.MID -> "MIDDLE"
        ChampionRole.ADC -> "BOTTOM"
        ChampionRole.SUPPORT -> "UTILITY"
        ChampionRole.ALL -> "FILL"
    }

    fun authHandshake(token: String): String = JSONObject().apply {
        put("type", "AUTH")
        put("token", token)
        put("client", "android-companion")
    }.toString()

    fun ping(timestampMs: Long): String = JSONObject().apply {
        put("type", "PING")
        put("ts", timestampMs)
    }.toString()

    /** PC Köprüsünden canlı `/lol-lobby/v2/lobby` durumunu talep eder. */
    fun getLobby(): String = JSONObject().apply {
        put("type", "GET_LOBBY")
        put("endpoint", "/lol-lobby/v2/lobby")
        put("method", "GET")
    }.toString()

    /** PC Köprüsünden canlı `/lol-gameflow/v1/gameflow-phase` fazını talep eder. */
    fun getGameflow(): String = JSONObject().apply {
        put("type", "GET_GAMEFLOW")
        put("endpoint", "/lol-gameflow/v1/gameflow-phase")
        put("method", "GET")
    }.toString()

    /** PC Köprüsünden LCU'da o an aktif oyun modlarını (`/lol-gameflow/v1/available-queues`) talep eder. */
    fun getAvailableQueues(): String = JSONObject().apply {
        put("type", "GET_AVAILABLE_QUEUES")
        put("endpoint", "/lol-gameflow/v1/available-queues")
        put("fallbackEndpoint", "/lol-game-queues/v1/queues")
        put("method", "GET")
    }.toString()

    /**
     * Seçilen gerçek LCU kuyruğu (`queueId`) için `POST /lol-lobby/v2/lobby` gövdesi oluşturur.
     * Koridor seçimi gerektirmeyen modlarda (ARAM, Arena, Özel Lobi vb.) gereksiz koridor tercihi eklemez.
     */
    fun createLobby(
        queue: com.gargagusu.hexbridge.model.LcuAvailableQueue,
        primaryRole: ChampionRole,
        secondaryRole: ChampionRole,
    ): String = JSONObject().apply {
        put("type", "CREATE_LOBBY")
        put("endpoint", "/lol-lobby/v2/lobby")
        put("method", "POST")
        put("queueId", queue.queueId)
        put("isCustom", queue.isCustom)
        put("requiresRoleSelection", queue.requiresRoleSelection)
        val bodyObj = if (queue.isCustom) {
            JSONObject().apply {
                put("queueId", queue.queueId)
                put("isCustom", true)
                put("customGameLobby", JSONObject().apply {
                    put("lobbyName", queue.displayTitleTr)
                    put("lobbyPassword", "")
                    put("configuration", JSONObject().apply {
                        put("gameMode", queue.gameMode.ifBlank { "CLASSIC" })
                        put("gameMutator", "")
                        put("gameServerRegion", "")
                        put("mapId", queue.mapId.takeIf { it > 0 } ?: 11)
                        put("mutators", JSONObject().apply { put("id", 1) })
                        put("spectatorPolicy", "LobbyAllowed")
                        put("teamSize", queue.maxLobbySize.coerceIn(1, 5))
                    })
                })
            }
        } else {
            JSONObject().apply {
                put("queueId", queue.queueId)
            }
        }
        put("body", bodyObj)
        if (queue.requiresRoleSelection) {
            val primary = lcuPositionName(primaryRole)
            val secondary = lcuPositionName(secondaryRole)
            put("firstPreference", primary)
            put("secondPreference", secondary)
            put("roles", JSONObject().apply {
                put("primary", primary)
                put("secondary", secondary)
            })
        }
    }.toString()

    fun createLobby(
        mode: LobbyGameMode,
        primaryRole: ChampionRole,
        secondaryRole: ChampionRole,
    ): String {
        val queueId = queueIdForMode(mode)
        return createLobby(
            queue = com.gargagusu.hexbridge.model.LcuAvailableQueue(
                queueId = queueId,
                name = mode.labelTr,
                gameMode = "CLASSIC",
                mapId = 11,
                isCustom = false,
                isRanked = mode != LobbyGameMode.DRAFT_5V5,
                isAvailable = true,
                showPositionSelector = true,
                category = com.gargagusu.hexbridge.model.QueueCategory.SUMMONERS_RIFT,
            ),
            primaryRole = primaryRole,
            secondaryRole = secondaryRole,
        )
    }

    fun disbandLobby(): String = JSONObject().apply {
        put("type", "DISBAND_LOBBY")
        put("endpoint", "/lol-lobby/v2/lobby")
        put("method", "DELETE")
    }.toString()

    fun selectRoles(
        primaryRole: ChampionRole,
        secondaryRole: ChampionRole,
    ): String = JSONObject().apply {
        val primary = lcuPositionName(primaryRole)
        val secondary = lcuPositionName(secondaryRole)
        put("type", "SELECT_ROLES")
        put("endpoint", "/lol-lobby/v2/lobby/members/localMember/position-preferences")
        put("method", "PUT")
        put("firstPreference", primary)
        put("secondPreference", secondary)
        put("roles", JSONObject().apply {
            put("primary", primary)
            put("secondary", secondary)
        })
    }.toString()

    fun startMatchmaking(): String = JSONObject().apply {
        put("type", "START_MATCHMAKING")
        put("endpoint", "/lol-lobby/v2/lobby/matchmaking/search")
        put("method", "POST")
    }.toString()

    fun cancelMatchmaking(): String = JSONObject().apply {
        put("type", "CANCEL_MATCHMAKING")
        put("endpoint", "/lol-lobby/v2/lobby/matchmaking/search")
        put("method", "DELETE")
    }.toString()

    fun acceptMatch(): String = JSONObject().apply {
        put("type", "ACCEPT_MATCH")
        put("endpoint", "/lol-matchmaking/v1/ready-check/accept")
        put("method", "POST")
    }.toString()

    fun declineMatch(): String = JSONObject().apply {
        put("type", "DECLINE_MATCH")
        put("endpoint", "/lol-matchmaking/v1/ready-check/decline")
        put("method", "POST")
    }.toString()

    fun banChampion(championId: String): String = JSONObject().apply {
        put("type", "BAN_CHAMPION")
        put("championId", championId)
    }.toString()

    fun pickChampion(championId: String, lockIn: Boolean): String = JSONObject().apply {
        put("type", "PICK_CHAMPION")
        put("championId", championId)
        put("lockIn", lockIn)
    }.toString()

    /**
     * LCU Sihirdar Büyüleri (D / F) aktarımı:
     * `PATCH /lol-champ-select/v1/session/my-selection`
     * Gövde: `{"spell1Id": Int, "spell2Id": Int}` (kesinlikle tamsayı, asla eşit olamaz).
     */
    fun setSummonerSpells(
        spell1: SummonerSpellOption,
        spell2: SummonerSpellOption,
    ): String {
        val spell1IdInt: Int = spell1.lcuSpellId
        val spell2IdInt: Int = spell2.lcuSpellId
        require(spell1IdInt != spell2IdInt) {
            "İki sihirdar büyüsü aynı ID olamaz (spell1Id=$spell1IdInt, spell2Id=$spell2IdInt)."
        }
        return JSONObject().apply {
            val bodyObj = JSONObject().apply {
                put("spell1Id", spell1IdInt)
                put("spell2Id", spell2IdInt)
            }
            put("type", "SET_SUMMONER_SPELLS")
            put("endpoint", "/lol-champ-select/v1/session/my-selection")
            put("method", "PATCH")
            put("spell1Id", spell1IdInt)
            put("spell2Id", spell2IdInt)
            put("body", bodyObj)
        }.toString()
    }

    /**
     * LCU Rün Sayfası (Perks) aktarımı:
     * 1) `GET /lol-perks/v1/pages` ile mevcut sayfaları kontrol et;
     *    `isEditable: true` ve `isDeletable: true` eski özel sayfayı
     *    `DELETE /lol-perks/v1/pages/{id}` ile sil (veya `PUT /lol-perks/v1/pages/{id}` ile güncelle).
     * 2) `POST /lol-perks/v1/pages` ile geçerli `name`, `primaryStyleId`, `subStyleId`,
     *    tam 9 elemanlı `selectedPerkIds` (4 ana + 2 yan + 3 stat parçası) ve `current: true` gönder.
     * 3) Dönen sayfa ID'si ile `PUT /lol-perks/v1/currentpage` çağrısı yaparak sayfayı aktifleştir.
     */
    fun applyRunes(runePage: RunePageOption): String {
        val perkIdsArray = JSONArray().apply {
            runePage.selectedPerkIds.take(9).forEach { put(it) }
        }
        val pageName = "HexBridge: ${runePage.nameTr}"
        val postBody = JSONObject().apply {
            put("name", pageName)
            put("primaryStyleId", runePage.primaryStyleId)
            put("subStyleId", runePage.subStyleId)
            put("selectedPerkIds", perkIdsArray)
            put("current", true)
        }
        val lcuSequence = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("step", 1)
                    put("method", "GET")
                    put("endpoint", "/lol-perks/v1/pages")
                    put("deleteMethod", "DELETE")
                    put("deleteEndpointTemplate", "/lol-perks/v1/pages/{id}")
                    put("updateMethod", "PUT")
                    put("updateEndpointTemplate", "/lol-perks/v1/pages/{id}")
                    put("requireIsEditable", true)
                    put("requireIsDeletable", true)
                }
            )
            put(
                JSONObject().apply {
                    put("step", 2)
                    put("method", "POST")
                    put("endpoint", "/lol-perks/v1/pages")
                    put("body", JSONObject(postBody.toString()))
                }
            )
            put(
                JSONObject().apply {
                    put("step", 3)
                    put("method", "PUT")
                    put("endpoint", "/lol-perks/v1/currentpage")
                    put("useCreatedPageId", true)
                }
            )
        }

        return JSONObject().apply {
            put("type", "APPLY_RUNES")
            put("endpoint", "/lol-perks/v1/pages")
            put("method", "POST")
            put("lcuSteps", lcuSequence)
            put("perkPage", JSONObject(postBody.toString()).apply {
                put("presetId", runePage.id)
                put("tree", runePage.treeTr)
                put("subTree", runePage.subTreeTr)
            })
            put("body", postBody)
        }.toString()
    }

    fun selectSkin(championId: String, skinId: Int, skinNum: Int): String = JSONObject().apply {
        put("type", "SELECT_SKIN")
        put("championId", championId)
        put("skinId", skinId)
        put("skinNum", skinNum)
    }.toString()

    fun getMatchHistory(count: Int = 10): String = JSONObject().apply {
        put("type", "GET_MATCH_HISTORY")
        put("count", count.coerceIn(1, 20))
    }.toString()

    fun getQueues(): String = JSONObject().apply {
        put("type", "GET_QUEUES")
        put("endpoint", "/lol-gameflow/v1/available-queues")
        put("method", "GET")
    }.toString()

    fun getFriends(): String = JSONObject().apply {
        put("type", "GET_FRIENDS")
        put("endpoint", "/lol-chat/v1/friends")
        put("method", "GET")
    }.toString()

    fun inviteFriend(toSummonerId: Long): String = JSONObject().apply {
        put("type", "INVITE_FRIEND")
        put("endpoint", "/lol-lobby/v2/lobby/invitations")
        put("method", "POST")
        put("toSummonerId", toSummonerId)
        put("body", JSONArray().apply {
            put(JSONObject().apply {
                put("summonerId", toSummonerId)
            })
        })
    }.toString()

    /** PC Köprüsünden Port 2999 (`/liveclientdata/allgamedata`) canlı oyun verisini ister. */
    fun getLiveGame(): String = JSONObject().apply {
        put("type", "GET_LIVE_GAME")
        put("endpoint", "https://127.0.0.1:2999/liveclientdata/allgamedata")
        put("port", 2999)
        put("method", "GET")
    }.toString()
}
