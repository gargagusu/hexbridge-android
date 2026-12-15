package com.gargagusu.hexbridge.data

import android.content.Context

/**
 * Favori şampiyon ID'lerini cihazda yerel depolamada (SharedPreferences / localStorage karşılığı) saklar.
 */
class FavoriteChampionsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadFavorites(): Set<String> =
        prefs.getStringSet(KEY_FAVORITE_IDS, emptySet())?.toSet() ?: emptySet()

    fun saveFavorites(ids: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_FAVORITE_IDS, ids.toSet())
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "lol_companion_local_storage"
        private const val KEY_FAVORITE_IDS = "favorite_champion_ids"
    }
}
