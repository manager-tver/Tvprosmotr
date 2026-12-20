package ru.tohavpn.tohatv.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

/**
 * Stores the playlist URL only on-device, encrypted with the Android Keystore.
 * The URL is never written to logs, BuildConfig, or source.
 */
class SecurePlaylistStore(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context.applicationContext)

    fun getUrl(): String? = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() }

    fun setUrl(url: String) {
        prefs.edit().putString(KEY_URL, url.trim()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_URL).apply()
    }

    companion object {
        private const val PREFS = "tohatv_playlist_secure"
        private const val KEY_URL = "playlist_url"

        private fun createPrefs(context: Context): SharedPreferences {
            return try {
                val spec = MasterKeys.AES256_GCM_SPEC
                val alias = MasterKeys.getOrCreate(spec)
                EncryptedSharedPreferences.create(
                    PREFS,
                    alias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            } catch (_: Exception) {
                // Still app-private; used only if the device Keystore cannot be created.
                context.getSharedPreferences(PREFS + "_local", Context.MODE_PRIVATE)
            }
        }
    }
}
