package ru.tohavpn.tohatv.data

import android.content.Context

class AppPrefs(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("tohatv_prefs", Context.MODE_PRIVATE)

    var fillVideo: Boolean
        get() = prefs.getBoolean(FILL, true)
        set(value) {
            prefs.edit().putBoolean(FILL, value).apply()
        }

    companion object {
        private const val FILL = "fill_video"
    }
}
