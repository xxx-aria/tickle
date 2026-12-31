package app.tickle.ui.today

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.tickle.ui.theme.TickleTheme

/** Round checkbox that fills with a little bounce when checked. */
@Composable
fun CheckCircle(checked: Boolean, modifier: Modifier = Modifier, ring: Color = TickleTheme.colors.ring) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "check",
    )
    val colors = TickleTheme.colors
    Canvas(modifier.size(26.dp)) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension / 2
        drawCircle(
            color = lerp(ring, colors.accent, progress.coerceIn(0f, 1f)),
            radius = radius - stroke / 2,
            style = Stroke(stroke),
        )
        if (progress > 0.01f) {
            drawCircle(colors.accent, radius = radius * progress.coerceIn(0f, 1.12f))
            val w = size.width
            val h = size.height
            val check = Path().apply {
                moveTo(w * 0.29f, h * 0.52f)
                lineTo(w * 0.44f, h * 0.67f)
                lineTo(w * 0.72f, h * 0.37f)
            }
            drawPath(
                path = check,
                color = colors.onAccent,
                alpha = progress.coerceIn(0f, 1f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
