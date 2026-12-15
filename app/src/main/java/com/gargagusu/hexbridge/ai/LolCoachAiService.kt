package com.gargagusu.hexbridge.ai

import com.gargagusu.hexbridge.model.AiCoachAnalysis
import com.gargagusu.hexbridge.model.ChampionSelectPhase
import com.gargagusu.hexbridge.model.ChampionSelectUiState
import com.gargagusu.hexbridge.model.LobbyUiState
import com.gargagusu.hexbridge.model.PostGameMatchRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private const val COACH_TEMPERATURE = 0.3

const val MSG_MISSING_API_KEY = "Koçluk için önce API anahtarı girmelisiniz"
const val MSG_WAITING_FOR_LCU_DATA = "Analiz için aktif bir lobi, şampiyon seçimi veya maç verisi bekleniyor"

class MissingApiKeyException : IllegalStateException(MSG_MISSING_API_KEY)
class MissingLcuDataException : IllegalStateException(MSG_WAITING_FOR_LCU_DATA)

class AiHttpException(
    val httpCode: Int,
    val rawMessage: String,
) : IOException(formatHttpErrorTr(httpCode, rawMessage))

data class LiveCoachResponse(
    val phaseLabelTr: String,
    val responseText: String,
    val modelUsed: String,
)

/**
 * Kullanıcının cihazda kaydettiği API ayarlarını (Google Gemini, OpenAI, DeepSeek, OpenRouter)
 * kullanarak gerçek LCU JSON verileriyle koçluk analizi üreten REST istemcisi.
 * Gömülü anahtar veya sahte yanıt kullanmaz; `temperature: 0.3` ile gerçek API çağrısı yapar.
 */
class LolCoachAiService(
    private val configProvider: () -> AiApiConfig,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build(),
) {

    private val coachSystemInstruction =
        "Sen yüksek elolu, analitik bir Sihirdar Vadisi MOBA koçusun. " +
            "Yalnızca sana JSON formatında iletilen gerçek LCU verilerine " +
            "(seçili rol, oyun modu, takım kompozisyonları, rakip seçimler, yasaklamalar veya " +
            "maç sonu KDA, minyon, görüş skoru, hasar ve altın verileri) dayanarak analiz yap. " +
            "Veri paketinde olmayan bir bilgiyi kesinlikle uydurma veya tahmin etme; eksik veri varsa o alanı atla. " +
            "Yanıtlarını kısa, doğrudan ve uygulanabilir Türkçe maddeler halinde ver."

    /**
     * Girilen sağlayıcı, model ve API anahtarıyla ilgili REST endpoint'ine gerçek bir "Merhaba"
     * test isteği atar ve gerçek başarı / HTTP hata kodunu döndürür.
     */
    suspend fun testConnection(config: AiApiConfig): AiConnectionTestState = withContext(Dispatchers.IO) {
        val cleanKey = config.apiKey.trim()
        val cleanModel = config.modelName.trim().ifBlank { config.provider.defaultModel }
        if (cleanKey.isBlank()) {
            return@withContext AiConnectionTestState.Error(
                httpCode = null,
                messageTr = MSG_MISSING_API_KEY,
            )
        }

        val effectiveConfig = config.copy(modelName = cleanModel, apiKey = cleanKey)
        try {
            val reply = executeChatRequest(
                config = effectiveConfig,
                systemInstruction = "Kısa ve net yanıt ver.",
                userPrompt = "Merhaba",
                expectJson = false,
                maxTokens = 48,
            )
            val preview = reply.trim().replace("\n", " ").take(80)
            val detail = if (preview.isNotEmpty()) {
                "${config.provider.displayName} ($cleanModel) yanıt verdi: \"$preview\""
            } else {
                "${config.provider.displayName} ($cleanModel) bağlantısı doğrulandı."
            }
            AiConnectionTestState.Success(detailTr = detail)
        } catch (e: AiHttpException) {
            AiConnectionTestState.Error(
                httpCode = e.httpCode,
                messageTr = formatHttpErrorTr(e.httpCode, e.rawMessage),
            )
        } catch (e: UnknownHostException) {
            AiConnectionTestState.Error(
                httpCode = null,
                messageTr = "Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edin.",
            )
        } catch (e: SocketTimeoutException) {
            AiConnectionTestState.Error(
                httpCode = null,
                messageTr = "İstek zaman aşımına uğradı. Lütfen tekrar deneyin.",
            )
        } catch (e: Exception) {
            AiConnectionTestState.Error(
                httpCode = null,
                messageTr = e.localizedMessage ?: "Bağlantı testi başarısız oldu.",
            )
        }
    }

    /**
     * Aktif Lobi veya Şampiyon Seçimi (ChampSelect) LCU verisini JSON olarak göndererek
     * 3 başlıklı Türkçe koçluk analizi üretir.
     */
    suspend fun analyzeLiveLobbyOrChampSelect(
        isBridgeConnected: Boolean,
        lobbyState: LobbyUiState,
        champSelectState: ChampionSelectUiState,
    ): LiveCoachResponse = withContext(Dispatchers.IO) {
        val config = requireConfiguredConfig()

        val hasChampSelectData = champSelectState.phase != ChampionSelectPhase.IDLE &&
            (champSelectState.blueTeam.isNotEmpty() ||
                champSelectState.redTeam.isNotEmpty() ||
                champSelectState.myRole != null ||
                champSelectState.blueBans.isNotEmpty() ||
                champSelectState.redBans.isNotEmpty())

        val hasLobbyData = lobbyState.isLobbyActive && lobbyState.occupiedSlotCount > 0

        if (!isBridgeConnected || (!hasChampSelectData && !hasLobbyData)) {
            throw MissingLcuDataException()
        }

        val (phaseLabelTr, lcuJson) = if (hasChampSelectData) {
            "Şampiyon Seçimi (ChampSelect)" to buildChampSelectLcuJson(champSelectState, lobbyState)
        } else {
            "Lobi (Lobby)" to buildLobbyLcuJson(lobbyState)
        }

        val userPrompt = buildString {
            appendLine("Aşağıda LCU istemcisinden alınan gerçek JSON veri paketi yer alıyor:")
            appendLine(lcuJson.toString(2))
            appendLine()
            appendLine("Bu gerçek LCU verisine göre yanıtını yalnızca aşağıdaki 3 başlıkta, kısa ve uygulanabilir Türkçe maddeler halinde yaz (veride olmayan bilgiyi uydurma, eksik alanları atla):")
            appendLine("1) Kompozisyon & Hasar Dengesi (AD/AP dağılımı, tank/engage ihtiyacı)")
            appendLine("2) Şampiyon / Eşleşme Önerisi (kullanıcının rolüne ve rakip seçimlere göre 2-3 net öneri)")
            appendLine("3) İlk 5 Dakika Koridor Planı")
        }

        val reply = executeChatRequest(
            config = config,
            systemInstruction = coachSystemInstruction,
            userPrompt = userPrompt,
            expectJson = false,
            maxTokens = 1024,
        )

        if (reply.isBlank()) {
            throw IllegalStateException("Yapay Zekâ sağlayıcısı boş yanıt döndürdü.")
        }

        LiveCoachResponse(
            phaseLabelTr = phaseLabelTr,
            responseText = reply.trim(),
            modelUsed = "${config.provider.displayName} • ${config.modelName}",
        )
    }

    /**
     * Maç Sonu (EndOfGame) veya Geçmiş Maç LCU verisini JSON olarak göndererek
     * 1) Performans Özeti, 2) En Kritik 2 Gelişim Noktası, 3) Sonraki Maç İçin Tek Ölçülebilir Hedef
     * formatında koçluk analizi üretir.
     */
    suspend fun analyzeMatch(match: PostGameMatchRecord): AiCoachAnalysis = withContext(Dispatchers.IO) {
        val config = requireConfiguredConfig()
        if (match.participants.isEmpty()) {
            throw MissingLcuDataException()
        }

        val matchJson = buildPostGameLcuJson(match)
        val prompt = buildString {
            appendLine("Aşağıda LCU istemcisinden alınan gerçek maç sonu / geçmiş maç JSON veri paketi yer alıyor:")
            appendLine(matchJson.toString(2))
            appendLine()
            appendLine(
                """
                Bu gerçek LCU JSON verisine dayanarak SADECE geçerli bir JSON nesnesi döndür (ek açıklama veya markdown bloğu ekleme, veride olmayan bilgiyi uydurma):
                {
                  "headlineTr": "Maç performansını tek cümlede özetleyen net Türkçe başlık",
                  "performanceSummary": [
                    "1) Performans Özeti maddesi — KDA, CS/dk, görüş skoru ve hasar payına sayısal atıf"
                  ],
                  "criticalImprovements": [
                    "En kritik 1. gelişim noktası (sayısal veriye dayalı)",
                    "En kritik 2. gelişim noktası (sayısal veriye dayalı)"
                  ],
                  "nextMatchGoal": "3) Sonraki Maç İçin Tek Ölçülebilir Hedef"
                }
                """.trimIndent()
            )
        }

        val rawResponse = executeChatRequest(
            config = config,
            systemInstruction = coachSystemInstruction,
            userPrompt = prompt,
            expectJson = true,
            maxTokens = 1024,
        )

        if (rawResponse.isBlank()) {
            throw IllegalStateException("HexBridge Yapay Zekâ Koçu boş yanıt döndürdü.")
        }

        val modelLabel = "${config.provider.displayName} • ${config.modelName}"
        val cleanedJson = extractJsonObject(rawResponse)
        val parsed = runCatching { JSONObject(cleanedJson) }.getOrNull()

        if (parsed == null) {
            return@withContext AiCoachAnalysis(
                headlineTr = "Maç Analizi Hazır",
                strengths = emptyList(),
                improvements = emptyList(),
                nextMatchTip = "",
                modelUsed = modelLabel,
                rawTextFallback = rawResponse.trim(),
            )
        }

        val headline = parsed.optString("headlineTr").trim().ifEmpty {
            "Maç Performans Analizi"
        }
        val summaryList = readStringArray(parsed, "performanceSummary")
            .ifEmpty { readStringArray(parsed, "strengths") }
        val improvementList = readStringArray(parsed, "criticalImprovements")
            .ifEmpty { readStringArray(parsed, "improvements") }
            .take(3)
        val nextGoal = parsed.optString("nextMatchGoal").trim()
            .ifEmpty { parsed.optString("nextMatchTip").trim() }

        AiCoachAnalysis(
            headlineTr = headline,
            strengths = summaryList,
            improvements = improvementList,
            nextMatchTip = nextGoal,
            modelUsed = modelLabel,
            rawTextFallback = if (summaryList.isEmpty() && improvementList.isEmpty() && nextGoal.isEmpty()) {
                rawResponse.trim()
            } else {
                null
            },
        )
    }

    /**
     * "Koça Soru Sor" için seçili maç JSON bağlamıyla kullanıcının yapılandırdığı sağlayıcıya soru sorar.
     */
    suspend fun askCoachQuestionStream(
        match: PostGameMatchRecord,
        question: String,
        onDeltaAccumulated: (String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val config = requireConfiguredConfig()
        if (match.participants.isEmpty()) {
            throw MissingLcuDataException()
        }

        val matchJson = buildPostGameLcuJson(match)
        val prompt = buildString {
            appendLine("Gerçek LCU maç verisi (JSON):")
            appendLine(matchJson.toString(2))
            appendLine()
            appendLine("Oyuncunun koça sorusu: $question")
            appendLine("Yalnızca yukarıdaki JSON verilerine dayanarak kısa, doğrudan ve uygulanabilir Türkçe maddeler halinde yanıt ver.")
        }

        val reply = executeChatRequest(
            config = config,
            systemInstruction = coachSystemInstruction,
            userPrompt = prompt,
            expectJson = false,
            maxTokens = 768,
        )
        if (reply.isNotBlank()) {
            onDeltaAccumulated(reply)
        }
        reply
    }

    private fun requireConfiguredConfig(): AiApiConfig {
        val cfg = configProvider()
        val cleanKey = cfg.apiKey.trim()
        val cleanModel = cfg.modelName.trim().ifBlank { cfg.provider.defaultModel }
        if (cleanKey.isBlank()) {
            throw MissingApiKeyException()
        }
        return cfg.copy(modelName = cleanModel, apiKey = cleanKey)
    }

    private fun executeChatRequest(
        config: AiApiConfig,
        systemInstruction: String,
        userPrompt: String,
        expectJson: Boolean,
        maxTokens: Int,
    ): String {
        return when (config.provider) {
            AiProvider.GEMINI -> executeGeminiRequest(
                config = config,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt,
                expectJson = expectJson,
                maxTokens = maxTokens,
            )
            AiProvider.OPENAI,
            AiProvider.DEEPSEEK,
            AiProvider.OPENROUTER -> executeOpenAiCompatibleRequest(
                config = config,
                systemInstruction = systemInstruction,
                userPrompt = userPrompt,
                expectJson = expectJson,
                maxTokens = maxTokens,
            )
        }
    }

    private fun executeGeminiRequest(
        config: AiApiConfig,
        systemInstruction: String,
        userPrompt: String,
        expectJson: Boolean,
        maxTokens: Int,
    ): String {
        val encodedModel = URLEncoder.encode(config.modelName, "UTF-8")
        val encodedKey = URLEncoder.encode(config.apiKey, "UTF-8")
        val url = "${config.provider.chatEndpoint}/$encodedModel:generateContent?key=$encodedKey"

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction)),
                ),
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt))),
                ),
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", COACH_TEMPERATURE)
                    put("maxOutputTokens", maxTokens)
                    if (expectJson) {
                        put("responseMimeType", "application/json")
                    }
                },
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AiHttpException(
                    httpCode = response.code,
                    rawMessage = parseApiErrorMessage(responseBody),
                )
            }
            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val text = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (text.isNotEmpty()) sb.append(text)
                }
            }
            return sb.toString().trim()
        }
    }

    private fun executeOpenAiCompatibleRequest(
        config: AiApiConfig,
        systemInstruction: String,
        userPrompt: String,
        expectJson: Boolean,
        maxTokens: Int,
    ): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemInstruction))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", config.modelName)
            put("messages", messages)
            put("temperature", COACH_TEMPERATURE)
            put("max_tokens", maxTokens)
            if (expectJson && config.provider != AiProvider.OPENROUTER) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
        }

        val requestBuilder = Request.Builder()
            .url(config.provider.chatEndpoint)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer ${config.apiKey}")

        if (config.provider == AiProvider.OPENROUTER) {
            requestBuilder
                .header("HTTP-Referer", "https://hexbridge.local")
                .header("X-Title", "HexBridge Android")
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AiHttpException(
                    httpCode = response.code,
                    rawMessage = parseApiErrorMessage(responseBody),
                )
            }
            val root = JSONObject(responseBody)
            val choices = root.optJSONArray("choices")
            val firstChoice = choices?.optJSONObject(0)
            val message = firstChoice?.optJSONObject("message")
            return message?.optString("content").orEmpty().trim()
        }
    }

    private fun buildLobbyLcuJson(lobby: LobbyUiState): JSONObject {
        val membersArray = JSONArray()
        lobby.slots.filter { !it.isEmpty }.forEach { slot ->
            membersArray.put(
                JSONObject().apply {
                    slot.summonerName?.let { put("summonerName", it) }
                    put("isLocalPlayer", slot.isLocalPlayer)
                    put("isHost", slot.isHost)
                    put("isReady", slot.isReady)
                    slot.primaryRole?.let { put("primaryRole", it.labelTr) }
                    slot.secondaryRole?.let { put("secondaryRole", it.labelTr) }
                }
            )
        }

        return JSONObject().apply {
            put("phase", if (lobby.isSearchingMatch) "Matchmaking" else "Lobby")
            lobby.liveQueueId?.let { put("queueId", it) }
            put("gameMode", lobby.liveQueueExtraLabelTr ?: lobby.gameMode.labelTr)
            put(
                "localSelectedRoles",
                JSONObject()
                    .put("primary", lobby.primaryRole.labelTr)
                    .put("secondary", lobby.secondaryRole.labelTr),
            )
            put("partyMembers", membersArray)
        }
    }

    private fun buildChampSelectLcuJson(
        cs: ChampionSelectUiState,
        lobby: LobbyUiState,
    ): JSONObject {
        val blueTeamArr = JSONArray()
        cs.blueTeam.forEach { slot ->
            blueTeamArr.put(
                JSONObject().apply {
                    put("isLocalPlayer", slot.isLocalPlayer)
                    slot.role?.let { put("role", it.labelTr) }
                    slot.pickedChampionId?.takeIf { it.isNotBlank() }?.let { put("pickedChampion", it) }
                    slot.intentChampionId?.takeIf { it.isNotBlank() }?.let { put("intentChampion", it) }
                }
            )
        }

        val redTeamArr = JSONArray()
        cs.redTeam.forEach { slot ->
            redTeamArr.put(
                JSONObject().apply {
                    slot.role?.let { put("role", it.labelTr) }
                    slot.pickedChampionId?.takeIf { it.isNotBlank() }?.let { put("pickedChampion", it) }
                    slot.intentChampionId?.takeIf { it.isNotBlank() }?.let { put("intentChampion", it) }
                }
            )
        }

        return JSONObject().apply {
            put("phase", "ChampSelect")
            put("subPhase", cs.phase.labelTr)
            put("gameMode", lobby.liveQueueExtraLabelTr ?: lobby.gameMode.labelTr)
            cs.myRole?.let { put("localAssignedRole", it.labelTr) }
            if (cs.blueBans.isNotEmpty()) put("blueBans", JSONArray(cs.blueBans))
            if (cs.redBans.isNotEmpty()) put("redBans", JSONArray(cs.redBans))
            if (blueTeamArr.length() > 0) put("allyOrBlueTeam", blueTeamArr)
            if (redTeamArr.length() > 0) put("enemyOrRedTeam", redTeamArr)
        }
    }

    private fun buildPostGameLcuJson(match: PostGameMatchRecord): JSONObject {
        val player = match.localPlayer
        val opponent = match.participants.firstOrNull {
            it.side != player.side && it.role == player.role
        }

        val localJson = JSONObject().apply {
            put("champion", player.championNameTr)
            put("role", player.role.labelTr)
            put("side", player.side.labelTr)
            put("kills", player.kills)
            put("deaths", player.deaths)
            put("assists", player.assists)
            put("kdaRatio", String.format(Locale.US, "%.2f", player.kdaRatio).toDouble())
            put("cs", player.cs)
            put("csPerMinute", String.format(Locale.US, "%.2f", match.localCsPerMinute).toDouble())
            put("visionScore", player.visionScore)
            put("damageToChampions", player.damageToChampions)
            put("damageSharePercent", String.format(Locale.US, "%.1f", match.localDamageSharePercent).toDouble())
            put("damageTaken", player.damageTaken)
            put("goldEarned", player.goldEarned)
            put("objectiveDamage", player.objectiveDamage)
        }

        val participantsArr = JSONArray()
        match.participants.forEach { p ->
            participantsArr.put(
                JSONObject().apply {
                    put("side", p.side.labelTr)
                    put("champion", p.championNameTr)
                    put("role", p.role.labelTr)
                    put("isLocalPlayer", p.isLocalPlayer)
                    put("kda", p.kdaText)
                    put("cs", p.cs)
                    put("visionScore", p.visionScore)
                    put("damageToChampions", p.damageToChampions)
                    put("goldEarned", p.goldEarned)
                }
            )
        }

        return JSONObject().apply {
            put("phase", "EndOfGame")
            put("outcome", match.outcome.labelTr)
            put("gameMode", match.gameModeLabelTr)
            put("durationSeconds", match.durationSeconds)
            put("durationFormatted", match.formattedDuration)
            if (match.blueTeamObjectivesTr.isNotBlank()) put("blueObjectives", match.blueTeamObjectivesTr)
            if (match.redTeamObjectivesTr.isNotBlank()) put("redObjectives", match.redTeamObjectivesTr)
            put("localPlayer", localJson)
            if (opponent != null) {
                put(
                    "laneOpponent",
                    JSONObject().apply {
                        put("champion", opponent.championNameTr)
                        put("kda", opponent.kdaText)
                        put("cs", opponent.cs)
                        put("visionScore", opponent.visionScore)
                        put("damageToChampions", opponent.damageToChampions)
                        put("goldEarned", opponent.goldEarned)
                    },
                )
            }
            put("participants", participantsArr)
        }
    }

    private fun readStringArray(obj: JSONObject, key: String): List<String> {
        val arr = obj.optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun parseApiErrorMessage(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        return runCatching {
            val root = JSONObject(rawBody)
            val errObj = root.optJSONObject("error")
            when {
                errObj != null -> errObj.optString("message").ifBlank { errObj.optString("status") }
                root.has("message") -> root.optString("message")
                else -> rawBody.take(180)
            }
        }.getOrDefault(rawBody.take(180)).trim()
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) {
            trimmed.substring(start, end + 1)
        } else {
            trimmed
        }
    }
}

internal fun formatHttpErrorTr(httpCode: Int, serverDetail: String): String {
    val label = when (httpCode) {
        400 -> "HTTP 400 — Geçersiz İstek veya Model Adı"
        401 -> "HTTP 401 — Geçersiz API Anahtarı"
        402 -> "HTTP 402 — Bakiye / Kredi Yetersiz"
        403 -> "HTTP 403 — Erişim Yetkisi Reddedildi"
        404 -> "HTTP 404 — Model veya Uç Nokta Bulunamadı"
        429 -> "HTTP 429 — Kota Dolu veya İstek Limiti Aşıldı"
        in 500..599 -> "HTTP $httpCode — Sağlayıcı Sunucu Hatası"
        else -> "HTTP $httpCode — API Hatası"
    }
    val conciseDetail = serverDetail.trim().take(160)
    return if (conciseDetail.isNotEmpty()) "$label ($conciseDetail)" else label
}
