package ru.tohavpn.tohatv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.tohavpn.tohatv.data.AppPrefs
import ru.tohavpn.tohatv.data.EmptyPlaylistException
import ru.tohavpn.tohatv.data.EpgRepository
import ru.tohavpn.tohatv.data.FavoritesStore
import ru.tohavpn.tohatv.data.NoPlaylistException
import ru.tohavpn.tohatv.data.PlaylistFetchException
import ru.tohavpn.tohatv.data.PlaylistRepository
import ru.tohavpn.tohatv.data.model.Channel
import ru.tohavpn.tohatv.data.model.NowNext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class ChannelFilter {
    data object All : ChannelFilter()
    data object Favorites : ChannelFilter()
    data class Group(val name: String) : ChannelFilter()
}

data class AppUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val all: List<Channel> = emptyList(),
    val visible: List<Channel> = emptyList(),
    val groups: List<String> = emptyList(),
    val query: String = "",
    val filter: ChannelFilter = ChannelFilter.All,
    val favoriteKeys: Set<String> = emptySet(),
    val error: String? = null,
    val epgStatus: String = "Программа передач ещё не загружена",
    val epgReady: Boolean = false,
    val epgTick: Int = 0,
    val fillVideo: Boolean = true,
    val hasEpgUrl: Boolean = false,
)

class AppViewModel(
    private val repository: PlaylistRepository,
    private val favoritesStore: FavoritesStore,
    private val epgRepository: EpgRepository,
    private val prefs: AppPrefs,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AppUiState(
            favoriteKeys = favoritesStore.keys(),
            fillVideo = prefs.fillVideo,
        ),
    )
    val state: StateFlow<AppUiState> = _state

    init {
        refresh(force = false)
    }

    fun epgFor(channel: Channel): NowNext? = epgRepository.forChannel(channel)

    fun epgLine(channel: Channel): String? {
        val n = epgRepository.forChannel(channel) ?: return null
        val title = n.nowTitle ?: return n.nextTitle?.let { "далее: $it" }
        val until = if (n.nowStop > 0) " до ${formatHm(n.nowStop)}" else ""
        return title + until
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

    fun setFillVideo(value: Boolean) {
        prefs.fillVideo = value
        _state.update { it.copy(fillVideo = value) }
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
                var snap = repository.load(forceRefresh = force)
                if (snap.fromLegacyCache && snap.epgUrls.isEmpty() && !force) {
                    try {
                        snap = repository.load(forceRefresh = true)
                    } catch (_: Exception) {
                        // Keep cached channels; EPG may still be missing.
                    }
                }
                val groups = snap.channels.map { it.group }.distinct().sorted()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        all = snap.channels,
                        groups = groups,
                        error = null,
                        hasEpgUrl = snap.epgUrls.isNotEmpty(),
                    ).recompute()
                }
                loadEpg(snap.epgUrls)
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

    fun refreshEpg() {
        viewModelScope.launch {
            val snap = try {
                repository.load(forceRefresh = false)
            } catch (_: Exception) {
                _state.update { it.copy(epgStatus = "Сначала загрузите плейлист.") }
                return@launch
            }
            _state.update {
                it.copy(epgStatus = "Загрузка программы передач…", epgReady = false, hasEpgUrl = snap.epgUrls.isNotEmpty())
            }
            loadEpg(snap.epgUrls)
        }
    }

    fun clearPlaylist() {
        epgRepository.clear()
        repository.clearAll()
    }

    private suspend fun loadEpg(urls: List<String>) {
        if (urls.isEmpty()) {
            _state.update {
                it.copy(
                    epgStatus = "В плейлисте нет ссылки на программу передач (url-tvg).",
                    epgReady = false,
                    epgTick = it.epgTick + 1,
                )
            }
            return
        }
        _state.update { it.copy(epgStatus = "Загрузка программы передач…") }
        val count = withContext(Dispatchers.IO) { epgRepository.load(urls) }
        _state.update {
            it.copy(
                epgReady = count > 0,
                epgStatus = when {
                    count > 0 -> "Программа передач: $count каналов"
                    count == -1 -> "В плейлисте нет ссылки на программу передач (url-tvg)."
                    else -> "Не удалось скачать программу передач. Обновите её в разделе «Ещё»."
                },
                epgTick = it.epgTick + 1,
            )
        }
    }

    private fun AppUiState.recompute(): AppUiState {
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

    private fun formatHm(ms: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

    class Factory(
        private val repository: PlaylistRepository,
        private val favoritesStore: FavoritesStore,
        private val epgRepository: EpgRepository,
        private val prefs: AppPrefs,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(repository, favoritesStore, epgRepository, prefs) as T
        }
    }
}
