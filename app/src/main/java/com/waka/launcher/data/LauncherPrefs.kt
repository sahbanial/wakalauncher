package com.waka.launcher.data

import android.content.Context

/** Favoris (ordonnés) et applis masquées, stockés localement. */
class LauncherPrefs(context: Context) {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    fun favorites(): List<String> =
        sp.getString(KEY_FAVORITES, "").orEmpty().split(",").filter { it.isNotBlank() }

    fun saveFavorites(list: List<String>) {
        sp.edit().putString(KEY_FAVORITES, list.joinToString(",")).apply()
    }

    fun hidden(): Set<String> = sp.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet()

    fun saveHidden(set: Set<String>) {
        sp.edit().putStringSet(KEY_HIDDEN, HashSet(set)).apply()
    }

    private companion object {
        const val KEY_FAVORITES = "favorites"
        const val KEY_HIDDEN = "hidden"
    }
}
