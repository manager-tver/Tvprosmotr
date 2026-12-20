package ru.tohavpn.tohatv.data

import ru.tohavpn.tohatv.data.model.Channel

/**
 * In-memory hand-off to the player so stream URLs are not placed in Intent extras
 * (those can show up in system logs).
 */
object PlaybackSession {
    @Volatile
    var channels: List<Channel> = emptyList()

    @Volatile
    var startIndex: Int = 0
}
