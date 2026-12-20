package ru.tohavpn.tohatv.data

import okhttp3.OkHttpClient
import okhttp3.Request
import ru.tohavpn.tohatv.data.model.Channel
import ru.tohavpn.tohatv.data.model.NowNext
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

class EpgRepository {

    @Volatile
    private var index: EpgIndex = EpgIndex.Empty

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun forChannel(channel: Channel): NowNext? = index.forChannel(channel)

    fun loadedCount(): Int = index.size

    fun clear() {
        index = EpgIndex.Empty
    }

    /**
     * Downloads the first working XMLTV URL. Does not log the URL.
     * @return number of channels with a current/next programme, or -1 if no URL, -2 on failure.
     */
    fun load(urls: List<String>): Int {
        val valid = urls.filter { M3uParser.isHttpUrl(it) }
        if (valid.isEmpty()) {
            index = EpgIndex.Empty
            return -1
        }
        var lastError = false
        for (url in valid) {
            try {
                val parsed = downloadAndParse(url)
                index = parsed
                return parsed.size
            } catch (_: Exception) {
                lastError = true
            }
        }
        index = EpgIndex.Empty
        return if (lastError) -2 else -1
    }

    private fun downloadAndParse(url: String): EpgIndex {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", PlaylistRepository.USER_AGENT)
            .header("Accept", "*/*")
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw PlaylistFetchException(resp.code)
            val body = resp.body ?: throw PlaylistFetchException(-1)
            val stream = maybeGzip(body.byteStream())
            return XmlTvParser.parse(stream, System.currentTimeMillis())
        }
    }

    private fun maybeGzip(raw: InputStream): InputStream {
        val buf = BufferedInputStream(raw)
        buf.mark(4)
        val b1 = buf.read()
        val b2 = buf.read()
        buf.reset()
        return if (b1 == 0x1f && b2 == 0x8b) GZIPInputStream(buf) else buf
    }
}
