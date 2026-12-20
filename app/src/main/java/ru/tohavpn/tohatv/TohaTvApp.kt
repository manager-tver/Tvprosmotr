package ru.tohavpn.tohatv

import android.app.Application
import ru.tohavpn.tohatv.data.FavoritesStore
import ru.tohavpn.tohatv.data.PlaylistRepository
import ru.tohavpn.tohatv.data.SecurePlaylistStore

class TohaTvApp : Application() {
    lateinit var playlistStore: SecurePlaylistStore
        private set
    lateinit var favoritesStore: FavoritesStore
        private set
    lateinit var repository: PlaylistRepository
        private set

    override fun onCreate() {
        super.onCreate()
        playlistStore = SecurePlaylistStore(this)
        favoritesStore = FavoritesStore(this)
        repository = PlaylistRepository(playlistStore, filesDir)
    }
}
