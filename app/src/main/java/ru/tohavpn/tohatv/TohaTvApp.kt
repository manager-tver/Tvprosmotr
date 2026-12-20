package ru.tohavpn.tohatv

import android.app.Application
import ru.tohavpn.tohatv.data.AppPrefs
import ru.tohavpn.tohatv.data.EpgRepository
import ru.tohavpn.tohatv.data.FavoritesStore
import ru.tohavpn.tohatv.data.PlaylistRepository
import ru.tohavpn.tohatv.data.SecurePlaylistStore

class TohaTvApp : Application() {
    val playlistStore: SecurePlaylistStore by lazy { SecurePlaylistStore(this) }
    val favoritesStore: FavoritesStore by lazy { FavoritesStore(this) }
    val prefs: AppPrefs by lazy { AppPrefs(this) }
    val epgRepository: EpgRepository by lazy { EpgRepository() }
    val repository: PlaylistRepository by lazy {
        PlaylistRepository(playlistStore, filesDir)
    }
}
