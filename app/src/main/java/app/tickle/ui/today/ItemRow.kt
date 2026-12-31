package app.tickle.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.data.DayEntry
import app.tickle.time.Highlight
import app.tickle.ui.formatTime
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.theme.tagColor

val RowShape = RoundedCornerShape(18.dp)

/**
 * One checklist row. Normally a tap checks it and a long press opens today's note; in edit mode
 * the check circle gives way to a drag grip and a tap opens the item form.
 * [dragHandle] is applied to the grip.
 */
@Composable
fun ItemRow(
    entry: DayEntry,
    editing: Boolean,
    highlight: Highlight,
    oneTime: Boolean = false,
    onToggle: () -> Unit,
    onNote: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandle: Modifier = Modifier,
) {
    val colors = TickleTheme.colors
    val haptic = LocalHapticFeedback.current
    val crossedOut = entry.done && !editing
    val titleColor by animateColorAsState(if (crossedOut) colors.muted else colors.text, label = "title")
    val background by animateColorAsState(
        when (highlight) {
            Highlight.None -> colors.card
            Highlight.Now -> colors.now
            Highlight.Missed -> colors.missed
        },
        label = "background",
    )
    val timeColor by animateColorAsState(
        when (highlight) {
            Highlight.None -> colors.muted
            Highlight.Now -> colors.nowText
            Highlight.Missed -> colors.missedText
        },
        label = "time",
    )

    val noteLabel = stringResource(R.string.note_hint)
    val action = if (editing) {
        Modifier.clickable(role = Role.Button, onClick = onEdit)
    } else {
        Modifier
            .semantics { toggleableState = ToggleableState(entry.done) }
            .combinedClickable(
                role = Role.Checkbox,
                onLongClickLabel = noteLabel,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNote()
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onToggle()
                },
            )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(background)
            .then(action)
            .padding(start = 16.dp, end = if (editing) 4.dp else 16.dp),
    ) {
        AnimatedVisibility(
            visible = !editing,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            Row {
                CheckCircle(
                    checked = entry.done,
                    ring = if (highlight == Highlight.None) colors.ring else timeColor.copy(alpha = 0.45f),
                )
                Spacer(Modifier.width(14.dp))
            }
        }
        tagColor(entry.color)?.let { tag ->
            Box(Modifier.size(10.dp).background(tag, CircleShape))
            Spacer(Modifier.width(10.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = 15.dp)
                .animateContentSize(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = titleColor,
                    textDecoration = if (crossedOut) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // In edit mode, a tiny sparkle marks items that won't come back tomorrow.
                AnimatedVisibility(visible = editing && oneTime, enter = fadeIn(), exit = fadeOut()) {
                    Icon(
                        imageVector = TickleIcons.Sparkle,
                        contentDescription = stringResource(R.string.cd_just_today),
                        tint = colors.accent,
                        modifier = Modifier.padding(start = 6.dp).size(16.dp),
                    )
                }
            }
            entry.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        entry.time?.let { time ->
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatTime(time),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (highlight == Highlight.None) null else FontWeight.SemiBold,
                color = timeColor,
            )
        }
        AnimatedVisibility(
            visible = editing,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = dragHandle.size(48.dp)) {
                Icon(TickleIcons.Grip, stringResource(R.string.cd_drag), tint = colors.muted)
            }
        }
    }
}
