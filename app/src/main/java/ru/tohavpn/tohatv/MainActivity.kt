package ru.tohavpn.tohatv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import ru.tohavpn.tohatv.ui.TohaTvRoot
import ru.tohavpn.tohatv.ui.theme.TohaTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            enableEdgeToEdge()
        } catch (_: Throwable) {
            // Some OEM skins reject edge-to-edge; the app must still open.
        }
        setContent {
            TohaTvTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TohaTvRoot()
                }
            }
        }
    }
}
