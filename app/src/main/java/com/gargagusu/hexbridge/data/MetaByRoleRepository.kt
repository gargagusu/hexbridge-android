package com.gargagusu.hexbridge.data

import android.content.res.AssetManager
import com.gargagusu.hexbridge.model.ChampionRole
import com.gargagusu.hexbridge.model.ChampionSelectCandidate
import org.json.JSONObject

/**
 * Role göre öne çıkan meta şampiyon listelerini `assets/metaByRole.json` dosyasından okur.
 * Ayrıca Data Dragon şampiyon etiketleriyle (tags) rol filtreleme yardımcı fonksiyonunu sağlar.
 */
object MetaByRoleRepository {

    private const val META_ASSET_FILE = "metaByRole.json"

    private val defaultMetaByRole: Map<ChampionRole, List<String>> = mapOf(
        ChampionRole.TOP to listOf("Aatrox", "Darius", "Garen", "Jax", "Camille", "Mordekaiser", "Renekton", "Fiora"),
        ChampionRole.JUNGLE to listOf("Viego", "LeeSin", "Amumu", "JarvanIV", "Vi", "Graves", "Khazix", "Nocturne"),
        ChampionRole.MID to listOf("Ahri", "Orianna", "Yasuo", "Zed", "Syndra", "Viktor", "Lux", "Akali"),
        ChampionRole.ADC to listOf("Jinx", "Caitlyn", "Ezreal", "Kaisa", "MissFortune", "Ashe", "Lucian", "Jhin"),
        ChampionRole.SUPPORT to listOf("Thresh", "Nautilus", "Lulu", "Nami", "Leona", "Karma", "Braum", "Janna"),
    )

    fun loadMetaByRole(assets: AssetManager?): Map<ChampionRole, List<String>> {
        if (assets == null) return defaultMetaByRole
        return runCatching {
            val rawJson = assets.open(META_ASSET_FILE).bufferedReader().use { it.readText() }
            parseMetaJson(rawJson)
        }.getOrDefault(defaultMetaByRole)
    }

    internal fun parseMetaJson(rawJson: String): Map<ChampionRole, List<String>> {
        val root = JSONObject(rawJson)
        val result = linkedMapOf<ChampionRole, List<String>>()
        val roleKeys = listOf(
            ChampionRole.TOP,
            ChampionRole.JUNGLE,
            ChampionRole.MID,
            ChampionRole.ADC,
            ChampionRole.SUPPORT,
        )
        roleKeys.forEach { role ->
            val arr = root.optJSONArray(role.label)
            if (arr != null) {
                val ids = buildList {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i).trim()
                        if (id.isNotEmpty()) add(id)
                    }
                }
                result[role] = ids
            } else {
                result[role] = defaultMetaByRole[role].orEmpty()
            }
        }
        return result
    }

    /**
     * Bir şampiyonun seçili rol filtresine uyup uymadığını belirler:
     * - `All` seçiliyse tüm şampiyonlar gösterilir.
     * - Şampiyon `metaByRole[role]` içindeyse veya Data Dragon `tags` alanı o rolle eşleşiyorsa dahil edilir.
     */
    fun matchesRoleFilter(
        champion: ChampionSelectCandidate,
        roleFilter: ChampionRole,
        metaByRole: Map<ChampionRole, List<String>>,
    ): Boolean {
        if (roleFilter == ChampionRole.ALL) return true
        if (champion.championId in metaByRole[roleFilter].orEmpty()) return true

        val tags = champion.tags
        if (tags.isEmpty()) return false

        return when (roleFilter) {
            ChampionRole.TOP -> "Fighter" in tags || "Tank" in tags
            ChampionRole.JUNGLE -> "Fighter" in tags || "Assassin" in tags || "Tank" in tags
            ChampionRole.MID -> "Mage" in tags || "Assassin" in tags
            ChampionRole.ADC -> "Marksman" in tags
            ChampionRole.SUPPORT -> "Support" in tags || "Tank" in tags
            ChampionRole.ALL -> true
        }
    }
}
