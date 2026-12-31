package app.tickle.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.tickle.ui.theme.TickleTheme

/** A round swatch; null draws the "no color" swatch, a ring with a little slash. */
@Composable
fun Swatch(color: Color?, selected: Boolean, label: String, onClick: () -> Unit) {
    val colors = TickleTheme.colors
    // A 0.dp border still draws a hairline, so fade the color instead of the width.
    val outline by animateColorAsState(
        if (selected) colors.text.copy(alpha = 0.55f) else Color.Transparent,
        label = "outline",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = label
            }
            .border(2.dp, outline, CircleShape)
            .padding(5.dp),
    ) {
        if (color != null) {
            Box(Modifier.size(26.dp).background(color, CircleShape))
        } else {
            Box(
                Modifier
                    .size(24.dp)
                    .border(1.5.dp, colors.ring, CircleShape)
                    .drawBehind {
                        drawLine(
                            color = colors.ring,
                            start = Offset(size.width * 0.28f, size.height * 0.72f),
                            end = Offset(size.width * 0.72f, size.height * 0.28f),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    },
            )
        }
    }
}
