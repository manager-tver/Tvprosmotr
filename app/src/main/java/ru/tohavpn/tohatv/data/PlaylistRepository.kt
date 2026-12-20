package ru.tohavpn.tohatv.data

import org.json.JSONArray
import org.json.JSONObject
import ru.tohavpn.tohatv.data.model.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class PlaylistRepository(
    private val store: SecurePlaylistStore,
    private val filesDir: File,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val cacheFile: File get() = File(filesDir, "playlist_cache.json")

    fun hasUrl(): Boolean = store.getUrl() != null

    fun clearAll() {
        store.clear()
        if (cacheFile.exists()) cacheFile.delete()
    }

    suspend fun importFromUrl(url: String): List<Channel> = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!M3uParser.isHttpUrl(trimmed) || trimmed.length > 4096) {
            throw InvalidPlaylistUrlException()
        }
        val channels = downloadAndParse(trimmed)
        store.setUrl(trimmed)
        writeCache(channels)
        channels
    }

    suspend fun load(forceRefresh: Boolean): List<Channel> = withContext(Dispatchers.IO) {
        val url = store.getUrl() ?: throw NoPlaylistException()
        if (!forceRefresh) {
            readCache()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
        }
        try {
            val channels = downloadAndParse(url)
            writeCache(channels)
            channels
        } catch (e: EmptyPlaylistException) {
            throw e
        } catch (e: PlaylistFetchException) {
            readCache()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
            throw e
        } catch (e: Exception) {
            readCache()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
            throw PlaylistFetchException(-1)
        }
    }

    private fun downloadAndParse(url: String): List<Channel> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "*/*")
            .get()
            .build()
        val body = client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw PlaylistFetchException(resp.code)
            resp.body?.string().orEmpty()
        }
        val parsed = M3uParser.parse(body)
        val channels = if (parsed.singleStream) {
            listOf(
                Channel(
                    name = "Прямой поток",
                    url = url,
                    group = "Плейлист",
                    logoUrl = null,
                    tvgId = null,
                    drmHint = false,
                ),
            )
        } else {
            parsed.channels
        }
        if (channels.isEmpty()) throw EmptyPlaylistException()
        return channels
    }

    private fun writeCache(channels: List<Channel>) {
        val arr = JSONArray()
        for (ch in channels) {
            arr.put(
                JSONObject()
                    .put("n", ch.name)
                    .put("u", ch.url)
                    .put("g", ch.group)
                    .put("l", ch.logoUrl ?: "")
                    .put("i", ch.tvgId ?: "")
                    .put("d", ch.drmHint),
            )
        }
        cacheFile.writeText(arr.toString())
    }

    private fun readCache(): List<Channel>? {
        if (!cacheFile.isFile) return null
        return try {
            val arr = JSONArray(cacheFile.readText())
            val out = ArrayList<Channel>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += Channel(
                    name = o.optString("n"),
                    url = o.optString("u"),
                    group = o.optString("g").ifBlank { "Другие" },
                    logoUrl = o.optString("l").ifBlank { null },
                    tvgId = o.optString("i").ifBlank { null },
                    drmHint = o.optBoolean("d"),
                )
            }
            out
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val USER_AGENT = "TohaTV/1.0 (Android)"
    }
}
