package app.tickle.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.tickle.data.DayEntry
import app.tickle.ui.theme.TickleTheme

private val RowShape = RoundedCornerShape(18.dp)

@Composable
fun ItemRow(entry: DayEntry, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TickleTheme.colors
    val haptic = LocalHapticFeedback.current
    val titleColor by animateColorAsState(
        if (entry.done) colors.muted else colors.text,
        label = "title",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.card)
            .toggleable(value = entry.done, role = Role.Checkbox) {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        CheckCircle(checked = entry.done)
        Spacer(Modifier.width(14.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.bodyLarge,
            color = titleColor,
            textDecoration = if (entry.done) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f),
        )
    }
}
