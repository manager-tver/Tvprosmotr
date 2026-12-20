package ru.tohavpn.tohatv.data

import android.content.Context
import ru.tohavpn.tohatv.data.model.Channel

class FavoritesStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("tohatv_favorites", Context.MODE_PRIVATE)

    fun keys(): Set<String> = prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(channel: Channel): Boolean = channel.favoriteKey() in keys()

    fun toggle(channel: Channel): Set<String> {
        val cur = keys().toMutableSet()
        val k = channel.favoriteKey()
        if (!cur.add(k)) cur.remove(k)
        prefs.edit().putStringSet(KEY, cur).apply()
        return cur
    }

    companion object {
        private const val KEY = "keys"
    }
}
