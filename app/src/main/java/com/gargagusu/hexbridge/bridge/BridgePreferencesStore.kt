package com.gargagusu.hexbridge.bridge

import android.content.Context

/**
 * Bağlantı adresi, oturum tokeni ve sistem/izin tercihlerini yerel SharedPreferences üzerinde saklar.
 */
class BridgePreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun loadBridgeUrl(): String =
        prefs.getString(KEY_BRIDGE_URL, BridgeUiState.DEFAULT_BRIDGE_URL)
            ?.takeIf { it.isNotBlank() }
            ?: BridgeUiState.DEFAULT_BRIDGE_URL

    fun loadSavedBridgeUrlOrNull(): String? =
        prefs.getString(KEY_BRIDGE_URL, null)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    fun saveBridgeUrl(url: String) {
        prefs.edit().putString(KEY_BRIDGE_URL, url.trim()).apply()
    }

    fun loadSessionToken(): String =
        prefs.getString(KEY_SESSION_TOKEN, "").orEmpty()

    fun saveSessionToken(token: String) {
        prefs.edit().putString(KEY_SESSION_TOKEN, token.trim()).apply()
    }

    fun hasSavedBridgeCredentials(): Boolean =
        loadSavedBridgeUrlOrNull() != null && loadSessionToken().trim().isNotBlank()

    fun loadKeepScreenOn(): Boolean =
        prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)

    fun saveKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun loadForegroundServiceEnabled(): Boolean =
        prefs.getBoolean(KEY_FOREGROUND_SERVICE, true)

    fun saveForegroundServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOREGROUND_SERVICE, enabled).apply()
    }

    fun loadKeepBridgeAlive(): Boolean =
        prefs.getBoolean(KEY_KEEP_BRIDGE_ALIVE, false)

    fun saveKeepBridgeAlive(active: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_BRIDGE_ALIVE, active).apply()
    }

    companion object {
        private const val PREFS_NAME = "lol_pc_bridge_prefs"
        private const val KEY_BRIDGE_URL = "bridge_url"
        private const val KEY_SESSION_TOKEN = "session_token"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_FOREGROUND_SERVICE = "foreground_service_enabled"
        private const val KEY_KEEP_BRIDGE_ALIVE = "keep_bridge_alive"
    }
}
