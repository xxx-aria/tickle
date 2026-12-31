package app.tickle.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalTickleColors = staticCompositionLocalOf { LightColors }

object TickleTheme {
    val colors: TickleColors
        @Composable @ReadOnlyComposable get() = LocalTickleColors.current
}

@Composable
fun TickleTheme(content: @Composable () -> Unit) {
    val c = LightColors
    val scheme = lightColorScheme(
        primary = c.accent,
        onPrimary = c.onAccent,
        background = c.background,
        onBackground = c.text,
        surface = c.card,
        onSurface = c.text,
        onSurfaceVariant = c.muted,
        surfaceContainerLow = c.card,
        surfaceContainerHigh = c.card,
    )
    CompositionLocalProvider(LocalTickleColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
