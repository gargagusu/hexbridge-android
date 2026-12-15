package com.gargagusu.hexbridge.data

import com.gargagusu.hexbridge.model.CounterItemSuggestion
import com.gargagusu.hexbridge.model.EnemyThreatCategory
import com.gargagusu.hexbridge.model.EnemyThreatReport
import com.gargagusu.hexbridge.model.LiveGamePlayer
import com.gargagusu.hexbridge.model.LiveGameSnapshot
import kotlin.math.roundToInt

/**
 * Canlı maçtaki rakip 5 oyuncunun şampiyon profili + anlık satın aldığı eşyalar üzerinden
 * AD / AP / Şifa / Tank dağılımını hesaplar ve somut Türkçe karşı eşya önerileri üretir.
 */
object EnemyThreatAnalyzer {

    fun analyze(snapshot: LiveGameSnapshot): EnemyThreatReport {
        val enemies = snapshot.enemyPlayers
        if (enemies.isEmpty()) {
            return EnemyThreatReport(
                summaryTr = "Rakip takım verisi bekleniyor.",
            )
        }

        var adScore = 0
        var apScore = 0
        var healingScore = 0
        var tankScore = 0

        var topThreatPlayer: LiveGamePlayer? = null
        var topThreatWeight = -1.0

        for (enemy in enemies) {
            val key = enemy.championDDragonId.lowercase()
            val itemIds = enemy.itemIds.toSet()

            // Şampiyon bazlı temel katkı
            if (key in AP_CHAMPIONS) apScore += 2
            else if (key in HYBRID_CHAMPIONS) {
                adScore += 1
                apScore += 1
            } else if (key in TANK_CHAMPIONS) {
                tankScore += 2
                if (key in AP_TANK_CHAMPIONS) apScore += 1 else adScore += 1
            } else {
                adScore += 2
            }

            if (key in HEAVY_HEAL_CHAMPIONS) healingScore += 2
            if (key in TANK_CHAMPIONS) tankScore += 1

            // Canlı satın alınan eşyalara göre gerçek build yönelimi
            val adItemHits = itemIds.count { it in AD_ITEM_IDS }
            val apItemHits = itemIds.count { it in AP_ITEM_IDS }
            val tankItemHits = itemIds.count { it in TANK_ITEM_IDS }
            val healItemHits = itemIds.count { it in HEAL_ITEM_IDS }

            adScore += adItemHits
            apScore += apItemHits
            tankScore += tankItemHits
            healingScore += healItemHits

            // En yüksek tehdit (skor + seviye + eşya yoğunluğu)
            val threatWeight = (enemy.kills * 2.5) + (enemy.assists * 0.6) - (enemy.deaths * 0.7) +
                (enemy.level * 0.6) + (enemy.creepScore * 0.03)
            if (threatWeight > topThreatWeight) {
                topThreatWeight = threatWeight
                topThreatPlayer = enemy
            }
        }

        val damageTotal = (adScore + apScore).coerceAtLeast(1)
        val adPct = ((adScore.toDouble() / damageTotal) * 100.0).roundToInt().coerceIn(0, 100)
        val apPct = (100 - adPct).coerceIn(0, 100)

        val recommendations = buildRecommendations(
            adPct = adPct,
            apPct = apPct,
            healingScore = healingScore,
            tankScore = tankScore,
        )

        val summaryParts = mutableListOf<String>()
        when {
            adPct >= 65 -> summaryParts.add("Ağırlıklı AD (%$adPct) kompozisyon")
            apPct >= 65 -> summaryParts.add("Ağırlıklı AP (%$apPct) kompozisyon")
            else -> summaryParts.add("Dengeli AD (%$adPct) / AP (%$apPct) hasar dağılımı")
        }
        if (healingScore >= 3) summaryParts.add("yüksek şifa/can çalma tehdidi")
        if (tankScore >= 4) summaryParts.add("ağır tank ön saflar")

        return EnemyThreatReport(
            adScore = adScore,
            apScore = apScore,
            healingScore = healingScore,
            tankScore = tankScore,
            adPercent = adPct,
            apPercent = apPct,
            summaryTr = summaryParts.joinToString(" • ").replaceFirstChar { it.uppercase() },
            primaryThreatPlayerName = topThreatPlayer?.displayName,
            primaryThreatChampionName = topThreatPlayer?.championName,
            recommendations = recommendations,
        )
    }

    private fun buildRecommendations(
        adPct: Int,
        apPct: Int,
        healingScore: Int,
        tankScore: Int,
    ): List<CounterItemSuggestion> {
        val list = mutableListOf<CounterItemSuggestion>()

        if (adPct >= 58) {
            list.add(
                CounterItemSuggestion(
                    itemId = 3047,
                    itemNameTr = "Çelik Kaplamalı Çizme",
                    statTagTr = "Zırh",
                    reasonTr = "Rakip %$adPct fiziksel hasar ağırlıklı; normal saldırıları kırar.",
                    category = EnemyThreatCategory.AD,
                )
            )
            list.add(
                CounterItemSuggestion(
                    itemId = 3110,
                    itemNameTr = "Donmuş Yürek / Çivili Zırh",
                    statTagTr = "Zırh",
                    reasonTr = "Yüksek zırh ve saldırı hızı/AD taşıyıcı baskılama.",
                    category = EnemyThreatCategory.AD,
                )
            )
        }

        if (apPct >= 55) {
            list.add(
                CounterItemSuggestion(
                    itemId = 3111,
                    itemNameTr = "Merkür'ün Adımları",
                    statTagTr = "Büyü Direnci",
                    reasonTr = "Rakip %$apPct büyü hasarı ağırlıklı; BD ve sıvışma sağlar.",
                    category = EnemyThreatCategory.AP,
                )
            )
            list.add(
                CounterItemSuggestion(
                    itemId = 2504,
                    itemNameTr = "Kaenic Rookern / Banshee",
                    statTagTr = "Büyü Direnci",
                    reasonTr = "Ani AP patlamalarına karşı güçlü büyü kalkanı.",
                    category = EnemyThreatCategory.AP,
                )
            )
        }

        if (healingScore >= 2) {
            list.add(
                CounterItemSuggestion(
                    itemId = 3123,
                    itemNameTr = "Ağır Yara (Cellat / Unutkanlık / Dikenli)",
                    statTagTr = "Ağır Yara",
                    reasonTr = "Rakipte güçlü iyileştirme / can çalma var — erken 800 altınla kes.",
                    category = EnemyThreatCategory.HEALING,
                )
            )
        }

        if (tankScore >= 3) {
            list.add(
                CounterItemSuggestion(
                    itemId = 3036,
                    itemNameTr = "Lord Dominik / Hiçlik Değneği / Liandry",
                    statTagTr = "Zırh/BD Delme",
                    reasonTr = "Tank ön hattı eritmek için % delme veya azami can hasarı.",
                    category = EnemyThreatCategory.TANK,
                )
            )
        }

        if (list.isEmpty()) {
            list.add(
                CounterItemSuggestion(
                    itemId = 3157,
                    itemNameTr = "Zhonya / Koruyucu Melek",
                    statTagTr = "Hayatta Kalma",
                    reasonTr = "Dengeli rakip kompozisyona karşı takım savaşı güvencesi.",
                    category = EnemyThreatCategory.AD,
                )
            )
        }

        return list.take(4)
    }

    private val AP_CHAMPIONS = setOf(
        "ahri", "akali", "anivia", "annie", "aurelionsol", "aurora", "azir", "brand",
        "cassiopeia", "diana", "ekko", "elise", "evelynn", "fiddlesticks", "fizz",
        "galio", "gwen", "heimerdinger", "hwei", "ivern", "janna", "karma", "karthus",
        "kassadin", "katarina", "kennen", "leblanc", "lillia", "lissandra", "lulu",
        "lux", "malzahar", "mel", "milio", "mordekaiser", "morgana", "nami", "neeko",
        "nidalee", "orianna", "renata", "rumble", "ryze", "seraphine", "singed",
        "sona", "soraka", "swain", "sylas", "syndra", "taliyah", "teemo", "twistedfate",
        "veigar", "velkoz", "vex", "viktor", "vladimir", "xerath", "yuumi", "ziggs",
        "zilean", "zoe", "zyra",
    )

    private val HYBRID_CHAMPIONS = setOf(
        "kaisa", "kayle", "kogmaw", "shaco", "shyvana", "twitch", "udyr", "varus", "volibear", "jax", "yone",
    )

    private val TANK_CHAMPIONS = setOf(
        "alistar", "amumu", "blitzcrank", "braum", "chogath", "drmundo", "galio",
        "gnar", "gragas", "illaoi", "jarvaniv", "ksante", "leona", "malphite",
        "maokai", "mordekaiser", "nautilus", "nunu", "ornn", "poppy", "rammus",
        "rell", "sejuani", "shen", "sion", "skarner", "tahmkench", "taric",
        "thresh", "udyr", "urgot", "volibear", "zac",
    )

    private val AP_TANK_CHAMPIONS = setOf(
        "amumu", "chogath", "galio", "gragas", "malphite", "maokai", "mordekaiser",
        "nautilus", "nunu", "rammus", "sejuani", "singed", "tahmkench", "zac",
    )

    private val HEAVY_HEAL_CHAMPIONS = setOf(
        "aatrox", "briar", "darius", "drmundo", "fiora", "illaoi", "irelia", "kayn",
        "maokai", "milio", "nami", "nasus", "nilah", "olaf", "renata", "samira",
        "senna", "seraphine", "sona", "soraka", "swain", "sylas", "taric", "trundle",
        "vladimir", "volibear", "warwick", "yuumi", "zac",
    )

    private val AD_ITEM_IDS = setOf(
        3031, 3032, 3033, 3036, 3046, 3053, 3071, 3072, 3074, 3078, 3085, 3094,
        3124, 3142, 3153, 3156, 3161, 3179, 3181, 3508, 6333, 6610, 6672, 6675,
        6676, 6692, 6694, 6695, 6696, 6697, 6698, 6699,
    )

    private val AP_ITEM_IDS = setOf(
        3003, 3040, 3089, 3100, 3102, 3115, 3116, 3118, 3128, 3135, 3137, 3146,
        3152, 3157, 3165, 4628, 4629, 4633, 4645, 4646, 6653, 6655, 6657,
    )

    private val TANK_ITEM_IDS = setOf(
        2502, 2504, 3001, 3065, 3068, 3075, 3083, 3084, 3109, 3110, 3119, 3143,
        3190, 3742, 4401, 6662, 6664, 6665,
    )

    private val HEAL_ITEM_IDS = setOf(
        3065, 3072, 3074, 3153, 3222, 3504, 6610, 6617, 6620, 6673,
    )
}
