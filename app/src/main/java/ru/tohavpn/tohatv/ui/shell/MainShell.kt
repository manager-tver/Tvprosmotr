package ru.tohavpn.tohatv.ui.shell

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.tohavpn.tohatv.TohaTvApp
import ru.tohavpn.tohatv.ui.AppViewModel
import ru.tohavpn.tohatv.ui.ChannelFilter
import ru.tohavpn.tohatv.ui.channels.ChannelListScreen
import ru.tohavpn.tohatv.ui.home.HomeScreen
import ru.tohavpn.tohatv.ui.settings.SettingsScreen
import ru.tohavpn.tohatv.ui.theme.Navy

private enum class Tab { Home, Channels, Favorites, More }

@Composable
fun MainShell(onChangePlaylist: () -> Unit) {
    val app = LocalContext.current.applicationContext as TohaTvApp
    val vm: AppViewModel = viewModel(
        factory = AppViewModel.Factory(
            app.repository,
            app.favoritesStore,
            app.epgRepository,
            app.prefs,
        ),
    )
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Navy) {
                NavigationBarItem(
                    selected = tab == Tab.Home,
                    onClick = { tab = Tab.Home },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    label = { Text("Главная") },
                )
                NavigationBarItem(
                    selected = tab == Tab.Channels,
                    onClick = {
                        vm.setFilter(ChannelFilter.All)
                        tab = Tab.Channels
                    },
                    icon = { Icon(Icons.Outlined.Tv, contentDescription = null) },
                    label = { Text("Каналы") },
                )
                NavigationBarItem(
                    selected = tab == Tab.Favorites,
                    onClick = {
                        vm.setFilter(ChannelFilter.Favorites)
                        tab = Tab.Favorites
                    },
                    icon = { Icon(Icons.Outlined.Star, contentDescription = null) },
                    label = { Text("Избранное") },
                )
                NavigationBarItem(
                    selected = tab == Tab.More,
                    onClick = { tab = Tab.More },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text("Ещё") },
                )
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.Home -> HomeScreen(
                vm = vm,
                modifier = modifier,
                onOpenChannels = {
                    vm.setFilter(ChannelFilter.All)
                    tab = Tab.Channels
                },
                onOpenFavorites = {
                    vm.setFilter(ChannelFilter.Favorites)
                    tab = Tab.Favorites
                },
            )
            Tab.Channels -> ChannelListScreen(
                vm = vm,
                modifier = modifier,
                title = "Каналы",
                showGroups = true,
            )
            Tab.Favorites -> ChannelListScreen(
                vm = vm,
                modifier = modifier,
                title = "Избранное",
                showGroups = false,
            )
            Tab.More -> SettingsScreen(
                vm = vm,
                modifier = modifier,
                onChangePlaylist = onChangePlaylist,
            )
        }
    }
}
