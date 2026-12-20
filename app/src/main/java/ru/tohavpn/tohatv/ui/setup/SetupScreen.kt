package ru.tohavpn.tohatv.ui.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.tohavpn.tohatv.R
import ru.tohavpn.tohatv.TohaTvApp
import ru.tohavpn.tohatv.data.EmptyPlaylistException
import ru.tohavpn.tohatv.data.InvalidPlaylistUrlException
import ru.tohavpn.tohatv.data.M3uParser
import ru.tohavpn.tohatv.data.PlaylistFetchException
import ru.tohavpn.tohatv.ui.branding.TohaVpnCredit
import ru.tohavpn.tohatv.ui.theme.TextSecondary

@Composable
fun SetupScreen(onLoaded: () -> Unit) {
    val app = LocalContext.current.applicationContext as TohaTvApp
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var url by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (loading) return
        keyboard?.hide()
        val trimmed = url.trim()
        if (!M3uParser.isHttpUrl(trimmed)) {
            error = "Вставьте ссылку http:// или https:// на плейлист M3U/M3U8"
            return
        }
        loading = true
        error = null
        scope.launch {
            try {
                app.repository.importFromUrl(trimmed)
                onLoaded()
            } catch (_: InvalidPlaylistUrlException) {
                error = "Вставьте ссылку http:// или https:// на плейлист M3U/M3U8"
            } catch (e: PlaylistFetchException) {
                error = if (e.code > 0) {
                    "Не удалось скачать плейлист (код ${e.code}). Проверьте ссылку."
                } else {
                    "Не удалось скачать плейлист. Проверьте ссылку и сеть."
                }
            } catch (_: EmptyPlaylistException) {
                error = "В файле нет каналов. Нужен обычный плейлист M3U с #EXTINF."
            } catch (_: Exception) {
                error = "Не удалось загрузить плейлист. Проверьте ссылку и сеть."
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo_tv),
            contentDescription = "TohaTV",
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.height(16.dp))
        Text("TohaTV", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Плеер M3U/M3U8 для телефона. Ссылку на плейлист вводите только здесь — она хранится на устройстве в зашифрованном виде и никуда не отправляется.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(
            value = url,
            onValueChange = {
                url = it
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ссылка на плейлист") },
            placeholder = { Text("https://…/playlist.m3u") },
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (visible) "Скрыть ссылку" else "Показать ссылку",
                    )
                }
            },
            enabled = !loading,
            isError = error != null,
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { submit() },
            enabled = !loading && url.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("Загрузить плейлист")
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "На TV.Team выберите профиль Televizo и скопируйте ссылку на плейлист. Не присылайте её в чаты и не сохраняйте в скриншотах.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        TohaVpnCredit()
    }
}
