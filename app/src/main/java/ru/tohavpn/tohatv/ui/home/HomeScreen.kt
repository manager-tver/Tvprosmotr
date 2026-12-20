package ru.tohavpn.tohatv.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.tohavpn.tohatv.R
import ru.tohavpn.tohatv.ui.AppViewModel
import ru.tohavpn.tohatv.ui.branding.TohaVpnCredit
import ru.tohavpn.tohatv.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    onOpenChannels: () -> Unit,
    onOpenFavorites: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val favCount = state.favoriteKeys.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo_tv),
            contentDescription = "TohaTV",
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.height(12.dp))
        Text("TohaTV", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Плеер IPTV для телефона",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            if (state.loading) "Загрузка плейлиста…" else "${state.all.size} каналов · $favCount в избранном",
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            state.epgStatus,
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onOpenChannels,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("К каналам")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenFavorites,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Избранное")
        }
        Spacer(Modifier.height(36.dp))
        TohaVpnCredit()
        Spacer(Modifier.height(8.dp))
    }
}
