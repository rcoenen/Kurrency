package com.kurrency.app.update

import android.content.Context

/**
 * Caches the last successful look at `/releases/latest` (24-hour freshness window)
 * and any version the user dismissed from the main-screen banner.
 */
class UpdateCache(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isFresh(nowMs: Long = System.currentTimeMillis()): Boolean {
        val checked = prefs.getLong(KEY_CHECKED_AT, 0L)
        return checked > 0L && nowMs - checked < FRESH_MS
    }

    fun latest(): String? = prefs.getString(KEY_LATEST, null)?.takeIf { it.isNotBlank() }

    fun url(): String? = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() }

    fun dismissed(): String? = prefs.getString(KEY_DISMISSED, null)?.takeIf { it.isNotBlank() }

    fun remember(latest: String, url: String, nowMs: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_CHECKED_AT, nowMs)
            .putString(KEY_LATEST, latest)
            .putString(KEY_URL, url)
            .apply()
    }

    fun dismiss(version: String) {
        prefs.edit().putString(KEY_DISMISSED, version).apply()
    }

    fun touch(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_CHECKED_AT, nowMs).apply()
    }

    companion object {
        const val FRESH_MS = 24L * 60L * 60L * 1000L
        private const val PREFS = "kurrency_update"
        private const val KEY_CHECKED_AT = "checked_at"
        private const val KEY_LATEST = "latest"
        private const val KEY_URL = "url"
        private const val KEY_DISMISSED = "dismissed"
    }
}
