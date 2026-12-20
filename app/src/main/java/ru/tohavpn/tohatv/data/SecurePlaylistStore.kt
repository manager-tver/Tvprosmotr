package ru.tohavpn.tohatv.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the playlist URL only on-device.
 * Encrypted with Android Keystore when the device supports it; otherwise
 * app-private SharedPreferences (still not exported, not backed up).
 * The URL is never written to logs, BuildConfig, or source.
 */
class SecurePlaylistStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getUrl(): String? {
        val stored = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() } ?: return null
        return try {
            if (stored.startsWith(PREFIX)) decrypt(stored.substring(PREFIX.length))
            else stored.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        } catch (_: Throwable) {
            stored.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }
    }

    fun setUrl(url: String) {
        val trimmed = url.trim()
        val value = try {
            PREFIX + encrypt(trimmed)
        } catch (_: Throwable) {
            trimmed
        }
        prefs.edit().putString(KEY_URL, value).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_URL).apply()
    }

    companion object {
        private const val PREFS = "tohatv_playlist"
        private const val KEY_URL = "playlist_url"
        private const val PREFIX = "ks1:"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val ALIAS = "tohatv_playlist_aes"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
        private const val TAG_BITS = 128

        private fun encrypt(plain: String): String {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val packed = iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            return Base64.encodeToString(packed, Base64.NO_WRAP)
        }

        private fun decrypt(payload: String): String {
            val packed = Base64.decode(payload, Base64.NO_WRAP)
            require(packed.size > IV_SIZE)
            val iv = packed.copyOfRange(0, IV_SIZE)
            val data = packed.copyOfRange(IV_SIZE, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            return String(cipher.doFinal(data), Charsets.UTF_8)
        }

        private fun getOrCreateKey(): SecretKey {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) return existing.secretKey
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            gen.init(
                KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            return gen.generateKey()
        }
    }
}
