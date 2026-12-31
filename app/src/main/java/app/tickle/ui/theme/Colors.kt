package app.tickle.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class TickleColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    /** Check fill and primary buttons. */
    val accent: Color,
    val onAccent: Color,
    /** Outline of an unchecked circle. */
    val ring: Color,
)

val LightColors = TickleColors(
    background = Color(0xFFFFF8F3),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF4A3F45),
    muted = Color(0xFFB3A6AD),
    accent = Color(0xFFFF8FA3),
    onAccent = Color(0xFFFFFFFF),
    ring = Color(0xFFEBDCE2),
)
