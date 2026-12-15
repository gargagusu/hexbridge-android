package com.gargagusu.hexbridge.data

import android.content.Context
import com.gargagusu.hexbridge.model.RunePageOption
import org.json.JSONArray
import org.json.JSONObject

/**
 * Kullanıcının tek tek dizip kaydettiği özel rün sayfalarını cihazda kalıcı olarak saklar.
 */
class CustomRunePagesStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCustomPages(): List<RunePageOption> {
        val raw = prefs.getString(KEY_CUSTOM_PAGES_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val nameTr = obj.optString("nameTr").trim()
                    val treeTr = obj.optString("treeTr").trim()
                    val subTreeTr = obj.optString("subTreeTr").trim()
                    val primaryStyleId = obj.optInt("primaryStyleId", 0)
                    val subStyleId = obj.optInt("subStyleId", 0)
                    val perksArr = obj.optJSONArray("selectedPerkIds") ?: continue
                    val perks = buildList {
                        for (j in 0 until perksArr.length()) {
                            val perkId = perksArr.optInt(j, 0)
                            if (perkId > 0) add(perkId)
                        }
                    }
                    if (id.isNotEmpty() && nameTr.isNotEmpty() && primaryStyleId > 0 && subStyleId > 0 && perks.size == 9) {
                        add(
                            RunePageOption(
                                id = id,
                                nameTr = nameTr,
                                treeTr = treeTr.ifEmpty { RuneCatalog.findTree(primaryStyleId).nameTr },
                                subTreeTr = subTreeTr.ifEmpty { RuneCatalog.findTree(subStyleId).nameTr },
                                primaryStyleId = primaryStyleId,
                                subStyleId = subStyleId,
                                selectedPerkIds = perks,
                                isCustom = true,
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomPages(pages: List<RunePageOption>) {
        val arr = JSONArray().apply {
            pages.forEach { page ->
                put(
                    JSONObject().apply {
                        put("id", page.id)
                        put("nameTr", page.nameTr)
                        put("treeTr", page.treeTr)
                        put("subTreeTr", page.subTreeTr)
                        put("primaryStyleId", page.primaryStyleId)
                        put("subStyleId", page.subStyleId)
                        put(
                            "selectedPerkIds",
                            JSONArray().apply {
                                page.selectedPerkIds.take(9).forEach { put(it) }
                            },
                        )
                    }
                )
            }
        }
        prefs.edit().putString(KEY_CUSTOM_PAGES_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "lol_custom_rune_pages_prefs"
        private const val KEY_CUSTOM_PAGES_JSON = "custom_rune_pages_v1"
    }
}
