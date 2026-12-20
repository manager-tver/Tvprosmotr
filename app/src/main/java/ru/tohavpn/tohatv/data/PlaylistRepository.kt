package ru.tohavpn.tohatv.data

import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.tohavpn.tohatv.data.model.Channel
import ru.tohavpn.tohatv.data.model.PlaylistSnapshot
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

    suspend fun importFromUrl(url: String): PlaylistSnapshot = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!M3uParser.isHttpUrl(trimmed) || trimmed.length > 4096) {
            throw InvalidPlaylistUrlException()
        }
        val snap = downloadAndParse(trimmed)
        store.setUrl(trimmed)
        writeCache(snap)
        snap
    }

    suspend fun load(forceRefresh: Boolean): PlaylistSnapshot = withContext(Dispatchers.IO) {
        val url = store.getUrl() ?: throw NoPlaylistException()
        if (!forceRefresh) {
            readCache()?.takeIf { it.channels.isNotEmpty() }?.let { return@withContext it }
        }
        try {
            val snap = downloadAndParse(url)
            writeCache(snap)
            snap
        } catch (e: EmptyPlaylistException) {
            throw e
        } catch (e: PlaylistFetchException) {
            readCache()?.takeIf { it.channels.isNotEmpty() }?.let { return@withContext it }
            throw e
        } catch (_: Exception) {
            readCache()?.takeIf { it.channels.isNotEmpty() }?.let { return@withContext it }
            throw PlaylistFetchException(-1)
        }
    }

    private fun downloadAndParse(url: String): PlaylistSnapshot {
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
                    tvgName = null,
                    drmHint = false,
                ),
            )
        } else {
            parsed.channels
        }
        if (channels.isEmpty()) throw EmptyPlaylistException()
        return PlaylistSnapshot(channels = channels, epgUrls = parsed.epgUrls)
    }

    private fun writeCache(snap: PlaylistSnapshot) {
        val arr = JSONArray()
        for (ch in snap.channels) {
            arr.put(
                JSONObject()
                    .put("n", ch.name)
                    .put("u", ch.url)
                    .put("g", ch.group)
                    .put("l", ch.logoUrl ?: "")
                    .put("i", ch.tvgId ?: "")
                    .put("tn", ch.tvgName ?: "")
                    .put("d", ch.drmHint),
            )
        }
        val epg = JSONArray()
        for (u in snap.epgUrls) epg.put(u)
        val root = JSONObject()
            .put("v", 2)
            .put("epg", epg)
            .put("ch", arr)
        cacheFile.writeText(root.toString())
    }

    private fun readCache(): PlaylistSnapshot? {
        if (!cacheFile.isFile) return null
        return try {
            val text = cacheFile.readText()
            val trimmed = text.trimStart()
            if (trimmed.startsWith("[")) {
                PlaylistSnapshot(
                    channels = readChannelArray(JSONArray(text)),
                    epgUrls = emptyList(),
                    fromLegacyCache = true,
                )
            } else {
                val o = JSONObject(text)
                val epgArr = o.optJSONArray("epg") ?: JSONArray()
                val epg = ArrayList<String>(epgArr.length())
                for (i in 0 until epgArr.length()) {
                    val u = epgArr.optString(i)
                    if (M3uParser.isHttpUrl(u)) epg += u
                }
                val ch = o.optJSONArray("ch") ?: JSONArray()
                PlaylistSnapshot(channels = readChannelArray(ch), epgUrls = epg)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readChannelArray(arr: JSONArray): List<Channel> {
        val out = ArrayList<Channel>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += Channel(
                name = o.optString("n"),
                url = o.optString("u"),
                group = o.optString("g").ifBlank { "Другие" },
                logoUrl = o.optString("l").ifBlank { null },
                tvgId = o.optString("i").ifBlank { null },
                tvgName = o.optString("tn").ifBlank { null },
                drmHint = o.optBoolean("d"),
            )
        }
        return out
    }

    companion object {
        const val USER_AGENT = "TohaTV/1.0 (Android)"
    }
}
