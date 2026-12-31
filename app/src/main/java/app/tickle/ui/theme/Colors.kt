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
    /** Armed delete button. */
    val danger: Color,
    /** Row background and time color while an item's time window is open. */
    val now: Color,
    val nowText: Color,
    /** Row background and time color once the window passed unchecked. */
    val missed: Color,
    val missedText: Color,
)

/** Pastel tag colors; an item's `color` is an index into this list. */
val TagColors = listOf(
    Color(0xFFFFB3C1), // pink
    Color(0xFFFFCBA4), // peach
    Color(0xFFFFE08A), // butter
    Color(0xFFADE8CF), // mint
    Color(0xFFA7D3F5), // sky
    Color(0xFFCDB8F6), // lavender
)

fun tagColor(index: Int?): Color? = index?.let { TagColors.getOrNull(it) }

val LightColors = TickleColors(
    background = Color(0xFFFFF8F3),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF4A3F45),
    muted = Color(0xFFB3A6AD),
    accent = Color(0xFFFF8FA3),
    onAccent = Color(0xFFFFFFFF),
    ring = Color(0xFFEBDCE2),
    danger = Color(0xFFF07C7C),
    now = Color(0xFFFFF3C7),
    nowText = Color(0xFFB98516),
    missed = Color(0xFFFFE3E0),
    missedText = Color(0xFFDB6767),
)

val DarkColors = TickleColors(
    background = Color(0xFF1E1A1D),
    card = Color(0xFF2A2428),
    text = Color(0xFFF2E8ED),
    muted = Color(0xFF9D9097),
    accent = Color(0xFFFF8FA3),
    onAccent = Color(0xFFFFFFFF),
    ring = Color(0xFF4A4046),
    danger = Color(0xFFE56B6B),
    now = Color(0xFF453C22),
    nowText = Color(0xFFF2C766),
    missed = Color(0xFF4A2B2D),
    missedText = Color(0xFFF08A8A),
)
