package app.tickle.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Tickle's own little line icons: 24×24 grid, 2px rounded strokes.
 * Icon tints them, so the stroke color here does not matter.
 */
object TickleIcons {
    val Check = icon("check", "M5 12.5l4.5 4.5L19 7.5")
    val Plus = icon("plus", "M12 5v14M5 12h14")
    val Close = icon("close", "M6.5 6.5l11 11M17.5 6.5l-11 11")
    val Pencil = icon(
        "pencil",
        "M4.5 19.5l1-4.2L15.6 5.2a2.1 2.1 0 0 1 3 0l.2.2a2.1 2.1 0 0 1 0 3L8.7 18.5z",
        "M13.8 7l3.2 3.2",
    )
    val Calendar = icon(
        "calendar",
        "M7 4.5h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3v-10a3 3 0 0 1 3-3z",
        "M4 10h16",
        "M8.5 2.5v4M15.5 2.5v4",
    )
    val Sliders = icon(
        "sliders",
        "M4 8h8M18 8h2M4 16h2M12 16h8",
        "M13 8a2 2 0 1 0 4 0a2 2 0 1 0-4 0",
        "M7 16a2 2 0 1 0 4 0a2 2 0 1 0-4 0",
    )
    val Trash = icon(
        "trash",
        "M4.5 7h15",
        "M9.5 7V5.5A1.5 1.5 0 0 1 11 4h2a1.5 1.5 0 0 1 1.5 1.5V7",
        "M6.5 7l.8 11.2a2 2 0 0 0 2 1.8h5.4a2 2 0 0 0 2-1.8L17.5 7",
    )
    val Clock = icon(
        "clock",
        "M4 12a8 8 0 1 0 16 0a8 8 0 1 0-16 0",
        "M12 8v4.2l2.8 1.8",
    )
    // Zero-length segments with round caps render as dots.
    val Grip = icon("grip", "M9 7h.01M15 7h.01M9 12h.01M15 12h.01M9 17h.01M15 17h.01", width = 3f)
    val ChevronLeft = icon("chevron_left", "M14.5 6l-6 6 6 6")
    val ChevronRight = icon("chevron_right", "M9.5 6l6 6-6 6")
    val Sun = icon(
        "sun",
        "M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0",
        "M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4",
    )
    val Moon = icon("moon", "M19.5 14.5A7.5 7.5 0 1 1 9.5 4.5a6 6 0 0 0 10 10z")
    val Sunrise = icon(
        "sunrise",
        "M3.5 18h17",
        "M7.5 18a4.5 4.5 0 0 1 9 0",
        "M12 8.5v2M5.6 11.6l1.4 1.4M18.4 11.6L17 13",
        "M9 21h6",
    )
    val Export = icon(
        "export",
        "M12 15V4M7.5 8.5L12 4l4.5 4.5",
        "M4 14v3a3 3 0 0 0 3 3h10a3 3 0 0 0 3-3v-3",
    )
    val Import = icon(
        "import",
        "M12 4v11M7.5 10.5L12 15l4.5-4.5",
        "M4 14v3a3 3 0 0 0 3 3h10a3 3 0 0 0 3-3v-3",
    )
    /** "Just today": a little sparkle. */
    val Sparkle = icon(
        "sparkle",
        "M11 3.5c.5 3.9 2.1 5.5 6 6-3.9.5-5.5 2.1-6 6-.5-3.9-2.1-5.5-6-6 3.9-.5 5.5-2.1 6-6z",
        "M18 16.5v3.5M16.25 18.25h3.5",
    )
    /** "Every day": looping arrows. */
    val Repeat = icon(
        "repeat",
        "M16.5 3l3 3-3 3",
        "M4.5 11.5v-2A3.5 3.5 0 0 1 8 6h11.5",
        "M7.5 21l-3-3 3-3",
        "M19.5 12.5v2A3.5 3.5 0 0 1 16 18H4.5",
    )
    val Sprout = icon(
        "sprout",
        "M12 20v-7.5",
        "M12 12.5c0-3.6-2.6-6-6.5-6 0 3.6 2.6 6 6.5 6z",
        "M12 10c0-3 2.2-5.2 6-5.2 0 3-2.2 5.2-6 5.2z",
        "M7.5 20h9",
    )
    val Tulip = icon(
        "tulip",
        "M7.5 5.5l2.25 2.5L12 4.5l2.25 3.5 2.25-2.5V10a4.5 4.5 0 0 1-9 0z",
        "M12 14.5V21",
        "M12 18.5c-2.6 0-4.3-1.4-4.8-3.6 2.6 0 4.3 1.4 4.8 3.6z",
    )

    private fun icon(name: String, vararg paths: String, width: Float = 2f): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
