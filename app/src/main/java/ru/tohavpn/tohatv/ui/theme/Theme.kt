package ru.tohavpn.tohatv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF0B1220)
val NavyCard = Color(0xFF11192E)
val NavyElevated = Color(0xFF1A2744)
val Accent = Color(0xFF5B8CFF)
val AccentCyan = Color(0xFF3EE0C0)
val TextPrimary = Color(0xFFF2F5FF)
val TextSecondary = Color(0xFF9AA6C3)
val Danger = Color(0xFFFF8A80)

private val Scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    secondary = AccentCyan,
    onSecondary = Navy,
    background = Navy,
    onBackground = TextPrimary,
    surface = NavyCard,
    onSurface = TextPrimary,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = TextSecondary,
    error = Danger,
    onError = Navy,
)

@Composable
fun TohaTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        content = content,
    )
}
