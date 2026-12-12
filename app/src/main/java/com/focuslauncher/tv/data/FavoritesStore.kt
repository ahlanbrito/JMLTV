package com.focuslauncher.tv.data

import android.content.Context

class FavoritesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getFavorites(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    fun isFavorite(componentKey: String): Boolean = getFavorites().contains(componentKey)

    fun toggle(componentKey: String): Boolean {
        val current = getFavorites().toMutableSet()
        val nowFavorite = if (current.contains(componentKey)) {
            current.remove(componentKey)
            false
        } else {
            current.add(componentKey)
            true
        }
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        return nowFavorite
    }

    fun remove(componentKey: String) {
        val current = getFavorites().toMutableSet()
        if (current.remove(componentKey)) {
            prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "focus_launcher_prefs"
        private const val KEY_FAVORITES = "favorites"
    }
}
