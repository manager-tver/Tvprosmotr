package ru.tohavpn.tohatv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parsesStandardIptvPlaylist() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="ch1" tvg-logo="http://example.com/1.png" group-title="Новости",Первый
            http://example.com/live/1.m3u8
            #EXTINF:-1 tvg-name="Sport" group-title="Спорт",Матч
            https://example.com/live/2.ts
        """.trimIndent()

        val result = M3uParser.parse(m3u)
        assertFalse(result.singleStream)
        assertEquals(2, result.channels.size)
        assertEquals("Первый", result.channels[0].name)
        assertEquals("Новости", result.channels[0].group)
        assertEquals("http://example.com/1.png", result.channels[0].logoUrl)
        assertEquals("ch1", result.channels[0].tvgId)
        assertEquals("http://example.com/live/1.m3u8", result.channels[0].url)
        assertEquals("Матч", result.channels[1].name)
        assertEquals("Спорт", result.channels[1].group)
    }

    @Test
    fun usesExtGrpAndSkipsNonHttp() {
        val m3u = """
            #EXTM3U
            #EXTGRP:Кино
            #EXTINF:-1,Фильм
            http://example.com/movie.ts
            #EXTINF:-1,Локальный
            /storage/emulated/0/video.ts
        """.trimIndent()

        val channels = M3uParser.parse(m3u).channels
        assertEquals(1, channels.size)
        assertEquals("Фильм", channels[0].name)
        assertEquals("Кино", channels[0].group)
    }

    @Test
    fun handlesBomCrlfAndCommaInName() {
        val m3u = "\uFEFF#EXTM3U\r\n#EXTINF:-1 group-title=\"A\",CNN, International\r\nhttp://example.com/cnn.m3u8\r\n"
        val channels = M3uParser.parse(m3u).channels
        assertEquals(1, channels.size)
        assertEquals("CNN, International", channels[0].name)
        assertEquals("A", channels[0].group)
    }

    @Test
    fun marksDrmHintFromKodiPropButDoesNotDecodeLicense() {
        val m3u = """
            #EXTM3U
            #KODIPROP:inputstream.adaptive.license_type=com.widevine.alpha
            #EXTINF:-1 group-title="Premium",Protected
            https://example.com/drm.mpd
            #EXTINF:-1 group-title="Free",Open
            https://example.com/free.m3u8
        """.trimIndent()
        val channels = M3uParser.parse(m3u).channels
        assertEquals(2, channels.size)
        assertTrue(channels[0].drmHint)
        assertFalse(channels[1].drmHint)
    }

    @Test
    fun detectsHlsMasterAsSingleStream() {
        val hls = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=800000
            https://example.com/hi.m3u8
        """.trimIndent()
        val result = M3uParser.parse(hls)
        assertTrue(result.singleStream)
        assertTrue(result.channels.isEmpty())
    }

    @Test
    fun emptyPlaylist() {
        val result = M3uParser.parse("#EXTM3U\n")
        assertTrue(result.channels.isEmpty())
        assertFalse(result.singleStream)
    }

    @Test
    fun extractsEpgUrlsFromHeader() {
        val m3u = """
            #EXTM3U url-tvg="http://epg.example/guide.xml.gz" x-tvg-url="https://epg.example/alt.xml" tvg-shift="0"
            #EXTINF:-1 tvg-id="ch1" tvg-name="One",One
            http://example.com/1.ts
        """.trimIndent()
        val result = M3uParser.parse(m3u)
        assertEquals(listOf("http://epg.example/guide.xml.gz", "https://epg.example/alt.xml"), result.epgUrls)
        assertEquals("One", result.channels[0].tvgName)
        assertEquals("ch1", result.channels[0].tvgId)
    }

    @Test
    fun extractsMultipleCommaSeparatedEpgUrls() {
        val urls = M3uParser.extractEpgUrls("""#EXTM3U url-tvg="http://a.example/1.xml,http://b.example/2.xml.gz"""")
        assertEquals(listOf("http://a.example/1.xml", "http://b.example/2.xml.gz"), urls)
    }

    @Test
    fun httpUrlCheck() {
        assertTrue(M3uParser.isHttpUrl("https://cdn.example/list.m3u"))
        assertTrue(M3uParser.isHttpUrl("HTTP://example.com/a"))
        assertFalse(M3uParser.isHttpUrl("ftp://example.com/a"))
        assertFalse(M3uParser.isHttpUrl("javascript:alert(1)"))
        assertFalse(M3uParser.isHttpUrl(""))
    }
}
