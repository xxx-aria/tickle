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

/** Theme color families; the user picks one in settings. Stored by name. */
enum class Accent { Pink, Green, Lavender, Blue, Peach }

/** The parts of a palette that change with the accent; highlight and danger colors stay put. */
private data class Tint(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val ring: Color,
)

private val LightTints = mapOf(
    Accent.Pink to Tint(Color(0xFFFFF8F3), Color(0xFFFFFFFF), Color(0xFF4A3F45), Color(0xFFB3A6AD), Color(0xFFFF8FA3), Color(0xFFEBDCE2)),
    Accent.Green to Tint(Color(0xFFF6FAF5), Color(0xFFFFFFFF), Color(0xFF3E4A43), Color(0xFFA2B0A7), Color(0xFF6CC69B), Color(0xFFD6E9DD)),
    Accent.Lavender to Tint(Color(0xFFFAF7FD), Color(0xFFFFFFFF), Color(0xFF463F4D), Color(0xFFACA5B5), Color(0xFFB49AF0), Color(0xFFE3DAF2)),
    Accent.Blue to Tint(Color(0xFFF5F9FC), Color(0xFFFFFFFF), Color(0xFF3E4650), Color(0xFFA3ACB6), Color(0xFF7DB7EC), Color(0xFFD7E5F2)),
    Accent.Peach to Tint(Color(0xFFFFF8F2), Color(0xFFFFFFFF), Color(0xFF4B4038), Color(0xFFB5A79C), Color(0xFFFFAA7A), Color(0xFFF2DFD2)),
)

private val DarkTints = mapOf(
    Accent.Pink to Tint(Color(0xFF1E1A1D), Color(0xFF2A2428), Color(0xFFF2E8ED), Color(0xFF9D9097), Color(0xFFFF8FA3), Color(0xFF4A4046)),
    Accent.Green to Tint(Color(0xFF191D1B), Color(0xFF232926), Color(0xFFE8F2EC), Color(0xFF8F9D95), Color(0xFF7FD6AA), Color(0xFF3C4A42)),
    Accent.Lavender to Tint(Color(0xFF1C1A1F), Color(0xFF27242C), Color(0xFFEEE8F4), Color(0xFF978F9F), Color(0xFFC2ADF5), Color(0xFF463F50)),
    Accent.Blue to Tint(Color(0xFF191C1F), Color(0xFF23272B), Color(0xFFE8EEF4), Color(0xFF8F979F), Color(0xFF8FC4F2), Color(0xFF3C4550)),
    Accent.Peach to Tint(Color(0xFF1E1B19), Color(0xFF2A2522), Color(0xFFF4ECE6), Color(0xFF9F948C), Color(0xFFFFB48A), Color(0xFF4D423B)),
)

/** The full palette for a light or dark theme in the given accent. */
fun tickleColors(dark: Boolean, accent: Accent = Accent.Pink): TickleColors {
    val tint = (if (dark) DarkTints else LightTints).getValue(accent)
    return (if (dark) DarkColors else LightColors).copy(
        background = tint.background,
        card = tint.card,
        text = tint.text,
        muted = tint.muted,
        accent = tint.accent,
        ring = tint.ring,
    )
}
