package ru.tohavpn.tohatv.ui.channels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.tohavpn.tohatv.data.EmptyPlaylistException
import ru.tohavpn.tohatv.data.FavoritesStore
import ru.tohavpn.tohatv.data.NoPlaylistException
import ru.tohavpn.tohatv.data.PlaylistFetchException
import ru.tohavpn.tohatv.data.PlaylistRepository
import ru.tohavpn.tohatv.data.model.Channel

sealed class ChannelFilter {
    data object All : ChannelFilter()
    data object Favorites : ChannelFilter()
    data class Group(val name: String) : ChannelFilter()
}

data class ChannelListState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val all: List<Channel> = emptyList(),
    val visible: List<Channel> = emptyList(),
    val groups: List<String> = emptyList(),
    val query: String = "",
    val filter: ChannelFilter = ChannelFilter.All,
    val favoriteKeys: Set<String> = emptySet(),
    val error: String? = null,
)

class ChannelListViewModel(
    private val repository: PlaylistRepository,
    private val favoritesStore: FavoritesStore,
) : ViewModel() {

    private val _state = MutableStateFlow(
        ChannelListState(favoriteKeys = favoritesStore.keys()),
    )
    val state: StateFlow<ChannelListState> = _state

    init {
        refresh(force = false)
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query).recompute() }
    }

    fun setFilter(filter: ChannelFilter) {
        _state.update { it.copy(filter = filter).recompute() }
    }

    fun toggleFavorite(channel: Channel) {
        val keys = favoritesStore.toggle(channel)
        _state.update { it.copy(favoriteKeys = keys).recompute() }
    }

    fun refresh(force: Boolean) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = it.all.isEmpty(),
                    refreshing = it.all.isNotEmpty(),
                    error = null,
                )
            }
            try {
                val channels = repository.load(forceRefresh = force)
                val groups = channels.map { it.group }.distinct().sorted()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        all = channels,
                        groups = groups,
                        error = null,
                    ).recompute()
                }
            } catch (_: NoPlaylistException) {
                _state.update {
                    it.copy(loading = false, refreshing = false, error = "Ссылка на плейлист не задана.")
                }
            } catch (_: EmptyPlaylistException) {
                _state.update {
                    it.copy(loading = false, refreshing = false, error = "В плейлисте нет каналов.")
                }
            } catch (e: PlaylistFetchException) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = if (it.all.isEmpty()) {
                            if (e.code > 0) {
                                "Не удалось обновить плейлист (код ${e.code})."
                            } else {
                                "Не удалось обновить плейлист. Проверьте сеть."
                            }
                        } else {
                            "Показан сохранённый список: обновить плейлист не удалось."
                        },
                    )
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = "Не удалось загрузить список каналов.",
                    )
                }
            }
        }
    }

    fun clearPlaylist() {
        repository.clearAll()
    }

    private fun ChannelListState.recompute(): ChannelListState {
        val q = query.trim()
        val base = when (val f = filter) {
            ChannelFilter.All -> all
            ChannelFilter.Favorites -> all.filter { it.favoriteKey() in favoriteKeys }
            is ChannelFilter.Group -> all.filter { it.group == f.name }
        }
        val visible = if (q.isEmpty()) {
            base
        } else {
            base.filter { ch ->
                ch.name.contains(q, ignoreCase = true) ||
                    ch.group.contains(q, ignoreCase = true)
            }
        }
        return copy(visible = visible)
    }

    class Factory(
        private val repository: PlaylistRepository,
        private val favoritesStore: FavoritesStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChannelListViewModel(repository, favoritesStore) as T
        }
    }
}
