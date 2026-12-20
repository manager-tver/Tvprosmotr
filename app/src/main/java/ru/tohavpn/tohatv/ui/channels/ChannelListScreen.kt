package ru.tohavpn.tohatv.ui.channels

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import ru.tohavpn.tohatv.TohaTvApp
import ru.tohavpn.tohatv.data.PlaybackSession
import ru.tohavpn.tohatv.data.model.Channel
import ru.tohavpn.tohatv.ui.branding.TohaVpnCredit
import ru.tohavpn.tohatv.ui.player.PlayerActivity
import ru.tohavpn.tohatv.ui.theme.Navy
import ru.tohavpn.tohatv.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelListScreen(onChangePlaylist: () -> Unit) {
    val app = LocalContext.current.applicationContext as TohaTvApp
    val vm: ChannelListViewModel = viewModel(
        factory = ChannelListViewModel.Factory(app.repository, app.favoritesStore),
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            TohaVpnCredit(
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        },
        topBar = {
            TopAppBar(
                title = { Text("TohaTV") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Navy),
                actions = {
                    IconButton(
                        onClick = { vm.refresh(force = true) },
                        enabled = !state.loading && !state.refreshing,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
                    }
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Меню")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Изменить ссылку плейлиста") },
                            onClick = {
                                menu = false
                                confirmClear = true
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::setQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Поиск каналов") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.filter is ChannelFilter.All,
                        onClick = { vm.setFilter(ChannelFilter.All) },
                        label = { Text("Все") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter is ChannelFilter.Favorites,
                        onClick = { vm.setFilter(ChannelFilter.Favorites) },
                        label = { Text("Избранное") },
                    )
                }
                items(state.groups, key = { it }) { group ->
                    FilterChip(
                        selected = (state.filter as? ChannelFilter.Group)?.name == group,
                        onClick = { vm.setFilter(ChannelFilter.Group(group)) },
                        label = { Text(group) },
                    )
                }
            }
            when {
                state.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    if (state.error != null) {
                        Text(
                            state.error!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    if (state.visible.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                if (state.filter is ChannelFilter.Favorites) {
                                    "В избранном пока ничего нет"
                                } else {
                                    "Ничего не найдено"
                                },
                                color = TextSecondary,
                            )
                        }
                    } else {
                        Text(
                            "${state.visible.size} каналов",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(state.visible, key = { index, ch -> "${ch.favoriteKey()}#$index" }) { _, ch ->
                                ChannelRow(
                                    channel = ch,
                                    favorite = ch.favoriteKey() in state.favoriteKeys,
                                    onClick = {
                                        val list = state.visible
                                        val idx = list.indexOf(ch).coerceAtLeast(0)
                                        PlaybackSession.channels = list
                                        PlaybackSession.startIndex = idx
                                        context.startActivity(Intent(context, PlayerActivity::class.java))
                                    },
                                    onToggleFavorite = { vm.toggleFavorite(ch) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Сменить плейлист?") },
            text = { Text("Ссылка будет удалена с устройства. Избранное останется.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        vm.clearPlaylist()
                        onChangePlaylist()
                    },
                ) { Text("Удалить ссылку") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun ChannelRow(
    channel: Channel,
    favorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!channel.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.logoUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    Icons.Outlined.Tv,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = TextSecondary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                channel.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append(channel.group)
                    if (channel.drmHint) append(" · DRM")
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite) {
            if (favorite) {
                Icon(Icons.Filled.Star, contentDescription = "Убрать из избранного")
            } else {
                Icon(Icons.Outlined.StarBorder, contentDescription = "В избранное")
            }
        }
    }
}
