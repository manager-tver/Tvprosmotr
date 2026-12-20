package ru.tohavpn.tohatv.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import ru.tohavpn.tohatv.data.model.Channel
import ru.tohavpn.tohatv.data.model.NowNext
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class EpgIndex(
    private val byId: Map<String, NowNext>,
    private val byName: Map<String, NowNext>,
) {
    fun forChannel(channel: Channel): NowNext? {
        channel.tvgId?.trim()?.lowercase(Locale.ROOT)?.let { id ->
            byId[id]?.let { return it }
        }
        channel.tvgName?.trim()?.lowercase(Locale.ROOT)?.let { n ->
            byName[n]?.let { return it }
        }
        return byName[channel.name.trim().lowercase(Locale.ROOT)]
    }

    val size: Int get() = byId.size

    companion object {
        val Empty = EpgIndex(emptyMap(), emptyMap())
    }
}

/**
 * Streaming XMLTV parser. Keeps only the current and next programme in a time window.
 */
object XmlTvParser {

    fun parse(input: InputStream, nowMs: Long, horizonMs: Long = 12 * 60 * 60 * 1000L): EpgIndex {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val xpp = factory.newPullParser()
        xpp.setInput(input, null)

        val idToNames = HashMap<String, MutableList<String>>()
        val window = ArrayList<Triple<String, Long, Prog>>(256)
        val until = nowMs + horizonMs

        var event = xpp.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (xpp.name) {
                    "channel" -> readChannel(xpp, idToNames)
                    "programme" -> readProgramme(xpp, nowMs, until, window)
                    else -> {}
                }
            }
            event = xpp.next()
        }

        val byId = HashMap<String, NowNext>()
        window.groupBy { it.first }.forEach { (chId, list) ->
            val sorted = list.sortedBy { it.second }
            var now: Prog? = null
            var next: Prog? = null
            for (item in sorted) {
                val p = item.third
                if (p.start <= nowMs && nowMs < p.stop) {
                    now = p
                } else if (p.start >= nowMs) {
                    next = p
                    break
                }
            }
            if (now == null && next == null) return@forEach
            byId[chId] = NowNext(
                nowTitle = now?.title,
                nowStart = now?.start ?: 0L,
                nowStop = now?.stop ?: 0L,
                nextTitle = next?.title,
            )
        }

        val byName = HashMap<String, NowNext>()
        for ((id, names) in idToNames) {
            val nn = byId[id] ?: continue
            for (n in names) {
                byName[n] = nn
            }
        }
        return EpgIndex(byId, byName)
    }

    private data class Prog(val title: String?, val start: Long, val stop: Long)

    private fun readChannel(xpp: XmlPullParser, into: HashMap<String, MutableList<String>>) {
        val id = xpp.getAttributeValue(null, "id")?.trim()?.lowercase(Locale.ROOT)
        if (id.isNullOrEmpty()) {
            skip(xpp)
            return
        }
        val names = into.getOrPut(id) { ArrayList() }
        var event = xpp.next()
        while (!(event == XmlPullParser.END_TAG && xpp.name == "channel")) {
            if (event == XmlPullParser.START_TAG && xpp.name == "display-name") {
                val text = xpp.nextText().trim()
                if (text.isNotEmpty()) names += text.lowercase(Locale.ROOT)
            }
            event = xpp.next()
        }
    }

    private fun readProgramme(
        xpp: XmlPullParser,
        nowMs: Long,
        until: Long,
        into: ArrayList<Triple<String, Long, Prog>>,
    ) {
        val ch = xpp.getAttributeValue(null, "channel")?.trim()?.lowercase(Locale.ROOT)
        val start = parseXmlTvTime(xpp.getAttributeValue(null, "start"))
        val stop = parseXmlTvTime(xpp.getAttributeValue(null, "stop"))
        var title: String? = null
        var event = xpp.next()
        while (!(event == XmlPullParser.END_TAG && xpp.name == "programme")) {
            if (event == XmlPullParser.START_TAG && xpp.name == "title" && title == null) {
                title = xpp.nextText().trim().ifBlank { null }
            } else if (event == XmlPullParser.START_TAG) {
                skip(xpp)
            }
            event = xpp.next()
        }
        if (ch.isNullOrEmpty() || start == 0L || stop == 0L) return
        if (stop <= nowMs || start >= until) return
        into += Triple(ch, start, Prog(title, start, stop))
    }

    private fun skip(xpp: XmlPullParser) {
        var depth = 1
        while (depth > 0) {
            when (xpp.next()) {
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.END_DOCUMENT -> return
            }
        }
    }

    internal fun parseXmlTvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val compact = raw.trim()
        if (compact.length < 14) return 0L
        val timePart = compact.substring(0, 14)
        val tzRaw = compact.substring(14).trim().replace(":", "")
        val tz = when {
            tzRaw.isEmpty() -> " +0000"
            tzRaw.startsWith("+") || tzRaw.startsWith("-") -> " $tzRaw"
            else -> " $tzRaw"
        }
        return try {
            val sdf = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse("$timePart$tz")?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
