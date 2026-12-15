package com.gargagusu.hexbridge.data

import androidx.compose.ui.graphics.Color
import com.gargagusu.hexbridge.model.RunePageOption
import java.util.UUID

data class RuneOption(
    val perkId: Int,
    val nameTr: String,
    val shortDescTr: String = "",
)

data class RuneTreeDefinition(
    val styleId: Int,
    val nameTr: String,
    val accentHex: Long,
    val keystones: List<RuneOption>,
    val slot1: List<RuneOption>,
    val slot2: List<RuneOption>,
    val slot3: List<RuneOption>,
) {
    val accentColor: Color
        get() = Color(accentHex)

    val minorRows: List<List<RuneOption>>
        get() = listOf(slot1, slot2, slot3)
}

data class StatShardRow(
    val titleTr: String,
    val options: List<RuneOption>,
)

/**
 * Resmi Riot League of Legends (LCU Perks API) Rün Ağaçları ve Stat Parçaları kataloğu.
 * Tüm styleId ve perkId değerleri gerçek LCU `/lol-perks/v1/pages` tamsayı kimlikleridir.
 */
object RuneCatalog {

    val trees: List<RuneTreeDefinition> = listOf(
        RuneTreeDefinition(
            styleId = 8000,
            nameTr = "İsabet",
            accentHex = 0xFFC8AA6E,
            keystones = listOf(
                RuneOption(8005, "Saldırıya Devam", "3 vuruşta ek hasar ve kırılganlık"),
                RuneOption(8008, "Ölümcül Tempo", "Üst üste saldırı hızı biriktirir"),
                RuneOption(8021, "Ayağı Çabuk", "Enerji dolu vuruşta can ve hız"),
                RuneOption(8010, "Yenilmez", "Yük biriktirerek değişken kuvvet ve iyileşme"),
            ),
            slot1 = listOf(
                RuneOption(9101, "Soğurma", "Birim katledince can yeniler"),
                RuneOption(9111, "Zafer", "Alt etmelerde eksik can yenileme ve altın"),
                RuneOption(8009, "Pratik Zekâ", "Hasar ve alt etmelerde mana/enerji"),
            ),
            slot2 = listOf(
                RuneOption(9104, "Efsane: Çeviklik", "Kalıcı saldırı hızı kazandırır"),
                RuneOption(9105, "Efsane: Hız", "Temel yetenek hızı kazandırır"),
                RuneOption(9103, "Efsane: Kan", "Kalıcı can çalma ve azami can"),
            ),
            slot3 = listOf(
                RuneOption(8014, "Son Darbe", "Canı az rakiplere ek hasar"),
                RuneOption(8017, "Biç Devir", "Canı yüksek rakiplere ek hasar"),
                RuneOption(8299, "Son Direniş", "Canın azken daha fazla hasar"),
            ),
        ),
        RuneTreeDefinition(
            styleId = 8100,
            nameTr = "Hakimiyet",
            accentHex = 0xFFD9534F,
            keystones = listOf(
                RuneOption(8112, "Elektrik Ver", "3 ayrı isabette patlama hasarı"),
                RuneOption(8128, "Kara Hasat", "Düşük canlı rakiplerden ruh hasadı"),
                RuneOption(9923, "Keskin Sağanak", "İlk 3 saldırıda yüksek saldırı hızı"),
            ),
            slot1 = listOf(
                RuneOption(8126, "Belden Aşağı", "Kitle kontrollü hedeflere gerçek hasar"),
                RuneOption(8139, "Kan Tadı", "Şampiyona hasar verince can yeniler"),
                RuneOption(8143, "Ani Darbe", "Atılma/sıçrama sonrası gerçek hasar"),
            ),
            slot2 = listOf(
                RuneOption(8137, "Altıncı His", "Yakındaki görünmez totemleri sez"),
                RuneOption(8140, "Dehşet Hatırası", "Alt etmelerle ziynet yetenek hızı"),
                RuneOption(8141, "Derin Totem", "Rakip ormanında daha uzun süreli totem"),
            ),
            slot3 = listOf(
                RuneOption(8135, "Hazine Avcısı", "Benzersiz alt etmelerden ek altın"),
                RuneOption(8105, "İnsafsız Avcı", "Çatışma dışı hareket hızı"),
                RuneOption(8106, "Mükemmel Avcı", "Ulti yetenek hızı kazandırır"),
            ),
        ),
        RuneTreeDefinition(
            styleId = 8200,
            nameTr = "Büyücülük",
            accentHex = 0xFF6B8EFF,
            keystones = listOf(
                RuneOption(8214, "Aery'yi Çağır", "Hasar veya takım arkadaşına kalkan"),
                RuneOption(8229, "Sihirli Yıldız", "Yetenek isabetinde alan hasarı"),
                RuneOption(8230, "Sürat Coşkusu", "3 vuruşta yüksek hareket hızı"),
            ),
            slot1 = listOf(
                RuneOption(8224, "Aksiyom Akımı", "Ulti hasar/kalkanını artırır ve bekleme düşürür"),
                RuneOption(8226, "Mana Akışı Yüzüğü", "Azami mana ve mana yenilenmesi"),
                RuneOption(8275, "Bulut Pelerini", "Sihirdar büyüsü sonrası hareket hızı"),
            ),
            slot2 = listOf(
                RuneOption(8210, "Yücelik", "Seviyeyle yetenek hızı ve bekleme iadesi"),
                RuneOption(8234, "Sürat", "Tüm hareket hızı bonuslarını artırır"),
                RuneOption(8233, "Mutlak Odak", "%70+ canda ek değişken kuvvet"),
            ),
            slot3 = listOf(
                RuneOption(8237, "Kızart", "İlk yetenek isabetinde yakma hasarı"),
                RuneOption(8232, "Suda Yürüyen", "Nehirde hareket hızı ve değişken kuvvet"),
                RuneOption(8236, "Yaklaşan Fırtına", "Oyun uzadıkça artan değişken kuvvet"),
            ),
        ),
        RuneTreeDefinition(
            styleId = 8400,
            nameTr = "Azim",
            accentHex = 0xFF4CAF50,
            keystones = listOf(
                RuneOption(8437, "Hortlağın Pençesi", "Çatışmada her 4 sn can çalma ve azami can"),
                RuneOption(8439, "Artçı Şok", "Kitle kontrol sonrası zırh/büyü direnci ve patlama"),
                RuneOption(8465, "Muhafız", "Yakındaki takım arkadaşını kalkanla korur"),
            ),
            slot1 = listOf(
                RuneOption(8446, "Tahrip", "Kulelere güçlü ek hasar"),
                RuneOption(8463, "Yaşam Kaynağı", "Yavaşlatma/KK sonrası takım iyileştirmesi"),
                RuneOption(8401, "Kalkan Darbesi", "Kalkan varken direnç ve güçlendirilmiş vuruş"),
            ),
            slot2 = listOf(
                RuneOption(8429, "Kondisyon", "12. dakikadan sonra kalıcı zırh ve BD"),
                RuneOption(8444, "İkinci Şans", "Hasar aldıktan sonra eksik can yeniler"),
                RuneOption(8473, "Kemik Zırh", "Peş peşe 3 darbenin hasarını azaltır"),
            ),
            slot3 = listOf(
                RuneOption(8451, "Aşırı Büyüme", "Yakında ölen minyonlardan kalıcı can"),
                RuneOption(8453, "Canlandır", "İyileştirme ve kalkan gücünü artırır"),
                RuneOption(8242, "Gözü Kara", "Kitle kontrol altındayken ek direnç"),
            ),
        ),
        RuneTreeDefinition(
            styleId = 8300,
            nameTr = "İlham",
            accentHex = 0xFF0AC8B9,
            keystones = listOf(
                RuneOption(8351, "Buzul Takviyesi", "KK sonrası yavaşlatan buz ışınları"),
                RuneOption(8360, "Dizginsiz Büyü Kitabı", "Oyun içinde sihirdar büyüsü değiştirir"),
                RuneOption(8369, "İlk Vuruş", "İlk hasarda ek gerçek hasar ve altın"),
            ),
            slot1 = listOf(
                RuneOption(8306, "Hextech Sıçratıcısı", "Sıçra beklemedeyken yoğunlaşmalı sıçrama"),
                RuneOption(8304, "Sihirli Pabuçlar", "12. dk ücretsiz hızlı çizme"),
                RuneOption(8321, "Nakit İadesi", "Efsanevi eşya alınca altın iadesi"),
            ),
            slot2 = listOf(
                RuneOption(8313, "Üçlü İksir", "Seviye 3, 6 ve 9'da özel iksirler"),
                RuneOption(8352, "Zaman Büken Karışım", "İksirden anında can yenilemesi"),
                RuneOption(8345, "Peksimet Teslimatı", "Koridorda peksimet ve kalıcı can"),
            ),
            slot3 = listOf(
                RuneOption(8347, "Kozmik Sezgi", "Sihirdar büyüsü ve eşya hızı"),
                RuneOption(8410, "Hızını Al", "KK etkisindeki rakiplere doğru hareket hızı"),
                RuneOption(8316, "Çok Yönlü", "Eşyalardaki her benzersiz stat için hız ve kuvvet"),
            ),
        ),
    )

    val statShardRows: List<StatShardRow> = listOf(
        StatShardRow(
            titleTr = "Saldırı",
            options = listOf(
                RuneOption(5008, "+9 Değişken", "Değişken Kuvvet"),
                RuneOption(5005, "+%10 Saldırı Hızı", "Saldırı Hızı"),
                RuneOption(5007, "+8 Yetenek Hızı", "Yetenek Hızı"),
            ),
        ),
        StatShardRow(
            titleTr = "Esnek",
            options = listOf(
                RuneOption(5008, "+9 Değişken", "Değişken Kuvvet"),
                RuneOption(5010, "+%2 Hareket Hızı", "Hareket Hızı"),
                RuneOption(5001, "+10–180 Can", "Seviyeyle Can"),
            ),
        ),
        StatShardRow(
            titleTr = "Savunma",
            options = listOf(
                RuneOption(5011, "+65 Can", "Sabit Can"),
                RuneOption(5013, "+%10 Sıvışma", "Sıvışma & Yavaşlatma Direnci"),
                RuneOption(5001, "+10–180 Can", "Seviyeyle Can"),
            ),
        ),
    )

    fun findTree(styleId: Int): RuneTreeDefinition =
        trees.firstOrNull { it.styleId == styleId } ?: trees.first()

    fun findSecondaryFallbackTree(primaryStyleId: Int): RuneTreeDefinition =
        trees.firstOrNull { it.styleId != primaryStyleId } ?: trees.last()

    fun findRuneNameById(perkId: Int): String {
        for (tree in trees) {
            tree.keystones.firstOrNull { it.perkId == perkId }?.let { return it.nameTr }
            tree.slot1.firstOrNull { it.perkId == perkId }?.let { return it.nameTr }
            tree.slot2.firstOrNull { it.perkId == perkId }?.let { return it.nameTr }
            tree.slot3.firstOrNull { it.perkId == perkId }?.let { return it.nameTr }
        }
        for (row in statShardRows) {
            row.options.firstOrNull { it.perkId == perkId }?.let { return it.nameTr }
        }
        return "#$perkId"
    }

    /**
     * Seçilen ağaçlar, 4 ana rün, 2 yan rün ve 3 stat parçasından
     * tam 9 tamsayı ID içeren geçerli bir [RunePageOption] oluşturur.
     */
    fun buildCustomRunePage(
        existingId: String? = null,
        rawName: String,
        primaryStyleId: Int,
        subStyleId: Int,
        keystoneId: Int,
        primarySlot1Id: Int,
        primarySlot2Id: Int,
        primarySlot3Id: Int,
        secondaryPerk1Id: Int,
        secondaryPerk2Id: Int,
        shardOffenseId: Int,
        shardFlexId: Int,
        shardDefenseId: Int,
    ): RunePageOption {
        val primaryTree = findTree(primaryStyleId)
        val secondaryTree = if (subStyleId == primaryTree.styleId) {
            findSecondaryFallbackTree(primaryTree.styleId)
        } else {
            findTree(subStyleId)
        }
        val keystoneName = primaryTree.keystones.firstOrNull { it.perkId == keystoneId }?.nameTr
            ?: primaryTree.keystones.first().nameTr
        val cleanName = rawName.trim().ifEmpty { "$keystoneName (${primaryTree.nameTr})" }

        return RunePageOption(
            id = existingId ?: "custom_${UUID.randomUUID().toString().take(8)}",
            nameTr = cleanName,
            treeTr = primaryTree.nameTr,
            subTreeTr = secondaryTree.nameTr,
            primaryStyleId = primaryTree.styleId,
            subStyleId = secondaryTree.styleId,
            selectedPerkIds = listOf(
                keystoneId,
                primarySlot1Id,
                primarySlot2Id,
                primarySlot3Id,
                secondaryPerk1Id,
                secondaryPerk2Id,
                shardOffenseId,
                shardFlexId,
                shardDefenseId,
            ),
            isCustom = true,
        )
    }
}
