package ru.tohavpn.tohatv.data

import ru.tohavpn.tohatv.data.model.Channel
import java.net.URI

/**
 * Parser for ordinary IPTV M3U/M3U8 playlists (EXTINF + URL).
 * Does not interpret DRM license options or extra player headers.
 */
object M3uParser {

    private val ATTR = Regex("""([\w-]+)\s*=\s*"([^"]*)"""")
    private val EPG_ATTR = Regex(
        """(?i)(?:url-tvg|x-tvg-url|tvg-url)\s*=\s*(?:"([^"]+)"|'([^']+)'|(\S+))""",
    )

    data class Result(
        val channels: List<Channel>,
        val singleStream: Boolean,
        val epgUrls: List<String> = emptyList(),
    )

    fun parse(content: String): Result {
        val text = content
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val lines = text.lines()
        val epgUrls = extractEpgUrls(text)

        val hasExtInf = lines.any { it.trimStart().startsWith("#EXTINF", ignoreCase = true) }
        val isHls = lines.any { line ->
            val t = line.trimStart()
            t.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) ||
                t.startsWith("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                t.startsWith("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true) ||
                t.startsWith("#EXT-X-PLAYLIST-TYPE", ignoreCase = true)
        }
        if (isHls && !hasExtInf) {
            return Result(channels = emptyList(), singleStream = true, epgUrls = epgUrls)
        }

        val channels = ArrayList<Channel>()
        var pending: Inf? = null
        var pendingGroup: String? = null
        var drmHint = false

        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    pending = parseExtInf(line)
                    pending?.group?.let { pendingGroup = it }
                }
                line.startsWith("#EXTGRP", ignoreCase = true) -> {
                    pendingGroup = line.substringAfter(':').trim().ifBlank { null }
                }
                line.startsWith("#KODIPROP", ignoreCase = true) -> {
                    val lower = line.lowercase()
                    if ("license" in lower || "drm" in lower ||
                        "widevine" in lower || "playready" in lower || "clearkey" in lower
                    ) {
                        drmHint = true
                    }
                }
                line.startsWith("#") -> {
                    // Ignore EXTVLCOPT and other vendor directives (no header spoofing).
                }
                else -> {
                    if (!isHttpUrl(line)) {
                        pending = null
                        drmHint = false
                        continue
                    }
                    val inf = pending
                    val name = inf?.name?.ifBlank { null } ?: fallbackName(line)
                    val group = inf?.group?.ifBlank { null }
                        ?: pendingGroup?.ifBlank { null }
                        ?: "Другие"
                    channels += Channel(
                        name = name,
                        url = line,
                        group = group,
                        logoUrl = inf?.logo?.ifBlank { null },
                        tvgId = inf?.tvgId?.ifBlank { null },
                        tvgName = inf?.tvgName?.ifBlank { null },
                        drmHint = drmHint,
                    )
                    pending = null
                    drmHint = false
                }
            }
        }
        return Result(channels = channels, singleStream = false, epgUrls = epgUrls)
    }

    fun extractEpgUrls(content: String): List<String> {
        val found = LinkedHashSet<String>()
        for (match in EPG_ATTR.findAll(content)) {
            val raw = match.groupValues[1].ifBlank {
                match.groupValues[2].ifBlank { match.groupValues[3] }
            }
            raw.split(',', '|', ';').map { it.trim() }.filter { isHttpUrl(it) }.forEach { found += it }
        }
        return found.toList()
    }

    private data class Inf(
        val name: String,
        val group: String?,
        val logo: String?,
        val tvgId: String?,
        val tvgName: String?,
    )

    private fun parseExtInf(line: String): Inf {
        val payload = line.substringAfter(':', "")
        var i = 0
        while (i < payload.length && payload[i] in "+-0123456789.") i++
        val rest = payload.substring(i).trimStart()
        val comma = firstUnquotedComma(rest)
        val attrPart: String
        val namePart: String
        if (comma >= 0) {
            attrPart = rest.substring(0, comma)
            namePart = rest.substring(comma + 1).trim()
        } else {
            attrPart = rest
            namePart = ""
        }
        val attrs = ATTR.findAll(attrPart)
            .associate { it.groupValues[1].lowercase() to it.groupValues[2] }
        val tvgName = attrs["tvg-name"]
        val name = namePart.ifBlank { tvgName.orEmpty() }
        return Inf(
            name = name.trim(),
            group = attrs["group-title"]?.trim(),
            logo = (attrs["tvg-logo"] ?: attrs["logo"])?.trim(),
            tvgId = attrs["tvg-id"]?.trim(),
            tvgName = tvgName?.trim(),
        )
    }

    private fun firstUnquotedComma(s: String): Int {
        var inQuotes = false
        for (i in s.indices) {
            when (s[i]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) return i
            }
        }
        return -1
    }

    fun isHttpUrl(value: String): Boolean {
        val t = value.trim()
        return t.startsWith("http://", ignoreCase = true) ||
            t.startsWith("https://", ignoreCase = true)
    }

    private fun fallbackName(url: String): String {
        return try {
            val path = URI(url).path?.trim('/') ?: ""
            path.substringAfterLast('/').substringBefore('?').ifBlank { "Поток" }
        } catch (_: Exception) {
            "Поток"
        }
    }
}
