package ru.tohavpn.tohatv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import ru.tohavpn.tohatv.TohaTvApp
import ru.tohavpn.tohatv.ui.channels.ChannelListScreen
import ru.tohavpn.tohatv.ui.setup.SetupScreen

@Composable
fun TohaTvRoot() {
    val app = LocalContext.current.applicationContext as TohaTvApp
    var hasPlaylist by rememberSaveable {
        mutableStateOf(
            try {
                app.repository.hasUrl()
            } catch (_: Throwable) {
                false
            },
        )
    }

    if (hasPlaylist) {
        ChannelListScreen(onChangePlaylist = { hasPlaylist = false })
    } else {
        SetupScreen(onLoaded = { hasPlaylist = true })
    }
}
