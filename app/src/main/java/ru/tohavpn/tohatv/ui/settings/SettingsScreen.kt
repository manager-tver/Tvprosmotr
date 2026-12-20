package ru.tohavpn.tohatv.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.tohavpn.tohatv.BuildConfig
import ru.tohavpn.tohatv.ui.AppViewModel
import ru.tohavpn.tohatv.ui.branding.TohaVpnCredit
import ru.tohavpn.tohatv.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    onChangePlaylist: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Видео на весь экран", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "В горизонтали картинка заполняет телефон (края кадра могут обрезаться).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = state.fillVideo,
                onCheckedChange = vm::setFillVideo,
            )
        }

        Spacer(Modifier.height(24.dp))
        Text("Плейлист и программа", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(state.epgStatus, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { vm.refresh(force = true) },
            enabled = !state.loading && !state.refreshing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Обновить плейлист")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { vm.refreshEpg() },
            enabled = !state.loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Обновить программу передач")
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { confirmClear = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Сменить ссылку плейлиста")
        }

        Spacer(Modifier.height(28.dp))
        Text("О приложении", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "TohaTV ${BuildConfig.VERSION_NAME} — плеер обычных плейлистов M3U/M3U8 для Android-телефона. Программа передач берётся из url-tvg / XMLTV в заголовке плейлиста, как в Televizo.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Потоки с DRM не воспроизводятся и не обходятся. Ссылка на подписку хранится только на этом телефоне.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(28.dp))
        TohaVpnCredit()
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
