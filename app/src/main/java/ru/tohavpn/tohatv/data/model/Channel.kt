package ru.tohavpn.tohatv.data.model

data class Channel(
    val name: String,
    val url: String,
    val group: String,
    val logoUrl: String?,
    val tvgId: String?,
    val tvgName: String? = null,
    val drmHint: Boolean = false,
) {
    fun favoriteKey(): String = "$group|$name"

    override fun toString(): String = "Channel(name=$name, group=$group, drm=$drmHint)"
}

data class PlaylistSnapshot(
    val channels: List<Channel>,
    val epgUrls: List<String>,
    val fromLegacyCache: Boolean = false,
)

data class NowNext(
    val nowTitle: String?,
    val nowStart: Long,
    val nowStop: Long,
    val nextTitle: String?,
)
