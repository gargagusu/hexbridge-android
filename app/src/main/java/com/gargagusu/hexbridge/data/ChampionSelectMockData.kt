package com.gargagusu.hexbridge.data

import com.gargagusu.hexbridge.model.ChampionSelectCandidate
import com.gargagusu.hexbridge.model.ChampionSkin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class DDragonVersionResult(
    val version: String,
    val usedFallbackVersion: Boolean,
)

sealed interface DDragonChampionsResult {
    data class Success(
        val version: String,
        val usedFallbackVersion: Boolean,
        val champions: List<ChampionSelectCandidate>,
    ) : DDragonChampionsResult

    data class Error(
        val version: String,
        val usedFallbackVersion: Boolean,
        val message: String,
    ) : DDragonChampionsResult
}

sealed interface DDragonSkinsResult {
    data class Success(val skins: List<ChampionSkin>) : DDragonSkinsResult
    data class Error(val message: String) : DDragonSkinsResult
}

/**
 * Riot Data Dragon resmi uç noktalarından sürüm, tüm şampiyon listesi ve kostüm verilerini çeker.
 * Ağ hatasında sahte şampiyon veya sahte istatistik üretmez; hata durumunu açıkça döner.
 */
object DDragonUrlProvider {
    const val FALLBACK_VERSION = "15.24.1"
    private const val VERSIONS_ENDPOINT = "https://ddragon.leagueoflegends.com/api/versions.json"

    private val skinMemoryCache = ConcurrentHashMap<String, List<ChampionSkin>>()

    fun championIconUrl(championId: String, version: String = FALLBACK_VERSION): String =
        "https://ddragon.leagueoflegends.com/cdn/$version/img/champion/$championId.png"

    fun summonerSpellIconUrl(spellId: String, version: String = FALLBACK_VERSION): String =
        "https://ddragon.leagueoflegends.com/cdn/$version/img/spell/$spellId.png"

    fun itemIconUrl(itemId: Int, version: String = FALLBACK_VERSION): String =
        "https://ddragon.leagueoflegends.com/cdn/$version/img/item/$itemId.png"

    /**
     * İstenen sürümlü splash URL formatı; Riot CDN sürüm bağımsız uç noktasını yedek olarak destekler.
     */
    fun championSplashUrl(championId: String, skinNum: Int, version: String = FALLBACK_VERSION): String =
        "https://ddragon.leagueoflegends.com/cdn/$version/img/champion/splash/${championId}_${skinNum}.jpg"

    fun championSplashFallbackUrl(championId: String, skinNum: Int): String =
        "https://ddragon.leagueoflegends.com/cdn/img/champion/splash/${championId}_${skinNum}.jpg"

    val officialSummonerSpells: List<com.gargagusu.hexbridge.model.SummonerSpellOption> = listOf(
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerFlash", 4, "Sıçra"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerDot", 14, "Tutuştur"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerTeleport", 12, "Işınlan"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerSmite", 11, "Çarp"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerHeal", 7, "Şifa"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerExhaust", 3, "Bitkinlik"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerBarrier", 21, "Bariyer"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerHaste", 6, "Hayalet"),
        com.gargagusu.hexbridge.model.SummonerSpellOption("SummonerBoost", 1, "Arındır"),
    )

    fun findSummonerSpellByLcuId(lcuSpellId: Int?): com.gargagusu.hexbridge.model.SummonerSpellOption? =
        lcuSpellId?.let { id -> officialSummonerSpells.firstOrNull { it.lcuSpellId == id } }

    /**
     * Resmi Riot Data Dragon / LCU rün sayfaları:
     * Her sayfa geçerli `primaryStyleId`, `subStyleId` ve tam 9 elemanlı `selectedPerkIds`
     * (4 ana ağaç + 2 yan ağaç + 3 stat parçası) içerir.
     */
    val officialRunePages: List<com.gargagusu.hexbridge.model.RunePageOption> = listOf(
        com.gargagusu.hexbridge.model.RunePageOption(
            id = "electrocute",
            nameTr = "Elektrik Ver",
            treeTr = "Hakimiyet",
            subTreeTr = "Büyücülük",
            primaryStyleId = 8100,
            subStyleId = 8200,
            selectedPerkIds = listOf(8112, 8143, 8140, 8106, 8226, 8210, 5008, 5008, 5001),
        ),
        com.gargagusu.hexbridge.model.RunePageOption(
            id = "conqueror",
            nameTr = "Yenilmez",
            treeTr = "İsabet",
            subTreeTr = "Azim",
            primaryStyleId = 8000,
            subStyleId = 8400,
            selectedPerkIds = listOf(8010, 9111, 9104, 8014, 8473, 8451, 5005, 5008, 5001),
        ),
        com.gargagusu.hexbridge.model.RunePageOption(
            id = "lethal_tempo",
            nameTr = "Ölümcül Tempo",
            treeTr = "İsabet",
            subTreeTr = "İlham",
            primaryStyleId = 8000,
            subStyleId = 8300,
            selectedPerkIds = listOf(8008, 9111, 9104, 8014, 8304, 8345, 5005, 5008, 5011),
        ),
        com.gargagusu.hexbridge.model.RunePageOption(
            id = "arcane_comet",
            nameTr = "Sihirli Yıldız",
            treeTr = "Büyücülük",
            subTreeTr = "İlham",
            primaryStyleId = 8200,
            subStyleId = 8300,
            selectedPerkIds = listOf(8229, 8226, 8210, 8237, 8345, 8347, 5008, 5008, 5001),
        ),
        com.gargagusu.hexbridge.model.RunePageOption(
            id = "aftershock",
            nameTr = "Artçı Şok",
            treeTr = "Azim",
            subTreeTr = "İlham",
            primaryStyleId = 8400,
            subStyleId = 8300,
            selectedPerkIds = listOf(8439, 8463, 8473, 8451, 8304, 8347, 5007, 5001, 5013),
        ),
        com.gargagusu.hexbridge.model.RunePageOption(
            id = "first_strike",
            nameTr = "İlk Vuruş",
            treeTr = "İlham",
            subTreeTr = "Büyücülük",
            primaryStyleId = 8300,
            subStyleId = 8200,
            selectedPerkIds = listOf(8369, 8304, 8345, 8347, 8226, 8210, 5008, 5008, 5001),
        ),
    )

    fun championListUrl(version: String = FALLBACK_VERSION): String =
        "https://ddragon.leagueoflegends.com/cdn/$version/data/tr_TR/champion.json"

    fun championDetailUrl(championId: String, version: String = FALLBACK_VERSION): String =
        "https://ddragon.leagueoflegends.com/cdn/$version/data/tr_TR/champion/$championId.json"

    /**
     * `versions.json` üzerinden en güncel yama sürümünü alır.
     * Alınamazsa güvenli yedek sürüme (`FALLBACK_VERSION`) döner ve bunu `usedFallbackVersion = true` ile işaretler.
     */
    suspend fun fetchLatestVersionOnce(): DDragonVersionResult = withContext(Dispatchers.IO) {
        val fetched = fetchJsonString(VERSIONS_ENDPOINT).getOrNull()?.let { body ->
            runCatching {
                val versions = JSONArray(body)
                versions.optString(0).takeIf { it.isNotBlank() }
            }.getOrNull()
        }
        if (fetched != null) {
            DDragonVersionResult(version = fetched, usedFallbackVersion = false)
        } else {
            DDragonVersionResult(version = FALLBACK_VERSION, usedFallbackVersion = true)
        }
    }

    /**
     * `https://ddragon.leagueoflegends.com/cdn/{version}/data/tr_TR/champion.json` üzerinden
     * tüm şampiyonları çeker. Ağ hatasında sahte veri üretmeden `Error` döner.
     */
    suspend fun fetchAllChampionsOnce(): DDragonChampionsResult = withContext(Dispatchers.IO) {
        val versionResult = fetchLatestVersionOnce()
        val version = versionResult.version
        val listResponse = fetchJsonString(championListUrl(version))

        val rawBody = listResponse.getOrElse { err ->
            return@withContext DDragonChampionsResult.Error(
                version = version,
                usedFallbackVersion = versionResult.usedFallbackVersion,
                message = err.localizedMessage ?: "Data Dragon sunucusuna bağlanılamadı.",
            )
        }

        runCatching {
            val dataObj = JSONObject(rawBody).getJSONObject("data")
            val keys = dataObj.keys()
            val parsed = mutableListOf<ChampionSelectCandidate>()

            while (keys.hasNext()) {
                val key = keys.next()
                val champObj = dataObj.optJSONObject(key) ?: continue
                val id = champObj.optString("id", key).trim()
                val name = champObj.optString("name", id).trim()
                val tagsArr = champObj.optJSONArray("tags")
                val tags = buildList {
                    if (tagsArr != null) {
                        for (i in 0 until tagsArr.length()) {
                            val tag = tagsArr.optString(i).trim()
                            if (tag.isNotEmpty()) add(tag)
                        }
                    }
                }
                if (id.isNotEmpty()) {
                    parsed.add(
                        ChampionSelectCandidate(
                            championId = id,
                            name = name.ifEmpty { id },
                            tags = tags,
                        )
                    )
                }
            }

            if (parsed.isEmpty()) {
                return@withContext DDragonChampionsResult.Error(
                    version = version,
                    usedFallbackVersion = versionResult.usedFallbackVersion,
                    message = "Data Dragon yanıtında şampiyon kaydı bulunamadı.",
                )
            }

            val trCollator = Collator.getInstance(Locale("tr", "TR"))
            val sorted = parsed.sortedWith { a, b -> trCollator.compare(a.name, b.name) }
            DDragonChampionsResult.Success(
                version = version,
                usedFallbackVersion = versionResult.usedFallbackVersion,
                champions = sorted,
            )
        }.getOrElse { err ->
            DDragonChampionsResult.Error(
                version = version,
                usedFallbackVersion = versionResult.usedFallbackVersion,
                message = err.localizedMessage ?: "Data Dragon şampiyon verisi çözümlenemedi.",
            )
        }
    }

    /**
     * Seçilen şampiyonun kostümlerini `champion/{id}.json` üzerinden çeker ve bellek önbelleğinde saklar.
     * Hata durumunda uydurma kostüm listesi üretmez; açık hata döner.
     */
    suspend fun fetchChampionSkinsOnce(
        version: String,
        championId: String,
        championName: String,
    ): DDragonSkinsResult {
        val cacheKey = "${version}_$championId"
        skinMemoryCache[cacheKey]?.let { cached ->
            return DDragonSkinsResult.Success(cached)
        }

        return withContext(Dispatchers.IO) {
            val detailResponse = fetchJsonString(championDetailUrl(championId, version))
            val rawBody = detailResponse.getOrElse { err ->
                return@withContext DDragonSkinsResult.Error(
                    err.localizedMessage ?: "Kostüm verileri Data Dragon'dan alınamadı.",
                )
            }

            runCatching {
                val champObj = JSONObject(rawBody)
                    .getJSONObject("data")
                    .getJSONObject(championId)
                val skinsArr = champObj.getJSONArray("skins")
                val skins = buildList {
                    for (i in 0 until skinsArr.length()) {
                        val skinObj = skinsArr.optJSONObject(i) ?: continue
                        val num = skinObj.optInt("num", 0)
                        val rawName = skinObj.optString("name", "").trim()
                        val displayName = if (rawName.equals("default", ignoreCase = true) || rawName.isEmpty()) {
                            "Klasik $championName"
                        } else {
                            rawName
                        }
                        add(ChampionSkin(skinNum = num, name = displayName))
                    }
                }
                if (skins.isEmpty()) {
                    DDragonSkinsResult.Error("Bu şampiyon için kostüm kaydı bulunamadı.")
                } else {
                    skinMemoryCache[cacheKey] = skins
                    DDragonSkinsResult.Success(skins)
                }
            }.getOrElse { err ->
                DDragonSkinsResult.Error(
                    err.localizedMessage ?: "Kostüm verisi çözümlenemedi.",
                )
            }
        }
    }

    private fun fetchJsonString(urlString: String): Result<String> = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 8000
        }
        try {
            val code = connection.responseCode
            if (code in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                error("HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }
}
