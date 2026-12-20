package ru.tohavpn.tohatv.data.model

data class Channel(
    val name: String,
    val url: String,
    val group: String,
    val logoUrl: String?,
    val tvgId: String?,
    val drmHint: Boolean = false,
) {
    fun favoriteKey(): String = "$group|$name"

    override fun toString(): String = "Channel(name=$name, group=$group, drm=$drmHint)"
}
